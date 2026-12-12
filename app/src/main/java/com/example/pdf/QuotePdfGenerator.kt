// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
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

object QuotePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val FOOTER_LIMIT_Y = 788f

    // Mature, restrained monochrome-slate executive palette
    private val COLOR_CHARCOAL = Color.parseColor("#1C2127")
    private val COLOR_SLATE_DARK = Color.parseColor("#2B323B")
    private val COLOR_INK = Color.parseColor("#111418")
    private val COLOR_MUTED = Color.parseColor("#555D66")
    private val COLOR_BORDER = Color.parseColor("#D4D9DF")
    private val COLOR_BORDER_STRONG = Color.parseColor("#9AA3AE")
    private val COLOR_SURFACE_SUBTLE = Color.parseColor("#F6F7F9")
    private val COLOR_SUBTOTAL_FILL = Color.parseColor("#ECEFF3")
    private val COLOR_DEDUCT = Color.parseColor("#7A2E2E")

    fun generatePdf(
        context: Context,
        details: QuotationWithDetails,
        activeSession: UserSession?
    ): File {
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
        val scheduleHeading = if (parsedMode == QuoteExecutionMode.LABOR_ONLY && quote.materialsSubtotal <= 0.0) {
            "STAGE-BY-STAGE WORKMANSHIP SCHEDULE"
        } else {
            "STAGE-BY-STAGE BILL OF QUANTITIES & WORKMANSHIP"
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
                val fullSpecLine = if (cleanSpec.isNotBlank()) "$categoryTag  •  $cleanSpec" else categoryTag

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
                val bgPaint = Paint().apply {
                    color = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_SUBTLE
                }
                canvas.drawRect(rowRect, bgPaint)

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

                val borderPaint = Paint().apply {
                    color = COLOR_BORDER
                    strokeWidth = 0.6f
                }
                // Crisp outer table borders & bottom row divider
                canvas.drawLine(MARGIN_X, y, MARGIN_X, y + rowHeight, borderPaint)
                canvas.drawLine(PAGE_WIDTH - MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
                canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)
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

    fun createSharePngIntent(context: Context, pngFile: File, quoteTitle: String): Intent {
        val uri = getShareUri(context, pngFile)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Quotation Image: $quoteTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun renderPdfToStitchedPngFile(
        context: Context,
        pdfFile: File,
        quoteNumber: String
    ): File {
        val quotesDir = File(context.filesDir, "quotes").apply { mkdirs() }
        val safeRef = quoteNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outPng = File(quotesDir, "$safeRef.png")

        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount.coerceAtLeast(1)
                val targetWidth = 1240 // Sharp A4 PNG width at ~150 dpi without OOM on long quotes
                val gapPx = 12
                val maxCanvasHeight = 14000
                var firstPageAspect = PAGE_HEIGHT.toFloat() / PAGE_WIDTH.toFloat()
                renderer.openPage(0).use { first ->
                    if (first.width > 0) {
                        firstPageAspect = first.height.toFloat() / first.width.toFloat()
                    }
                }
                val tentativePageHeight = (targetWidth * firstPageAspect).toInt().coerceAtLeast(400)
                val totalDesiredHeight = (tentativePageHeight * count) + (gapPx * (count - 1))
                val scaleDown = if (totalDesiredHeight > maxCanvasHeight) {
                    maxCanvasHeight.toFloat() / totalDesiredHeight.toFloat()
                } else 1f
                val outW = (targetWidth * scaleDown).toInt().coerceAtLeast(640)
                val pageH = (tentativePageHeight * scaleDown).toInt().coerceAtLeast(320)
                val totalH = (pageH * count) + (gapPx * (count - 1))

                val combined = Bitmap.createBitmap(outW, totalH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(combined)
                canvas.drawColor(Color.WHITE)

                val dividerPaint = Paint().apply {
                    color = COLOR_BORDER_STRONG
                    strokeWidth = 2f
                }

                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val pageBmp = Bitmap.createBitmap(outW, pageH, Bitmap.Config.ARGB_8888)
                        pageBmp.eraseColor(Color.WHITE)
                        page.render(pageBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val topY = i * (pageH + gapPx)
                        canvas.drawBitmap(pageBmp, 0f, topY.toFloat(), null)
                        pageBmp.recycle()
                        if (i < count - 1) {
                            val sepY = topY + pageH + (gapPx / 2f)
                            canvas.drawLine(0f, sepY, outW.toFloat(), sepY, dividerPaint)
                        }
                    }
                }

                FileOutputStream(outPng).use { fos ->
                    combined.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                combined.recycle()
            }
        }
        return outPng
    }

    fun saveExportToDevicePublicFolder(
        context: Context,
        sourceFile: File,
        displayFileName: String,
        mimeType: String
    ): Result<String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val isImage = mimeType.startsWith("image/")
                val collectionUri = if (isImage) {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI
                }
                val relativeSubdir = if (isImage) {
                    "${Environment.DIRECTORY_PICTURES}/Quote Ridge"
                } else {
                    "${Environment.DIRECTORY_DOWNLOADS}/Quote Ridge"
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayFileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativeSubdir)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(collectionUri, values)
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
                if (isImage) "Saved to Pictures/Quote Ridge/$displayFileName" else "Saved to Downloads/Quote Ridge/$displayFileName"
            } else {
                val baseDir = context.getExternalFilesDir(
                    if (mimeType.startsWith("image/")) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOCUMENTS
                ) ?: context.filesDir
                val targetDir = File(baseDir, "Quote Ridge").apply { mkdirs() }
                val destFile = File(targetDir, displayFileName)
                sourceFile.copyTo(destFile, overwrite = true)
                "Saved to Quote Ridge/${destFile.name}"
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
        // Executive white letterhead with sleek top charcoal bar rule
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 5f, Paint().apply { color = COLOR_CHARCOAL })

        val bizPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = 16.5f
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

        val bizTitle = stripBrackets(businessName.ifBlank { "ARTISAN WORKSHOP" }).uppercase()
        val bizHeight = measureTextHeight(bizTitle, 330f, 16.5f)
        drawWrappedText(canvas, bizTitle, MARGIN_X, 22f, 330f, bizPaint)

        val prepY = 22f + bizHeight + 4f
        canvas.drawText("Prepared by: $artisanName ($roleLabel)", MARGIN_X, prepY + 8f, preparedPaint)
        val contactLine = listOf(businessPhone, businessEmail, businessAddress)
            .filter { it.isNotBlank() }
            .joinToString("  •  ")
        val contactHeight = if (contactLine.isNotBlank()) {
            drawWrappedText(canvas, contactLine, MARGIN_X, prepY + 14f, 345f, contactPaint)
            measureTextHeight(contactLine, 345f, 8.4f)
        } else 0f

        canvas.drawText("OFFICIAL QUOTATION", PAGE_WIDTH - MARGIN_X, 34f, docLabelPaint)
        canvas.drawText("Ref: $quoteNumber", PAGE_WIDTH - MARGIN_X, 50f, refPaint)
        canvas.drawText("Date: ${Formatters.formatDate(createdAt)}", PAGE_WIDTH - MARGIN_X, 64f, refPaint)

        val dividerY = maxOf(84f, prepY + 18f + contactHeight + 6f)
        canvas.drawLine(MARGIN_X, dividerY, PAGE_WIDTH - MARGIN_X, dividerY, Paint().apply {
            color = COLOR_CHARCOAL
            strokeWidth = 1.2f
        })
        return dividerY + 12f
    }

    private fun drawContinuationHeader(canvas: Canvas, quoteNumber: String, businessName: String): Float {
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 3.5f, Paint().apply { color = COLOR_CHARCOAL })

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
        breakdownRows.add("Workmanship (${q.workerCount} worker(s))" to Formatters.formatNairaPdf(q.laborFee))
        if (kotlin.math.abs(laborAdj) >= 1.0) {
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
        canvas.drawRoundRect(totalRect, 4f, 4f, Paint().apply { color = Color.WHITE })
        canvas.drawRoundRect(totalRect, 4f, 4f, Paint().apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        })
        val totalLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalSubLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            textSize = 8.0f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 16.8f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val totalSubText = if (isPureLaborOnly) {
            "Workmanship + Logistics (${parsedCat.shortLabel} • Net Payable)"
        } else {
            "Materials + Workmanship + Logistics (${parsedCat.shortLabel} • Net Payable)"
        }
        canvas.drawText("FINAL GRAND TOTAL (ALL STAGES)", MARGIN_X + 14f, drawY + boxH - 27f, totalLabel)
        canvas.drawText(totalSubText, MARGIN_X + 14f, drawY + boxH - 13f, totalSubLabel)
        canvas.drawText(Formatters.formatNairaPdf(q.grandTotal), PAGE_WIDTH - MARGIN_X - 14f, drawY + boxH - 18f, totalVal)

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
