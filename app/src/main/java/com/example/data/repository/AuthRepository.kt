// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.repository

import android.os.Build
import android.os.SystemClock
import android.util.Base64
import com.example.data.local.AuthoritativeClockResult
import com.example.data.local.DEFAULT_VERTICALS_CSV
import com.example.data.local.LimitPeriodType
import com.example.data.local.LocalAccountEntity
import com.example.data.local.PlatformSettingsEntity
import com.example.data.local.QuotationDao
import com.example.data.local.RateTimeUnit
import com.example.data.local.RememberedAccountHint
import com.example.data.local.SessionPreferences
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.data.local.parseAllowedVerticalsCsv
import com.example.data.local.resolveEffectiveQuotesUsed
import com.example.domain.model.TradeType
import com.example.domain.model.formatCoordinates
import com.example.domain.model.formatLocationSummary
import com.example.domain.model.isValidCoordinates
import com.example.domain.model.normalizeRoleToken
import com.example.domain.model.parseCsvList
import com.example.domain.model.roleDisplayName
import com.example.data.remote.AdminCreateUserRpcRequest
import com.example.data.remote.AdminListUsersRpcRequest
import com.example.data.remote.AdminResetPasswordRpcRequest
import com.example.data.remote.AdminRevokeDevicesRpcRequest
import com.example.data.remote.AdminSetUserPlanTierRpcRequest
import com.example.data.remote.AdminUpdateSubscriptionRpcRequest
import com.example.data.remote.AdminUpdateSubscriptionSettingsRpcRequest
import com.example.data.remote.BootstrapAdminRpcRequest
import com.example.data.remote.ChangeMyPasswordRpcRequest
import com.example.data.remote.IncrementQuoteUsageRpcRequest
import com.example.data.remote.LoginRpcRequest
import com.example.data.remote.PlatformSubscriptionSettingsDto
import com.example.data.remote.RefreshProfileRpcRequest
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseUserDto
import com.example.data.remote.UpdateBrandingRpcRequest
import com.example.data.remote.UpdateMyLogoRpcRequest
import java.util.Calendar
import kotlin.math.ceil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AdminAccountStatus(val label: String) {
    OWNER("OWNER"),
    ACTIVE("ACTIVE"),
    EXPIRING_SOON("EXPIRING"),
    EXPIRED("EXPIRED"),
    QUOTA_REACHED("LIMIT HIT"),
    SUSPENDED("SUSPENDED")
}

enum class AdminAccountFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING_OR_EXPIRED("Expiring/Exp."),
    SUSPENDED("Suspended"),
    ARTISANS("Artisans"),
    ENGINEERS("Engineers"),
    SELLERS("Sellers")
}

data class AdminDashboardStats(
    val totalRegistered: Int = 0,
    val activeCount: Int = 0,
    val expiringOrExpiredCount: Int = 0,
    val suspendedCount: Int = 0,
    val artisanCount: Int = 0,
    val engineerCount: Int = 0,
    val sellerCount: Int = 0
)

data class ManagedUserAccount(
    val id: String,
    val email: String,
    val fullName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val role: String,
    val subscriptionStartEpoch: Long,
    val subscriptionEndEpoch: Long,
    val maxQuotes: Int = -1,
    val quotesUsed: Int = 0,
    val maxDevices: Int = 1,
    val activeDevicesCount: Int = 1,
    val allowedVerticals: List<String> = TradeType.entries.map { it.name },
    val isActive: Boolean,
    val customPlanPriceNgn: Double? = null,
    val adminNotes: String = "",
    val quoteLimitPeriod: LimitPeriodType = LimitPeriodType.ENTIRE_PLAN,
    val quoteLimitCustomDays: Int = 30,
    val quoteWindowStartEpoch: Long = subscriptionStartEpoch,
    val attendantName: String = "",
    val contactNumbers: String = "",
    val contactEmail: String = "",
    val shopNumber: String = "",
    val state: String = "",
    val lga: String = "",
    val marketOrPlaza: String = "",
    val productCategories: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationUpdatedAtEpoch: Long = 0L,
    val planTier: String = "FREE", // FREE, PAID, PREMIUM
    val logoUrl: String = ""
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
    val isPremiumPlan: Boolean get() = planTier.equals("PREMIUM", ignoreCase = true)
    val isSiteEngineer: Boolean get() = role.equals("SITE_ENGINEER", ignoreCase = true)
    val isSeller: Boolean get() = role.equals("SELLER", ignoreCase = true)

    fun roleDisplayLabel(): String = roleDisplayName(role)

    fun productCategoryList(): List<String> = parseCsvList(productCategories)

    fun locationSummary(): String = formatLocationSummary(state, lga, marketOrPlaza)

    fun hasLocationCoordinates(): Boolean = isValidCoordinates(latitude, longitude)

    fun coordinatesSummary(): String = formatCoordinates(latitude, longitude)

    fun enabledTrades(): List<TradeType> {
        if (isAdmin) return TradeType.entries
        val set = allowedVerticals.map { it.uppercase() }.toSet()
        val matched = TradeType.entries.filter { it.name in set }
        return matched.ifEmpty { TradeType.entries }
    }

    fun effectiveQuotesUsed(now: Long = System.currentTimeMillis()): Int =
        resolveEffectiveQuotesUsed(
            rawQuotesUsed = quotesUsed,
            storedWindowStartEpoch = quoteWindowStartEpoch,
            period = quoteLimitPeriod,
            customDays = quoteLimitCustomDays,
            subscriptionStartEpoch = subscriptionStartEpoch,
            subscriptionEndEpoch = subscriptionEndEpoch,
            nowEpoch = now
        )

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = !isAdmin && subscriptionEndEpoch <= now

    fun isQuotaExhausted(now: Long = System.currentTimeMillis()): Boolean {
        if (isAdmin || isSeller) return false
        val used = effectiveQuotesUsed(now)
        return maxQuotes == 0 || (maxQuotes > 0 && used >= maxQuotes)
    }

    fun remainingQuotes(now: Long = System.currentTimeMillis()): Int =
        if (isAdmin || isSeller || maxQuotes < 0) Int.MAX_VALUE else (maxQuotes - effectiveQuotesUsed(now)).coerceAtLeast(0)

    fun daysRemaining(now: Long = System.currentTimeMillis()): Long {
        if (isAdmin) return Long.MAX_VALUE
        val diff = subscriptionEndEpoch - now
        return if (diff <= 0L) 0L else (diff / (1000L * 60L * 60L * 24L)) + 1L
    }

    fun status(now: Long = System.currentTimeMillis()): AdminAccountStatus = when {
        isAdmin -> AdminAccountStatus.OWNER
        !isActive -> AdminAccountStatus.SUSPENDED
        isExpired(now) -> AdminAccountStatus.EXPIRED
        isQuotaExhausted(now) -> AdminAccountStatus.QUOTA_REACHED
        daysRemaining(now) <= 7L -> AdminAccountStatus.EXPIRING_SOON
        else -> AdminAccountStatus.ACTIVE
    }

    fun quoteLimitSummary(now: Long = System.currentTimeMillis()): String {
        if (isSeller) return "Shop Account (No Quote Cap)"
        val suffix = quoteLimitPeriod.displaySuffix(quoteLimitCustomDays)
        return if (maxQuotes < 0) {
            "Unlimited ($suffix)"
        } else {
            "${effectiveQuotesUsed(now)}/$maxQuotes $suffix"
        }
    }
}

fun computeAdminDashboardStats(
    accounts: List<ManagedUserAccount>,
    now: Long = System.currentTimeMillis()
): AdminDashboardStats {
    val registered = accounts.filterNot { it.isAdmin }
    var active = 0
    var expiringOrExpired = 0
    var suspended = 0
    var artisans = 0
    var engineers = 0
    var sellers = 0

    registered.forEach { user ->
        when {
            user.isSeller -> sellers++
            user.isSiteEngineer -> engineers++
            else -> artisans++
        }
        when (user.status(now)) {
            AdminAccountStatus.ACTIVE -> active++
            AdminAccountStatus.EXPIRING_SOON -> {
                active++
                expiringOrExpired++
            }
            AdminAccountStatus.EXPIRED, AdminAccountStatus.QUOTA_REACHED -> expiringOrExpired++
            AdminAccountStatus.SUSPENDED -> suspended++
            AdminAccountStatus.OWNER -> Unit
        }
    }

    return AdminDashboardStats(
        totalRegistered = registered.size,
        activeCount = active,
        expiringOrExpiredCount = expiringOrExpired,
        suspendedCount = suspended,
        artisanCount = artisans,
        engineerCount = engineers,
        sellerCount = sellers
    )
}

enum class AdminVerticalPreset(val label: String, val trades: List<TradeType>) {
    ALL_VERTICALS("All 25 Trades", TradeType.entries),
    STRUCTURAL_CIVIL(
        "Structural & Civil",
        listOf(
            TradeType.EXCAVATION_CONCRETE,
            TradeType.BLOCKWORK,
            TradeType.IRON_BENDING,
            TradeType.ROOFING_WOOD,
            TradeType.PLASTERING,
            TradeType.SCAFFOLD_RENTAL,
            TradeType.WELDING,
            TradeType.ALUMINUM
        )
    ),
    MEP_AND_SOLAR(
        "MEP, Borehole & Solar",
        listOf(TradeType.ELECTRICAL, TradeType.PLUMBING, TradeType.BOREHOLE_WATER, TradeType.SOLAR, TradeType.HVAC_AC)
    ),
    INTERIOR_FINISHES(
        "Finishes & Cabinetry",
        listOf(
            TradeType.PLASTERING,
            TradeType.PAINTING,
            TradeType.TILING,
            TradeType.POP,
            TradeType.CABINETRY_JOINERY,
            TradeType.GLASS_CUBICLES,
            TradeType.ALUMINUM
        )
    ),
    EXTERIOR_AND_SECURITY(
        "Paving, Garden & Smart Security",
        listOf(
            TradeType.INTERLOCK,
            TradeType.LANDSCAPING,
            TradeType.SECURITY_CCTV,
            TradeType.SMART_ACCESS,
            TradeType.WELDING,
            TradeType.SOLAR
        )
    )
}

fun adjustAdminQuoteLimit(currentMax: Int, delta: Int, unlimitedAsBase: Int = 25): Int {
    if (delta == 0) return currentMax
    val base = if (currentMax < 0) unlimitedAsBase else currentMax
    return (base + delta).coerceAtLeast(0)
}

fun adjustAdminCycleUsage(currentUsed: Int, delta: Int, maxQuotes: Int): Int {
    val next = (currentUsed + delta).coerceAtLeast(0)
    return if (maxQuotes >= 0) next.coerceAtMost(maxQuotes) else next
}

fun adjustAdminDeviceLimit(currentMaxDevices: Int, delta: Int, unlimitedAsBase: Int = 3): Int {
    if (delta == 0) return currentMaxDevices
    val base = if (currentMaxDevices < 0) unlimitedAsBase else currentMaxDevices
    return (base + delta).coerceAtLeast(1)
}

fun adjustAdminExpiryEpoch(
    currentEndEpoch: Long,
    deltaDays: Int,
    nowEpoch: Long = System.currentTimeMillis()
): Long {
    val base = if (deltaDays > 0) maxOf(currentEndEpoch, nowEpoch) else currentEndEpoch
    return base + TimeUnit.DAYS.toMillis(deltaDays.toLong())
}

data class SubscriptionDurationInput(
    val years: Int = 0,
    val months: Int = 0,
    val weeks: Int = 0,
    val days: Int = 0
) {
    fun isZero(): Boolean = years <= 0 && months <= 0 && weeks <= 0 && days <= 0

    fun formattedLabel(): String {
        val parts = buildList {
            if (years > 0) add("${years} yr${if (years == 1) "" else "s"}")
            if (months > 0) add("${months} mo${if (months == 1) "" else "s"}")
            if (weeks > 0) add("${weeks} wk${if (weeks == 1) "" else "s"}")
            if (days > 0) add("${days} day${if (days == 1) "" else "s"}")
        }
        return if (parts.isEmpty()) "0 days" else parts.joinToString(", ")
    }
}

fun addDurationToEpoch(
    baseEpoch: Long,
    years: Int = 0,
    months: Int = 0,
    weeks: Int = 0,
    days: Int = 0
): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = baseEpoch
    val safeYears = years.coerceAtLeast(0)
    val safeMonths = months.coerceAtLeast(0)
    val safeExtraDays = (weeks.coerceAtLeast(0) * 7) + days.coerceAtLeast(0)
    if (safeYears > 0) cal.add(Calendar.YEAR, safeYears)
    if (safeMonths > 0) cal.add(Calendar.MONTH, safeMonths)
    if (safeExtraDays > 0) cal.add(Calendar.DAY_OF_YEAR, safeExtraDays)
    return cal.timeInMillis
}

fun computeDurationDays(startEpoch: Long, endEpoch: Long): Int {
    val diff = (endEpoch - startEpoch).coerceAtLeast(0L)
    return (diff / TimeUnit.DAYS.toMillis(1)).toInt()
}

data class SubscriptionRateEstimate(
    val durationDays: Int,
    val verticalCount: Int,
    val maxQuotes: Int,
    val quotesPerRateUnit: Int,
    val quotePackCount: Int,
    val hasUnlimitedQuotes: Boolean,
    val daysCostNgn: Double,
    val verticalsCostNgn: Double,
    val quotesCostNgn: Double,
    val totalEstimatedNgn: Double,
    val quoteLimitPeriod: LimitPeriodType = LimitPeriodType.ENTIRE_PLAN,
    val quoteLimitCustomDays: Int = 30
)

fun calculateSubscriptionRateEstimate(
    config: SubscriptionPaymentConfig,
    durationDays: Int,
    verticalCount: Int,
    maxQuotes: Int,
    quoteLimitPeriod: LimitPeriodType = config.rateQuotePeriod,
    quoteLimitCustomDays: Int = config.rateQuoteCustomDays
): SubscriptionRateEstimate {
    val safeDays = durationDays.coerceAtLeast(0)
    val safeVerticals = verticalCount.coerceAtLeast(0)
    val safeUnit = config.quotesPerRateUnit.coerceAtLeast(1)
    val safePeriodCustomDays = quoteLimitCustomDays.coerceIn(1, 3650)
    val periodDays = quoteLimitPeriod.periodDays(safePeriodCustomDays)
    val unlimitedQuotes = maxQuotes < 0
    val quotePacks = if (unlimitedQuotes || maxQuotes <= 0) {
        0
    } else if (quoteLimitPeriod != LimitPeriodType.ENTIRE_PLAN && periodDays > 0 && safeDays > 0) {
        val cycles = ceil(safeDays.toDouble() / periodDays.toDouble()).toInt().coerceAtLeast(1)
        val totalProjectedQuotes = maxQuotes.toLong() * cycles.toLong()
        ceil(totalProjectedQuotes.toDouble() / safeUnit.toDouble()).toInt()
    } else {
        ceil(maxQuotes.toDouble() / safeUnit.toDouble()).toInt()
    }
    val daysCost = safeDays * config.effectiveRatePerDayNgn().coerceAtLeast(0.0)
    val verticalsCost = safeVerticals * config.ratePerVerticalNgn.coerceAtLeast(0.0)
    val quotesCost = quotePacks * config.ratePerQuoteNgn.coerceAtLeast(0.0)
    return SubscriptionRateEstimate(
        durationDays = safeDays,
        verticalCount = safeVerticals,
        maxQuotes = maxQuotes,
        quotesPerRateUnit = safeUnit,
        quotePackCount = quotePacks,
        hasUnlimitedQuotes = unlimitedQuotes,
        daysCostNgn = daysCost,
        verticalsCostNgn = verticalsCost,
        quotesCostNgn = quotesCost,
        totalEstimatedNgn = daysCost + verticalsCost + quotesCost,
        quoteLimitPeriod = quoteLimitPeriod,
        quoteLimitCustomDays = safePeriodCustomDays
    )
}

fun summarizeVerticalDelta(previous: List<TradeType>, updated: List<TradeType>): String {
    val added = updated.filterNot { it in previous }
    val removed = previous.filterNot { it in updated }
    return when {
        added.isEmpty() && removed.isEmpty() -> "${updated.size} active vertical(s) (unchanged)"
        else -> buildList {
            if (added.isNotEmpty()) add("+${added.size} added (${added.joinToString(", ") { it.shortTitle }})")
            if (removed.isNotEmpty()) add("-${removed.size} removed (${removed.joinToString(", ") { it.shortTitle }})")
        }.joinToString(" • ")
    }
}

fun filterManagedAccounts(
    accounts: List<ManagedUserAccount>,
    query: String,
    filter: AdminAccountFilter,
    now: Long = System.currentTimeMillis()
): List<ManagedUserAccount> {
    val q = query.trim()
    return accounts
        .asSequence()
        .filterNot { it.isAdmin }
        .filter { user ->
            val st = user.status(now)
            when (filter) {
                AdminAccountFilter.ALL -> true
                AdminAccountFilter.ACTIVE -> st == AdminAccountStatus.ACTIVE || st == AdminAccountStatus.EXPIRING_SOON
                AdminAccountFilter.EXPIRING_OR_EXPIRED -> {
                    st == AdminAccountStatus.EXPIRING_SOON ||
                        st == AdminAccountStatus.EXPIRED ||
                        st == AdminAccountStatus.QUOTA_REACHED
                }
                AdminAccountFilter.SUSPENDED -> !user.isActive
                AdminAccountFilter.ARTISANS -> !user.isSiteEngineer && !user.isSeller
                AdminAccountFilter.ENGINEERS -> user.isSiteEngineer
                AdminAccountFilter.SELLERS -> user.isSeller
            }
        }
        .filter { user ->
            q.isEmpty() ||
                user.fullName.contains(q, ignoreCase = true) ||
                user.attendantName.contains(q, ignoreCase = true) ||
                user.businessName.contains(q, ignoreCase = true) ||
                user.shopNumber.contains(q, ignoreCase = true) ||
                user.email.contains(q, ignoreCase = true) ||
                user.contactEmail.contains(q, ignoreCase = true) ||
                user.businessPhone.contains(q, ignoreCase = true) ||
                user.contactNumbers.contains(q, ignoreCase = true) ||
                user.state.contains(q, ignoreCase = true) ||
                user.lga.contains(q, ignoreCase = true) ||
                user.marketOrPlaza.contains(q, ignoreCase = true) ||
                user.productCategories.contains(q, ignoreCase = true)
        }
        .sortedWith(
            compareBy<ManagedUserAccount>(
                {
                    when (it.status(now)) {
                        AdminAccountStatus.SUSPENDED -> 2
                        AdminAccountStatus.EXPIRED, AdminAccountStatus.QUOTA_REACHED -> 1
                        AdminAccountStatus.EXPIRING_SOON -> 0
                        AdminAccountStatus.ACTIVE -> 0
                        AdminAccountStatus.OWNER -> 3
                    }
                },
                { it.fullName.lowercase() }
            )
        )
        .toList()
}

sealed interface QuoteReservationOutcome {
    data class ReservedOnline(val updatedSession: UserSession) : QuoteReservationOutcome
    data class RejectedByServer(val message: String) : QuoteReservationOutcome
    data object OfflineFallback : QuoteReservationOutcome
}

class AuthRepository(
    private val dao: QuotationDao,
    private val sessionPrefs: SessionPreferences
) {
    val sessionFlow: Flow<UserSession?> = sessionPrefs.sessionFlow
    val forcedLogoutReasonFlow: Flow<String?> = sessionPrefs.forcedLogoutReasonFlow
    val rememberedAccountsFlow: Flow<List<RememberedAccountHint>> = sessionPrefs.rememberedAccountsFlow
    val subscriptionPaymentConfigFlow: Flow<SubscriptionPaymentConfig> = sessionPrefs.subscriptionPaymentConfigFlow

    fun isSupabaseConfigured(): Boolean = SupabaseClient.isConfigured()

    fun observePendingOfflineSyncCount(userId: String): Flow<Int> =
        dao.observeLocalAccountById(userId).map { it?.pendingQuotesDelta?.coerceAtLeast(0) ?: 0 }

    suspend fun removeRememberedAccount(userId: String) {
        sessionPrefs.removeRememberedAccount(userId)
    }

    suspend fun dismissForcedLogoutReason() {
        sessionPrefs.setForcedLogoutReason(null)
    }

    suspend fun evaluateDeviceClock(
        wallNow: Long = System.currentTimeMillis(),
        elapsedRealtimeNow: Long = SystemClock.elapsedRealtime()
    ): AuthoritativeClockResult {
        return sessionPrefs.evaluateDeviceClock(wallNow, elapsedRealtimeNow)
    }

    data class FirstRunCheckResult(
        val needsSetup: Boolean,
        val schemaMissing: Boolean = false
    )

    suspend fun needsFirstRunAdminSetup(): Boolean = checkFirstRunSetup().needsSetup

    suspend fun checkFirstRunSetup(): FirstRunCheckResult {
        val api = SupabaseClient.api
        if (api != null) {
            try {
                refreshSubscriptionPaymentConfig()
            } catch (_: Exception) {
            }
            try {
                val resp = api.hasAnyAdmin()
                if (resp.isSuccessful && resp.body() != null) {
                    val hasAdmin = resp.body() == true
                    if (hasAdmin) {
                        sessionPrefs.markAdminSetupCompleted()
                    } else {
                        // Never let stale local setup preferences hide Create Admin when remote Supabase has 0 admins.
                        sessionPrefs.clearAdminSetupCompleted()
                    }
                    return FirstRunCheckResult(needsSetup = !hasAdmin, schemaMissing = false)
                }
                val errBody = resp.errorBody()?.string()
                if (isSchemaCacheFunctionMissing(resp.code(), errBody)) {
                    return FirstRunCheckResult(needsSetup = true, schemaMissing = true)
                }
            } catch (_: Exception) {
                // Offline fallback check below
            }
        } else {
            refreshSubscriptionPaymentConfig()
        }
        if (isAdminSetupLocked()) {
            sessionPrefs.markAdminSetupCompleted()
            return FirstRunCheckResult(needsSetup = false, schemaMissing = false)
        }
        return FirstRunCheckResult(needsSetup = dao.countLocalAdmins() == 0, schemaMissing = false)
    }

    suspend fun isAdminSetupLocked(): Boolean {
        return sessionPrefs.adminSetupCompletedFlow.first() ||
            dao.countLocalAdmins() > 0 ||
            dao.countLocalAccounts() > 0
    }

    suspend fun bootstrapFirstAdmin(
        email: String,
        password: String,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        contactNumbers: String = "",
        contactEmail: String = "",
        state: String = "",
        lga: String = "",
        marketOrPlaza: String = "",
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<UserSession> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val ownerOrg = businessName.trim().ifBlank { "SiteSabi Administration" }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || password.length < 6 || fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide a valid email, owner name, and password (min 6 chars)."))
        }
        val validCoords = isValidCoordinates(latitude, longitude)
        val cleanLat = if (validCoords) latitude else null
        val cleanLng = if (validCoords) longitude else null

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val deviceId = sessionPrefs.getOrCreateDeviceId()
                val deviceName = buildDeviceLabel()
                val primaryResp = api.bootstrapFirstAdmin(
                    BootstrapAdminRpcRequest(
                        email = cleanEmail,
                        password = password,
                        fullName = fullName.trim(),
                        businessName = ownerOrg,
                        businessPhone = businessPhone.trim(),
                        businessAddress = businessAddress.trim(),
                        deviceId = deviceId,
                        deviceName = deviceName,
                        contactNumbers = contactNumbers.trim(),
                        contactEmail = contactEmail.trim(),
                        state = state.trim(),
                        lga = lga.trim(),
                        marketOrPlaza = marketOrPlaza.trim(),
                        latitude = cleanLat,
                        longitude = cleanLng
                    )
                )
                val primaryUser = primaryResp.body()?.firstOrNull()
                if (primaryResp.isSuccessful && primaryUser != null) {
                    syncServerClockFromDto(primaryUser)
                    val session = primaryUser.toSession("SUPABASE")
                    cacheLocalPasswordAccount(session, password)
                    sessionPrefs.saveCachedSupabaseAuth(session.userId, session.sessionToken, "SUPABASE")
                    rememberAccountHint(session)
                    sessionPrefs.saveSession(session)
                    return Result.success(session)
                }

                var rawErr = primaryResp.errorBody()?.string()
                var errCode = primaryResp.code()

                // Compatibility fallback if remote Supabase hosts an earlier v1 RPC signature
                if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    val legacyCandidates = listOf(
                        mapOf(
                            "p_email" to cleanEmail,
                            "p_password" to password,
                            "p_full_name" to fullName.trim(),
                            "p_business_name" to ownerOrg,
                            "p_business_phone" to businessPhone.trim()
                        ),
                        mapOf(
                            "p_email" to cleanEmail,
                            "p_password" to password,
                            "p_full_name" to fullName.trim(),
                            "p_business_name" to ownerOrg
                        ),
                        mapOf(
                            "p_email" to cleanEmail,
                            "p_password" to password,
                            "p_full_name" to fullName.trim(),
                            "p_business_phone" to businessPhone.trim()
                        ),
                        mapOf(
                            "p_email" to cleanEmail,
                            "p_password" to password,
                            "p_full_name" to fullName.trim()
                        )
                    )
                    for (candidate in legacyCandidates) {
                        val fallbackResp = api.bootstrapFirstAdminWithParams(candidate)
                        val fallbackUser = fallbackResp.body()?.firstOrNull()
                        if (fallbackResp.isSuccessful && fallbackUser != null) {
                            var session = fallbackUser.toSession("SUPABASE")
                            if (session.sessionToken.isNotBlank()) {
                                try {
                                    val brandResp = api.updateMyBranding(
                                        UpdateBrandingRpcRequest(
                                            userId = session.userId,
                                            sessionToken = session.sessionToken,
                                            fullName = fullName.trim(),
                                            businessName = ownerOrg,
                                            businessPhone = businessPhone.trim(),
                                            businessAddress = businessAddress.trim()
                                        )
                                    )
                                    brandResp.body()?.firstOrNull()?.let { updated ->
                                        session = updated.toSession("SUPABASE").copy(sessionToken = session.sessionToken)
                                    }
                                } catch (_: Exception) {
                                }
                            }
                            cacheLocalPasswordAccount(session, password)
                            sessionPrefs.saveCachedSupabaseAuth(session.userId, session.sessionToken, "SUPABASE")
                            rememberAccountHint(session)
                            sessionPrefs.saveSession(session)
                            return Result.success(session)
                        }
                        rawErr = fallbackResp.errorBody()?.string()
                        errCode = fallbackResp.code()
                        if (!isSchemaCacheFunctionMissing(errCode, rawErr)) {
                            break
                        }
                    }
                }

                if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    return Result.failure(
                        IllegalStateException(
                            "Supabase database setup is incomplete: function bootstrap_first_admin was not found in the API schema cache. Run supabase/schema.sql in your Supabase SQL Editor."
                        )
                    )
                }

                val errMsg = parseSupabaseError(rawErr) ?: "Admin bootstrap failed ($errCode)"
                if (errMsg.contains("already exists", ignoreCase = true)) {
                    sessionPrefs.markAdminSetupCompleted()
                }
                return Result.failure(IllegalStateException(errMsg))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network unavailable to register Supabase owner admin: ${e.message}"))
            }
        }

        if (dao.countLocalAdmins() > 0) {
            sessionPrefs.markAdminSetupCompleted()
            return Result.failure(IllegalStateException("An App Owner (Admin) account already exists. Please sign in."))
        }
        val now = System.currentTimeMillis()
        val tenYears = now + 3650L * 24L * 60L * 60L * 1000L
        val id = UUID.randomUUID().toString()
        val (hash, salt) = hashPassword(password)
        val local = LocalAccountEntity(
            id = id,
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = salt,
            fullName = fullName.trim(),
            businessName = ownerOrg,
            businessPhone = businessPhone.trim(),
            businessAddress = businessAddress.trim(),
            role = "ADMIN",
            subscriptionStartEpoch = now,
            subscriptionEndEpoch = tenYears,
            maxQuotes = -1,
            allowedVerticals = DEFAULT_VERTICALS_CSV,
            isActive = true,
            contactNumbers = contactNumbers.trim(),
            contactEmail = contactEmail.trim(),
            state = state.trim(),
            lga = lga.trim(),
            marketOrPlaza = marketOrPlaza.trim(),
            latitude = cleanLat,
            longitude = cleanLng,
            locationUpdatedAt = if (validCoords) now else 0L
        )
        dao.upsertLocalAccount(local)
        val session = local.toSession("LOCAL_OFFLINE", UUID.randomUUID().toString())
        rememberAccountHint(session)
        sessionPrefs.saveSession(session)
        return Result.success(session)
    }

    private fun isSchemaCacheFunctionMissing(httpCode: Int, rawErrorBody: String?): Boolean {
        val text = rawErrorBody.orEmpty()
        return httpCode == 404 ||
            text.contains("PGRST202", ignoreCase = true) ||
            text.contains("schema cache", ignoreCase = true) ||
            text.contains("Could not find the function", ignoreCase = true)
    }

    suspend fun login(email: String, password: String): Result<UserSession> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Email and password are required."))
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val deviceId = sessionPrefs.getOrCreateDeviceId()
                val deviceName = buildDeviceLabel()
                var resp = api.loginUser(
                    LoginRpcRequest(
                        email = cleanEmail,
                        password = password,
                        deviceId = deviceId,
                        deviceName = deviceName
                    )
                )
                var errCode = resp.code()
                var rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null

                // Compatibility fallback if remote Supabase hosts an older login_user signature
                if (!resp.isSuccessful && isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    val legacyCandidates = listOf(
                        mapOf(
                            "p_email" to cleanEmail,
                            "p_password" to password,
                            "p_device_id" to deviceId
                        ),
                        mapOf(
                            "p_email" to cleanEmail,
                            "p_password" to password
                        )
                    )
                    for (candidate in legacyCandidates) {
                        val fallbackResp = api.loginUserWithParams(candidate)
                        if (fallbackResp.isSuccessful && fallbackResp.body()?.firstOrNull() != null) {
                            resp = fallbackResp
                            errCode = fallbackResp.code()
                            rawErr = null
                            break
                        }
                        rawErr = fallbackResp.errorBody()?.string()
                        errCode = fallbackResp.code()
                        if (!isSchemaCacheFunctionMissing(errCode, rawErr)) {
                            resp = fallbackResp
                            break
                        }
                    }
                }

                val user = resp.body()?.firstOrNull()
                if (resp.isSuccessful && user != null) {
                    syncServerClockFromDto(user)
                    val session = user.toSession("SUPABASE")
                    cacheLocalPasswordAccount(session, password)
                    sessionPrefs.saveCachedSupabaseAuth(session.userId, session.sessionToken, "SUPABASE")
                    rememberAccountHint(session)
                    sessionPrefs.saveSession(session)
                    sessionPrefs.markAdminSetupCompleted()
                    refreshSubscriptionPaymentConfig()
                    val cachedAfter = dao.getLocalAccountById(session.userId)
                    if ((cachedAfter?.pendingQuotesDelta ?: 0) > 0 || !cachedAfter?.pendingQuoteUidsCsv.isNullOrBlank()) {
                        val synced = refreshCurrentSession().getOrNull()
                        if (synced != null) {
                            return Result.success(synced)
                        }
                    }
                    return Result.success(session)
                } else if (errCode in 400..499) {
                    if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                        return Result.failure(
                            IllegalStateException(
                                "Supabase database setup is incomplete: function login_user was not found. Run supabase/schema.sql in your Supabase SQL Editor."
                            )
                        )
                    }
                    val serverMsg = parseSupabaseError(rawErr)
                    return Result.failure(IllegalArgumentException(serverMsg ?: "Invalid email or password, or account suspended."))
                }
            } catch (_: Exception) {
                // Fall through to offline cached credential verification
            }
        }

        // Offline-first fallback verification against cached PBKDF2 local account
        val cached = dao.getLocalAccountByEmail(cleanEmail)
            ?: return Result.failure(
                IllegalStateException(
                    if (api != null) "Cannot reach Supabase and no offline login cache exists for this email."
                    else "Account not found. Check your email or ask the SiteSabi Admin to create your account."
                )
            )

        if (!verifyPassword(password, cached.passwordHash, cached.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        if (!cached.isActive) {
            return Result.failure(IllegalStateException("Your account has been suspended by the Admin."))
        }
        val cachedAuth = sessionPrefs.getCachedSupabaseAuth(cached.id)
        val restoredSource = if (cachedAuth?.first == "SUPABASE" && cachedAuth.second.isNotBlank()) {
            "SUPABASE"
        } else {
            "LOCAL_OFFLINE"
        }
        val restoredToken = if (restoredSource == "SUPABASE") {
            cachedAuth!!.second
        } else {
            UUID.randomUUID().toString()
        }
        val session = cached.toSession(
            authSource = restoredSource,
            token = restoredToken
        )
        rememberAccountHint(session)
        sessionPrefs.saveSession(session)
        return Result.success(session)
    }

    suspend fun refreshCurrentSession(): Result<UserSession> {
        val current = sessionPrefs.sessionFlow.first()
            ?: return Result.failure(IllegalStateException("No active session"))
        val localCached = dao.getLocalAccountById(current.userId)
        val api = SupabaseClient.api
        if (api != null && current.authSource == "SUPABASE" && current.sessionToken.isNotBlank()) {
            try {
                val deviceId = sessionPrefs.getOrCreateDeviceId()
                val resp = api.refreshMyProfile(RefreshProfileRpcRequest(current.userId, current.sessionToken))
                val dto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && dto != null) {
                    syncServerClockFromDto(dto)
                    var latestDto: SupabaseUserDto = dto
                    val serverStart = parseIsoUtc(dto.subscriptionStartIso) ?: 0L
                    val pendingUids = localCached?.pendingQuoteUidsCsv
                        .orEmpty()
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    val pendingDelta = localCached?.pendingQuotesDelta ?: 0

                    if (serverStart > current.subscriptionStartEpoch) {
                        // Admin started a fresh subscription cycle on server; discard stale pending items
                        dao.clearLocalPendingDelta(current.userId)
                    } else if (pendingUids.isNotEmpty()) {
                        val remainingUids = pendingUids.toMutableList()
                        for (uid in pendingUids) {
                            try {
                                val incResp = api.incrementMyQuoteUsage(
                                    IncrementQuoteUsageRpcRequest(
                                        userId = current.userId,
                                        sessionToken = current.sessionToken,
                                        delta = 1,
                                        quoteUid = uid,
                                        deviceId = deviceId
                                    )
                                )
                                val incDto = incResp.body()?.firstOrNull()
                                if (incResp.isSuccessful && incDto != null) {
                                    latestDto = incDto
                                    syncServerClockFromDto(incDto)
                                    remainingUids.remove(uid)
                                } else if (incResp.code() in 400..499) {
                                    break
                                }
                            } catch (_: Exception) {
                                break
                            }
                        }
                        dao.updateLocalPendingQuoteUids(
                            userId = current.userId,
                            pendingCsv = remainingUids.joinToString(","),
                            pendingDelta = remainingUids.size
                        )
                    } else if (pendingDelta > 0) {
                        try {
                            val incResp = api.incrementMyQuoteUsage(
                                IncrementQuoteUsageRpcRequest(
                                    userId = current.userId,
                                    sessionToken = current.sessionToken,
                                    delta = pendingDelta,
                                    quoteUid = null,
                                    deviceId = deviceId
                                )
                            )
                            incResp.body()?.firstOrNull()?.let {
                                latestDto = it
                                syncServerClockFromDto(it)
                            }
                            dao.clearLocalPendingDelta(current.userId)
                        } catch (_: Exception) {
                        }
                    }

                    val refreshedCached = dao.getLocalAccountById(current.userId)
                    val remainingPendingCount = refreshedCached?.pendingQuotesDelta ?: 0
                    val remainingPendingCsv = refreshedCached?.pendingQuoteUidsCsv.orEmpty()
                    val updated = latestDto.toSession("SUPABASE").copy(sessionToken = current.sessionToken)
                    syncCachedAccountMetadata(
                        session = updated,
                        pendingQuotesDelta = remainingPendingCount,
                        pendingQuoteUidsCsv = remainingPendingCsv
                    )
                    sessionPrefs.saveCachedSupabaseAuth(updated.userId, updated.sessionToken, "SUPABASE")
                    rememberAccountHint(updated)
                    sessionPrefs.saveSession(updated)
                    refreshSubscriptionPaymentConfig()
                    return Result.success(updated)
                } else if (resp.isSuccessful && dto == null) {
                    sessionPrefs.clearCachedSupabaseAuth(current.userId)
                    sessionPrefs.clearSession()
                    val reason = "Signed out automatically: this account was signed in on another device or access was reset by the App Owner."
                    sessionPrefs.setForcedLogoutReason(reason)
                    return Result.failure(IllegalStateException(reason))
                } else if (resp.code() in 400..499) {
                    val err = parseSupabaseError(resp.errorBody()?.string())
                    return Result.failure(IllegalStateException(err ?: "Session verification failed (${resp.code()})."))
                }
            } catch (_: Exception) {
                // Offline fallback to cached Room account below
            }
        }

        if (localCached != null) {
            val synced = localCached.toSession(current.authSource, current.sessionToken)
            sessionPrefs.saveSession(synced)
            return Result.success(synced)
        }
        return Result.success(current)
    }

    suspend fun reserveServerQuoteForSave(quoteUid: String): QuoteReservationOutcome {
        val current = sessionPrefs.sessionFlow.first()
            ?: return QuoteReservationOutcome.RejectedByServer("No active session. Please sign in again.")
        val api = SupabaseClient.api
        if (api == null || current.authSource != "SUPABASE" || current.sessionToken.isBlank()) {
            return QuoteReservationOutcome.OfflineFallback
        }
        val deviceId = sessionPrefs.getOrCreateDeviceId()
        return try {
            val resp = api.incrementMyQuoteUsage(
                IncrementQuoteUsageRpcRequest(
                    userId = current.userId,
                    sessionToken = current.sessionToken,
                    delta = 1,
                    quoteUid = quoteUid,
                    deviceId = deviceId
                )
            )
            val dto = resp.body()?.firstOrNull()
            if (resp.isSuccessful && dto != null) {
                syncServerClockFromDto(dto)
                val updated = dto.toSession("SUPABASE").copy(sessionToken = current.sessionToken)
                syncCachedAccountMetadata(updated, pendingQuotesDelta = 0, pendingQuoteUidsCsv = "")
                sessionPrefs.saveSession(updated)
                QuoteReservationOutcome.ReservedOnline(updated)
            } else if (resp.isSuccessful && dto == null) {
                sessionPrefs.clearCachedSupabaseAuth(current.userId)
                sessionPrefs.clearSession()
                val reason = "Signed out automatically: this account was signed in on another device or access was reset by the App Owner."
                sessionPrefs.setForcedLogoutReason(reason)
                QuoteReservationOutcome.RejectedByServer(reason)
            } else if (resp.code() in 400..499) {
                val rawErr = resp.errorBody()?.string()
                val serverMsg = parseSupabaseError(rawErr) ?: "Quotation limit or subscription check failed."
                refreshCurrentSession()
                QuoteReservationOutcome.RejectedByServer(serverMsg)
            } else {
                QuoteReservationOutcome.OfflineFallback
            }
        } catch (_: Exception) {
            QuoteReservationOutcome.OfflineFallback
        }
    }

    suspend fun syncAfterLocalQuoteCreated(): Result<UserSession> {
        val current = sessionPrefs.sessionFlow.first()
            ?: return Result.failure(IllegalStateException("No active session"))
        val cached = dao.getLocalAccountById(current.userId)
        val immediateQuotesUsed = cached?.quotesUsed ?: current.quotesUsed
        val immediateSession = current.copy(quotesUsed = maxOf(current.quotesUsed, immediateQuotesUsed))
        sessionPrefs.saveSession(immediateSession)

        val pendingCount = cached?.pendingQuotesDelta ?: 0
        if (pendingCount > 0 && current.authSource == "SUPABASE") {
            return refreshCurrentSession()
        }
        return Result.success(sessionPrefs.sessionFlow.first() ?: immediateSession)
    }

    suspend fun updateMyBranding(
        currentSession: UserSession,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        attendantName: String = currentSession.attendantName,
        contactNumbers: String = currentSession.contactNumbers,
        contactEmail: String = currentSession.contactEmail,
        shopNumber: String = currentSession.shopNumber,
        state: String = currentSession.state,
        lga: String = currentSession.lga,
        marketOrPlaza: String = currentSession.marketOrPlaza,
        productCategories: String = currentSession.productCategories,
        latitude: Double? = currentSession.latitude,
        longitude: Double? = currentSession.longitude,
        clearLocationCoordinates: Boolean = false
    ): Result<UserSession> {
        val cleanName = fullName.trim()
        val cleanBiz = businessName.trim()
        if (cleanName.isBlank() || cleanBiz.isBlank()) {
            return Result.failure(IllegalArgumentException("Full Name and Business Name are required."))
        }
        val cleanPhone = businessPhone.trim()
        val cleanAddress = businessAddress.trim()
        val cleanAttendant = attendantName.trim()
        val cleanContacts = contactNumbers.trim()
        val cleanContactEmail = contactEmail.trim()
        val cleanShop = shopNumber.trim()
        val cleanState = state.trim()
        val cleanLga = lga.trim()
        val cleanMarket = marketOrPlaza.trim()
        val cleanCategories = productCategories.trim()
        val validCoords = !clearLocationCoordinates && isValidCoordinates(latitude, longitude)
        val cleanLat = if (validCoords) latitude else null
        val cleanLng = if (validCoords) longitude else null
        val coordsChanged = cleanLat != currentSession.latitude || cleanLng != currentSession.longitude
        val resolvedLocalUpdatedAt = when {
            clearLocationCoordinates -> 0L
            validCoords && coordsChanged -> System.currentTimeMillis()
            validCoords -> if (currentSession.locationUpdatedAtEpoch > 0L) currentSession.locationUpdatedAtEpoch else System.currentTimeMillis()
            else -> currentSession.locationUpdatedAtEpoch
        }

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                var resp = api.updateMyBranding(
                    UpdateBrandingRpcRequest(
                        userId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        fullName = cleanName,
                        businessName = cleanBiz,
                        businessPhone = cleanPhone,
                        businessAddress = cleanAddress,
                        attendantName = cleanAttendant,
                        contactNumbers = cleanContacts,
                        contactEmail = cleanContactEmail,
                        shopNumber = cleanShop,
                        state = cleanState,
                        lga = cleanLga,
                        marketOrPlaza = cleanMarket,
                        productCategories = cleanCategories,
                        latitude = cleanLat,
                        longitude = cleanLng,
                        clearLocationCoordinates = clearLocationCoordinates
                    )
                )
                var rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                var errCode = resp.code()

                if (!resp.isSuccessful && isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    resp = api.updateMyBrandingWithParams(
                        mapOf(
                            "p_user_id" to currentSession.userId,
                            "p_session_token" to currentSession.sessionToken,
                            "p_full_name" to cleanName,
                            "p_business_name" to cleanBiz,
                            "p_business_phone" to cleanPhone,
                            "p_business_address" to cleanAddress
                        )
                    )
                    errCode = resp.code()
                    rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                }

                val dto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && dto != null) {
                    syncServerClockFromDto(dto)
                    val dtoHasCoords = isValidCoordinates(dto.latitude, dto.longitude)
                    val updated = dto.toSession("SUPABASE").copy(
                        sessionToken = currentSession.sessionToken,
                        attendantName = dto.attendantName?.ifBlank { cleanAttendant } ?: cleanAttendant,
                        contactNumbers = dto.contactNumbers?.ifBlank { cleanContacts } ?: cleanContacts,
                        contactEmail = dto.contactEmail?.ifBlank { cleanContactEmail } ?: cleanContactEmail,
                        shopNumber = dto.shopNumber?.ifBlank { cleanShop } ?: cleanShop,
                        state = dto.state?.ifBlank { cleanState } ?: cleanState,
                        lga = dto.lga?.ifBlank { cleanLga } ?: cleanLga,
                        marketOrPlaza = dto.marketOrPlaza?.ifBlank { cleanMarket } ?: cleanMarket,
                        productCategories = dto.productCategories?.ifBlank { cleanCategories } ?: cleanCategories,
                        latitude = when {
                            clearLocationCoordinates -> null
                            dtoHasCoords -> dto.latitude
                            else -> cleanLat
                        },
                        longitude = when {
                            clearLocationCoordinates -> null
                            dtoHasCoords -> dto.longitude
                            else -> cleanLng
                        },
                        locationUpdatedAtEpoch = when {
                            clearLocationCoordinates -> 0L
                            dtoHasCoords -> parseIsoUtc(dto.locationUpdatedAtIso) ?: resolvedLocalUpdatedAt
                            else -> resolvedLocalUpdatedAt
                        }
                    )
                    syncCachedAccountMetadata(updated)
                    sessionPrefs.saveCachedSupabaseAuth(updated.userId, updated.sessionToken, "SUPABASE")
                    rememberAccountHint(updated)
                    sessionPrefs.saveSession(updated)
                    return Result.success(updated)
                } else if (resp.isSuccessful && dto == null) {
                    sessionPrefs.clearCachedSupabaseAuth(currentSession.userId)
                    sessionPrefs.clearSession()
                    val reason = "Signed out automatically: this account was signed in on another device or reset by the App Owner."
                    sessionPrefs.setForcedLogoutReason(reason)
                    return Result.failure(IllegalStateException(reason))
                }
                if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    return Result.failure(
                        IllegalStateException("Supabase RPC update_my_branding not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                    )
                }
                val errMsg = parseSupabaseError(rawErr) ?: "Branding update failed ($errCode)"
                return Result.failure(IllegalStateException(errMsg))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error updating branding: ${e.message}"))
            }
        }

        dao.updateLocalBranding(
            userId = currentSession.userId,
            fullName = cleanName,
            businessName = cleanBiz,
            businessPhone = cleanPhone,
            businessAddress = cleanAddress,
            attendantName = cleanAttendant,
            contactNumbers = cleanContacts,
            contactEmail = cleanContactEmail,
            shopNumber = cleanShop,
            state = cleanState,
            lga = cleanLga,
            marketOrPlaza = cleanMarket,
            productCategories = cleanCategories,
            latitude = cleanLat,
            longitude = cleanLng,
            locationUpdatedAt = if (validCoords) resolvedLocalUpdatedAt else null,
            clearLocationCoordinates = clearLocationCoordinates
        )
        val updated = currentSession.copy(
            fullName = cleanName,
            businessName = cleanBiz,
            businessPhone = cleanPhone,
            businessAddress = cleanAddress,
            attendantName = cleanAttendant,
            contactNumbers = cleanContacts,
            contactEmail = cleanContactEmail,
            shopNumber = cleanShop,
            state = cleanState,
            lga = cleanLga,
            marketOrPlaza = cleanMarket,
            productCategories = cleanCategories,
            latitude = if (clearLocationCoordinates) null else cleanLat ?: currentSession.latitude,
            longitude = if (clearLocationCoordinates) null else cleanLng ?: currentSession.longitude,
            locationUpdatedAtEpoch = resolvedLocalUpdatedAt,
            lastSyncedEpoch = System.currentTimeMillis()
        )
        rememberAccountHint(updated)
        sessionPrefs.saveSession(updated)
        return Result.success(updated)
    }

    suspend fun changeMyPassword(
        currentSession: UserSession,
        currentPassword: String,
        newPassword: String
    ): Result<UserSession> {
        if (currentPassword.isBlank() || newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Enter your current password and a new password (min 6 characters)."))
        }
        if (currentPassword == newPassword) {
            return Result.failure(IllegalArgumentException("New password must be different from your current password."))
        }

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            return try {
                val resp = api.changeMyPassword(
                    ChangeMyPasswordRpcRequest(
                        userId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        currentPassword = currentPassword,
                        newPassword = newPassword
                    )
                )
                val ok = resp.body() == true
                if (resp.isSuccessful && ok) {
                    val updated = currentSession.copy(
                        activeDevicesCount = 1,
                        lastSyncedEpoch = System.currentTimeMillis()
                    )
                    cacheLocalPasswordAccount(updated, newPassword)
                    sessionPrefs.saveCachedSupabaseAuth(updated.userId, updated.sessionToken, "SUPABASE")
                    sessionPrefs.saveSession(updated)
                    Result.success(updated)
                } else {
                    val rawErr = resp.errorBody()?.string()
                    if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                        Result.failure(
                            IllegalStateException("Supabase RPC change_my_password not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                        )
                    } else {
                        val err = parseSupabaseError(rawErr) ?: "Password update failed (${resp.code()})."
                        Result.failure(IllegalStateException(err))
                    }
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Internet connection required to update password and revoke other devices: ${e.message}"))
            }
        }

        val cached = dao.getLocalAccountById(currentSession.userId)
            ?: return Result.failure(IllegalStateException("Account record not found locally."))
        if (!verifyPassword(currentPassword, cached.passwordHash, cached.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val (hash, salt) = hashPassword(newPassword)
        dao.upsertLocalAccount(cached.copy(passwordHash = hash, passwordSalt = salt))
        return Result.success(currentSession)
    }

    suspend fun logout() {
        sessionPrefs.clearSession()
    }

    // --- Admin (App Owner) User & Subscription Limit Management ---
    suspend fun listManagedUsers(currentSession: UserSession): Result<List<ManagedUserAccount>> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("App Owner (Admin) privileges required."))
        }
        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                val resp = api.adminListUsers(AdminListUsersRpcRequest(currentSession.userId, currentSession.sessionToken))
                val users = resp.body()
                if (resp.isSuccessful && users != null) {
                    if (users.any { it.role.equals("ADMIN", ignoreCase = true) }) {
                        sessionPrefs.markAdminSetupCompleted()
                    }
                    return Result.success(users.map { it.toManagedAccount() })
                } else if (resp.code() in 400..499) {
                    val rawErr = resp.errorBody()?.string()
                    if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                        return Result.failure(
                            IllegalStateException("Supabase RPC admin_list_users not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                        )
                    }
                    val err = parseSupabaseError(rawErr)
                    return Result.failure(IllegalStateException(err ?: "Unable to verify Admin session (${resp.code()})."))
                }
            } catch (_: Exception) {
                // Fall back to local cache if offline
            }
        }
        val localUsers = dao.observeLocalAccounts().first()
        return Result.success(localUsers.map { it.toManagedAccount() })
    }

    suspend fun createManagedUser(
        currentSession: UserSession,
        email: String,
        password: String,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        role: String,
        subscriptionEndEpoch: Long,
        maxQuotes: Int,
        maxDevices: Int = 1,
        allowedVerticals: List<TradeType> = TradeType.entries,
        customPlanPriceNgn: Double? = null,
        adminNotes: String = "",
        quoteLimitPeriod: LimitPeriodType = LimitPeriodType.ENTIRE_PLAN,
        quoteLimitCustomDays: Int = 30,
        attendantName: String = "",
        contactNumbers: String = "",
        contactEmail: String = "",
        shopNumber: String = "",
        state: String = "",
        lga: String = "",
        marketOrPlaza: String = "",
        productCategories: String = "",
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<ManagedUserAccount> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can create accounts."))
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || password.length < 6 || fullName.isBlank() || businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide full name, business/shop name, valid email, and password (min 6 chars)."))
        }
        val safeRole = normalizeRoleToken(role)
        val cleanVerticalsCsv = (allowedVerticals.ifEmpty { TradeType.entries }).distinct().joinToString(",") { it.name }
        val normalizedMaxDevices = if (maxDevices < 0) -1 else maxDevices.coerceAtLeast(1)
        val safeCustomPrice = customPlanPriceNgn?.takeIf { it >= 0.0 }
        val cleanNotes = adminNotes.trim()
        val safeCustomPeriodDays = quoteLimitCustomDays.coerceIn(1, 3650)
        val cleanAttendant = attendantName.trim()
        val cleanContacts = contactNumbers.trim()
        val cleanContactEmail = contactEmail.trim()
        val cleanShop = shopNumber.trim()
        val cleanState = state.trim()
        val cleanLga = lga.trim()
        val cleanMarket = marketOrPlaza.trim()
        val cleanCategories = productCategories.trim()
        val validCoords = isValidCoordinates(latitude, longitude)
        val cleanLat = if (validCoords) latitude else null
        val cleanLng = if (validCoords) longitude else null

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                var resp = api.adminCreateUser(
                    AdminCreateUserRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        email = cleanEmail,
                        password = password,
                        fullName = fullName.trim(),
                        businessName = businessName.trim(),
                        businessPhone = businessPhone.trim(),
                        businessAddress = businessAddress.trim(),
                        role = safeRole,
                        subscriptionEndIso = formatIsoUtc(subscriptionEndEpoch),
                        maxQuotes = maxQuotes,
                        allowedVerticals = cleanVerticalsCsv,
                        maxDevices = normalizedMaxDevices,
                        customPlanPriceNgn = safeCustomPrice,
                        adminNotes = cleanNotes,
                        quoteLimitPeriod = quoteLimitPeriod.name,
                        quoteLimitCustomDays = safeCustomPeriodDays,
                        attendantName = cleanAttendant,
                        contactNumbers = cleanContacts,
                        contactEmail = cleanContactEmail,
                        shopNumber = cleanShop,
                        state = cleanState,
                        lga = cleanLga,
                        marketOrPlaza = cleanMarket,
                        productCategories = cleanCategories,
                        latitude = cleanLat,
                        longitude = cleanLng
                    )
                )
                var rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                var errCode = resp.code()

                if (!resp.isSuccessful && isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    resp = api.adminCreateUserWithParams(
                        mapOf(
                            "p_admin_id" to currentSession.userId,
                            "p_session_token" to currentSession.sessionToken,
                            "p_email" to cleanEmail,
                            "p_password" to password,
                            "p_full_name" to fullName.trim(),
                            "p_business_name" to businessName.trim(),
                            "p_business_phone" to businessPhone.trim(),
                            "p_business_address" to businessAddress.trim(),
                            "p_role" to safeRole,
                            "p_subscription_end_iso" to formatIsoUtc(subscriptionEndEpoch),
                            "p_max_quotes" to maxQuotes,
                            "p_allowed_verticals" to cleanVerticalsCsv,
                            "p_max_devices" to normalizedMaxDevices
                        )
                    )
                    errCode = resp.code()
                    rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                }

                val created = resp.body()?.firstOrNull()
                if (resp.isSuccessful && created != null) {
                    val createdHasCoords = isValidCoordinates(created.latitude, created.longitude)
                    val resolvedLat = if (createdHasCoords) created.latitude else cleanLat
                    val resolvedLng = if (createdHasCoords) created.longitude else cleanLng
                    val resolvedLocAt = if (createdHasCoords) {
                        parseIsoUtc(created.locationUpdatedAtIso) ?: System.currentTimeMillis()
                    } else if (validCoords) {
                        System.currentTimeMillis()
                    } else {
                        0L
                    }
                    val sessionSnap = created.toSession("SUPABASE").copy(
                        customPlanPriceNgn = created.customPlanPriceNgn ?: safeCustomPrice,
                        adminNotes = created.adminNotes?.ifBlank { cleanNotes } ?: cleanNotes,
                        quoteLimitPeriod = if (!created.quoteLimitPeriod.isNullOrBlank()) LimitPeriodType.fromRaw(created.quoteLimitPeriod) else quoteLimitPeriod,
                        quoteLimitCustomDays = if (created.quoteLimitCustomDays > 0) created.quoteLimitCustomDays else safeCustomPeriodDays,
                        attendantName = created.attendantName?.ifBlank { cleanAttendant } ?: cleanAttendant,
                        contactNumbers = created.contactNumbers?.ifBlank { cleanContacts } ?: cleanContacts,
                        contactEmail = created.contactEmail?.ifBlank { cleanContactEmail } ?: cleanContactEmail,
                        shopNumber = created.shopNumber?.ifBlank { cleanShop } ?: cleanShop,
                        state = created.state?.ifBlank { cleanState } ?: cleanState,
                        lga = created.lga?.ifBlank { cleanLga } ?: cleanLga,
                        marketOrPlaza = created.marketOrPlaza?.ifBlank { cleanMarket } ?: cleanMarket,
                        productCategories = created.productCategories?.ifBlank { cleanCategories } ?: cleanCategories,
                        latitude = resolvedLat,
                        longitude = resolvedLng,
                        locationUpdatedAtEpoch = resolvedLocAt
                    )
                    cacheLocalPasswordAccount(sessionSnap, password)
                    return Result.success(
                        created.toManagedAccount().copy(
                            customPlanPriceNgn = created.customPlanPriceNgn ?: safeCustomPrice,
                            adminNotes = created.adminNotes?.ifBlank { cleanNotes } ?: cleanNotes,
                            quoteLimitPeriod = sessionSnap.quoteLimitPeriod,
                            quoteLimitCustomDays = sessionSnap.quoteLimitCustomDays,
                            attendantName = sessionSnap.attendantName,
                            contactNumbers = sessionSnap.contactNumbers,
                            contactEmail = sessionSnap.contactEmail,
                            shopNumber = sessionSnap.shopNumber,
                            state = sessionSnap.state,
                            lga = sessionSnap.lga,
                            marketOrPlaza = sessionSnap.marketOrPlaza,
                            productCategories = sessionSnap.productCategories,
                            latitude = resolvedLat,
                            longitude = resolvedLng,
                            locationUpdatedAtEpoch = resolvedLocAt
                        )
                    )
                }
                if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    return Result.failure(
                        IllegalStateException("Supabase RPC admin_create_user not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                    )
                }
                val err = parseSupabaseError(rawErr) ?: "Failed to create user ($errCode)"
                return Result.failure(IllegalStateException(err))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Internet required to register new user in Supabase: ${e.message}"))
            }
        }

        if (dao.getLocalAccountByEmail(cleanEmail) != null) {
            return Result.failure(IllegalArgumentException("A user with this email already exists."))
        }
        val now = System.currentTimeMillis()
        val (hash, salt) = hashPassword(password)
        val entity = LocalAccountEntity(
            id = UUID.randomUUID().toString(),
            email = cleanEmail,
            passwordHash = hash,
            passwordSalt = salt,
            fullName = fullName.trim(),
            businessName = businessName.trim(),
            businessPhone = businessPhone.trim(),
            businessAddress = businessAddress.trim(),
            role = safeRole,
            subscriptionStartEpoch = now,
            subscriptionEndEpoch = subscriptionEndEpoch,
            maxQuotes = maxQuotes,
            maxDevices = normalizedMaxDevices,
            activeDevicesCount = 0,
            allowedVerticals = cleanVerticalsCsv,
            isActive = true,
            customPlanPriceNgn = safeCustomPrice,
            adminNotes = cleanNotes,
            quoteLimitPeriod = quoteLimitPeriod.name,
            quoteLimitCustomDays = safeCustomPeriodDays,
            quoteWindowStartEpoch = now,
            attendantName = cleanAttendant,
            contactNumbers = cleanContacts,
            contactEmail = cleanContactEmail,
            shopNumber = cleanShop,
            state = cleanState,
            lga = cleanLga,
            marketOrPlaza = cleanMarket,
            productCategories = cleanCategories,
            latitude = cleanLat,
            longitude = cleanLng,
            locationUpdatedAt = if (validCoords) now else 0L
        )
        dao.upsertLocalAccount(entity)
        return Result.success(entity.toManagedAccount())
    }

    suspend fun updateUserSubscription(
        currentSession: UserSession,
        targetUserId: String,
        newSubscriptionEndEpoch: Long,
        maxQuotes: Int,
        isActive: Boolean,
        allowedVerticals: List<TradeType> = TradeType.entries,
        resetQuotesUsed: Boolean = false,
        maxDevices: Int = 1,
        role: String? = null,
        fullName: String? = null,
        businessName: String? = null,
        businessPhone: String? = null,
        businessAddress: String? = null,
        quotesUsedOverride: Int? = null,
        customPlanPriceNgn: Double? = null,
        clearCustomPlanPrice: Boolean = false,
        adminNotes: String? = null,
        quoteLimitPeriod: LimitPeriodType? = null,
        quoteLimitCustomDays: Int? = null,
        attendantName: String? = null,
        contactNumbers: String? = null,
        contactEmail: String? = null,
        shopNumber: String? = null,
        state: String? = null,
        lga: String? = null,
        marketOrPlaza: String? = null,
        productCategories: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        clearLocationCoordinates: Boolean = false
    ): Result<Unit> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can update subscriptions."))
        }
        val cleanVerticalsCsv = (allowedVerticals.ifEmpty { TradeType.entries }).distinct().joinToString(",") { it.name }
        val normalizedMaxDevices = if (maxDevices < 0) -1 else maxDevices.coerceAtLeast(1)
        val safeRole = if (role.isNullOrBlank()) null else normalizeRoleToken(role)
        val cleanFullName = fullName?.trim()?.takeIf { it.isNotBlank() }
        val cleanBusinessName = businessName?.trim()?.takeIf { it.isNotBlank() }
        val cleanBusinessPhone = businessPhone?.trim()
        val cleanBusinessAddress = businessAddress?.trim()
        val safeQuotesUsedOverride = quotesUsedOverride?.coerceAtLeast(0)
        val safeCustomPrice = customPlanPriceNgn?.takeIf { it >= 0.0 }
        val cleanAdminNotes = adminNotes?.trim()
        val safePeriodCustomDays = quoteLimitCustomDays?.coerceIn(1, 3650)
        val cleanAttendant = attendantName?.trim()
        val cleanContacts = contactNumbers?.trim()
        val cleanContactEmail = contactEmail?.trim()
        val cleanShop = shopNumber?.trim()
        val cleanState = state?.trim()
        val cleanLga = lga?.trim()
        val cleanMarket = marketOrPlaza?.trim()
        val cleanCategories = productCategories?.trim()
        val validCoords = !clearLocationCoordinates && isValidCoordinates(latitude, longitude)
        val cleanLat = if (validCoords) latitude else null
        val cleanLng = if (validCoords) longitude else null
        val endIso = formatIsoUtc(newSubscriptionEndEpoch)

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                var resp = api.adminUpdateSubscription(
                    AdminUpdateSubscriptionRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        targetUserId = targetUserId,
                        subscriptionEndIso = endIso,
                        maxQuotes = maxQuotes,
                        isActive = isActive,
                        allowedVerticals = cleanVerticalsCsv,
                        resetQuotesUsed = resetQuotesUsed,
                        maxDevices = normalizedMaxDevices,
                        role = safeRole,
                        fullName = cleanFullName,
                        businessName = cleanBusinessName,
                        businessPhone = cleanBusinessPhone,
                        businessAddress = cleanBusinessAddress,
                        quotesUsedOverride = safeQuotesUsedOverride,
                        customPlanPriceNgn = if (clearCustomPlanPrice) null else safeCustomPrice,
                        clearCustomPlanPrice = clearCustomPlanPrice,
                        adminNotes = cleanAdminNotes,
                        quoteLimitPeriod = quoteLimitPeriod?.name,
                        quoteLimitCustomDays = safePeriodCustomDays,
                        attendantName = cleanAttendant,
                        contactNumbers = cleanContacts,
                        contactEmail = cleanContactEmail,
                        shopNumber = cleanShop,
                        state = cleanState,
                        lga = cleanLga,
                        marketOrPlaza = cleanMarket,
                        productCategories = cleanCategories,
                        latitude = cleanLat,
                        longitude = cleanLng,
                        clearLocationCoordinates = clearLocationCoordinates
                    )
                )
                var rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                var errCode = resp.code()

                // Compatibility fallback if remote Supabase hosts the 9-param signature prior to re-running schema.sql
                if (!resp.isSuccessful && isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    resp = api.adminUpdateSubscriptionWithParams(
                        mapOf(
                            "p_admin_id" to currentSession.userId,
                            "p_session_token" to currentSession.sessionToken,
                            "p_target_user_id" to targetUserId,
                            "p_subscription_end_iso" to endIso,
                            "p_max_quotes" to maxQuotes,
                            "p_is_active" to isActive,
                            "p_allowed_verticals" to cleanVerticalsCsv,
                            "p_reset_quotes_used" to resetQuotesUsed,
                            "p_max_devices" to normalizedMaxDevices
                        )
                    )
                    errCode = resp.code()
                    rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                }

                if (!resp.isSuccessful) {
                    if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                        return Result.failure(
                            IllegalStateException("Supabase RPC admin_update_subscription not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                        )
                    }
                    val err = parseSupabaseError(rawErr) ?: "Supabase update failed ($errCode)"
                    return Result.failure(IllegalStateException(err))
                }
                if (resp.body().isNullOrEmpty()) {
                    return Result.failure(IllegalStateException("Account not found or cannot modify Owner Admin account."))
                }
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error updating subscription: ${e.message}"))
            }
        }
        val nowEpoch = System.currentTimeMillis()
        dao.updateLocalSubscription(
            userId = targetUserId,
            newEndEpoch = newSubscriptionEndEpoch,
            maxQuotes = maxQuotes,
            isActive = isActive,
            allowedVerticals = cleanVerticalsCsv,
            newStartEpoch = nowEpoch,
            resetQuotesUsed = resetQuotesUsed,
            maxDevices = normalizedMaxDevices,
            role = safeRole,
            fullName = cleanFullName,
            businessName = cleanBusinessName,
            businessPhone = cleanBusinessPhone,
            businessAddress = cleanBusinessAddress,
            quotesUsedOverride = safeQuotesUsedOverride,
            customPlanPriceNgn = if (clearCustomPlanPrice) null else safeCustomPrice,
            clearCustomPlanPrice = clearCustomPlanPrice,
            adminNotes = cleanAdminNotes,
            quoteLimitPeriod = quoteLimitPeriod?.name,
            quoteLimitCustomDays = safePeriodCustomDays,
            quoteWindowStartEpoch = if (resetQuotesUsed) nowEpoch else null,
            attendantName = cleanAttendant,
            contactNumbers = cleanContacts,
            contactEmail = cleanContactEmail,
            shopNumber = cleanShop,
            state = cleanState,
            lga = cleanLga,
            marketOrPlaza = cleanMarket,
            productCategories = cleanCategories,
            latitude = cleanLat,
            longitude = cleanLng,
            locationUpdatedAt = if (validCoords) nowEpoch else null,
            clearLocationCoordinates = clearLocationCoordinates
        )
        if (!isActive) {
            sessionPrefs.clearCachedSupabaseAuth(targetUserId)
        }
        return Result.success(Unit)
    }

    suspend fun refreshSubscriptionPaymentConfig(): Result<SubscriptionPaymentConfig> {
        val api = SupabaseClient.api
        if (api != null) {
            try {
                val resp = api.getSubscriptionPaymentSettings()
                val dto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && dto != null) {
                    val config = dto.toConfig()
                    sessionPrefs.saveSubscriptionPaymentConfig(config)
                    dao.upsertPlatformSettings(config.toEntity())
                    return Result.success(config)
                }
            } catch (_: Exception) {
                // Fall back to Room / DataStore below
            }
        }
        val roomEntity = dao.getPlatformSettingsOnce()
        if (roomEntity != null) {
            val config = roomEntity.toConfig()
            sessionPrefs.saveSubscriptionPaymentConfig(config)
            return Result.success(config)
        }
        return Result.success(sessionPrefs.subscriptionPaymentConfigFlow.first())
    }

    suspend fun updateSubscriptionPaymentSettings(
        currentSession: UserSession,
        config: SubscriptionPaymentConfig
    ): Result<SubscriptionPaymentConfig> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can update payment info and subscription rates."))
        }
        val safeTimeCustomDays = config.rateTimeCustomDays.coerceIn(1, 3650)
        val unitAmount = config.effectiveTimeUnitAmountNgn().coerceAtLeast(0.0)
        val normalizedRatePerDay = if (unitAmount > 0.0) {
            unitAmount / config.rateTimeUnit.unitDays(safeTimeCustomDays).toDouble()
        } else {
            config.ratePerDayNgn.coerceAtLeast(0.0)
        }
        val normalized = config.copy(
            ownerContactPhone = config.ownerContactPhone.trim(),
            ownerWhatsAppNumber = config.ownerWhatsAppNumber.trim(),
            ownerBankName = config.ownerBankName.trim(),
            ownerAccountNumber = config.ownerAccountNumber.trim(),
            ownerAccountName = config.ownerAccountName.trim(),
            ownerPaymentInstructions = config.ownerPaymentInstructions.trim(),
            ratePerDayNgn = normalizedRatePerDay,
            ratePerVerticalNgn = config.ratePerVerticalNgn.coerceAtLeast(0.0),
            ratePerQuoteNgn = config.ratePerQuoteNgn.coerceAtLeast(0.0),
            quotesPerRateUnit = config.quotesPerRateUnit.coerceAtLeast(1),
            rateTimeCustomDays = safeTimeCustomDays,
            rateTimeAmountNgn = unitAmount,
            rateQuoteCustomDays = config.rateQuoteCustomDays.coerceIn(1, 3650),
            updatedAtEpoch = System.currentTimeMillis()
        )
        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                var resp = api.adminUpdateSubscriptionSettings(
                    AdminUpdateSubscriptionSettingsRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        ownerContactPhone = normalized.ownerContactPhone,
                        ownerWhatsAppNumber = normalized.ownerWhatsAppNumber,
                        ownerBankName = normalized.ownerBankName,
                        ownerAccountNumber = normalized.ownerAccountNumber,
                        ownerAccountName = normalized.ownerAccountName,
                        ownerPaymentInstructions = normalized.ownerPaymentInstructions,
                        ratePerDayNgn = normalized.ratePerDayNgn,
                        ratePerVerticalNgn = normalized.ratePerVerticalNgn,
                        ratePerQuoteNgn = normalized.ratePerQuoteNgn,
                        quotesPerRateUnit = normalized.quotesPerRateUnit,
                        rateTimeUnit = normalized.rateTimeUnit.name,
                        rateTimeCustomDays = normalized.rateTimeCustomDays,
                        rateTimeAmountNgn = normalized.rateTimeAmountNgn,
                        rateQuotePeriod = normalized.rateQuotePeriod.name,
                        rateQuoteCustomDays = normalized.rateQuoteCustomDays
                    )
                )
                var rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                var errCode = resp.code()

                if (!resp.isSuccessful && isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    resp = api.adminUpdateSubscriptionSettingsWithParams(
                        mapOf(
                            "p_admin_id" to currentSession.userId,
                            "p_session_token" to currentSession.sessionToken,
                            "p_owner_contact_phone" to normalized.ownerContactPhone,
                            "p_owner_whatsapp_number" to normalized.ownerWhatsAppNumber,
                            "p_owner_bank_name" to normalized.ownerBankName,
                            "p_owner_account_number" to normalized.ownerAccountNumber,
                            "p_owner_account_name" to normalized.ownerAccountName,
                            "p_owner_payment_instructions" to normalized.ownerPaymentInstructions,
                            "p_rate_per_day_ngn" to normalized.ratePerDayNgn,
                            "p_rate_per_vertical_ngn" to normalized.ratePerVerticalNgn,
                            "p_rate_per_quote_ngn" to normalized.ratePerQuoteNgn,
                            "p_quotes_per_rate_unit" to normalized.quotesPerRateUnit
                        )
                    )
                    errCode = resp.code()
                    rawErr = if (!resp.isSuccessful) resp.errorBody()?.string() else null
                }

                val updatedDto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && updatedDto != null) {
                    val savedConfig = updatedDto.toConfig().copy(
                        rateTimeUnit = normalized.rateTimeUnit,
                        rateTimeCustomDays = normalized.rateTimeCustomDays,
                        rateTimeAmountNgn = normalized.rateTimeAmountNgn,
                        rateQuotePeriod = normalized.rateQuotePeriod,
                        rateQuoteCustomDays = normalized.rateQuoteCustomDays
                    )
                    sessionPrefs.saveSubscriptionPaymentConfig(savedConfig)
                    dao.upsertPlatformSettings(savedConfig.toEntity())
                    return Result.success(savedConfig)
                }
                if (isSchemaCacheFunctionMissing(errCode, rawErr)) {
                    return Result.failure(
                        IllegalStateException(
                            "Supabase RPC admin_update_subscription_settings not found. Run supabase/schema.sql in your Supabase SQL Editor."
                        )
                    )
                }
                val err = parseSupabaseError(rawErr) ?: "Could not save Owner & Rate settings ($errCode)"
                return Result.failure(IllegalStateException(err))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error saving Owner & Rate settings: ${e.message}"))
            }
        }
        sessionPrefs.saveSubscriptionPaymentConfig(normalized)
        dao.upsertPlatformSettings(normalized.toEntity())
        return Result.success(normalized)
    }

    suspend fun revokeUserDevices(
        currentSession: UserSession,
        targetUserId: String
    ): Result<Unit> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can sign out user devices."))
        }
        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                val resp = api.adminRevokeUserDevices(
                    AdminRevokeDevicesRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        targetUserId = targetUserId
                    )
                )
                val ok = resp.body() == true
                if (resp.isSuccessful && ok) {
                    val cached = dao.getLocalAccountById(targetUserId)
                    dao.updateLocalDeviceStats(targetUserId, cached?.maxDevices ?: 1, 0)
                    sessionPrefs.clearCachedSupabaseAuth(targetUserId)
                    return Result.success(Unit)
                }
                val rawErr = resp.errorBody()?.string()
                if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                    return Result.failure(
                        IllegalStateException("Supabase RPC admin_revoke_user_devices not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                    )
                }
                val err = parseSupabaseError(rawErr) ?: "Could not sign out devices (${resp.code()})"
                return Result.failure(IllegalStateException(err))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error signing out devices: ${e.message}"))
            }
        }
        val cached = dao.getLocalAccountById(targetUserId)
        dao.updateLocalDeviceStats(targetUserId, cached?.maxDevices ?: 1, 0)
        sessionPrefs.clearCachedSupabaseAuth(targetUserId)
        return Result.success(Unit)
    }

    suspend fun resetUserPassword(
        currentSession: UserSession,
        targetUserId: String,
        newPassword: String
    ): Result<Unit> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can reset subscriber passwords."))
        }
        if (targetUserId.isBlank() || targetUserId == currentSession.userId) {
            return Result.failure(IllegalArgumentException("Select a valid Artisan or Engineer account."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                val resp = api.adminResetUserPassword(
                    AdminResetPasswordRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        targetUserId = targetUserId,
                        newPassword = newPassword
                    )
                )
                if (!resp.isSuccessful) {
                    val rawErr = resp.errorBody()?.string()
                    if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                        return Result.failure(
                            IllegalStateException(
                                "Supabase RPC admin_reset_user_password not found. Run supabase/schema.sql in your Supabase SQL Editor."
                            )
                        )
                    }
                    val err = parseSupabaseError(rawErr) ?: "Password reset failed (${resp.code()})"
                    return Result.failure(IllegalStateException(err))
                }
                if (resp.body() != true) {
                    return Result.failure(IllegalStateException("Subscriber account not found or password could not be updated."))
                }
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error resetting password: ${e.message}"))
            }
        } else {
            val existing = dao.getLocalAccountById(targetUserId)
                ?: return Result.failure(IllegalStateException("Subscriber account not found in local store."))
            if (existing.role.equals("ADMIN", ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("Cannot reset the App Owner password from subscriber controls."))
            }
        }

        val (hash, salt) = hashPassword(newPassword)
        dao.updateLocalPassword(targetUserId, hash, salt)
        sessionPrefs.clearCachedSupabaseAuth(targetUserId)
        return Result.success(Unit)
    }

    private suspend fun syncCachedAccountMetadata(
        session: UserSession,
        pendingQuotesDelta: Int? = null,
        pendingQuoteUidsCsv: String? = null
    ) {
        val existing = dao.getLocalAccountById(session.userId) ?: return
        dao.upsertLocalAccount(
            existing.copy(
                email = session.email,
                fullName = session.fullName,
                businessName = session.businessName,
                businessPhone = session.businessPhone,
                businessAddress = session.businessAddress,
                role = session.role,
                subscriptionStartEpoch = session.subscriptionStartEpoch,
                subscriptionEndEpoch = session.subscriptionEndEpoch,
                maxQuotes = session.maxQuotes,
                quotesUsed = session.quotesUsed,
                pendingQuotesDelta = pendingQuotesDelta ?: existing.pendingQuotesDelta,
                pendingQuoteUidsCsv = pendingQuoteUidsCsv ?: existing.pendingQuoteUidsCsv,
                maxDevices = session.maxDevices,
                activeDevicesCount = session.activeDevicesCount,
                allowedVerticals = session.allowedVerticals.joinToString(",").ifBlank { DEFAULT_VERTICALS_CSV },
                isActive = session.isActive,
                customPlanPriceNgn = session.customPlanPriceNgn,
                adminNotes = session.adminNotes,
                quoteLimitPeriod = session.quoteLimitPeriod.name,
                quoteLimitCustomDays = session.quoteLimitCustomDays.coerceIn(1, 3650),
                quoteWindowStartEpoch = session.quoteWindowStartEpoch,
                attendantName = session.attendantName,
                contactNumbers = session.contactNumbers,
                contactEmail = session.contactEmail,
                shopNumber = session.shopNumber,
                state = session.state,
                lga = session.lga,
                marketOrPlaza = session.marketOrPlaza,
                productCategories = session.productCategories,
                latitude = session.latitude,
                longitude = session.longitude,
                locationUpdatedAt = session.locationUpdatedAtEpoch
            )
        )
    }

    private suspend fun rememberAccountHint(session: UserSession) {
        if (session.userId.isBlank() || session.email.isBlank()) return
        sessionPrefs.saveRememberedAccount(
            RememberedAccountHint(
                userId = session.userId,
                email = session.email,
                fullName = session.fullName,
                businessName = session.businessName,
                role = session.role
            )
        )
    }

    private suspend fun cacheLocalPasswordAccount(session: UserSession, rawPassword: String) {
        val (hash, salt) = hashPassword(rawPassword)
        val existing = dao.getLocalAccountById(session.userId)
        val preservePending = existing != null && session.subscriptionStartEpoch <= existing.subscriptionStartEpoch + 5_000L
        val preservedDelta = if (preservePending) existing!!.pendingQuotesDelta else 0
        val preservedCsv = if (preservePending) existing!!.pendingQuoteUidsCsv else ""
        dao.upsertLocalAccount(
            LocalAccountEntity(
                id = session.userId,
                email = session.email,
                passwordHash = hash,
                passwordSalt = salt,
                fullName = session.fullName,
                businessName = session.businessName,
                businessPhone = session.businessPhone,
                businessAddress = session.businessAddress,
                role = session.role,
                subscriptionStartEpoch = session.subscriptionStartEpoch,
                subscriptionEndEpoch = session.subscriptionEndEpoch,
                maxQuotes = session.maxQuotes,
                quotesUsed = session.quotesUsed,
                pendingQuotesDelta = preservedDelta,
                pendingQuoteUidsCsv = preservedCsv,
                maxDevices = session.maxDevices,
                activeDevicesCount = session.activeDevicesCount,
                allowedVerticals = session.allowedVerticals.joinToString(",").ifBlank { DEFAULT_VERTICALS_CSV },
                isActive = session.isActive,
                customPlanPriceNgn = session.customPlanPriceNgn,
                adminNotes = session.adminNotes,
                quoteLimitPeriod = session.quoteLimitPeriod.name,
                quoteLimitCustomDays = session.quoteLimitCustomDays.coerceIn(1, 3650),
                quoteWindowStartEpoch = session.quoteWindowStartEpoch,
                attendantName = session.attendantName,
                contactNumbers = session.contactNumbers,
                contactEmail = session.contactEmail,
                shopNumber = session.shopNumber,
                state = session.state,
                lga = session.lga,
                marketOrPlaza = session.marketOrPlaza,
                productCategories = session.productCategories,
                latitude = session.latitude,
                longitude = session.longitude,
                locationUpdatedAt = session.locationUpdatedAtEpoch
            )
        )
    }

    private suspend fun syncServerClockFromDto(dto: SupabaseUserDto) {
        val serverEpoch = parseIsoUtc(dto.serverNowIso) ?: return
        sessionPrefs.recordServerClock(
            serverEpoch = serverEpoch,
            elapsedRealtimeNow = SystemClock.elapsedRealtime(),
            deviceWallNow = System.currentTimeMillis()
        )
    }

    private fun buildDeviceLabel(): String {
        val raw = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        return raw.ifBlank { "Android Device" }.take(64)
    }

    private fun parseSupabaseError(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(rawBody)
            obj.optString("message").takeIf { it.isNotBlank() }
                ?: obj.optString("error_description").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            rawBody.take(180)
        }
    }

    private fun hashPassword(password: String): Pair<String, String> {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP) to Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    private fun verifyPassword(password: String, storedHashBase64: String, saltBase64: String): Boolean {
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(storedHashBase64, Base64.NO_WRAP)
            val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val actual = factory.generateSecret(spec).encoded
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun SupabaseUserDto.toSession(authSource: String): UserSession {
        val now = System.currentTimeMillis()
        val subStart = parseIsoUtc(subscriptionStartIso) ?: now
        return UserSession(
            userId = id,
            email = email,
            fullName = fullName,
            businessName = businessName,
            businessPhone = businessPhone.orEmpty(),
            businessAddress = businessAddress.orEmpty(),
            role = role,
            subscriptionStartEpoch = subStart,
            subscriptionEndEpoch = parseIsoUtc(subscriptionEndIso) ?: now,
            maxQuotes = maxQuotes,
            quotesUsed = quotesUsed,
            maxDevices = maxDevices,
            activeDevicesCount = activeDevicesCount,
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive,
            sessionToken = sessionToken.orEmpty(),
            authSource = authSource,
            lastSyncedEpoch = now,
            customPlanPriceNgn = customPlanPriceNgn,
            adminNotes = adminNotes.orEmpty(),
            quoteLimitPeriod = LimitPeriodType.fromRaw(quoteLimitPeriod),
            quoteLimitCustomDays = quoteLimitCustomDays.coerceIn(1, 3650),
            quoteWindowStartEpoch = parseIsoUtc(quoteWindowStartIso) ?: subStart,
            attendantName = attendantName.orEmpty(),
            contactNumbers = contactNumbers.orEmpty(),
            contactEmail = contactEmail.orEmpty(),
            shopNumber = shopNumber.orEmpty(),
            state = state.orEmpty(),
            lga = lga.orEmpty(),
            marketOrPlaza = marketOrPlaza.orEmpty(),
            productCategories = productCategories.orEmpty(),
            latitude = latitude,
            longitude = longitude,
            locationUpdatedAtEpoch = parseIsoUtc(locationUpdatedAtIso) ?: 0L,
            planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
            logoUrl = logoUrl.orEmpty(),
            whatsappNumber = whatsappNumber.orEmpty()
        )
    }

    private fun SupabaseUserDto.toManagedAccount(): ManagedUserAccount {
        val now = System.currentTimeMillis()
        val subStart = parseIsoUtc(subscriptionStartIso) ?: now
        return ManagedUserAccount(
            id = id,
            email = email,
            fullName = fullName,
            businessName = businessName,
            businessPhone = businessPhone.orEmpty(),
            businessAddress = businessAddress.orEmpty(),
            role = role,
            subscriptionStartEpoch = subStart,
            subscriptionEndEpoch = parseIsoUtc(subscriptionEndIso) ?: now,
            maxQuotes = maxQuotes,
            quotesUsed = quotesUsed,
            maxDevices = maxDevices,
            activeDevicesCount = activeDevicesCount,
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive,
            customPlanPriceNgn = customPlanPriceNgn,
            adminNotes = adminNotes.orEmpty(),
            quoteLimitPeriod = LimitPeriodType.fromRaw(quoteLimitPeriod),
            quoteLimitCustomDays = quoteLimitCustomDays.coerceIn(1, 3650),
            quoteWindowStartEpoch = parseIsoUtc(quoteWindowStartIso) ?: subStart,
            attendantName = attendantName.orEmpty(),
            contactNumbers = contactNumbers.orEmpty(),
            contactEmail = contactEmail.orEmpty(),
            shopNumber = shopNumber.orEmpty(),
            state = state.orEmpty(),
            lga = lga.orEmpty(),
            marketOrPlaza = marketOrPlaza.orEmpty(),
            productCategories = productCategories.orEmpty(),
            latitude = latitude,
            longitude = longitude,
            locationUpdatedAtEpoch = parseIsoUtc(locationUpdatedAtIso) ?: 0L,
            planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
            logoUrl = logoUrl.orEmpty()
        )
    }

    private fun LocalAccountEntity.toSession(authSource: String, token: String): UserSession {
        return UserSession(
            userId = id,
            email = email,
            fullName = fullName,
            businessName = businessName,
            businessPhone = businessPhone,
            businessAddress = businessAddress,
            role = role,
            subscriptionStartEpoch = subscriptionStartEpoch,
            subscriptionEndEpoch = subscriptionEndEpoch,
            maxQuotes = maxQuotes,
            quotesUsed = quotesUsed,
            maxDevices = maxDevices,
            activeDevicesCount = activeDevicesCount,
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive,
            sessionToken = token,
            authSource = authSource,
            lastSyncedEpoch = System.currentTimeMillis(),
            customPlanPriceNgn = customPlanPriceNgn,
            adminNotes = adminNotes,
            quoteLimitPeriod = LimitPeriodType.fromRaw(quoteLimitPeriod),
            quoteLimitCustomDays = quoteLimitCustomDays.coerceIn(1, 3650),
            quoteWindowStartEpoch = quoteWindowStartEpoch,
            attendantName = attendantName,
            contactNumbers = contactNumbers,
            contactEmail = contactEmail,
            shopNumber = shopNumber,
            state = state,
            lga = lga,
            marketOrPlaza = marketOrPlaza,
            productCategories = productCategories,
            latitude = latitude,
            longitude = longitude,
            locationUpdatedAtEpoch = locationUpdatedAt,
            planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
            logoUrl = logoUrl,
            whatsappNumber = whatsappNumber
        )
    }

    private fun LocalAccountEntity.toManagedAccount(): ManagedUserAccount {
        return ManagedUserAccount(
            id = id,
            email = email,
            fullName = fullName,
            businessName = businessName,
            businessPhone = businessPhone,
            businessAddress = businessAddress,
            role = role,
            subscriptionStartEpoch = subscriptionStartEpoch,
            subscriptionEndEpoch = subscriptionEndEpoch,
            maxQuotes = maxQuotes,
            quotesUsed = quotesUsed,
            maxDevices = maxDevices,
            activeDevicesCount = activeDevicesCount,
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive,
            customPlanPriceNgn = customPlanPriceNgn,
            adminNotes = adminNotes,
            quoteLimitPeriod = LimitPeriodType.fromRaw(quoteLimitPeriod),
            quoteLimitCustomDays = quoteLimitCustomDays.coerceIn(1, 3650),
            quoteWindowStartEpoch = quoteWindowStartEpoch,
            attendantName = attendantName,
            contactNumbers = contactNumbers,
            contactEmail = contactEmail,
            shopNumber = shopNumber,
            state = state,
            lga = lga,
            marketOrPlaza = marketOrPlaza,
            productCategories = productCategories,
            latitude = latitude,
            longitude = longitude,
            locationUpdatedAtEpoch = locationUpdatedAt,
            planTier = SubscriptionPlanTier.fromWire(planTier).wireValue,
            logoUrl = logoUrl
        )
    }

    suspend fun adminSetUserPlanTier(
        adminSession: UserSession,
        targetUserId: String,
        planTier: String
    ): Result<String> {
        val cleanTier = SubscriptionPlanTier.fromWire(planTier).wireValue
        val api = SupabaseClient.api
        if (api != null && adminSession.authSource == "SUPABASE" && adminSession.sessionToken.isNotBlank()) {
            return try {
                val resp = api.adminSetUserPlanTier(
                    AdminSetUserPlanTierRpcRequest(
                        adminId = adminSession.userId,
                        sessionToken = adminSession.sessionToken,
                        targetUserId = targetUserId,
                        planTier = cleanTier
                    )
                )
                if (resp.isSuccessful) {
                    dao.updateLocalAccountPlanTier(targetUserId, cleanTier)
                    Result.success(cleanTier)
                } else {
                    Result.failure(IllegalStateException(parseSupabaseError(resp.errorBody()?.string())?.ifBlank { null } ?: "Unable to update plan tier (${resp.code()})."))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
        dao.updateLocalAccountPlanTier(targetUserId, cleanTier)
        return Result.success(cleanTier)
    }

    suspend fun updateMyLogo(
        session: UserSession,
        logoUrl: String
    ): Result<UserSession> {
        val cleanUrl = logoUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Logo URL must start with https://"))
        }
        val api = SupabaseClient.api
        if (api != null && session.authSource == "SUPABASE" && session.sessionToken.isNotBlank()) {
            try {
                val resp = api.updateMyLogo(
                    UpdateMyLogoRpcRequest(
                        userId = session.userId,
                        sessionToken = session.sessionToken,
                        logoUrl = cleanUrl
                    )
                )
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException(parseSupabaseError(resp.errorBody()?.string())?.ifBlank { null } ?: "Unable to update logo (${resp.code()})."))
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
        dao.updateLocalAccountLogoUrl(session.userId, cleanUrl)
        val updated = session.copy(logoUrl = cleanUrl)
        sessionPrefs.saveSession(updated)
        return Result.success(updated)
    }

    suspend fun updateMyWhatsappNumber(
        session: UserSession,
        whatsappNumber: String
    ): Result<UserSession> {
        val cleanWa = whatsappNumber.trim().take(32)
        val api = SupabaseClient.api
        if (api != null && session.authSource == "SUPABASE" && session.sessionToken.isNotBlank()) {
            try {
                val resp = api.updateMyWhatsappNumber(
                    com.example.data.remote.UpdateMyWhatsappRpcRequest(
                        userId = session.userId,
                        sessionToken = session.sessionToken,
                        whatsappNumber = cleanWa
                    )
                )
                if (!resp.isSuccessful) {
                    return Result.failure(
                        IllegalStateException(
                            parseSupabaseError(resp.errorBody()?.string())?.ifBlank { null }
                                ?: "Unable to update WhatsApp number (${resp.code()})."
                        )
                    )
                }
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }
        dao.updateLocalAccountWhatsappNumber(session.userId, cleanWa)
        val updated = session.copy(whatsappNumber = cleanWa)
        sessionPrefs.saveSession(updated)
        return Result.success(updated)
    }

    private fun PlatformSubscriptionSettingsDto.toConfig(): SubscriptionPaymentConfig {
        val unit = RateTimeUnit.fromRaw(rateTimeUnit)
        val unitCustom = rateTimeCustomDays.coerceIn(1, 3650)
        val cleanPerDay = ratePerDayNgn.coerceAtLeast(0.0)
        val unitAmount = if (rateTimeAmountNgn > 0.0) rateTimeAmountNgn else cleanPerDay * unit.unitDays(unitCustom)
        return SubscriptionPaymentConfig(
            ownerContactPhone = ownerContactPhone.orEmpty().trim(),
            ownerWhatsAppNumber = ownerWhatsAppNumber.orEmpty().trim(),
            ownerBankName = ownerBankName.orEmpty().trim(),
            ownerAccountNumber = ownerAccountNumber.orEmpty().trim(),
            ownerAccountName = ownerAccountName.orEmpty().trim(),
            ownerPaymentInstructions = ownerPaymentInstructions.orEmpty().trim(),
            ratePerDayNgn = cleanPerDay,
            ratePerVerticalNgn = ratePerVerticalNgn.coerceAtLeast(0.0),
            ratePerQuoteNgn = ratePerQuoteNgn.coerceAtLeast(0.0),
            quotesPerRateUnit = quotesPerRateUnit.coerceAtLeast(1),
            updatedAtEpoch = parseIsoUtc(updatedAtIso) ?: System.currentTimeMillis(),
            rateTimeUnit = unit,
            rateTimeCustomDays = unitCustom,
            rateTimeAmountNgn = unitAmount,
            rateQuotePeriod = LimitPeriodType.fromRaw(rateQuotePeriod),
            rateQuoteCustomDays = rateQuoteCustomDays.coerceIn(1, 3650)
        )
    }

    private fun PlatformSettingsEntity.toConfig(): SubscriptionPaymentConfig {
        val unit = RateTimeUnit.fromRaw(rateTimeUnit)
        val unitCustom = rateTimeCustomDays.coerceIn(1, 3650)
        val unitAmount = if (rateTimeAmountNgn > 0.0) rateTimeAmountNgn else ratePerDayNgn * unit.unitDays(unitCustom)
        return SubscriptionPaymentConfig(
            ownerContactPhone = ownerContactPhone,
            ownerWhatsAppNumber = ownerWhatsAppNumber,
            ownerBankName = ownerBankName,
            ownerAccountNumber = ownerAccountNumber,
            ownerAccountName = ownerAccountName,
            ownerPaymentInstructions = ownerPaymentInstructions,
            ratePerDayNgn = ratePerDayNgn,
            ratePerVerticalNgn = ratePerVerticalNgn,
            ratePerQuoteNgn = ratePerQuoteNgn,
            quotesPerRateUnit = quotesPerRateUnit.coerceAtLeast(1),
            updatedAtEpoch = updatedAtEpoch,
            rateTimeUnit = unit,
            rateTimeCustomDays = unitCustom,
            rateTimeAmountNgn = unitAmount,
            rateQuotePeriod = LimitPeriodType.fromRaw(rateQuotePeriod),
            rateQuoteCustomDays = rateQuoteCustomDays.coerceIn(1, 3650)
        )
    }

    private fun SubscriptionPaymentConfig.toEntity(): PlatformSettingsEntity {
        val safeTimeCustom = rateTimeCustomDays.coerceIn(1, 3650)
        val safeUnitAmount = effectiveTimeUnitAmountNgn().coerceAtLeast(0.0)
        val safePerDay = effectiveRatePerDayNgn().coerceAtLeast(0.0)
        return PlatformSettingsEntity(
            id = 1,
            ownerContactPhone = ownerContactPhone,
            ownerWhatsAppNumber = ownerWhatsAppNumber,
            ownerBankName = ownerBankName,
            ownerAccountNumber = ownerAccountNumber,
            ownerAccountName = ownerAccountName,
            ownerPaymentInstructions = ownerPaymentInstructions,
            ratePerDayNgn = safePerDay,
            ratePerVerticalNgn = ratePerVerticalNgn.coerceAtLeast(0.0),
            ratePerQuoteNgn = ratePerQuoteNgn.coerceAtLeast(0.0),
            quotesPerRateUnit = quotesPerRateUnit.coerceAtLeast(1),
            updatedAtEpoch = if (updatedAtEpoch > 0L) updatedAtEpoch else System.currentTimeMillis(),
            rateTimeUnit = rateTimeUnit.name,
            rateTimeCustomDays = safeTimeCustom,
            rateTimeAmountNgn = safeUnitAmount,
            rateQuotePeriod = rateQuotePeriod.name,
            rateQuoteCustomDays = rateQuoteCustomDays.coerceIn(1, 3650)
        )
    }

    private fun formatIsoUtc(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMillis))
    }

    private fun parseIsoUtc(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(iso)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}
