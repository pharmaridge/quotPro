package com.example.data.repository

import android.util.Base64
import com.example.data.local.LocalAccountEntity
import com.example.data.local.QuotationDao
import com.example.data.local.SessionPreferences
import com.example.data.local.UserSession
import com.example.data.remote.AdminCreateUserRpcRequest
import com.example.data.remote.AdminListUsersRpcRequest
import com.example.data.remote.AdminUpdateSubscriptionRpcRequest
import com.example.data.remote.BootstrapAdminRpcRequest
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
    val isActive: Boolean
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
    val isSiteEngineer: Boolean get() = role.equals("SITE_ENGINEER", ignoreCase = true)

    fun roleDisplayLabel(): String = when {
        isAdmin -> "App Owner (Admin)"
        isSiteEngineer -> "Site Engineer"
        else -> "Artisan"
    }

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = !isAdmin && subscriptionEndEpoch <= now
}

class AuthRepository(
    private val dao: QuotationDao,
    private val sessionPrefs: SessionPreferences
) {
    val sessionFlow: Flow<UserSession?> = sessionPrefs.sessionFlow

    fun isSupabaseConfigured(): Boolean = SupabaseClient.isConfigured()

    suspend fun needsFirstRunAdminSetup(): Boolean {
        val api = SupabaseClient.api
        if (api != null) {
            try {
                val resp = api.hasAnyAdmin()
                if (resp.isSuccessful && resp.body() != null) {
                    return resp.body() == false
                }
            } catch (_: Exception) {
                // Offline fallback check below
            }
        }
        return dao.countLocalAdmins() == 0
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
        if (cleanEmail.isBlank() || password.length < 6 || fullName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide valid email, owner name, and password (min 6 chars)."))
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val resp = api.bootstrapFirstAdmin(
                    BootstrapAdminRpcRequest(
                        email = cleanEmail,
                        password = password,
                        fullName = fullName.trim(),
                        businessName = ownerOrg,
                        businessPhone = businessPhone.trim(),
                        businessAddress = businessAddress.trim()
                    )
                )
                val user = resp.body()?.firstOrNull()
                if (resp.isSuccessful && user != null) {
                    val session = user.toSession("SUPABASE")
                    cacheLocalPasswordAccount(session, password)
                    sessionPrefs.saveSession(session)
                    return Result.success(session)
                }
                val errMsg = parseSupabaseError(resp.errorBody()?.string()) ?: "Admin bootstrap failed (${resp.code()})"
                return Result.failure(IllegalStateException(errMsg))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network unavailable to register Supabase owner admin: ${e.message}"))
            }
        }

        if (dao.countLocalAdmins() > 0) {
            return Result.failure(IllegalStateException("An App Owner (Admin) account is already configured."))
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
            isActive = true
        )
        dao.upsertLocalAccount(local)
        val session = local.toSession("LOCAL_OFFLINE", UUID.randomUUID().toString())
        sessionPrefs.saveSession(session)
        return Result.success(session)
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
                    return Result.success(session)
                } else if (resp.code() in 400..499) {
                    val serverMsg = parseSupabaseError(resp.errorBody()?.string())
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
        val api = SupabaseClient.api ?: return Result.success(current)
        if (current.authSource != "SUPABASE" || current.sessionToken.isBlank()) {
            return Result.success(current)
        }

        return try {
            val resp = api.refreshMyProfile(RefreshProfileRpcRequest(current.userId, current.sessionToken))
            val dto = resp.body()?.firstOrNull()
            if (resp.isSuccessful && dto != null) {
                val updated = dto.toSession("SUPABASE").copy(sessionToken = current.sessionToken)
                syncCachedAccountMetadata(updated)
                sessionPrefs.saveSession(updated)
                Result.success(updated)
            } else {
                Result.success(current)
            }
        } catch (_: Exception) {
            Result.success(current)
        }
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
                val errMsg = parseSupabaseError(resp.errorBody()?.string()) ?: "Branding update failed (${resp.code()})"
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
                    return Result.success(users.map { it.toManagedAccount() })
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
        maxQuotes: Int
    ): Result<ManagedUserAccount> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can create accounts."))
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || password.length < 6 || fullName.isBlank() || businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide full name, personal business name (for PDFs), email, and password (min 6 chars)."))
        }
        val safeRole = if (role.equals("SITE_ENGINEER", ignoreCase = true)) "SITE_ENGINEER" else "ARTISAN"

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
                        maxQuotes = maxQuotes
                    )
                )
                val created = resp.body()?.firstOrNull()
                if (resp.isSuccessful && created != null) {
                    val sessionSnap = created.toSession("SUPABASE")
                    cacheLocalPasswordAccount(sessionSnap, password)
                    return Result.success(created.toManagedAccount())
                }
                val err = parseSupabaseError(resp.errorBody()?.string()) ?: "Failed to create user (${resp.code()})"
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
        isActive: Boolean
    ): Result<Unit> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only the App Owner (Admin) can update subscriptions."))
        }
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
                        isActive = isActive
                    )
                )
                if (!resp.isSuccessful) {
                    val err = parseSupabaseError(resp.errorBody()?.string()) ?: "Supabase update failed (${resp.code()})"
                    return Result.failure(IllegalStateException(err))
                }
                if (resp.body().isNullOrEmpty()) {
                    return Result.failure(IllegalStateException("Account not found or cannot modify Owner Admin account."))
                }
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error updating subscription: ${e.message}"))
            }
        }
        dao.updateLocalSubscription(targetUserId, newSubscriptionEndEpoch, maxQuotes, isActive)
        return Result.success(Unit)
    }

    private suspend fun syncCachedAccountMetadata(session: UserSession) {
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
