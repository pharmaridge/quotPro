package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.domain.model.BlockDamageSummary
import com.example.domain.model.LineItemCategory
import com.example.domain.model.TradeType
import com.example.util.Formatters
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object QuotePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val FOOTER_LIMIT_Y = 790f

    private val COLOR_EMERALD = Color.parseColor("#0B4F3A")
    private val COLOR_EMERALD_SOFT = Color.parseColor("#E9F4EF")
    private val COLOR_BRASS = Color.parseColor("#D99B26")
    private val COLOR_INK = Color.parseColor("#141A18")
    private val COLOR_MUTED = Color.parseColor("#525E5A")
    private val COLOR_BORDER = Color.parseColor("#D5D2C8")
    private val COLOR_BG_ALT = Color.parseColor("#F8F7F2")
    private val COLOR_TERRACOTTA = Color.parseColor("#B84A2E")

    fun generatePdf(
        context: Context,
        details: QuotationWithDetails,
        activeSession: UserSession?
    ): File {
        val quote = details.quotation
        // Always stamp the Artisan / Site Engineer's personal business branding — never the App Owner (Admin) branding.
        val sessionBrand = activeSession?.takeIf { !it.isAdmin }
        val brandBusiness = sessionBrand?.businessName?.takeIf { it.isNotBlank() } ?: quote.businessName
        val brandName = sessionBrand?.fullName?.takeIf { it.isNotBlank() } ?: quote.preparedByName
        val brandPhone = sessionBrand?.businessPhone?.takeIf { it.isNotBlank() } ?: quote.businessPhone
        val brandAddress = sessionBrand?.businessAddress?.takeIf { it.isNotBlank() } ?: quote.businessAddress
        val brandRole = sessionBrand?.roleDisplayLabel() ?: "Artisan / Engineer"
        val brandEmail = sessionBrand?.email.orEmpty()

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = drawBrandHeader(
            canvas = canvas,
            quoteNumber = quote.quoteNumber,
            createdAt = quote.createdAt,
            businessName = brandBusiness,
            artisanName = brandName,
            roleLabel = brandRole,
            businessPhone = brandPhone,
            businessEmail = brandEmail,
            businessAddress = brandAddress
        )

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > FOOTER_LIMIT_Y) {
                drawPageFooter(canvas, pageNumber, brandBusiness, brandName)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawContinuationHeader(canvas, quote.quoteNumber, brandBusiness)
            }
        }

        // Client & Project Summary Box
        val tradeTitle = TradeType.entries.find { it.name == quote.tradeType }?.title ?: quote.tradeType
        val customer = details.customerProfile
        val projectTitle = details.project?.title?.takeIf { it.isNotBlank() } ?: quote.title
        y = drawClientAndScopeCard(
            canvas = canvas,
            startY = y,
            tradeTitle = tradeTitle,
            title = projectTitle,
            scopeSummary = quote.scopeSummary,
            dimensionSummary = quote.dimensionSummary,
            clientName = customer?.fullName?.takeIf { it.isNotBlank() } ?: quote.clientName,
            clientCompany = customer?.companyOrLabel.orEmpty(),
            clientEmail = customer?.email.orEmpty(),
            clientPhone = customer?.phone?.takeIf { it.isNotBlank() } ?: quote.clientPhone,
            clientAddress = customer?.siteAddress?.takeIf { it.isNotBlank() } ?: quote.clientAddress,
            startDateEpoch = quote.projectStartDateEpoch,
            workerCount = quote.workerCount
        )

        // Blockwork (+/-) Damages Summary Card (if applicable)
        val blockSummary = parseBlockSummary(quote.blockSummaryJson)
        if (blockSummary != null) {
            ensureSpace(95f)
            y = drawBlockDamagesCard(canvas, y, blockSummary)
        }

        // Client-Supplied Materials Readiness Checklist (Labor-Only quotes)
        val clientChecklist = parseClientChecklist(quote.blockSummaryJson)
        if (clientChecklist.isNotEmpty()) {
            val checklistBody = clientChecklist.joinToString("\n") { "[ ] $it" }
            val textH = measureTextHeight(checklistBody, CONTENT_WIDTH - 24f, 8.2f)
            ensureSpace(textH + 40f)
            y = drawClientChecklistCard(canvas, y, checklistBody, textH)
        }

        // Stage-by-Stage Bill of Materials, Workmanship & Services Table
        ensureSpace(70f)
        val tableHeading = if (clientChecklist.isNotEmpty() && quote.materialsSubtotal <= 0.0) {
            "STAGE-BY-STAGE WORKMANSHIP SCHEDULE & LABOR BREAKDOWN"
        } else {
            "STAGE-BY-STAGE BILL OF MATERIALS, WORKMANSHIP & SERVICES"
        }
        y = drawSectionHeading(canvas, y, tableHeading)
        y = drawTableHeader(canvas, y)

        val stageLookup = details.stages.associateBy { it.stageOrder }
        val groupedByStage = details.items.groupBy { it.stageOrder }
        val orderedStageKeys = (details.stages.map { it.stageOrder } + groupedByStage.keys)
            .distinct()
            .sortedWith(compareBy { if (it <= 0) Int.MAX_VALUE else it })

        val stageSummaryRows = mutableListOf<Pair<String, Double>>()

        orderedStageKeys.forEach { stageOrder ->
            val stageItems = groupedByStage[stageOrder].orEmpty()
            if (stageItems.isEmpty()) return@forEach

            val stageMeta = stageLookup[stageOrder]
            val stageShortTitle = when {
                stageMeta != null -> "Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                stageOrder == 0 -> "Extra Site & Engineering Services"
                else -> stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"
            }
            val stageLabel = when {
                stageMeta != null -> "STAGE ${stageMeta.stageOrder}: ${stageMeta.stageName.uppercase()}" +
                    "  (${stageMeta.durationDays}d • Est. ${Formatters.formatDate(stageMeta.estimatedCompletionEpoch)})"
                stageOrder == 0 -> "EXTRA SITE & ENGINEERING SERVICES"
                else -> stageShortTitle.uppercase()
            }
            val stageSubtotal = stageItems.sumOf { entry ->
                if (entry.category == LineItemCategory.DAMAGES_MINUS.name) -entry.totalPrice else entry.totalPrice
            }
            val stageMatTotal = stageItems
                .filter { it.category == LineItemCategory.MATERIAL.name }
                .sumOf { it.totalPrice }
            val stageLaborTotal = stageItems
                .filter { it.category == LineItemCategory.LABOR.name }
                .sumOf { it.totalPrice }
            val stageServiceTotal = stageItems
                .filter { it.category == LineItemCategory.SERVICE.name }
                .sumOf { it.totalPrice }

            stageSummaryRows.add(stageShortTitle to stageSubtotal)

            ensureSpace(52f)
            if (y < 90f) {
                y = drawTableHeader(canvas, y)
            }
            y = drawStageBannerRow(canvas, y, stageLabel, stageSubtotal)

            stageItems.forEachIndexed { idx, item ->
                val specLines = measureTextHeight(item.specification, 210f, 7.6f)
                val isService = item.category == LineItemCategory.SERVICE.name
                val isLabor = item.category == LineItemCategory.LABOR.name
                val isMinus = item.category == LineItemCategory.DAMAGES_MINUS.name
                val isPlus = item.category == LineItemCategory.DAMAGES_PLUS.name
                val displayTitle = when {
                    isService -> "[Service] ${item.name}"
                    isLabor -> "[Workmanship] ${item.name}"
                    isPlus -> "[+Buffer] ${item.name}"
                    isMinus -> "[-Deduct] ${item.name}"
                    else -> "[Material] ${item.name}"
                }
                val nameLines = measureTextHeight(displayTitle, 210f, 8.8f)
                val rowHeight = maxOf(28f, nameLines + specLines + 12f)
                ensureSpace(rowHeight + 10f)

                if (y < 90f) {
                    y = drawTableHeader(canvas, y)
                }

                val rowRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight)
                val bgPaint = Paint().apply {
                    color = if (idx % 2 == 0) Color.WHITE else COLOR_BG_ALT
                }
                canvas.drawRect(rowRect, bgPaint)

                val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        isMinus -> COLOR_TERRACOTTA
                        isPlus || isService || isLabor -> COLOR_EMERALD
                        else -> COLOR_INK
                    }
                    textSize = 8.8f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val specPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_MUTED
                    textSize = 7.6f
                }
                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isMinus) COLOR_TERRACOTTA else COLOR_INK
                    textSize = 8.6f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                }

                drawWrappedText(canvas, displayTitle, MARGIN_X + 6f, y + 5f, 210f, namePaint)
                if (item.specification.isNotBlank()) {
                    drawWrappedText(canvas, item.specification, MARGIN_X + 6f, y + 5f + nameLines + 1f, 210f, specPaint)
                }

                val qtyText = "${Formatters.formatQty(item.quantity)} ${item.unit}"
                canvas.drawText(qtyText, MARGIN_X + 324f, y + 17f, numPaint)
                canvas.drawText(Formatters.formatNairaPdf(item.unitPrice), MARGIN_X + 422f, y + 17f, numPaint)
                val totalPrefix = if (isMinus) "-" else ""
                numPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                canvas.drawText(totalPrefix + Formatters.formatNairaPdf(item.totalPrice), PAGE_WIDTH - MARGIN_X - 6f, y + 17f, numPaint)

                val linePaint = Paint().apply {
                    color = COLOR_BORDER
                    strokeWidth = 0.6f
                }
                canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, linePaint)
                y += rowHeight
            }

            ensureSpace(26f)
            y = drawStageSubtotalFooterRow(
                canvas = canvas,
                y = y,
                stageTitle = stageShortTitle,
                stageSubtotal = stageSubtotal,
                materialsTotal = stageMatTotal,
                laborTotal = stageLaborTotal,
                serviceTotal = stageServiceTotal
            )
            y += 6f
        }

        y += 10f

        // Work Schedule & Estimated Conclusion by Stages
        if (details.stages.isNotEmpty()) {
            ensureSpace(90f)
            y = drawSectionHeading(canvas, y, "WORK STAGES & FINISH DATES SCHEDULE")
            val stageRes = drawStageTable(canvas, y, details.stages.sortedBy { it.stageOrder }) { needed ->
                ensureSpace(needed)
                canvas to y
            }
            canvas = stageRes.first
            y = stageRes.second + 12f
        }

        // Stage-by-Stage Totals & Final Grand Total Summary
        y = drawFinancialSummary(details, stageSummaryRows) { needed ->
            ensureSpace(needed)
            canvas to y
        }

        // Notes & Signature Block
        ensureSpace(110f)
        drawTermsAndSignature(canvas, y, quote.notes, brandBusiness, brandName, brandPhone)

        drawPageFooter(canvas, pageNumber, brandBusiness, brandName)
        document.finishPage(page)

        val quotesDir = File(context.filesDir, "quotes").apply { mkdirs() }
        val safeRef = quote.quoteNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(quotesDir, "$safeRef.pdf")
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
    }

    fun getShareUri(context: Context, pdfFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
    }

    fun createShareIntent(context: Context, pdfFile: File, quoteTitle: String): Intent {
        val uri = getShareUri(context, pdfFile)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Quotation: $quoteTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createViewIntent(context: Context, pdfFile: File): Intent {
        val uri = getShareUri(context, pdfFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawBrandHeader(
        canvas: Canvas,
        quoteNumber: String,
        createdAt: Long,
        businessName: String,
        artisanName: String,
        roleLabel: String,
        businessPhone: String,
        businessEmail: String,
        businessAddress: String
    ): Float {
        val headerPaint = Paint().apply { color = COLOR_EMERALD }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 112f, headerPaint)

        val goldPaint = Paint().apply { color = COLOR_BRASS }
        canvas.drawRect(0f, 112f, PAGE_WIDTH.toFloat(), 117f, goldPaint)

        val bizPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6EFE4")
            textSize = 9.2f
        }
        val badgeTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BRASS
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }

        drawWrappedText(canvas, businessName.ifBlank { "ARTISAN WORKSHOP" }.uppercase(), MARGIN_X, 18f, 340f, bizPaint)
        canvas.drawText("Prepared by: $artisanName ($roleLabel)", MARGIN_X, 54f, subPaint)
        val contactLine = listOf(businessPhone, businessEmail, businessAddress)
            .filter { it.isNotBlank() }
            .joinToString("  |  ")
        if (contactLine.isNotBlank()) {
            drawWrappedText(canvas, contactLine, MARGIN_X, 64f, 355f, subPaint)
        }

        canvas.drawText("OFFICIAL QUOTATION", PAGE_WIDTH - MARGIN_X, 34f, badgeTitlePaint)
        canvas.drawText("Ref: $quoteNumber", PAGE_WIDTH - MARGIN_X, 52f, refPaint)
        canvas.drawText("Date: ${Formatters.formatDate(createdAt)}", PAGE_WIDTH - MARGIN_X, 68f, refPaint)

        return 132f
    }

    private fun drawContinuationHeader(canvas: Canvas, quoteNumber: String, businessName: String): Float {
        val barPaint = Paint().apply { color = COLOR_EMERALD }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 42f, barPaint)
        val goldPaint = Paint().apply { color = COLOR_BRASS }
        canvas.drawRect(0f, 42f, PAGE_WIDTH.toFloat(), 45f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D6EFE4")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(businessName.ifBlank { "ARTISAN WORKSHOP" }.uppercase(), MARGIN_X, 26f, titlePaint)
        canvas.drawText("Quotation Ref: $quoteNumber (Cont.)", PAGE_WIDTH - MARGIN_X, 26f, refPaint)
        return 60f
    }

    private fun drawClientAndScopeCard(
        canvas: Canvas,
        startY: Float,
        tradeTitle: String,
        title: String,
        scopeSummary: String,
        dimensionSummary: String,
        clientName: String,
        clientCompany: String,
        clientEmail: String,
        clientPhone: String,
        clientAddress: String,
        startDateEpoch: Long,
        workerCount: Int
    ): Float {
        val clientExtraLines = listOfNotNull(
            clientCompany.takeIf { it.isNotBlank() },
            clientPhone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
            clientEmail.takeIf { it.isNotBlank() },
            clientAddress.takeIf { it.isNotBlank() }
        ).joinToString("\n")
        val clientExtraHeight = measureTextHeight(clientExtraLines, 225f, 8.5f)
        val dimTextHeight = measureTextHeight(dimensionSummary, CONTENT_WIDTH - 88f, 8.5f)
        val scopeHeight = measureTextHeight(scopeSummary, 255f, 8.8f)
        val topSectionHeight = maxOf(clientExtraHeight + 12f, scopeHeight + 28f)
        val boxHeight = maxOf(108f, 44f + topSectionHeight + dimTextHeight + 14f)

        val boxRect = RectF(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + boxHeight)
        val fillPaint = Paint().apply { color = COLOR_BG_ALT }
        val strokePaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(boxRect, 8f, 8f, strokePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
        }

        canvas.drawText("CLIENT DETAILS", MARGIN_X + 12f, startY + 18f, labelPaint)
        canvas.drawText(clientName.ifBlank { "Valued Client" }, MARGIN_X + 12f, startY + 32f, valuePaint)
        if (clientExtraLines.isNotBlank()) {
            drawWrappedText(canvas, clientExtraLines, MARGIN_X + 12f, startY + 37f, 225f, bodyPaint)
        }

        val midX = MARGIN_X + 255f
        canvas.drawText("PROJECT SCOPE ($tradeTitle)".uppercase(), midX, startY + 18f, labelPaint)
        drawWrappedText(canvas, title, midX, startY + 23f, 255f, valuePaint)
        drawWrappedText(canvas, scopeSummary, midX, startY + 38f, 255f, bodyPaint)
        canvas.drawText(
            "Start: ${Formatters.formatDate(startDateEpoch)}  •  Team: $workerCount worker(s)",
            midX,
            startY + 42f + scopeHeight + 10f,
            bodyPaint
        )

        val dimY = startY + 42f + topSectionHeight
        canvas.drawText("DIMENSIONS: ", MARGIN_X + 12f, dimY + 9f, labelPaint)
        drawWrappedText(canvas, dimensionSummary, MARGIN_X + 75f, dimY, CONTENT_WIDTH - 88f, bodyPaint)

        return startY + boxHeight + 14f
    }

    private fun drawBlockDamagesCard(canvas: Canvas, startY: Float, b: BlockDamageSummary): Float {
        val h = 74f
        val rect = RectF(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + h)
        val fill = Paint().apply { color = COLOR_EMERALD_SOFT }
        val stroke = Paint().apply {
            color = COLOR_EMERALD
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(rect, 8f, 8f, fill)
        canvas.drawRoundRect(rect, 8f, 8f, stroke)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8f
        }

        canvas.drawText("BLOCK QUANTITY & (+/-) DAMAGES SUMMARY", MARGIN_X + 12f, startY + 16f, headPaint)
        val colW = CONTENT_WIDTH / 4f
        val cols = listOf(
            "Net Wall Need" to "${b.netBlocksRequired} blocks" to "Fdn ${b.foundationBlocks} + Sup ${b.superstructureBlocks}",
            "+Damages Buffer" to "+${b.plusDamagesCount} blocks" to "Recommended extra",
            "Gross Purchase" to "${b.grossRecommendedPurchase} blocks" to "Total order quantity",
            "-Est. Breakage" to "-${b.minusDamagesCount} blocks" to "Net usable: ${b.netUsableAfterDamage}"
        )
        cols.forEachIndexed { idx, triple ->
            val x = MARGIN_X + 12f + (idx * colW)
            canvas.drawText(triple.first.first, x, startY + 34f, subPaint)
            canvas.drawText(triple.first.second, x, startY + 48f, statPaint)
            canvas.drawText(triple.second, x, startY + 61f, subPaint)
        }

        return startY + h + 14f
    }

    private fun drawSectionHeading(canvas: Canvas, y: Float, text: String): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(text, MARGIN_X, y + 10f, paint)
        return y + 16f
    }

    private fun drawTableHeader(canvas: Canvas, y: Float): Float {
        val h = 22f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h)
        val bg = Paint().apply { color = COLOR_EMERALD }
        canvas.drawRect(rect, bg)

        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(leftPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("ITEM & SPECIFICATION", MARGIN_X + 6f, y + 14f, leftPaint)
        canvas.drawText("QTY & UNIT", MARGIN_X + 324f, y + 14f, rightPaint)
        canvas.drawText("UNIT PRICE (₦)", MARGIN_X + 422f, y + 14f, rightPaint)
        canvas.drawText("LINE TOTAL (₦)", PAGE_WIDTH - MARGIN_X - 6f, y + 14f, rightPaint)
        return y + h
    }

    private fun drawStageBannerRow(canvas: Canvas, y: Float, stageLabel: String, stageSubtotal: Double): Float {
        val h = 22f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h)
        canvas.drawRect(rect, Paint().apply { color = COLOR_EMERALD_SOFT })
        val borderPaint = Paint().apply {
            color = COLOR_EMERALD
            strokeWidth = 0.7f
        }
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, borderPaint)
        canvas.drawLine(MARGIN_X, y + h, PAGE_WIDTH - MARGIN_X, y + h, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8.4f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val subtotalText = "Stage Subtotal: ${Formatters.formatNairaPdf(stageSubtotal)}"
        val maxTitleWidth = CONTENT_WIDTH - subtotalPaint.measureText(subtotalText) - 20f
        var clippedTitle = stageLabel
        if (titlePaint.measureText(clippedTitle) > maxTitleWidth) {
            while (clippedTitle.length > 8 && titlePaint.measureText("$clippedTitle...") > maxTitleWidth) {
                clippedTitle = clippedTitle.dropLast(1)
            }
            clippedTitle = "$clippedTitle..."
        }

        canvas.drawText(clippedTitle, MARGIN_X + 6f, y + 14.5f, titlePaint)
        canvas.drawText(subtotalText, PAGE_WIDTH - MARGIN_X - 6f, y + 14.5f, subtotalPaint)
        return y + h
    }

    private fun drawStageSubtotalFooterRow(
        canvas: Canvas,
        y: Float,
        stageTitle: String,
        stageSubtotal: Double,
        materialsTotal: Double,
        laborTotal: Double,
        serviceTotal: Double
    ): Float {
        val h = 22f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h)
        canvas.drawRect(rect, Paint().apply { color = Color.parseColor("#EFECE2") })
        val borderPaint = Paint().apply {
            color = COLOR_EMERALD
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, y + h, PAGE_WIDTH - MARGIN_X, y + h, borderPaint)

        val parts = buildList {
            if (materialsTotal > 0.0) add("Mat ${Formatters.formatNairaPdf(materialsTotal)}")
            if (laborTotal > 0.0) add("Labor ${Formatters.formatNairaPdf(laborTotal)}")
            if (serviceTotal > 0.0) add("Service ${Formatters.formatNairaPdf(serviceTotal)}")
        }.joinToString(" + ")

        val leftText = if (parts.isNotBlank()) {
            "$stageTitle Total ($parts)"
        } else {
            "$stageTitle Total"
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8.8f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val amountStr = Formatters.formatNairaPdf(stageSubtotal)
        val maxLeftW = CONTENT_WIDTH - valPaint.measureText(amountStr) - 20f
        var clippedLeft = leftText
        if (labelPaint.measureText(clippedLeft) > maxLeftW) {
            while (clippedLeft.length > 8 && labelPaint.measureText("$clippedLeft...") > maxLeftW) {
                clippedLeft = clippedLeft.dropLast(1)
            }
            clippedLeft = "$clippedLeft..."
        }
        canvas.drawText(clippedLeft, MARGIN_X + 6f, y + 14.5f, labelPaint)
        canvas.drawText(amountStr, PAGE_WIDTH - MARGIN_X - 6f, y + 14.5f, valPaint)
        return y + h
    }

    private fun drawStageTable(
        initialCanvas: Canvas,
        startY: Float,
        stages: List<com.example.data.local.ProjectStageEntity>,
        prepareSpace: (Float) -> Pair<Canvas, Float>
    ): Pair<Canvas, Float> {
        var activeCanvas = initialCanvas
        var y = startY
        val headerH = 20f
        val headerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + headerH)
        activeCanvas.drawRect(headerRect, Paint().apply { color = Color.parseColor("#2A3A35") })

        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hRight = Paint(hPaint).apply { textAlign = Paint.Align.RIGHT }

        activeCanvas.drawText("STAGE", MARGIN_X + 8f, y + 13f, hPaint)
        activeCanvas.drawText("DURATION", MARGIN_X + 320f, y + 13f, hRight)
        activeCanvas.drawText("MILESTONE", MARGIN_X + 400f, y + 13f, hRight)
        activeCanvas.drawText("EST. COMPLETION DATE", PAGE_WIDTH - MARGIN_X - 8f, y + 13f, hRight)
        y += headerH

        stages.forEachIndexed { idx, s ->
            val rowH = 22f
            val nextPos = prepareSpace(rowH + 4f)
            if (nextPos.first !== activeCanvas) {
                activeCanvas = nextPos.first
                y = nextPos.second
            }
            val rowRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH)
            activeCanvas.drawRect(rowRect, Paint().apply { color = if (idx % 2 == 0) Color.WHITE else COLOR_BG_ALT })

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 8.5f
            }
            val rightPaint = Paint(textPaint).apply {
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            activeCanvas.drawText("${s.stageOrder}. ${s.stageName}", MARGIN_X + 8f, y + 14f, textPaint)
            activeCanvas.drawText("${s.durationDays} day(s)", MARGIN_X + 320f, y + 14f, rightPaint)
            activeCanvas.drawText("${s.milestonePercent}%", MARGIN_X + 400f, y + 14f, rightPaint)
            activeCanvas.drawText(Formatters.formatDate(s.estimatedCompletionEpoch), PAGE_WIDTH - MARGIN_X - 8f, y + 14f, rightPaint)

            activeCanvas.drawLine(MARGIN_X, y + rowH, PAGE_WIDTH - MARGIN_X, y + rowH, Paint().apply {
                color = COLOR_BORDER
                strokeWidth = 0.6f
            })
            y += rowH
        }
        return activeCanvas to y
    }

    private fun drawFinancialSummary(
        details: QuotationWithDetails,
        stageSummaryRows: List<Pair<String, Double>>,
        prepareSpace: (Float) -> Pair<Canvas, Float>
    ): Float {
        val q = details.quotation
        val itemizedLaborSum = details.items
            .filter { it.category == LineItemCategory.LABOR.name }
            .sumOf { it.totalPrice }
        val allStagesCombined = stageSummaryRows.sumOf { it.second }
        val laborAdj = q.laborFee - itemizedLaborSum

        val breakdownRows = mutableListOf(
            "All Stages Combined Total" to Formatters.formatNairaPdf(allStagesCombined),
            "Materials Portion" to Formatters.formatNairaPdf(q.materialsSubtotal)
        )
        if (q.servicesSubtotal > 0) {
            breakdownRows.add("Extra Services Portion" to Formatters.formatNairaPdf(q.servicesSubtotal))
        }
        if (q.damagesPlusTotal > 0 || q.damagesMinusTotal > 0) {
            val netDmg = q.damagesPlusTotal - q.damagesMinusTotal
            val prefix = if (netDmg >= 0) "+" else "-"
            breakdownRows.add("Damages (+/-) Net Adjustment" to "$prefix${Formatters.formatNairaPdf(kotlin.math.abs(netDmg))}")
        }
        breakdownRows.add("Workmanship (${q.workerCount} worker(s))" to Formatters.formatNairaPdf(q.laborFee))
        if (kotlin.math.abs(laborAdj) >= 1.0) {
            val adjPrefix = if (laborAdj >= 0) "+" else "-"
            breakdownRows.add("Custom Labor Rate Adjustment" to "$adjPrefix${Formatters.formatNairaPdf(kotlin.math.abs(laborAdj))}")
        }
        breakdownRows.add("Transport & Logistics" to Formatters.formatNairaPdf(q.logisticsFee))

        val stagesHeaderH = if (stageSummaryRows.isNotEmpty()) 22f else 0f
        val stagesHeight = stageSummaryRows.size * 15f
        val dividerGap = if (stageSummaryRows.isNotEmpty()) 10f else 0f
        val breakdownHeight = breakdownRows.size * 16f
        val boxH = 26f + stagesHeaderH + stagesHeight + dividerGap + breakdownHeight + 38f

        val (canvas, drawY) = prepareSpace(boxH + 14f)

        val rect = RectF(MARGIN_X, drawY, PAGE_WIDTH - MARGIN_X, drawY + boxH)
        canvas.drawRoundRect(rect, 8f, 8f, Paint().apply { color = COLOR_BG_ALT })
        canvas.drawRoundRect(rect, 8f, 8f, Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val stageLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.4f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.8f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.9f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        var rowY = drawY + 18f
        canvas.drawText("STAGE-BY-STAGE TOTALS & FINAL COST SUMMARY", MARGIN_X + 12f, rowY, headingPaint)
        rowY += 16f

        if (stageSummaryRows.isNotEmpty()) {
            stageSummaryRows.forEach { (stageName, stageAmt) ->
                val clippedStage = if (stageName.length > 56) stageName.take(53) + "..." else stageName
                canvas.drawText(clippedStage, MARGIN_X + 12f, rowY, stageLabelPaint)
                canvas.drawText(Formatters.formatNairaPdf(stageAmt), PAGE_WIDTH - MARGIN_X - 12f, rowY, valPaint)
                rowY += 15f
            }
            canvas.drawLine(MARGIN_X + 12f, rowY - 6f, PAGE_WIDTH - MARGIN_X - 12f, rowY - 6f, Paint().apply {
                color = COLOR_BORDER
                strokeWidth = 0.8f
            })
            rowY += 10f
        }

        breakdownRows.forEachIndexed { index, (k, v) ->
            val currentLabelPaint = if (index == 0) {
                Paint(stageLabelPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            } else labelPaint
            canvas.drawText(k, MARGIN_X + 12f, rowY, currentLabelPaint)
            canvas.drawText(v, PAGE_WIDTH - MARGIN_X - 12f, rowY, valPaint)
            rowY += 16f
        }

        val totalRect = RectF(MARGIN_X, drawY + boxH - 34f, PAGE_WIDTH - MARGIN_X, drawY + boxH)
        canvas.drawRoundRect(totalRect, 6f, 6f, Paint().apply { color = COLOR_EMERALD })
        val totalLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalVal = Paint(totalLabel).apply {
            color = COLOR_BRASS
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("FINAL GRAND TOTAL (ALL STAGES)", MARGIN_X + 12f, drawY + boxH - 13f, totalLabel)
        canvas.drawText(Formatters.formatNairaPdf(q.grandTotal), PAGE_WIDTH - MARGIN_X - 12f, drawY + boxH - 12f, totalVal)

        return drawY + boxH + 14f
    }

    private fun drawTermsAndSignature(
        canvas: Canvas,
        startY: Float,
        notes: String,
        businessName: String,
        artisanName: String,
        phone: String
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8f
        }
        val defaultTerms = "1. Material prices reflect prevailing market rates at quote date and are valid for 14 days.\n" +
            "2. Mobilization deposit of 70% commences procurement & stage 1 execution; balance due on completion."
        val textToDraw = if (notes.isNotBlank()) "$notes\n$defaultTerms" else defaultTerms

        canvas.drawText("NOTES & TERMS", MARGIN_X, startY + 10f, labelPaint)
        drawWrappedText(canvas, textToDraw, MARGIN_X, startY + 15f, CONTENT_WIDTH, bodyPaint)

        val sigY = startY + 72f
        val linePaint = Paint().apply {
            color = COLOR_INK
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, sigY, MARGIN_X + 190f, sigY, linePaint)
        canvas.drawText("$artisanName — $businessName", MARGIN_X, sigY + 12f, labelPaint)
        if (phone.isNotBlank()) {
            canvas.drawText("Contact: $phone", MARGIN_X, sigY + 23f, bodyPaint)
        }

        val rightSigX = PAGE_WIDTH - MARGIN_X - 190f
        canvas.drawLine(rightSigX, sigY, PAGE_WIDTH - MARGIN_X, sigY, linePaint)
        canvas.drawText("Client Acceptance Signature & Date", rightSigX, sigY + 12f, bodyPaint)
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, businessName: String, artisanName: String) {
        val y = PAGE_HEIGHT - 22f
        canvas.drawLine(MARGIN_X, y - 10f, PAGE_WIDTH - MARGIN_X, y - 10f, Paint().apply {
            color = COLOR_BORDER
            strokeWidth = 0.6f
        })
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 7.6f
        }
        val pPowered = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 7.8f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val leftLabel = "$businessName  •  Prepared by $artisanName"
        val clippedLeft = if (leftLabel.length > 52) leftLabel.take(49) + "..." else leftLabel
        canvas.drawText(clippedLeft, MARGIN_X, y, p)
        canvas.drawText("Powered by Quote Ridge  •  Page $pageNumber", PAGE_WIDTH - MARGIN_X, y, pPowered)
    }

    private fun drawWrappedText(canvas: Canvas, text: String, x: Float, y: Float, maxWidth: Float, paint: TextPaint) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun measureTextHeight(text: String, maxWidth: Float, textSize: Float): Float {
        if (text.isBlank()) return 0f
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { this.textSize = textSize }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .build()
        return layout.height.toFloat()
    }

    private fun drawClientChecklistCard(
        canvas: Canvas,
        startY: Float,
        checklistBody: String,
        bodyHeight: Float
    ): Float {
        val h = bodyHeight + 34f
        val rect = RectF(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + h)
        val fill = Paint().apply { color = Color.parseColor("#FDF8EB") }
        val stroke = Paint().apply {
            color = COLOR_BRASS
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(rect, 8f, 8f, fill)
        canvas.drawRoundRect(rect, 8f, 8f, stroke)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_EMERALD
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.2f
        }
        canvas.drawText("CLIENT-SUPPLIED MATERIALS READINESS CHECKLIST", MARGIN_X + 12f, startY + 16f, headPaint)
        drawWrappedText(canvas, checklistBody, MARGIN_X + 12f, startY + 23f, CONTENT_WIDTH - 24f, bodyPaint)
        return startY + h + 14f
    }

    private fun parseBlockSummary(json: String?): BlockDamageSummary? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(json)
            if (!obj.has("netBlocksRequired")) return null
            BlockDamageSummary(
                netBlocksRequired = obj.getInt("netBlocksRequired"),
                foundationBlocks = obj.getInt("foundationBlocks"),
                superstructureBlocks = obj.getInt("superstructureBlocks"),
                plusDamagesCount = obj.getInt("plusDamagesCount"),
                minusDamagesCount = obj.getInt("minusDamagesCount"),
                grossRecommendedPurchase = obj.getInt("grossRecommendedPurchase"),
                netUsableAfterDamage = obj.getInt("netUsableAfterDamage")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseClientChecklist(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val obj = JSONObject(json)
            val arr = obj.optJSONArray("clientChecklist") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
