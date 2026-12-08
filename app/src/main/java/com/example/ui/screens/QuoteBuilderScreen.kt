// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.UserSession
import com.example.domain.model.LineItemCategory
import com.example.domain.model.LineItemDraft
import com.example.domain.model.PractitionerTier
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.TradeType
import com.example.ui.components.DatePickerField
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.ui.components.tradeIconFor
import com.example.ui.viewmodel.QuoteBuilderState
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteBuilderScreen(
    session: UserSession,
    state: QuoteBuilderState,
    savedCustomers: List<CustomerProfileEntity>,
    savedProjects: List<ProjectWithQuotations>,
    availableServices: List<ArtisanServiceEntity>,
    onBack: () -> Unit,
    onSelectTrade: (TradeType) -> Unit,
    onSelectCustomer: (CustomerProfileEntity) -> Unit,
    onSelectProject: (ProjectWithQuotations?) -> Unit,
    onToggleService: (ArtisanServiceEntity) -> Unit,
    onUpdateServiceQty: (Long, Double) -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit,
    onEditLineItem: (String, Double, Double) -> Unit,
    onEditStageDays: (String, Int) -> Unit,
    onSave: () -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) }
    var step1Tab by remember { mutableIntStateOf(0) }
    var editingItem by remember { mutableStateOf<LineItemDraft?>(null) }
    var servicesExpanded by remember { mutableStateOf(state.selectedServices.isNotEmpty()) }
    val scrollState = rememberScrollState()
    val enabledTrades = remember(session) { session.enabledTrades() }

    BackHandler(enabled = currentStep > 0) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    LaunchedEffect(currentStep, step1Tab) {
        scrollState.scrollTo(0)
    }

    LaunchedEffect(enabledTrades, state.selectedTrade) {
        if (state.selectedTrade !in enabledTrades && enabledTrades.isNotEmpty()) {
            onSelectTrade(enabledTrades.first())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Create Quotation", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${state.selectedTrade.shortTitle} • ${state.executionMode.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { if (currentStep > 0) currentStep-- else onBack() },
                        modifier = Modifier.testTag("builder_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            val grandTotal = state.editableDraft?.grandTotal ?: 0.0
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL QUOTE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatNaira(grandTotal),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (currentStep > 0) {
                                OutlinedButton(
                                    onClick = { currentStep-- },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("builder_prev_btn")
                                ) {
                                    Text("Back")
                                }
                            }
                            if (currentStep < 2) {
                                Button(
                                    onClick = { currentStep++ },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("builder_next_btn")
                                ) {
                                    Text(if (currentStep == 0) "Next: Sizes" else "Check Price")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Button(
                                    onClick = onSave,
                                    enabled = !state.isSaving,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("save_quote_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Quote")
                                }
                            }
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BuilderStepIndicator(
                    currentStep = currentStep,
                    onSelectStep = { currentStep = it }
                )

                when (currentStep) {
                    0 -> BuilderStepOneClientAndMode(
                        session = session,
                        state = state,
                        step1Tab = step1Tab,
                        onSelectStep1Tab = { step1Tab = it },
                        enabledTrades = enabledTrades,
                        savedCustomers = savedCustomers,
                        savedProjects = savedProjects,
                        onSelectTrade = onSelectTrade,
                        onSelectCustomer = onSelectCustomer,
                        onSelectProject = onSelectProject,
                        onUpdateState = onUpdateState
                    )

                    1 -> BuilderStepTwoSpecsAndScope(
                        state = state,
                        availableServices = availableServices,
                        servicesExpanded = servicesExpanded,
                        onToggleExpandServices = { servicesExpanded = !servicesExpanded },
                        onToggleService = onToggleService,
                        onUpdateServiceQty = onUpdateServiceQty,
                        onUpdateState = onUpdateState
                    )

                    else -> BuilderStepThreeReviewAndSave(
                        session = session,
                        state = state,
                        onJumpToClientStep = {
                            currentStep = 0
                            step1Tab = 1
                        },
                        onEditLineItem = { editingItem = it },
                        onEditStageDays = onEditStageDays
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    editingItem?.let { item ->
        var qtyInput by remember(item.id) { mutableStateOf(Formatters.formatQty(item.quantity)) }
        var rateInput by remember(item.id) { mutableStateOf(item.unitPrice.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Adjust Line Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it },
                        label = { Text("Quantity (${item.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = { Text("Unit Rate (₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val q = qtyInput.toDoubleOrNull() ?: item.quantity
                        val r = rateInput.toDoubleOrNull() ?: item.unitPrice
                        onEditLineItem(item.id, q, r)
                        editingItem = null
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BuilderStepIndicator(
    currentStep: Int,
    onSelectStep: (Int) -> Unit
) {
    val steps = listOf("1. Job & Client", "2. Sizes & Work", "3. Price & Save")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEachIndexed { idx, label ->
            val selected = currentStep == idx
            val completed = idx < currentStep
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    selected -> MaterialTheme.colorScheme.primary
                    completed -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectStep(idx) }
                    .testTag("builder_step_$idx")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            selected -> MaterialTheme.colorScheme.onPrimary
                            completed -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuilderStepOneClientAndMode(
    session: UserSession,
    state: QuoteBuilderState,
    step1Tab: Int,
    onSelectStep1Tab: (Int) -> Unit,
    enabledTrades: List<TradeType>,
    savedCustomers: List<CustomerProfileEntity>,
    savedProjects: List<ProjectWithQuotations>,
    onSelectTrade: (TradeType) -> Unit,
    onSelectCustomer: (CustomerProfileEntity) -> Unit,
    onSelectProject: (ProjectWithQuotations?) -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        SecondaryTabRow(selectedTabIndex = step1Tab.coerceIn(0, 1)) {
            Tab(
                selected = step1Tab == 0,
                onClick = { onSelectStep1Tab(0) },
                text = {
                    Text(
                        text = "Trade & Level",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (step1Tab == 0) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("builder_step1_tab_trade")
            )
            Tab(
                selected = step1Tab == 1,
                onClick = { onSelectStep1Tab(1) },
                text = {
                    val clientLabel = if (state.clientName.isBlank()) "Client & Site *" else "Client & Site"
                    Text(
                        text = clientLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (step1Tab == 1) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("builder_step1_tab_client")
            )
        }
    }

    if (step1Tab == 0) {
        // 1. Execution Mode, Practitioner Level & Trade Vertical
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("How Are You Quoting?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuoteExecutionMode.entries.forEach { mode ->
                        val selected = state.executionMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateState { it.copy(executionMode = mode) } },
                            label = { Text(mode.shortLabel, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_${mode.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = state.executionMode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()
                Text("Quotation Detail Level (Artisan / Site Engineer)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PractitionerTier.entries.forEach { tier ->
                        FilterChip(
                            selected = state.practitionerTier == tier,
                            onClick = { onUpdateState { it.copy(practitionerTier = tier) } },
                            label = { Text(tier.shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tier_${tier.name.lowercase()}")
                        )
                    }
                }
                Text(
                    text = state.practitionerTier.siteNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider()
                Text("Choose Type of Work", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(enabledTrades) { trade ->
                        val accent = TradeAccentColor(trade)
                        FilterChip(
                            selected = state.selectedTrade == trade,
                            onClick = { onSelectTrade(trade) },
                            leadingIcon = {
                                Icon(
                                    imageVector = tradeIconFor(trade),
                                    contentDescription = null,
                                    tint = if (state.selectedTrade == trade) MaterialTheme.colorScheme.primary else accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(trade.shortTitle) },
                            modifier = Modifier.testTag("builder_trade_${trade.name.lowercase()}")
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.clientName.isBlank()) "Client Details Pending" else "Client: ${state.clientName}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.clientName.isBlank()) "Tap tab above or button to pick/enter client" else "Ready • ${state.title.ifBlank { state.selectedTrade.shortTitle }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = { onSelectStep1Tab(1) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(if (state.clientName.isBlank()) "Enter Client" else "Edit Client")
                }
            }
        }
    } else {
        // 2. Client & Project Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Client & Job Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (savedProjects.isNotEmpty()) {
                    Text(
                        text = "Add to Existing Project",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.selectedProjectId == null,
                                onClick = { onSelectProject(null) },
                                label = { Text("New Project") }
                            )
                        }
                        items(savedProjects, key = { it.project.id }) { pwq ->
                            FilterChip(
                                selected = state.selectedProjectId == pwq.project.id,
                                onClick = { onSelectProject(pwq) },
                                label = { Text(pwq.project.title) }
                            )
                        }
                    }
                }
                if (savedCustomers.isNotEmpty()) {
                    Text(
                        text = "Pick Saved Client",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedCustomers, key = { it.id }) { customer ->
                            FilterChip(
                                selected = state.selectedCustomerId == customer.id,
                                onClick = { onSelectCustomer(customer) },
                                label = { Text(customer.fullName) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = state.clientName,
                    onValueChange = { v -> onUpdateState { it.copy(clientName = v, selectedCustomerId = null) } },
                    label = { Text("Client Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("builder_client_name")
                )
                OutlinedTextField(
                    value = state.title,
                    onValueChange = { v -> onUpdateState { it.copy(title = v) } },
                    label = { Text("Job Title (Optional)") },
                    placeholder = { Text("e.g. Lekki 4-Bed Solar & Inverter Setup") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("builder_project_title")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.clientPhone,
                        onValueChange = { v -> onUpdateState { it.copy(clientPhone = v) } },
                        label = { Text("Client Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.clientAddress,
                        onValueChange = { v -> onUpdateState { it.copy(clientAddress = v) } },
                        label = { Text("Site Address") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                DatePickerField(
                    label = "Work Start Date",
                    dateEpoch = state.projectStartDateEpoch,
                    onDateSelected = { epoch -> onUpdateState { it.copy(projectStartDateEpoch = epoch) } },
                    testTag = "builder_start_date"
                )
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "PDF Branding: ${session.businessName} (${session.fullName}) • Footer: Powered by Quote Ridge",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuilderStepTwoSpecsAndScope(
    state: QuoteBuilderState,
    availableServices: List<ArtisanServiceEntity>,
    servicesExpanded: Boolean,
    onToggleExpandServices: () -> Unit,
    onToggleService: (ArtisanServiceEntity) -> Unit,
    onUpdateServiceQty: (Long, Double) -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit
) {
    val isMaintenance = state.executionMode == QuoteExecutionMode.MAINTENANCE
    var step2Tab by remember(state.selectedTrade, isMaintenance) { mutableIntStateOf(0) }

    if (state.executionMode == QuoteExecutionMode.LABOR_ONLY) {
        LaborOnlyChecklistBanner(
            checklistCount = state.editableDraft?.clientSuppliedChecklist?.size ?: 0,
            includeMinorConsumables = state.includeMinorConsumablesInLaborOnly,
            onToggleMinorConsumables = { checked ->
                onUpdateState { it.copy(includeMinorConsumablesInLaborOnly = checked) }
            }
        )
    }

    val tabTitles = if (isMaintenance) {
        listOf("Faults & Scope" to "builder_tab_faults", "Crew & Terms" to "builder_tab_crew")
    } else {
        listOf(
            "Specs & Grade" to "builder_tab_specs",
            "Sizes & Scope" to "builder_tab_sizes",
            "Crew & Terms" to "builder_tab_crew"
        )
    }
    val safeTab = step2Tab.coerceIn(0, tabTitles.lastIndex)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        SecondaryTabRow(selectedTabIndex = safeTab) {
            tabTitles.forEachIndexed { idx, (label, tag) ->
                Tab(
                    selected = safeTab == idx,
                    onClick = { step2Tab = idx },
                    text = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (safeTab == idx) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(tag)
                )
            }
        }
    }

    val isCrewTab = if (isMaintenance) safeTab == 1 else safeTab == 2

    if (!isCrewTab) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isMaintenance -> "${state.selectedTrade.shortTitle} Maintenance & Faults"
                        safeTab == 0 -> "${state.selectedTrade.shortTitle} • Market Grade & Specs"
                        else -> "${state.selectedTrade.shortTitle} • Measurements & Scope"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (isMaintenance) {
                    MaintenanceConfigSection(
                        tradeType = state.selectedTrade,
                        config = state.maintenanceConfig,
                        practitionerTier = state.practitionerTier,
                        onChange = { cfg -> onUpdateState { it.copy(maintenanceConfig = cfg) } }
                    )
                } else {
                    val isLaborOnly = state.executionMode == QuoteExecutionMode.LABOR_ONLY
                    when (state.selectedTrade) {
                        TradeType.ALUMINUM -> AluminumConfigSection(
                            config = state.aluminumConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(aluminumConfig = cfg) } }
                        )
                        TradeType.WELDING -> WeldingConfigSection(
                            config = state.weldingConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(weldingConfig = cfg) } }
                        )
                        TradeType.BLOCKWORK -> BlockworkConfigSection(
                            config = state.blockworkConfig,
                            blockDamageSummary = state.editableDraft?.blockDamageSummary,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(blockworkConfig = cfg) } }
                        )
                        TradeType.ROOFING_WOOD -> RoofingWoodConfigSection(
                            config = state.roofingWoodConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(roofingWoodConfig = cfg) } }
                        )
                        TradeType.ELECTRICAL -> ElectricalConfigSection(
                            config = state.electricalConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(electricalConfig = cfg) } }
                        )
                        TradeType.PLUMBING -> PlumbingConfigSection(
                            config = state.plumbingConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(plumbingConfig = cfg) } }
                        )
                        TradeType.SOLAR -> SolarConfigSection(
                            config = state.solarConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(solarConfig = cfg) } }
                        )
                        TradeType.TILING -> TilingConfigSection(
                            config = state.tilingConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(tilingConfig = cfg) } }
                        )
                        TradeType.POP -> PopConfigSection(
                            config = state.popConfig,
                            isLaborOnly = isLaborOnly,
                            practitionerTier = state.practitionerTier,
                            subTabFilter = safeTab,
                            onChange = { cfg -> onUpdateState { it.copy(popConfig = cfg) } }
                        )
                    }
                }
            }
        }
    } else {
        // Collapsible Artisan Services
        if (availableServices.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleExpandServices),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Optional Extra Site Services", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (state.selectedServices.isEmpty()) "Tap to add extra jobs (${availableServices.size} available)" else "${state.selectedServices.size} added",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Icon(
                            imageVector = if (servicesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (servicesExpanded) "Hide extra services" else "Show extra services"
                        )
                    }

                    AnimatedVisibility(visible = servicesExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            availableServices.forEach { svc ->
                                val selected = state.selectedServices.find { it.serviceId == svc.id }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleService(svc) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected != null) Icons.Default.CheckCircle else Icons.Default.Build,
                                            contentDescription = null,
                                            tint = if (selected != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(svc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = "${svc.tradeCategory} • ${Formatters.formatNaira(svc.unitPriceNgn)} / ${svc.unitLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (selected != null) {
                                            var qtyFocused by remember(selected.serviceId) { mutableStateOf(false) }
                                            var qtyStr by remember(selected.serviceId) {
                                                mutableStateOf(Formatters.formatQty(selected.quantity))
                                            }
                                            LaunchedEffect(selected.quantity, qtyFocused) {
                                                if (!qtyFocused) {
                                                    qtyStr = Formatters.formatQty(selected.quantity)
                                                }
                                            }
                                            OutlinedTextField(
                                                value = qtyStr,
                                                onValueChange = { raw ->
                                                    qtyStr = raw
                                                    raw.toDoubleOrNull()?.let { q -> onUpdateServiceQty(svc.id, q) }
                                                },
                                                label = { Text("Qty") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .width(72.dp)
                                                    .onFocusChanged { qtyFocused = it.isFocused }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Crew, Labor Fee & Transport
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Workers, Workmanship & Transport", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    var workersFocused by remember { mutableStateOf(false) }
                    var workersText by remember { mutableStateOf(state.workerCount.toString()) }
                    LaunchedEffect(state.workerCount, workersFocused) {
                        if (!workersFocused) {
                            workersText = state.workerCount.toString()
                        }
                    }
                    OutlinedTextField(
                        value = workersText,
                        onValueChange = { raw ->
                            workersText = raw
                            raw.toIntOrNull()?.let { w ->
                                if (w >= 1) onUpdateState { it.copy(workerCount = w) }
                            }
                        },
                        label = { Text("Workers on Site") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { workersFocused = it.isFocused }
                            .testTag("builder_workers_input")
                    )

                    val effectiveLabor = state.customLaborFee ?: state.editableDraft?.effectiveLaborFee ?: 0.0
                    var laborFocused by remember { mutableStateOf(false) }
                    var laborText by remember {
                        mutableStateOf(effectiveLabor.toLong().toString())
                    }
                    LaunchedEffect(effectiveLabor, laborFocused) {
                        if (!laborFocused) {
                            laborText = effectiveLabor.toLong().toString()
                        }
                    }
                    OutlinedTextField(
                        value = laborText,
                        onValueChange = { raw ->
                            laborText = raw
                            if (raw.isBlank()) {
                                onUpdateState { it.copy(customLaborFee = null) }
                            } else {
                                raw.toDoubleOrNull()?.let { f ->
                                    if (f >= 0.0) onUpdateState { it.copy(customLaborFee = f) }
                                }
                            }
                        },
                        label = {
                            Text(if (state.executionMode == QuoteExecutionMode.FULL_SUPPLY_AND_WORK) "Workmanship Fee (₦)" else "Total Labor Price (₦)")
                        },
                        trailingIcon = if (state.customLaborFee != null) {
                            {
                                TextButton(
                                    onClick = {
                                        onUpdateState { it.copy(customLaborFee = null) }
                                        laborFocused = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text("Auto", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.5f)
                            .onFocusChanged { laborFocused = it.isFocused }
                            .testTag("builder_labor_input")
                    )
                }
                var logisticsFocused by remember { mutableStateOf(false) }
                var logisticsText by remember { mutableStateOf(state.logisticsFee.toLong().toString()) }
                LaunchedEffect(state.logisticsFee, logisticsFocused) {
                    if (!logisticsFocused) {
                        logisticsText = state.logisticsFee.toLong().toString()
                    }
                }
                OutlinedTextField(
                    value = logisticsText,
                    onValueChange = { raw ->
                        logisticsText = raw
                        if (raw.isEmpty()) {
                            onUpdateState { it.copy(logisticsFee = 0.0) }
                        } else {
                            raw.toDoubleOrNull()?.let { l ->
                                if (l >= 0.0) onUpdateState { it.copy(logisticsFee = l) }
                            }
                        }
                    },
                    label = { Text("Transport & Delivery Fee (₦)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { logisticsFocused = it.isFocused }
                )
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = { v -> onUpdateState { it.copy(notes = v) } },
                    label = { Text("Payment Terms / Client Note") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            "70% Mobilization • 14-day material price validity" to "70% Mobilization (14d)",
                            "60% Deposit • 30% Mid-Work • 10% Handover" to "60 / 30 / 10 Split",
                            "Material price valid 7 days; client provides water & site access" to "7-Day Price Validity"
                        )
                    ) { (presetText, chipLabel) ->
                        FilterChip(
                            selected = state.notes.contains(presetText, ignoreCase = true),
                            onClick = { onUpdateState { it.copy(notes = presetText) } },
                            label = { Text(chipLabel) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuilderStepThreeReviewAndSave(
    session: UserSession,
    state: QuoteBuilderState,
    onJumpToClientStep: () -> Unit,
    onEditLineItem: (LineItemDraft) -> Unit,
    onEditStageDays: (String, Int) -> Unit
) {
    val draft = state.editableDraft ?: return
    var step3Tab by remember { mutableIntStateOf(0) }
    var stageFilter by remember(state.selectedTrade, state.executionMode) { mutableStateOf<Int?>(null) }

    if (state.clientName.isBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Client name is missing. Enter client details before saving this quotation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onJumpToClientStep) {
                    Text("Step 1")
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        SecondaryTabRow(selectedTabIndex = step3Tab) {
            Tab(
                selected = step3Tab == 0,
                onClick = { step3Tab = 0 },
                text = { Text("Summary & Dates", fontWeight = if (step3Tab == 0) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("builder_tab_summary")
            )
            Tab(
                selected = step3Tab == 1,
                onClick = { step3Tab = 1 },
                text = { Text("Stage Prices (${draft.lineItems.size})", fontWeight = if (step3Tab == 1) FontWeight.Bold else FontWeight.Medium) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("builder_tab_stages")
            )
        }
    }

    val stageLookup = remember(draft.stages) { draft.stages.associateBy { it.stageOrder } }
    val groupedStages = remember(draft.lineItems, draft.stages) {
        val grouped = draft.lineItems.groupBy { it.stageOrder }
        val orderedKeys = (draft.stages.map { it.stageOrder } + grouped.keys)
            .distinct()
            .sortedWith(compareBy { if (it <= 0) Int.MAX_VALUE else it })
        orderedKeys.mapNotNull { order ->
            val itemsForStage = grouped[order].orEmpty()
            if (itemsForStage.isEmpty()) null else order to itemsForStage
        }
    }

    if (step3Tab == 0) {
        // Financial Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quote Cost Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Client: ${state.clientName.ifBlank { "(Not entered yet)" }} • Prepared by ${session.businessName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                if (draft.materialsSubtotal > 0.0) {
                    SummaryRow(
                        if (draft.executionMode == QuoteExecutionMode.LABOR_ONLY) "Small Site Consumables" else "Materials / Parts",
                        Formatters.formatNaira(draft.materialsSubtotal)
                    )
                }
                if (draft.servicesSubtotal > 0.0) {
                    SummaryRow("Extra Site Services", Formatters.formatNaira(draft.servicesSubtotal))
                }
                if (draft.damagesNetAdjustment != 0.0) {
                    SummaryRow("Extra / Broken Blocks (+/-)", Formatters.formatNaira(draft.damagesNetAdjustment))
                }
                SummaryRow("Workmanship (${draft.workerCount} worker(s))", Formatters.formatNaira(draft.effectiveLaborFee))
                SummaryRow("Transport & Delivery", Formatters.formatNaira(draft.logisticsFee))
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("FINAL TOTAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = Formatters.formatNaira(draft.grandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Client-Supplied Readiness Checklist (Labor-Only)
        if (draft.clientSuppliedChecklist.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Materials Client Should Buy (${draft.clientSuppliedChecklist.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Printed automatically on your Labor-Only PDF so the client knows what to have ready on site:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    draft.clientSuppliedChecklist.forEachIndexed { idx, line ->
                        Text("${idx + 1}. $line", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Stage Schedule Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Work Stages & Finish Dates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                draft.stages.forEach { stage ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${stage.stageOrder}. ${stage.stageName}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Finish Date: ${Formatters.formatDate(stage.estimatedCompletionEpoch)} (${stage.milestonePercent}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        var daysFocused by remember(stage.id) { mutableStateOf(false) }
                        var daysText by remember(stage.id) { mutableStateOf(stage.durationDays.toString()) }
                        LaunchedEffect(stage.durationDays, daysFocused) {
                            if (!daysFocused) {
                                daysText = stage.durationDays.toString()
                            }
                        }
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { raw ->
                                daysText = raw
                                raw.toIntOrNull()?.let { d -> if (d >= 1) onEditStageDays(stage.id, d) }
                            },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .width(74.dp)
                                .onFocusChanged { daysFocused = it.isFocused }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
        }
    } else {
        // Stage-by-Stage Itemized Breakdown Cards + Horizontal Stage Filter
        Text(
            text = "Price Breakdown by Stage (Tap Any Row to Edit)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        if (groupedStages.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = stageFilter == null,
                        onClick = { stageFilter = null },
                        label = { Text("All Stages") }
                    )
                }
                items(groupedStages, key = { it.first }) { (stageOrder, _) ->
                    val label = if (stageOrder == 0) "Services" else "Stage $stageOrder"
                    FilterChip(
                        selected = stageFilter == stageOrder,
                        onClick = { stageFilter = if (stageFilter == stageOrder) null else stageOrder },
                        label = { Text(label) }
                    )
                }
            }
        }

        val visibleStages = remember(groupedStages, stageFilter) {
            if (stageFilter == null) groupedStages else groupedStages.filter { it.first == stageFilter }
        }

        visibleStages.forEach { (stageOrder, stageItems) ->
            val stageMeta = stageLookup[stageOrder]
            val stageTitle = when {
                stageMeta != null -> "Stage ${stageMeta.stageOrder}: ${stageMeta.stageName}"
                stageOrder == 0 -> "Optional Site & Engineering Services"
                else -> stageItems.firstOrNull { it.stageName.isNotBlank() }?.stageName ?: "Stage $stageOrder"
            }
            val stageSubtotal = stageItems.sumOf { item ->
                if (item.category == LineItemCategory.DAMAGES_MINUS) -item.totalPrice else item.totalPrice
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (stageMeta != null) {
                                Text(
                                    text = "${stageMeta.durationDays} day(s) • Est. ${Formatters.formatDate(stageMeta.estimatedCompletionEpoch)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = Formatters.formatNaira(stageSubtotal),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    stageItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (item.category == LineItemCategory.LABOR) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditLineItem(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                                        when (item.category) {
                                            LineItemCategory.LABOR -> StatusPill(
                                                text = "Labor",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            LineItemCategory.SERVICE -> StatusPill(
                                                text = "Service",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            LineItemCategory.DAMAGES_PLUS -> StatusPill(
                                                text = "+Buffer",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            else -> Unit
                                        }
                                    }
                                    Text(item.specification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${Formatters.formatQty(item.quantity)} ${item.unit} × ${Formatters.formatNaira(item.unitPrice)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val prefix = if (item.category == LineItemCategory.DAMAGES_MINUS) "-" else ""
                                    Text(
                                        text = prefix + Formatters.formatNaira(item.totalPrice),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.category == LineItemCategory.DAMAGES_MINUS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Edit item", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
