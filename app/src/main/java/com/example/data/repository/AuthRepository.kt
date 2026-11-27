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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
    val isActive: Boolean
) {
    val isAdmin: Boolean get() = role.equals("ADMIN", ignoreCase = true)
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
        if (cleanEmail.isBlank() || password.length < 6 || fullName.isBlank() || businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("Provide valid email, name, business name, and password (min 6 chars)."))
        }

        val api = SupabaseClient.api
        if (api != null) {
            try {
                val resp = api.bootstrapFirstAdmin(
                    BootstrapAdminRpcRequest(
                        email = cleanEmail,
                        password = password,
                        fullName = fullName.trim(),
                        businessName = businessName.trim(),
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
                val errMsg = resp.errorBody()?.string()?.take(200) ?: "Admin bootstrap failed (${resp.code()})"
                return Result.failure(IllegalStateException(errMsg))
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network unavailable to register Supabase admin: ${e.message}"))
            }
        }

        // Local Offline Admin Setup when Supabase is not yet configured
        if (dao.countLocalAdmins() > 0) {
            return Result.failure(IllegalStateException("An admin account is already configured."))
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
            businessName = businessName.trim(),
            businessPhone = businessPhone.trim(),
            businessAddress = businessAddress.trim(),
            role = "ADMIN",
            subscriptionStartEpoch = now,
            subscriptionEndEpoch = tenYears,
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
                    return Result.failure(IllegalArgumentException("Invalid email or password, or account disabled."))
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
                    else "Account not found. Check your email or ask your Admin to create your account."
                )
            )

        if (!verifyPassword(password, cached.passwordHash, cached.passwordSalt)) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        if (!cached.isActive) {
            return Result.failure(IllegalStateException("Your account has been deactivated by the Admin."))
        }
        val session = cached.toSession(
            authSource = if (api != null) "SUPABASE" else "LOCAL_OFFLINE",
            token = UUID.randomUUID().toString()
        )
        sessionPrefs.saveSession(session)
        return Result.success(session)
    }

    suspend fun refreshCurrentSession(): Result<UserSession> {
        val current = sessionPrefs.sessionFlow.first()
            ?: return Result.failure(IllegalStateException("No active session"))
        val api = SupabaseClient.api ?: return Result.success(current)
        if (current.sessionToken.isBlank()) return Result.success(current)

        return try {
            val resp = api.refreshMyProfile(RefreshProfileRpcRequest(current.userId, current.sessionToken))
            val dto = resp.body()?.firstOrNull()
            if (resp.isSuccessful && dto != null) {
                val updated = dto.toSession("SUPABASE").copy(sessionToken = current.sessionToken)
                sessionPrefs.saveSession(updated)
                Result.success(updated)
            } else {
                Result.success(current)
            }
        } catch (_: Exception) {
            // Offline-first: keep working seamlessly using cached session
            Result.success(current)
        }
    }

    suspend fun logout() {
        sessionPrefs.clearSession()
    }

    // --- Admin User & Subscription Management ---
    suspend fun listManagedUsers(currentSession: UserSession): Result<List<ManagedUserAccount>> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Admin privileges required."))
        }
        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE") {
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
        subscriptionEndEpoch: Long
    ): Result<ManagedUserAccount> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only Admins can create users."))
        }
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.isBlank() || password.length < 6 || fullName.isBlank() || businessName.isBlank()) {
            return Result.failure(IllegalArgumentException("All required user & business fields and password (min 6 chars) must be provided."))
        }

        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE") {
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
                        role = role.uppercase(Locale.US),
                        subscriptionEndIso = formatIsoUtc(subscriptionEndEpoch)
                    )
                )
                val created = resp.body()?.firstOrNull()
                if (resp.isSuccessful && created != null) {
                    val sessionSnap = created.toSession("SUPABASE")
                    cacheLocalPasswordAccount(sessionSnap, password)
                    return Result.success(created.toManagedAccount())
                }
                val err = resp.errorBody()?.string()?.take(200) ?: "Failed to create user (${resp.code()})"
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
            role = role.uppercase(Locale.US),
            subscriptionStartEpoch = now,
            subscriptionEndEpoch = subscriptionEndEpoch,
            isActive = true
        )
        dao.upsertLocalAccount(entity)
        return Result.success(entity.toManagedAccount())
    }

    suspend fun updateUserSubscription(
        currentSession: UserSession,
        targetUserId: String,
        newSubscriptionEndEpoch: Long,
        isActive: Boolean
    ): Result<Unit> {
        if (!currentSession.isAdmin) {
            return Result.failure(SecurityException("Only Admins can update subscriptions."))
        }
        val api = SupabaseClient.api
        if (api != null && currentSession.authSource == "SUPABASE") {
            try {
                val resp = api.adminUpdateSubscription(
                    AdminUpdateSubscriptionRpcRequest(
                        adminId = currentSession.userId,
                        sessionToken = currentSession.sessionToken,
                        targetUserId = targetUserId,
                        subscriptionEndIso = formatIsoUtc(newSubscriptionEndEpoch),
                        isActive = isActive
                    )
                )
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Supabase update failed (${resp.code()})"))
                }
            } catch (e: Exception) {
                return Result.failure(IllegalStateException("Network error updating subscription: ${e.message}"))
            }
        }
        dao.updateLocalSubscription(targetUserId, newSubscriptionEndEpoch, isActive)
        return Result.success(Unit)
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
                isActive = session.isActive
            )
        )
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
