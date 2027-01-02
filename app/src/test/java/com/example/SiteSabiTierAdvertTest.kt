// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.remote.AdminDeleteAdvertRpcRequest
import com.example.data.remote.AdminSetUserPlanTierRpcRequest
import com.example.data.remote.AdminUpsertAdvertRpcRequest
import com.example.data.remote.AdvertSubscriptionDto
import com.example.data.remote.CloudinaryUploader
import com.example.data.remote.R2MediaUploader
import com.example.data.remote.TursoDataClient
import com.example.data.remote.UpdateMyLogoRpcRequest
import com.example.data.remote.UpdateMyWhatsappRpcRequest
import com.example.data.remote.UpdateSellerProductImageRpcRequest
import com.example.data.remote.UpdateToolListingImageRpcRequest
import com.example.data.repository.AdvertDraft
import com.example.data.repository.PublicToolListingItem
import com.example.data.repository.SubscriptionPlanTier
import com.example.data.repository.filterPublicToolListings
import com.example.data.repository.isAdvertActiveNow
import com.example.data.repository.sortPremiumFirst
import com.example.data.repository.validateAdvertDraft
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.SiteSabiPlanEntitlements
import com.example.domain.model.sortMarketProductsForPicker
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteSabiTierAdvertTest {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun subscriptionPlanTier_normalizesSafely() {
        assertEquals(SubscriptionPlanTier.FREE, SubscriptionPlanTier.fromWire(null))
        assertEquals(SubscriptionPlanTier.FREE, SubscriptionPlanTier.fromWire("unknown"))
        assertEquals(SubscriptionPlanTier.PAID, SubscriptionPlanTier.fromWire("paid"))
        assertEquals(SubscriptionPlanTier.PREMIUM, SubscriptionPlanTier.fromWire(" PREMIUM "))
        assertTrue(SubscriptionPlanTier.PREMIUM.isPremium)
        assertFalse(SubscriptionPlanTier.PAID.isPremium)
        assertFalse(SubscriptionPlanTier.FREE.isPremium)
    }

    @Test
    fun sortPremiumFirst_alwaysPlacesPremiumAheadOfHigherScore() {
        data class Item(val name: String, val tier: String, val score: Int)
        val input = listOf(
            Item("Free Top Rated", "FREE", 99),
            Item("Paid High Rated", "PAID", 95),
            Item("Premium New", "PREMIUM", 10)
        )
        val sorted = sortPremiumFirst(
            items = input,
            tierSelector = { it.tier },
            secondaryComparator = compareByDescending { it.score }
        )
        assertEquals(listOf("Premium New", "Paid High Rated", "Free Top Rated"), sorted.map { it.name })
    }

    @Test
    fun sortMarketProductsForPicker_premiumRanksFirstAcrossAllSortModes() {
        val freeCheapest = DirectoryMarketProduct(
            productUid = "free-1",
            sellerUserId = "s-free",
            sellerBusinessName = "Budget Shop",
            shopNumber = "A1",
            businessPhone = "0801",
            state = "Lagos",
            lga = "Ikeja",
            marketOrPlaza = "Alausa",
            name = "Dangote Cement 50kg",
            category = "Cement",
            priceNgn = 7000.0,
            unitLabel = "bag",
            stockQuantity = 100,
            isAvailable = true,
            isNegotiable = true,
            productAvgRating = 5.0,
            productRatingCount = 50,
            planTier = "FREE"
        )
        val paidBest = freeCheapest.copy(
            productUid = "paid-1",
            sellerUserId = "s-paid",
            priceNgn = 7500.0,
            productAvgRating = 4.9,
            planTier = "PAID"
        )
        val premiumNew = freeCheapest.copy(
            productUid = "prem-1",
            sellerUserId = "s-prem",
            priceNgn = 9500.0,
            stockQuantity = 0,
            isAvailable = false,
            productAvgRating = 0.0,
            productRatingCount = 0,
            planTier = "PREMIUM"
        )

        val products = listOf(freeCheapest, paidBest, premiumNew)
        MarketProductSortMode.entries.forEach { mode ->
            val sorted = sortMarketProductsForPicker(products, mode)
            assertEquals("PREMIUM must be first for mode=$mode", "prem-1", sorted.first().productUid)
        }
    }

    @Test
    fun filterPublicToolListings_ranksPremiumFirst() {
        val freeTool = PublicToolListingItem(
            listingUid = "t-free",
            ownerUserId = "u-1",
            ownerBusinessName = "Free Tools Ltd",
            ownerFullName = "Free Owner",
            ownerRole = "ARTISAN",
            ownerPhone = "0801",
            ownerEmail = "free@example.com",
            ownerMarketOrPlaza = "Ogbete",
            ownerLatitude = null,
            ownerLongitude = null,
            toolName = "Bosch Drill",
            category = "Power Tools",
            listingType = "LEASE",
            toolCondition = "GOOD",
            leaseRateNgn = 5000.0,
            leasePeriod = "DAY",
            salePriceNgn = 0.0,
            depositNgn = 0.0,
            quantityAvailable = 2,
            isAvailable = true,
            isNegotiable = false,
            description = "",
            locationState = "Enugu",
            locationLga = "Enugu North",
            locationArea = "Ogbete",
            contactPhone = "0801",
            updatedAtEpoch = 1_700_000_000_000L,
            planTier = "FREE"
        )
        val premiumTool = freeTool.copy(
            listingUid = "t-prem",
            ownerUserId = "u-2",
            ownerBusinessName = "Premium Tools Ltd",
            ownerFullName = "Premium Owner",
            leaseRateNgn = 12000.0,
            planTier = "PREMIUM"
        )
        val sorted = filterPublicToolListings(listOf(freeTool, premiumTool), availableOnly = true)
        assertEquals("t-prem", sorted.first().listingUid)
    }

    @Test
    fun mediaUploadLocksEnforcedByRoleTierAndTrial() {
        val now = 1_800_000_000_000L
        val tenDaysAgo = now - 10L * 86_400_000L
        val ninetyDaysAgo = now - 90L * 86_400_000L

        val fortyDaysAgo = now - 40L * 86_400_000L

        // Seller: unlocked during 1-month (30-day) free trial, locked after auto-fallback to Forever Free
        assertTrue(SiteSabiPlanEntitlements.canUploadMedia("SELLER", "FREE", tenDaysAgo, nowEpoch = now))
        assertFalse(SiteSabiPlanEntitlements.canUploadMedia("SELLER", "FREE", fortyDaysAgo, nowEpoch = now))
        assertNotNull(SiteSabiPlanEntitlements.mediaUploadLockReason("SELLER", "FREE", fortyDaysAgo, nowEpoch = now))

        // Featured Shop (PAID / PREMIUM): unlocked
        assertTrue(SiteSabiPlanEntitlements.canUploadMedia("SELLER", "PAID", ninetyDaysAgo, nowEpoch = now))
        assertTrue(SiteSabiPlanEntitlements.canUploadMedia("SELLER", "PREMIUM", ninetyDaysAgo, nowEpoch = now))

        // Artisan/Engineer: unlocked during 30-day trial, locked after
        assertTrue(SiteSabiPlanEntitlements.canUploadMedia("ARTISAN", "FREE", tenDaysAgo, nowEpoch = now))
        assertFalse(SiteSabiPlanEntitlements.canUploadMedia("ARTISAN", "FREE", fortyDaysAgo, nowEpoch = now))
        assertNotNull(SiteSabiPlanEntitlements.mediaUploadLockReason("SITE_ENGINEER", "FREE", ninetyDaysAgo, nowEpoch = now))
        assertTrue(SiteSabiPlanEntitlements.canUploadMedia("ARTISAN", "PAID", ninetyDaysAgo, nowEpoch = now))
        assertTrue(SiteSabiPlanEntitlements.canUploadMedia("ADMIN", "FREE", ninetyDaysAgo, nowEpoch = now))

        // Expired PAID / PREMIUM subscription must lock R2 uploads
        val expiredYesterday = now - 86_400_000L
        assertFalse(
            SiteSabiPlanEntitlements.canUploadMedia("SELLER", "PREMIUM", ninetyDaysAgo, subscriptionEndEpoch = expiredYesterday, nowEpoch = now)
        )
        assertTrue(
            SiteSabiPlanEntitlements.mediaUploadLockReason("SELLER", "PREMIUM", ninetyDaysAgo, subscriptionEndEpoch = expiredYesterday, nowEpoch = now)
                ?.contains("expired", ignoreCase = true) == true
        )
        assertFalse(
            SiteSabiPlanEntitlements.canUploadMedia("ARTISAN", "PAID", ninetyDaysAgo, subscriptionEndEpoch = expiredYesterday, nowEpoch = now)
        )
        // Admin bypasses expiry lock
        assertTrue(
            SiteSabiPlanEntitlements.canUploadMedia("ADMIN", "FREE", ninetyDaysAgo, subscriptionEndEpoch = expiredYesterday, nowEpoch = now)
        )
    }

    @Test
    fun tursoEndpointSanitizationAndToolWhatsappFallbackWork() {
        assertEquals("", TursoDataClient.cleanEndpoint(""))
        assertEquals("", TursoDataClient.cleanEndpoint("YOUR_TURSO_WORKER_URL"))
        assertEquals("", TursoDataClient.cleanEndpoint("http://insecure.example.com"))
        assertEquals(
            "https://sitesabi-turso-api.example.workers.dev",
            TursoDataClient.cleanEndpoint("  https://sitesabi-turso-api.example.workers.dev///  ")
        )

        val toolWithWa = PublicToolListingItem(
            listingUid = "t-wa",
            ownerUserId = "u-1",
            ownerBusinessName = "Wa Tools",
            ownerFullName = "Owner",
            ownerRole = "ARTISAN",
            ownerPhone = "08011111111",
            ownerEmail = "",
            ownerMarketOrPlaza = "",
            ownerLatitude = null,
            ownerLongitude = null,
            toolName = "Grinder",
            category = "Power Tools",
            listingType = "LEASE",
            toolCondition = "GOOD",
            leaseRateNgn = 3000.0,
            leasePeriod = "DAY",
            salePriceNgn = 0.0,
            depositNgn = 0.0,
            quantityAvailable = 1,
            isAvailable = true,
            isNegotiable = false,
            description = "",
            locationState = "Lagos",
            locationLga = "Ikeja",
            locationArea = "",
            contactPhone = "08022222222",
            updatedAtEpoch = 0L,
            ownerWhatsapp = "08033333333"
        )
        assertEquals("08033333333", toolWithWa.effectiveWhatsapp)
        assertEquals("08022222222", toolWithWa.copy(ownerWhatsapp = "").effectiveWhatsapp)
    }

    @Test
    fun advertTargetingAndWhatsappFallbackWork() {
        val baseAd = AdvertSubscriptionEntity(
            id = "ad-t1",
            advertiserUserId = null,
            advertiserBusinessName = "SiteSabi Sponsor",
            title = "Cement Promo",
            subtitle = "",
            placement = "MATERIALS_PLACE",
            bannerImageUrl = "",
            targetUrl = "",
            contactPhone = "08011112222",
            priceNgn = 15_000.0,
            startEpoch = 0L,
            endEpoch = Long.MAX_VALUE,
            priority = 1,
            isActive = true,
            notes = "",
            updatedAt = 0L
        )
        val guestVerticalAd = baseAd.copy(
            adTier = "VERTICAL_GUEST",
            targetAudience = "UNREGISTERED",
            targetVertical = "CEMENT",
            targetState = "Lagos"
        )
        assertTrue(
            SiteSabiPlanEntitlements.adMatchesViewer(
                advert = guestVerticalAd,
                isRegistered = false,
                viewerRole = "UNREGISTERED",
                activeVertical = "Cement",
                viewerState = "Lagos",
                viewerLga = "Ikeja",
                viewerPlace = "Alausa"
            )
        )
        // Must hide guest-only ad from signed-in users
        assertFalse(
            SiteSabiPlanEntitlements.adMatchesViewer(
                advert = guestVerticalAd,
                isRegistered = true,
                viewerRole = "ARTISAN",
                activeVertical = "Cement",
                viewerState = "Lagos",
                viewerLga = "Ikeja",
                viewerPlace = "Alausa"
            )
        )
        // Role & state mismatch
        val targetedLocalAd = baseAd.copy(
            adTier = "TARGETED_LOCAL",
            targetAudience = "SELLER",
            targetState = "Enugu",
            targetLga = "Enugu North"
        )
        assertFalse(
            SiteSabiPlanEntitlements.adMatchesViewer(
                advert = targetedLocalAd,
                isRegistered = true,
                viewerRole = "ARTISAN",
                activeVertical = "",
                viewerState = "Lagos",
                viewerLga = "Ikeja",
                viewerPlace = ""
            )
        )
        // WhatsApp fallback to phone
        assertEquals("08099998888", SiteSabiPlanEntitlements.resolveWhatsappNumber("08099998888", "08011112222"))
        assertEquals("08011112222", SiteSabiPlanEntitlements.resolveWhatsappNumber("", "08011112222"))
    }

    @Test
    fun advertValidationAndActiveWindowChecksWork() {
        val now = 1_700_000_000_000L
        assertNotNull(validateAdvertDraft(AdvertDraft(title = " ", startEpoch = now, endEpoch = now + 10_000L)))
        assertNotNull(validateAdvertDraft(AdvertDraft(title = "Sale", startEpoch = now, endEpoch = now)))
        assertNotNull(
            validateAdvertDraft(
                AdvertDraft(
                    title = "Sale",
                    bannerImageUrl = "ftp://bad.example/a.png",
                    startEpoch = now,
                    endEpoch = now + 10_000L
                )
            )
        )
        assertNull(
            validateAdvertDraft(
                AdvertDraft(
                    title = "December Promo",
                    bannerImageUrl = "https://res.cloudinary.com/demo/image/upload/v1/sitesabi/adverts/ad.jpg",
                    targetUrl = "https://sitesabi.com",
                    priceNgn = 25_000.0,
                    startEpoch = now,
                    endEpoch = now + 86_400_000L
                )
            )
        )

        val activeAd = AdvertSubscriptionEntity(
            id = "ad-1",
            advertiserUserId = null,
            advertiserBusinessName = "SiteSabi Sponsor",
            title = "Cement Promo",
            subtitle = "Bulk discount",
            placement = "MATERIALS_PLACE",
            bannerImageUrl = "",
            targetUrl = "",
            contactPhone = "",
            priceNgn = 15_000.0,
            startEpoch = now - 10_000L,
            endEpoch = now + 10_000L,
            priority = 5,
            isActive = true,
            notes = "",
            updatedAt = now
        )
        assertTrue(isAdvertActiveNow(activeAd, "MATERIALS_PLACE", now))
        assertTrue(isAdvertActiveNow(activeAd, "ALL", now))
        assertFalse(isAdvertActiveNow(activeAd, "SERVICE_PLACE", now))
        assertFalse(isAdvertActiveNow(activeAd.copy(isActive = false), "MATERIALS_PLACE", now))
        assertFalse(isAdvertActiveNow(activeAd.copy(endEpoch = now - 1L), "MATERIALS_PLACE", now))
    }

    @Test
    fun dualStorageHelpers_routeCloudinaryAndR2Properly() {
        val raw = "https://res.cloudinary.com/mycloud/image/upload/v123/sitesabi/adverts/banner.jpg"
        assertEquals(
            "https://res.cloudinary.com/mycloud/image/upload/f_auto,q_auto,w_480,c_limit/v123/sitesabi/adverts/banner.jpg",
            CloudinaryUploader.optimizedDeliveryUrl(raw, 480)
        )
        assertEquals("products", R2MediaUploader.sanitizeFolder("sitesabi/products"))
        assertEquals("logos", R2MediaUploader.sanitizeFolder("logos"))
        // Advert banners MUST NOT go into R2
        assertEquals("misc", R2MediaUploader.sanitizeFolder("adverts"))
    }

    @Test
    fun newTierMediaWhatsappAndAdvertRpcDtosMatchSqlNames() {
        val tierJson = moshi.adapter(AdminSetUserPlanTierRpcRequest::class.java).toJson(
            AdminSetUserPlanTierRpcRequest("a1", "tok", "u1", "PREMIUM")
        )
        assertTrue(tierJson.contains("\"p_plan_tier\":\"PREMIUM\""))

        val waJson = moshi.adapter(UpdateMyWhatsappRpcRequest::class.java).toJson(
            UpdateMyWhatsappRpcRequest("u1", "tok", "08031234567")
        )
        assertTrue(waJson.contains("\"p_whatsapp_number\":\"08031234567\""))

        val logoJson = moshi.adapter(UpdateMyLogoRpcRequest::class.java).toJson(
            UpdateMyLogoRpcRequest("u1", "tok", "https://media.sitesabi.com/logos/logo.png")
        )
        assertTrue(logoJson.contains("\"p_logo_url\""))

        val prodImgJson = moshi.adapter(UpdateSellerProductImageRpcRequest::class.java).toJson(
            UpdateSellerProductImageRpcRequest("u1", "tok", "prod-1", "https://media.sitesabi.com/products/p.jpg")
        )
        assertTrue(prodImgJson.contains("\"p_product_uid\":\"prod-1\""))

        val toolImgJson = moshi.adapter(UpdateToolListingImageRpcRequest::class.java).toJson(
            UpdateToolListingImageRpcRequest("u1", "tok", "tool-1", "https://media.sitesabi.com/tools/t.jpg")
        )
        assertTrue(toolImgJson.contains("\"p_listing_uid\":\"tool-1\""))

        val upsertJson = moshi.adapter(AdminUpsertAdvertRpcRequest::class.java).toJson(
            AdminUpsertAdvertRpcRequest(
                adminId = "a1",
                sessionToken = "tok",
                id = "ad-1",
                advertiserBusinessName = "Okoro Building Supplies",
                title = "Holiday Cement Deal",
                placement = "HOME_HERO",
                contactWhatsapp = "08031234567",
                adTier = "TARGETED_LOCAL",
                targetAudience = "SELLER",
                targetVertical = "CEMENT",
                targetState = "Lagos",
                targetLga = "Ikeja",
                targetPlace = "Alausa",
                priceNgn = 50_000.0,
                startIso = "2026-12-01T00:00:00Z",
                endIso = "2026-12-31T23:59:59Z"
            )
        )
        assertTrue(upsertJson.contains("\"p_advert_uid\":\"ad-1\""))
        assertTrue(upsertJson.contains("\"p_ad_tier\":\"TARGETED_LOCAL\""))
        assertTrue(upsertJson.contains("\"p_target_audience\":\"SELLER\""))
        assertTrue(upsertJson.contains("\"p_contact_whatsapp\":\"08031234567\""))

        val delJson = moshi.adapter(AdminDeleteAdvertRpcRequest::class.java).toJson(
            AdminDeleteAdvertRpcRequest("a1", "tok", "ad-1")
        )
        assertTrue(delJson.contains("\"p_advert_uid\":\"ad-1\""))

        val dto = moshi.adapter(AdvertSubscriptionDto::class.java).fromJson(
            """
            {
              "advert_uid": "ad-99",
              "business_name": "SiteSabi Partner",
              "title": "Top Tiles",
              "placement": "MATERIALS_PLACE",
              "ad_tier": "VERTICAL_GUEST",
              "target_audience": "UNREGISTERED",
              "contact_whatsapp": "08031234567",
              "banner_image_url": "https://res.cloudinary.com/demo/image/upload/banner.jpg",
              "plan_price_ngn": 25000,
              "end_at": "2027-01-31T23:59:59Z",
              "priority": 10
            }
            """.trimIndent()
        )
        assertNotNull(dto)
        assertEquals("ad-99", dto!!.id)
        assertEquals("SiteSabi Partner", dto.advertiserBusinessName)
        assertEquals("VERTICAL_GUEST", dto.adTier)
        assertEquals("08031234567", dto.contactWhatsapp)
    }
}
