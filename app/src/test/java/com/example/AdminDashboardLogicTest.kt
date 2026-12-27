// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.local.DEFAULT_VERTICALS_CSV
import com.example.data.local.LimitPeriodType
import com.example.data.local.RateTimeUnit
import com.example.data.local.RememberedAccountHint
import com.example.data.local.SubscriptionBlockReason
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.data.local.computeAuthoritativeNowEpoch
import com.example.data.local.computeLimitWindowBounds
import com.example.data.local.decodeRememberedAccountHints
import com.example.data.local.encodeRememberedAccountHints
import com.example.data.local.parseAllowedVerticalsCsv
import com.example.data.local.resolveEffectiveQuotesUsed
import com.example.data.local.upsertRememberedAccountHint
import com.example.data.repository.AdminAccountFilter
import com.example.data.repository.AdminAccountStatus
import com.example.data.repository.AdminVerticalPreset
import com.example.data.repository.ManagedUserAccount
import com.example.data.repository.SubscriptionDurationInput
import com.example.data.repository.addDurationToEpoch
import com.example.data.repository.adjustAdminCycleUsage
import com.example.data.repository.adjustAdminDeviceLimit
import com.example.data.repository.adjustAdminExpiryEpoch
import com.example.data.repository.adjustAdminQuoteLimit
import com.example.data.repository.calculateSubscriptionRateEstimate
import com.example.data.repository.computeAdminDashboardStats
import com.example.data.repository.computeDurationDays
import com.example.data.repository.filterManagedAccounts
import com.example.data.repository.summarizeVerticalDelta
import com.example.data.local.SellerProductEntity
import com.example.data.repository.SellerProductFilter
import com.example.data.repository.computeSellerInventoryStats
import com.example.data.repository.filterAndSortSellerProducts
import com.example.domain.model.NIGERIA_STATES
import com.example.domain.model.ROLE_SELLER
import com.example.domain.model.TradeType
import com.example.domain.model.buildGeoIntentUri
import com.example.domain.model.buildGoogleMapsDirectionsUrl
import com.example.domain.model.buildOpenStreetMapUrl
import com.example.domain.model.defaultNigeriaMapCenter
import com.example.domain.model.encodeCsvList
import com.example.domain.model.formatCoordinates
import com.example.domain.model.formatLocationSummary
import com.example.domain.model.isValidCoordinates
import com.example.domain.model.lgasForState
import com.example.domain.model.normalizeRoleToken
import com.example.domain.model.parseCoordinatePair
import com.example.domain.model.parseCsvList
import com.example.domain.model.roleDisplayName
import com.example.ui.screens.TradeCategoryGroup
import com.example.ui.screens.nextProjectStatus
import com.example.ui.screens.tradeGroupFor
import com.example.ui.viewmodel.AuthUiState
import com.example.util.paginateItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class AdminDashboardLogicTest {

    private val now = 1_765_000_000_000L

    private fun sampleUser(
        id: String,
        name: String,
        business: String,
        role: String = "ARTISAN",
        daysOffset: Long = 30L,
        maxQuotes: Int = 25,
        quotesUsed: Int = 0,
        isActive: Boolean = true
    ) = ManagedUserAccount(
        id = id,
        email = "$id@quoteridge.test",
        fullName = name,
        businessName = business,
        businessPhone = "08012345678",
        businessAddress = "Lagos",
        role = role,
        subscriptionStartEpoch = now - TimeUnit.DAYS.toMillis(5),
        subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(daysOffset),
        maxQuotes = maxQuotes,
        quotesUsed = quotesUsed,
        isActive = isActive
    )

    @Test
    fun statusClassificationCoversOwnerActiveExpiringExpiredAndSuspended() {
        val owner = sampleUser("admin", "Owner", "Quote Ridge", role = "ADMIN", daysOffset = -10, isActive = true)
        val active = sampleUser("u1", "Tunde", "Tunde Metals", daysOffset = 20, isActive = true)
        val expiring = sampleUser("u2", "Chidi", "Chidi Aluminum", daysOffset = 3, isActive = true)
        val expired = sampleUser("u3", "Bola", "Bola Blocks", daysOffset = -2, isActive = true)
        val suspended = sampleUser("u4", "Musa", "Musa Roofing", daysOffset = 20, isActive = false)

        assertEquals(AdminAccountStatus.OWNER, owner.status(now))
        assertEquals(AdminAccountStatus.ACTIVE, active.status(now))
        assertEquals(AdminAccountStatus.EXPIRING_SOON, expiring.status(now))
        assertEquals(AdminAccountStatus.EXPIRED, expired.status(now))
        assertEquals(AdminAccountStatus.SUSPENDED, suspended.status(now))
        assertFalse(active.isExpired(now))
        assertTrue(expired.isExpired(now))
        assertEquals(4L, expiring.daysRemaining(now))
        assertEquals(0L, expired.daysRemaining(now))
    }

    @Test
    fun computeStatsExcludesAdminAndCountsRolesAndStatuses() {
        val accounts = listOf(
            sampleUser("admin", "Owner", "Quote Ridge", role = "ADMIN"),
            sampleUser("u1", "Ayo", "Ayo Fab", role = "ARTISAN", daysOffset = 25, isActive = true),
            sampleUser("u2", "Ngozi", "Ngozi Civil", role = "SITE_ENGINEER", daysOffset = 4, isActive = true),
            sampleUser("u3", "Kemi", "Kemi Steel", role = "ARTISAN", daysOffset = -1, isActive = true),
            sampleUser("u4", "Dapo", "Dapo Build", role = "SITE_ENGINEER", daysOffset = 15, isActive = false)
        )

        val stats = computeAdminDashboardStats(accounts, now)
        assertEquals(4, stats.totalRegistered)
        assertEquals(2, stats.activeCount)
        assertEquals(2, stats.expiringOrExpiredCount)
        assertEquals(1, stats.suspendedCount)
        assertEquals(2, stats.artisanCount)
        assertEquals(2, stats.engineerCount)
    }

    @Test
    fun filterManagedAccountsMatchesQueryAndRoleStatusFilters() {
        val accounts = listOf(
            sampleUser("admin", "Owner", "Quote Ridge", role = "ADMIN"),
            sampleUser("u1", "Ayo", "Ayo Aluminum Works", role = "ARTISAN", daysOffset = 25, isActive = true),
            sampleUser("u2", "Ngozi", "Ngozi Civil Eng", role = "SITE_ENGINEER", daysOffset = 4, isActive = true),
            sampleUser("u3", "Kemi", "Kemi Steel", role = "ARTISAN", daysOffset = -3, isActive = true),
            sampleUser("u4", "Dapo", "Dapo Build", role = "SITE_ENGINEER", daysOffset = 15, isActive = false)
        )

        assertEquals(4, filterManagedAccounts(accounts, "", AdminAccountFilter.ALL, now).size)
        assertEquals(listOf("u1", "u2"), filterManagedAccounts(accounts, "", AdminAccountFilter.ACTIVE, now).map { it.id })
        assertEquals(listOf("u4"), filterManagedAccounts(accounts, "", AdminAccountFilter.SUSPENDED, now).map { it.id })
        assertEquals(listOf("u2", "u3"), filterManagedAccounts(accounts, "", AdminAccountFilter.EXPIRING_OR_EXPIRED, now).map { it.id })
        assertEquals(listOf("u1", "u3"), filterManagedAccounts(accounts, "", AdminAccountFilter.ARTISANS, now).map { it.id })
        assertEquals(listOf("u2", "u4"), filterManagedAccounts(accounts, "", AdminAccountFilter.ENGINEERS, now).map { it.id })
        assertEquals(listOf("u1"), filterManagedAccounts(accounts, "aluminum", AdminAccountFilter.ALL, now).map { it.id })
    }

    @Test
    fun paginateItemsHandlesEmptyMultiPageAndOutOfRangeClamping() {
        val emptySlice = paginateItems(emptyList<Int>(), requestedPage = 3, pageSize = 10)
        assertTrue(emptySlice.items.isEmpty())
        assertEquals(1, emptySlice.currentPage)
        assertEquals(1, emptySlice.totalPages)
        assertEquals(0, emptySlice.totalItems)
        assertEquals(0, emptySlice.startIndex)
        assertEquals(0, emptySlice.endIndex)

        val data = (1..25).toList()
        val page1 = paginateItems(data, requestedPage = 1, pageSize = 10)
        assertEquals((1..10).toList(), page1.items)
        assertEquals(1, page1.currentPage)
        assertEquals(3, page1.totalPages)
        assertEquals(1, page1.startIndex)
        assertEquals(10, page1.endIndex)

        val page3 = paginateItems(data, requestedPage = 3, pageSize = 10)
        assertEquals((21..25).toList(), page3.items)
        assertEquals(3, page3.currentPage)
        assertEquals(21, page3.startIndex)
        assertEquals(25, page3.endIndex)

        val clampedHigh = paginateItems(data, requestedPage = 99, pageSize = 10)
        assertEquals(3, clampedHigh.currentPage)
        assertEquals((21..25).toList(), clampedHigh.items)

        val clampedLow = paginateItems(data, requestedPage = -2, pageSize = 10)
        assertEquals(1, clampedLow.currentPage)
        assertEquals((1..10).toList(), clampedLow.items)
    }

    @Test
    fun subscriptionBlocksSubscriberWhenDaysOrQuotesLimitReachedUntilRenewed() {
        val baseSession = UserSession(
            userId = "u1",
            email = "artisan@quoteridge.test",
            fullName = "Chidi Aluminum",
            businessName = "Chidi Fab",
            businessPhone = "08012345678",
            businessAddress = "Abuja",
            role = "ARTISAN",
            subscriptionStartEpoch = now - TimeUnit.DAYS.toMillis(10),
            subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(15),
            maxQuotes = 10,
            quotesUsed = 4,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = now
        )

        assertTrue(baseSession.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.NONE, baseSession.blockReason(now))
        assertEquals(6, baseSession.remainingQuotes())

        // Quotation quota reached even though days remain -> strictly blocked
        val quotaReached = baseSession.copy(quotesUsed = 10)
        assertFalse(quotaReached.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.QUOTA_REACHED, quotaReached.blockReason(now))
        assertEquals(0, quotaReached.remainingQuotes())

        // Days expired even though quotes remain -> strictly blocked
        val daysExpired = baseSession.copy(subscriptionEndEpoch = now - 1000L)
        assertFalse(daysExpired.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.DAYS_EXPIRED, daysExpired.blockReason(now))

        // Suspended -> strictly blocked
        val suspended = baseSession.copy(isActive = false)
        assertFalse(suspended.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.SUSPENDED, suspended.blockReason(now))

        // After Admin re-subscribes (new dates + reset quotesUsed = 0) -> unlocked
        val renewed = quotaReached.copy(
            subscriptionStartEpoch = now,
            subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(30),
            quotesUsed = 0,
            isActive = true
        )
        assertTrue(renewed.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.NONE, renewed.blockReason(now))

        // Admin views QUOTA_REACHED under EXPIRING_OR_EXPIRED for immediate renewal action
        val managedAtLimit = sampleUser("u5", "Emeka", "Emeka Solar", daysOffset = 20, maxQuotes = 10, quotesUsed = 10)
        assertEquals(AdminAccountStatus.QUOTA_REACHED, managedAtLimit.status(now))
        val stats = computeAdminDashboardStats(listOf(managedAtLimit), now)
        assertEquals(1, stats.expiringOrExpiredCount)
        assertEquals(listOf("u5"), filterManagedAccounts(listOf(managedAtLimit), "", AdminAccountFilter.EXPIRING_OR_EXPIRED, now).map { it.id })
    }

    @Test
    fun authoritativeClockBlocksDateRollbackSameBootAndAcrossReboots() {
        val serverTime = now
        val elapsedAnchor = 1_000_000L

        // Same boot, 2 days of elapsed monotonic time, but user rolled phone wall clock back 5 days
        val sameBootRollback = computeAuthoritativeNowEpoch(
            deviceWallNow = serverTime - TimeUnit.DAYS.toMillis(5),
            elapsedRealtimeNow = elapsedAnchor + TimeUnit.DAYS.toMillis(2),
            lastServerEpoch = serverTime,
            lastElapsedRealtime = elapsedAnchor,
            highWaterEpoch = serverTime
        )
        assertTrue(sameBootRollback.clockTampered)
        assertEquals(serverTime + TimeUnit.DAYS.toMillis(2), sameBootRollback.authoritativeNowEpoch)
        assertEquals(sameBootRollback.authoritativeNowEpoch, sameBootRollback.newHighWaterEpoch)

        // Post-reboot (elapsedRealtime reset < anchor), high-water mark still refuses rollback
        val postRebootRollback = computeAuthoritativeNowEpoch(
            deviceWallNow = serverTime - TimeUnit.DAYS.toMillis(3),
            elapsedRealtimeNow = 5_000L,
            lastServerEpoch = serverTime,
            lastElapsedRealtime = elapsedAnchor,
            highWaterEpoch = sameBootRollback.newHighWaterEpoch
        )
        assertTrue(postRebootRollback.clockTampered)
        assertEquals(sameBootRollback.newHighWaterEpoch, postRebootRollback.authoritativeNowEpoch)

        val session = UserSession(
            userId = "u1",
            email = "a@b.c",
            fullName = "Artisan",
            businessName = "Artisan Co",
            businessPhone = "",
            businessAddress = "",
            role = "ARTISAN",
            subscriptionStartEpoch = now - TimeUnit.DAYS.toMillis(10),
            subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(15),
            maxQuotes = 10,
            quotesUsed = 2,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = now
        )
        assertFalse(session.isSubscriptionValid(postRebootRollback.authoritativeNowEpoch, clockTampered = true))
        assertEquals(
            SubscriptionBlockReason.CLOCK_TAMPERED,
            session.blockReason(postRebootRollback.authoritativeNowEpoch, clockTampered = true)
        )

        // Restoring accurate wall clock clears tamper flag
        val restored = computeAuthoritativeNowEpoch(
            deviceWallNow = sameBootRollback.newHighWaterEpoch + 60_000L,
            elapsedRealtimeNow = 10_000L,
            lastServerEpoch = serverTime,
            lastElapsedRealtime = elapsedAnchor,
            highWaterEpoch = sameBootRollback.newHighWaterEpoch
        )
        assertFalse(restored.clockTampered)
        assertTrue(session.isSubscriptionValid(restored.authoritativeNowEpoch, clockTampered = false))
    }

    @Test
    fun offlineBufferLimitPartitionsRemainingQuotaAcrossActiveDevices() {
        val base = UserSession(
            userId = "u1",
            email = "a@b.c",
            fullName = "Artisan",
            businessName = "Artisan Co",
            businessPhone = "",
            businessAddress = "",
            role = "ARTISAN",
            subscriptionStartEpoch = now - TimeUnit.DAYS.toMillis(5),
            subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(20),
            maxQuotes = 10,
            quotesUsed = 5, // 5 remaining
            maxDevices = 3,
            activeDevicesCount = 1,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = now
        )

        // 1 active device -> full 5 offline buffer allowed
        assertEquals(5, base.copy(activeDevicesCount = 1).offlineBufferLimit())

        // 2 active devices sharing 5 remaining -> each gets 2 offline (2 * 2 = 4 <= 5)
        assertEquals(2, base.copy(activeDevicesCount = 2).offlineBufferLimit())

        // 3 active devices sharing 5 remaining -> each gets 1 offline (3 * 1 = 3 <= 5)
        assertEquals(1, base.copy(activeDevicesCount = 3).offlineBufferLimit())

        // 2 active devices sharing only 1 remaining quote -> 0 offline allowed (must confirm online)
        assertEquals(0, base.copy(quotesUsed = 9, activeDevicesCount = 2).offlineBufferLimit())

        // Regression: offline quota check does NOT double-count pendingOfflineCount already added to quotesUsed
        // Suppose maxQuotes = 10, server quotesUsed at sync = 6 (4 remaining), activeDevicesCount = 2 => buffer is 4 / 2 = 2
        val after1Offline = base.copy(maxQuotes = 10, quotesUsed = 7, activeDevicesCount = 2)
        assertEquals(2, after1Offline.offlineBufferLimit(pendingOfflineCount = 1))
        val after2Offline = base.copy(maxQuotes = 10, quotesUsed = 8, activeDevicesCount = 2)
        assertEquals(2, after2Offline.offlineBufferLimit(pendingOfflineCount = 2))
    }

    @Test
    fun authUiStateDefaultsToCheckingSetupBeforeShowingCreateAdminOrSignIn() {
        val initial = AuthUiState()
        assertTrue(initial.isCheckingSetup)
        assertFalse(initial.needsFirstRunSetup)
        assertFalse(initial.isSupabaseSchemaMissing)

        val setupMode = initial.copy(isCheckingSetup = false, needsFirstRunSetup = true)
        assertFalse(setupMode.isCheckingSetup)
        assertTrue(setupMode.needsFirstRunSetup)

        val signInMode = initial.copy(isCheckingSetup = false, needsFirstRunSetup = false)
        assertFalse(signInMode.isCheckingSetup)
        assertFalse(signInMode.needsFirstRunSetup)
    }

    @Test
    fun defaultVerticalsCsvAndParserIncludeAllTwentyFiveVerticals() {
        val parsed = parseAllowedVerticalsCsv(DEFAULT_VERTICALS_CSV)
        assertEquals(25, TradeType.entries.size)
        assertEquals(TradeType.entries.size, parsed.size)
        assertTrue(parsed.contains("IRON_BENDING"))
        assertTrue(parsed.contains("EXCAVATION_CONCRETE"))
        assertTrue(parsed.contains("PLASTERING"))
        assertTrue(parsed.contains("PAINTING"))
        assertTrue(parsed.contains("CABINETRY_JOINERY"))
        assertTrue(parsed.contains("GLASS_CUBICLES"))
        assertTrue(parsed.contains("BOREHOLE_WATER"))
        assertTrue(parsed.contains("INTERLOCK"))
        assertTrue(parsed.contains("LANDSCAPING"))
        assertTrue(parsed.contains("HVAC_AC"))
        assertTrue(parsed.contains("SECURITY_CCTV"))
        assertTrue(parsed.contains("SMART_ACCESS"))
        assertTrue(parsed.contains("SCAFFOLD_RENTAL"))
        assertTrue(parsed.contains("ARCHITECTURE"))
        assertTrue(parsed.contains("SITE_ENGINEERING"))
        assertTrue(parsed.contains("SURVEY_GEOTECH"))

        val subset = parseAllowedVerticalsCsv("excavation_concrete, architecture, site_engineering, survey_geotech, unknown_trade")
        assertEquals(listOf("EXCAVATION_CONCRETE", "ARCHITECTURE", "SITE_ENGINEERING", "SURVEY_GEOTECH"), subset)
    }

    @Test
    fun adminSubscriptionQuotaDeviceExpiryAndVerticalDeltaHelpersWorkBiDirectionally() {
        // Increasing and reducing quote limits (including transitioning from Unlimited -1)
        assertEquals(30, adjustAdminQuoteLimit(currentMax = -1, delta = 5))
        assertEquals(20, adjustAdminQuoteLimit(currentMax = -1, delta = -5))
        assertEquals(0, adjustAdminQuoteLimit(currentMax = 3, delta = -10))
        assertEquals(25, adjustAdminQuoteLimit(currentMax = 15, delta = 10))

        // Cycle usage adjustment clamps safely between 0 and finite maxQuotes
        assertEquals(4, adjustAdminCycleUsage(currentUsed = 2, delta = 2, maxQuotes = 10))
        assertEquals(10, adjustAdminCycleUsage(currentUsed = 8, delta = 5, maxQuotes = 10))
        assertEquals(0, adjustAdminCycleUsage(currentUsed = 1, delta = -4, maxQuotes = 10))
        assertEquals(12, adjustAdminCycleUsage(currentUsed = 10, delta = 2, maxQuotes = -1))

        // Device limit cannot fall below 1
        assertEquals(1, adjustAdminDeviceLimit(currentMaxDevices = 1, delta = -2))
        assertEquals(4, adjustAdminDeviceLimit(currentMaxDevices = 2, delta = 2))
        assertEquals(2, adjustAdminDeviceLimit(currentMaxDevices = -1, delta = -1))

        // Expiry date delta: extending expired account starts from nowEpoch; reducing trims from currentEndEpoch
        val expiredEnd = now - TimeUnit.DAYS.toMillis(5)
        assertEquals(
            now + TimeUnit.DAYS.toMillis(30),
            adjustAdminExpiryEpoch(currentEndEpoch = expiredEnd, deltaDays = 30, nowEpoch = now)
        )
        val futureEnd = now + TimeUnit.DAYS.toMillis(20)
        assertEquals(
            now + TimeUnit.DAYS.toMillis(13),
            adjustAdminExpiryEpoch(currentEndEpoch = futureEnd, deltaDays = -7, nowEpoch = now)
        )

        // Vertical presets & delta summary
        assertEquals(TradeType.entries.size, AdminVerticalPreset.ALL_VERTICALS.trades.size)
        val prev = listOf(TradeType.BLOCKWORK, TradeType.WELDING)
        val next = listOf(TradeType.BLOCKWORK, TradeType.TILING, TradeType.POP)
        val summary = summarizeVerticalDelta(prev, next)
        assertTrue(summary.contains("+2 added"))
        assertTrue(summary.contains("-1 removed"))
        assertTrue(summarizeVerticalDelta(prev, prev).contains("unchanged"))
    }

    @Test
    fun rememberedAccountHintsEncodeDecodeAndUpsertSafelyWithoutSecrets() {
        val h1 = RememberedAccountHint("u1", "Artisan1@Example.com", "Chidi Okafor", "Chidi Glass", "ARTISAN")
        val h2 = RememberedAccountHint("u2", "eng@example.com", "Ngozi Ade", "Ngozi Civil", "SITE_ENGINEER")

        val merged = upsertRememberedAccountHint(listOf(h1), h2)
        assertEquals(listOf("u2", "u1"), merged.map { it.userId })

        // Re-upserting u1 updates fields, normalizes email lowercase, and moves to front without duplicating
        val h1Updated = h1.copy(businessName = "Chidi Aluminum Pro")
        val deduped = upsertRememberedAccountHint(merged, h1Updated)
        assertEquals(listOf("u1", "u2"), deduped.map { it.userId })
        assertEquals("artisan1@example.com", deduped.first().email)
        assertEquals("Chidi Aluminum Pro", deduped.first().businessName)

        // Caps at maxItems safely
        val cappedList = (1..12).fold(emptyList<RememberedAccountHint>()) { acc, idx ->
            upsertRememberedAccountHint(
                acc,
                RememberedAccountHint("id$idx", "u$idx@q.test", "User $idx", "Biz $idx", "ARTISAN"),
                maxItems = 8
            )
        }
        assertEquals(8, cappedList.size)
        assertEquals("id12", cappedList.first().userId)

        // JSON codec round-trip + malformed JSON resilience
        val encoded = encodeRememberedAccountHints(deduped)
        assertFalse(encoded.contains("password", ignoreCase = true))
        assertFalse(encoded.contains("token", ignoreCase = true))
        assertEquals(deduped, decodeRememberedAccountHints(encoded))
        assertTrue(decodeRememberedAccountHints("not-valid-json").isEmpty())
    }

    @Test
    fun projectStatusCycleAndGuidedTradeGroupsCoverAllSchemaValues() {
        assertEquals("IN_PROGRESS", nextProjectStatus("PLANNING"))
        assertEquals("ON_HOLD", nextProjectStatus("IN_PROGRESS"))
        assertEquals("COMPLETED", nextProjectStatus("ON_HOLD"))
        assertEquals("PLANNING", nextProjectStatus("COMPLETED"))
        assertEquals("PLANNING", nextProjectStatus("UNKNOWN"))

        val grouped = TradeType.entries.groupBy { tradeGroupFor(it) }
        assertEquals(25, TradeType.entries.size)
        assertFalse(grouped.containsKey(TradeCategoryGroup.ALL))
        assertTrue(grouped[TradeCategoryGroup.DESIGN_ENGINEERING].orEmpty().isNotEmpty())
        assertTrue(grouped[TradeCategoryGroup.BUILDING].orEmpty().isNotEmpty())
        assertTrue(grouped[TradeCategoryGroup.FINISHES].orEmpty().isNotEmpty())
        assertTrue(grouped[TradeCategoryGroup.MEP_SOLAR].orEmpty().isNotEmpty())
        assertTrue(grouped[TradeCategoryGroup.OUTDOOR_HIRE].orEmpty().isNotEmpty())
        assertEquals(25, grouped.values.sumOf { it.size })
    }

    @Test
    fun combinedYearsMonthsWeeksDaysDurationArithmeticHandlesCalendarAndCombinedPlans() {
        val baseCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.JANUARY, 31, 0, 0, 0)
        }
        val jan31 = baseCal.timeInMillis

        // 1 month from Jan 31 clamps cleanly to Feb 28 in non-leap year 2026 (28 days)
        val plusOneMonth = addDurationToEpoch(jan31, months = 1)
        assertEquals(28, computeDurationDays(jan31, plusOneMonth))

        // Combined 1 year + 2 months + 3 weeks + 5 days from 2026-01-31 -> 2027-03-31 + 26 days
        val combinedEnd = addDurationToEpoch(jan31, years = 1, months = 2, weeks = 3, days = 5)
        val combinedDays = computeDurationDays(jan31, combinedEnd)
        assertEquals(450, combinedDays)

        val label = SubscriptionDurationInput(years = 1, months = 2, weeks = 3, days = 5).formattedLabel()
        assertEquals("1 yr, 2 mos, 3 wks, 5 days", label)
        assertFalse(SubscriptionDurationInput(years = 0, months = 1).isZero())
        assertTrue(SubscriptionDurationInput().isZero())
    }

    @Test
    fun subscriptionRateEstimateCalculatesDayVerticalAndQuotePackCostsAccurately() {
        val config = SubscriptionPaymentConfig(
            ownerContactPhone = "+2348012345678",
            ownerWhatsAppNumber = "+2348012345678",
            ownerBankName = "GTBank",
            ownerAccountNumber = "0123456789",
            ownerAccountName = "Quote Ridge Ltd",
            ownerPaymentInstructions = "1. Transfer\n2. Send receipt",
            ratePerDayNgn = 200.0,
            ratePerVerticalNgn = 1500.0,
            ratePerQuoteNgn = 2500.0,
            quotesPerRateUnit = 10
        )
        assertTrue(config.hasAnyPublicInfo())
        assertTrue(config.hasContactInfo())
        assertTrue(config.hasBankInfo())
        assertTrue(config.hasRatesConfigured())

        // 30 days (6,000) + 3 verticals (4,500) + 25 quotes @ pack of 10 -> ceil(25/10)=3 packs (7,500) => 18,000
        val packEstimate = calculateSubscriptionRateEstimate(
            config = config,
            durationDays = 30,
            verticalCount = 3,
            maxQuotes = 25
        )
        assertEquals(3, packEstimate.quotePackCount)
        assertFalse(packEstimate.hasUnlimitedQuotes)
        assertEquals(6000.0, packEstimate.daysCostNgn, 0.01)
        assertEquals(4500.0, packEstimate.verticalsCostNgn, 0.01)
        assertEquals(7500.0, packEstimate.quotesCostNgn, 0.01)
        assertEquals(18000.0, packEstimate.totalEstimatedNgn, 0.01)

        // Unlimited quotes (-1) charges 0 quote packs
        val unlimitedEstimate = calculateSubscriptionRateEstimate(
            config = config,
            durationDays = 30,
            verticalCount = 2,
            maxQuotes = -1
        )
        assertTrue(unlimitedEstimate.hasUnlimitedQuotes)
        assertEquals(0, unlimitedEstimate.quotePackCount)
        assertEquals(0.0, unlimitedEstimate.quotesCostNgn, 0.01)
        assertEquals(9000.0, unlimitedEstimate.totalEstimatedNgn, 0.01)
    }

    @Test
    fun limitPeriodWindowsRollOverAutomaticallyAndNormalizeRates() {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val subStart = now - 10L * dayMs
        val subEnd = subStart + 60L * dayMs

        // Weekly window: anchor at subStart, day 10 is in week index 1 (days 7..14)
        val weekBounds = computeLimitWindowBounds(
            period = LimitPeriodType.PER_WEEK,
            customDays = 7,
            subscriptionStartEpoch = subStart,
            subscriptionEndEpoch = subEnd,
            nowEpoch = now
        )
        assertTrue(weekBounds.isRecurring)
        assertEquals(7, weekBounds.periodDays)
        assertEquals(subStart + 7L * dayMs, weekBounds.windowStartEpoch)

        // Prior week window exhausted -> automatically resets effective used count to 0 in new week
        val oldWindowUsed = resolveEffectiveQuotesUsed(
            rawQuotesUsed = 5,
            storedWindowStartEpoch = subStart,
            period = LimitPeriodType.PER_WEEK,
            customDays = 7,
            subscriptionStartEpoch = subStart,
            subscriptionEndEpoch = subEnd,
            nowEpoch = now
        )
        assertEquals(0, oldWindowUsed)

        // UserSession blocked within current window unblocks on rollover into next window
        val weeklySession = UserSession(
            userId = "u-week",
            email = "week@quoteridge.test",
            fullName = "Chidi",
            businessName = "Chidi Works",
            businessPhone = "0801",
            businessAddress = "Lagos",
            role = "ARTISAN",
            subscriptionStartEpoch = subStart,
            subscriptionEndEpoch = subEnd,
            maxQuotes = 5,
            quotesUsed = 5,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = now,
            quoteLimitPeriod = LimitPeriodType.PER_WEEK,
            quoteLimitCustomDays = 7,
            quoteWindowStartEpoch = weekBounds.windowStartEpoch
        )
        assertFalse(weeklySession.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.QUOTA_REACHED, weeklySession.blockReason(now))
        val nextWeekNow = weekBounds.windowStartEpoch + 8L * dayMs
        assertTrue(weeklySession.isSubscriptionValid(nextWeekNow))
        assertEquals(5, weeklySession.remainingQuotes(nextWeekNow))

        // RateTimeUnit normalization + recurring rate quote pack calculation
        val customConfig = SubscriptionPaymentConfig(
            rateTimeUnit = RateTimeUnit.PER_MONTH,
            rateTimeCustomDays = 30,
            rateTimeAmountNgn = 6000.0, // 200 NGN / day
            ratePerVerticalNgn = 1000.0,
            ratePerQuoteNgn = 1500.0,
            quotesPerRateUnit = 5,
            rateQuotePeriod = LimitPeriodType.PER_MONTH,
            rateQuoteCustomDays = 30
        )
        assertEquals(200.0, customConfig.effectiveRatePerDayNgn(), 0.01)
        // 60 days = 2 monthly cycles * 5 quotes/mo = 10 quotes = 2 packs -> 3,000 NGN quotes + 12,000 days + 2,000 verts = 17,000
        val estimate = calculateSubscriptionRateEstimate(
            config = customConfig,
            durationDays = 60,
            verticalCount = 2,
            maxQuotes = 5,
            quoteLimitPeriod = LimitPeriodType.PER_MONTH,
            quoteLimitCustomDays = 30
        )
        assertEquals(2, estimate.quotePackCount)
        assertEquals(12000.0, estimate.daysCostNgn, 0.01)
        assertEquals(2000.0, estimate.verticalsCostNgn, 0.01)
        assertEquals(3000.0, estimate.quotesCostNgn, 0.01)
        assertEquals(17000.0, estimate.totalEstimatedNgn, 0.01)

        // ManagedUserAccount custom period summary
        val managed = sampleUser("m1", "Bola", "Bola Steel", daysOffset = 40, maxQuotes = 8, quotesUsed = 3).copy(
            quoteLimitPeriod = LimitPeriodType.CUSTOM_DAYS,
            quoteLimitCustomDays = 14,
            quoteWindowStartEpoch = now - 2L * dayMs
        )
        assertTrue(managed.quoteLimitSummary(now).contains("3/8 per 14d"))
    }

    @Test
    fun sellerRoleBypassesQuoteCapsAndIntegratesWithAdminFiltersAndStats() {
        assertEquals(ROLE_SELLER, normalizeRoleToken("vendor"))
        assertEquals(ROLE_SELLER, normalizeRoleToken("Seller"))
        assertEquals(ROLE_SELLER, normalizeRoleToken("SHOP"))
        assertEquals("Seller", roleDisplayName("SELLER"))

        val sellerSession = UserSession(
            userId = "sel-1",
            email = "shop@quoteridge.test",
            fullName = "Alhaji Bala",
            businessName = "Bala Building Supply",
            businessPhone = "08030001111",
            businessAddress = "Line C, Dei-Dei",
            role = "SELLER",
            subscriptionStartEpoch = now - TimeUnit.DAYS.toMillis(5),
            subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(30),
            maxQuotes = 0,
            quotesUsed = 99,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = now,
            attendantName = "Sadiq",
            contactNumbers = "08030002222",
            contactEmail = "sales@balasupply.ng",
            shopNumber = "B12A",
            state = "FCT (Abuja)",
            lga = "Bwari",
            marketOrPlaza = "Dei-Dei Building Materials Market",
            productCategories = "Plumbing,Electrical"
        )
        assertTrue(sellerSession.isSeller)
        assertTrue(sellerSession.isSubscriptionValid(now))
        assertEquals(SubscriptionBlockReason.NONE, sellerSession.blockReason(now))
        assertEquals(listOf("Plumbing", "Electrical"), sellerSession.productCategoryList())
        assertTrue(sellerSession.locationSummary().contains("Dei-Dei"))

        // Expired Seller is still blocked by subscription days
        val expiredSeller = sellerSession.copy(subscriptionEndEpoch = now - 1000L)
        assertEquals(SubscriptionBlockReason.DAYS_EXPIRED, expiredSeller.blockReason(now))

        val artisan = sampleUser("u1", "Ayo", "Ayo Fab", role = "ARTISAN", daysOffset = 20)
        val seller = sampleUser("s1", "Bala", "Bala Building Supply", role = "SELLER", daysOffset = 20, maxQuotes = 0, quotesUsed = 50).copy(
            attendantName = "Sadiq",
            shopNumber = "B12A",
            contactEmail = "sales@balasupply.ng",
            state = "FCT (Abuja)",
            lga = "Bwari",
            marketOrPlaza = "Dei-Dei Building Materials Market"
        )
        val stats = computeAdminDashboardStats(listOf(artisan, seller), now)
        assertEquals(2, stats.totalRegistered)
        assertEquals(1, stats.artisanCount)
        assertEquals(1, stats.sellerCount)
        assertEquals(2, stats.activeCount)
        assertEquals(0, stats.expiringOrExpiredCount)

        assertEquals(listOf("s1"), filterManagedAccounts(listOf(artisan, seller), "", AdminAccountFilter.SELLERS, now).map { it.id })
        assertEquals(listOf("s1"), filterManagedAccounts(listOf(artisan, seller), "B12A", AdminAccountFilter.ALL, now).map { it.id })
        assertEquals(listOf("s1"), filterManagedAccounts(listOf(artisan, seller), "Dei-Dei", AdminAccountFilter.ALL, now).map { it.id })
        assertEquals(listOf("s1"), filterManagedAccounts(listOf(artisan, seller), "sales@balasupply.ng", AdminAccountFilter.ALL, now).map { it.id })
    }

    @Test
    fun nigeriaLocationsAndSellerInventoryFiltersWorkAccurately() {
        assertEquals(37, NIGERIA_STATES.size)
        assertTrue(NIGERIA_STATES.contains("Lagos"))
        assertTrue(NIGERIA_STATES.contains("FCT (Abuja)"))
        assertTrue(lgasForState("Lagos").contains("Ikeja"))
        assertTrue(lgasForState("FCT (Abuja)").contains("Abuja Municipal (AMAC)"))
        assertTrue(lgasForState("").isEmpty())
        assertEquals("Wuse Market, Abuja Municipal (AMAC), FCT (Abuja)", formatLocationSummary("FCT (Abuja)", "Abuja Municipal (AMAC)", "Wuse Market"))
        assertEquals(listOf("Plumbing", "Tiling"), parseCsvList(encodeCsvList(listOf(" Plumbing ", "Tiling", "Plumbing"))))

        val p1 = SellerProductEntity(
            id = 1L,
            productUid = "p-1",
            sellerUserId = "s1",
            name = "Dangote Cement 50kg",
            category = "Blockwork & Masonry",
            brandOrSpec = "42.5N",
            skuCode = "CEM-50",
            description = "Fresh stock",
            unitLabel = "bag",
            priceNgn = 9500.0,
            stockQuantity = 120,
            isAvailable = true,
            isNegotiable = false,
            minOrderQuantity = 1,
            updatedAt = 200L
        )
        val p2 = SellerProductEntity(
            id = 2L,
            productUid = "p-2",
            sellerUserId = "s1",
            name = "Copper Wire 2.5mm",
            category = "Electrical",
            brandOrSpec = "Cutix",
            skuCode = "EL-25",
            description = "Original coil",
            unitLabel = "coil",
            priceNgn = 58000.0,
            stockQuantity = 0,
            isAvailable = false,
            isNegotiable = true,
            minOrderQuantity = 1,
            updatedAt = 100L
        )
        val stats = computeSellerInventoryStats(listOf(p1, p2))
        assertEquals(2, stats.totalProducts)
        assertEquals(1, stats.availableCount)
        assertEquals(1, stats.outOfStockCount)
        assertEquals(1, stats.negotiableCount)

        assertEquals(listOf("p-1"), filterAndSortSellerProducts(listOf(p1, p2), "", SellerProductFilter.IN_STOCK, "").map { it.productUid })
        assertEquals(listOf("p-2"), filterAndSortSellerProducts(listOf(p1, p2), "", SellerProductFilter.OUT_OF_STOCK, "").map { it.productUid })
        assertEquals(listOf("p-2"), filterAndSortSellerProducts(listOf(p1, p2), "", SellerProductFilter.NEGOTIABLE, "").map { it.productUid })
        assertEquals(listOf("p-1"), filterAndSortSellerProducts(listOf(p1, p2), "CEM-50", SellerProductFilter.ALL, "").map { it.productUid })
        assertEquals(listOf("p-2"), filterAndSortSellerProducts(listOf(p1, p2), "", SellerProductFilter.ALL, "Electrical").map { it.productUid })
    }

    @Test
    fun locationCoordinateHelpersValidateFormatParseAndBuildFreeTierMapUrls() {
        assertTrue(isValidCoordinates(9.076479, 7.398574))
        assertTrue(isValidCoordinates(-90.0, -180.0))
        assertTrue(isValidCoordinates(90.0, 180.0))
        assertFalse(isValidCoordinates(null, 7.398574))
        assertFalse(isValidCoordinates(91.0, 7.398574))
        assertFalse(isValidCoordinates(9.0, 181.0))
        assertFalse(isValidCoordinates(Double.NaN, 7.3))

        assertEquals("9.07648, 7.39857", formatCoordinates(9.076479, 7.398574))
        assertEquals("9.076479, 7.398574", formatCoordinates(9.076479, 7.398574, decimals = 6))
        assertEquals("", formatCoordinates(95.0, 7.0))

        assertEquals(Pair(null, null), parseCoordinatePair("  ", ""))
        assertEquals(Pair(9.0765, 7.3986), parseCoordinatePair("9.0765", "7.3986"))
        assertEquals(null, parseCoordinatePair("9.0765", ""))
        assertEquals(null, parseCoordinatePair("95.0", "7.3986"))
        assertEquals(null, parseCoordinatePair("abc", "7.3986"))

        val geo = buildGeoIntentUri(9.076479, 7.398574, "Dei-Dei Plaza")
        assertTrue(geo.startsWith("geo:9.076479,7.398574?q=9.076479,7.398574("))
        assertTrue(geo.contains("Dei-Dei%20Plaza"))

        val osm = buildOpenStreetMapUrl(9.076479, 7.398574, zoom = 16)
        assertEquals("https://www.openstreetmap.org/?mlat=9.076479&mlon=7.398574#map=16/9.076479/7.398574", osm)

        val gmaps = buildGoogleMapsDirectionsUrl(9.076479, 7.398574)
        assertEquals("https://www.google.com/maps/dir/?api=1&destination=9.076479,7.398574", gmaps)

        assertEquals(9.0765 to 7.3986, defaultNigeriaMapCenter("FCT (Abuja)"))
        assertEquals(6.5244 to 3.3792, defaultNigeriaMapCenter("Lagos"))
        assertEquals(9.0820 to 8.6753, defaultNigeriaMapCenter(""))

        val session = UserSession(
            userId = "u-gps",
            email = "gps@quoteridge.test",
            fullName = "Ada",
            businessName = "Ada Works",
            businessPhone = "0801",
            businessAddress = "Abuja",
            role = "ARTISAN",
            subscriptionStartEpoch = now,
            subscriptionEndEpoch = now + 86_400_000L,
            maxQuotes = 10,
            quotesUsed = 0,
            isActive = true,
            sessionToken = "tok",
            authSource = "SUPABASE",
            lastSyncedEpoch = now,
            latitude = 9.076479,
            longitude = 7.398574,
            locationUpdatedAtEpoch = now
        )
        assertTrue(session.hasLocationCoordinates())
        assertEquals("9.07648, 7.39857", session.coordinatesSummary())
        assertFalse(session.copy(latitude = null).hasLocationCoordinates())
    }
}


