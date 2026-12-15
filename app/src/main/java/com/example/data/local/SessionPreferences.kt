// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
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

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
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
    fun roleDisplayLabel(): String = when {
        role.equals("ADMIN", ignoreCase = true) -> "App Owner"
        role.equals("SITE_ENGINEER", ignoreCase = true) -> "Engineer"
        else -> "Artisan"
    }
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
    val updatedAtEpoch: Long = 0L
) {
    fun hasContactInfo(): Boolean =
        ownerContactPhone.isNotBlank() || ownerWhatsAppNumber.isNotBlank()

    fun hasBankInfo(): Boolean =
        ownerBankName.isNotBlank() || ownerAccountNumber.isNotBlank() || ownerAccountName.isNotBlank()

    fun hasRatesConfigured(): Boolean =
        ratePerDayNgn > 0.0 || ratePerVerticalNgn > 0.0 || ratePerQuoteNgn > 0.0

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
    val role: String, // "ADMIN", "ARTISAN", or "SITE_ENGINEER"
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
    val adminNotes: String = ""
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
    val isSiteEngineer: Boolean get() = role.equals("SITE_ENGINEER", ignoreCase = true)

    fun roleDisplayLabel(): String = when {
        isAdmin -> "App Owner (Admin)"
        isSiteEngineer -> "Engineer"
        else -> "Artisan"
    }

    fun enabledTrades(): List<TradeType> {
        if (isAdmin) return TradeType.entries
        val set = allowedVerticals.map { it.uppercase() }.toSet()
        val matched = TradeType.entries.filter { it.name in set }
        return matched.ifEmpty { TradeType.entries }
    }

    fun supportsTrade(trade: TradeType): Boolean = trade in enabledTrades()

    fun blockReason(
        nowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): SubscriptionBlockReason {
        if (!isActive) return SubscriptionBlockReason.SUSPENDED
        if (isAdmin) return SubscriptionBlockReason.NONE
        if (clockTampered) return SubscriptionBlockReason.CLOCK_TAMPERED
        if (subscriptionEndEpoch <= nowEpoch) return SubscriptionBlockReason.DAYS_EXPIRED
        if (maxQuotes == 0 || (maxQuotes > 0 && quotesUsed >= maxQuotes)) {
            return SubscriptionBlockReason.QUOTA_REACHED
        }
        return SubscriptionBlockReason.NONE
    }

    fun isSubscriptionValid(
        nowEpoch: Long = System.currentTimeMillis(),
        clockTampered: Boolean = false
    ): Boolean = blockReason(nowEpoch, clockTampered) == SubscriptionBlockReason.NONE

    fun remainingQuotes(): Int =
        if (isAdmin || maxQuotes < 0) Int.MAX_VALUE else (maxQuotes - quotesUsed).coerceAtLeast(0)

    fun offlineBufferLimit(pendingOfflineCount: Int = 0): Int {
        if (isAdmin || maxQuotes < 0) return Int.MAX_VALUE
        val serverRemainingAtSync = (remainingQuotes() + pendingOfflineCount.coerceAtLeast(0))
            .coerceAtMost(maxQuotes)
        return serverRemainingAtSync / activeDevicesCount.coerceAtLeast(1)
    }

    fun hasRemainingQuoteCapacity(currentQuoteCount: Int = quotesUsed): Boolean {
        if (isAdmin || maxQuotes < 0) return true
        return currentQuoteCount < maxQuotes
    }

    fun daysRemaining(nowEpoch: Long = System.currentTimeMillis()): Long {
        val diff = subscriptionEndEpoch - nowEpoch
        return if (diff <= 0L) 0L else (diff / (1000L * 60L * 60L * 24L)) + 1L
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
            adminNotes = prefs[Keys.ADMIN_NOTES].orEmpty()
        )
    }

    val subscriptionPaymentConfigFlow: Flow<SubscriptionPaymentConfig> = context.sessionDataStore.data.map { prefs ->
        SubscriptionPaymentConfig(
            ownerContactPhone = prefs[Keys.OWNER_CONTACT_PHONE].orEmpty(),
            ownerWhatsAppNumber = prefs[Keys.OWNER_WHATSAPP_NUMBER].orEmpty(),
            ownerBankName = prefs[Keys.OWNER_BANK_NAME].orEmpty(),
            ownerAccountNumber = prefs[Keys.OWNER_ACCOUNT_NUMBER].orEmpty(),
            ownerAccountName = prefs[Keys.OWNER_ACCOUNT_NAME].orEmpty(),
            ownerPaymentInstructions = prefs[Keys.OWNER_PAYMENT_INSTRUCTIONS].orEmpty(),
            ratePerDayNgn = prefs[Keys.RATE_PER_DAY_NGN] ?: 0.0,
            ratePerVerticalNgn = prefs[Keys.RATE_PER_VERTICAL_NGN] ?: 0.0,
            ratePerQuoteNgn = prefs[Keys.RATE_PER_QUOTE_NGN] ?: 0.0,
            quotesPerRateUnit = (prefs[Keys.QUOTES_PER_RATE_UNIT] ?: 1).coerceAtLeast(1),
            updatedAtEpoch = prefs[Keys.SETTINGS_UPDATED_AT] ?: 0L
        )
    }

    suspend fun saveSubscriptionPaymentConfig(config: SubscriptionPaymentConfig) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.OWNER_CONTACT_PHONE] = config.ownerContactPhone.trim()
            prefs[Keys.OWNER_WHATSAPP_NUMBER] = config.ownerWhatsAppNumber.trim()
            prefs[Keys.OWNER_BANK_NAME] = config.ownerBankName.trim()
            prefs[Keys.OWNER_ACCOUNT_NUMBER] = config.ownerAccountNumber.trim()
            prefs[Keys.OWNER_ACCOUNT_NAME] = config.ownerAccountName.trim()
            prefs[Keys.OWNER_PAYMENT_INSTRUCTIONS] = config.ownerPaymentInstructions.trim()
            prefs[Keys.RATE_PER_DAY_NGN] = config.ratePerDayNgn.coerceAtLeast(0.0)
            prefs[Keys.RATE_PER_VERTICAL_NGN] = config.ratePerVerticalNgn.coerceAtLeast(0.0)
            prefs[Keys.RATE_PER_QUOTE_NGN] = config.ratePerQuoteNgn.coerceAtLeast(0.0)
            prefs[Keys.QUOTES_PER_RATE_UNIT] = config.quotesPerRateUnit.coerceAtLeast(1)
            prefs[Keys.SETTINGS_UPDATED_AT] = config.updatedAtEpoch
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
        }
    }
}
