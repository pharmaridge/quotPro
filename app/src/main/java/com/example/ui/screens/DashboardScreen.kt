package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import com.example.domain.model.TradeType
import com.example.ui.components.OfflineStorageBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassSoft
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    session: UserSession,
    quotations: List<QuotationWithDetails>,
    projects: List<ProjectWithQuotations>,
    savedCustomers: List<CustomerProfileEntity>,
    customersWithQuotations: List<CustomerWithQuotations>,
    isSupabaseConfigured: Boolean,
    onCreateQuote: (TradeType, ProjectEntity?) -> Unit,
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
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<TradeType?>(null) }
    var selectedProjectId by remember { mutableStateOf<Long?>(null) }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var showClientsDialog by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }
    val enabledTrades = remember(session) { session.enabledTrades() }

    LaunchedEffect(enabledTrades) {
        if (selectedFilter != null && selectedFilter !in enabledTrades) {
            selectedFilter = null
        }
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Artisan / Site Engineer Personal Branded Business Header Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.businessName.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Welcome, ${session.fullName}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val subBadge = if (session.maxQuotes > 0) {
                                "${quotations.size}/${session.maxQuotes} • ${session.daysRemaining()}d"
                            } else {
                                "${session.daysRemaining()}d left"
                            }
                            StatusPill(
                                text = subBadge,
                                containerColor = BrassSoft,
                                contentColor = Color(0xFF3E2A00)
                            )
                        }
                        Text(
                            text = "Your personal business branding is stamped on every PDF you print, with \"Powered by Quote Ridge\" in the footer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Column {
                                Text("PROJECTS", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                Text(
                                    text = "${projects.size}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text("SAVED QUOTES", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                Text(
                                    text = "${quotations.size}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text("PORTFOLIO VALUE", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                Text(
                                    text = Formatters.formatNaira(quotations.sumOf { it.quotation.grandTotal }),
                                    style = MaterialTheme.typography.titleLarge,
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

            // Local Projects (Room) Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Local Projects (Room)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { showClientsDialog = true },
                            modifier = Modifier.testTag("open_clients_btn")
                        ) {
                            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clients (${savedCustomers.size})")
                        }
                        TextButton(
                            onClick = { showCreateProjectDialog = true },
                            modifier = Modifier.testTag("add_project_btn")
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Project")
                        }
                    }
                }

                if (projects.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No projects yet. Tap \"New Project\" or save any quotation to create a local project automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(projects, key = { it.project.id }) { pwq ->
                            val proj = pwq.project
                            val trade = TradeType.entries.find { it.name == proj.tradeCategory } ?: TradeType.ALUMINUM
                            val isSelected = selectedProjectId == proj.id
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .width(230.dp)
                                    .clickable {
                                        selectedProjectId = if (isSelected) null else proj.id
                                    }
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
                                        StatusPill(
                                            text = trade.shortTitle,
                                            containerColor = TradeAccentColor(trade).copy(alpha = 0.14f),
                                            contentColor = TradeAccentColor(trade)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onCreateQuote(trade, proj) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Add quote to project", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { editingProject = proj },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("edit_project_${proj.id}")
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit project", modifier = Modifier.size(17.dp))
                                            }
                                            IconButton(
                                                onClick = { projectToDelete = proj },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("delete_project_${proj.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete project",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = proj.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pwq.quotations.size} quote(s) • ${proj.siteAddress.ifBlank { "On-site" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
                                            text = "${proj.status.replace('_', ' ')} (tap to update)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Trade Quick Launch Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "New Quotation by Trade",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (enabledTrades.size < TradeType.entries.size) {
                        Text(
                            text = "Assigned Verticals: ${enabledTrades.joinToString(" • ") { it.shortTitle }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    enabledTrades.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { trade ->
                                TradeQuickCard(
                                    trade = trade,
                                    icon = tradeIcon(trade),
                                    onClick = { onCreateQuote(trade, null) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Search & Filter Saved Quotes
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedProjectId != null) "Project Quotations" else "Saved Quotations (On-Device)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedProjectId != null) {
                        TextButton(onClick = { selectedProjectId = null }) {
                            Text("Show All")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search client, project title, or quote ref...") },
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
                Spacer(Modifier.height(8.dp))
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

            if (filteredQuotes.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_quotes),
                                contentDescription = "No quotations yet",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(160.dp, 120.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = if (quotations.isEmpty()) "No Quotations Yet" else "No Matching Quotations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap any trade card above to enter dimensions in mm, cm, m, ft, or inches and generate an itemized Naira quote & branded PDF.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredQuotes, key = { it.quotation.id }) { details ->
                    SavedQuoteCard(
                        details = details,
                        onOpen = { onOpenQuote(details.quotation.id) },
                        onDelete = { onDeleteQuote(details.quotation.id) }
                    )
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

    if (showClientsDialog) {
        ClientsDirectoryDialog(
            customers = customersWithQuotations,
            onDismiss = { showClientsDialog = false },
            onSaveClient = onSaveCustomer,
            onDeleteClient = onDeleteCustomer
        )
    }

    projectToDelete?.let { proj ->
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("Delete Local Project?") },
            text = { Text("Remove \"${proj.title}\" from your local Room project list? Existing saved quotations will remain intact.") },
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
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

private fun tradeIcon(trade: TradeType): ImageVector = when (trade) {
    TradeType.ALUMINUM -> Icons.Default.Window
    TradeType.WELDING -> Icons.Default.Hardware
    TradeType.BLOCKWORK -> Icons.Default.Foundation
    TradeType.ROOFING_WOOD -> Icons.Default.Roofing
}

@Composable
private fun TradeQuickCard(
    trade: TradeType,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = TradeAccentColor(trade)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("trade_card_${trade.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = trade.title,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = trade.shortTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = trade.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = trade.shortTitle,
                        containerColor = accent.copy(alpha = 0.14f),
                        contentColor = accent
                    )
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
            Text(
                text = "Client: ${q.clientName}  •  ${details.items.size} items  •  ${details.stages.size} stages",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
