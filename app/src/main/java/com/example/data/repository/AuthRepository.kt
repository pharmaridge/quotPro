package com.example.data.repository

import android.util.Base64
import com.example.data.local.DEFAULT_VERTICALS_CSV
import com.example.data.local.LocalAccountEntity
import com.example.data.local.QuotationDao
import com.example.data.local.SessionPreferences
import com.example.data.local.UserSession
import com.example.data.local.parseAllowedVerticalsCsv
import com.example.domain.model.TradeType
import com.example.data.remote.AdminCreateUserRpcRequest
import com.example.data.remote.AdminListUsersRpcRequest
import com.example.data.remote.AdminResetPasswordRpcRequest
import com.example.data.remote.AdminUpdateSubscriptionRpcRequest
import com.example.data.remote.BootstrapAdminRpcRequest
import com.example.data.remote.IncrementQuoteUsageRpcRequest
import com.example.data.remote.LoginRpcRequest
import com.example.data.remote.RefreshProfileRpcRequest
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseUserDto
import com.example.data.remote.UpdateBrandingRpcRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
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
    ENGINEERS("Engineers")
}

data class AdminDashboardStats(
    val totalRegistered: Int = 0,
    val activeCount: Int = 0,
    val expiringOrExpiredCount: Int = 0,
    val suspendedCount: Int = 0,
    val artisanCount: Int = 0,
    val engineerCount: Int = 0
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
    val allowedVerticals: List<String> = TradeType.entries.map { it.name },
    val isActive: Boolean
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

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = !isAdmin && subscriptionEndEpoch <= now

    fun isQuotaExhausted(): Boolean =
        !isAdmin && (maxQuotes == 0 || (maxQuotes > 0 && quotesUsed >= maxQuotes))

    fun remainingQuotes(): Int =
        if (isAdmin || maxQuotes < 0) Int.MAX_VALUE else (maxQuotes - quotesUsed).coerceAtLeast(0)

    fun daysRemaining(now: Long = System.currentTimeMillis()): Long {
        if (isAdmin) return Long.MAX_VALUE
        val diff = subscriptionEndEpoch - now
        return if (diff <= 0L) 0L else (diff / (1000L * 60L * 60L * 24L)) + 1L
    }

    fun status(now: Long = System.currentTimeMillis()): AdminAccountStatus = when {
        isAdmin -> AdminAccountStatus.OWNER
        !isActive -> AdminAccountStatus.SUSPENDED
        isExpired(now) -> AdminAccountStatus.EXPIRED
        isQuotaExhausted() -> AdminAccountStatus.QUOTA_REACHED
        daysRemaining(now) <= 7L -> AdminAccountStatus.EXPIRING_SOON
        else -> AdminAccountStatus.ACTIVE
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

    registered.forEach { user ->
        if (user.isSiteEngineer) engineers++ else artisans++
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
        engineerCount = engineers
    )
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
                AdminAccountFilter.ARTISANS -> !user.isSiteEngineer
                AdminAccountFilter.ENGINEERS -> user.isSiteEngineer
            }
        }
        .filter { user ->
            q.isEmpty() ||
                user.fullName.contains(q, ignoreCase = true) ||
                user.businessName.contains(q, ignoreCase = true) ||
                user.email.contains(q, ignoreCase = true) ||
                user.businessPhone.contains(q, ignoreCase = true)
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

class AuthRepository(
    private val dao: QuotationDao,
    private val sessionPrefs: SessionPreferences
) {
    val sessionFlow: Flow<UserSession?> = sessionPrefs.sessionFlow

    fun isSupabaseConfigured(): Boolean = SupabaseClient.isConfigured()

    data class FirstRunCheckResult(
        val needsSetup: Boolean,
        val schemaMissing: Boolean = false
    )

    suspend fun needsFirstRunAdminSetup(): Boolean = checkFirstRunSetup().needsSetup

    suspend fun checkFirstRunSetup(): FirstRunCheckResult {
        if (sessionPrefs.adminSetupCompletedFlow.first()) {
            return FirstRunCheckResult(needsSetup = false, schemaMissing = false)
        }
        if (dao.countLocalAdmins() > 0 || dao.countLocalAccounts() > 0) {
            sessionPrefs.markAdminSetupCompleted()
            return FirstRunCheckResult(needsSetup = false, schemaMissing = false)
        }
        val api = SupabaseClient.api
        if (api != null) {
            try {
                val resp = api.hasAnyAdmin()
                if (resp.isSuccessful && resp.body() != null) {
                    val hasAdmin = resp.body() == true
                    if (hasAdmin) {
                        sessionPrefs.markAdminSetupCompleted()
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
        businessAddress: String
    ): Result<UserSession> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val ownerOrg = businessName.trim().ifBlank { "Quote Ridge Administration" }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || password.length < 6 || fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide a valid email, owner name, and password (min 6 chars)."))
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val primaryResp = api.bootstrapFirstAdmin(
                    BootstrapAdminRpcRequest(
                        email = cleanEmail,
                        password = password,
                        fullName = fullName.trim(),
                        businessName = ownerOrg,
                        businessPhone = businessPhone.trim(),
                        businessAddress = businessAddress.trim()
                    )
                )
                val primaryUser = primaryResp.body()?.firstOrNull()
                if (primaryResp.isSuccessful && primaryUser != null) {
                    val session = primaryUser.toSession("SUPABASE")
                    cacheLocalPasswordAccount(session, password)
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
            isActive = true
        )
        dao.upsertLocalAccount(local)
        val session = local.toSession("LOCAL_OFFLINE", UUID.randomUUID().toString())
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
                val resp = api.loginUser(LoginRpcRequest(cleanEmail, password))
                val user = resp.body()?.firstOrNull()
                if (resp.isSuccessful && user != null) {
                    val session = user.toSession("SUPABASE")
                    cacheLocalPasswordAccount(session, password)
                    sessionPrefs.saveSession(session)
                    sessionPrefs.markAdminSetupCompleted()
                    return Result.success(session)
                } else if (resp.code() in 400..499) {
                    val rawErr = resp.errorBody()?.string()
                    if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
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
                    else "Account not found. Check your email or ask the Quote Ridge Admin to create your account."
                )
            )

        if (!verifyPassword(password, cached.passwordHash, cached.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        if (!cached.isActive) {
            return Result.failure(IllegalStateException("Your account has been suspended by the Admin."))
        }
        val session = cached.toSession(
            authSource = "LOCAL_OFFLINE",
            token = UUID.randomUUID().toString()
        )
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
                val resp = api.refreshMyProfile(RefreshProfileRpcRequest(current.userId, current.sessionToken))
                val dto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && dto != null) {
                    var latestDto: SupabaseUserDto = dto
                    val serverStart = parseIsoUtc(dto.subscriptionStartIso) ?: 0L
                    val pendingDelta = localCached?.pendingQuotesDelta ?: 0
                    if (pendingDelta > 0 && serverStart <= current.subscriptionStartEpoch) {
                        try {
                            val incResp = api.incrementMyQuoteUsage(
                                IncrementQuoteUsageRpcRequest(
                                    userId = current.userId,
                                    sessionToken = current.sessionToken,
                                    delta = pendingDelta
                                )
                            )
                            incResp.body()?.firstOrNull()?.let { latestDto = it }
                            dao.clearLocalPendingDelta(current.userId)
                        } catch (_: Exception) {
                        }
                    } else if (serverStart > current.subscriptionStartEpoch) {
                        dao.clearLocalPendingDelta(current.userId)
                    }

                    val updated = latestDto.toSession("SUPABASE").copy(sessionToken = current.sessionToken)
                    syncCachedAccountMetadata(updated, pendingQuotesDelta = 0)
                    sessionPrefs.saveSession(updated)
                    return Result.success(updated)
                } else if (resp.isSuccessful && dto == null) {
                    return Result.failure(IllegalStateException("Session token expired. Please sign out and sign in again."))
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

    suspend fun syncAfterLocalQuoteCreated(): Result<UserSession> {
        val current = sessionPrefs.sessionFlow.first()
            ?: return Result.failure(IllegalStateException("No active session"))
        val cached = dao.getLocalAccountById(current.userId)
        val immediateQuotesUsed = cached?.quotesUsed ?: (current.quotesUsed + 1)
        val immediateSession = current.copy(quotesUsed = immediateQuotesUsed)
        sessionPrefs.saveSession(immediateSession)

        val api = SupabaseClient.api
        if (api != null && current.authSource == "SUPABASE" && current.sessionToken.isNotBlank() && !current.isAdmin) {
            val pending = (cached?.pendingQuotesDelta ?: 1).coerceAtLeast(1)
            try {
                val resp = api.incrementMyQuoteUsage(
                    IncrementQuoteUsageRpcRequest(
                        userId = current.userId,
                        sessionToken = current.sessionToken,
                        delta = pending
                    )
                )
                val dto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && dto != null) {
                    val synced = dto.toSession("SUPABASE").copy(sessionToken = current.sessionToken)
                    syncCachedAccountMetadata(synced, pendingQuotesDelta = 0)
                    sessionPrefs.saveSession(synced)
                    return Result.success(synced)
                } else if (resp.code() in 400..499) {
                    return refreshCurrentSession()
                }
            } catch (_: Exception) {
                // Offline: local counter + pending delta stay queued until next sync
            }
        }
        return Result.success(sessionPrefs.sessionFlow.first() ?: immediateSession)
    }

    suspend fun updateMyBranding(
        currentSession: UserSession,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String
    ): Result<UserSession> {
        val cleanName = fullName.trim()
        val cleanBiz = businessName.trim()
        if (cleanName.isBlank() || cleanBiz.isBlank()) {
            return Result.failure(IllegalArgumentException("Full Name and Business Name are required for PDF branding."))
        }

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                val resp = api.updateMyBranding(
                    UpdateBrandingRpcRequest(
                        userId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        fullName = cleanName,
                        businessName = cleanBiz,
                        businessPhone = businessPhone.trim(),
                        businessAddress = businessAddress.trim()
                    )
                )
                val dto = resp.body()?.firstOrNull()
                if (resp.isSuccessful && dto != null) {
                    val updated = dto.toSession("SUPABASE").copy(sessionToken = currentSession.sessionToken)
                    syncCachedAccountMetadata(updated)
                    sessionPrefs.saveSession(updated)
                    return Result.success(updated)
                }
                val rawErr = resp.errorBody()?.string()
                if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                    return Result.failure(
                        IllegalStateException("Supabase RPC update_my_branding not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                    )
                }
                val errMsg = parseSupabaseError(rawErr) ?: "Branding update failed (${resp.code()})"
                return Result.failure(IllegalStateException(errMsg))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error updating branding: ${e.message}"))
            }
        }

        dao.updateLocalBranding(
            userId = currentSession.userId,
            fullName = cleanName,
            businessName = cleanBiz,
            businessPhone = businessPhone.trim(),
            businessAddress = businessAddress.trim()
        )
        val updated = currentSession.copy(
            fullName = cleanName,
            businessName = cleanBiz,
            businessPhone = businessPhone.trim(),
            businessAddress = businessAddress.trim(),
            lastSyncedEpoch = System.currentTimeMillis()
        )
        sessionPrefs.saveSession(updated)
        return Result.success(updated)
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
        allowedVerticals: List<TradeType> = TradeType.entries
    ): Result<ManagedUserAccount> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can create accounts."))
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || !cleanEmail.contains("@") || password.length < 6 || fullName.isBlank() || businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide full name, personal business name (for PDFs), valid email, and password (min 6 chars)."))
        }
        val safeRole = if (role.equals("SITE_ENGINEER", ignoreCase = true)) "SITE_ENGINEER" else "ARTISAN"
        val cleanVerticalsCsv = (allowedVerticals.ifEmpty { TradeType.entries }).distinct().joinToString(",") { it.name }

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                val resp = api.adminCreateUser(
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
                        allowedVerticals = cleanVerticalsCsv
                    )
                )
                val created = resp.body()?.firstOrNull()
                if (resp.isSuccessful && created != null) {
                    val sessionSnap = created.toSession("SUPABASE")
                    cacheLocalPasswordAccount(sessionSnap, password)
                    return Result.success(created.toManagedAccount())
                }
                val rawErr = resp.errorBody()?.string()
                if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                    return Result.failure(
                        IllegalStateException("Supabase RPC admin_create_user not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                    )
                }
                val err = parseSupabaseError(rawErr) ?: "Failed to create user (${resp.code()})"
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
            allowedVerticals = cleanVerticalsCsv,
            isActive = true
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
        resetQuotesUsed: Boolean = false
    ): Result<Unit> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can update subscriptions."))
        }
        val cleanVerticalsCsv = (allowedVerticals.ifEmpty { TradeType.entries }).distinct().joinToString(",") { it.name }
        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE" && currentSession.sessionToken.isNotBlank()) {
            try {
                val resp = api.adminUpdateSubscription(
                    AdminUpdateSubscriptionRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        targetUserId = targetUserId,
                        subscriptionEndIso = formatIsoUtc(newSubscriptionEndEpoch),
                        maxQuotes = maxQuotes,
                        isActive = isActive,
                        allowedVerticals = cleanVerticalsCsv,
                        resetQuotesUsed = resetQuotesUsed
                    )
                )
                if (!resp.isSuccessful) {
                    val rawErr = resp.errorBody()?.string()
                    if (isSchemaCacheFunctionMissing(resp.code(), rawErr)) {
                        return Result.failure(
                            IllegalStateException("Supabase RPC admin_update_subscription not found. Run supabase/schema.sql in your Supabase SQL Editor.")
                        )
                    }
                    val err = parseSupabaseError(rawErr) ?: "Supabase update failed (${resp.code()})"
                    return Result.failure(IllegalStateException(err))
                }
                if (resp.body().isNullOrEmpty()) {
                    return Result.failure(IllegalStateException("Account not found or cannot modify Owner Admin account."))
                }
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error updating subscription: ${e.message}"))
            }
        }
        dao.updateLocalSubscription(
            userId = targetUserId,
            newEndEpoch = newSubscriptionEndEpoch,
            maxQuotes = maxQuotes,
            isActive = isActive,
            allowedVerticals = cleanVerticalsCsv,
            newStartEpoch = System.currentTimeMillis(),
            resetQuotesUsed = resetQuotesUsed
        )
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
            return Result.failure(IllegalArgumentException("Select a valid Artisan or Site Engineer account."))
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
        return Result.success(Unit)
    }

    private suspend fun syncCachedAccountMetadata(
        session: UserSession,
        pendingQuotesDelta: Int? = null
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
                allowedVerticals = session.allowedVerticals.joinToString(",").ifBlank { DEFAULT_VERTICALS_CSV },
                isActive = session.isActive
            )
        )
    }

    private suspend fun cacheLocalPasswordAccount(session: UserSession, rawPassword: String) {
        val (hash, salt) = hashPassword(rawPassword)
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
                pendingQuotesDelta = 0,
                allowedVerticals = session.allowedVerticals.joinToString(",").ifBlank { DEFAULT_VERTICALS_CSV },
                isActive = session.isActive
            )
        )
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
        return UserSession(
            userId = id,
            email = email,
            fullName = fullName,
            businessName = businessName,
            businessPhone = businessPhone.orEmpty(),
            businessAddress = businessAddress.orEmpty(),
            role = role,
            subscriptionStartEpoch = parseIsoUtc(subscriptionStartIso) ?: now,
            subscriptionEndEpoch = parseIsoUtc(subscriptionEndIso) ?: now,
            maxQuotes = maxQuotes,
            quotesUsed = quotesUsed,
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive,
            sessionToken = sessionToken.orEmpty(),
            authSource = authSource,
            lastSyncedEpoch = now
        )
    }

    private fun SupabaseUserDto.toManagedAccount(): ManagedUserAccount {
        val now = System.currentTimeMillis()
        return ManagedUserAccount(
            id = id,
            email = email,
            fullName = fullName,
            businessName = businessName,
            businessPhone = businessPhone.orEmpty(),
            businessAddress = businessAddress.orEmpty(),
            role = role,
            subscriptionStartEpoch = parseIsoUtc(subscriptionStartIso) ?: now,
            subscriptionEndEpoch = parseIsoUtc(subscriptionEndIso) ?: now,
            maxQuotes = maxQuotes,
            quotesUsed = quotesUsed,
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive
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
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive,
            sessionToken = token,
            authSource = authSource,
            lastSyncedEpoch = System.currentTimeMillis()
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
            allowedVerticals = parseAllowedVerticalsCsv(allowedVerticals),
            isActive = isActive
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
