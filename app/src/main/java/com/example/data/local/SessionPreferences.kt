// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.TradeType
import com.example.domain.model.formatCoordinates
import com.example.domain.model.formatLocationSummary
import com.example.domain.model.isValidCoordinates
import com.example.domain.model.parseCsvList
import com.example.domain.model.roleDisplayName
import com.example.pdf.PdfStylePreset
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "quoteridge_session")

const val DEFAULT_VERTICALS_CSV = "ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH"
const val CLOCK_ROLLBACK_TOLERANCE_MS = 300_000L // 5 minutes tolerance for normal device clock drift

enum class AppThemeMode(
    val label: String,
    val shortLabel: String,
    val isDark: Boolean?,
    val primaryHex: Long,
    val bgHex: Long
) {
    SYSTEM("Follow System", "System", null, 0xFF094A32, 0xFFF7F6F1),
    LIGHT("Emerald Daylight", "Light", false, 0xFF094A32, 0xFFF7F6F1),
    DARK("Workshop Obsidian", "Dark", true, 0xFF5CE0AB, 0xFF0B120F),
    OCEAN_BLUE("Blueprint Ocean", "Ocean", false, 0xFF0F4C81, 0xFFF4F7FB),
    MIDNIGHT_NAVY("Midnight Blueprint", "Midnight", true, 0xFF60A5FA, 0xFF0B1220),
    WARM_SAND("Terracotta Sand", "Sand", false, 0xFF9A3412, 0xFFFAF6F2),
    FOREST_DUSK("Forest & Brass", "Forest", true, 0xFFD9A648, 0xFF0E1712),
    ROYAL_GRAPHITE("Indigo Studio", "Indigo", false, 0xFF3730A3, 0xFFF5F5FB),
    AMBER_CHARCOAL("Industrial Amber", "Amber", true, 0xFFF59E0B, 0xFF141416);

    fun isDarkPalette(systemDark: Boolean): Boolean = isDark ?: systemDark
}

fun parseAllowedVerticalsCsv(csv: String?): List<String> {
    val validNames = TradeType.entries.map { it.name }.toSet()
    val parsed = csv.orEmpty()
        .split(',')
        .map { it.trim().uppercase() }
        .filter { it in validNames }
        .distinct()
    return parsed.ifEmpty { TradeType.entries.map { it.name } }
}

enum class SubscriptionBlockReason {
    NONE,
    SUSPENDED,
    DAYS_EXPIRED,
    QUOTA_REACHED,
    CLOCK_TAMPERED
}

data class AuthoritativeClockResult(
    val authoritativeNowEpoch: Long,
    val newHighWaterEpoch: Long,
    val clockTampered: Boolean
)

fun computeAuthoritativeNowEpoch(
    deviceWallNow: Long,
    elapsedRealtimeNow: Long,
    lastServerEpoch: Long,
    lastElapsedRealtime: Long,
    highWaterEpoch: Long
): AuthoritativeClockResult {
    val monotonicAnchorNow = if (
        lastServerEpoch > 0L &&
        lastElapsedRealtime > 0L &&
        elapsedRealtimeNow >= lastElapsedRealtime
    ) {
        lastServerEpoch + (elapsedRealtimeNow - lastElapsedRealtime)
    } else {
        0L
    }
    val authoritativeNow = maxOf(deviceWallNow, highWaterEpoch, monotonicAnchorNow)
    val updatedHighWater = maxOf(highWaterEpoch, authoritativeNow)
    val clockTampered = authoritativeNow > 0L &&
        (deviceWallNow + CLOCK_ROLLBACK_TOLERANCE_MS) < authoritativeNow
    return AuthoritativeClockResult(
        authoritativeNowEpoch = authoritativeNow,
        newHighWaterEpoch = updatedHighWater,
        clockTampered = clockTampered
    )
}

data class ClockAnchorState(
    val lastServerEpoch: Long = 0L,
    val lastElapsedRealtime: Long = 0L,
    val highWaterEpoch: Long = 0L,
    val clockTampered: Boolean = false
)

data class RememberedAccountHint(
    val userId: String,
    val email: String,
    val fullName: String,
    val businessName: String,
    val role: String
) {
    fun roleDisplayLabel(): String = roleDisplayName(role)
}

private val rememberedHintsMoshi: Moshi by lazy {
    Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
}

private val rememberedHintsAdapter by lazy {
    val listType = Types.newParameterizedType(List::class.java, RememberedAccountHint::class.java)
    rememberedHintsMoshi.adapter<List<RememberedAccountHint>>(listType)
}

fun encodeRememberedAccountHints(hints: List<RememberedAccountHint>): String {
    val sanitized = hints.filter { it.userId.isNotBlank() && it.email.isNotBlank() }
    return rememberedHintsAdapter.toJson(sanitized)
}

fun decodeRememberedAccountHints(raw: String?): List<RememberedAccountHint> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        rememberedHintsAdapter.fromJson(raw).orEmpty()
            .mapNotNull { hint ->
                val cleanId = hint.userId.trim()
                val cleanEmail = hint.email.trim()
                if (cleanId.isBlank() || cleanEmail.isBlank()) {
                    null
                } else {
                    RememberedAccountHint(
                        userId = cleanId,
                        email = cleanEmail,
                        fullName = hint.fullName.trim(),
                        businessName = hint.businessName.trim(),
                        role = hint.role.trim().ifBlank { "ARTISAN" }
                    )
                }
            }
    } catch (_: Exception) {
        emptyList()
    }
}

fun upsertRememberedAccountHint(
    existing: List<RememberedAccountHint>,
    hint: RememberedAccountHint,
    maxItems: Int = 8
): List<RememberedAccountHint> {
    val cleanId = hint.userId.trim()
    val cleanEmail = hint.email.trim().lowercase()
    if (cleanId.isBlank() || cleanEmail.isBlank()) return existing
    val normalized = hint.copy(userId = cleanId, email = cleanEmail)
    val remaining = existing.filterNot {
        it.userId == cleanId || it.email.trim().lowercase() == cleanEmail
    }
    return (listOf(normalized) + remaining).take(maxItems.coerceAtLeast(1))
}

enum class LimitPeriodType(
    val label: String,
    val shortLabel: String,
    val fixedDays: Int
) {
    ENTIRE_PLAN("Entire Plan", "Per Plan", 0),
    PER_WEEK("Per Week (7 days)", "Per Week", 7),
    PER_MONTH("Per Month (30 days)", "Per Month", 30),
    PER_YEAR("Per Year (365 days)", "Per Year", 365),
    CUSTOM_DAYS("Custom Duration", "Custom Days", 30);

    fun periodDays(customDays: Int): Int = when (this) {
        ENTIRE_PLAN -> 0
        CUSTOM_DAYS -> customDays.coerceIn(1, 3650)
        else -> fixedDays
    }

    fun shortChipLabel(customDays: Int = 30): String = when (this) {
        CUSTOM_DAYS -> "Per ${customDays.coerceIn(1, 3650)}d"
        else -> shortLabel
    }

    fun displaySuffix(customDays: Int = 30): String = when (this) {
        ENTIRE_PLAN -> "per plan"
        PER_WEEK -> "per week"
        PER_MONTH -> "per month"
        PER_YEAR -> "per year"
        CUSTOM_DAYS -> "per ${customDays.coerceIn(1, 3650)}d"
    }

    companion object {
        fun fromRaw(raw: String?): LimitPeriodType {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.find { it.name == clean } ?: ENTIRE_PLAN
        }
    }
}

enum class RateTimeUnit(
    val label: String,
    val shortLabel: String,
    val fixedDays: Int
) {
    PER_DAY("Per Day", "Day", 1),
    PER_WEEK("Per Week (7d)", "Week", 7),
    PER_MONTH("Per Month (30d)", "Month", 30),
    PER_YEAR("Per Year (365d)", "Year", 365),
    CUSTOM_DAYS("Custom Duration", "Custom", 1);

    fun unitDays(customDays: Int): Int = when (this) {
        CUSTOM_DAYS -> customDays.coerceIn(1, 3650)
        else -> fixedDays
    }

    fun shortDisplay(customDays: Int = 1): String = when (this) {
        CUSTOM_DAYS -> "${customDays.coerceIn(1, 3650)}d"
        else -> shortLabel
    }

    companion object {
        fun fromRaw(raw: String?): RateTimeUnit {
            val clean = raw?.trim()?.uppercase().orEmpty()
            return entries.find { it.name == clean } ?: PER_DAY
        }
    }
}

data class LimitWindowBounds(
    val windowStartEpoch: Long,
    val windowEndEpoch: Long,
    val periodDays: Int,
    val isRecurring: Boolean
)

fun computeLimitWindowBounds(
    period: LimitPeriodType,
    customDays: Int,
    subscriptionStartEpoch: Long,
    subscriptionEndEpoch: Long,
    nowEpoch: Long = System.currentTimeMillis()
): LimitWindowBounds {
    val periodDays = period.periodDays(customDays)
    if (period == LimitPeriodType.ENTIRE_PLAN || periodDays <= 0) {
        return LimitWindowBounds(
            windowStartEpoch = subscriptionStartEpoch,
            windowEndEpoch = subscriptionEndEpoch,
            periodDays = 0,
            isRecurring = false
        )
    }
    val windowMs = periodDays.toLong() * 86_400_000L
    val anchor = if (subscriptionStartEpoch > 0L) minOf(subscriptionStartEpoch, nowEpoch) else nowEpoch
    val elapsed = (nowEpoch - anchor).coerceAtLeast(0L)
    val index = elapsed / windowMs
    val winStart = anchor + index * windowMs
    val winEnd = if (subscriptionEndEpoch > winStart) minOf(subscriptionEndEpoch, winStart + windowMs) else winStart + windowMs
    return LimitWindowBounds(
        windowStartEpoch = winStart,
        windowEndEpoch = winEnd,
        periodDays = periodDays,
        isRecurring = true
    )
}

fun resolveEffectiveQuotesUsed(
    rawQuotesUsed: Int,
    storedWindowStartEpoch: Long,
    period: LimitPeriodType,
    customDays: Int,
    subscriptionStartEpoch: Long,
    subscriptionEndEpoch: Long,
    nowEpoch: Long = System.currentTimeMillis()
): Int {
    val cleanRaw = rawQuotesUsed.coerceAtLeast(0)
    if (period == LimitPeriodType.ENTIRE_PLAN) return cleanRaw
    val bounds = computeLimitWindowBounds(
        period = period,
        customDays = customDays,
        subscriptionStartEpoch = subscriptionStartEpoch,
        subscriptionEndEpoch = subscriptionEndEpoch,
        nowEpoch = nowEpoch
    )
    return if (storedWindowStartEpoch in 1L until bounds.windowStartEpoch) 0 else cleanRaw
}

data class SubscriptionPaymentConfig(
    val ownerContactPhone: String = "",
    val ownerWhatsAppNumber: String = "",
    val ownerBankName: String = "",
    val ownerAccountNumber: String = "",
    val ownerAccountName: String = "",
    val ownerPaymentInstructions: String = "",
    val ratePerDayNgn: Double = 0.0,
    val ratePerVerticalNgn: Double = 0.0,
    val ratePerQuoteNgn: Double = 0.0,
    val quotesPerRateUnit: Int = 1,
    val updatedAtEpoch: Long = 0L,
    val rateTimeUnit: RateTimeUnit = RateTimeUnit.PER_DAY,
    val rateTimeCustomDays: Int = 1,
    val rateTimeAmountNgn: Double = 0.0,
    val rateQuotePeriod: LimitPeriodType = LimitPeriodType.ENTIRE_PLAN,
    val rateQuoteCustomDays: Int = 30
) {
    fun effectiveTimeUnitAmountNgn(): Double = when {
        rateTimeAmountNgn > 0.0 -> rateTimeAmountNgn
        ratePerDayNgn > 0.0 -> ratePerDayNgn * rateTimeUnit.unitDays(rateTimeCustomDays)
        else -> 0.0
    }

    fun effectiveRatePerDayNgn(): Double = when {
        rateTimeAmountNgn > 0.0 -> rateTimeAmountNgn / rateTimeUnit.unitDays(rateTimeCustomDays).toDouble()
        else -> ratePerDayNgn.coerceAtLeast(0.0)
    }

    fun hasContactInfo(): Boolean =
        ownerContactPhone.isNotBlank() || ownerWhatsAppNumber.isNotBlank()

    fun hasBankInfo(): Boolean =
        ownerBankName.isNotBlank() || ownerAccountNumber.isNotBlank() || ownerAccountName.isNotBlank()

    fun hasRatesConfigured(): Boolean =
        ratePerDayNgn > 0.0 || rateTimeAmountNgn > 0.0 || ratePerVerticalNgn > 0.0 || ratePerQuoteNgn > 0.0

    fun hasAnyPublicInfo(): Boolean =
        hasContactInfo() || hasBankInfo() || ownerPaymentInstructions.isNotBlank() || hasRatesConfigured()
}

data class UserSession(
    val userId: String,
    val email: String,
    val fullName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val role: String, // "ADMIN", "ARTISAN", "SITE_ENGINEER", or "SELLER"
    val subscriptionStartEpoch: Long,
    val subscriptionEndEpoch: Long,
    val maxQuotes: Int = -1, // -1 = unlimited quotes within subscription period
    val quotesUsed: Int = 0,
    val maxDevices: Int = 1, // -1 = unlimited devices, default 1 device per account
    val activeDevicesCount: Int = 1,
    val allowedVerticals: List<String> = TradeType.entries.map { it.name },
    val isActive: Boolean,
    val sessionToken: String,
    val authSource: String, // "SUPABASE" or "LOCAL_OFFLINE"
    val lastSyncedEpoch: Long,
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
    val logoUrl: String = "",
    val whatsappNumber: String = ""
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
    val isPremiumPlan: Boolean get() = planTier.equals("PREMIUM", ignoreCase = true)
    val isPaidOrHigher: Boolean get() = planTier.equals("PAID", ignoreCase = true) || isPremiumPlan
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

    fun supportsTrade(trade: TradeType): Boolean = trade in enabledTrades()

    fun activeLimitWindow(nowEpoch: Long = System.currentTimeMillis()): LimitWindowBounds =
        computeLimitWindowBounds(
            period = quoteLimitPeriod,
            customDays = quoteLimitCustomDays,
            subscriptionStartEpoch = subscriptionStartEpoch,
            subscriptionEndEpoch = subscriptionEndEpoch,
            nowEpoch = nowEpoch
        )

    fun effectiveQuotesUsed(nowEpoch: Long = System.currentTimeMillis()): Int =
        resolveEffectiveQuotesUsed(
            rawQuotesUsed = quotesUsed,
            storedWindowStartEpoch = quoteWindowStartEpoch,
            period = quoteLimitPeriod,
            customDays = quoteLimitCustomDays,
            subscriptionStartEpoch = subscriptionStartEpoch,
            subscriptionEndEpoch = subscriptionEndEpoch,
            nowEpoch = nowEpoch
        )

    fun blockReason(
        nowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): SubscriptionBlockReason {
        if (!isActive) return SubscriptionBlockReason.SUSPENDED
        if (isAdmin) return SubscriptionBlockReason.NONE
        if (clockTampered) return SubscriptionBlockReason.CLOCK_TAMPERED
        if (subscriptionEndEpoch <= nowEpoch) return SubscriptionBlockReason.DAYS_EXPIRED
        if (!isSeller) {
            val usedInWindow = effectiveQuotesUsed(nowEpoch)
            if (maxQuotes == 0 || (maxQuotes > 0 && usedInWindow >= maxQuotes)) {
                return SubscriptionBlockReason.QUOTA_REACHED
            }
        }
        return SubscriptionBlockReason.NONE
    }

    fun isSubscriptionValid(
        nowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): Boolean = blockReason(nowEpoch, clockTampered) == SubscriptionBlockReason.NONE

    fun remainingQuotes(nowEpoch: Long = System.currentTimeMillis()): Int =
        if (isAdmin || maxQuotes < 0) Int.MAX_VALUE else (maxQuotes - effectiveQuotesUsed(nowEpoch)).coerceAtLeast(0)

    fun offlineBufferLimit(
        pendingOfflineCount: Int = 0,
        nowEpoch: Long = System.currentTimeMillis()
    ): Int {
        if (isAdmin || maxQuotes < 0) return Int.MAX_VALUE
        val serverRemainingAtSync = (remainingQuotes(nowEpoch) + pendingOfflineCount.coerceAtLeast(0))
            .coerceAtMost(maxQuotes)
        return serverRemainingAtSync / activeDevicesCount.coerceAtLeast(1)
    }

    fun hasRemainingQuoteCapacity(
        currentQuoteCount: Int? = null,
        nowEpoch: Long = System.currentTimeMillis()
    ): Boolean {
        if (isAdmin || maxQuotes < 0) return true
        val effectiveUsed = currentQuoteCount ?: effectiveQuotesUsed(nowEpoch)
        return effectiveUsed < maxQuotes
    }

    fun daysRemaining(nowEpoch: Long = System.currentTimeMillis()): Long {
        val diff = subscriptionEndEpoch - nowEpoch
        return if (diff <= 0L) 0L else (diff / (1000L * 60L * 60L * 24L)) + 1L
    }

    fun quoteLimitSummary(nowEpoch: Long = System.currentTimeMillis()): String {
        val suffix = quoteLimitPeriod.displaySuffix(quoteLimitCustomDays)
        return if (maxQuotes < 0) {
            "Unlimited ($suffix)"
        } else {
            "${effectiveQuotesUsed(nowEpoch)}/$maxQuotes $suffix"
        }
    }
}

class SessionPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val EMAIL = stringPreferencesKey("email")
        val FULL_NAME = stringPreferencesKey("full_name")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val BUSINESS_PHONE = stringPreferencesKey("business_phone")
        val BUSINESS_ADDRESS = stringPreferencesKey("business_address")
        val ROLE = stringPreferencesKey("role")
        val SUB_START = longPreferencesKey("sub_start")
        val SUB_END = longPreferencesKey("sub_end")
        val MAX_QUOTES = intPreferencesKey("max_quotes")
        val QUOTES_USED = intPreferencesKey("quotes_used")
        val MAX_DEVICES = intPreferencesKey("max_devices")
        val ACTIVE_DEVICES_COUNT = intPreferencesKey("active_devices_count")
        val ALLOWED_VERTICALS = stringPreferencesKey("allowed_verticals")
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val AUTH_SOURCE = stringPreferencesKey("auth_source")
        val LAST_SYNCED = longPreferencesKey("last_synced")
        val ADMIN_SETUP_COMPLETED = booleanPreferencesKey("admin_setup_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PDF_STYLE_PRESET = stringPreferencesKey("pdf_style_preset")
        val INSTALL_DEVICE_ID = stringPreferencesKey("install_device_id")
        val LAST_SERVER_EPOCH = longPreferencesKey("last_server_epoch")
        val LAST_ELAPSED_REALTIME = longPreferencesKey("last_elapsed_realtime")
        val HIGH_WATER_EPOCH = longPreferencesKey("high_water_epoch")
        val CLOCK_TAMPERED = booleanPreferencesKey("clock_tampered")
        val FORCED_LOGOUT_REASON = stringPreferencesKey("forced_logout_reason")
        val REMEMBERED_ACCOUNTS_JSON = stringPreferencesKey("remembered_accounts_json")
        val CUSTOM_PLAN_PRICE_NGN = doublePreferencesKey("custom_plan_price_ngn")
        val HAS_CUSTOM_PLAN_PRICE = booleanPreferencesKey("has_custom_plan_price")
        val ADMIN_NOTES = stringPreferencesKey("admin_notes")
        val OWNER_CONTACT_PHONE = stringPreferencesKey("owner_contact_phone")
        val OWNER_WHATSAPP_NUMBER = stringPreferencesKey("owner_whatsapp_number")
        val OWNER_BANK_NAME = stringPreferencesKey("owner_bank_name")
        val OWNER_ACCOUNT_NUMBER = stringPreferencesKey("owner_account_number")
        val OWNER_ACCOUNT_NAME = stringPreferencesKey("owner_account_name")
        val OWNER_PAYMENT_INSTRUCTIONS = stringPreferencesKey("owner_payment_instructions")
        val RATE_PER_DAY_NGN = doublePreferencesKey("rate_per_day_ngn")
        val RATE_PER_VERTICAL_NGN = doublePreferencesKey("rate_per_vertical_ngn")
        val RATE_PER_QUOTE_NGN = doublePreferencesKey("rate_per_quote_ngn")
        val QUOTES_PER_RATE_UNIT = intPreferencesKey("quotes_per_rate_unit")
        val SETTINGS_UPDATED_AT = longPreferencesKey("settings_updated_at")
        val QUOTE_LIMIT_PERIOD = stringPreferencesKey("quote_limit_period")
        val QUOTE_LIMIT_CUSTOM_DAYS = intPreferencesKey("quote_limit_custom_days")
        val QUOTE_WINDOW_START_EPOCH = longPreferencesKey("quote_window_start_epoch")
        val RATE_TIME_UNIT = stringPreferencesKey("rate_time_unit")
        val RATE_TIME_CUSTOM_DAYS = intPreferencesKey("rate_time_custom_days")
        val RATE_TIME_AMOUNT_NGN = doublePreferencesKey("rate_time_amount_ngn")
        val RATE_QUOTE_PERIOD = stringPreferencesKey("rate_quote_period")
        val RATE_QUOTE_CUSTOM_DAYS = intPreferencesKey("rate_quote_custom_days")
        val ATTENDANT_NAME = stringPreferencesKey("attendant_name")
        val CONTACT_NUMBERS = stringPreferencesKey("contact_numbers")
        val CONTACT_EMAIL = stringPreferencesKey("contact_email")
        val SHOP_NUMBER = stringPreferencesKey("shop_number")
        val STATE = stringPreferencesKey("profile_state")
        val LGA = stringPreferencesKey("profile_lga")
        val MARKET_OR_PLAZA = stringPreferencesKey("profile_market_or_plaza")
        val PRODUCT_CATEGORIES = stringPreferencesKey("product_categories")
        val HAS_LATITUDE = booleanPreferencesKey("profile_has_latitude")
        val LATITUDE = doublePreferencesKey("profile_latitude")
        val HAS_LONGITUDE = booleanPreferencesKey("profile_has_longitude")
        val LONGITUDE = doublePreferencesKey("profile_longitude")
        val LOCATION_UPDATED_AT = longPreferencesKey("profile_location_updated_at")
        val RATER_DISPLAY_NAME = stringPreferencesKey("rater_display_name")
        val PLAN_TIER = stringPreferencesKey("plan_tier")
        val LOGO_URL = stringPreferencesKey("logo_url")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
    }

    private fun cachedTokenKey(userId: String) = stringPreferencesKey("cached_supabase_token_$userId")
    private fun cachedAuthSourceKey(userId: String) = stringPreferencesKey("cached_supabase_auth_source_$userId")

    val themeModeFlow: Flow<AppThemeMode> = context.sessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        AppThemeMode.entries.find { it.name == raw } ?: AppThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    val pdfStylePresetFlow: Flow<PdfStylePreset> = context.sessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.PDF_STYLE_PRESET] ?: PdfStylePreset.CLASSIC_SLATE.name
        PdfStylePreset.entries.find { it.name == raw } ?: PdfStylePreset.CLASSIC_SLATE
    }

    suspend fun setPdfStylePreset(preset: PdfStylePreset) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.PDF_STYLE_PRESET] = preset.name
        }
    }

    val forcedLogoutReasonFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.FORCED_LOGOUT_REASON]?.takeIf { it.isNotBlank() }
    }

    suspend fun setForcedLogoutReason(reason: String?) {
        context.sessionDataStore.edit { prefs ->
            if (reason.isNullOrBlank()) {
                prefs.remove(Keys.FORCED_LOGOUT_REASON)
            } else {
                prefs[Keys.FORCED_LOGOUT_REASON] = reason
            }
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val current = context.sessionDataStore.data.first()[Keys.INSTALL_DEVICE_ID]
        if (!current.isNullOrBlank()) return current
        val created = UUID.randomUUID().toString()
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.INSTALL_DEVICE_ID] = created
        }
        return created
    }

    val raterDisplayNameFlow: Flow<String> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.RATER_DISPLAY_NAME].orEmpty()
    }

    suspend fun getRaterDisplayName(): String = raterDisplayNameFlow.first()

    suspend fun saveRaterDisplayName(displayName: String) {
        val clean = displayName.trim().take(80)
        context.sessionDataStore.edit { prefs ->
            if (clean.isBlank()) {
                prefs.remove(Keys.RATER_DISPLAY_NAME)
            } else {
                prefs[Keys.RATER_DISPLAY_NAME] = clean
            }
        }
    }

    val clockAnchorFlow: Flow<ClockAnchorState> = context.sessionDataStore.data.map { prefs ->
        ClockAnchorState(
            lastServerEpoch = prefs[Keys.LAST_SERVER_EPOCH] ?: 0L,
            lastElapsedRealtime = prefs[Keys.LAST_ELAPSED_REALTIME] ?: 0L,
            highWaterEpoch = prefs[Keys.HIGH_WATER_EPOCH] ?: 0L,
            clockTampered = prefs[Keys.CLOCK_TAMPERED] ?: false
        )
    }

    suspend fun getClockAnchor(): ClockAnchorState = clockAnchorFlow.first()

    suspend fun recordServerClock(
        serverEpoch: Long,
        elapsedRealtimeNow: Long,
        deviceWallNow: Long = System.currentTimeMillis()
    ): AuthoritativeClockResult {
        var result = AuthoritativeClockResult(
            authoritativeNowEpoch = maxOf(serverEpoch, deviceWallNow),
            newHighWaterEpoch = maxOf(serverEpoch, deviceWallNow),
            clockTampered = false
        )
        context.sessionDataStore.edit { prefs ->
            val currentHigh = prefs[Keys.HIGH_WATER_EPOCH] ?: 0L
            val anchorEpoch = if (serverEpoch > 0L) serverEpoch else deviceWallNow
            val newHigh = maxOf(currentHigh, anchorEpoch)
            val tampered = (deviceWallNow + CLOCK_ROLLBACK_TOLERANCE_MS) < anchorEpoch
            if (serverEpoch > 0L) {
                prefs[Keys.LAST_SERVER_EPOCH] = serverEpoch
                prefs[Keys.LAST_ELAPSED_REALTIME] = elapsedRealtimeNow
            }
            prefs[Keys.HIGH_WATER_EPOCH] = newHigh
            prefs[Keys.CLOCK_TAMPERED] = tampered
            result = AuthoritativeClockResult(
                authoritativeNowEpoch = maxOf(anchorEpoch, deviceWallNow),
                newHighWaterEpoch = newHigh,
                clockTampered = tampered
            )
        }
        return result
    }

    suspend fun evaluateDeviceClock(
        deviceWallNow: Long,
        elapsedRealtimeNow: Long
    ): AuthoritativeClockResult {
        val current = getClockAnchor()
        val computed = computeAuthoritativeNowEpoch(
            deviceWallNow = deviceWallNow,
            elapsedRealtimeNow = elapsedRealtimeNow,
            lastServerEpoch = current.lastServerEpoch,
            lastElapsedRealtime = current.lastElapsedRealtime,
            highWaterEpoch = current.highWaterEpoch
        )
        if (computed.newHighWaterEpoch > current.highWaterEpoch || computed.clockTampered != current.clockTampered) {
            context.sessionDataStore.edit { prefs ->
                prefs[Keys.HIGH_WATER_EPOCH] = computed.newHighWaterEpoch
                prefs[Keys.CLOCK_TAMPERED] = computed.clockTampered
            }
        }
        return computed
    }

    val sessionFlow: Flow<UserSession?> = context.sessionDataStore.data.map { prefs ->
        val id = prefs[Keys.USER_ID] ?: return@map null
        UserSession(
            userId = id,
            email = prefs[Keys.EMAIL].orEmpty(),
            fullName = prefs[Keys.FULL_NAME].orEmpty(),
            businessName = prefs[Keys.BUSINESS_NAME].orEmpty(),
            businessPhone = prefs[Keys.BUSINESS_PHONE].orEmpty(),
            businessAddress = prefs[Keys.BUSINESS_ADDRESS].orEmpty(),
            role = prefs[Keys.ROLE] ?: "ARTISAN",
            subscriptionStartEpoch = prefs[Keys.SUB_START] ?: 0L,
            subscriptionEndEpoch = prefs[Keys.SUB_END] ?: 0L,
            maxQuotes = prefs[Keys.MAX_QUOTES] ?: -1,
            quotesUsed = prefs[Keys.QUOTES_USED] ?: 0,
            maxDevices = prefs[Keys.MAX_DEVICES] ?: 1,
            activeDevicesCount = prefs[Keys.ACTIVE_DEVICES_COUNT] ?: 1,
            allowedVerticals = parseAllowedVerticalsCsv(prefs[Keys.ALLOWED_VERTICALS]),
            isActive = prefs[Keys.IS_ACTIVE] ?: true,
            sessionToken = prefs[Keys.SESSION_TOKEN].orEmpty(),
            authSource = prefs[Keys.AUTH_SOURCE] ?: "LOCAL_OFFLINE",
            lastSyncedEpoch = prefs[Keys.LAST_SYNCED] ?: 0L,
            customPlanPriceNgn = if (prefs[Keys.HAS_CUSTOM_PLAN_PRICE] == true) prefs[Keys.CUSTOM_PLAN_PRICE_NGN] else null,
            adminNotes = prefs[Keys.ADMIN_NOTES].orEmpty(),
            quoteLimitPeriod = LimitPeriodType.fromRaw(prefs[Keys.QUOTE_LIMIT_PERIOD]),
            quoteLimitCustomDays = (prefs[Keys.QUOTE_LIMIT_CUSTOM_DAYS] ?: 30).coerceIn(1, 3650),
            quoteWindowStartEpoch = prefs[Keys.QUOTE_WINDOW_START_EPOCH] ?: (prefs[Keys.SUB_START] ?: 0L),
            attendantName = prefs[Keys.ATTENDANT_NAME].orEmpty(),
            contactNumbers = prefs[Keys.CONTACT_NUMBERS].orEmpty(),
            contactEmail = prefs[Keys.CONTACT_EMAIL].orEmpty(),
            shopNumber = prefs[Keys.SHOP_NUMBER].orEmpty(),
            state = prefs[Keys.STATE].orEmpty(),
            lga = prefs[Keys.LGA].orEmpty(),
            marketOrPlaza = prefs[Keys.MARKET_OR_PLAZA].orEmpty(),
            productCategories = prefs[Keys.PRODUCT_CATEGORIES].orEmpty(),
            latitude = if (prefs[Keys.HAS_LATITUDE] == true) prefs[Keys.LATITUDE] else null,
            longitude = if (prefs[Keys.HAS_LONGITUDE] == true) prefs[Keys.LONGITUDE] else null,
            locationUpdatedAtEpoch = prefs[Keys.LOCATION_UPDATED_AT] ?: 0L,
            planTier = prefs[Keys.PLAN_TIER]?.trim()?.uppercase()?.takeIf { it in setOf("FREE", "PAID", "PREMIUM") } ?: "FREE",
            logoUrl = prefs[Keys.LOGO_URL].orEmpty(),
            whatsappNumber = prefs[Keys.WHATSAPP_NUMBER].orEmpty()
        )
    }

    val subscriptionPaymentConfigFlow: Flow<SubscriptionPaymentConfig> = context.sessionDataStore.data.map { prefs ->
        val ratePerDay = prefs[Keys.RATE_PER_DAY_NGN] ?: 0.0
        val unit = RateTimeUnit.fromRaw(prefs[Keys.RATE_TIME_UNIT])
        val unitCustomDays = (prefs[Keys.RATE_TIME_CUSTOM_DAYS] ?: 1).coerceIn(1, 3650)
        val amount = prefs[Keys.RATE_TIME_AMOUNT_NGN] ?: if (ratePerDay > 0.0) ratePerDay * unit.unitDays(unitCustomDays) else 0.0
        SubscriptionPaymentConfig(
            ownerContactPhone = prefs[Keys.OWNER_CONTACT_PHONE].orEmpty(),
            ownerWhatsAppNumber = prefs[Keys.OWNER_WHATSAPP_NUMBER].orEmpty(),
            ownerBankName = prefs[Keys.OWNER_BANK_NAME].orEmpty(),
            ownerAccountNumber = prefs[Keys.OWNER_ACCOUNT_NUMBER].orEmpty(),
            ownerAccountName = prefs[Keys.OWNER_ACCOUNT_NAME].orEmpty(),
            ownerPaymentInstructions = prefs[Keys.OWNER_PAYMENT_INSTRUCTIONS].orEmpty(),
            ratePerDayNgn = ratePerDay,
            ratePerVerticalNgn = prefs[Keys.RATE_PER_VERTICAL_NGN] ?: 0.0,
            ratePerQuoteNgn = prefs[Keys.RATE_PER_QUOTE_NGN] ?: 0.0,
            quotesPerRateUnit = (prefs[Keys.QUOTES_PER_RATE_UNIT] ?: 1).coerceAtLeast(1),
            updatedAtEpoch = prefs[Keys.SETTINGS_UPDATED_AT] ?: 0L,
            rateTimeUnit = unit,
            rateTimeCustomDays = unitCustomDays,
            rateTimeAmountNgn = amount,
            rateQuotePeriod = LimitPeriodType.fromRaw(prefs[Keys.RATE_QUOTE_PERIOD]),
            rateQuoteCustomDays = (prefs[Keys.RATE_QUOTE_CUSTOM_DAYS] ?: 30).coerceIn(1, 3650)
        )
    }

    suspend fun saveSubscriptionPaymentConfig(config: SubscriptionPaymentConfig) {
        val cleanCustomDays = config.rateTimeCustomDays.coerceIn(1, 3650)
        val unitAmount = config.effectiveTimeUnitAmountNgn().coerceAtLeast(0.0)
        val normalizedPerDay = if (unitAmount > 0.0) {
            unitAmount / config.rateTimeUnit.unitDays(cleanCustomDays).toDouble()
        } else {
            config.ratePerDayNgn.coerceAtLeast(0.0)
        }
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.OWNER_CONTACT_PHONE] = config.ownerContactPhone.trim()
            prefs[Keys.OWNER_WHATSAPP_NUMBER] = config.ownerWhatsAppNumber.trim()
            prefs[Keys.OWNER_BANK_NAME] = config.ownerBankName.trim()
            prefs[Keys.OWNER_ACCOUNT_NUMBER] = config.ownerAccountNumber.trim()
            prefs[Keys.OWNER_ACCOUNT_NAME] = config.ownerAccountName.trim()
            prefs[Keys.OWNER_PAYMENT_INSTRUCTIONS] = config.ownerPaymentInstructions.trim()
            prefs[Keys.RATE_PER_DAY_NGN] = normalizedPerDay
            prefs[Keys.RATE_PER_VERTICAL_NGN] = config.ratePerVerticalNgn.coerceAtLeast(0.0)
            prefs[Keys.RATE_PER_QUOTE_NGN] = config.ratePerQuoteNgn.coerceAtLeast(0.0)
            prefs[Keys.QUOTES_PER_RATE_UNIT] = config.quotesPerRateUnit.coerceAtLeast(1)
            prefs[Keys.SETTINGS_UPDATED_AT] = config.updatedAtEpoch
            prefs[Keys.RATE_TIME_UNIT] = config.rateTimeUnit.name
            prefs[Keys.RATE_TIME_CUSTOM_DAYS] = cleanCustomDays
            prefs[Keys.RATE_TIME_AMOUNT_NGN] = unitAmount
            prefs[Keys.RATE_QUOTE_PERIOD] = config.rateQuotePeriod.name
            prefs[Keys.RATE_QUOTE_CUSTOM_DAYS] = config.rateQuoteCustomDays.coerceIn(1, 3650)
        }
    }

    val adminSetupCompletedFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.ADMIN_SETUP_COMPLETED] == true
    }

    suspend fun markAdminSetupCompleted() {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ADMIN_SETUP_COMPLETED] = true
        }
    }

    suspend fun clearAdminSetupCompleted() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.ADMIN_SETUP_COMPLETED)
        }
    }

    suspend fun saveSession(session: UserSession) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.FULL_NAME] = session.fullName
            prefs[Keys.BUSINESS_NAME] = session.businessName
            prefs[Keys.BUSINESS_PHONE] = session.businessPhone
            prefs[Keys.BUSINESS_ADDRESS] = session.businessAddress
            prefs[Keys.ROLE] = session.role
            prefs[Keys.SUB_START] = session.subscriptionStartEpoch
            prefs[Keys.SUB_END] = session.subscriptionEndEpoch
            prefs[Keys.MAX_QUOTES] = session.maxQuotes
            prefs[Keys.QUOTES_USED] = session.quotesUsed
            prefs[Keys.MAX_DEVICES] = session.maxDevices
            prefs[Keys.ACTIVE_DEVICES_COUNT] = session.activeDevicesCount
            prefs[Keys.ALLOWED_VERTICALS] = session.allowedVerticals.joinToString(",").ifBlank { DEFAULT_VERTICALS_CSV }
            prefs[Keys.IS_ACTIVE] = session.isActive
            prefs[Keys.SESSION_TOKEN] = session.sessionToken
            prefs[Keys.AUTH_SOURCE] = session.authSource
            prefs[Keys.LAST_SYNCED] = session.lastSyncedEpoch
            if (session.customPlanPriceNgn != null && session.customPlanPriceNgn >= 0.0) {
                prefs[Keys.HAS_CUSTOM_PLAN_PRICE] = true
                prefs[Keys.CUSTOM_PLAN_PRICE_NGN] = session.customPlanPriceNgn
            } else {
                prefs[Keys.HAS_CUSTOM_PLAN_PRICE] = false
                prefs.remove(Keys.CUSTOM_PLAN_PRICE_NGN)
            }
            prefs[Keys.ADMIN_NOTES] = session.adminNotes
            prefs[Keys.QUOTE_LIMIT_PERIOD] = session.quoteLimitPeriod.name
            prefs[Keys.QUOTE_LIMIT_CUSTOM_DAYS] = session.quoteLimitCustomDays.coerceIn(1, 3650)
            prefs[Keys.QUOTE_WINDOW_START_EPOCH] = session.quoteWindowStartEpoch
            prefs[Keys.ATTENDANT_NAME] = session.attendantName
            prefs[Keys.CONTACT_NUMBERS] = session.contactNumbers
            prefs[Keys.CONTACT_EMAIL] = session.contactEmail
            prefs[Keys.SHOP_NUMBER] = session.shopNumber
            prefs[Keys.STATE] = session.state
            prefs[Keys.LGA] = session.lga
            prefs[Keys.MARKET_OR_PLAZA] = session.marketOrPlaza
            prefs[Keys.PRODUCT_CATEGORIES] = session.productCategories
            if (isValidCoordinates(session.latitude, session.longitude)) {
                prefs[Keys.HAS_LATITUDE] = true
                prefs[Keys.LATITUDE] = session.latitude!!
                prefs[Keys.HAS_LONGITUDE] = true
                prefs[Keys.LONGITUDE] = session.longitude!!
                prefs[Keys.LOCATION_UPDATED_AT] = session.locationUpdatedAtEpoch
            } else {
                prefs[Keys.HAS_LATITUDE] = false
                prefs.remove(Keys.LATITUDE)
                prefs[Keys.HAS_LONGITUDE] = false
                prefs.remove(Keys.LONGITUDE)
                prefs.remove(Keys.LOCATION_UPDATED_AT)
            }
            prefs[Keys.PLAN_TIER] = session.planTier.trim().uppercase().takeIf { it in setOf("FREE", "PAID", "PREMIUM") } ?: "FREE"
            prefs[Keys.LOGO_URL] = session.logoUrl.trim()
            prefs[Keys.WHATSAPP_NUMBER] = session.whatsappNumber.trim()
            prefs[Keys.ADMIN_SETUP_COMPLETED] = true
            prefs.remove(Keys.FORCED_LOGOUT_REASON)
        }
    }

    val rememberedAccountsFlow: Flow<List<RememberedAccountHint>> = context.sessionDataStore.data.map { prefs ->
        decodeRememberedAccountHints(prefs[Keys.REMEMBERED_ACCOUNTS_JSON])
    }

    suspend fun saveRememberedAccount(hint: RememberedAccountHint) {
        context.sessionDataStore.edit { prefs ->
            val current = decodeRememberedAccountHints(prefs[Keys.REMEMBERED_ACCOUNTS_JSON])
            val updated = upsertRememberedAccountHint(current, hint)
            prefs[Keys.REMEMBERED_ACCOUNTS_JSON] = encodeRememberedAccountHints(updated)
        }
    }

    suspend fun removeRememberedAccount(userId: String) {
        if (userId.isBlank()) return
        context.sessionDataStore.edit { prefs ->
            val current = decodeRememberedAccountHints(prefs[Keys.REMEMBERED_ACCOUNTS_JSON])
            val filtered = current.filterNot { it.userId == userId }
            prefs[Keys.REMEMBERED_ACCOUNTS_JSON] = encodeRememberedAccountHints(filtered)
        }
    }

    suspend fun saveCachedSupabaseAuth(userId: String, sessionToken: String, authSource: String) {
        if (userId.isBlank() || sessionToken.isBlank()) return
        context.sessionDataStore.edit { prefs ->
            prefs[cachedTokenKey(userId)] = sessionToken
            prefs[cachedAuthSourceKey(userId)] = authSource.ifBlank { "SUPABASE" }
        }
    }

    suspend fun getCachedSupabaseAuth(userId: String): Pair<String, String>? {
        if (userId.isBlank()) return null
        val prefs = context.sessionDataStore.data.first()
        val token = prefs[cachedTokenKey(userId)].orEmpty()
        val source = prefs[cachedAuthSourceKey(userId)].orEmpty()
        return if (token.isNotBlank() && source.isNotBlank()) source to token else null
    }

    suspend fun clearCachedSupabaseAuth(userId: String) {
        if (userId.isBlank()) return
        context.sessionDataStore.edit { prefs ->
            prefs.remove(cachedTokenKey(userId))
            prefs.remove(cachedAuthSourceKey(userId))
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.FULL_NAME)
            prefs.remove(Keys.BUSINESS_NAME)
            prefs.remove(Keys.BUSINESS_PHONE)
            prefs.remove(Keys.BUSINESS_ADDRESS)
            prefs.remove(Keys.ROLE)
            prefs.remove(Keys.SUB_START)
            prefs.remove(Keys.SUB_END)
            prefs.remove(Keys.MAX_QUOTES)
            prefs.remove(Keys.QUOTES_USED)
            prefs.remove(Keys.MAX_DEVICES)
            prefs.remove(Keys.ACTIVE_DEVICES_COUNT)
            prefs.remove(Keys.ALLOWED_VERTICALS)
            prefs.remove(Keys.IS_ACTIVE)
            prefs.remove(Keys.SESSION_TOKEN)
            prefs.remove(Keys.AUTH_SOURCE)
            prefs.remove(Keys.LAST_SYNCED)
            prefs.remove(Keys.CUSTOM_PLAN_PRICE_NGN)
            prefs.remove(Keys.HAS_CUSTOM_PLAN_PRICE)
            prefs.remove(Keys.ADMIN_NOTES)
            prefs.remove(Keys.QUOTE_LIMIT_PERIOD)
            prefs.remove(Keys.QUOTE_LIMIT_CUSTOM_DAYS)
            prefs.remove(Keys.QUOTE_WINDOW_START_EPOCH)
            prefs.remove(Keys.ATTENDANT_NAME)
            prefs.remove(Keys.CONTACT_NUMBERS)
            prefs.remove(Keys.CONTACT_EMAIL)
            prefs.remove(Keys.SHOP_NUMBER)
            prefs.remove(Keys.STATE)
            prefs.remove(Keys.LGA)
            prefs.remove(Keys.MARKET_OR_PLAZA)
            prefs.remove(Keys.PRODUCT_CATEGORIES)
            prefs.remove(Keys.HAS_LATITUDE)
            prefs.remove(Keys.LATITUDE)
            prefs.remove(Keys.HAS_LONGITUDE)
            prefs.remove(Keys.LONGITUDE)
            prefs.remove(Keys.LOCATION_UPDATED_AT)
            prefs.remove(Keys.PLAN_TIER)
            prefs.remove(Keys.LOGO_URL)
            prefs.remove(Keys.WHATSAPP_NUMBER)
        }
    }
}
