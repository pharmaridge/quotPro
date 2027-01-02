// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationWithDetails
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.QuoteWorkCategory
import com.example.domain.model.TradeType
import com.example.ui.components.OfflineStorageBanner
import com.example.ui.components.OwnerPaymentAndRatesCard
import com.example.ui.components.PaginationBar
import com.example.ui.components.StatusPill
import com.example.ui.components.ThemeModeToggleButton
import com.example.ui.components.TradeAccentColor
import com.example.ui.components.tradeIconFor
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassSoft
import com.example.ui.theme.EmeraldDeep
import com.example.util.Formatters
import com.example.util.paginateItems
import kotlinx.coroutines.launch

private enum class DashboardWorkspaceTab(val label: String) {
    QUOTES("Quotes"),
    PROJECTS("Projects"),
    CLIENTS("Clients")
}

enum class QuoteSortOrder(val label: String) {
    NEWEST("Newest"),
    HIGHEST_TOTAL("Highest ₦"),
    LOWEST_TOTAL("Lowest ₦"),
    CLIENT_AZ("Client A–Z")
}

internal fun filterAndSortQuotations(
    quotations: List<QuotationWithDetails>,
    searchQuery: String,
    tradeFilter: TradeType?,
    statusFilter: String?,
    projectIdFilter: Long?,
    sortOrder: QuoteSortOrder,
    customerIdFilter: Long? = null
): List<QuotationWithDetails> {
    val q = searchQuery.trim()
    val filtered = quotations.filter { item ->
        val matchesTrade = tradeFilter == null || item.quotation.tradeType == tradeFilter.name
        val matchesStatus = statusFilter == null || item.quotation.status.equals(statusFilter, ignoreCase = true)
        val matchesProject = projectIdFilter == null || item.quotation.projectId == projectIdFilter
        val matchesCustomer = customerIdFilter == null || item.quotation.customerId == customerIdFilter
        val matchesQuery = q.isEmpty() ||
            item.quotation.clientName.contains(q, ignoreCase = true) ||
            item.quotation.clientAddress.contains(q, ignoreCase = true) ||
            item.quotation.title.contains(q, ignoreCase = true) ||
            item.quotation.quoteNumber.contains(q, ignoreCase = true)
        matchesTrade && matchesStatus && matchesProject && matchesCustomer && matchesQuery
    }
    return when (sortOrder) {
        QuoteSortOrder.NEWEST -> filtered.sortedByDescending { it.quotation.updatedAt }
        QuoteSortOrder.HIGHEST_TOTAL -> filtered.sortedByDescending { it.quotation.grandTotal }
        QuoteSortOrder.LOWEST_TOTAL -> filtered.sortedBy { it.quotation.grandTotal }
        QuoteSortOrder.CLIENT_AZ -> filtered.sortedWith(
            compareBy<QuotationWithDetails> { it.quotation.clientName.lowercase() }
                .thenByDescending { it.quotation.updatedAt }
        )
    }
}

internal fun filterProjectsList(
    projects: List<ProjectWithQuotations>,
    searchQuery: String,
    statusFilter: String?
): List<ProjectWithQuotations> {
    val q = searchQuery.trim()
    return projects.filter { pwq ->
        val matchesStatus = statusFilter == null || pwq.project.status.equals(statusFilter, ignoreCase = true)
        val matchesQuery = q.isEmpty() ||
            pwq.project.title.contains(q, ignoreCase = true) ||
            pwq.project.siteAddress.contains(q, ignoreCase = true) ||
            pwq.project.tradeCategory.contains(q, ignoreCase = true) ||
            (pwq.customerProfile?.fullName?.contains(q, ignoreCase = true) == true)
        matchesStatus && matchesQuery
    }
}

internal fun nextProjectStatus(current: String): String = when (current.uppercase()) {
    "PLANNING" -> "IN_PROGRESS"
    "IN_PROGRESS" -> "ON_HOLD"
    "ON_HOLD" -> "COMPLETED"
    else -> "PLANNING"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    session: UserSession,
    nowEpoch: Long = System.currentTimeMillis(),
    themeMode: AppThemeMode,
    quotations: List<QuotationWithDetails>,
    projects: List<ProjectWithQuotations>,
    savedCustomers: List<CustomerProfileEntity>,
    customersWithQuotations: List<CustomerWithQuotations>,
    isSupabaseConfigured: Boolean,
    onCycleThemeMode: (AppThemeMode) -> Unit,
    onCreateQuote: (TradeType, ProjectEntity?, QuoteExecutionMode, QuoteWorkCategory) -> Unit,
    onCreateProject: (
        title: String,
        siteAddress: String,
        trade: TradeType,
        description: String,
        customerId: Long?,
        startDateEpoch: Long,
        status: String
    ) -> Unit,
    onUpdateProject: (ProjectEntity) -> Unit,
    onUpdateProjectStatus: (Long, String) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onSaveCustomer: (
        existingId: Long,
        fullName: String,
        phone: String,
        email: String,
        companyOrLabel: String,
        siteAddress: String,
        notes: String
    ) -> Unit,
    onDeleteCustomer: (Long) -> Unit,
    onOpenQuote: (Long) -> Unit,
    onDeleteQuote: (Long) -> Unit,
    onReviseQuote: (QuotationWithDetails) -> Unit = {},
    onDuplicateQuote: (QuotationWithDetails) -> Unit = {},
    onUpdateQuoteStatus: (Long, String) -> Unit = { _, _ -> },
    onCreateQuoteForCustomer: (CustomerProfileEntity, TradeType, QuoteExecutionMode, QuoteWorkCategory) -> Unit = { _, t, m, c ->
        onCreateQuote(t, null, m, c)
    },
    onStartGuidedDraft: () -> Unit = {
        val defaultTrade = session.enabledTrades().firstOrNull() ?: TradeType.ALUMINUM
        onCreateQuote(defaultTrade, null, QuoteExecutionMode.FULL_SUPPLY_AND_WORK, QuoteWorkCategory.CONSTRUCTION)
    },
    pendingOfflineSyncCount: Int = 0,
    onSyncPendingQuotes: () -> Unit = {},
    paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    onRefreshPaymentSettings: () -> Unit = onSyncPendingQuotes,
    showWorkspaceDirectory: Boolean? = null,
    onShowWorkspaceDirectoryChange: ((Boolean) -> Unit)? = null,
    onOpenMergeQuotations: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var internalShowWorkspace by remember { mutableStateOf(false) }
    val activeShowWorkspace = showWorkspaceDirectory ?: internalShowWorkspace
    val setShowWorkspace: (Boolean) -> Unit = { value ->
        internalShowWorkspace = value
        onShowWorkspaceDirectoryChange?.invoke(value)
    }
    var activeTab by remember { mutableStateOf(DashboardWorkspaceTab.QUOTES) }

    BackHandler(enabled = activeShowWorkspace) {
        setShowWorkspace(false)
    }
    var quoteSearchQuery by remember { mutableStateOf("") }
    var projectSearchQuery by remember { mutableStateOf("") }
    var clientSearchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<TradeType?>(null) }
    var quoteStatusFilter by remember { mutableStateOf<String?>(null) }
    var quoteSortOrder by remember { mutableStateOf(QuoteSortOrder.NEWEST) }
    var projectStatusFilter by remember { mutableStateOf<String?>(null) }
    var selectedProjectId by remember { mutableStateOf<Long?>(null) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var quotesPage by remember { mutableIntStateOf(1) }
    var projectsPage by remember { mutableIntStateOf(1) }
    var clientsPage by remember { mutableIntStateOf(1) }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var projectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }
    var showCreateClientDialog by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    var clientToDelete by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    var showPlanRatesDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val enabledTrades = remember(session) { session.enabledTrades() }

    LaunchedEffect(enabledTrades) {
        if (selectedFilter != null && selectedFilter !in enabledTrades) {
            selectedFilter = null
        }
    }

    LaunchedEffect(quoteSearchQuery, selectedFilter, quoteStatusFilter, selectedProjectId, selectedCustomerId, quoteSortOrder) {
        quotesPage = 1
    }
    LaunchedEffect(projectSearchQuery, projectStatusFilter) {
        projectsPage = 1
    }
    LaunchedEffect(clientSearchQuery) {
        clientsPage = 1
    }

    val filteredQuotes = remember(quotations, quoteSearchQuery, selectedFilter, quoteStatusFilter, selectedProjectId, selectedCustomerId, quoteSortOrder) {
        filterAndSortQuotations(
            quotations = quotations,
            searchQuery = quoteSearchQuery,
            tradeFilter = selectedFilter,
            statusFilter = quoteStatusFilter,
            projectIdFilter = selectedProjectId,
            sortOrder = quoteSortOrder,
            customerIdFilter = selectedCustomerId
        )
    }
    val quotesSlice = remember(filteredQuotes, quotesPage) {
        paginateItems(filteredQuotes, requestedPage = quotesPage, pageSize = 10)
    }
    LaunchedEffect(quotesSlice.currentPage) {
        if (quotesPage != quotesSlice.currentPage) quotesPage = quotesSlice.currentPage
    }

    val filteredProjects = remember(projects, projectSearchQuery, projectStatusFilter) {
        filterProjectsList(
            projects = projects,
            searchQuery = projectSearchQuery,
            statusFilter = projectStatusFilter
        )
    }
    val projectsSlice = remember(filteredProjects, projectsPage) {
        paginateItems(filteredProjects, requestedPage = projectsPage, pageSize = 10)
    }
    LaunchedEffect(projectsSlice.currentPage) {
        if (projectsPage != projectsSlice.currentPage) projectsPage = projectsSlice.currentPage
    }

    val filteredClients = remember(customersWithQuotations, clientSearchQuery) {
        val q = clientSearchQuery.trim()
        if (q.isEmpty()) customersWithQuotations
        else customersWithQuotations.filter {
            it.customer.fullName.contains(q, ignoreCase = true) ||
                it.customer.phone.contains(q, ignoreCase = true) ||
                it.customer.siteAddress.contains(q, ignoreCase = true) ||
                it.customer.companyOrLabel.contains(q, ignoreCase = true)
        }
    }
    val clientsSlice = remember(filteredClients, clientsPage) {
        paginateItems(filteredClients, requestedPage = clientsPage, pageSize = 10)
    }
    LaunchedEffect(clientsSlice.currentPage) {
        if (clientsPage != clientsSlice.currentPage) clientsPage = clientsSlice.currentPage
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = if (activeShowWorkspace) 96.dp else 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Compact Personal Branded Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.businessName.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Welcome, ${session.fullName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val usedInWindow = session.effectiveQuotesUsed(nowEpoch)
                                val periodTag = session.quoteLimitPeriod.shortChipLabel(session.quoteLimitCustomDays)
                                val subBadge = if (session.maxQuotes > 0) {
                                    "$usedInWindow/${session.maxQuotes} ($periodTag) • ${session.daysRemaining(nowEpoch)}d"
                                } else {
                                    "${session.daysRemaining(nowEpoch)}d ($periodTag)"
                                }
                                StatusPill(
                                    text = subBadge,
                                    containerColor = BrassSoft,
                                    contentColor = Color(0xFF3E2A00),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showPlanRatesDialog = true }
                                        .testTag("dashboard_plan_rates_btn")
                                )
                                ThemeModeToggleButton(
                                    currentMode = themeMode,
                                    onCycleMode = onCycleThemeMode,
                                    tint = Color.White
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column {
                                Text("QUOTES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                                Text("${quotations.size}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("PROJECTS", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                                Text("${projects.size}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("TOTAL QUOTED", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                                Text(
                                    text = Formatters.formatNaira(quotations.sumOf { it.quotation.grandTotal }),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                OfflineStorageBanner(
                    isSupabaseConfigured = isSupabaseConfigured,
                    pendingOfflineSyncCount = pendingOfflineSyncCount,
                    onSyncNow = if (pendingOfflineSyncCount > 0) onSyncPendingQuotes else null
                )
            }

            if (!session.isAdmin) {
                val daysLeft = session.daysRemaining(nowEpoch)
                val quotesLeft = session.remainingQuotes(nowEpoch)
                val lowDays = daysLeft in 1L..5L
                val lowQuotes = session.maxQuotes > 0 && quotesLeft in 1..3
                if (lowDays || lowQuotes) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showPlanRatesDialog = true }
                                .testTag("subscription_low_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                val periodSuffix = session.quoteLimitPeriod.displaySuffix(session.quoteLimitCustomDays)
                                val quotaPart = if (session.maxQuotes < 0) {
                                    "Unlimited quotes ($periodSuffix)"
                                } else {
                                    "$quotesLeft of ${session.maxQuotes} quote(s) left $periodSuffix"
                                }
                                Text(
                                    text = "Subscription Notice: $daysLeft day(s) remaining • $quotaPart. Tap to view Owner payment & rates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (!activeShowWorkspace) {
                // 2. Card 1: Saved Quotes, Projects & Clients
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { setShowWorkspace(true) }
                            .testTag("saved_workspace_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.FolderShared,
                                        contentDescription = "Saved quotes, projects and clients",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Saved Quotes, Projects & Clients",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${quotations.size} quotes • ${projects.size} projects • ${savedCustomers.size} clients",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "View finished quotes, track building sites, and open client phone numbers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open saved records",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 3. Card 2 (Directly Below): Draft Quotation
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onStartGuidedDraft)
                            .testTag("draft_quotation_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PostAdd,
                                        contentDescription = "Draft new quotation",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Draft Quotation",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Step-by-step guide: pick work type, Auto or Manual input, Materials + Labor or Labor, Fresh Work or Maintenance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Start drafting quotation",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 4. Card 3 (Directly Under Draft Quotation): Merge Quotations
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenMergeQuotations)
                            .testTag("merge_quotations_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.LibraryBooks,
                                        contentDescription = "Merge quotations",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Merge Quotations",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${quotations.size} saved • Pick PDF order (1, 2, 3...) + Consolidated Final Bill",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Select sorted quotations in your exact print order and merge them into one master PDF with a final bill",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open merge quotations",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                // Workspace Directory Navigation Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { setShowWorkspace(false) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("workspace_back_home_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Back to Home")
                        }
                        Text(
                            text = "Quotes, Projects & Clients",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Workspace Tab Switcher (Quotes | Projects | Clients)
                item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PrimaryTabRow(selectedTabIndex = activeTab.ordinal) {
                        DashboardWorkspaceTab.entries.forEach { tab ->
                            val count = when (tab) {
                                DashboardWorkspaceTab.QUOTES -> quotations.size
                                DashboardWorkspaceTab.PROJECTS -> projects.size
                                DashboardWorkspaceTab.CLIENTS -> savedCustomers.size
                            }
                            val tag = when (tab) {
                                DashboardWorkspaceTab.QUOTES -> "tab_workspace_quotes"
                                DashboardWorkspaceTab.PROJECTS -> "tab_workspace_projects"
                                DashboardWorkspaceTab.CLIENTS -> "open_clients_btn"
                            }
                            Tab(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                text = {
                                    Text(
                                        text = "${tab.label} ($count)",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(tag)
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                DashboardWorkspaceTab.QUOTES -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedProjectId != null || selectedCustomerId != null) {
                                val projTitle = projects.find { it.project.id == selectedProjectId }?.project?.title
                                val clientName = savedCustomers.find { it.id == selectedCustomerId }?.fullName
                                val filterText = listOfNotNull(
                                    projTitle?.let { "Project: $it" } ?: if (selectedProjectId != null) "selected project" else null,
                                    clientName?.let { "Client: $it" } ?: if (selectedCustomerId != null) "selected client" else null
                                ).joinToString(" • ")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Filtered to $filterText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            selectedProjectId = null
                                            selectedCustomerId = null
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("clear_quote_scope_filter_btn")
                                    ) {
                                        Text("Show All Quotes")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = quoteSearchQuery,
                                onValueChange = { quoteSearchQuery = it },
                                placeholder = { Text("Search client name, job, or quote ref...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (quoteSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { quoteSearchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_search_input")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedFilter == null,
                                        onClick = { selectedFilter = null },
                                        label = { Text("All (${quotations.size})") },
                                        modifier = Modifier.testTag("filter_all")
                                    )
                                }
                                items(enabledTrades) { trade ->
                                    FilterChip(
                                        selected = selectedFilter == trade,
                                        onClick = { selectedFilter = if (selectedFilter == trade) null else trade },
                                        label = { Text(trade.shortTitle) },
                                        modifier = Modifier.testTag("filter_${trade.name.lowercase()}")
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    Box {
                                        FilterChip(
                                            selected = quoteSortOrder != QuoteSortOrder.NEWEST,
                                            onClick = { sortMenuExpanded = true },
                                            leadingIcon = {
                                                Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                                            },
                                            label = { Text("Sort: ${quoteSortOrder.label}") },
                                            modifier = Modifier.testTag("quote_sort_btn")
                                        )
                                        DropdownMenu(
                                            expanded = sortMenuExpanded,
                                            onDismissRequest = { sortMenuExpanded = false }
                                        ) {
                                            QuoteSortOrder.entries.forEach { order ->
                                                DropdownMenuItem(
                                                    text = { Text(order.label) },
                                                    leadingIcon = if (quoteSortOrder == order) {
                                                        { Icon(Icons.Default.Check, contentDescription = null) }
                                                    } else null,
                                                    onClick = {
                                                        quoteSortOrder = order
                                                        sortMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                items(listOf(null to "Any Status", "DRAFT" to "Draft", "SENT" to "Sent", "APPROVED" to "Approved")) { (stKey, label) ->
                                    FilterChip(
                                        selected = quoteStatusFilter == stKey,
                                        onClick = {
                                            quoteStatusFilter = if (stKey != null && quoteStatusFilter == stKey) null else stKey
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("quote_status_filter_${stKey?.lowercase() ?: "all"}")
                                    )
                                }
                            }
                        }
                    }

                    if (filteredQuotes.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                title = if (quotations.isEmpty()) "No Quotes Yet" else "No Matching Quotes",
                                subtitle = "Tap Draft Quotation to pick Materials + Labor or Labor, Fresh Work or Maintenance, and create a Naira quote and PDF.",
                                showIllustration = quotations.isEmpty()
                            )
                        }
                    } else {
                        items(quotesSlice.items, key = { it.quotation.id }) { details ->
                            SavedQuoteCard(
                                details = details,
                                canDuplicate = !session.isAdmin && session.hasRemainingQuoteCapacity(nowEpoch = nowEpoch),
                                onOpen = { onOpenQuote(details.quotation.id) },
                                onDelete = { onDeleteQuote(details.quotation.id) },
                                onRevise = { onReviseQuote(details) },
                                onDuplicate = { onDuplicateQuote(details) },
                                onUpdateStatus = { newStatus -> onUpdateQuoteStatus(details.quotation.id, newStatus) }
                            )
                        }
                        item {
                            PaginationBar(
                                slice = quotesSlice,
                                onPageChange = { newPage ->
                                    quotesPage = newPage
                                    coroutineScope.launch { listState.animateScrollToItem(3) }
                                },
                                testTagPrefix = "quotes",
                                itemLabel = "quotes"
                            )
                        }
                    }
                }

                DashboardWorkspaceTab.PROJECTS -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Building Sites (${projects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FilledTonalButton(
                                    onClick = { showCreateProjectDialog = true },
                                    modifier = Modifier.testTag("add_project_btn")
                                ) {
                                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Project")
                                }
                            }
                            OutlinedTextField(
                                value = projectSearchQuery,
                                onValueChange = { projectSearchQuery = it },
                                placeholder = { Text("Search building site or address...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (projectSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { projectSearchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("projects_search_input")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(
                                    listOf(
                                        null to "All",
                                        "PLANNING" to "Planning",
                                        "IN_PROGRESS" to "In Progress",
                                        "COMPLETED" to "Completed",
                                        "ON_HOLD" to "On Hold"
                                    )
                                ) { (statusKey, label) ->
                                    FilterChip(
                                        selected = projectStatusFilter == statusKey,
                                        onClick = {
                                            projectStatusFilter = if (statusKey != null && projectStatusFilter == statusKey) null else statusKey
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("project_status_filter_${statusKey?.lowercase() ?: "all"}")
                                    )
                                }
                            }
                        }
                    }
                    if (filteredProjects.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                title = if (projects.isEmpty()) "No Projects Yet" else "No Matching Projects",
                                subtitle = if (projects.isEmpty()) {
                                    "Tap New Project or save any quotation to organize quotes by building site."
                                } else {
                                    "Clear the search filter to view all saved building sites."
                                },
                                showIllustration = false
                            )
                        }
                    } else {
                        items(projectsSlice.items, key = { it.project.id }) { pwq ->
                            val proj = pwq.project
                            val trade = TradeType.entries.find { it.name == proj.tradeCategory } ?: TradeType.ALUMINUM
                            val accent = TradeAccentColor(trade)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedProjectId = proj.id
                                        activeTab = DashboardWorkspaceTab.QUOTES
                                    }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = trade.shortTitle,
                                            containerColor = accent.copy(alpha = 0.14f),
                                            contentColor = accent
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    onCreateQuote(
                                                        trade,
                                                        proj,
                                                        QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
                                                        QuoteWorkCategory.CONSTRUCTION
                                                    )
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Add quote to project")
                                            }
                                            IconButton(
                                                onClick = { editingProject = proj },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("edit_project_${proj.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit project")
                                            }
                                            IconButton(
                                                onClick = { projectToDelete = proj },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("delete_project_${proj.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    Text(proj.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val linkedClientName = pwq.customerProfile?.fullName?.takeIf { it.isNotBlank() }
                                    val projectMeta = buildString {
                                        append("${pwq.quotations.size} quote(s)")
                                        append(" • ${proj.siteAddress.ifBlank { "On-site" }}")
                                        append(" • Start ${Formatters.formatDate(proj.startDateEpoch)}")
                                        if (linkedClientName != null) append(" • $linkedClientName")
                                    }
                                    Text(
                                        text = projectMeta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Created ${Formatters.formatDate(proj.createdAt)} • Updated ${Formatters.formatDate(proj.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (proj.description.isNotBlank()) {
                                        Text(
                                            text = proj.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val nextStatus = nextProjectStatus(proj.status)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { onUpdateProjectStatus(proj.id, nextStatus) }
                                    ) {
                                        Text(
                                            text = "${proj.status.replace('_', ' ')} (tap to cycle status)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            PaginationBar(
                                slice = projectsSlice,
                                onPageChange = { newPage ->
                                    projectsPage = newPage
                                    coroutineScope.launch { listState.animateScrollToItem(3) }
                                },
                                testTagPrefix = "projects",
                                itemLabel = "projects"
                            )
                        }
                    }
                }

                DashboardWorkspaceTab.CLIENTS -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Client Directory (${savedCustomers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FilledTonalButton(
                                    onClick = { showCreateClientDialog = true },
                                    modifier = Modifier.testTag("add_client_profile_btn")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Client")
                                }
                            }
                            OutlinedTextField(
                                value = clientSearchQuery,
                                onValueChange = { clientSearchQuery = it },
                                placeholder = { Text("Search client name, phone, or site...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (clientSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { clientSearchQuery = "" }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clients_search_input")
                            )
                        }
                    }
                    if (filteredClients.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                title = if (savedCustomers.isEmpty()) "No Clients Saved Yet" else "No Matching Clients",
                                subtitle = if (savedCustomers.isEmpty()) {
                                    "Tap Add Client or save any quote to keep client phone numbers and site addresses on your phone."
                                } else {
                                    "Clear the search filter to view all saved client profiles."
                                },
                                showIllustration = false
                            )
                        }
                    } else {
                        items(clientsSlice.items, key = { it.customer.id }) { cwq ->
                            val c = cwq.customer
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomerId = c.id
                                        activeTab = DashboardWorkspaceTab.QUOTES
                                    }
                                    .testTag("client_card_${c.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (c.companyOrLabel.isNotBlank()) {
                                                Text(c.companyOrLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(
                                                text = "${cwq.quotations.size} quote(s)",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            IconButton(
                                                onClick = {
                                                    val trade = enabledTrades.firstOrNull() ?: TradeType.ALUMINUM
                                                    onCreateQuoteForCustomer(
                                                        c,
                                                        trade,
                                                        QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
                                                        QuoteWorkCategory.CONSTRUCTION
                                                    )
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("quote_for_client_${c.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.PostAdd,
                                                    contentDescription = "New quote for ${c.fullName}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(
                                                onClick = { editingClient = c },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit client")
                                            }
                                            IconButton(
                                                onClick = { clientToDelete = c },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete client", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    val contact = listOf(c.phone, c.email).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (contact.isNotBlank()) {
                                        Text(contact, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (c.siteAddress.isNotBlank()) {
                                        Text("Site: ${c.siteAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (c.notes.isNotBlank()) {
                                        Text(
                                            text = "Note: ${c.notes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (cwq.quotations.isNotEmpty()) {
                                        Text(
                                            text = "Total Quoted: ${Formatters.formatNaira(cwq.quotations.sumOf { it.grandTotal })}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            PaginationBar(
                                slice = clientsSlice,
                                onPageChange = { newPage ->
                                    clientsPage = newPage
                                    coroutineScope.launch { listState.animateScrollToItem(3) }
                                },
                                testTagPrefix = "clients",
                                itemLabel = "clients"
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showCreateProjectDialog) {
        ProjectFormDialog(
            enabledTrades = enabledTrades,
            savedCustomers = savedCustomers,
            onDismiss = { showCreateProjectDialog = false },
            onSubmit = { title, addr, trade, desc, status, customerId, startEpoch ->
                onCreateProject(title, addr, trade, desc, customerId, startEpoch, status)
                showCreateProjectDialog = false
            }
        )
    }

    editingProject?.let { proj ->
        ProjectFormDialog(
            initialProject = proj,
            enabledTrades = enabledTrades,
            savedCustomers = savedCustomers,
            onDismiss = { editingProject = null },
            onSubmit = { title, addr, trade, desc, status, customerId, startEpoch ->
                onUpdateProject(
                    proj.copy(
                        title = title,
                        siteAddress = addr,
                        tradeCategory = trade.name,
                        description = desc,
                        status = status,
                        customerId = customerId,
                        startDateEpoch = startEpoch
                    )
                )
                editingProject = null
            }
        )
    }

    projectToDelete?.let { proj ->
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("Delete Local Project?") },
            text = { Text("Remove \"${proj.title}\" from your local Room project list? Saved quotations remain intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (selectedProjectId == proj.id) selectedProjectId = null
                        onDeleteProject(proj.id)
                        projectToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { projectToDelete = null }) { Text("Cancel") } }
        )
    }

    if (showCreateClientDialog || editingClient != null) {
        val target = editingClient
        ClientEditorDialog(
            initial = target,
            onDismiss = {
                showCreateClientDialog = false
                editingClient = null
            },
            onSave = { name, phone, email, company, addr, notes ->
                onSaveCustomer(target?.id ?: 0L, name, phone, email, company, addr, notes)
                showCreateClientDialog = false
                editingClient = null
            }
        )
    }

    clientToDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { clientToDelete = null },
            title = { Text("Remove Client Profile?") },
            text = { Text("Delete ${c.fullName} from saved clients? Saved quotations remain intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (selectedCustomerId == c.id) selectedCustomerId = null
                        onDeleteCustomer(c.id)
                        clientToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { clientToDelete = null }) { Text("Cancel") } }
        )
    }

    if (showPlanRatesDialog) {
        AlertDialog(
            onDismissRequest = { showPlanRatesDialog = false },
            title = { Text("Plan, Rates & Owner Payment") },
            text = {
                Box(
                    modifier = Modifier
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OwnerPaymentAndRatesCard(
                        config = paymentConfig,
                        session = session,
                        nowEpoch = nowEpoch,
                        defaultExpandedCalculator = true,
                        onRefreshSettings = onRefreshPaymentSettings
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPlanRatesDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun EmptyWorkspaceCard(
    title: String,
    subtitle: String,
    showIllustration: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_quotes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(150.dp, 110.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SavedQuoteCard(
    details: QuotationWithDetails,
    canDuplicate: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onRevise: () -> Unit,
    onDuplicate: () -> Unit,
    onUpdateStatus: (String) -> Unit
) {
    val q = details.quotation
    val trade = TradeType.entries.find { it.name == q.tradeType } ?: TradeType.ALUMINUM
    val accent = TradeAccentColor(trade)
    var confirmDelete by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val modeBadge = remember(q.blockSummaryJson, q.materialsSubtotal, q.scopeSummary) {
        val (mode, category) = com.example.data.repository.QuotationRepository.parseQuoteClassification(
            blockSummaryJson = q.blockSummaryJson,
            materialsSubtotal = q.materialsSubtotal
        )
        when {
            category == QuoteWorkCategory.MAINTENANCE && mode == QuoteExecutionMode.LABOR_ONLY -> "Labor • Maint."
            category == QuoteWorkCategory.MAINTENANCE && mode == QuoteExecutionMode.MATERIALS_ONLY -> "Mat. Only • Maint."
            category == QuoteWorkCategory.MAINTENANCE -> "Mat. • Maint."
            mode == QuoteExecutionMode.LABOR_ONLY -> "Labor-Only"
            mode == QuoteExecutionMode.MATERIALS_ONLY -> "Materials Only"
            q.scopeSummary.startsWith("LABOR-ONLY", ignoreCase = true) -> "Labor-Only"
            q.scopeSummary.startsWith("MATERIALS ONLY", ignoreCase = true) -> "Materials Only"
            q.scopeSummary.startsWith("MAINTENANCE", ignoreCase = true) -> "Maintenance"
            else -> null
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("quote_card_${q.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(
                        text = trade.shortTitle,
                        containerColor = accent.copy(alpha = 0.14f),
                        contentColor = accent
                    )
                    if (modeBadge != null) {
                        StatusPill(
                            text = modeBadge,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = q.quoteNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = q.status,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quote_menu_${q.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More quote actions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open & Preview PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpen()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Revise in Builder") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRevise()
                                }
                            )
                            if (canDuplicate) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate Copy") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onDuplicate()
                                    }
                                )
                            }
                            HorizontalDivider()
                            listOf("DRAFT", "SENT", "APPROVED").filterNot { it == q.status }.forEach { nextStatus ->
                                DropdownMenuItem(
                                    text = { Text("Mark as $nextStatus") },
                                    leadingIcon = { Icon(Icons.Default.CheckCircleOutline, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onUpdateStatus(nextStatus)
                                    }
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_quote_${q.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete quotation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = q.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val projectTag = details.project?.title?.takeIf { it.isNotBlank() }?.let { "  •  Project: $it" }.orEmpty()
            Text(
                text = "Client: ${q.clientName}  •  ${details.items.size} items  •  ${details.stages.size} stages$projectTag",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (q.clientAddress.isNotBlank()) {
                Text(
                    text = "Site: ${q.clientAddress}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Formatters.formatDate(q.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatNaira(q.grandTotal),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Quotation?") },
            text = { Text("Remove ${q.quoteNumber} for ${q.clientName} from this device?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
