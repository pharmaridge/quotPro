package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.TradeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "quoteridge_session")

const val DEFAULT_VERTICALS_CSV = "ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR"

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
    QUOTA_REACHED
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
    val allowedVerticals: List<String> = TradeType.entries.map { it.name },
    val isActive: Boolean,
    val sessionToken: String,
    val authSource: String, // "SUPABASE" or "LOCAL_OFFLINE"
    val lastSyncedEpoch: Long
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
    val isSiteEngineer: Boolean get() = role.equals("SITE_ENGINEER", ignoreCase = true)

    fun roleDisplayLabel(): String = when {
        isAdmin -> "App Owner (Admin)"
        isSiteEngineer -> "Site Engineer"
        else -> "Artisan"
    }

    fun enabledTrades(): List<TradeType> {
        if (isAdmin) return TradeType.entries
        val set = allowedVerticals.map { it.uppercase() }.toSet()
        val matched = TradeType.entries.filter { it.name in set }
        return matched.ifEmpty { TradeType.entries }
    }

    fun supportsTrade(trade: TradeType): Boolean = trade in enabledTrades()

    fun blockReason(nowEpoch: Long = System.currentTimeMillis()): SubscriptionBlockReason {
        if (!isActive) return SubscriptionBlockReason.SUSPENDED
        if (isAdmin) return SubscriptionBlockReason.NONE
        if (subscriptionEndEpoch <= nowEpoch) return SubscriptionBlockReason.DAYS_EXPIRED
        if (maxQuotes == 0 || (maxQuotes > 0 && quotesUsed >= maxQuotes)) {
            return SubscriptionBlockReason.QUOTA_REACHED
        }
        return SubscriptionBlockReason.NONE
    }

    fun isSubscriptionValid(nowEpoch: Long = System.currentTimeMillis()): Boolean =
        blockReason(nowEpoch) == SubscriptionBlockReason.NONE

    fun remainingQuotes(): Int =
        if (isAdmin || maxQuotes < 0) Int.MAX_VALUE else (maxQuotes - quotesUsed).coerceAtLeast(0)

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
        val ALLOWED_VERTICALS = stringPreferencesKey("allowed_verticals")
        val IS_ACTIVE = booleanPreferencesKey("is_active")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val AUTH_SOURCE = stringPreferencesKey("auth_source")
        val LAST_SYNCED = longPreferencesKey("last_synced")
        val ADMIN_SETUP_COMPLETED = booleanPreferencesKey("admin_setup_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themeModeFlow: Flow<AppThemeMode> = context.sessionDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        AppThemeMode.entries.find { it.name == raw } ?: AppThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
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
            allowedVerticals = parseAllowedVerticalsCsv(prefs[Keys.ALLOWED_VERTICALS]),
            isActive = prefs[Keys.IS_ACTIVE] ?: true,
            sessionToken = prefs[Keys.SESSION_TOKEN].orEmpty(),
            authSource = prefs[Keys.AUTH_SOURCE] ?: "LOCAL_OFFLINE",
            lastSyncedEpoch = prefs[Keys.LAST_SYNCED] ?: 0L
        )
    }

    val adminSetupCompletedFlow: Flow<Boolean> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.ADMIN_SETUP_COMPLETED] == true
    }

    suspend fun markAdminSetupCompleted() {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ADMIN_SETUP_COMPLETED] = true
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
            prefs[Keys.ALLOWED_VERTICALS] = session.allowedVerticals.joinToString(",").ifBlank { DEFAULT_VERTICALS_CSV }
            prefs[Keys.IS_ACTIVE] = session.isActive
            prefs[Keys.SESSION_TOKEN] = session.sessionToken
            prefs[Keys.AUTH_SOURCE] = session.authSource
            prefs[Keys.LAST_SYNCED] = session.lastSyncedEpoch
            prefs[Keys.ADMIN_SETUP_COMPLETED] = true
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
            prefs.remove(Keys.ALLOWED_VERTICALS)
            prefs.remove(Keys.IS_ACTIVE)
            prefs.remove(Keys.SESSION_TOKEN)
            prefs.remove(Keys.AUTH_SOURCE)
            prefs.remove(Keys.LAST_SYNCED)
        }
    }
}
