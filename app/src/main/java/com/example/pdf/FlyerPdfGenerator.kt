// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.SubscriptionPaymentConfig
import com.example.domain.model.TradeType
import java.io.File
import java.io.FileOutputStream

data class FlyerVerticalGroup(
    val title: String,
    val trades: List<TradeType>
)

object FlyerPdfGenerator {

    const val FLYER_WHATSAPP_NUMBER = "07043979846"
    const val FLYER_CALL_NUMBER = "07019923947"

    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN_X = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    // Minimal monochrome-slate palette for an authoritative executive flyer (lazy for pure-JVM safety)
    private val COLOR_CHARCOAL by lazy { Color.parseColor("#181C21") }
    private val COLOR_SLATE by lazy { Color.parseColor("#2B323B") }
    private val COLOR_INK by lazy { Color.parseColor("#111418") }
    private val COLOR_MUTED by lazy { Color.parseColor("#525A63") }
    private val COLOR_BORDER by lazy { Color.parseColor("#CFD5DC") }
    private val COLOR_BORDER_STRONG by lazy { Color.parseColor("#8D96A0") }
    private val COLOR_SURFACE by lazy { Color.parseColor("#F6F7F9") }
    private val COLOR_SURFACE_ALT by lazy { Color.parseColor("#ECEFF3") }

    fun allGroupedVerticals(): List<FlyerVerticalGroup> {
        val grouped = listOf(
            FlyerVerticalGroup(
                title = "Pre-Construction & Site Supervision",
                trades = listOf(
                    TradeType.ARCHITECTURE,
                    TradeType.SITE_ENGINEERING,
                    TradeType.SURVEY_GEOTECH
                )
            ),
            FlyerVerticalGroup(
                title = "Structural & Civil Engineering",
                trades = listOf(
                    TradeType.EXCAVATION_CONCRETE,
                    TradeType.BLOCKWORK,
                    TradeType.IRON_BENDING,
                    TradeType.ROOFING_WOOD,
                    TradeType.SCAFFOLD_RENTAL
                )
            ),
            FlyerVerticalGroup(
                title = "Fabrication, Interiors & Finishes",
                trades = listOf(
                    TradeType.PLASTERING,
                    TradeType.PAINTING,
                    TradeType.TILING,
                    TradeType.POP,
                    TradeType.CABINETRY_JOINERY,
                    TradeType.GLASS_CUBICLES,
                    TradeType.ALUMINUM,
                    TradeType.WELDING
                )
            ),
            FlyerVerticalGroup(
                title = "Electrical, Plumbing, Water & HVAC",
                trades = listOf(
                    TradeType.ELECTRICAL,
                    TradeType.PLUMBING,
                    TradeType.BOREHOLE_WATER,
                    TradeType.SOLAR,
                    TradeType.HVAC_AC
                )
            ),
            FlyerVerticalGroup(
                title = "Exterior Works & Smart Security",
                trades = listOf(
                    TradeType.INTERLOCK,
                    TradeType.LANDSCAPING,
                    TradeType.SECURITY_CCTV,
                    TradeType.SMART_ACCESS
                )
            )
        )
        val covered = grouped.flatMap { it.trades }.toSet()
        val remaining = TradeType.entries.filterNot { it in covered }
        return if (remaining.isEmpty()) grouped else grouped + FlyerVerticalGroup("Additional Verticals", remaining)
    }

    fun generateFlyerPdf(
        context: Context,
        paymentConfig: SubscriptionPaymentConfig? = null
    ): File {
        val document = PdfDocument()

        // ========================= PAGE 1: FRONT FACE =========================
        val frontPage = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        drawFrontFace(frontPage.canvas)
        document.finishPage(frontPage)

        // ========================= PAGE 2: BACK FACE ==========================
        val backPage = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
        drawBackFace(backPage.canvas, paymentConfig)
        document.finishPage(backPage)

        val outDir = File(context.cacheDir, "quoteridge_pdfs").apply { mkdirs() }
        val outFile = File(outDir, "Quote_Ridge_Two_Face_Flyer.pdf")
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        return outFile
    }

    private fun drawFrontFace(canvas: Canvas) {
        canvas.drawColor(Color.WHITE)

        // Executive Hero Header Band
        val headerHeight = 148f
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, Paint().apply { color = COLOR_CHARCOAL })
        canvas.drawRect(0f, headerHeight, PAGE_WIDTH.toFloat(), headerHeight + 3f, Paint().apply { color = COLOR_BORDER_STRONG })

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD2D9")
            textSize = 8.4f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("BUILT FOR ARTISANS, CONTRACTORS & SITE ENGINEERS", MARGIN_X, 30f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("QUOTE RIDGE", MARGIN_X, 60f, titlePaint)

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E4E7EB")
            textSize = 10.2f
        }
        drawWrappedText(
            canvas,
            "All-in-One Construction Quotation, Bill of Quantities (BOQ), Site Estimation & Consolidated Final Billing App.",
            MARGIN_X,
            68f,
            CONTENT_WIDTH - 140f,
            subtitlePaint
        )

        // Monochrome Front Badge Box (Top Right)
        val badgeRect = RectF(PAGE_WIDTH - MARGIN_X - 128f, 22f, PAGE_WIDTH - MARGIN_X, 92f)
        canvas.drawRoundRect(badgeRect, 6f, 6f, Paint().apply { color = COLOR_SLATE })
        canvas.drawRoundRect(badgeRect, 6f, 6f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })
        val bigNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val smallLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4D9DF")
            textSize = 7.8f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${TradeType.entries.size}", badgeRect.centerX(), 52f, bigNumPaint)
        canvas.drawText("TRADE VERTICALS", badgeRect.centerX(), 66f, smallLabelPaint)
        canvas.drawText("OFFLINE READY PDF", badgeRect.centerX(), 79f, smallLabelPaint)

        // Pill Strip inside header bottom
        val pillRect = RectF(MARGIN_X, 110f, PAGE_WIDTH - MARGIN_X, 134f)
        canvas.drawRoundRect(pillRect, 4f, 4f, Paint().apply { color = COLOR_SLATE })
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Auto Calculate  •  Manual BOQ  •  Materials + Labor or Labor-Only  •  Merge Quotes Final Bill",
            MARGIN_X + 12f,
            125f,
            pillPaint
        )

        // Section 1: Advantages & Flexibility
        var y = 168f
        y = drawSectionHeading(canvas, y, "KEY ADVANTAGES & BUILT-IN FLEXIBILITY")

        val advantages = listOf(
            "1. Auto Calculate & Guided Steps" to "Enter wall, floor, window, bore, or panel measurements and let Quote Ridge calculate realistic Naira materials, labor stages, and schedules automatically.",
            "2. Manual BOQ Flexibility" to "Prefer custom quantities? Switch to Manual Input and pick directly from your live Material Market Rates and Site Services catalogs.",
            "3. Materials + Labor OR Labor-Only" to "Quote full supply-and-fix contracts or Workmanship-Only jobs. Labor-Only exports a crisp Client Buying Checklist on the client PDF.",
            "4. Fresh Work OR Maintenance" to "Switch between New Construction and Renovation / Repairs so default crew allocations, breakage margins, and line schedules fit the actual job.",
            "5. Merge Multiple Quotes + Final Bill" to "Combine any saved quotations in exact numeric order (1, 2, 3...) into one Master PDF ending with a Consolidated Final Bill.",
            "6. Offline-First + Custom Business Brand" to "Sign in once online and keep drafting, editing, and exporting PDFs offline. Every client PDF stamps your own business name and phone."
        )

        val colGap = 12f
        val cardW = (CONTENT_WIDTH - colGap) / 2f
        val cardH = 82f
        advantages.chunked(2).forEach { pair ->
            pair.forEachIndexed { colIdx, (cardTitle, cardBody) ->
                val left = MARGIN_X + colIdx * (cardW + colGap)
                val rect = RectF(left, y, left + cardW, y + cardH)
                canvas.drawRoundRect(rect, 6f, 6f, Paint().apply { color = COLOR_SURFACE })
                canvas.drawRoundRect(rect, 6f, 6f, Paint().apply {
                    color = COLOR_BORDER
                    style = Paint.Style.STROKE
                    strokeWidth = 0.8f
                })
                // Crisp vertical monochrome left accent rule
                canvas.drawRect(left, y + 6f, left + 3f, y + cardH - 6f, Paint().apply { color = COLOR_CHARCOAL })

                val cTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHARCOAL
                    textSize = 9.0f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val cBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_MUTED
                    textSize = 7.8f
                }
                canvas.drawText(cardTitle, left + 10f, y + 17f, cTitlePaint)
                drawWrappedText(canvas, cardBody, left + 10f, y + 23f, cardW - 18f, cBodyPaint)
            }
            y += cardH + 10f
        }

        y += 6f
        // Section 2: Quick App Guide
        y = drawSectionHeading(canvas, y, "QUICK APP GUIDE — HOW TO USE QUOTE RIDGE IN 6 STEPS")

        val guideSteps = listOf(
            "Step 1 — Sign In Once" to "Log in with the credentials assigned to your business. Offline re-login stays active on your phone without internet.",
            "Step 2 — Pick Draft Mode" to "Tap Draft Quotation on the home screen. Choose Materials + Labor or Labor-Only, then Fresh Work or Maintenance.",
            "Step 3 — Choose Vertical & Build" to "Select your trade vertical, then use guided Next / Back steps to pick Auto Calculate or Manual Input and enter client details.",
            "Step 4 — Review & Export PDF" to "Verify quantities, breakage buffer, workmanship and transport, then preview, print, save, or share a crisp A4 PDF.",
            "Step 5 — Merge Multiple Quotes" to "Open Merge Quotations from the home screen, tap quotes in 1, 2, 3 order, and export one Consolidated Final Bill PDF.",
            "Step 6 — Update Market Catalog" to "Keep local material prices, unit bundles, client contacts, and site project folders up to date from Catalog and Saved Records."
        )

        val guideBoxTop = y
        val rowH = 33f
        val guideBoxHeight = guideSteps.size * rowH + 14f
        val guideRect = RectF(MARGIN_X, guideBoxTop, PAGE_WIDTH - MARGIN_X, guideBoxTop + guideBoxHeight)
        canvas.drawRoundRect(guideRect, 6f, 6f, Paint().apply { color = Color.WHITE })
        canvas.drawRoundRect(guideRect, 6f, 6f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        })

        var stepY = guideBoxTop + 10f
        guideSteps.forEachIndexed { idx, (stTitle, stDesc) ->
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_X + 1f, stepY - 3f, PAGE_WIDTH - MARGIN_X - 1f, stepY + rowH - 5f, Paint().apply {
                    color = COLOR_SURFACE
                })
            }
            val badge = RectF(MARGIN_X + 10f, stepY + 2f, MARGIN_X + 26f, stepY + 18f)
            canvas.drawRoundRect(badge, 3f, 3f, Paint().apply { color = COLOR_CHARCOAL })
            canvas.drawText("${idx + 1}", badge.centerX(), stepY + 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.4f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            })
            val stHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_INK
                textSize = 8.6f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val stDescPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 7.7f
            }
            canvas.drawText(stTitle, MARGIN_X + 34f, stepY + 10f, stHeadPaint)
            drawWrappedText(canvas, stDesc, MARGIN_X + 34f, stepY + 13f, CONTENT_WIDTH - 46f, stDescPaint)
            stepY += rowH
        }

        // Front Face Bottom Call-To-Action Strip
        drawContactFooterBar(
            canvas = canvas,
            pageTag = "FACE 1 OF 2 (FRONT)  •  TURN OVER FOR ALL ${TradeType.entries.size} VERTICALS"
        )
    }

    private fun drawBackFace(canvas: Canvas, paymentConfig: SubscriptionPaymentConfig?) {
        canvas.drawColor(Color.WHITE)

        // Compact Back Header Band
        val headerH = 66f
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerH, Paint().apply { color = COLOR_CHARCOAL })
        canvas.drawRect(0f, headerH, PAGE_WIDTH.toFloat(), headerH + 3f, Paint().apply { color = COLOR_BORDER_STRONG })

        canvas.drawText("COMPLETE TRADE & ENGINEERING COVERAGE", MARGIN_X, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD2D9")
            textSize = 7.6f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        canvas.drawText("ALL ${TradeType.entries.size} SUPPORTED VERTICALS", MARGIN_X, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        canvas.drawText("Pre-Construction, Structural, MEP, Finishes & Exterior Quotations", MARGIN_X, 55f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4D9DF")
            textSize = 8.4f
        })

        var y = 78f
        val groups = allGroupedVerticals()
        val colGap = 10f
        val itemColW = (CONTENT_WIDTH - colGap) / 2f

        groups.forEach { group ->
            // Category Bar
            val catH = 17f
            canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + catH, Paint().apply { color = COLOR_SURFACE_ALT })
            canvas.drawRect(MARGIN_X, y, MARGIN_X + 3.5f, y + catH, Paint().apply { color = COLOR_CHARCOAL })
            canvas.drawText(
                "${group.title.uppercase()} (${group.trades.size})",
                MARGIN_X + 10f,
                y + 11.8f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHARCOAL
                    textSize = 8.0f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )
            y += catH + 4f

            val pairs = group.trades.chunked(2)
            pairs.forEach { rowTrades ->
                val cardH = 27.5f
                rowTrades.forEachIndexed { idx, trade ->
                    val left = MARGIN_X + idx * (itemColW + colGap)
                    val rect = RectF(left, y, left + itemColW, y + cardH)
                    canvas.drawRoundRect(rect, 4f, 4f, Paint().apply { color = Color.WHITE })
                    canvas.drawRoundRect(rect, 4f, 4f, Paint().apply {
                        color = COLOR_BORDER
                        style = Paint.Style.STROKE
                        strokeWidth = 0.65f
                    })
                    val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = COLOR_INK
                        textSize = 8.0f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val scopeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = COLOR_MUTED
                        textSize = 6.9f
                    }
                    val cleanTitle = stripBrackets(trade.title)
                    val clippedTitle = if (cleanTitle.length > 36) cleanTitle.take(33) + "..." else cleanTitle
                    val cleanScope = stripBrackets(trade.subtitle)
                    val clippedScope = if (cleanScope.length > 48) cleanScope.take(45) + "..." else cleanScope
                    canvas.drawText("• $clippedTitle", left + 7f, y + 11f, titleP)
                    canvas.drawText(clippedScope, left + 13f, y + 21.5f, scopeP)
                }
                y += cardH + 3.5f
            }
            y += 4f
        }

        // Subscription & Activation Flexibility Panel (Bottom section cleanly above footer at y = 758f)
        val flexBoxH = 62f
        val maxFlexTop = PAGE_HEIGHT - 84f - flexBoxH - 8f
        val flexTop = y.coerceAtMost(maxFlexTop).coerceAtLeast(y)
        val flexRect = RectF(MARGIN_X, flexTop, PAGE_WIDTH - MARGIN_X, flexTop + flexBoxH)
        canvas.drawRoundRect(flexRect, 6f, 6f, Paint().apply { color = COLOR_SURFACE })
        canvas.drawRoundRect(flexRect, 6f, 6f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        })
        canvas.drawText(
            "FLEXIBLE PLAN PERIODS, VERTICAL STACKS & MULTI-DEVICE CONTROL",
            MARGIN_X + 10f,
            flexTop + 14.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHARCOAL
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        val bankLine = paymentConfig?.takeIf { it.hasBankInfo() }?.let {
            "Bank: ${it.ownerBankName} ${it.ownerAccountNumber} (${it.ownerAccountName})"
        }.orEmpty()
        val flexCopy = buildString {
            append("Subscribe only for the verticals you need, or bundle multiple trades with custom device counts. ")
            append("Choose Per Week, Per Month, Per Year, Custom Days, or combined durations with live plan rate checking.")
            if (bankLine.isNotBlank()) append(" $bankLine.")
        }
        drawWrappedText(
            canvas,
            stripBrackets(flexCopy),
            MARGIN_X + 10f,
            flexTop + 20f,
            CONTENT_WIDTH - 20f,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 7.5f
            }
        )

        drawContactFooterBar(
            canvas = canvas,
            pageTag = "FACE 2 OF 2 (BACK)  •  ALL ${TradeType.entries.size} VERTICALS COVERED"
        )
    }

    private fun drawSectionHeading(canvas: Canvas, y: Float, title: String): Float {
        canvas.drawText(
            title,
            MARGIN_X,
            y + 9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHARCOAL
                textSize = 9.4f
                letterSpacing = 0.05f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawLine(
            MARGIN_X,
            y + 13f,
            PAGE_WIDTH - MARGIN_X,
            y + 13f,
            Paint().apply {
                color = COLOR_BORDER_STRONG
                strokeWidth = 0.9f
            }
        )
        return y + 20f
    }

    private fun drawContactFooterBar(canvas: Canvas, pageTag: String) {
        val barTop = PAGE_HEIGHT - 84f
        val barRect = RectF(MARGIN_X, barTop, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 22f)
        canvas.drawRoundRect(barRect, 6f, 6f, Paint().apply { color = COLOR_CHARCOAL })
        canvas.drawRoundRect(barRect, 6f, 6f, Paint().apply {
            color = COLOR_BORDER_STRONG
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })

        canvas.drawText(
            "START OR RENEW YOUR ACCOUNT TODAY",
            MARGIN_X + 14f,
            barTop + 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD2D9")
                textSize = 7.6f
                letterSpacing = 0.1f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawText(
            "WhatsApp: $FLYER_WHATSAPP_NUMBER    |    Call: $FLYER_CALL_NUMBER",
            MARGIN_X + 14f,
            barTop + 37f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12.6f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
        )
        canvas.drawText(
            pageTag,
            MARGIN_X + 14f,
            barTop + 52f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B8C0C8")
                textSize = 7.4f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint
    ) {
        val clean = stripBrackets(text)
        val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, maxWidth.toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun stripBrackets(text: String): String =
        text.replace("[", "")
            .replace("]", "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
}
