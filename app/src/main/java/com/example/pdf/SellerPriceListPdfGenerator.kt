// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.local.UserSession
import com.example.domain.calculator.DiscountMode
import com.example.domain.calculator.PriceListDraft
import com.example.domain.calculator.SellerPriceListCalculator
import com.example.util.Formatters.formatNaira
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Android A4 PDF exporter & print adapter for Seller Shop Price Lists & Discount Quotes.
 * Uses emerald (#0C5939) & brass (#E5A93C) drafting-studio styling with zero external PDF deps.
 */
object SellerPriceListPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val EMERALD = Color.parseColor("#0C5939")
    private val EMERALD_SOFT = Color.parseColor("#E9F3EE")
    private val BRASS = Color.parseColor("#E5A93C")
    private val BRASS_SOFT = Color.parseColor("#FBF4E4")
    private val INK = Color.parseColor("#102019")
    private val MUTED = Color.parseColor("#54695F")
    private val BORDER = Color.parseColor("#CBD9D1")
    private val RED_SAVE = Color.parseColor("#0C5939")

    fun buildPdfDocument(draft: PriceListDraft, session: UserSession): PdfDocument {
        val computed = SellerPriceListCalculator.compute(draft)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var pageNumber = 1

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val shopName = session.businessName.ifBlank { session.fullName }.ifBlank { "SiteSabi Shop" }
        val shopPhone = session.whatsappNumber.ifBlank { session.businessPhone }
        val shopLoc = listOfNotNull(
            session.shopNumber.takeIf { it.isNotBlank() }?.let { "Shop $it" },
            session.marketOrPlaza.takeIf { it.isNotBlank() },
            session.lga.takeIf { it.isNotBlank() },
            session.state.takeIf { it.isNotBlank() }
        ).joinToString(", ").ifBlank { session.businessAddress }
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())

        fun drawHeader(pNum: Int): Float {
            // Emerald header band
            paint.color = EMERALD
            canvas.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 82f), 12f, 12f, paint)
            // Brass accent bar
            paint.color = BRASS
            canvas.drawRoundRect(RectF(MARGIN, MARGIN + 77f, PAGE_WIDTH - MARGIN, MARGIN + 82f), 2f, 2f, paint)

            paint.color = Color.WHITE
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 18f
            canvas.drawText(shopName.take(36), MARGIN + 16f, MARGIN + 30f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 9.5f
            paint.color = Color.parseColor("#E3EFE9")
            if (shopLoc.isNotBlank()) canvas.drawText(shopLoc.take(58), MARGIN + 16f, MARGIN + 47f, paint)
            if (shopPhone.isNotBlank()) canvas.drawText("Tel / WhatsApp: $shopPhone", MARGIN + 16f, MARGIN + 62f, paint)

            // Right label
            paint.textAlign = Paint.Align.RIGHT
            paint.color = Color.parseColor("#F9D98B")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 10f
            canvas.drawText("PRICE LIST & ESTIMATE", PAGE_WIDTH - MARGIN - 16f, MARGIN + 28f, paint)
            paint.color = Color.WHITE
            paint.textSize = 9.5f
            canvas.drawText(draft.quoteNumber.ifBlank { "DRAFT" }, PAGE_WIDTH - MARGIN - 16f, MARGIN + 45f, paint)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Date: $dateStr • Page $pNum", PAGE_WIDTH - MARGIN - 16f, MARGIN + 61f, paint)
            paint.textAlign = Paint.Align.LEFT
            return MARGIN + 98f
        }

        var y = drawHeader(pageNumber)

        // Title & Customer box
        paint.color = EMERALD_SOFT
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 54f), 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        paint.color = BORDER
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 54f), 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        paint.color = INK
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 12f
        canvas.drawText(draft.title.take(52), MARGIN + 12f, y + 20f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 9f
        paint.color = MUTED
        val custLine = buildString {
            append("Customer: ")
            append(draft.customerName.ifBlank { "Walk-in / General Customer" })
            if (draft.customerPhone.isNotBlank()) append("  •  ${draft.customerPhone}")
        }
        canvas.drawText(custLine.take(78), MARGIN + 12f, y + 35f, paint)
        if (draft.customerAddress.isNotBlank()) {
            canvas.drawText("Delivery: ${draft.customerAddress.take(70)}", MARGIN + 12f, y + 47f, paint)
        } else {
            canvas.drawText("Valid for ${draft.validityDays.coerceAtLeast(1)} day(s) from issue date", MARGIN + 12f, y + 47f, paint)
        }
        y += 68f

        fun drawTableHeader() {
            paint.color = EMERALD
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, paint)
            paint.color = Color.WHITE
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 8.5f
            canvas.drawText("#", MARGIN + 8f, y + 15f, paint)
            canvas.drawText("ITEM / SPECIFICATION", MARGIN + 26f, y + 15f, paint)
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText("QTY", MARGIN + 280f, y + 15f, paint)
            canvas.drawText("UNIT RATE", MARGIN + 358f, y + 15f, paint)
            canvas.drawText("DISCOUNT", MARGIN + 432f, y + 15f, paint)
            canvas.drawText("NET TOTAL", PAGE_WIDTH - MARGIN - 8f, y + 15f, paint)
            paint.textAlign = Paint.Align.LEFT
            y += 24f
        }

        drawTableHeader()

        computed.lines.forEachIndexed { idx, line ->
            if (y > PAGE_HEIGHT - 165f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawHeader(pageNumber)
                drawTableHeader()
            }
            val rowHeight = if (line.item.specification.isNotBlank()) 30f else 22f
            if (idx % 2 == 1) {
                paint.color = Color.parseColor("#F5F8F6")
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, paint)
            }
            paint.color = BORDER
            paint.strokeWidth = 0.5f
            canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, paint)

            paint.color = INK
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 8.5f
            canvas.drawText((idx + 1).toString(), MARGIN + 8f, y + 14f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(line.item.name.take(36), MARGIN + 26f, y + 14f, paint)
            if (line.item.specification.isNotBlank()) {
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = MUTED
                paint.textSize = 7.5f
                canvas.drawText(line.item.specification.take(44), MARGIN + 26f, y + 25f, paint)
            }

            paint.color = INK
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 8.5f
            paint.textAlign = Paint.Align.RIGHT
            val qtyStr = if (line.item.quantity % 1.0 == 0.0) {
                "${line.item.quantity.toInt()} ${line.item.unit}"
            } else {
                "${String.format(Locale.US, "%.1f", line.item.quantity)} ${line.item.unit}"
            }
            canvas.drawText(qtyStr.take(14), MARGIN + 280f, y + 14f, paint)
            canvas.drawText(formatNaira(line.item.unitPrice), MARGIN + 358f, y + 14f, paint)
            paint.color = if (line.discountNgn > 0.0) RED_SAVE else MUTED
            val discText = if (line.discountNgn > 0.0) "-${formatNaira(line.discountNgn)}" else "—"
            canvas.drawText(discText, MARGIN + 432f, y + 14f, paint)
            paint.color = INK
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(formatNaira(line.net), PAGE_WIDTH - MARGIN - 8f, y + 14f, paint)
            paint.textAlign = Paint.Align.LEFT
            y += rowHeight
        }

        y += 14f
        if (y > PAGE_HEIGHT - 190f) {
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = drawHeader(pageNumber)
        }

        // Totals Summary Box (right aligned)
        val boxLeft = PAGE_WIDTH - MARGIN - 255f
        val boxRight = PAGE_WIDTH - MARGIN
        val rows = mutableListOf<Triple<String, String, Int>>()
        rows.add(Triple("Subtotal (Before Discount)", formatNaira(computed.grossSubtotal), INK))
        if (computed.lineDiscountTotal > 0.0) {
            rows.add(Triple("Line Item Discounts", "-${formatNaira(computed.lineDiscountTotal)}", RED_SAVE))
        }
        if (computed.orderDiscountTotal > 0.0) {
            val lbl = if (draft.orderDiscountMode == DiscountMode.PERCENT) {
                "Order Reduction (${String.format(Locale.US, "%.1f", draft.orderDiscountValue)}%)"
            } else {
                "Order Reduction"
            }
            rows.add(Triple(lbl, "-${formatNaira(computed.orderDiscountTotal)}", RED_SAVE))
        }
        if (computed.deliveryFee > 0.0) rows.add(Triple("Delivery / Transport", formatNaira(computed.deliveryFee), INK))
        if (computed.loadingFee > 0.0) rows.add(Triple("Loading / Offloading", formatNaira(computed.loadingFee), INK))
        if (draft.vatEnabled && computed.vatAmount > 0.0) {
            rows.add(Triple("VAT (${String.format(Locale.US, "%.1f", draft.vatRatePercent)}%)", formatNaira(computed.vatAmount), INK))
        }

        val boxHeight = 36f + rows.size * 18f + (if (computed.totalSavingsNgn > 0.0) 20f else 0f)
        paint.color = Color.WHITE
        canvas.drawRoundRect(RectF(boxLeft, y, boxRight, y + boxHeight), 8f, 8f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        paint.color = BORDER
        canvas.drawRoundRect(RectF(boxLeft, y, boxRight, y + boxHeight), 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        var ty = y + 16f
        rows.forEach { (label, value, color) ->
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 9f
            paint.color = MUTED
            canvas.drawText(label, boxLeft + 10f, ty, paint)
            paint.textAlign = Paint.Align.RIGHT
            paint.color = color
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(value, boxRight - 10f, ty, paint)
            paint.textAlign = Paint.Align.LEFT
            ty += 18f
        }
        if (computed.totalSavingsNgn > 0.0) {
            paint.color = BRASS_SOFT
            canvas.drawRect(boxLeft + 2f, ty - 11f, boxRight - 2f, ty + 7f, paint)
            paint.color = Color.parseColor("#7C5106")
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(
                "Total Savings (${String.format(Locale.US, "%.1f", computed.totalSavingsPercent)}%)",
                boxLeft + 10f,
                ty + 1f,
                paint
            )
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(formatNaira(computed.totalSavingsNgn), boxRight - 10f, ty + 1f, paint)
            paint.textAlign = Paint.Align.LEFT
            ty += 20f
        }

        // Grand Total bar
        paint.color = EMERALD
        canvas.drawRoundRect(RectF(boxLeft, ty - 8f, boxRight, ty + 20f), 6f, 6f, paint)
        paint.color = Color.WHITE
        paint.textSize = 10.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("GRAND TOTAL", boxLeft + 10f, ty + 10f, paint)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = Color.parseColor("#F9D98B")
        canvas.drawText(formatNaira(computed.grandTotal), boxRight - 10f, ty + 10f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Terms on the left column
        var ly = y + 12f
        val leftMax = 245f
        paint.color = EMERALD
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TERMS & CONDITIONS", MARGIN, ly, paint)
        ly += 14f
        paint.color = MUTED
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        if (draft.paymentTerms.isNotBlank()) {
            canvas.drawText("Payment: ${draft.paymentTerms.take(44)}", MARGIN, ly, paint)
            ly += 12f
        }
        if (draft.deliveryTerms.isNotBlank()) {
            canvas.drawText("Delivery: ${draft.deliveryTerms.take(44)}", MARGIN, ly, paint)
            ly += 12f
        }
        canvas.drawText("Validity: ${draft.validityDays.coerceAtLeast(1)} day(s) from issue date", MARGIN, ly, paint)
        ly += 12f
        if (draft.notes.isNotBlank()) {
            val chunk1 = draft.notes.take(48)
            val chunk2 = draft.notes.drop(48).take(48)
            canvas.drawText("Note: $chunk1", MARGIN, ly, paint)
            if (chunk2.isNotBlank()) canvas.drawText(chunk2, MARGIN, ly + 11f, paint)
        }

        // Footer
        paint.color = BORDER
        paint.strokeWidth = 0.6f
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 42f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 42f, paint)
        paint.color = MUTED
        paint.textSize = 8f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Generated with SiteSabi  •  $shopName", PAGE_WIDTH / 2f, PAGE_HEIGHT - 28f, paint)
        paint.textAlign = Paint.Align.LEFT

        doc.finishPage(page)
        return doc
    }

    fun printPriceList(context: Context, draft: PriceListDraft, session: UserSession) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "SiteSabi_PriceList_${draft.quoteNumber.ifBlank { "Draft" }}"
        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    if (destination == null) {
                        callback?.onWriteFailed("Unable to open PDF output")
                        return
                    }
                    try {
                        val pdf = buildPdfDocument(draft, session)
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            pdf.writeTo(out)
                        }
                        pdf.close()
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (t: Throwable) {
                        callback?.onWriteFailed(t.message ?: "PDF export failed")
                    }
                }
            },
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
        )
    }
}
