// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.calculator

import com.example.data.local.QuotationEntity
import com.example.data.local.QuotationItemEntity
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.util.Formatters.formatNaira
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

const val SELLER_PRICE_LIST_TRADE_TYPE = "SHOP_PRICE_LIST"
const val NIGERIA_DEFAULT_VAT_PERCENT = 7.5

enum class DiscountMode(val wireValue: String, val label: String) {
    NONE("NONE", "None"),
    PERCENT("PERCENT", "% Off"),
    AMOUNT("AMOUNT", "₦ Off");

    companion object {
        fun fromWire(raw: String?): DiscountMode {
            return entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: NONE
        }
    }
}

data class PriceListLineItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String = "General Building Materials",
    val specification: String = "",
    val unit: String = "piece",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val discountMode: DiscountMode = DiscountMode.NONE,
    val discountValue: Double = 0.0,
    val sellerProductUid: String? = null,
    val isNegotiable: Boolean = false
)

data class PriceListDraft(
    val localId: Long = 0L,
    val quoteNumber: String = "",
    val quoteUid: String = UUID.randomUUID().toString(),
    val title: String = "Shop Price List & Estimate",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val items: List<PriceListLineItem> = emptyList(),
    val orderDiscountMode: DiscountMode = DiscountMode.NONE,
    val orderDiscountValue: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val loadingFee: Double = 0.0,
    val vatEnabled: Boolean = false,
    val vatRatePercent: Double = NIGERIA_DEFAULT_VAT_PERCENT,
    val validityDays: Int = 7,
    val paymentTerms: String = "Cash / Bank Transfer before dispatch",
    val deliveryTerms: String = "Pickup at shop or arrange site delivery",
    val notes: String = "Prices reflect current stock availability and may vary after the validity window."
)

data class ComputedLineTotal(
    val item: PriceListLineItem,
    val gross: Double,
    val discountNgn: Double,
    val net: Double
)

data class ComputedPriceList(
    val lines: List<ComputedLineTotal>,
    val grossSubtotal: Double,
    val lineDiscountTotal: Double,
    val subtotalAfterLineDiscounts: Double,
    val orderDiscountTotal: Double,
    val totalSavingsNgn: Double,
    val totalSavingsPercent: Double,
    val deliveryFee: Double,
    val loadingFee: Double,
    val extraFeesTotal: Double,
    val taxableBase: Double,
    val vatAmount: Double,
    val grandTotal: Double
)

object SellerPriceListCalculator {

    fun computeDiscount(base: Double, mode: DiscountMode, value: Double): Double {
        val safeBase = max(0.0, base)
        val safeVal = max(0.0, value)
        if (safeBase <= 0.0 || safeVal <= 0.0) return 0.0
        val raw = when (mode) {
            DiscountMode.NONE -> 0.0
            DiscountMode.PERCENT -> safeBase * (min(100.0, safeVal) / 100.0)
            DiscountMode.AMOUNT -> safeVal
        }
        return min(safeBase, raw)
    }

    fun compute(draft: PriceListDraft): ComputedPriceList {
        val computedLines = draft.items.map { item ->
            val safeQty = max(0.0, item.quantity)
            val safePrice = max(0.0, item.unitPrice)
            val gross = safeQty * safePrice
            val discount = computeDiscount(gross, item.discountMode, item.discountValue)
            ComputedLineTotal(
                item = item,
                gross = gross,
                discountNgn = discount,
                net = max(0.0, gross - discount)
            )
        }

        val grossSubtotal = computedLines.sumOf { it.gross }
        val lineDiscountTotal = computedLines.sumOf { it.discountNgn }
        val afterLineDiscounts = max(0.0, grossSubtotal - lineDiscountTotal)
        val orderDiscountTotal = computeDiscount(afterLineDiscounts, draft.orderDiscountMode, draft.orderDiscountValue)
        val netItemsSubtotal = max(0.0, afterLineDiscounts - orderDiscountTotal)

        val totalSavingsNgn = lineDiscountTotal + orderDiscountTotal
        val totalSavingsPercent = if (grossSubtotal > 0.0) (totalSavingsNgn / grossSubtotal) * 100.0 else 0.0

        val deliveryFee = max(0.0, draft.deliveryFee)
        val loadingFee = max(0.0, draft.loadingFee)
        val extraFeesTotal = deliveryFee + loadingFee

        val vatRate = if (draft.vatEnabled) max(0.0, min(50.0, draft.vatRatePercent)) else 0.0
        val taxableBase = netItemsSubtotal + extraFeesTotal
        val vatAmount = if (draft.vatEnabled) netItemsSubtotal * (vatRate / 100.0) else 0.0
        val grandTotal = taxableBase + vatAmount

        return ComputedPriceList(
            lines = computedLines,
            grossSubtotal = grossSubtotal,
            lineDiscountTotal = lineDiscountTotal,
            subtotalAfterLineDiscounts = afterLineDiscounts,
            orderDiscountTotal = orderDiscountTotal,
            totalSavingsNgn = totalSavingsNgn,
            totalSavingsPercent = totalSavingsPercent,
            deliveryFee = deliveryFee,
            loadingFee = loadingFee,
            extraFeesTotal = extraFeesTotal,
            taxableBase = taxableBase,
            vatAmount = vatAmount,
            grandTotal = grandTotal
        )
    }

    fun generateListNumber(existingCount: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date(nowMillis))
        val seq = (existingCount + 1).coerceAtLeast(1)
        return "SPL-$year-${seq.toString().padStart(4, '0')}"
    }

    fun encodeMetadataJson(draft: PriceListDraft): String {
        val obj = JSONObject()
        obj.put("schema", "sitesabi_price_list_v1")
        obj.put("orderDiscountMode", draft.orderDiscountMode.wireValue)
        obj.put("orderDiscountValue", draft.orderDiscountValue)
        obj.put("deliveryFee", draft.deliveryFee)
        obj.put("loadingFee", draft.loadingFee)
        obj.put("vatEnabled", draft.vatEnabled)
        obj.put("vatRatePercent", draft.vatRatePercent)
        obj.put("validityDays", draft.validityDays)
        obj.put("paymentTerms", draft.paymentTerms)
        obj.put("deliveryTerms", draft.deliveryTerms)

        val linesArr = JSONArray()
        draft.items.forEach { item ->
            val l = JSONObject()
            l.put("id", item.id)
            l.put("discountMode", item.discountMode.wireValue)
            l.put("discountValue", item.discountValue)
            linesArr.put(l)
        }
        obj.put("lineMeta", linesArr)
        return obj.toString()
    }

    fun toRoomRecords(
        draft: PriceListDraft,
        session: UserSession,
        existingCount: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<QuotationEntity, List<QuotationItemEntity>> {
        val computed = compute(draft)
        val number = draft.quoteNumber.ifBlank { generateListNumber(existingCount, nowMillis) }
        val shopName = session.businessName.ifBlank { session.fullName }.ifBlank { "SiteSabi Shop" }
        val shopPhone = session.whatsappNumber.ifBlank { session.businessPhone }
        val shopAddress = listOfNotNull(
            session.shopNumber.takeIf { it.isNotBlank() },
            session.marketOrPlaza.takeIf { it.isNotBlank() },
            session.lga.takeIf { it.isNotBlank() },
            session.state.takeIf { it.isNotBlank() }
        ).joinToString(", ").ifBlank { session.businessAddress }

        val entity = QuotationEntity(
            id = draft.localId,
            ownerUserId = session.userId,
            quoteNumber = number,
            quoteUid = draft.quoteUid.ifBlank { UUID.randomUUID().toString() },
            tradeType = SELLER_PRICE_LIST_TRADE_TYPE,
            title = draft.title.trim().ifBlank { "Shop Price List" },
            scopeSummary = "${draft.items.size} item(s) • Valid ${draft.validityDays.coerceAtLeast(1)} day(s)",
            dimensionSummary = if (computed.totalSavingsNgn > 0.0) {
                "Saved ${formatNaira(computed.totalSavingsNgn)} (${String.format(Locale.US, "%.1f", computed.totalSavingsPercent)}%)"
            } else {
                "Standard Shop Rate"
            },
            clientName = draft.customerName.trim(),
            clientPhone = draft.customerPhone.trim(),
            clientAddress = draft.customerAddress.trim(),
            preparedByName = session.fullName.ifBlank { shopName },
            businessName = shopName,
            businessPhone = shopPhone,
            businessAddress = shopAddress,
            projectStartDateEpoch = nowMillis,
            workerCount = 1,
            materialsSubtotal = computed.grossSubtotal,
            servicesSubtotal = computed.vatAmount,
            damagesPlusTotal = computed.loadingFee,
            damagesMinusTotal = computed.totalSavingsNgn,
            laborFee = 0.0,
            logisticsFee = computed.deliveryFee,
            grandTotal = computed.grandTotal,
            blockSummaryJson = encodeMetadataJson(draft),
            notes = draft.notes.trim(),
            status = "PRICE_LIST",
            createdAt = nowMillis,
            updatedAt = nowMillis
        )

        val items = computed.lines.mapIndexed { idx, line ->
            QuotationItemEntity(
                quotationId = draft.localId,
                category = line.item.category,
                name = line.item.name.trim(),
                specification = line.item.specification.trim(),
                quantity = max(0.0, line.item.quantity),
                unit = line.item.unit.trim().ifBlank { "piece" },
                unitPrice = max(0.0, line.item.unitPrice),
                totalPrice = line.net,
                stageOrder = idx + 1,
                stageName = if (line.discountNgn > 0.0) {
                    "Disc: ${formatNaira(line.discountNgn)}"
                } else {
                    ""
                },
                sellerUserId = session.userId,
                sellerName = shopName,
                sellerShopNumber = session.shopNumber,
                sellerProductUid = line.item.sellerProductUid,
                isPriceNegotiable = line.item.isNegotiable
            )
        }
        return entity to items
    }

    fun fromRoomRecord(record: QuotationWithDetails): PriceListDraft {
        val q = record.quotation
        var orderMode = DiscountMode.NONE
        var orderVal = 0.0
        var deliveryFee = q.logisticsFee
        var loadingFee = q.damagesPlusTotal
        var vatEnabled = q.servicesSubtotal > 0.0
        var vatRate = NIGERIA_DEFAULT_VAT_PERCENT
        var validityDays = 7
        var paymentTerms = "Cash / Bank Transfer before dispatch"
        var deliveryTerms = "Pickup at shop or arrange site delivery"
        val lineMetaList = mutableListOf<Pair<DiscountMode, Double>>()

        if (!q.blockSummaryJson.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(q.blockSummaryJson)
                orderMode = DiscountMode.fromWire(obj.optString("orderDiscountMode", "NONE"))
                orderVal = obj.optDouble("orderDiscountValue", 0.0)
                deliveryFee = obj.optDouble("deliveryFee", q.logisticsFee)
                loadingFee = obj.optDouble("loadingFee", q.damagesPlusTotal)
                vatEnabled = obj.optBoolean("vatEnabled", vatEnabled)
                vatRate = obj.optDouble("vatRatePercent", NIGERIA_DEFAULT_VAT_PERCENT)
                validityDays = obj.optInt("validityDays", 7).coerceAtLeast(1)
                paymentTerms = obj.optString("paymentTerms", paymentTerms)
                deliveryTerms = obj.optString("deliveryTerms", deliveryTerms)
                val arr = obj.optJSONArray("lineMeta")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val row = arr.optJSONObject(i)
                        if (row != null) {
                            lineMetaList.add(
                                DiscountMode.fromWire(row.optString("discountMode", "NONE")) to
                                    row.optDouble("discountValue", 0.0)
                            )
                        }
                    }
                }
            }
        }

        val items = record.items.sortedBy { it.stageOrder }.mapIndexed { idx, item ->
            val meta = lineMetaList.getOrNull(idx)
            PriceListLineItem(
                id = "${item.id}_${idx}",
                name = item.name,
                category = item.category,
                specification = item.specification,
                unit = item.unit,
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                discountMode = meta?.first ?: DiscountMode.NONE,
                discountValue = meta?.second ?: 0.0,
                sellerProductUid = item.sellerProductUid,
                isNegotiable = item.isPriceNegotiable == true
            )
        }

        return PriceListDraft(
            localId = q.id,
            quoteNumber = q.quoteNumber,
            quoteUid = q.quoteUid,
            title = q.title,
            customerName = q.clientName,
            customerPhone = q.clientPhone,
            customerAddress = q.clientAddress,
            items = items,
            orderDiscountMode = orderMode,
            orderDiscountValue = orderVal,
            deliveryFee = deliveryFee,
            loadingFee = loadingFee,
            vatEnabled = vatEnabled,
            vatRatePercent = vatRate,
            validityDays = validityDays,
            paymentTerms = paymentTerms,
            deliveryTerms = deliveryTerms,
            notes = q.notes
        )
    }

    fun buildShareText(
        draft: PriceListDraft,
        session: UserSession,
        includeHeaderTag: Boolean = true
    ): String {
        val computed = compute(draft)
        val shopName = session.businessName.ifBlank { session.fullName }.ifBlank { "SiteSabi Shop" }
        val shopPhone = session.whatsappNumber.ifBlank { session.businessPhone }
        val location = listOfNotNull(
            session.shopNumber.takeIf { it.isNotBlank() }?.let { "Shop $it" },
            session.marketOrPlaza.takeIf { it.isNotBlank() },
            session.lga.takeIf { it.isNotBlank() },
            session.state.takeIf { it.isNotBlank() }
        ).joinToString(", ")

        return buildString {
            if (includeHeaderTag) appendLine("*PRICE LIST / QUOTATION — $shopName*")
            if (draft.quoteNumber.isNotBlank()) appendLine("Ref: ${draft.quoteNumber}")
            if (draft.title.isNotBlank()) appendLine("Title: ${draft.title}")
            if (location.isNotBlank()) appendLine("Location: $location")
            if (shopPhone.isNotBlank()) appendLine("Contact: $shopPhone")
            if (draft.customerName.isNotBlank()) {
                appendLine("Prepared for: ${draft.customerName}${if (draft.customerPhone.isNotBlank()) " (${draft.customerPhone})" else ""}")
            }
            if (draft.customerAddress.isNotBlank()) appendLine("Delivery Address: ${draft.customerAddress}")
            appendLine("────────────────────────")
            computed.lines.forEachIndexed { idx, line ->
                val qtyTxt = if (line.item.quantity % 1.0 == 0.0) {
                    line.item.quantity.toInt().toString()
                } else {
                    String.format(Locale.US, "%.2f", line.item.quantity)
                }
                append("${idx + 1}. ${line.item.name}")
                if (line.item.specification.isNotBlank()) append(" (${line.item.specification})")
                appendLine()
                append("   $qtyTxt ${line.item.unit} × ${formatNaira(line.item.unitPrice)} = ${formatNaira(line.gross)}")
                if (line.discountNgn > 0.0) {
                    append("  [Less ${formatNaira(line.discountNgn)} -> ${formatNaira(line.net)}]")
                }
                appendLine()
            }
            appendLine("────────────────────────")
            appendLine("Subtotal (Before Discount): ${formatNaira(computed.grossSubtotal)}")
            if (computed.lineDiscountTotal > 0.0) {
                appendLine("Item Discounts: -${formatNaira(computed.lineDiscountTotal)}")
            }
            if (computed.orderDiscountTotal > 0.0) {
                val lbl = if (draft.orderDiscountMode == DiscountMode.PERCENT) {
                    "Order Reduction (${String.format(Locale.US, "%.1f", draft.orderDiscountValue)}%)"
                } else {
                    "Order Reduction"
                }
                appendLine("$lbl: -${formatNaira(computed.orderDiscountTotal)}")
            }
            if (computed.totalSavingsNgn > 0.0) {
                appendLine("*TOTAL SAVINGS: ${formatNaira(computed.totalSavingsNgn)} (${String.format(Locale.US, "%.1f", computed.totalSavingsPercent)}%)*")
            }
            if (computed.deliveryFee > 0.0) appendLine("Delivery Fee: ${formatNaira(computed.deliveryFee)}")
            if (computed.loadingFee > 0.0) appendLine("Loading / Offloading: ${formatNaira(computed.loadingFee)}")
            if (draft.vatEnabled && computed.vatAmount > 0.0) {
                appendLine("VAT (${String.format(Locale.US, "%.1f", draft.vatRatePercent)}%): ${formatNaira(computed.vatAmount)}")
            }
            appendLine("*GRAND TOTAL: ${formatNaira(computed.grandTotal)}*")
            appendLine("────────────────────────")
            appendLine("Valid for: ${draft.validityDays.coerceAtLeast(1)} day(s)")
            if (draft.paymentTerms.isNotBlank()) appendLine("Payment: ${draft.paymentTerms}")
            if (draft.deliveryTerms.isNotBlank()) appendLine("Delivery: ${draft.deliveryTerms}")
            if (draft.notes.isNotBlank()) appendLine("Note: ${draft.notes}")
            appendLine("Generated with SiteSabi")
        }.trim()
    }
}
