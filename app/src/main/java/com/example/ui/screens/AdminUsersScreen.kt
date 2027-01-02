// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LimitPeriodType
import com.example.data.local.RateTimeUnit
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.data.repository.AdminAccountFilter
import com.example.data.repository.ManagedUserAccount
import com.example.data.repository.calculateSubscriptionRateEstimate
import com.example.data.repository.computeAdminDashboardStats
import com.example.data.repository.filterManagedAccounts
import com.example.domain.model.TradeType
import com.example.ui.components.PaginationBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassSoft
import com.example.ui.theme.EmeraldDeep
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.repository.AdvertDraft
import com.example.ui.viewmodel.AuthUiState
import com.example.util.Formatters
import com.example.util.paginateItems
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminUsersScreen(
    session: UserSession,
    authUiState: AuthUiState,
    onRefreshUsers: () -> Unit,
    onCreateUser: (CreateUserPayload) -> Unit,
    onUpdateSubscription: (AdminSubscriptionUpdatePayload) -> Unit,
    onUpdatePaymentSettings: (SubscriptionPaymentConfig) -> Unit = {},
    onRefreshPaymentSettings: () -> Unit = {},
    onResetUserPassword: (
        targetUserId: String,
        targetName: String,
        newPassword: String
    ) -> Unit = { _, _, _ -> },
    onRevokeUserDevices: (
        targetUserId: String,
        targetName: String
    ) -> Unit = { _, _ -> },
    onSetUserPlanTier: (targetUserId: String, targetName: String, planTier: String) -> Unit = { _, _, _ -> },
    adverts: List<AdvertSubscriptionEntity> = emptyList(),
    advertsBusy: Boolean = false,
    onRefreshAdverts: () -> Unit = {},
    onSaveAdvert: (AdvertDraft, () -> Unit) -> Unit = { _, _ -> },
    onDeleteAdvert: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    LaunchedEffect(session.userId) {
        onRefreshUsers()
    }

    val nowEpoch = authUiState.authoritativeNowEpoch
    var adminTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AdminAccountFilter.ALL) }
    var currentPage by remember { mutableIntStateOf(1) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSubUser by remember { mutableStateOf<ManagedUserAccount?>(null) }
    var resetPasswordUser by remember { mutableStateOf<ManagedUserAccount?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(searchQuery, selectedFilter) {
        currentPage = 1
    }

    val stats = remember(authUiState.managedUsers, nowEpoch) {
        computeAdminDashboardStats(authUiState.managedUsers, nowEpoch)
    }
    val filteredUsers = remember(authUiState.managedUsers, searchQuery, selectedFilter, nowEpoch) {
        filterManagedAccounts(authUiState.managedUsers, searchQuery, selectedFilter, nowEpoch)
    }
    val pageSlice = remember(filteredUsers, currentPage) {
        paginateItems(filteredUsers, requestedPage = currentPage, pageSize = 8)
    }
    LaunchedEffect(pageSlice.currentPage) {
        if (currentPage != pageSlice.currentPage) {
            currentPage = pageSlice.currentPage
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AdminConsoleHeroCard(
                    session = session,
                    isSupabaseConfigured = authUiState.isSupabaseConfigured,
                    isBusy = authUiState.isAdminBusy,
                    onRefreshUsers = onRefreshUsers,
                    onOpenCreate = { showCreateDialog = true }
                )
            }

            if (authUiState.isAdminBusy) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    PrimaryTabRow(selectedTabIndex = adminTab) {
                        Tab(
                            selected = adminTab == 0,
                            onClick = { adminTab = 0 },
                            text = {
                                Text(
                                    text = "Accounts (${filteredUsers.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (adminTab == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_tab_accounts")
                        )
                        Tab(
                            selected = adminTab == 1,
                            onClick = { adminTab = 1 },
                            text = {
                                Text(
                                    text = "Overview",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (adminTab == 1) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_tab_overview")
                        )
                        Tab(
                            selected = adminTab == 2,
                            onClick = { adminTab = 2 },
                            text = {
                                Text(
                                    text = "Rates",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (adminTab == 2) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_tab_settings")
                        )
                        Tab(
                            selected = adminTab == 3,
                            onClick = {
                                adminTab = 3
                                onRefreshAdverts()
                            },
                            text = {
                                Text(
                                    text = "Adverts",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (adminTab == 3) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_tab_adverts")
                        )
                    }
                }
            }

            if (adminTab == 0) {
                item {
                    AdminSearchAndFilterBar(
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        stats = stats
                    )
                }

                if (filteredUsers.isEmpty()) {
                    item {
                        AdminEmptyAccountsState(
                            hasAnyAccounts = stats.totalRegistered > 0,
                            onClearFilters = {
                                searchQuery = ""
                                selectedFilter = AdminAccountFilter.ALL
                            },
                            onCreateFirst = { showCreateDialog = true }
                        )
                    }
                } else {
                    items(pageSlice.items, key = { it.id }) { user ->
                        RegisteredAccountCard(
                            user = user,
                            nowEpoch = nowEpoch,
                            isBusy = authUiState.isAdminBusy,
                            onToggleActive = { active ->
                                onUpdateSubscription(
                                    AdminSubscriptionUpdatePayload(
                                        targetUserId = user.id,
                                        newEndEpoch = user.subscriptionEndEpoch,
                                        maxQuotes = user.maxQuotes,
                                        isActive = active,
                                        allowedVerticals = user.enabledTrades(),
                                        resetQuotesUsed = false,
                                        maxDevices = user.maxDevices,
                                        role = user.role,
                                        fullName = user.fullName,
                                        businessName = user.businessName,
                                        businessPhone = user.businessPhone,
                                        businessAddress = user.businessAddress,
                                        customPlanPriceNgn = user.customPlanPriceNgn,
                                        clearCustomPlanPrice = false,
                                        adminNotes = user.adminNotes,
                                        quoteLimitPeriod = user.quoteLimitPeriod,
                                        quoteLimitCustomDays = user.quoteLimitCustomDays,
                                        attendantName = user.attendantName,
                                        contactNumbers = user.contactNumbers,
                                        contactEmail = user.contactEmail,
                                        shopNumber = user.shopNumber,
                                        state = user.state,
                                        lga = user.lga,
                                        marketOrPlaza = user.marketOrPlaza,
                                        productCategories = user.productCategories,
                                        latitude = user.latitude,
                                        longitude = user.longitude
                                    )
                                )
                            },
                            onQuickExtend30Days = {
                                val base = maxOf(nowEpoch, user.subscriptionEndEpoch)
                                val newEnd = base + TimeUnit.DAYS.toMillis(30)
                                onUpdateSubscription(
                                    AdminSubscriptionUpdatePayload(
                                        targetUserId = user.id,
                                        newEndEpoch = newEnd,
                                        maxQuotes = user.maxQuotes,
                                        isActive = true,
                                        allowedVerticals = user.enabledTrades(),
                                        resetQuotesUsed = true,
                                        maxDevices = user.maxDevices,
                                        role = user.role,
                                        fullName = user.fullName,
                                        businessName = user.businessName,
                                        businessPhone = user.businessPhone,
                                        businessAddress = user.businessAddress,
                                        customPlanPriceNgn = user.customPlanPriceNgn,
                                        clearCustomPlanPrice = false,
                                        adminNotes = user.adminNotes,
                                        quoteLimitPeriod = user.quoteLimitPeriod,
                                        quoteLimitCustomDays = user.quoteLimitCustomDays,
                                        attendantName = user.attendantName,
                                        contactNumbers = user.contactNumbers,
                                        contactEmail = user.contactEmail,
                                        shopNumber = user.shopNumber,
                                        state = user.state,
                                        lga = user.lga,
                                        marketOrPlaza = user.marketOrPlaza,
                                        productCategories = user.productCategories,
                                        latitude = user.latitude,
                                        longitude = user.longitude
                                    )
                                )
                            },
                            onOpenManage = { editingSubUser = user },
                            onOpenResetPassword = { resetPasswordUser = user },
                            onChangePlanTier = { tier ->
                                onSetUserPlanTier(user.id, user.fullName, tier)
                            }
                        )
                    }

                    item {
                        PaginationBar(
                            slice = pageSlice,
                            onPageChange = { newPage ->
                                currentPage = newPage
                                coroutineScope.launch { listState.animateScrollToItem(2) }
                            },
                            testTagPrefix = "admin_users",
                            itemLabel = "accounts"
                        )
                    }
                }
            } else if (adminTab == 1) {
                item {
                    AdminKpiGrid(
                        stats = stats,
                        selectedFilter = selectedFilter,
                        onSelectFilter = {
                            selectedFilter = it
                            adminTab = 0
                        }
                    )
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Subscription & Vertical Health",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap any KPI card above to jump straight to that account group. SiteSabi enforces cycle quote quotas, expiry dates, and active device caps centrally across all ${TradeType.entries.size} trades (${TradeType.entries.joinToString(", ") { it.shortTitle }}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            val totalDevicesInUse = remember(authUiState.managedUsers) {
                                authUiState.managedUsers.sumOf { it.activeDevicesCount }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Active Devices", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "$totalDevicesInUse signed in",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else if (adminTab == 2) {
                item {
                    OwnerPaymentAndRatesEditorCard(
                        config = authUiState.paymentConfig,
                        isBusy = authUiState.isUpdatingPaymentSettings,
                        onRefresh = onRefreshPaymentSettings,
                        onSave = onUpdatePaymentSettings
                    )
                }
            } else {
                item {
                    AdminAdvertsSection(
                        adverts = adverts,
                        busy = advertsBusy,
                        session = session,
                        onRefresh = onRefreshAdverts,
                        onSave = onSaveAdvert,
                        onDelete = onDeleteAdvert
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Signed in as App Owner (${session.fullName}). Admin accounts manage subscriptions & limits only and do not generate client PDFs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateUserDialog(
            paymentConfig = authUiState.paymentConfig,
            nowEpoch = nowEpoch,
            onDismiss = { showCreateDialog = false },
            onCreate = { payload ->
                onCreateUser(payload)
                showCreateDialog = false
            }
        )
    }

    editingSubUser?.let { target ->
        ManageSubscriptionDialog(
            user = target,
            paymentConfig = authUiState.paymentConfig,
            nowEpoch = nowEpoch,
            onDismiss = { editingSubUser = null },
            onOpenResetPassword = {
                editingSubUser = null
                resetPasswordUser = target
            },
            onRevokeDevices = {
                onRevokeUserDevices(target.id, target.fullName)
                editingSubUser = null
            },
            onSave = { payload ->
                onUpdateSubscription(payload)
                editingSubUser = null
            }
        )
    }

    resetPasswordUser?.let { target ->
        ResetUserPasswordDialog(
            user = target,
            onDismiss = { resetPasswordUser = null },
            onConfirmReset = { newPassword ->
                onResetUserPassword(target.id, target.fullName, newPassword)
                resetPasswordUser = null
            }
        )
    }
}

@Composable
private fun AdminConsoleHeroCard(
    session: UserSession,
    isSupabaseConfigured: Boolean,
    isBusy: Boolean,
    onRefreshUsers: () -> Unit,
    onOpenCreate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sitesabi_logo),
                        contentDescription = "SiteSabi brand logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "SITESABI OWNER CONSOLE",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Artisan, Engineer & Seller Accounts",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isSupabaseConfigured) {
                                "Manage subscriptions, quote limits & trade verticals. Each user's own business brand prints on their PDFs."
                            } else {
                                "Offline Local Mode (${session.email}). Add Supabase keys in Secrets for multi-device team sync."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshUsers,
                    enabled = !isBusy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh accounts",
                        tint = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (isSupabaseConfigured) "Supabase Team Sync" else "Local Device Store",
                    containerColor = BrassSoft,
                    contentColor = Color(0xFF3E2A00)
                )
            }

            Button(
                onClick = onOpenCreate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = Color(0xFF261900)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_create_user_btn")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Account", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminEmptyAccountsState(
    hasAnyAccounts: Boolean,
    onClearFilters: () -> Unit,
    onCreateFirst: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (hasAnyAccounts) Icons.Default.FilterListOff else Icons.Default.GroupAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (hasAnyAccounts) "No Matching Accounts" else "No Registered Accounts Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (hasAnyAccounts) {
                    "Adjust your search query or status filter to view registered accounts."
                } else {
                    "Create an Artisan, Engineer, or Seller account to manage their subscription window, limits, location, and business profile."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = if (hasAnyAccounts) onClearFilters else onCreateFirst,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(if (hasAnyAccounts) "Clear Filters" else "Create First Account")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerPaymentAndRatesEditorCard(
    config: SubscriptionPaymentConfig,
    isBusy: Boolean,
    onRefresh: () -> Unit,
    onSave: (SubscriptionPaymentConfig) -> Unit
) {
    var contactPhone by remember(config) { mutableStateOf(config.ownerContactPhone) }
    var whatsAppNumber by remember(config) { mutableStateOf(config.ownerWhatsAppNumber) }
    var bankName by remember(config) { mutableStateOf(config.ownerBankName) }
    var accountNumber by remember(config) { mutableStateOf(config.ownerAccountNumber) }
    var accountName by remember(config) { mutableStateOf(config.ownerAccountName) }
    var instructions by remember(config) { mutableStateOf(config.ownerPaymentInstructions) }
    var rateTimeUnit by remember(config) { mutableStateOf(config.rateTimeUnit) }
    var rateTimeCustomDaysText by remember(config) {
        mutableStateOf(config.rateTimeCustomDays.coerceIn(1, 3650).toString())
    }
    var rateTimeAmountText by remember(config) {
        val initialAmt = config.effectiveTimeUnitAmountNgn()
        mutableStateOf(if (initialAmt > 0.0) Formatters.formatQty(initialAmt) else "")
    }
    var rateVerticalText by remember(config) {
        mutableStateOf(if (config.ratePerVerticalNgn > 0.0) Formatters.formatQty(config.ratePerVerticalNgn) else "")
    }
    var rateQuoteText by remember(config) {
        mutableStateOf(if (config.ratePerQuoteNgn > 0.0) Formatters.formatQty(config.ratePerQuoteNgn) else "")
    }
    var quotesPerUnitText by remember(config) {
        mutableStateOf(config.quotesPerRateUnit.coerceAtLeast(1).toString())
    }
    var rateQuotePeriod by remember(config) { mutableStateOf(config.rateQuotePeriod) }
    var rateQuoteCustomDaysText by remember(config) {
        mutableStateOf(config.rateQuoteCustomDays.coerceIn(1, 3650).toString())
    }

    val safeTimeCustomDays = rateTimeCustomDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: 14
    val safeQuoteCustomDays = rateQuoteCustomDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: 30

    val previewConfig = remember(
        contactPhone, whatsAppNumber, bankName, accountNumber, accountName, instructions,
        rateTimeUnit, safeTimeCustomDays, rateTimeAmountText, rateVerticalText,
        rateQuoteText, quotesPerUnitText, rateQuotePeriod, safeQuoteCustomDays
    ) {
        val timeAmt = rateTimeAmountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val unitDays = rateTimeUnit.unitDays(safeTimeCustomDays).coerceAtLeast(1)
        val normalizedPerDay = if (timeAmt > 0.0) timeAmt / unitDays.toDouble() else 0.0
        SubscriptionPaymentConfig(
            ownerContactPhone = contactPhone.trim(),
            ownerWhatsAppNumber = whatsAppNumber.trim(),
            ownerBankName = bankName.trim(),
            ownerAccountNumber = accountNumber.trim(),
            ownerAccountName = accountName.trim(),
            ownerPaymentInstructions = instructions.trim(),
            ratePerDayNgn = normalizedPerDay,
            ratePerVerticalNgn = rateVerticalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            ratePerQuoteNgn = rateQuoteText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            quotesPerRateUnit = quotesPerUnitText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
            rateTimeUnit = rateTimeUnit,
            rateTimeCustomDays = safeTimeCustomDays,
            rateTimeAmountNgn = timeAmt,
            rateQuotePeriod = rateQuotePeriod,
            rateQuoteCustomDays = safeQuoteCustomDays
        )
    }

    val sample30DaysEstimate = remember(previewConfig) {
        calculateSubscriptionRateEstimate(
            config = previewConfig,
            durationDays = 30,
            verticalCount = 3,
            maxQuotes = 25,
            quoteLimitPeriod = previewConfig.rateQuotePeriod,
            quoteLimitCustomDays = previewConfig.rateQuoteCustomDays
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_owner_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Owner Payment, Support & Rates",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val lastSavedPart = if (config.updatedAtEpoch > 0L) {
                        " Last saved: ${Formatters.formatDate(config.updatedAtEpoch)}."
                    } else {
                        ""
                    }
                    Text(
                        text = "Published directly to subscribers on their Plan screen and Renewal lock screen.$lastSavedPart",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isBusy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_refresh_settings_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh owner settings")
                }
            }

            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Text("Owner Contact Numbers", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = contactPhone,
                onValueChange = { contactPhone = it },
                label = { Text("Owner Call Phone Number") },
                placeholder = { Text("e.g. +2348012345678") },
                leadingIcon = { Icon(Icons.Default.Call, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_owner_phone_input")
            )
            OutlinedTextField(
                value = whatsAppNumber,
                onValueChange = { whatsAppNumber = it },
                label = { Text("Owner WhatsApp Number") },
                placeholder = { Text("e.g. +2348012345678") },
                leadingIcon = { Icon(Icons.Default.Forum, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_owner_whatsapp_input")
            )

            HorizontalDivider()

            Text("Subscription Bank Account Details", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text("Bank Name") },
                placeholder = { Text("e.g. GTBank / Access / OPay / Moniepoint") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_owner_bank_input")
            )
            OutlinedTextField(
                value = accountNumber,
                onValueChange = { raw -> accountNumber = raw.filter { it.isDigit() || it == ' ' || it == '-' } },
                label = { Text("Account Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_owner_account_input")
            )
            OutlinedTextField(
                value = accountName,
                onValueChange = { accountName = it },
                label = { Text("Account Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_owner_account_name_input")
            )

            HorizontalDivider()

            Text("Owner Payment & Activation Note (Step-by-Step)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Step-by-step instructions shown to users") },
                placeholder = { Text("1. Calculate your plan total below...\n2. Transfer to the bank account above...\n3. Send receipt + email to WhatsApp...") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_owner_instructions_input")
            )

            HorizontalDivider()

            Text("Time Access Rate Basis (Day / Week / Month / Year / Custom)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RateTimeUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = rateTimeUnit == unit,
                        onClick = { rateTimeUnit = unit },
                        label = { Text(unit.shortLabel) },
                        modifier = Modifier.testTag("admin_rate_time_unit_${unit.name.lowercase()}")
                    )
                }
            }
            if (rateTimeUnit == RateTimeUnit.CUSTOM_DAYS) {
                OutlinedTextField(
                    value = rateTimeCustomDaysText,
                    onValueChange = { raw -> rateTimeCustomDaysText = raw.filter { it.isDigit() }.take(4) },
                    label = { Text("Custom Rate Duration (Days, 1–3650)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_rate_time_custom_days_input")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = rateTimeAmountText,
                    onValueChange = { raw -> rateTimeAmountText = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text("Rate / ${rateTimeUnit.shortDisplay(safeTimeCustomDays)} (₦)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_rate_per_day_input")
                )
                OutlinedTextField(
                    value = rateVerticalText,
                    onValueChange = { raw -> rateVerticalText = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text("Rate / Vertical (₦)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_rate_per_vertical_input")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quotesPerUnitText,
                    onValueChange = { raw -> quotesPerUnitText = raw.filter { it.isDigit() } },
                    label = { Text("Quotes Pack Size") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_quotes_per_unit_input")
                )
                OutlinedTextField(
                    value = rateQuoteText,
                    onValueChange = { raw -> rateQuoteText = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text("Rate / Quote Pack (₦)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_rate_per_quote_input")
                )
            }
            QuoteLimitPeriodSelector(
                selectedPeriod = rateQuotePeriod,
                customDaysText = rateQuoteCustomDaysText,
                onPeriodSelected = { rateQuotePeriod = it },
                onCustomDaysTextChange = { raw -> rateQuoteCustomDaysText = raw.filter { it.isDigit() }.take(4) },
                testTagPrefix = "admin_rate_quote_period"
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Sample Preview (30d + 3 Verticals + 25 Quotes ${rateQuotePeriod.displaySuffix(safeQuoteCustomDays)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Time ${Formatters.formatNaira(sample30DaysEstimate.daysCostNgn)} (≈ ${Formatters.formatNaira(previewConfig.effectiveRatePerDayNgn())}/d) + Verticals ${Formatters.formatNaira(sample30DaysEstimate.verticalsCostNgn)} + Quotes ${Formatters.formatNaira(sample30DaysEstimate.quotesCostNgn)} = ${Formatters.formatNaira(sample30DaysEstimate.totalEstimatedNgn)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Button(
                onClick = { onSave(previewConfig) },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_settings_btn")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Owner & Rate Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}
