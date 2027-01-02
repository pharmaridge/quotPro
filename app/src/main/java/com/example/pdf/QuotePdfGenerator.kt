// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.data.repository.QuotationRepository
import com.example.domain.model.BlockDamageSummary
import com.example.domain.model.LineItemCategory
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.TradeType
import com.example.util.Formatters
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class MergedQuoteTotalsSummary(
    val quoteCount: Int,
    val totalMaterialsNgn: Double,
    val totalServicesNgn: Double,
    val totalDamagesNetNgn: Double,
    val totalWorkmanshipNgn: Double,
    val totalLogisticsNgn: Double,
    val grandTotalNgn: Double,
    val totalItemsCount: Int
)

object QuotePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val FOOTER_LIMIT_Y = 788f

    private data class PdfPalette(
        val preset: PdfStylePreset,
        val primary: Int,
        val tableHeader: Int,
        val accent: Int,
        val ink: Int,
        val muted: Int,
        val border: Int,
        val borderStrong: Int,
        val surfaceSubtle: Int,
        val subtotalFill: Int,
        val deduct: Int
    ) {
        companion object {
            fun from(preset: PdfStylePreset): PdfPalette = PdfPalette(
                preset = preset,
                primary = Color.parseColor(preset.primaryHex),
                tableHeader = Color.parseColor(preset.tableHeaderHex),
                accent = Color.parseColor(preset.accentHex),
                ink = Color.parseColor(preset.inkHex),
                muted = Color.parseColor(preset.mutedHex),
                border = Color.parseColor(preset.borderHex),
                borderStrong = Color.parseColor(preset.borderStrongHex),
                surfaceSubtle = Color.parseColor(preset.surfaceSubtleHex),
                subtotalFill = Color.parseColor(preset.subtotalFillHex),
                deduct = Color.parseColor(preset.deductHex)
            )
        }
    }

    private val threadPalette = ThreadLocal<PdfPalette>()
    private val activePalette: PdfPalette
        get() = threadPalette.get() ?: PdfPalette.from(PdfStylePreset.CLASSIC_SLATE)

    private val COLOR_CHARCOAL: Int get() = activePalette.primary
    private val COLOR_SLATE_DARK: Int get() = activePalette.tableHeader
    private val COLOR_ACCENT: Int get() = activePalette.accent
    private val COLOR_INK: Int get() = activePalette.ink
    private val COLOR_MUTED: Int get() = activePalette.muted
    private val COLOR_BORDER: Int get() = activePalette.border
    private val COLOR_BORDER_STRONG: Int get() = activePalette.borderStrong
    private val COLOR_SURFACE_SUBTLE: Int get() = activePalette.surfaceSubtle
    private val COLOR_SUBTOTAL_FILL: Int get() = activePalette.subtotalFill
    private val COLOR_DEDUCT: Int get() = activePalette.deduct

    fun generatePdf(
        context: Context,
        details: QuotationWithDetails,
        activeSession: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ): File {
        threadPalette.set(PdfPalette.from(pdfStyle))
        try {
        val quote = details.quotation
        // Always stamp the Artisan / Engineer's personal business branding — never the App Owner (Admin) branding.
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

        fun ensureSpace(neededHeight: Float): Boolean {
            if (y + neededHeight > FOOTER_LIMIT_Y) {
                drawPageFooter(canvas, pageNumber, brandBusiness, brandName)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawContinuationHeader(canvas, quote.quoteNumber, brandBusiness)
                return true
            }
            return false
        }

        // Client & Project Summary Box
        val (parsedMode, parsedCategory) = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = quote.blockSummaryJson,
            materialsSubtotal = quote.materialsSubtotal
        )
        val tradeTitle = TradeType.entries.find { it.name == quote.tradeType }?.title ?: quote.tradeType
        val customer = details.customerProfile
        val projectTitle = details.project?.title?.takeIf { it.isNotBlank() } ?: quote.title
        y = drawClientAndScopeCard(
            canvas = canvas,
            startY = y,
            tradeTitle = tradeTitle,
            classificationLabel = "${parsedMode.shortLabel} • ${parsedCategory.shortLabel}",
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
            ensureSpace(92f)
            y = drawBlockDamagesCard(canvas, y, blockSummary)
        }

        // Client-Supplied Materials Readiness Checklist (Labor-Only quotes — rendered with crisp vector squares, zero [])
        val clientChecklist = parseClientChecklist(quote.blockSummaryJson)
        if (clientChecklist.isNotEmpty()) {
            val rowHeights = clientChecklist.map { item ->
                maxOf(14f, measureTextHeight(item, CONTENT_WIDTH - 40f, 8.2f) + 4f)
            }
            val cardHeight = 36f + rowHeights.sum()
            if (cardHeight < 340f) {
                ensureSpace(cardHeight + 10f)
                y = drawClientChecklistCard(canvas, y, clientChecklist, rowHeights)
            } else {
                ensureSpace(64f)
                y = drawSectionHeading(canvas, y, "CLIENT-SUPPLIED MATERIALS READINESS CHECKLIST")
                clientChecklist.forEachIndexed { idx, entry ->
                    val h = rowHeights[idx]
                    ensureSpace(h + 6f)
                    drawChecklistLine(canvas, MARGIN_X + 4f, y, entry, CONTENT_WIDTH - 24f)
                    y += h
                }
                y += 10f
            }
        }

        // Stage-by-Stage Section Title (each stage renders its heading strictly ABOVE its own table)
        ensureSpace(78f)
        val scheduleHeading = when {
            parsedMode == QuoteExecutionMode.LABOR_ONLY && quote.materialsSubtotal <= 0.0 -> "STAGE-BY-STAGE WORKMANSHIP SCHEDULE"
            parsedMode == QuoteExecutionMode.MATERIALS_ONLY -> "STAGE-BY-STAGE BILL OF MATERIALS (SUPPLY ONLY)"
            else -> "STAGE-BY-STAGE BILL OF QUANTITIES & WORKMANSHIP"
        }
        y = drawSectionHeading(canvas, y, scheduleHeading)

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
            val stageTitle = when {
                stageMeta != null -> "Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                stageOrder == 0 -> "Extra Site & Engineering Services"
                else -> stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"
            }
            val stageMetaSubtitle = if (stageMeta != null) {
                "Estimated Duration: ${stageMeta.durationDays} day(s)  •  Target Completion: ${Formatters.formatDate(stageMeta.estimatedCompletionEpoch)}  •  Milestone: ${stageMeta.milestonePercent}%"
            } else {
                "Additional site & engineering scope"
            }
            val stageSubtotal = stageItems.sumOf { entry ->
                if (entry.category == LineItemCategory.DAMAGES_MINUS.name) -entry.totalPrice else entry.totalPrice
            }
            val stageMatTotal = stageItems
                .filter { it.category == LineItemCategory.MATERIAL.name || it.category == LineItemCategory.DAMAGES_PLUS.name }
                .sumOf { it.totalPrice } - stageItems
                .filter { it.category == LineItemCategory.DAMAGES_MINUS.name }
                .sumOf { it.totalPrice }
            val stageLaborTotal = stageItems
                .filter { it.category == LineItemCategory.LABOR.name }
                .sumOf { it.totalPrice }
            val stageServiceTotal = stageItems
                .filter { it.category == LineItemCategory.SERVICE.name }
                .sumOf { it.totalPrice }

            stageSummaryRows.add(stageTitle to stageSubtotal)

            // Ensure Stage Heading (above table) + Table Header + First Item fit cleanly together
            ensureSpace(88f)
            y = drawStageHeadingAboveTable(
                canvas = canvas,
                y = y,
                stageTitle = stageTitle,
                stageSubtitle = stageMetaSubtitle,
                stageSubtotal = stageSubtotal
            )
            y = drawTableHeader(canvas, y)

            stageItems.forEachIndexed { idx, item ->
                val isService = item.category == LineItemCategory.SERVICE.name
                val isLabor = item.category == LineItemCategory.LABOR.name
                val isMinus = item.category == LineItemCategory.DAMAGES_MINUS.name
                val isPlus = item.category == LineItemCategory.DAMAGES_PLUS.name
                val categoryTag = when {
                    isService -> "Site Service"
                    isLabor -> "Workmanship"
                    isPlus -> "Breakage Buffer (+)"
                    isMinus -> "Breakage Deduction (-)"
                    else -> "Material"
                }
                val cleanTitle = stripBrackets(item.name)
                val cleanSpec = stripBrackets(item.specification)
                val sellerBadge = com.example.domain.model.formatLineItemSellerBadge(
                    sellerName = item.sellerName,
                    sellerShopNumber = item.sellerShopNumber,
                    isPriceNegotiable = item.isPriceNegotiable,
                    sellerRating = item.sellerRating
                )
                val fullSpecLine = listOfNotNull(
                    categoryTag,
                    cleanSpec.takeIf { it.isNotBlank() },
                    sellerBadge
                ).joinToString("  •  ")

                val nameLines = measureTextHeight(cleanTitle, 214f, 8.6f)
                val specLines = measureTextHeight(fullSpecLine, 214f, 7.5f)
                val rowHeight = maxOf(28f, nameLines + specLines + 12f)

                val flippedPage = ensureSpace(rowHeight + 8f)
                if (flippedPage) {
                    y = drawStageHeadingAboveTable(
                        canvas = canvas,
                        y = y,
                        stageTitle = "$stageTitle (Continued)",
                        stageSubtitle = "",
                        stageSubtotal = null
                    )
                    y = drawTableHeader(canvas, y)
                }

                val rowRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight)
                drawStyledTableRowBackground(canvas, rowRect, idx)

                val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isMinus) COLOR_DEDUCT else COLOR_INK
                    textSize = 8.6f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val specPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isMinus) COLOR_DEDUCT else COLOR_MUTED
                    textSize = 7.5f
                }
                val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isMinus) COLOR_DEDUCT else COLOR_INK
                    textSize = 8.4f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                }

                drawWrappedText(canvas, cleanTitle, MARGIN_X + 7f, y + 5f, 214f, namePaint)
                drawWrappedText(canvas, fullSpecLine, MARGIN_X + 7f, y + 5f + nameLines + 1.5f, 214f, specPaint)

                val qtyText = "${Formatters.formatQty(item.quantity)} ${item.unit}"
                canvas.drawText(qtyText, MARGIN_X + 326f, y + 17f, numPaint)
                canvas.drawText(Formatters.formatNairaPdf(item.unitPrice), MARGIN_X + 422f, y + 17f, numPaint)
                val totalPrefix = if (isMinus) "-" else ""
                numPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                canvas.drawText(totalPrefix + Formatters.formatNairaPdf(item.totalPrice), PAGE_WIDTH - MARGIN_X - 7f, y + 17f, numPaint)

                drawStyledTableRowBorders(canvas, y, rowHeight)
                y += rowHeight
            }

            ensureSpace(26f)
            y = drawStageSubtotalFooterRow(
                canvas = canvas,
                y = y,
                stageTitle = stageTitle,
                stageSubtotal = stageSubtotal,
                materialsTotal = stageMatTotal,
                laborTotal = stageLaborTotal,
                serviceTotal = stageServiceTotal
            )
            y += 14f
        }

        // Work Schedule & Estimated Conclusion by Stages
        if (details.stages.isNotEmpty()) {
            ensureSpace(88f)
            y = drawSectionHeading(canvas, y, "PROJECT TIMELINE & COMPLETION SCHEDULE")
            val stageRes = drawStageTable(canvas, y, details.stages.sortedBy { it.stageOrder }) { needed ->
                ensureSpace(needed)
                canvas to y
            }
            canvas = stageRes.first
            y = stageRes.second + 14f
        }

        // Stage-by-Stage Totals & Final Grand Total Summary
        y = drawFinancialSummary(details, stageSummaryRows) { needed ->
            ensureSpace(needed)
            canvas to y
        }

        // Notes & Signature Block
        ensureSpace(108f)
        drawTermsAndSignature(canvas, y, stripBrackets(quote.notes), brandBusiness, brandName, brandPhone)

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
        } finally {
            threadPalette.remove()
        }
    }

    fun computeMergedQuoteTotals(orderedQuotes: List<QuotationWithDetails>): MergedQuoteTotalsSummary {
        var mat = 0.0
        var srv = 0.0
        var dmgNet = 0.0
        var labor = 0.0
        var logistics = 0.0
        var grand = 0.0
        var items = 0
        orderedQuotes.forEach { d ->
            val q = d.quotation
            mat += q.materialsSubtotal
            srv += q.servicesSubtotal
            dmgNet += (q.damagesPlusTotal - q.damagesMinusTotal)
            labor += q.laborFee
            logistics += q.logisticsFee
            grand += q.grandTotal
            items += d.items.size
        }
        return MergedQuoteTotalsSummary(
            quoteCount = orderedQuotes.size,
            totalMaterialsNgn = mat,
            totalServicesNgn = srv,
            totalDamagesNetNgn = dmgNet,
            totalWorkmanshipNgn = labor,
            totalLogisticsNgn = logistics,
            grandTotalNgn = grand,
            totalItemsCount = items
        )
    }

    fun generateMergedPdf(
        context: Context,
        orderedQuotes: List<QuotationWithDetails>,
        mergedTitle: String = "Consolidated Multi-Quotation & Final Bill",
        mergedNotes: String = "",
        activeSession: UserSession? = null,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ): File {
        require(orderedQuotes.isNotEmpty()) { "Select at least one quotation to merge." }
        threadPalette.set(PdfPalette.from(pdfStyle))
        try {

        val firstQuote = orderedQuotes.first().quotation
        val sessionBrand = activeSession?.takeIf { !it.isAdmin }
        val brandBusiness = sessionBrand?.businessName?.takeIf { it.isNotBlank() } ?: firstQuote.businessName
        val brandName = sessionBrand?.fullName?.takeIf { it.isNotBlank() } ?: firstQuote.preparedByName
        val brandPhone = sessionBrand?.businessPhone?.takeIf { it.isNotBlank() } ?: firstQuote.businessPhone
        val brandAddress = sessionBrand?.businessAddress?.takeIf { it.isNotBlank() } ?: firstQuote.businessAddress
        val brandRole = sessionBrand?.roleDisplayLabel() ?: "Artisan / Engineer"
        val brandEmail = sessionBrand?.email.orEmpty()

        val now = System.currentTimeMillis()
        val mergeRef = "QR-MRG-${(now / 1000L) % 1_000_000L}"
        val summaryTotals = computeMergedQuoteTotals(orderedQuotes)

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        var y = drawBrandHeader(
            canvas = canvas,
            quoteNumber = mergeRef,
            createdAt = now,
            businessName = brandBusiness,
            artisanName = brandName,
            roleLabel = brandRole,
            businessPhone = brandPhone,
            businessEmail = brandEmail,
            businessAddress = brandAddress
        )

        fun ensureSpace(neededHeight: Float): Boolean {
            if (y + neededHeight > FOOTER_LIMIT_Y) {
                drawPageFooter(canvas, pageNumber, brandBusiness, brandName)
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawContinuationHeader(canvas, mergeRef, brandBusiness)
                return true
            }
            return false
        }

        // Top Consolidated Banner Box
        val cleanDocTitle = stripBrackets(mergedTitle.ifBlank { "Consolidated Multi-Quotation & Final Bill" })
        val headerBoxH = 44f
        val topBoxRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + headerBoxH)
        canvas.drawRoundRect(topBoxRect, 4f, 4f, Paint().apply { color = COLOR_CHARCOAL })
        canvas.drawText(
            "CONSOLIDATED BILL (${orderedQuotes.size} QUOTATIONS IN SEQUENCE)",
            MARGIN_X + 12f,
            y + 16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD2D9")
                textSize = 7.8f
                letterSpacing = 0.08f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        val clippedMainTitle = if (cleanDocTitle.length > 52) cleanDocTitle.take(49) + "..." else cleanDocTitle
        canvas.drawText(
            clippedMainTitle,
            MARGIN_X + 12f,
            y + 33f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11.4f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawText(
            Formatters.formatNairaPdf(summaryTotals.grandTotalNgn),
            PAGE_WIDTH - MARGIN_X - 12f,
            y + 32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12.2f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
        )
        y += headerBoxH + 12f

        // Index Table showing Selection Order #1..#N before individual sections
        ensureSpace(72f)
        y = drawSectionHeading(canvas, y, "ORDERED QUOTATION INDEX")
        val idxHdrH = 20f
        canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + idxHdrH, Paint().apply { color = COLOR_SLATE_DARK })
        val idxHdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val idxHdrRight = Paint(idxHdrPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("ORDER & REF", MARGIN_X + 8f, y + 13f, idxHdrPaint)
        canvas.drawText("CLIENT & TRADE VERTICAL", MARGIN_X + 148f, y + 13f, idxHdrPaint)
        canvas.drawText("AMOUNT (₦)", PAGE_WIDTH - MARGIN_X - 8f, y + 13f, idxHdrRight)
        y += idxHdrH

        orderedQuotes.forEachIndexed { idx, d ->
            val rowH = 22f
            ensureSpace(rowH + 4f)
            val q = d.quotation
            val tradeName = TradeType.entries.find { it.name == q.tradeType }?.shortTitle ?: q.tradeType
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, Paint().apply {
                color = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_SUBTLE
            })
            val refLabel = stripBrackets("#${idx + 1}  •  ${q.quoteNumber}")
            val clientAndTrade = stripBrackets("${q.clientName.ifBlank { "Client" }}  •  $tradeName (${d.items.size} items)")
            val clippedClient = if (clientAndTrade.length > 48) clientAndTrade.take(45) + "..." else clientAndTrade
            canvas.drawText(refLabel, MARGIN_X + 8f, y + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHARCOAL
                textSize = 8.2f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            })
            canvas.drawText(clippedClient, MARGIN_X + 148f, y + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 8.1f
            })
            canvas.drawText(Formatters.formatNairaPdf(q.grandTotal), PAGE_WIDTH - MARGIN_X - 8f, y + 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHARCOAL
                textSize = 8.4f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            })
            val bPaint = Paint().apply { color = COLOR_BORDER; strokeWidth = 0.6f }
            canvas.drawLine(MARGIN_X, y, MARGIN_X, y + rowH, bPaint)
            canvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, bPaint)
            canvas.drawLine(MARGIN_X, y + rowH, PAGE_WIDTH - MARGIN_X, y + rowH, bPaint)
            y += rowH
        }
        y += 14f

        // Render each Quotation sequentially in strict selection order #1..#N
        orderedQuotes.forEachIndexed { idx, details ->
            val orderNo = idx + 1
            val quote = details.quotation
            val (parsedMode, parsedCategory) = QuotationRepository.parseQuoteClassification(
                blockSummaryJson = quote.blockSummaryJson,
                materialsSubtotal = quote.materialsSubtotal
            )
            val tradeTitle = TradeType.entries.find { it.name == quote.tradeType }?.title ?: quote.tradeType
            val customer = details.customerProfile
            val projectTitle = details.project?.title?.takeIf { it.isNotBlank() } ?: quote.title

            ensureSpace(170f)
            val qBandH = 26f
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + qBandH, Paint().apply { color = COLOR_CHARCOAL })
            val leftBandTitle = stripBrackets("QUOTATION #$orderNo  —  ${quote.quoteNumber}  •  $projectTitle")
            val clippedBandTitle = if (leftBandTitle.length > 62) leftBandTitle.take(59) + "..." else leftBandTitle
            canvas.drawText(clippedBandTitle, MARGIN_X + 10f, y + 16.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.0f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            })
            canvas.drawText(Formatters.formatNairaPdf(quote.grandTotal), PAGE_WIDTH - MARGIN_X - 10f, y + 16.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.2f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            })
            y += qBandH + 8f

            y = drawClientAndScopeCard(
                canvas = canvas,
                startY = y,
                tradeTitle = tradeTitle,
                classificationLabel = "${parsedMode.shortLabel} • ${parsedCategory.shortLabel}",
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

            val blockSummary = parseBlockSummary(quote.blockSummaryJson)
            if (blockSummary != null) {
                ensureSpace(88f)
                y = drawBlockDamagesCard(canvas, y, blockSummary)
            }

            val clientChecklist = parseClientChecklist(quote.blockSummaryJson)
            if (clientChecklist.isNotEmpty()) {
                val rowHeights = clientChecklist.map { item ->
                    maxOf(14f, measureTextHeight(item, CONTENT_WIDTH - 40f, 8.2f) + 4f)
                }
                val cardHeight = 36f + rowHeights.sum()
                if (cardHeight < 300f) {
                    ensureSpace(cardHeight + 10f)
                    y = drawClientChecklistCard(canvas, y, clientChecklist, rowHeights)
                }
            }

            val stageLookup = details.stages.associateBy { it.stageOrder }
            val groupedByStage = details.items.groupBy { it.stageOrder }
            val orderedStageKeys = (details.stages.map { it.stageOrder } + groupedByStage.keys)
                .distinct()
                .sortedWith(compareBy { if (it <= 0) Int.MAX_VALUE else it })

            orderedStageKeys.forEach { stageOrder ->
                val stageItems = groupedByStage[stageOrder].orEmpty()
                if (stageItems.isEmpty()) return@forEach

                val stageMeta = stageLookup[stageOrder]
                val stageTitle = when {
                    stageMeta != null -> "Quote #$orderNo • Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                    stageOrder == 0 -> "Quote #$orderNo • Extra Site & Engineering Services"
                    else -> "Quote #$orderNo • ${stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"}"
                }
                val stageMetaSubtitle = if (stageMeta != null) {
                    "Duration: ${stageMeta.durationDays} day(s)  •  Target: ${Formatters.formatDate(stageMeta.estimatedCompletionEpoch)}  •  Milestone: ${stageMeta.milestonePercent}%"
                } else {
                    "Additional site & engineering scope"
                }
                val stageSubtotal = stageItems.sumOf { entry ->
                    if (entry.category == LineItemCategory.DAMAGES_MINUS.name) -entry.totalPrice else entry.totalPrice
                }
                val stageMatTotal = stageItems
                    .filter { it.category == LineItemCategory.MATERIAL.name || it.category == LineItemCategory.DAMAGES_PLUS.name }
                    .sumOf { it.totalPrice } - stageItems
                    .filter { it.category == LineItemCategory.DAMAGES_MINUS.name }
                    .sumOf { it.totalPrice }
                val stageLaborTotal = stageItems
                    .filter { it.category == LineItemCategory.LABOR.name }
                    .sumOf { it.totalPrice }
                val stageServiceTotal = stageItems
                    .filter { it.category == LineItemCategory.SERVICE.name }
                    .sumOf { it.totalPrice }

                ensureSpace(84f)
                y = drawStageHeadingAboveTable(
                    canvas = canvas,
                    y = y,
                    stageTitle = stageTitle,
                    stageSubtitle = stageMetaSubtitle,
                    stageSubtotal = stageSubtotal
                )
                y = drawTableHeader(canvas, y)

                stageItems.forEachIndexed { itemIdx, item ->
                    val isService = item.category == LineItemCategory.SERVICE.name
                    val isLabor = item.category == LineItemCategory.LABOR.name
                    val isMinus = item.category == LineItemCategory.DAMAGES_MINUS.name
                    val isPlus = item.category == LineItemCategory.DAMAGES_PLUS.name
                    val categoryTag = when {
                        isService -> "Site Service"
                        isLabor -> "Workmanship"
                        isPlus -> "Breakage Buffer (+)"
                        isMinus -> "Breakage Deduction (-)"
                        else -> "Material"
                    }
                    val cleanTitle = stripBrackets(item.name)
                    val cleanSpec = stripBrackets(item.specification)
                    val sellerBadge = com.example.domain.model.formatLineItemSellerBadge(
                        sellerName = item.sellerName,
                        sellerShopNumber = item.sellerShopNumber,
                        isPriceNegotiable = item.isPriceNegotiable,
                        sellerRating = item.sellerRating
                    )
                    val fullSpecLine = listOfNotNull(
                        categoryTag,
                        cleanSpec.takeIf { it.isNotBlank() },
                        sellerBadge
                    ).joinToString("  •  ")

                    val nameLines = measureTextHeight(cleanTitle, 214f, 8.6f)
                    val specLines = measureTextHeight(fullSpecLine, 214f, 7.5f)
                    val rowHeight = maxOf(28f, nameLines + specLines + 12f)

                    if (ensureSpace(rowHeight + 8f)) {
                        y = drawStageHeadingAboveTable(
                            canvas = canvas,
                            y = y,
                            stageTitle = "$stageTitle (Continued)",
                            stageSubtitle = "",
                            stageSubtotal = null
                        )
                        y = drawTableHeader(canvas, y)
                    }

                    val rowRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight)
                    drawStyledTableRowBackground(canvas, rowRect, itemIdx)
                    val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isMinus) COLOR_DEDUCT else COLOR_INK
                        textSize = 8.6f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val specPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isMinus) COLOR_DEDUCT else COLOR_MUTED
                        textSize = 7.5f
                    }
                    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (isMinus) COLOR_DEDUCT else COLOR_INK
                        textSize = 8.4f
                        textAlign = Paint.Align.RIGHT
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                    }
                    drawWrappedText(canvas, cleanTitle, MARGIN_X + 7f, y + 5f, 214f, namePaint)
                    drawWrappedText(canvas, fullSpecLine, MARGIN_X + 7f, y + 5f + nameLines + 1.5f, 214f, specPaint)

                    val qtyText = "${Formatters.formatQty(item.quantity)} ${item.unit}"
                    canvas.drawText(qtyText, MARGIN_X + 326f, y + 17f, numPaint)
                    canvas.drawText(Formatters.formatNairaPdf(item.unitPrice), MARGIN_X + 422f, y + 17f, numPaint)
                    val totalPrefix = if (isMinus) "-" else ""
                    numPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    canvas.drawText(totalPrefix + Formatters.formatNairaPdf(item.totalPrice), PAGE_WIDTH - MARGIN_X - 7f, y + 17f, numPaint)

                    drawStyledTableRowBorders(canvas, y, rowHeight)
                    y += rowHeight
                }

                ensureSpace(26f)
                y = drawStageSubtotalFooterRow(
                    canvas = canvas,
                    y = y,
                    stageTitle = stageTitle,
                    stageSubtotal = stageSubtotal,
                    materialsTotal = stageMatTotal,
                    laborTotal = stageLaborTotal,
                    serviceTotal = stageServiceTotal
                )
                y += 10f
            }

            // Per-Quote Footer Total Box
            ensureSpace(34f)
            val qSubH = 26f
            val qSubRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + qSubH)
            canvas.drawRoundRect(qSubRect, 4f, 4f, Paint().apply { color = COLOR_SUBTOTAL_FILL })
            canvas.drawRoundRect(qSubRect, 4f, 4f, Paint().apply {
                color = COLOR_BORDER_STRONG
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            })
            val qBreakSummary = buildString {
                append("QUOTATION #$orderNo SUBTOTAL (${quote.quoteNumber}): ")
                append("Mat ${Formatters.formatNairaPdf(quote.materialsSubtotal)}")
                if (quote.servicesSubtotal > 0) append(" + Srv ${Formatters.formatNairaPdf(quote.servicesSubtotal)}")
                append(" + Labor ${Formatters.formatNairaPdf(quote.laborFee)}")
                if (quote.logisticsFee > 0) append(" + Transport ${Formatters.formatNairaPdf(quote.logisticsFee)}")
            }
            val clippedQBreak = if (qBreakSummary.length > 74) qBreakSummary.take(71) + "..." else qBreakSummary
            canvas.drawText(stripBrackets(clippedQBreak), MARGIN_X + 10f, y + 16.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHARCOAL
                textSize = 8.1f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            })
            canvas.drawText(Formatters.formatNairaPdf(quote.grandTotal), PAGE_WIDTH - MARGIN_X - 10f, y + 16.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHARCOAL
                textSize = 9.4f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            })
            y += qSubH + 16f
        }

        // Consolidated Final Bill Section
        y = drawConsolidatedFinalBill(
            orderedQuotes = orderedQuotes,
            summaryTotals = summaryTotals,
            prepareSpace = { needed ->
                ensureSpace(needed)
                canvas to y
            }
        )

        ensureSpace(108f)
        drawTermsAndSignature(
            canvas = canvas,
            startY = y,
            notes = stripBrackets(mergedNotes),
            businessName = brandBusiness,
            artisanName = brandName,
            phone = brandPhone
        )

        drawPageFooter(canvas, pageNumber, brandBusiness, brandName)
        document.finishPage(page)

        val quotesDir = File(context.filesDir, "quotes").apply { mkdirs() }
        val outFile = File(quotesDir, "${mergeRef}_Consolidated_Bill.pdf")
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
        } finally {
            threadPalette.remove()
        }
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
            putExtra(Intent.EXTRA_SUBJECT, "Quotation PDF: $quoteTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun saveExportToDevicePublicFolder(
        context: Context,
        sourceFile: File,
        displayFileName: String,
        mimeType: String = "application/pdf"
    ): Result<String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/SiteSabi")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore output file.")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: error("Could not open MediaStore output stream.")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                } catch (t: Throwable) {
                    resolver.delete(itemUri, null, null)
                    throw t
                }
                "Saved to Downloads/SiteSabi/$displayFileName"
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
                val targetDir = File(baseDir, "SiteSabi").apply { mkdirs() }
                val destFile = File(targetDir, displayFileName)
                sourceFile.copyTo(destFile, overwrite = true)
                "Saved to SiteSabi/${destFile.name}"
            }
        }
    }

    fun createViewIntent(context: Context, pdfFile: File): Intent {
        val uri = getShareUri(context, pdfFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawStyledTableRowBackground(canvas: Canvas, rowRect: RectF, idx: Int) {
        when (activePalette.preset.tableStyle) {
            PdfTableStyle.SOFT_PILL_ROWS -> {
                val fill = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_SUBTLE
                val inset = RectF(rowRect.left + 1.5f, rowRect.top + 1f, rowRect.right - 1.5f, rowRect.bottom - 1f)
                canvas.drawRoundRect(inset, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
            }
            PdfTableStyle.CLEAN_LINES -> {
                if (idx % 2 == 1) {
                    canvas.drawRect(rowRect, Paint().apply { color = COLOR_SURFACE_SUBTLE })
                }
            }
            PdfTableStyle.BOXED_ZEBRA, PdfTableStyle.FULL_GRID -> {
                canvas.drawRect(rowRect, Paint().apply {
                    color = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_SUBTLE
                })
            }
        }
    }

    private fun drawStyledTableRowBorders(canvas: Canvas, y: Float, rowHeight: Float) {
        val borderPaint = Paint().apply {
            color = COLOR_BORDER
            strokeWidth = 0.6f
        }
        when (activePalette.preset.tableStyle) {
            PdfTableStyle.CLEAN_LINES -> {
                canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
            }
            PdfTableStyle.SOFT_PILL_ROWS -> {
                canvas.drawLine(MARGIN_X + 4f, y + rowHeight, PAGE_WIDTH - MARGIN_X - 4f, y + rowHeight, Paint().apply {
                    color = COLOR_BORDER
                    strokeWidth = 0.45f
                })
            }
            PdfTableStyle.BOXED_ZEBRA -> {
                canvas.drawLine(MARGIN_X, y, MARGIN_X, y + rowHeight, borderPaint)
                canvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
                canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
            }
            PdfTableStyle.FULL_GRID -> {
                canvas.drawLine(MARGIN_X, y, MARGIN_X, y + rowHeight, borderPaint)
                canvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
                canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
                val gridV = Paint().apply { color = COLOR_BORDER; strokeWidth = 0.45f }
                canvas.drawLine(MARGIN_X + 228f, y, MARGIN_X + 228f, y + rowHeight, gridV)
                canvas.drawLine(MARGIN_X + 334f, y, MARGIN_X + 334f, y + rowHeight, gridV)
                canvas.drawLine(MARGIN_X + 430f, y, MARGIN_X + 430f, y + rowHeight, gridV)
            }
        }
    }

    private fun drawStyledGrandTotalBanner(
        canvas: Canvas,
        totalRect: RectF,
        titleText: String,
        subText: String,
        amountText: String
    ) {
        val bannerStyle = activePalette.preset.totalBannerStyle
        when (bannerStyle) {
            PdfTotalBannerStyle.SOLID_PRIMARY -> {
                canvas.drawRoundRect(totalRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CHARCOAL })
                canvas.drawRect(totalRect.left, totalRect.top, totalRect.right, totalRect.top + 3.5f, Paint().apply { color = COLOR_ACCENT })
                canvas.drawText(titleText, totalRect.left + 14f, totalRect.bottom - 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 11.4f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                canvas.drawText(subText, totalRect.left + 14f, totalRect.bottom - 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E5E7EB")
                    textSize = 8.0f
                })
                canvas.drawText(amountText, totalRect.right - 14f, totalRect.bottom - 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 16.5f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                })
            }
            PdfTotalBannerStyle.DOUBLE_BORDER_LIGHT -> {
                canvas.drawRoundRect(totalRect, 4f, 4f, Paint().apply { color = COLOR_SURFACE_SUBTLE })
                canvas.drawRoundRect(totalRect, 4f, 4f, Paint().apply {
                    color = COLOR_CHARCOAL
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f
                })
                val inner = RectF(totalRect.left + 3f, totalRect.top + 3f, totalRect.right - 3f, totalRect.bottom - 3f)
                canvas.drawRoundRect(inner, 2f, 2f, Paint().apply {
                    color = COLOR_ACCENT
                    style = Paint.Style.STROKE
                    strokeWidth = 0.7f
                })
                canvas.drawText(titleText, totalRect.left + 14f, totalRect.bottom - 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHARCOAL
                    textSize = 11.2f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                canvas.drawText(subText, totalRect.left + 14f, totalRect.bottom - 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_MUTED
                    textSize = 8.0f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                canvas.drawText(amountText, totalRect.right - 14f, totalRect.bottom - 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHARCOAL
                    textSize = 16.2f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                })
            }
            PdfTotalBannerStyle.LEFT_ACCENT_CARD -> {
                canvas.drawRoundRect(totalRect, 5f, 5f, Paint().apply { color = COLOR_SUBTOTAL_FILL })
                canvas.drawRoundRect(totalRect, 5f, 5f, Paint().apply {
                    color = COLOR_BORDER_STRONG
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                })
                canvas.drawRect(totalRect.left, totalRect.top, totalRect.left + 6f, totalRect.bottom, Paint().apply { color = COLOR_CHARCOAL })
                canvas.drawText(titleText, totalRect.left + 16f, totalRect.bottom - 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHARCOAL
                    textSize = 11.4f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                canvas.drawText(subText, totalRect.left + 16f, totalRect.bottom - 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_INK
                    textSize = 8.0f
                })
                canvas.drawText(amountText, totalRect.right - 14f, totalRect.bottom - 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHARCOAL
                    textSize = 16.5f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                })
            }
            PdfTotalBannerStyle.OUTLINED_WHITE -> {
                canvas.drawRoundRect(totalRect, 4f, 4f, Paint().apply { color = Color.WHITE })
                canvas.drawRoundRect(totalRect, 4f, 4f, Paint().apply {
                    color = Color.BLACK
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                })
                canvas.drawText(titleText, totalRect.left + 14f, totalRect.bottom - 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 11.6f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                canvas.drawText(subText, totalRect.left + 14f, totalRect.bottom - 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_INK
                    textSize = 8.0f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                })
                canvas.drawText(amountText, totalRect.right - 14f, totalRect.bottom - 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 16.8f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                })
            }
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
        val headerStyle = activePalette.preset.headerStyle
        val bizTitle = stripBrackets(businessName.ifBlank { "ARTISAN WORKSHOP" }).uppercase()
        val contactLine = listOf(businessPhone, businessEmail, businessAddress)
            .filter { it.isNotBlank() }
            .joinToString("  •  ")

        if (headerStyle == PdfHeaderStyle.SOLID_BANNER) {
            val bannerH = 92f
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), bannerH, Paint().apply { color = COLOR_CHARCOAL })
            canvas.drawRect(0f, bannerH, PAGE_WIDTH.toFloat(), bannerH + 4f, Paint().apply { color = COLOR_ACCENT })
            val bizPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val preparedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E5E7EB")
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D1D5DB")
                textSize = 8.2f
            }
            val docLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11.2f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E5E7EB")
                textSize = 8.6f
                textAlign = Paint.Align.RIGHT
            }
            val bizHeight = measureTextHeight(bizTitle, 325f, 16.5f)
            drawWrappedText(canvas, bizTitle, MARGIN_X, 22f, 325f, bizPaint)
            val prepY = minOf(56f, 22f + bizHeight + 4f)
            canvas.drawText("Prepared by: $artisanName ($roleLabel)", MARGIN_X, prepY + 8f, preparedPaint)
            if (contactLine.isNotBlank()) {
                drawWrappedText(canvas, contactLine, MARGIN_X, prepY + 14f, 340f, contactPaint)
            }
            canvas.drawText("OFFICIAL QUOTATION", PAGE_WIDTH - MARGIN_X, 34f, docLabelPaint)
            canvas.drawText("Ref: $quoteNumber", PAGE_WIDTH - MARGIN_X, 50f, refPaint)
            canvas.drawText("Date: ${Formatters.formatDate(createdAt)}", PAGE_WIDTH - MARGIN_X, 64f, refPaint)
            return bannerH + 18f
        }

        val leftOffset = if (headerStyle == PdfHeaderStyle.LEFT_ACCENT_BAR) 10f else 0f
        when (headerStyle) {
            PdfHeaderStyle.TOP_RULE -> {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 5f, Paint().apply { color = COLOR_CHARCOAL })
            }
            PdfHeaderStyle.LEFT_ACCENT_BAR -> {
                canvas.drawRect(MARGIN_X, 18f, MARGIN_X + 4.5f, 80f, Paint().apply { color = COLOR_CHARCOAL })
                canvas.drawRect(MARGIN_X, 76f, MARGIN_X + 4.5f, 80f, Paint().apply { color = COLOR_ACCENT })
            }
            PdfHeaderStyle.DOUBLE_RULE_FORMAL -> {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 3.5f, Paint().apply { color = COLOR_CHARCOAL })
                canvas.drawRect(0f, 6f, PAGE_WIDTH.toFloat(), 7.5f, Paint().apply { color = COLOR_ACCENT })
            }
            PdfHeaderStyle.MINIMAL_HAIRLINE -> {
                canvas.drawLine(MARGIN_X, 14f, PAGE_WIDTH - MARGIN_X, 14f, Paint().apply { color = COLOR_BORDER_STRONG; strokeWidth = 0.8f })
            }
            PdfHeaderStyle.SOLID_BANNER -> Unit
        }

        val bizPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = if (headerStyle == PdfHeaderStyle.MINIMAL_HAIRLINE) 15.5f else 16.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val preparedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val contactPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.4f
        }
        val docLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.8f
            textAlign = Paint.Align.RIGHT
        }

        val bizHeight = measureTextHeight(bizTitle, 320f, bizPaint.textSize)
        drawWrappedText(canvas, bizTitle, MARGIN_X + leftOffset, 22f, 320f, bizPaint)

        val prepY = 22f + bizHeight + 4f
        canvas.drawText("Prepared by: $artisanName ($roleLabel)", MARGIN_X + leftOffset, prepY + 8f, preparedPaint)
        val contactHeight = if (contactLine.isNotBlank()) {
            drawWrappedText(canvas, contactLine, MARGIN_X + leftOffset, prepY + 14f, 335f, contactPaint)
            measureTextHeight(contactLine, 335f, 8.4f)
        } else 0f

        canvas.drawText("OFFICIAL QUOTATION", PAGE_WIDTH - MARGIN_X, 34f, docLabelPaint)
        canvas.drawText("Ref: $quoteNumber", PAGE_WIDTH - MARGIN_X, 50f, refPaint)
        canvas.drawText("Date: ${Formatters.formatDate(createdAt)}", PAGE_WIDTH - MARGIN_X, 64f, refPaint)

        val dividerY = maxOf(84f, prepY + 18f + contactHeight + 6f)
        canvas.drawLine(MARGIN_X, dividerY, PAGE_WIDTH - MARGIN_X, dividerY, Paint().apply {
            color = if (headerStyle == PdfHeaderStyle.MINIMAL_HAIRLINE) COLOR_BORDER_STRONG else COLOR_CHARCOAL
            strokeWidth = if (headerStyle == PdfHeaderStyle.MINIMAL_HAIRLINE) 0.7f else 1.2f
        })
        if (headerStyle == PdfHeaderStyle.DOUBLE_RULE_FORMAL) {
            canvas.drawLine(MARGIN_X, dividerY + 2.5f, PAGE_WIDTH - MARGIN_X, dividerY + 2.5f, Paint().apply {
                color = COLOR_ACCENT
                strokeWidth = 0.9f
            })
            return dividerY + 14f
        }
        return dividerY + 12f
    }

    private fun drawContinuationHeader(canvas: Canvas, quoteNumber: String, businessName: String): Float {
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 3.5f, Paint().apply { color = COLOR_CHARCOAL })
        canvas.drawRect(0f, 3.5f, PAGE_WIDTH.toFloat(), 5f, Paint().apply { color = COLOR_ACCENT })

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.6f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(stripBrackets(businessName.ifBlank { "ARTISAN WORKSHOP" }).uppercase(), MARGIN_X, 24f, titlePaint)
        canvas.drawText("Quotation Ref: $quoteNumber (Cont.)", PAGE_WIDTH - MARGIN_X, 24f, refPaint)
        canvas.drawLine(MARGIN_X, 32f, PAGE_WIDTH - MARGIN_X, 32f, Paint().apply {
            color = COLOR_BORDER_STRONG
            strokeWidth = 0.8f
        })
        return 46f
    }

    private fun drawClientAndScopeCard(
        canvas: Canvas,
        startY: Float,
        tradeTitle: String,
        classificationLabel: String,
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
        val cleanScope = stripBrackets(scopeSummary)
        val cleanDims = stripBrackets(dimensionSummary)
        val metaLine = "$classificationLabel  •  Start: ${Formatters.formatDate(startDateEpoch)}  •  Crew: $workerCount"
        val clientExtraLines = listOfNotNull(
            clientCompany.takeIf { it.isNotBlank() },
            clientPhone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
            clientEmail.takeIf { it.isNotBlank() },
            clientAddress.takeIf { it.isNotBlank() }
        ).joinToString("\n")
        val clientExtraHeight = measureTextHeight(clientExtraLines, 225f, 8.4f)
        val dimTextHeight = measureTextHeight(cleanDims, CONTENT_WIDTH - 92f, 8.3f)
        val scopeHeight = measureTextHeight(cleanScope, 255f, 8.5f)
        val titleHeight = measureTextHeight(title, 255f, 9.5f)
        val metaHeight = measureTextHeight(metaLine, 255f, 8.3f)
        val topSectionHeight = maxOf(clientExtraHeight + 16f, titleHeight + scopeHeight + metaHeight + 20f)
        val boxHeight = maxOf(108f, 44f + topSectionHeight + dimTextHeight + 12f)

        val boxRect = RectF(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + boxHeight)
        canvas.drawRoundRect(boxRect, 4f, 4f, Paint().apply { color = COLOR_SURFACE_SUBTLE })
        canvas.drawRoundRect(boxRect, 4f, 4f, Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 9.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.4f
        }

        canvas.drawText("PREPARED FOR (CLIENT)", MARGIN_X + 12f, startY + 17f, labelPaint)
        canvas.drawText(clientName.ifBlank { "Valued Client" }, MARGIN_X + 12f, startY + 31f, valuePaint)
        if (clientExtraLines.isNotBlank()) {
            drawWrappedText(canvas, clientExtraLines, MARGIN_X + 12f, startY + 36f, 225f, bodyPaint)
        }

        val midX = MARGIN_X + 255f
        canvas.drawText("PROJECT SCOPE ($tradeTitle)".uppercase(), midX, startY + 17f, labelPaint)
        drawWrappedText(canvas, title, midX, startY + 22f, 255f, valuePaint)
        drawWrappedText(canvas, cleanScope, midX, startY + 25f + titleHeight, 255f, bodyPaint)
        drawWrappedText(
            canvas = canvas,
            text = metaLine,
            x = midX,
            y = startY + 29f + titleHeight + scopeHeight,
            maxWidth = 255f,
            paint = bodyPaint
        )

        val dimY = startY + 42f + topSectionHeight
        canvas.drawLine(MARGIN_X + 12f, dimY - 8f, PAGE_WIDTH - MARGIN_X - 12f, dimY - 8f, Paint().apply {
            color = COLOR_BORDER
            strokeWidth = 0.6f
        })
        canvas.drawText("SPECIFICATIONS:", MARGIN_X + 12f, dimY + 7f, labelPaint)
        drawWrappedText(canvas, cleanDims, MARGIN_X + 86f, dimY - 1f, CONTENT_WIDTH - 98f, bodyPaint)

        return startY + boxHeight + 14f
    }

    private fun drawBlockDamagesCard(canvas: Canvas, startY: Float, b: BlockDamageSummary): Float {
        val h = 72f
        val rect = RectF(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + h)
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = COLOR_SURFACE_SUBTLE })
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 9.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 7.9f
        }

        canvas.drawText("BLOCK QUANTITY & BREAKAGE (+/-) ALLOWANCE SUMMARY", MARGIN_X + 12f, startY + 16f, headPaint)
        val colW = CONTENT_WIDTH / 4f
        val cols = listOf(
            ("Exact Wall Need" to "${b.netBlocksRequired} blocks") to "Fdn ${b.foundationBlocks} + Wall ${b.superstructureBlocks}",
            ("Extra Buy Buffer (+)" to "+${b.plusDamagesCount} blocks") to "Offloading & cutting",
            ("Gross Purchase" to "${b.grossRecommendedPurchase} blocks") to "Total blocks to order",
            ("Est. Site Breakage (-)" to "-${b.minusDamagesCount} blocks") to "Net usable: ${b.netUsableAfterDamage}"
        )
        cols.forEachIndexed { idx, triple ->
            val x = MARGIN_X + 12f + (idx * colW)
            canvas.drawText(triple.first.first, x, startY + 33f, subPaint)
            canvas.drawText(triple.first.second, x, startY + 47f, statPaint)
            canvas.drawText(triple.second, x, startY + 60f, subPaint)
        }

        return startY + h + 14f
    }

    private fun drawClientChecklistCard(
        canvas: Canvas,
        startY: Float,
        items: List<String>,
        rowHeights: List<Float>
    ): Float {
        val h = 34f + rowHeights.sum()
        val rect = RectF(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + h)
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = COLOR_SURFACE_SUBTLE })
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 8.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("CLIENT-SUPPLIED MATERIALS READINESS CHECKLIST", MARGIN_X + 12f, startY + 17f, headPaint)

        var rowY = startY + 25f
        items.forEachIndexed { idx, entry ->
            drawChecklistLine(canvas, MARGIN_X + 12f, rowY, entry, CONTENT_WIDTH - 40f)
            rowY += rowHeights[idx]
        }
        return startY + h + 14f
    }

    private fun drawChecklistLine(canvas: Canvas, x: Float, y: Float, text: String, textMaxW: Float) {
        val boxRect = RectF(x, y + 2f, x + 7.5f, y + 9.5f)
        canvas.drawRect(boxRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        })
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.2f
        }
        drawWrappedText(canvas, stripBrackets(text), x + 13f, y, textMaxW, bodyPaint)
    }

    private fun drawSectionHeading(canvas: Canvas, y: Float, text: String): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 9.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(text, MARGIN_X, y + 10f, paint)
        canvas.drawLine(MARGIN_X, y + 15f, PAGE_WIDTH - MARGIN_X, y + 15f, Paint().apply {
            color = COLOR_CHARCOAL
            strokeWidth = 1f
        })
        return y + 24f
    }

    /**
     * Draws each stage title, timeline metadata, and stage subtotal cleanly ABOVE its table—never inside the table.
     */
    private fun drawStageHeadingAboveTable(
        canvas: Canvas,
        y: Float,
        stageTitle: String,
        stageSubtitle: String,
        stageSubtotal: Double?
    ): Float {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 9.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 9.2f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 7.7f
        }

        val subtotalStr = stageSubtotal?.let { "Stage Total: ${Formatters.formatNairaPdf(it)}" }.orEmpty()
        val maxTitleW = if (subtotalStr.isNotBlank()) CONTENT_WIDTH - subtotalPaint.measureText(subtotalStr) - 16f else CONTENT_WIDTH
        var clippedTitle = stripBrackets(stageTitle)
        if (titlePaint.measureText(clippedTitle) > maxTitleW) {
            while (clippedTitle.length > 8 && titlePaint.measureText("$clippedTitle...") > maxTitleW) {
                clippedTitle = clippedTitle.dropLast(1)
            }
            clippedTitle = "$clippedTitle..."
        }

        canvas.drawText(clippedTitle, MARGIN_X, y + 10f, titlePaint)
        if (subtotalStr.isNotBlank()) {
            canvas.drawText(subtotalStr, PAGE_WIDTH - MARGIN_X, y + 10f, subtotalPaint)
        }

        return if (stageSubtitle.isNotBlank()) {
            canvas.drawText(stripBrackets(stageSubtitle), MARGIN_X, y + 21f, subPaint)
            y + 27f
        } else {
            y + 16f
        }
    }

    private fun drawTableHeader(canvas: Canvas, y: Float): Float {
        val h = 21f
        val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h)
        canvas.drawRect(rect, Paint().apply { color = COLOR_SLATE_DARK })

        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(leftPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("ITEM & SPECIFICATION", MARGIN_X + 7f, y + 13.5f, leftPaint)
        canvas.drawText("QTY & UNIT", MARGIN_X + 326f, y + 13.5f, rightPaint)
        canvas.drawText("UNIT PRICE (₦)", MARGIN_X + 422f, y + 13.5f, rightPaint)
        canvas.drawText("LINE TOTAL (₦)", PAGE_WIDTH - MARGIN_X - 7f, y + 13.5f, rightPaint)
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
        canvas.drawRect(rect, Paint().apply { color = COLOR_SUBTOTAL_FILL })

        val borderPaint = Paint().apply {
            color = COLOR_BORDER_STRONG
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, y, MARGIN_X, y + h, borderPaint)
        canvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + h, borderPaint)
        canvas.drawLine(MARGIN_X, y + h, PAGE_WIDTH - MARGIN_X, y + h, borderPaint)

        val parts = buildList {
            if (materialsTotal != 0.0) add("Materials ${Formatters.formatNairaPdf(materialsTotal)}")
            if (laborTotal > 0.0) add("Workmanship ${Formatters.formatNairaPdf(laborTotal)}")
            if (serviceTotal > 0.0) add("Services ${Formatters.formatNairaPdf(serviceTotal)}")
        }.joinToString("  +  ")

        val cleanStage = stripBrackets(stageTitle)
        val leftText = if (parts.isNotBlank()) {
            "$cleanStage Subtotal  ($parts)"
        } else {
            "$cleanStage Subtotal"
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 8.6f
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
        canvas.drawText(clippedLeft, MARGIN_X + 7f, y + 14.5f, labelPaint)
        canvas.drawText(amountStr, PAGE_WIDTH - MARGIN_X - 7f, y + 14.5f, valPaint)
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
        activeCanvas.drawRect(headerRect, Paint().apply { color = COLOR_SLATE_DARK })

        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hRight = Paint(hPaint).apply { textAlign = Paint.Align.RIGHT }

        activeCanvas.drawText("WORK STAGE", MARGIN_X + 8f, y + 13f, hPaint)
        activeCanvas.drawText("DURATION", MARGIN_X + 320f, y + 13f, hRight)
        activeCanvas.drawText("MILESTONE", MARGIN_X + 400f, y + 13f, hRight)
        activeCanvas.drawText("EST. FINISH DATE", PAGE_WIDTH - MARGIN_X - 8f, y + 13f, hRight)
        y += headerH

        stages.forEachIndexed { idx, s ->
            val rowH = 21f
            val nextPos = prepareSpace(rowH + 4f)
            if (nextPos.first !== activeCanvas) {
                activeCanvas = nextPos.first
                y = nextPos.second
            }
            val rowRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH)
            activeCanvas.drawRect(rowRect, Paint().apply { color = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_SUBTLE })

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 8.4f
            }
            val rightPaint = Paint(textPaint).apply {
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            activeCanvas.drawText("${s.stageOrder}. ${stripBrackets(s.stageName)}", MARGIN_X + 8f, y + 14f, textPaint)
            activeCanvas.drawText("${s.durationDays} day(s)", MARGIN_X + 320f, y + 14f, rightPaint)
            activeCanvas.drawText("${s.milestonePercent}%", MARGIN_X + 400f, y + 14f, rightPaint)
            activeCanvas.drawText(Formatters.formatDate(s.estimatedCompletionEpoch), PAGE_WIDTH - MARGIN_X - 8f, y + 14f, rightPaint)

            val borderPaint = Paint().apply {
                color = COLOR_BORDER
                strokeWidth = 0.6f
            }
            activeCanvas.drawLine(MARGIN_X, y, MARGIN_X, y + rowH, borderPaint)
            activeCanvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
            activeCanvas.drawLine(MARGIN_X, y + rowH, PAGE_WIDTH - MARGIN_X, y + rowH, borderPaint)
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
        val (parsedMode, parsedCat) = QuotationRepository.parseQuoteClassification(
            blockSummaryJson = q.blockSummaryJson,
            materialsSubtotal = q.materialsSubtotal
        )
        val isPureLaborOnly = parsedMode == QuoteExecutionMode.LABOR_ONLY && q.materialsSubtotal <= 0.0
        val isMaterialsOnly = parsedMode == QuoteExecutionMode.MATERIALS_ONLY
        val itemizedLaborSum = details.items
            .filter { it.category == LineItemCategory.LABOR.name }
            .sumOf { it.totalPrice }
        val allStagesCombined = stageSummaryRows.sumOf { it.second }
        val laborAdj = q.laborFee - itemizedLaborSum

        val breakdownRows = mutableListOf(
            "All Stages Combined Total" to Formatters.formatNairaPdf(allStagesCombined),
            (if (isPureLaborOnly) "Materials Portion (Client-Supplied)" else "Materials Portion") to Formatters.formatNairaPdf(q.materialsSubtotal)
        )
        if (q.servicesSubtotal > 0) {
            breakdownRows.add("Extra Services Portion" to Formatters.formatNairaPdf(q.servicesSubtotal))
        }
        if (q.damagesPlusTotal > 0 || q.damagesMinusTotal > 0) {
            val netDmg = q.damagesPlusTotal - q.damagesMinusTotal
            val prefix = if (netDmg >= 0) "+" else "-"
            breakdownRows.add("Block Breakage (+/-) Net Adjustment" to "$prefix${Formatters.formatNairaPdf(kotlin.math.abs(netDmg))}")
        }
        val laborLabel = if (isMaterialsOnly) {
            "Labor / Workmanship (Excluded - Materials Only)"
        } else {
            "Workmanship (${q.workerCount} worker(s))"
        }
        breakdownRows.add(laborLabel to Formatters.formatNairaPdf(q.laborFee))
        if (!isMaterialsOnly && kotlin.math.abs(laborAdj) >= 1.0) {
            val adjPrefix = if (laborAdj >= 0) "+" else "-"
            breakdownRows.add("Custom Labor Rate Adjustment" to "$adjPrefix${Formatters.formatNairaPdf(kotlin.math.abs(laborAdj))}")
        }
        breakdownRows.add("Transport & Logistics" to Formatters.formatNairaPdf(q.logisticsFee))

        val stagesHeaderH = if (stageSummaryRows.isNotEmpty()) 20f else 0f
        val stagesHeight = stageSummaryRows.size * 15f
        val dividerGap = if (stageSummaryRows.isNotEmpty()) 10f else 0f
        val breakdownHeight = breakdownRows.size * 16f
        val totalBannerH = 50f
        val boxH = 26f + stagesHeaderH + stagesHeight + dividerGap + breakdownHeight + totalBannerH + 8f

        val (canvas, drawY) = prepareSpace(boxH + 14f)

        val rect = RectF(MARGIN_X, drawY, PAGE_WIDTH - MARGIN_X, drawY + boxH)
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = COLOR_SURFACE_SUBTLE })
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        })

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val stageLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.4f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.6f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.8f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        var rowY = drawY + 18f
        canvas.drawText("STAGE-BY-STAGE TOTALS & FINAL COST SUMMARY", MARGIN_X + 12f, rowY, headingPaint)
        rowY += 16f

        if (stageSummaryRows.isNotEmpty()) {
            stageSummaryRows.forEach { (stageName, stageAmt) ->
                val cleanName = stripBrackets(stageName)
                val clippedStage = if (cleanName.length > 56) cleanName.take(53) + "..." else cleanName
                canvas.drawText(clippedStage, MARGIN_X + 12f, rowY, stageLabelPaint)
                canvas.drawText(Formatters.formatNairaPdf(stageAmt), PAGE_WIDTH - MARGIN_X - 12f, rowY, valPaint)
                rowY += 15f
            }
            canvas.drawLine(MARGIN_X + 12f, rowY - 6f, PAGE_WIDTH - MARGIN_X - 12f, rowY - 6f, Paint().apply {
                color = COLOR_BORDER_STRONG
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

        val totalRect = RectF(MARGIN_X, drawY + boxH - totalBannerH, PAGE_WIDTH - MARGIN_X, drawY + boxH)
        val totalSubText = if (isPureLaborOnly) {
            "Workmanship + Logistics (${parsedCat.shortLabel} • Net Payable)"
        } else {
            "Materials + Workmanship + Logistics (${parsedCat.shortLabel} • Net Payable)"
        }
        drawStyledGrandTotalBanner(
            canvas = canvas,
            totalRect = totalRect,
            titleText = "FINAL GRAND TOTAL (ALL STAGES)",
            subText = totalSubText,
            amountText = Formatters.formatNairaPdf(q.grandTotal)
        )

        return drawY + boxH + 14f
    }

    private fun drawConsolidatedFinalBill(
        orderedQuotes: List<QuotationWithDetails>,
        summaryTotals: MergedQuoteTotalsSummary,
        prepareSpace: (Float) -> Pair<Canvas, Float>
    ): Float {
        val quoteRows = orderedQuotes.mapIndexed { idx, d ->
            val q = d.quotation
            val tradeShort = TradeType.entries.find { it.name == q.tradeType }?.shortTitle ?: q.tradeType
            "#${idx + 1}. ${stripBrackets(q.quoteNumber)}  •  ${stripBrackets(q.clientName.ifBlank { "Client" })} ($tradeShort)" to q.grandTotal
        }
        val categoryRows = mutableListOf(
            "Consolidated Materials Subtotal" to Formatters.formatNairaPdf(summaryTotals.totalMaterialsNgn)
        )
        if (summaryTotals.totalServicesNgn > 0) {
            categoryRows.add("Consolidated Services Subtotal" to Formatters.formatNairaPdf(summaryTotals.totalServicesNgn))
        }
        if (summaryTotals.totalDamagesNetNgn != 0.0) {
            val prefix = if (summaryTotals.totalDamagesNetNgn >= 0) "+" else "-"
            categoryRows.add("Net Breakage Adjustment (+/-)" to "$prefix${Formatters.formatNairaPdf(kotlin.math.abs(summaryTotals.totalDamagesNetNgn))}")
        }
        categoryRows.add("Consolidated Workmanship / Labor" to Formatters.formatNairaPdf(summaryTotals.totalWorkmanshipNgn))
        categoryRows.add("Consolidated Transport & Logistics" to Formatters.formatNairaPdf(summaryTotals.totalLogisticsNgn))

        val quotesHeight = quoteRows.size * 15f
        val dividerGap = 10f
        val catHeight = categoryRows.size * 16f
        val totalBannerH = 54f
        val boxH = 30f + quotesHeight + dividerGap + catHeight + totalBannerH + 10f

        val (canvas, drawY) = prepareSpace(boxH + 14f)
        val rect = RectF(MARGIN_X, drawY, PAGE_WIDTH - MARGIN_X, drawY + boxH)
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = COLOR_SURFACE_SUBTLE })
        canvas.drawRoundRect(rect, 4f, 4f, Paint().apply {
            color = COLOR_CHARCOAL
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        })

        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 9.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.4f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.6f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 8.8f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        var rowY = drawY + 20f
        canvas.drawText("CONSOLIDATED FINAL BILL (${orderedQuotes.size} QUOTATIONS COMBINED)", MARGIN_X + 12f, rowY, headingPaint)
        rowY += 16f

        quoteRows.forEach { (label, amount) ->
            val clipped = if (label.length > 56) label.take(53) + "..." else label
            canvas.drawText(clipped, MARGIN_X + 12f, rowY, linePaint)
            canvas.drawText(Formatters.formatNairaPdf(amount), PAGE_WIDTH - MARGIN_X - 12f, rowY, valPaint)
            rowY += 15f
        }

        canvas.drawLine(MARGIN_X + 12f, rowY - 5f, PAGE_WIDTH - MARGIN_X - 12f, rowY - 5f, Paint().apply {
            color = COLOR_BORDER_STRONG
            strokeWidth = 0.8f
        })
        rowY += 10f

        categoryRows.forEach { (k, v) ->
            canvas.drawText(k, MARGIN_X + 12f, rowY, mutedPaint)
            canvas.drawText(v, PAGE_WIDTH - MARGIN_X - 12f, rowY, valPaint)
            rowY += 16f
        }

        val totalRect = RectF(MARGIN_X, drawY + boxH - totalBannerH, PAGE_WIDTH - MARGIN_X, drawY + boxH)
        drawStyledGrandTotalBanner(
            canvas = canvas,
            totalRect = totalRect,
            titleText = "CONSOLIDATED FINAL GRAND TOTAL",
            subText = "${summaryTotals.quoteCount} Quotation(s) • ${summaryTotals.totalItemsCount} Total BOQ Line Items • Net Payable",
            amountText = Formatters.formatNairaPdf(summaryTotals.grandTotalNgn)
        )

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
            color = COLOR_CHARCOAL
            textSize = 8.4f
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
            color = COLOR_CHARCOAL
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
            color = COLOR_CHARCOAL
            textSize = 7.8f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val leftLabel = stripBrackets("$businessName  •  Prepared by $artisanName")
        val clippedLeft = if (leftLabel.length > 52) leftLabel.take(49) + "..." else leftLabel
        canvas.drawText(clippedLeft, MARGIN_X, y, p)
        canvas.drawText("Powered by SiteSabi  •  Page $pageNumber", PAGE_WIDTH - MARGIN_X, y, pPowered)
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

    private fun stripBrackets(text: String): String {
        return text
            .replace("[", "")
            .replace("]", "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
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
                    val item = stripBrackets(arr.optString(i))
                    if (item.isNotBlank()) add(item)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
