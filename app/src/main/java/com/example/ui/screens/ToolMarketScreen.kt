// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ToolListingEntity
import com.example.data.local.UserSession
import com.example.data.repository.PublicToolListingItem
import com.example.data.repository.TOOL_LISTING_CATEGORIES
import com.example.data.repository.ToolCondition
import com.example.data.repository.ToolLeasePeriod
import com.example.data.repository.ToolListingDraft
import com.example.data.repository.ToolListingType
import com.example.data.local.AdvertSubscriptionEntity
import com.example.domain.model.NIGERIA_STATES
import com.example.domain.model.lgasForState
import com.example.ui.components.AdvertBannerStrip
import com.example.ui.components.PlanTierBadge
import com.example.ui.components.RemoteThumbnail
import com.example.ui.components.ToolMarketSkeleton
import com.example.ui.components.formatWhatsAppDigits
import com.example.ui.viewmodel.ToolMarketUiState
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolMarketScreen(
    session: UserSession?,
    myTools: List<ToolListingEntity> = emptyList(),
    uiState: ToolMarketUiState,
    activeAdverts: List<AdvertSubscriptionEntity> = emptyList(),
    onRefreshMarket: (type: String, category: String, state: String, lga: String, availableOnly: Boolean, search: String) -> Unit,
    onSyncMyTools: () -> Unit = {},
    onSaveTool: (ToolListingDraft, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onToggleAvailability: (ToolListingEntity, Boolean) -> Unit = { _, _ -> },
    onDeleteTool: (ToolListingEntity) -> Unit = {},
    onClearMessages: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler { onBack() }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Peer Market, 1 = My Tools
    val effectiveTab = if (session == null) 0 else activeTab
    var searchText by rememberSaveable { mutableStateOf(uiState.searchQuery) }
    var categoryFilter by rememberSaveable { mutableStateOf(uiState.categoryFilter) }
    var stateFilter by rememberSaveable { mutableStateOf(uiState.stateFilter) }
    var lgaFilter by rememberSaveable { mutableStateOf(uiState.lgaFilter) }
    var typeFilter by rememberSaveable { mutableStateOf(uiState.typeFilter) }
    var availableOnly by rememberSaveable { mutableStateOf(uiState.availableOnly) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var stateMenuOpen by remember { mutableStateOf(false) }
    var lgaMenuOpen by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var showUpgradePrompt by remember { mutableStateOf(false) }
    var editingTool by remember { mutableStateOf<ToolListingEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<ToolListingEntity?>(null) }
    val canListTools = remember(session?.role, session?.planTier, session?.subscriptionStartEpoch) {
        session != null && com.example.domain.model.SiteSabiPlanEntitlements.canListToolsForLease(
            role = session.role,
            planTier = session.planTier,
            subscriptionStartEpoch = session.subscriptionStartEpoch,
            nowEpoch = System.currentTimeMillis()
        )
    }

    val ngn = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "NG")).apply { maximumFractionDigits = 0 }
    }

    LaunchedEffect(Unit) {
        onRefreshMarket(typeFilter, categoryFilter, stateFilter, lgaFilter, availableOnly, searchText)
    }

    LaunchedEffect(uiState.toastMessage, uiState.errorMessage) {
        val msg = uiState.toastMessage ?: uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("tools_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Column {
                        Text("Tools Exchange", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Tools for lease & sale by Artisans & Engineers",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (effectiveTab == 0) onRefreshMarket(typeFilter, categoryFilter, stateFilter, lgaFilter, availableOnly, searchText)
                            else onSyncMyTools()
                        },
                        modifier = Modifier.testTag("tools_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh tools")
                    }
                }
            )
        },
        floatingActionButton = {
            if (session != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (canListTools) {
                            editingTool = null
                            showEditor = true
                        } else {
                            showUpgradePrompt = true
                        }
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(if (canListTools) "List Tool" else "List Tool (Pro)") },
                    modifier = Modifier.testTag("fab_add_tool")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (session != null) {
                PrimaryTabRow(selectedTabIndex = effectiveTab) {
                    Tab(
                        selected = effectiveTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Peer Market (${uiState.marketItems.size})") },
                        modifier = Modifier.testTag("tools_tab_market")
                    )
                    Tab(
                        selected = effectiveTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("My Tools (${myTools.size})") },
                        modifier = Modifier.testTag("tools_tab_mine")
                    )
                }
            }

            if (effectiveTab == 0) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text("Search drill, scaffold, generator, owner…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        TextButton(
                            onClick = { onRefreshMarket(typeFilter, categoryFilter, stateFilter, lgaFilter, availableOnly, searchText) },
                            modifier = Modifier.testTag("tools_search_go")
                        ) { Text("Go") }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tools_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "LEASE" to "For Lease", "SALE" to "For Sale").forEach { (key, label) ->
                        FilterChip(
                            selected = typeFilter == key,
                            onClick = {
                                typeFilter = key
                                onRefreshMarket(key, categoryFilter, stateFilter, lgaFilter, availableOnly, searchText)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("tools_filter_${key.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = availableOnly,
                        onClick = {
                            val next = !availableOnly
                            availableOnly = next
                            onRefreshMarket(typeFilter, categoryFilter, stateFilter, lgaFilter, next, searchText)
                        },
                        label = { Text("Available only") },
                        modifier = Modifier.testTag("tools_filter_available_only")
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = categoryMenuOpen,
                    onExpandedChange = { categoryMenuOpen = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = categoryFilter.ifBlank { "All Tool Categories" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuOpen) },
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("tools_category_filter")
                    )
                    ExposedDropdownMenu(
                        expanded = categoryMenuOpen,
                        onDismissRequest = { categoryMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Tool Categories") },
                            onClick = {
                                categoryFilter = ""
                                categoryMenuOpen = false
                                onRefreshMarket(typeFilter, "", stateFilter, lgaFilter, availableOnly, searchText)
                            }
                        )
                        TOOL_LISTING_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    categoryFilter = cat
                                    categoryMenuOpen = false
                                    onRefreshMarket(typeFilter, cat, stateFilter, lgaFilter, availableOnly, searchText)
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = stateMenuOpen,
                        onExpandedChange = { stateMenuOpen = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = stateFilter.ifBlank { "All States" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("State") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateMenuOpen) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("tools_state_filter")
                        )
                        ExposedDropdownMenu(
                            expanded = stateMenuOpen,
                            onDismissRequest = { stateMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All States") },
                                onClick = {
                                    stateFilter = ""
                                    lgaFilter = ""
                                    stateMenuOpen = false
                                    onRefreshMarket(typeFilter, categoryFilter, "", "", availableOnly, searchText)
                                }
                            )
                            NIGERIA_STATES.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        stateFilter = st
                                        lgaFilter = ""
                                        stateMenuOpen = false
                                        onRefreshMarket(typeFilter, categoryFilter, st, "", availableOnly, searchText)
                                    }
                                )
                            }
                        }
                    }

                    val lgaOptions = remember(stateFilter) { lgasForState(stateFilter) }
                    ExposedDropdownMenuBox(
                        expanded = lgaMenuOpen && lgaOptions.isNotEmpty(),
                        onExpandedChange = { if (lgaOptions.isNotEmpty()) lgaMenuOpen = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = lgaFilter.ifBlank { "All LGAs" },
                            onValueChange = {},
                            readOnly = true,
                            enabled = lgaOptions.isNotEmpty(),
                            label = { Text("LGA") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = lgaMenuOpen) },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("tools_lga_filter")
                        )
                        ExposedDropdownMenu(
                            expanded = lgaMenuOpen && lgaOptions.isNotEmpty(),
                            onDismissRequest = { lgaMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All LGAs") },
                                onClick = {
                                    lgaFilter = ""
                                    lgaMenuOpen = false
                                    onRefreshMarket(typeFilter, categoryFilter, stateFilter, "", availableOnly, searchText)
                                }
                            )
                            lgaOptions.forEach { lga ->
                                DropdownMenuItem(
                                    text = { Text(lga) },
                                    onClick = {
                                        lgaFilter = lga
                                        lgaMenuOpen = false
                                        onRefreshMarket(typeFilter, categoryFilter, stateFilter, lga, availableOnly, searchText)
                                    }
                                )
                            }
                        }
                    }
                }

                if (uiState.isLoadingMarket) {
                    ToolMarketSkeleton(
                        itemCount = 4,
                        modifier = Modifier.weight(1f)
                    )
                } else if (uiState.marketItems.isEmpty()) {
                    ToolEmptyCard(
                        title = "No tools listed yet",
                        subtitle = "Be the first peer to lease or sell tools in this area. Tap 'List Tool' below."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        item {
                            AdvertBannerStrip(
                                adverts = activeAdverts,
                                placement = "TOOL_MARKET"
                            )
                        }
                        items(uiState.marketItems, key = { it.listingUid }) { item ->
                            PublicToolCard(
                                item = item,
                                isMine = session != null && item.ownerUserId == session.userId,
                                formatMoney = ngn::format,
                                onCall = {
                                    val safeTel = com.example.util.SafeGuards.buildSafeTelUri(item.effectivePhone)
                                    if (safeTel != null) {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel))) }
                                    }
                                },
                                onWhatsApp = {
                                    val safeUrl = com.example.util.SafeGuards.buildSafeWhatsAppUrl(
                                        item.effectiveWhatsapp,
                                        "Hello ${item.ownerDisplayName}, I saw your tool '${item.toolName}' on SiteSabi Tools Exchange. Is it available?"
                                    )
                                    if (safeUrl != null) {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                if (myTools.isEmpty()) {
                    ToolEmptyCard(
                        title = "You haven't listed any tools yet",
                        subtitle = "Earn extra income by leasing or selling idle drills, generators, scaffolds, and survey gear to fellow pros."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(myTools, key = { it.listingUid }) { tool ->
                            MyToolCard(
                                tool = tool,
                                formatMoney = ngn::format,
                                onToggleAvailable = { avail -> onToggleAvailability(tool, avail) },
                                onEdit = {
                                    editingTool = tool
                                    showEditor = true
                                },
                                onDelete = { pendingDelete = tool }
                            )
                        }
                    }
                }
            }
        }
    }

    val activeSession = session
    if (showEditor && activeSession != null) {
        ToolListingEditorDialog(
            session = activeSession,
            existing = editingTool,
            isSaving = uiState.isSaving,
            onDismiss = { showEditor = false },
            onSave = { draft ->
                onSaveTool(draft) {
                    showEditor = false
                    editingTool = null
                }
            }
        )
    }

    if (showUpgradePrompt) {
        com.example.ui.components.PlanUpgradePromptDialog(
            title = "Upgrade to Pro to List Tools",
            message = "Your 30-day free trial has ended. You can still browse and rent tools from other artisans for free. Upgrade to Pro to list your own tools and materials for lease or sale, unlock unlimited quotes, custom logo/PDF export, price-change alerts, and priority search placement.",
            onDismiss = { showUpgradePrompt = false }
        )
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove Tool Listing?") },
            text = { Text("Remove '${toDelete.toolName}' from the Peer Tools Exchange?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTool(toDelete)
                        pendingDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PublicToolCard(
    item: PublicToolListingItem,
    isMine: Boolean,
    formatMoney: (Double) -> String,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (item.imageUrl.isNotBlank()) {
                    RemoteThumbnail(
                        imageUrl = item.imageUrl,
                        contentDescription = item.toolName,
                        size = 56.dp,
                        widthPx = 280
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.toolName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        PlanTierBadge(planTier = item.planTier, role = item.ownerRole)
                    }
                    Text(
                        text = "${item.category} • ${item.conditionEnum.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = item.typeEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (item.typeEnum != ToolListingType.SALE && item.leaseRateNgn > 0.0) {
                    Text(
                        text = "${formatMoney(item.leaseRateNgn)}/${item.leasePeriodEnum.shortLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (item.typeEnum != ToolListingType.LEASE && item.salePriceNgn > 0.0) {
                    Text(
                        text = "Buy ${formatMoney(item.salePriceNgn)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (item.isNegotiable) {
                    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Text("Negotiable", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            if (item.depositNgn > 0.0) {
                Text(
                    text = "Refundable deposit: ${formatMoney(item.depositNgn)} • Qty: ${item.quantityAvailable}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Qty available: ${item.quantityAvailable}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.description.isNotBlank()) {
                Text(item.description, style = MaterialTheme.typography.bodySmall, maxLines = 3)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = buildString {
                        append(item.ownerDisplayName)
                        if (isMine) append(" (You)")
                        if (item.locationLine.isNotBlank()) append(" • ${item.locationLine}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.effectivePhone.isNotBlank() && !isMine) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onCall,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tool_call_${item.listingUid}")
                    ) {
                        Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call")
                    }
                    Button(
                        onClick = onWhatsApp,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tool_wa_${item.listingUid}")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp")
                    }
                }
            }
        }
    }
}

@Composable
private fun MyToolCard(
    tool: ToolListingEntity,
    formatMoney: (Double) -> String,
    onToggleAvailable: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val type = ToolListingType.fromWire(tool.listingType)
    val cond = ToolCondition.fromWire(tool.toolCondition)
    val period = ToolLeasePeriod.fromWire(tool.leasePeriod)
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (tool.isAvailable) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tool.toolName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${tool.category} • ${type.label} • ${cond.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = tool.isAvailable,
                    onCheckedChange = onToggleAvailable,
                    modifier = Modifier.testTag("my_tool_toggle_${tool.listingUid}")
                )
            }
            val priceParts = buildList {
                if (type != ToolListingType.SALE && tool.leaseRateNgn > 0.0) add("${formatMoney(tool.leaseRateNgn)}/${period.shortLabel}")
                if (type != ToolListingType.LEASE && tool.salePriceNgn > 0.0) add("Buy ${formatMoney(tool.salePriceNgn)}")
            }
            Text(
                text = (priceParts.joinToString(" • ").ifBlank { "No price set" }) + " • Qty ${tool.quantityAvailable}" + (if (tool.isSynced) " • Synced" else " • Pending sync"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = onEdit, modifier = Modifier.heightIn(min = 48.dp).testTag("my_tool_edit_${tool.listingUid}")) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp).testTag("my_tool_delete_${tool.listingUid}")) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun ToolEmptyCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Handyman,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
