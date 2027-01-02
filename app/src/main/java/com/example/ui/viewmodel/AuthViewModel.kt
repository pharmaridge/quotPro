// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LimitPeriodType
import com.example.data.local.RememberedAccountHint
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.data.repository.AuthRepository
import com.example.data.repository.ManagedUserAccount
import com.example.domain.model.TradeType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isCheckingSetup: Boolean = true,
    val needsFirstRunSetup: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val isSupabaseSchemaMissing: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val forcedLogoutMessage: String? = null,
    val authoritativeNowEpoch: Long = System.currentTimeMillis(),
    val isClockTampered: Boolean = false,
    val managedUsers: List<ManagedUserAccount> = emptyList(),
    val isAdminBusy: Boolean = false,
    val pendingOfflineSyncCount: Int = 0,
    val rememberedAccounts: List<RememberedAccountHint> = emptyList(),
    val paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    val isUpdatingPaymentSettings: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    val sessionState: StateFlow<UserSession?> = authRepository.sessionFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _uiState = MutableStateFlow(
        AuthUiState(isSupabaseConfigured = authRepository.isSupabaseConfigured())
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.forcedLogoutReasonFlow.collect { reason ->
                _uiState.update { it.copy(forcedLogoutMessage = reason) }
            }
        }
        viewModelScope.launch {
            authRepository.rememberedAccountsFlow.collect { hints ->
                _uiState.update { it.copy(rememberedAccounts = hints) }
            }
        }
        viewModelScope.launch {
            authRepository.subscriptionPaymentConfigFlow.collect { config ->
                _uiState.update { it.copy(paymentConfig = config) }
            }
        }
        viewModelScope.launch {
            sessionState
                .flatMapLatest { session ->
                    if (session == null || session.authSource != "SUPABASE") {
                        flowOf(0)
                    } else {
                        authRepository.observePendingOfflineSyncCount(session.userId)
                    }
                }
                .collect { pendingCount ->
                    _uiState.update { it.copy(pendingOfflineSyncCount = pendingCount) }
                }
        }
        evaluateClockTick()
        checkInitialSetupAndSync()
    }

    fun evaluateClockTick() {
        viewModelScope.launch {
            val result = authRepository.evaluateDeviceClock(
                wallNow = System.currentTimeMillis(),
                elapsedRealtimeNow = SystemClock.elapsedRealtime()
            )
            _uiState.update {
                it.copy(
                    authoritativeNowEpoch = result.authoritativeNowEpoch,
                    isClockTampered = result.clockTampered
                )
            }
        }
    }

    fun dismissForcedLogoutMessage() {
        viewModelScope.launch {
            authRepository.dismissForcedLogoutReason()
        }
    }

    fun removeRememberedAccount(userId: String) {
        viewModelScope.launch {
            authRepository.removeRememberedAccount(userId)
        }
    }

    fun checkInitialSetupAndSync() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingSetup = true) }
            evaluateClockTick()
            val setupCheck = authRepository.checkFirstRunSetup()
            _uiState.update {
                it.copy(
                    isCheckingSetup = false,
                    needsFirstRunSetup = setupCheck.needsSetup,
                    isSupabaseSchemaMissing = setupCheck.schemaMissing,
                    isSupabaseConfigured = authRepository.isSupabaseConfigured()
                )
            }
            authRepository.refreshCurrentSession()
            evaluateClockTick()
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = authRepository.login(email, password)
            result.fold(
                onSuccess = {
                    evaluateClockTick()
                    _uiState.update {
                        it.copy(isLoading = false, needsFirstRunSetup = false, isSupabaseSchemaMissing = false)
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Login failed"
                    val schemaMissing = msg.contains("was not found", ignoreCase = true) ||
                        msg.contains("schema cache", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSupabaseSchemaMissing = schemaMissing || it.isSupabaseSchemaMissing,
                            errorMessage = msg
                        )
                    }
                }
            )
        }
    }

    fun bootstrapFirstAdmin(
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
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = authRepository.bootstrapFirstAdmin(
                email = email,
                password = password,
                fullName = fullName,
                businessName = businessName,
                businessPhone = businessPhone,
                businessAddress = businessAddress,
                contactNumbers = contactNumbers,
                contactEmail = contactEmail,
                state = state,
                lga = lga,
                marketOrPlaza = marketOrPlaza,
                latitude = latitude,
                longitude = longitude
            )
            result.fold(
                onSuccess = {
                    evaluateClockTick()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            needsFirstRunSetup = false,
                            isSupabaseSchemaMissing = false,
                            successMessage = "SiteSabi App Owner account ready."
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Failed to create owner admin account"
                    val alreadyExists = msg.contains("already exists", ignoreCase = true)
                    val schemaMissing = msg.contains("was not found", ignoreCase = true) ||
                        msg.contains("schema cache", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            needsFirstRunSetup = if (alreadyExists) false else it.needsFirstRunSetup,
                            isSupabaseSchemaMissing = schemaMissing || it.isSupabaseSchemaMissing,
                            errorMessage = msg
                        )
                    }
                }
            )
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val res = authRepository.refreshCurrentSession()
            authRepository.refreshSubscriptionPaymentConfig()
            evaluateClockTick()
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Account, rates & subscription limits synced.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun refreshProfileSilently() {
        evaluateClockTick()
        if (sessionState.value == null) return
        viewModelScope.launch {
            authRepository.refreshCurrentSession()
            authRepository.refreshSubscriptionPaymentConfig()
            evaluateClockTick()
        }
    }

    fun refreshSubscriptionSettings() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPaymentSettings = true) }
            authRepository.refreshSubscriptionPaymentConfig()
            _uiState.update { it.copy(isUpdatingPaymentSettings = false) }
        }
    }

    fun updateSubscriptionSettings(config: SubscriptionPaymentConfig) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPaymentSettings = true, errorMessage = null, successMessage = null) }
            authRepository.updateSubscriptionPaymentSettings(current, config).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isUpdatingPaymentSettings = false,
                            successMessage = "Owner payment contact, instructions & rates saved."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isUpdatingPaymentSettings = false,
                            errorMessage = err.message ?: "Could not save Owner & Rate settings"
                        )
                    }
                }
            )
        }
    }

    fun onLocalQuoteCreated() {
        viewModelScope.launch {
            authRepository.syncAfterLocalQuoteCreated()
            evaluateClockTick()
        }
    }

    fun updateMyBranding(
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        attendantName: String = sessionState.value?.attendantName.orEmpty(),
        contactNumbers: String = sessionState.value?.contactNumbers.orEmpty(),
        contactEmail: String = sessionState.value?.contactEmail.orEmpty(),
        shopNumber: String = sessionState.value?.shopNumber.orEmpty(),
        state: String = sessionState.value?.state.orEmpty(),
        lga: String = sessionState.value?.lga.orEmpty(),
        marketOrPlaza: String = sessionState.value?.marketOrPlaza.orEmpty(),
        productCategories: String = sessionState.value?.productCategories.orEmpty(),
        latitude: Double? = sessionState.value?.latitude,
        longitude: Double? = sessionState.value?.longitude,
        clearLocationCoordinates: Boolean = false
    ) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.updateMyBranding(
                currentSession = current,
                fullName = fullName,
                businessName = businessName,
                businessPhone = businessPhone,
                businessAddress = businessAddress,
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
                clearLocationCoordinates = clearLocationCoordinates
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = if (current.isSeller) "Shop profile & directory listing updated." else "Business profile & PDF branding updated."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Failed to update profile")
                    }
                }
            )
        }
    }

    fun updateMyLogo(logoUrl: String) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.updateMyLogo(current, logoUrl).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isLoading = false, successMessage = "Business / shop logo updated.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Failed to save logo.")
                    }
                }
            )
        }
    }

    fun updateMyWhatsappNumber(whatsappNumber: String) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.updateMyWhatsappNumber(current, whatsappNumber).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isLoading = false, successMessage = "WhatsApp number saved.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Failed to save WhatsApp number.")
                    }
                }
            )
        }
    }

    fun adminSetUserPlanTier(targetUserId: String, targetName: String, planTier: String) {
        val current = sessionState.value ?: return
        if (!current.isAdmin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true, errorMessage = null, successMessage = null) }
            authRepository.adminSetUserPlanTier(current, targetUserId, planTier).fold(
                onSuccess = { savedTier ->
                    _uiState.update { state ->
                        state.copy(
                            isAdminBusy = false,
                            managedUsers = state.managedUsers.map { u ->
                                if (u.id == targetUserId) u.copy(planTier = savedTier) else u
                            },
                            successMessage = "$targetName moved to $savedTier plan."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAdminBusy = false, errorMessage = err.message ?: "Failed to update plan tier.")
                    }
                }
            )
        }
    }

    fun changeMyPassword(currentPassword: String, newPassword: String) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            authRepository.changeMyPassword(current, currentPassword, newPassword).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            successMessage = "Password changed. Any other signed-in devices have been signed out."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Could not change password")
                    }
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(needsFirstRunSetup = false, errorMessage = null, successMessage = null) }
            authRepository.dismissForcedLogoutReason()
            authRepository.logout()
            checkInitialSetupAndSync()
        }
    }

    // --- Admin (App Owner) Actions ---
    fun loadManagedUsers() {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true, errorMessage = null) }
            authRepository.refreshSubscriptionPaymentConfig()
            authRepository.listManagedUsers(current).fold(
                onSuccess = { list ->
                    _uiState.update { it.copy(isAdminBusy = false, managedUsers = list) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isAdminBusy = false, errorMessage = err.message) }
                }
            )
        }
    }

    fun createManagedUser(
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
        allowedVerticals: List<TradeType>,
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
    ) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true, errorMessage = null, successMessage = null) }
            authRepository.createManagedUser(
                currentSession = current,
                email = email,
                password = password,
                fullName = fullName,
                businessName = businessName,
                businessPhone = businessPhone,
                businessAddress = businessAddress,
                role = role,
                subscriptionEndEpoch = subscriptionEndEpoch,
                maxQuotes = maxQuotes,
                maxDevices = maxDevices,
                allowedVerticals = allowedVerticals,
                customPlanPriceNgn = customPlanPriceNgn,
                adminNotes = adminNotes,
                quoteLimitPeriod = quoteLimitPeriod,
                quoteLimitCustomDays = quoteLimitCustomDays,
                attendantName = attendantName,
                contactNumbers = contactNumbers,
                contactEmail = contactEmail,
                shopNumber = shopNumber,
                state = state,
                lga = lga,
                marketOrPlaza = marketOrPlaza,
                productCategories = productCategories,
                latitude = latitude,
                longitude = longitude
            ).fold(
                onSuccess = { created ->
                    _uiState.update {
                        it.copy(
                            isAdminBusy = false,
                            successMessage = "Created ${created.roleDisplayLabel()}: ${created.fullName} (${created.businessName})"
                        )
                    }
                    loadManagedUsers()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAdminBusy = false, errorMessage = err.message ?: "Could not create user")
                    }
                }
            )
        }
    }

    fun updateSubscription(
        targetUserId: String,
        newEndEpoch: Long,
        maxQuotes: Int,
        isActive: Boolean,
        allowedVerticals: List<TradeType>,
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
    ) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true, errorMessage = null, successMessage = null) }
            authRepository.updateUserSubscription(
                currentSession = current,
                targetUserId = targetUserId,
                newSubscriptionEndEpoch = newEndEpoch,
                maxQuotes = maxQuotes,
                isActive = isActive,
                allowedVerticals = allowedVerticals,
                resetQuotesUsed = resetQuotesUsed,
                maxDevices = maxDevices,
                role = role,
                fullName = fullName,
                businessName = businessName,
                businessPhone = businessPhone,
                businessAddress = businessAddress,
                quotesUsedOverride = quotesUsedOverride,
                customPlanPriceNgn = customPlanPriceNgn,
                clearCustomPlanPrice = clearCustomPlanPrice,
                adminNotes = adminNotes,
                quoteLimitPeriod = quoteLimitPeriod,
                quoteLimitCustomDays = quoteLimitCustomDays,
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
                clearLocationCoordinates = clearLocationCoordinates
            ).fold(
                onSuccess = {
                    val periodSuffix = quoteLimitPeriod?.let { " (${it.displaySuffix(quoteLimitCustomDays ?: 30)})" }.orEmpty()
                    val limitLabel = when {
                        role.equals("SELLER", ignoreCase = true) -> "Shop Account"
                        maxQuotes < 0 -> "Unlimited"
                        maxQuotes == 0 -> "0 quotes (Blocked)"
                        else -> "$maxQuotes quotes$periodSuffix"
                    }
                    val devLabel = if (maxDevices < 0) "Unlimited devices" else "$maxDevices device(s)"
                    val resetSuffix = if (resetQuotesUsed) " (usage counter reset)" else ""
                    val statusMsg = if (!isActive) {
                        "Account subscription suspended."
                    } else if (role.equals("SELLER", ignoreCase = true)) {
                        "Seller shop account updated • $devLabel."
                    } else {
                        "Updated • $limitLabel • ${allowedVerticals.size} vertical(s) • $devLabel$resetSuffix."
                    }
                    _uiState.update {
                        it.copy(isAdminBusy = false, successMessage = statusMsg)
                    }
                    loadManagedUsers()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAdminBusy = false, errorMessage = err.message ?: "Update failed")
                    }
                }
            )
        }
    }

    fun revokeManagedUserDevices(targetUserId: String, targetName: String) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true, errorMessage = null, successMessage = null) }
            authRepository.revokeUserDevices(current, targetUserId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isAdminBusy = false,
                            successMessage = "Signed out all active device sessions for $targetName."
                        )
                    }
                    loadManagedUsers()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAdminBusy = false, errorMessage = err.message ?: "Could not sign out devices")
                    }
                }
            )
        }
    }

    fun resetManagedUserPassword(
        targetUserId: String,
        targetName: String,
        newPassword: String
    ) {
        val current = sessionState.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdminBusy = true, errorMessage = null, successMessage = null) }
            authRepository.resetUserPassword(current, targetUserId, newPassword).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isAdminBusy = false,
                            successMessage = "Password updated & active devices signed out for $targetName."
                        )
                    }
                    loadManagedUsers()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAdminBusy = false,
                            errorMessage = err.message ?: "Could not update password"
                        )
                    }
                }
            )
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
