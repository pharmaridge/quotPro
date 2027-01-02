// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.domain.calculator.DiscountMode
import com.example.domain.calculator.PriceListDraft
import com.example.domain.calculator.PriceListLineItem
import com.example.domain.calculator.SellerPriceListCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SellerPriceListCalculatorTest {

    @Test
    fun calculatesLineAndOrderDiscountsWithFeesAndVat() {
        val draft = PriceListDraft(
            title = "Site Cement & Steel",
            items = listOf(
                PriceListLineItem(
                    name = "Dangote Cement 50kg",
                    quantity = 10.0,
                    unit = "bag",
                    unitPrice = 9500.0,
                    discountMode = DiscountMode.PERCENT,
                    discountValue = 10.0 // 9,500 off -> 85,500
                ),
                PriceListLineItem(
                    name = "12mm Iron Rod",
                    quantity = 5.0,
                    unit = "length",
                    unitPrice = 12000.0,
                    discountMode = DiscountMode.AMOUNT,
                    discountValue = 5000.0 // 5,000 off -> 55,000
                )
            ),
            orderDiscountMode = DiscountMode.AMOUNT,
            orderDiscountValue = 5500.0, // after line disc 140,500 -> 135,000
            deliveryFee = 8000.0,
            loadingFee = 2000.0,
            vatEnabled = true,
            vatRatePercent = 7.5 // 7.5% of 135,000 = 10,125
        )

        val result = SellerPriceListCalculator.compute(draft)
        assertEquals(155_000.0, result.grossSubtotal, 0.01)
        assertEquals(14_500.0, result.lineDiscountTotal, 0.01)
        assertEquals(140_500.0, result.subtotalAfterLineDiscounts, 0.01)
        assertEquals(5_500.0, result.orderDiscountTotal, 0.01)
        assertEquals(20_000.0, result.totalSavingsNgn, 0.01)
        assertEquals(10_000.0, result.extraFeesTotal, 0.01)
        assertEquals(10_125.0, result.vatAmount, 0.01)
        assertEquals(155_125.0, result.grandTotal, 0.01)
        assertTrue(result.totalSavingsPercent > 12.8 && result.totalSavingsPercent < 13.0)
    }

    @Test
    fun clampsDiscountsAtLineAndOrderGross() {
        val draft = PriceListDraft(
            items = listOf(
                PriceListLineItem(
                    name = "Binding Wire",
                    quantity = 2.0,
                    unit = "roll",
                    unitPrice = 1000.0,
                    discountMode = DiscountMode.AMOUNT,
                    discountValue = 99999.0
                )
            ),
            orderDiscountMode = DiscountMode.PERCENT,
            orderDiscountValue = 150.0
        )

        val result = SellerPriceListCalculator.compute(draft)
        assertEquals(2000.0, result.grossSubtotal, 0.01)
        assertEquals(2000.0, result.lineDiscountTotal, 0.01)
        assertEquals(0.0, result.orderDiscountTotal, 0.01)
        assertEquals(0.0, result.grandTotal, 0.01)
    }

    @Test
    fun metadataJsonRoundTripPreservesTermsAndModes() {
        val draft = PriceListDraft(
            items = listOf(
                PriceListLineItem(
                    name = "Tiles",
                    quantity = 4.0,
                    unitPrice = 14000.0,
                    discountMode = DiscountMode.PERCENT,
                    discountValue = 5.0
                )
            ),
            orderDiscountMode = DiscountMode.AMOUNT,
            orderDiscountValue = 1200.0,
            vatEnabled = true,
            validityDays = 14,
            paymentTerms = "50% deposit",
            deliveryTerms = "Site drop-off"
        )
        val json = SellerPriceListCalculator.encodeMetadataJson(draft)
        assertTrue(json.contains("\"schema\":\"sitesabi_price_list_v1\""))
        assertTrue(json.contains("\"orderDiscountMode\":\"AMOUNT\""))
        assertTrue(json.contains("\"validityDays\":14"))
        assertTrue(json.contains("50% deposit"))
    }
}
