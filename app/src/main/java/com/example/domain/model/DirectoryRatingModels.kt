// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

import java.util.Locale

enum class RatingTargetType(val wireValue: String, val displayLabel: String) {
    PROVIDER("PROVIDER", "Service Provider"),
    SELLER("SELLER", "Seller / Shop"),
    PRODUCT("PRODUCT", "Material / Product");

    companion object {
        fun fromRaw(raw: String?): RatingTargetType {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.find { it.wireValue == clean } ?: PROVIDER
        }
    }
}

enum class MarketProductSortMode(val wireValue: String, val shortLabel: String) {
    BEST_VALUE("BEST", "Best (Rated + Cheapest)"),
    CHEAPEST("CHEAPEST", "Cheapest First"),
    HIGHEST_RATED("HIGHEST_RATED", "Highest Rated"),
    NEAREST("NEAREST", "Nearest (km)")
}

data class DirectoryProvider(
    val id: String,
    val role: String,
    val fullName: String,
    val attendantName: String = "",
    val businessName: String,
    val shopNumber: String = "",
    val businessPhone: String = "",
    val contactNumbers: String = "",
    val contactEmail: String = "",
    val businessAddress: String = "",
    val state: String = "",
    val lga: String = "",
    val marketOrPlaza: String = "",
    val allowedVerticals: String = "",
    val productCategories: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationUpdatedAtIso: String? = null,
    val productCount: Int = 0,
    val availableProductCount: Int = 0,
    val avgRating: Double = 0.0,
    val ratingCount: Int = 0,
    val planTier: String = "FREE",
    val logoUrl: String = "",
    val whatsappNumber: String = ""
) {
    val isPremium: Boolean get() = planTier.equals("PREMIUM", ignoreCase = true)
    val isPaidOrHigher: Boolean get() = planTier.equals("PAID", ignoreCase = true) || isPremium
    val isSeller: Boolean get() = role.equals("SELLER", ignoreCase = true)
    val ratingTargetType: RatingTargetType
        get() = if (isSeller) RatingTargetType.SELLER else RatingTargetType.PROVIDER
    val displayTitle: String
        get() = businessName.ifBlank { fullName }.ifBlank { "Member" }
    val primaryPhone: String
        get() = businessPhone.ifBlank { contactNumbers.split(",", ";", "\n").firstOrNull()?.trim().orEmpty() }
    val locationLine: String
        get() = listOf(marketOrPlaza, lga, state).filter { it.isNotBlank() }.joinToString(", ")
}

data class DirectoryMarketProduct(
    val productUid: String,
    val sellerUserId: String,
    val sellerBusinessName: String,
    val attendantName: String = "",
    val shopNumber: String = "",
    val businessPhone: String = "",
    val contactNumbers: String = "",
    val contactEmail: String = "",
    val businessAddress: String = "",
    val state: String = "",
    val lga: String = "",
    val marketOrPlaza: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val name: String,
    val category: String,
    val brandOrSpec: String = "",
    val skuCode: String = "",
    val description: String = "",
    val unitLabel: String = "unit",
    val priceNgn: Double = 0.0,
    val stockQuantity: Int = 0,
    val isAvailable: Boolean = true,
    val isNegotiable: Boolean = false,
    val minOrderQuantity: Int = 1,
    val productAvgRating: Double = 0.0,
    val productRatingCount: Int = 0,
    val sellerAvgRating: Double = 0.0,
    val sellerRatingCount: Int = 0,
    val updatedAtEpoch: Long = 0L,
    val planTier: String = "FREE",
    val sellerLogoUrl: String = "",
    val imageUrl: String = "",
    val whatsappNumber: String = ""
) {
    val isPremium: Boolean get() = planTier.equals("PREMIUM", ignoreCase = true)
    val isPaidOrHigher: Boolean get() = planTier.equals("PAID", ignoreCase = true) || isPremium
    val inStock: Boolean get() = isAvailable && stockQuantity > 0
    val effectiveRating: Double
        get() = if (productRatingCount > 0) productAvgRating else sellerAvgRating
    val effectiveRatingCount: Int
        get() = if (productRatingCount > 0) productRatingCount else sellerRatingCount
    val isUsingSellerRatingFallback: Boolean
        get() = productRatingCount <= 0 && sellerRatingCount > 0
    val sellerDisplayWithShop: String
        get() = buildString {
            append(sellerBusinessName.ifBlank { "Verified Seller" })
            if (shopNumber.isNotBlank()) {
                append(" (Shop ")
                append(shopNumber.trim())
                append(")")
            }
        }
    val locationLine: String
        get() = listOf(marketOrPlaza, lga, state).filter { it.isNotBlank() }.joinToString(", ")
}

data class DirectoryRatingReview(
    val id: String,
    val targetType: RatingTargetType,
    val targetId: String,
    val raterName: String,
    val raterRole: String = "GUEST",
    val raterDeviceHint: String = "",
    val rating: Int,
    val comment: String = "",
    val avgRating: Double = 0.0,
    val ratingCount: Int = 0,
    val updatedAtEpoch: Long = 0L
) {
    val roleBadgeLabel: String
        get() = when (raterRole.uppercase()) {
            "ARTISAN" -> "Artisan"
            "SITE_ENGINEER" -> "Site Engineer"
            "SELLER" -> "Seller"
            "ADMIN" -> "Admin"
            else -> "Guest Viewer"
        }
}

data class MyExistingRating(
    val ratingId: String,
    val targetType: RatingTargetType,
    val targetId: String,
    val raterName: String,
    val raterRole: String,
    val rating: Int,
    val comment: String = "",
    val updatedAtEpoch: Long = 0L,
    val isAccountLocked: Boolean = false
)

fun ratingTargetKey(targetType: RatingTargetType, targetId: String): String =
    "${targetType.wireValue}:$targetId"

data class RatingSubmissionResult(
    val ratingId: String,
    val targetType: RatingTargetType,
    val targetId: String,
    val raterName: String,
    val raterRole: String,
    val rating: Int,
    val comment: String,
    val avgRating: Double,
    val ratingCount: Int,
    val updatedAtEpoch: Long,
    val syncedToCloud: Boolean,
    val isUpdated: Boolean = false,
    val message: String
)

/**
 * Computes great-circle distance in kilometers between two valid WGS-84 coordinates.
 * Returns null if any coordinate is missing or out of range.
 */
fun haversineDistanceKm(
    lat1: Double?,
    lng1: Double?,
    lat2: Double?,
    lng2: Double?
): Double? {
    if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) return null
    if (!isValidCoordinates(lat1, lng1) || !isValidCoordinates(lat2, lng2)) return null
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
        kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLng / 2.0) * kotlin.math.sin(dLng / 2.0)
    val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
    return r * c
}

fun formatDistanceKm(km: Double?): String {
    if (km == null || km.isNaN() || km.isInfinite()) return ""
    return when {
        km < 1.0 -> "${(km * 1000).toInt().coerceAtLeast(1)} m"
        km < 10.0 -> String.format(Locale.US, "%.1f km", km)
        else -> String.format(Locale.US, "%.0f km", km)
    }
}

/**
 * Sorts Service Space providers or Materials Market shops.
 * Always keeps PREMIUM tier first; when nearestFirst is enabled and valid coordinates are
 * provided, orders by great-circle distance ascending (items without pins fall to the end of tier).
 */
fun sortProvidersByTierAndDistance(
    providers: List<DirectoryProvider>,
    userLat: Double? = null,
    userLng: Double? = null,
    nearestFirst: Boolean = false
): List<DirectoryProvider> {
    val hasOrigin = isValidCoordinates(userLat, userLng)
    if (!nearestFirst || !hasOrigin) {
        return providers.sortedWith(
            compareBy<DirectoryProvider> { if (it.isPremium) 0 else 1 }
                .thenByDescending { it.avgRating }
                .thenByDescending { it.ratingCount }
                .thenBy { it.displayTitle.lowercase(Locale.getDefault()) }
        )
    }
    return providers.sortedWith(
        compareBy<DirectoryProvider> { if (it.isPremium) 0 else 1 }
            .thenBy { haversineDistanceKm(userLat, userLng, it.latitude, it.longitude) ?: Double.MAX_VALUE }
            .thenByDescending { it.avgRating }
            .thenBy { it.displayTitle.lowercase(Locale.getDefault()) }
    )
}

/**
 * Sorts Market Place products deterministically for the quotation material picker & directory:
 * - PREMIUM always ranks first in every mode.
 * - BEST_VALUE: In-stock first → highest effective rating DESC → cheapest price ASC → rating count DESC → name ASC
 * - CHEAPEST: In-stock first → cheapest price ASC → highest effective rating DESC → name ASC
 * - HIGHEST_RATED: In-stock first → highest effective rating DESC → rating count DESC → cheapest price ASC → name ASC
 * - NEAREST: Nearest distance ASC (when userLat/userLng set) → in-stock first → rating DESC → price ASC
 */
fun sortMarketProductsForPicker(
    products: List<DirectoryMarketProduct>,
    sortMode: MarketProductSortMode = MarketProductSortMode.BEST_VALUE,
    userLat: Double? = null,
    userLng: Double? = null
): List<DirectoryMarketProduct> {
    return when (sortMode) {
        MarketProductSortMode.BEST_VALUE -> products.sortedWith(
            compareBy<DirectoryMarketProduct> { if (it.isPremium) 0 else 1 }
                .thenByDescending { it.inStock }
                .thenByDescending { it.effectiveRating }
                .thenBy { it.priceNgn }
                .thenByDescending { it.effectiveRatingCount }
                .thenBy { it.name.lowercase(Locale.getDefault()) }
        )

        MarketProductSortMode.CHEAPEST -> products.sortedWith(
            compareBy<DirectoryMarketProduct> { if (it.isPremium) 0 else 1 }
                .thenByDescending { it.inStock }
                .thenBy { it.priceNgn }
                .thenByDescending { it.effectiveRating }
                .thenByDescending { it.effectiveRatingCount }
                .thenBy { it.name.lowercase(Locale.getDefault()) }
        )

        MarketProductSortMode.HIGHEST_RATED -> products.sortedWith(
            compareBy<DirectoryMarketProduct> { if (it.isPremium) 0 else 1 }
                .thenByDescending { it.inStock }
                .thenByDescending { it.effectiveRating }
                .thenByDescending { it.effectiveRatingCount }
                .thenBy { it.priceNgn }
                .thenBy { it.name.lowercase(Locale.getDefault()) }
        )

        MarketProductSortMode.NEAREST -> products.sortedWith(
            compareBy<DirectoryMarketProduct> { if (it.isPremium) 0 else 1 }
                .thenBy { haversineDistanceKm(userLat, userLng, it.latitude, it.longitude) ?: Double.MAX_VALUE }
                .thenByDescending { it.inStock }
                .thenByDescending { it.effectiveRating }
                .thenBy { it.priceNgn }
                .thenBy { it.name.lowercase(Locale.getDefault()) }
        )
    }
}

/**
 * Formats a compact, readable seller + negotiable badge string for BOQ cards and PDFs.
 * Returns null when the line item is not sourced from a Market Place seller.
 */
fun formatLineItemSellerBadge(
    sellerName: String?,
    sellerShopNumber: String?,
    isPriceNegotiable: Boolean?,
    sellerRating: Double? = null
): String? {
    val cleanSeller = sellerName?.trim().orEmpty()
    if (cleanSeller.isBlank() && isPriceNegotiable == null) return null

    return buildString {
        if (cleanSeller.isNotBlank()) {
            append("Seller: ")
            append(cleanSeller)
            val cleanShop = sellerShopNumber?.trim().orEmpty()
            if (cleanShop.isNotBlank()) {
                append(" (Shop ")
                append(cleanShop)
                append(")")
            }
        }
        if (sellerRating != null && sellerRating > 0.0) {
            if (isNotEmpty()) append(" • ")
            append(String.format(Locale.US, "%.1f★", sellerRating))
        }
        if (isPriceNegotiable != null) {
            if (isNotEmpty()) append(" • ")
            append(if (isPriceNegotiable) "Negotiable" else "Fixed Price")
        }
    }
}

fun validateRatingSubmission(
    deviceId: String,
    raterName: String,
    stars: Int,
    comment: String = ""
): String? {
    if (deviceId.trim().length < 6) {
        return "A device ID is required to submit a rating."
    }
    if (raterName.trim().length < 2) {
        return "Please enter your name (at least 2 characters) to rate."
    }
    if (stars !in 1..5) {
        return "Please select a star rating from 1 to 5."
    }
    if (comment.trim().length > 500) {
        return "Review comment must be 500 characters or fewer."
    }
    return null
}

/**
 * Pure-JVM check enforcing strict 1-rating-per-user and 1-rating-per-device ownership rules:
 * - A guest cannot overwrite an existing rating owned by a signed-in account on the same device.
 * - A signed-in user cannot overwrite an existing rating owned by a different signed-in account on the same device.
 */
fun checkSingleRatingOwnershipConflict(
    existingOwnerUserId: String?,
    currentUserId: String?
): String? {
    val owner = existingOwnerUserId?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
    val current = currentUserId?.trim().takeUnless { it.isNullOrEmpty() }
    if (current == null) {
        return "This device already rated this item with a signed-in account. Sign in to update your single rating."
    }
    if (owner != current) {
        return "This device already submitted a rating under another account."
    }
    return null
}
