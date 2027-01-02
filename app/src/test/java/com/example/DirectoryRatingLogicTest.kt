// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.domain.calculator.QuotationCalculator
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.LineItemCategory
import com.example.domain.model.ManualDraftRow
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.RatingTargetType
import com.example.domain.model.TradeType
import com.example.domain.model.DirectoryProvider
import com.example.domain.model.checkSingleRatingOwnershipConflict
import com.example.domain.model.formatDistanceKm
import com.example.domain.model.formatLineItemSellerBadge
import com.example.domain.model.haversineDistanceKm
import com.example.domain.model.ratingTargetKey
import com.example.domain.model.sortMarketProductsForPicker
import com.example.domain.model.sortProvidersByTierAndDistance
import com.example.domain.model.validateRatingSubmission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectoryRatingLogicTest {

    private fun product(
        uid: String,
        name: String,
        price: Double,
        available: Boolean = true,
        qty: Int = 10,
        prodAvg: Double = 0.0,
        prodCount: Int = 0,
        sellerAvg: Double = 0.0,
        sellerCount: Int = 0
    ) = DirectoryMarketProduct(
        productUid = uid,
        sellerUserId = "sel-$uid",
        sellerBusinessName = "Shop $uid",
        shopNumber = "A-$uid",
        name = name,
        category = "Plumbing",
        priceNgn = price,
        isAvailable = available,
        stockQuantity = qty,
        productAvgRating = prodAvg,
        productRatingCount = prodCount,
        sellerAvgRating = sellerAvg,
        sellerRatingCount = sellerCount
    )

    @Test
    fun sortMarketProductsRanksInStockBestRatedThenCheapest() {
        val list = listOf(
            product("out", "Cement Out", price = 5000.0, available = false, qty = 0, prodAvg = 5.0, prodCount = 20),
            product("cheapLow", "Cement Cheap Low", price = 6000.0, prodAvg = 3.0, prodCount = 4),
            product("bestExp", "Cement Top Pricey", price = 8200.0, prodAvg = 4.8, prodCount = 5),
            product("bestCheap", "Cement Top Cheap", price = 7800.0, prodAvg = 4.8, prodCount = 2),
            product("sellerFallback", "Cement Fallback", price = 7000.0, sellerAvg = 4.5, sellerCount = 6)
        )

        val best = sortMarketProductsForPicker(list, MarketProductSortMode.BEST_VALUE)
        assertEquals(
            listOf("bestCheap", "bestExp", "sellerFallback", "cheapLow", "out"),
            best.map { it.productUid }
        )

        val cheapest = sortMarketProductsForPicker(list, MarketProductSortMode.CHEAPEST)
        assertEquals("cheapLow", cheapest.first().productUid)
        assertEquals("out", cheapest.last().productUid)

        val highest = sortMarketProductsForPicker(list, MarketProductSortMode.HIGHEST_RATED)
        assertEquals("bestExp", highest.first().productUid) // tie 4.8 broken by rating count 5 > 2
        assertEquals("out", highest.last().productUid)
    }

    @Test
    fun formatLineItemSellerBadgeIncludesShopRatingAndNegotiability() {
        assertNull(formatLineItemSellerBadge(null, null, null, null))
        assertNull(formatLineItemSellerBadge("  ", "B-1", null, 4.5))

        val neg = formatLineItemSellerBadge("Bala Supplies", "A-12B", true, 4.75)
        assertEquals("Seller: Bala Supplies (Shop A-12B) • 4.8★ • Negotiable", neg)

        val fixed = formatLineItemSellerBadge("Grace Hardware", "", false, null)
        assertEquals("Seller: Grace Hardware • Fixed Price", fixed)
    }

    @Test
    fun validateRatingSubmissionRejectsInvalidInputs() {
        assertNotNull(validateRatingSubmission("abc", "Ada", 5))
        assertNotNull(validateRatingSubmission("device-123456", "A", 5))
        assertNotNull(validateRatingSubmission("device-123456", "Ada", 0))
        assertNotNull(validateRatingSubmission("device-123456", "Ada", 6))
        assertNotNull(validateRatingSubmission("device-123456", "Ada", 4, "x".repeat(501)))
        assertNull(validateRatingSubmission("device-123456", "Ada O.", 5, "Prompt delivery"))
    }

    @Test
    fun calculateManualDraftPreservesSellerAttributionFields() {
        val row = ManualDraftRow(
            category = LineItemCategory.MATERIAL,
            name = "PVC Pipe 4 inch",
            unit = "length",
            quantity = 12.0,
            unitPrice = 4800.0,
            sellerUserId = "sel-99",
            sellerName = "Bala Supplies",
            sellerShopNumber = "A-14B",
            sellerProductUid = "prod-pvc-4",
            isPriceNegotiable = true,
            sellerRating = 4.6
        )
        val draft = QuotationCalculator.calculateManualDraft(
            tradeType = TradeType.PLUMBING,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            workCategory = QuoteWorkCategory.CONSTRUCTION,
            manualRows = listOf(row),
            startDateEpoch = 1735344000000L,
            workerCount = 2,
            logisticsFee = 5000.0
        )
        val item = draft.lineItems.first { it.name == "PVC Pipe 4 inch" }
        assertEquals("sel-99", item.sellerUserId)
        assertEquals("Bala Supplies", item.sellerName)
        assertEquals("A-14B", item.sellerShopNumber)
        assertEquals("prod-pvc-4", item.sellerProductUid)
        assertTrue(item.isPriceNegotiable == true)
        assertEquals(4.6, item.sellerRating!!, 0.01)
    }

    @Test
    fun singleRatingOwnershipConflictEnforcesStrictUserAndDeviceRules() {
        // Guest updating guest row or new row -> allowed
        assertNull(checkSingleRatingOwnershipConflict(existingOwnerUserId = null, currentUserId = null))
        assertNull(checkSingleRatingOwnershipConflict(existingOwnerUserId = "  ", currentUserId = null))

        // Signed-in user claiming guest row or updating own row -> allowed
        assertNull(checkSingleRatingOwnershipConflict(existingOwnerUserId = null, currentUserId = "user-1"))
        assertNull(checkSingleRatingOwnershipConflict(existingOwnerUserId = "user-1", currentUserId = "user-1"))

        // Guest overwriting signed-in account's rating on same device -> blocked
        val guestBlocked = checkSingleRatingOwnershipConflict(existingOwnerUserId = "user-1", currentUserId = null)
        assertNotNull(guestBlocked)
        assertTrue(guestBlocked!!.contains("Sign in", ignoreCase = true))

        // Different signed-in account overwriting another account's rating on same device -> blocked
        val otherAccountBlocked = checkSingleRatingOwnershipConflict(existingOwnerUserId = "user-1", currentUserId = "user-2")
        assertNotNull(otherAccountBlocked)
        assertTrue(otherAccountBlocked!!.contains("another account", ignoreCase = true))

        assertEquals("PROVIDER:abc-1", ratingTargetKey(RatingTargetType.PROVIDER, "abc-1"))
        assertEquals("SELLER:sel-9", ratingTargetKey(RatingTargetType.SELLER, "sel-9"))
        assertEquals("PRODUCT:prod-4", ratingTargetKey(RatingTargetType.PRODUCT, "prod-4"))
    }

    @Test
    fun nearestSortingAndHaversineDistanceKeepPremiumFirst() {
        val originLat = 6.5244
        val originLng = 3.3792

        val kmSame = haversineDistanceKm(originLat, originLng, originLat, originLng)!!
        assertEquals(0.0, kmSame, 0.001)
        assertEquals("1 m", formatDistanceKm(0.0))
        assertEquals("2.5 km", formatDistanceKm(2.5))
        assertEquals("12 km", formatDistanceKm(12.4))
        assertNull(haversineDistanceKm(null, originLng, 6.5, 3.3))

        val providers = listOf(
            DirectoryProvider(id = "far-free", role = "ARTISAN", fullName = "Far", businessName = "Far Pro", latitude = 9.0765, longitude = 7.3986, planTier = "FREE"),
            DirectoryProvider(id = "near-free", role = "ARTISAN", fullName = "Near", businessName = "Near Pro", latitude = 6.5350, longitude = 3.3850, planTier = "FREE"),
            DirectoryProvider(id = "far-prem", role = "SITE_ENGINEER", fullName = "Prem", businessName = "Prem Eng", latitude = 9.0765, longitude = 7.3986, planTier = "PREMIUM"),
            DirectoryProvider(id = "nopin-free", role = "ARTISAN", fullName = "NoPin", businessName = "NoPin Pro", latitude = null, longitude = null, planTier = "FREE")
        )
        val sortedProviders = sortProvidersByTierAndDistance(providers, originLat, originLng, nearestFirst = true)
        assertEquals(
            listOf("far-prem", "near-free", "far-free", "nopin-free"),
            sortedProviders.map { it.id }
        )

        val products = listOf(
            product("p-far", "Rod Far", price = 5000.0).copy(latitude = 9.0765, longitude = 7.3986, planTier = "FREE"),
            product("p-near", "Rod Near", price = 6000.0).copy(latitude = 6.5300, longitude = 3.3820, planTier = "FREE"),
            product("p-prem", "Rod Prem", price = 9000.0).copy(latitude = 9.0765, longitude = 7.3986, planTier = "PREMIUM")
        )
        val sortedProducts = sortMarketProductsForPicker(products, MarketProductSortMode.NEAREST, originLat, originLng)
        assertEquals(listOf("p-prem", "p-near", "p-far"), sortedProducts.map { it.productUid })
    }
}
