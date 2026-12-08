// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.TradeType
import com.example.ui.components.OfflineStorageBanner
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
    onCreateQuote: (TradeType, ProjectEntity?, QuoteExecutionMode) -> Unit,
    onCreateProject: (
        title: String,
        siteAddress: String,
        trade: TradeType,
        description: String,
        customerId: Long?,
        startDateEpoch: Long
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
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(DashboardWorkspaceTab.QUOTES) }
    var quickMode by remember { mutableStateOf(QuoteExecutionMode.FULL_SUPPLY_AND_WORK) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<TradeType?>(null) }
    var selectedProjectId by remember { mutableStateOf<Long?>(null) }
    var quotesPage by remember { mutableIntStateOf(1) }
    var projectsPage by remember { mutableIntStateOf(1) }
    var clientsPage by remember { mutableIntStateOf(1) }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var projectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }
    var showCreateClientDialog by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    var clientToDelete by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val enabledTrades = remember(session) { session.enabledTrades() }

    LaunchedEffect(enabledTrades) {
        if (selectedFilter != null && selectedFilter !in enabledTrades) {
            selectedFilter = null
        }
    }

    LaunchedEffect(searchQuery, selectedFilter, selectedProjectId) {
        quotesPage = 1
    }
    LaunchedEffect(searchQuery) {
        projectsPage = 1
        clientsPage = 1
    }

    val filteredQuotes = remember(quotations, searchQuery, selectedFilter, selectedProjectId) {
        quotations.filter { item ->
            val matchesTrade = selectedFilter == null || item.quotation.tradeType == selectedFilter?.name
            val matchesProject = selectedProjectId == null || item.quotation.projectId == selectedProjectId
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                item.quotation.clientName.contains(q, ignoreCase = true) ||
                item.quotation.title.contains(q, ignoreCase = true) ||
                item.quotation.quoteNumber.contains(q, ignoreCase = true)
            matchesTrade && matchesProject && matchesQuery
        }
    }
    val quotesSlice = remember(filteredQuotes, quotesPage) {
        paginateItems(filteredQuotes, requestedPage = quotesPage, pageSize = 10)
    }
    LaunchedEffect(quotesSlice.currentPage) {
        if (quotesPage != quotesSlice.currentPage) quotesPage = quotesSlice.currentPage
    }

    val filteredProjects = remember(projects, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) projects
        else projects.filter { pwq ->
            pwq.project.title.contains(q, ignoreCase = true) ||
                pwq.project.siteAddress.contains(q, ignoreCase = true) ||
                pwq.project.tradeCategory.contains(q, ignoreCase = true)
        }
    }
    val projectsSlice = remember(filteredProjects, projectsPage) {
        paginateItems(filteredProjects, requestedPage = projectsPage, pageSize = 10)
    }
    LaunchedEffect(projectsSlice.currentPage) {
        if (projectsPage != projectsSlice.currentPage) projectsPage = projectsSlice.currentPage
    }

    val filteredClients = remember(customersWithQuotations, searchQuery) {
        val q = searchQuery.trim()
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
            contentPadding = PaddingValues(16.dp),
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
                                val subBadge = if (session.maxQuotes > 0) {
                                    "${session.quotesUsed}/${session.maxQuotes} • ${session.daysRemaining(nowEpoch)}d"
                                } else {
                                    "${session.daysRemaining(nowEpoch)}d"
                                }
                                StatusPill(
                                    text = subBadge,
                                    containerColor = BrassSoft,
                                    contentColor = Color(0xFF3E2A00)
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
                OfflineStorageBanner(isSupabaseConfigured = isSupabaseConfigured)
            }

            if (!session.isAdmin) {
                val daysLeft = session.daysRemaining(nowEpoch)
                val quotesLeft = session.remainingQuotes()
                val lowDays = daysLeft in 1L..5L
                val lowQuotes = session.maxQuotes > 0 && quotesLeft in 1..3
                if (lowDays || lowQuotes) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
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
                                val quotaPart = if (session.maxQuotes < 0) {
                                    "Unlimited quotes"
                                } else {
                                    "$quotesLeft of ${session.maxQuotes} quote(s) left"
                                }
                                Text(
                                    text = "Subscription Notice: $daysLeft day(s) remaining • $quotaPart before renewal is required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 2. Quick-Start Quote Strip (Full Supply / Labor Only / Maintenance + Horizontal Trade Carousel)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Start New Quote",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${enabledTrades.size} work type(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuoteExecutionMode.entries.forEach { mode ->
                            FilterChip(
                                selected = quickMode == mode,
                                onClick = { quickMode = mode },
                                label = { Text(mode.shortLabel) },
                                modifier = Modifier.testTag("dashboard_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(enabledTrades) { trade ->
                            TradeQuickCompactCard(
                                trade = trade,
                                modeLabel = quickMode.shortLabel,
                                onClick = { onCreateQuote(trade, null, quickMode) }
                            )
                        }
                    }
                }
            }

            // 3. Uncluttered M3 Workspace Tab Switcher (Quotes | Projects | Clients)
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
                            if (selectedProjectId != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Filtered to selected project",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(onClick = { selectedProjectId = null }) {
                                        Text("Show All Quotes")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search client name, job, or quote ref...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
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
                        }
                    }

                    if (filteredQuotes.isEmpty()) {
                        item {
                            EmptyWorkspaceCard(
                                title = if (quotations.isEmpty()) "No Quotes Yet" else "No Matching Quotes",
                                subtitle = "Pick a work type card above in Full Job, Labor Only, or Repairs mode to create a detailed Naira quote and PDF.",
                                showIllustration = quotations.isEmpty()
                            )
                        }
                    } else {
                        items(quotesSlice.items, key = { it.quotation.id }) { details ->
                            SavedQuoteCard(
                                details = details,
                                onOpen = { onOpenQuote(details.quotation.id) },
                                onDelete = { onDeleteQuote(details.quotation.id) }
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
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search building site or address...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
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
                                                onClick = { onCreateQuote(trade, proj, quickMode) },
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
                                    if (proj.description.isNotBlank()) {
                                        Text(
                                            text = proj.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val nextStatus = when (proj.status) {
                                        "PLANNING" -> "IN_PROGRESS"
                                        "IN_PROGRESS" -> "COMPLETED"
                                        else -> "PLANNING"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable { onUpdateProjectStatus(proj.id, nextStatus) }
                                    ) {
                                        Text(
                                            text = "${proj.status.replace('_', ' ')} (tap to cycle status)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search client name, phone, or site...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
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
                                modifier = Modifier.fillMaxWidth()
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

    if (showCreateProjectDialog) {
        ProjectFormDialog(
            enabledTrades = enabledTrades,
            savedCustomers = savedCustomers,
            onDismiss = { showCreateProjectDialog = false },
            onSubmit = { title, addr, trade, desc, _, customerId, startEpoch ->
                onCreateProject(title, addr, trade, desc, customerId, startEpoch)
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
}

@Composable
private fun TradeQuickCompactCard(
    trade: TradeType,
    modeLabel: String,
    onClick: () -> Unit
) {
    val accent = TradeAccentColor(trade)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .width(156.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("trade_card_${trade.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tradeIconFor(trade),
                            contentDescription = trade.title,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = trade.shortTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$modeLabel • ${trade.subtitle}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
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
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val q = details.quotation
    val trade = TradeType.entries.find { it.name == q.tradeType } ?: TradeType.ALUMINUM
    val accent = TradeAccentColor(trade)
    var confirmDelete by remember { mutableStateOf(false) }

    val modeBadge = remember(q.scopeSummary) {
        when {
            q.scopeSummary.startsWith("LABOR-ONLY", ignoreCase = true) -> "Labor-Only"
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
                    verticalAlignment = Alignment.CenterVertically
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = q.status,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("delete_quote_${q.id}")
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
