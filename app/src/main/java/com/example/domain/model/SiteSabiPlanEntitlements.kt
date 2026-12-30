// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.repository.SubscriptionPlanTier
import java.util.Locale

/**
 * Central SiteSabi role-based plan entitlements, hard subscription locks, advert targeting matcher,
 * and WhatsApp contact fallback helpers.
 */
object SiteSabiPlanEntitlements {
    const val TRIAL_DURATION_DAYS = 60L
    const val TRIAL_DURATION_MS = TRIAL_DURATION_DAYS * 86_400_000L
    const val FREE_MONTHLY_QUOTE_LIMIT = 2

    private fun normalizedRole(role: String?): String =
        role?.trim()?.uppercase(Locale.US).orEmpty()

    fun isSellerRole(role: String?): Boolean = normalizedRole(role) == "SELLER"
    fun isAdminRole(role: String?): Boolean = normalizedRole(role) == "ADMIN"
    fun isArtisanOrEngineer(role: String?): Boolean {
        val r = normalizedRole(role)
        return r == "ARTISAN" || r == "SITE_ENGINEER"
    }

    /**
     * Lower rank sorts FIRST in every directory/materials/tool list:
     * PREMIUM = 0, PAID (Pro / Featured Shop) = 1, FREE = 2.
     */
    fun searchPriorityRank(planTier: String?): Int =
        when (SubscriptionPlanTier.fromWire(planTier)) {
            SubscriptionPlanTier.PREMIUM -> 0
            SubscriptionPlanTier.PAID -> 1
            SubscriptionPlanTier.FREE -> 2
        }

    fun isIn60DayTrial(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Boolean {
        if (!isArtisanOrEngineer(role)) return false
        if (SubscriptionPlanTier.fromWire(planTier) != SubscriptionPlanTier.FREE) return false
        if (subscriptionStartEpoch <= 0L) return false
        val elapsed = nowEpoch - subscriptionStartEpoch
        return elapsed in 0L..TRIAL_DURATION_MS
    }

    fun trialDaysRemaining(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Int {
        if (!isIn60DayTrial(role, planTier, subscriptionStartEpoch, nowEpoch)) return 0
        val remainingMs = (subscriptionStartEpoch + TRIAL_DURATION_MS) - nowEpoch
        return ((remainingMs + 86_399_999L) / 86_400_000L).toInt().coerceIn(0, TRIAL_DURATION_DAYS.toInt())
    }

    fun hasProAccess(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Boolean {
        if (isAdminRole(role)) return true
        val tier = SubscriptionPlanTier.fromWire(planTier)
        if (tier == SubscriptionPlanTier.PAID || tier == SubscriptionPlanTier.PREMIUM) return true
        return isIn60DayTrial(role, planTier, subscriptionStartEpoch, nowEpoch)
    }

    fun hasFeaturedShopAccess(role: String?, planTier: String?): Boolean {
        if (isAdminRole(role)) return true
        if (!isSellerRole(role)) return false
        val tier = SubscriptionPlanTier.fromWire(planTier)
        return tier == SubscriptionPlanTier.PAID || tier == SubscriptionPlanTier.PREMIUM
    }

    /**
     * Subscription gate for Cloudflare R2 image uploads (shop/seller/artisan/engineer/product/tool/flash-deal).
     * Advert banners ALWAYS use Cloudinary Free and are Admin-managed.
     */
    fun canUploadMedia(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        subscriptionEndEpoch: Long = Long.MAX_VALUE,
        nowEpoch: Long
    ): Boolean {
        if (isAdminRole(role)) return true
        if (subscriptionEndEpoch in 1L..nowEpoch) return false
        val tier = SubscriptionPlanTier.fromWire(planTier)
        if (tier == SubscriptionPlanTier.PAID || tier == SubscriptionPlanTier.PREMIUM) return true
        if (isSellerRole(role)) return false
        return isIn60DayTrial(role, planTier, subscriptionStartEpoch, nowEpoch)
    }

    fun mediaUploadLockReason(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        subscriptionEndEpoch: Long = Long.MAX_VALUE,
        nowEpoch: Long
    ): String? {
        if (canUploadMedia(role, planTier, subscriptionStartEpoch, subscriptionEndEpoch, nowEpoch)) return null
        if (subscriptionEndEpoch in 1L..nowEpoch) {
            return "Subscription expired. Renew your SiteSabi plan to upload images."
        }
        return if (isSellerRole(role)) {
            "Upgrade to Featured Shop to upload shop, logo, product, or flash-deal photos."
        } else {
            "Upgrade to Pro to upload profile, logo, or tool photos after your 60-day trial."
        }
    }

    fun isHighlightedMapPin(role: String?, planTier: String?): Boolean {
        val tier = SubscriptionPlanTier.fromWire(planTier)
        if (tier != SubscriptionPlanTier.PAID && tier != SubscriptionPlanTier.PREMIUM) return false
        return isSellerRole(role) || role.isNullOrBlank()
    }

    fun isVerifiedProBadge(role: String?, planTier: String?): Boolean {
        val tier = SubscriptionPlanTier.fromWire(planTier)
        return (tier == SubscriptionPlanTier.PAID || tier == SubscriptionPlanTier.PREMIUM) &&
            isArtisanOrEngineer(role)
    }

    fun effectiveMonthlyQuoteLimit(
        role: String?,
        planTier: String?,
        configuredMaxQuotes: Int,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Int {
        if (isAdminRole(role) || isSellerRole(role)) return configuredMaxQuotes
        if (hasProAccess(role, planTier, subscriptionStartEpoch, nowEpoch)) return configuredMaxQuotes
        return if (configuredMaxQuotes < 0 || configuredMaxQuotes > FREE_MONTHLY_QUOTE_LIMIT) {
            FREE_MONTHLY_QUOTE_LIMIT
        } else {
            configuredMaxQuotes
        }
    }

    fun canExportBrandedPdf(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Boolean = hasProAccess(role, planTier, subscriptionStartEpoch, nowEpoch)

    fun canUsePriceAlerts(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Boolean = hasProAccess(role, planTier, subscriptionStartEpoch, nowEpoch)

    fun canListToolsForLease(
        role: String?,
        planTier: String?,
        subscriptionStartEpoch: Long,
        nowEpoch: Long
    ): Boolean {
        if (isAdminRole(role)) return true
        if (!isArtisanOrEngineer(role)) return false
        return hasProAccess(role, planTier, subscriptionStartEpoch, nowEpoch)
    }

    fun canBulkImportPrices(role: String?, planTier: String?): Boolean =
        hasFeaturedShopAccess(role, planTier)

    fun canPostFlashDeals(role: String?, planTier: String?): Boolean =
        hasFeaturedShopAccess(role, planTier)

    /**
     * Resolves the WhatsApp number for any account/card, falling back cleanly to the phone number.
     */
    fun resolveWhatsappNumber(whatsappNumber: String?, phoneFallback: String?): String {
        val wa = whatsappNumber?.trim().orEmpty()
        return wa.ifEmpty { phoneFallback?.trim().orEmpty() }
    }

    /**
     * Evaluates whether a tiered & targeted advert should be shown to the current viewer.
     */
    fun adMatchesViewer(
        advert: AdvertSubscriptionEntity,
        isRegistered: Boolean,
        viewerRole: String?,
        activeVertical: String? = null,
        viewerState: String? = null,
        viewerLga: String? = null,
        viewerPlace: String? = null
    ): Boolean {
        val tier = advert.adTier.trim().uppercase(Locale.US).ifEmpty { "ALL_USERS" }
        val audience = advert.targetAudience.trim().uppercase(Locale.US).ifEmpty { "ALL" }
        val normRole = normalizedRole(viewerRole)

        val audienceOk = when {
            tier == "VERTICAL_GUEST" -> !isRegistered
            audience == "UNREGISTERED" -> !isRegistered
            audience == "ALL" -> true
            audience == "CLIENT" -> !isRegistered || normRole == "CLIENT"
            audience in setOf("ARTISAN", "SITE_ENGINEER", "SELLER") -> isRegistered && normRole == audience
            else -> true
        }
        if (!audienceOk) return false

        val reqVertical = advert.targetVertical.trim()
        if (reqVertical.isNotEmpty() && !reqVertical.equals("ALL", ignoreCase = true)) {
            if (activeVertical.isNullOrBlank() || !reqVertical.equals(activeVertical.trim(), ignoreCase = true)) {
                return false
            }
        }

        val reqState = advert.targetState.trim()
        if (reqState.isNotEmpty()) {
            if (viewerState.isNullOrBlank() || !reqState.equals(viewerState.trim(), ignoreCase = true)) {
                return false
            }
        }

        val reqLga = advert.targetLga.trim()
        if (reqLga.isNotEmpty()) {
            if (viewerLga.isNullOrBlank() || !reqLga.equals(viewerLga.trim(), ignoreCase = true)) {
                return false
            }
        }

        val reqPlace = advert.targetPlace.trim()
        if (reqPlace.isNotEmpty()) {
            if (viewerPlace.isNullOrBlank() || !viewerPlace.contains(reqPlace, ignoreCase = true)) {
                return false
            }
        }

        return true
    }

    fun adTierLabel(adTier: String?): String = when (adTier?.trim()?.uppercase(Locale.US)) {
        "VERTICAL_GUEST" -> "Guest / Vertical Tier"
        "TARGETED_LOCAL" -> "Targeted Role & Local Tier"
        else -> "All Users Tier"
    }

    fun planDisplayLabel(role: String?, planTier: String?): String {
        val tier = SubscriptionPlanTier.fromWire(planTier)
        return when {
            isSellerRole(role) -> when (tier) {
                SubscriptionPlanTier.FREE -> "Free (Forever)"
                SubscriptionPlanTier.PAID -> "Featured Shop"
                SubscriptionPlanTier.PREMIUM -> "Featured Top"
            }
            isArtisanOrEngineer(role) -> when (tier) {
                SubscriptionPlanTier.FREE -> "Free (After 60-day trial)"
                SubscriptionPlanTier.PAID -> "Pro"
                SubscriptionPlanTier.PREMIUM -> "Pro Top"
            }
            else -> tier.label
        }
    }

    fun badgeLabel(role: String?, planTier: String?): String {
        val tier = SubscriptionPlanTier.fromWire(planTier)
        return when {
            tier == SubscriptionPlanTier.PREMIUM && isSellerRole(role) -> "FEATURED TOP"
            tier == SubscriptionPlanTier.PREMIUM -> "PRO TOP"
            tier == SubscriptionPlanTier.PAID && isSellerRole(role) -> "FEATURED SHOP"
            tier == SubscriptionPlanTier.PAID -> "VERIFIED PRO"
            else -> "FREE"
        }
    }

    data class CsvProductRow(
        val name: String,
        val category: String,
        val brandOrSpec: String,
        val skuCode: String,
        val unitLabel: String,
        val priceNgn: Double,
        val stockQuantity: Int,
        val isAvailable: Boolean,
        val isNegotiable: Boolean
    )

    /**
     * Parses seller CSV price list into bulk upsert rows.
     * Expected columns (header optional): name,category,brand_or_spec,sku_code,unit_label,price_ngn,stock_quantity,is_available,is_negotiable
     */
    fun parseBulkPriceCsv(rawCsv: String): List<CsvProductRow> {
        val lines = rawCsv.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<CsvProductRow>()
        for ((idx, line) in lines.withIndex()) {
            val cols = splitCsvLine(line)
            if (cols.isEmpty()) continue
            val first = cols[0].trim().lowercase(Locale.US)
            if (idx == 0 && (first == "name" || first == "product" || first == "item" || first == "material")) {
                continue
            }
            val name = cols.getOrNull(0)?.trim().orEmpty()
            if (name.isEmpty()) continue
            val category = cols.getOrNull(1)?.trim().orEmpty().ifEmpty { "General Building Materials" }
            val brandOrSpec = cols.getOrNull(2)?.trim().orEmpty()
            val skuCode = cols.getOrNull(3)?.trim().orEmpty()
            val unitLabel = cols.getOrNull(4)?.trim().orEmpty().ifEmpty { "piece" }
            val price = cols.getOrNull(5)?.replace(",", "")?.trim()?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val qty = cols.getOrNull(6)?.replace(",", "")?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val avail = cols.getOrNull(7)?.trim()?.lowercase(Locale.US)?.let {
                it != "false" && it != "0" && it != "no"
            } ?: true
            val neg = cols.getOrNull(8)?.trim()?.lowercase(Locale.US)?.let {
                it == "true" || it == "1" || it == "yes"
            } ?: false
            result.add(
                CsvProductRow(
                    name = name,
                    category = category,
                    brandOrSpec = brandOrSpec,
                    skuCode = skuCode,
                    unitLabel = unitLabel,
                    priceNgn = price,
                    stockQuantity = qty,
                    isAvailable = avail,
                    isNegotiable = neg
                )
            )
            if (result.size >= 200) break
        }
        return result
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    out.add(cur.toString())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString())
        return out
    }
}
