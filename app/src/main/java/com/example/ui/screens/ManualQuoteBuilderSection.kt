// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.MaterialRateEntity
import com.example.data.local.ProjectWithQuotations
import com.example.domain.model.LineItemCategory
import com.example.domain.model.ManualDraftRow
import com.example.domain.model.StageEstimateDraft
import com.example.domain.model.TradeType
import com.example.domain.model.applyManualTotalPrice
import com.example.domain.model.applyManualUnitPrice
import com.example.domain.model.manualCardBlueprintsFor
import com.example.domain.model.manualStageNamesFor
import com.example.ui.components.DatePickerField
import com.example.ui.components.PaymentTermsPresetStrip
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.QuoteBuilderState
import com.example.util.Formatters

@Composable
fun ManualQuoteBuilderStepContent(
    activeStep: AutoGuideStep,
    state: QuoteBuilderState,
    marketRates: List<MaterialRateEntity>,
    availableServices: List<ArtisanServiceEntity>,
    onQuickAddService: () -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit,
    onAddManualRow: (LineItemCategory) -> Unit,
    onUpdateManualRow: (String, (ManualDraftRow) -> ManualDraftRow) -> Unit,
    onRemoveManualRow: (String) -> Unit,
    onPickRateForManual: (MaterialRateEntity, Int) -> Unit,
    onPickServiceForManual: (ArtisanServiceEntity) -> Unit,
    onEditStageDays: (String, Int) -> Unit,
    onEditStageDetails: (StageEstimateDraft) -> Unit = {},
    onJumpToClientStep: () -> Unit = {}
) {
    var showRatePicker by remember { mutableStateOf(false) }
    var showServicePicker by remember { mutableStateOf(false) }

    val stageNames = remember(state.selectedTrade, state.workCategory) {
        manualStageNamesFor(state.selectedTrade, state.workCategory)
    }
    val blueprints = remember(state.selectedTrade, state.executionMode, state.workCategory) {
        manualCardBlueprintsFor(
            tradeType = state.selectedTrade,
            executionMode = state.executionMode,
            workCategory = state.workCategory
        )
    }
    val draft = state.editableDraft

    when (activeStep) {
        AutoGuideStep.MANUAL_WORKMANSHIP -> {
            val laborBlueprint = blueprints.find { it.category == LineItemCategory.LABOR }
            if (laborBlueprint != null) {
                ManualBlueprintCard(
                    blueprint = laborBlueprint,
                    state = state,
                    stageNames = stageNames,
                    showWorkersField = true,
                    onUpdateState = onUpdateState,
                    onShowRatePicker = { showRatePicker = true },
                    onShowServicePicker = { showServicePicker = true },
                    onAddManualRow = onAddManualRow,
                    onUpdateManualRow = onUpdateManualRow,
                    onRemoveManualRow = onRemoveManualRow
                )
            }
        }

        AutoGuideStep.MANUAL_MATERIALS -> {
            val matBlueprint = blueprints.find { it.category == LineItemCategory.MATERIAL }
            if (matBlueprint != null) {
                ManualBlueprintCard(
                    blueprint = matBlueprint,
                    state = state,
                    stageNames = stageNames,
                    showWorkersField = false,
                    onUpdateState = onUpdateState,
                    onShowRatePicker = { showRatePicker = true },
                    onShowServicePicker = { showServicePicker = true },
                    onAddManualRow = onAddManualRow,
                    onUpdateManualRow = onUpdateManualRow,
                    onRemoveManualRow = onRemoveManualRow
                )
            }
        }

        AutoGuideStep.MANUAL_SERVICES -> {
            val svcBlueprint = blueprints.find { it.category == LineItemCategory.SERVICE }
            if (svcBlueprint != null) {
                ManualBlueprintCard(
                    blueprint = svcBlueprint,
                    state = state,
                    stageNames = stageNames,
                    showWorkersField = false,
                    onUpdateState = onUpdateState,
                    onShowRatePicker = { showRatePicker = true },
                    onShowServicePicker = { showServicePicker = true },
                    onAddManualRow = onAddManualRow,
                    onUpdateManualRow = onUpdateManualRow,
                    onRemoveManualRow = onRemoveManualRow
                )
            }
        }

        AutoGuideStep.MANUAL_ADJUSTMENTS -> {
            val adjBlueprint = blueprints.find { it.category == LineItemCategory.DAMAGES_PLUS }
            if (adjBlueprint != null) {
                ManualBlueprintCard(
                    blueprint = adjBlueprint,
                    state = state,
                    stageNames = stageNames,
                    showWorkersField = false,
                    onUpdateState = onUpdateState,
                    onShowRatePicker = { showRatePicker = true },
                    onShowServicePicker = { showServicePicker = true },
                    onAddManualRow = onAddManualRow,
                    onUpdateManualRow = onUpdateManualRow,
                    onRemoveManualRow = onRemoveManualRow
                )
            }
        }

        AutoGuideStep.MANUAL_TRANSPORT_TERMS -> {
            ManualTransportAndTermsCard(
                state = state,
                stages = draft?.stages.orEmpty(),
                onUpdateState = onUpdateState,
                onEditStageDays = onEditStageDays,
                onEditStageDetails = onEditStageDetails
            )
        }

        AutoGuideStep.MANUAL_REVIEW_SAVE -> {
            ManualReviewSummaryCard(
                state = state,
                draft = draft,
                onJumpToClientStep = onJumpToClientStep
            )
        }

        else -> Unit
    }

    if (showRatePicker) {
        ManualRatePickerDialog(
            rates = marketRates,
            currentTrade = state.selectedTrade,
            onDismiss = { showRatePicker = false },
            onPick = { rate ->
                onPickRateForManual(rate, 1)
                showRatePicker = false
            }
        )
    }

    if (showServicePicker) {
        ManualServicePickerDialog(
            services = availableServices,
            currentTrade = state.selectedTrade,
            onDismiss = { showServicePicker = false },
            onPick = { service ->
                onPickServiceForManual(service)
                showServicePicker = false
            },
            onCreateCustomService = {
                showServicePicker = false
                onQuickAddService()
            }
        )
    }
}

@Composable
private fun ManualBlueprintCard(
    blueprint: com.example.domain.model.ManualCardBlueprint,
    state: QuoteBuilderState,
    stageNames: Triple<String, String, String>,
    showWorkersField: Boolean,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit,
    onShowRatePicker: () -> Unit,
    onShowServicePicker: () -> Unit,
    onAddManualRow: (LineItemCategory) -> Unit,
    onUpdateManualRow: (String, (ManualDraftRow) -> ManualDraftRow) -> Unit,
    onRemoveManualRow: (String) -> Unit
) {
    val cardRows = remember(state.manualRows, blueprint.category) {
        if (blueprint.category == LineItemCategory.DAMAGES_PLUS) {
            state.manualRows.filter {
                it.category == LineItemCategory.DAMAGES_PLUS || it.category == LineItemCategory.DAMAGES_MINUS
            }
        } else {
            state.manualRows.filter { it.category == blueprint.category }
        }
    }
    val cardSubtotal = remember(cardRows) {
        cardRows.sumOf { row ->
            if (row.category == LineItemCategory.DAMAGES_MINUS) -row.totalPrice else row.totalPrice
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = blueprint.cardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = blueprint.cardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = if (cardSubtotal < 0.0) {
                        "-${Formatters.formatNaira(kotlin.math.abs(cardSubtotal))}"
                    } else {
                        Formatters.formatNaira(cardSubtotal)
                    },
                    containerColor = if (cardSubtotal < 0.0) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (cardSubtotal < 0.0) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }

            if (showWorkersField) {
                ManualFocusNumberField(
                    value = state.workerCount.toDouble(),
                    onValueChange = { parsed ->
                        onUpdateState { it.copy(workerCount = parsed.toInt().coerceIn(1, 200)) }
                    },
                    label = "Workers / Crew Size on Site",
                    isInteger = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_workers_input")
                )
            }

            if (blueprint.category == LineItemCategory.MATERIAL) {
                OutlinedButton(
                    onClick = onShowRatePicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("manual_pick_rate_btn")
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Saved Market Rate")
                }
            } else if (blueprint.category == LineItemCategory.SERVICE) {
                OutlinedButton(
                    onClick = onShowServicePicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("manual_pick_service_btn")
                ) {
                    Icon(Icons.Default.MiscellaneousServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Saved Service")
                }
            }

            if (cardRows.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No rows added yet. Tap the button below to add one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                cardRows.forEachIndexed { rowIdx, row ->
                    key(row.id) {
                        ManualDraftRowCard(
                            index = rowIdx,
                            row = row,
                            stageNames = stageNames,
                            namePlaceholder = blueprint.namePlaceholder,
                            specPlaceholder = blueprint.specPlaceholder,
                            isAdjustmentGroup = blueprint.category == LineItemCategory.DAMAGES_PLUS,
                            onChange = { transform -> onUpdateManualRow(row.id, transform) },
                            onDelete = { onRemoveManualRow(row.id) }
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = { onAddManualRow(blueprint.category) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("manual_add_${blueprint.category.name.lowercase()}")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(blueprint.addButtonLabel)
            }
        }
    }
}

@Composable
private fun ManualTransportAndTermsCard(
    state: QuoteBuilderState,
    stages: List<StageEstimateDraft>,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit,
    onEditStageDays: (String, Int) -> Unit,
    onEditStageDetails: (StageEstimateDraft) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Transport, Schedule & Payment Terms",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            ManualFocusNumberField(
                value = state.logisticsFee,
                onValueChange = { fee ->
                    onUpdateState { it.copy(logisticsFee = fee.coerceAtLeast(0.0)) }
                },
                label = "Transport & Delivery Fee (₦)",
                isInteger = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_logistics_input")
            )

            if (stages.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Stage Schedule (Tap stage to rename/edit milestone %)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                stages.forEach { stage ->
                    ManualStageDurationRow(
                        stage = stage,
                        onEditDays = { days -> onEditStageDays(stage.id, days) },
                        onEditStageDetails = { onEditStageDetails(stage) }
                    )
                }
            }

            HorizontalDivider()
            OutlinedTextField(
                value = state.notes,
                onValueChange = { v -> onUpdateState { it.copy(notes = v) } },
                label = { Text("Payment Terms & Client Notes") },
                placeholder = { Text("e.g. 70% mobilization before start, 30% on handover") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_notes_input")
            )
            PaymentTermsPresetStrip(
                currentNotes = state.notes,
                onSelectPreset = { preset -> onUpdateState { it.copy(notes = preset) } }
            )
        }
    }
}

@Composable
private fun ManualReviewSummaryCard(
    state: QuoteBuilderState,
    draft: com.example.domain.model.CalculatedQuoteDraft?,
    onJumpToClientStep: () -> Unit
) {
    if (state.clientName.isBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("manual_client_missing_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Client name is missing. Enter client details before saving.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onJumpToClientStep,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Enter Client")
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Manual Quotation Summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (state.clientName.isNotBlank()) {
                Text(
                    text = "Client: ${state.clientName}${if (state.title.isNotBlank()) " • ${state.title}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ManualSummaryRow("Workmanship (${state.workerCount} workers)", Formatters.formatNaira(draft?.effectiveLaborFee ?: 0.0))
            ManualSummaryRow("Materials & Supplies", Formatters.formatNaira(draft?.materialsSubtotal ?: 0.0))
            if ((draft?.servicesSubtotal ?: 0.0) > 0.0) {
                ManualSummaryRow("Extra Site Services", Formatters.formatNaira(draft?.servicesSubtotal ?: 0.0))
            }
            val netAdj = draft?.damagesNetAdjustment ?: 0.0
            if (netAdj != 0.0) {
                val prefix = if (netAdj >= 0) "+" else "-"
                ManualSummaryRow("Adjustments (+/-)", prefix + Formatters.formatNaira(kotlin.math.abs(netAdj)))
            }
            ManualSummaryRow("Transport & Logistics", Formatters.formatNaira(state.logisticsFee))
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FINAL GRAND TOTAL",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.formatNaira(draft?.grandTotal ?: 0.0),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun ManualQuoteBuilderContent(
    state: QuoteBuilderState,
    savedCustomers: List<CustomerProfileEntity>,
    savedProjects: List<ProjectWithQuotations>,
    marketRates: List<MaterialRateEntity>,
    availableServices: List<ArtisanServiceEntity>,
    onSelectCustomer: (CustomerProfileEntity) -> Unit,
    onSelectProject: (ProjectWithQuotations?) -> Unit,
    onQuickAddClient: () -> Unit,
    onQuickAddProject: () -> Unit,
    onQuickAddService: () -> Unit,
    onUpdateState: ((QuoteBuilderState) -> QuoteBuilderState) -> Unit,
    onAddManualRow: (LineItemCategory) -> Unit,
    onUpdateManualRow: (String, (ManualDraftRow) -> ManualDraftRow) -> Unit,
    onRemoveManualRow: (String) -> Unit,
    onPickRateForManual: (MaterialRateEntity, Int) -> Unit,
    onPickServiceForManual: (ArtisanServiceEntity) -> Unit,
    onEditStageDays: (String, Int) -> Unit,
    onEditStageDetails: (StageEstimateDraft) -> Unit = {}
) {
    var showRatePicker by remember { mutableStateOf(false) }
    var showServicePicker by remember { mutableStateOf(false) }
    var projectFilterQuery by remember { mutableStateOf("") }
    var customerFilterQuery by remember { mutableStateOf("") }

    val stageNames = remember(state.selectedTrade, state.workCategory) {
        manualStageNamesFor(state.selectedTrade, state.workCategory)
    }
    val blueprints = remember(state.selectedTrade, state.executionMode, state.workCategory) {
        manualCardBlueprintsFor(
            tradeType = state.selectedTrade,
            executionMode = state.executionMode,
            workCategory = state.workCategory
        )
    }
    val draft = state.editableDraft

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Client & Work Details",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onQuickAddClient,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("manual_quick_add_client_btn")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Client", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onQuickAddProject,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("manual_quick_add_project_btn")
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Project", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (savedProjects.isNotEmpty()) {
                Text(
                    text = "Add to Existing Project",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (savedProjects.size > 4) {
                    OutlinedTextField(
                        value = projectFilterQuery,
                        onValueChange = { projectFilterQuery = it },
                        placeholder = { Text("Search projects...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (projectFilterQuery.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = { projectFilterQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear project search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_project_search_input")
                    )
                }
                val filteredProjects = remember(savedProjects, projectFilterQuery, state.selectedProjectId) {
                    if (projectFilterQuery.isBlank()) savedProjects
                    else savedProjects.filter { pwq ->
                        pwq.project.id == state.selectedProjectId ||
                            pwq.project.title.contains(projectFilterQuery, ignoreCase = true) ||
                            pwq.project.siteAddress.contains(projectFilterQuery, ignoreCase = true) ||
                            (pwq.customerProfile?.fullName?.contains(projectFilterQuery, ignoreCase = true) == true)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedProjectId == null,
                            onClick = { onSelectProject(null) },
                            label = { Text("Standalone Quote") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    items(filteredProjects, key = { it.project.id }) { pwq ->
                        FilterChip(
                            selected = state.selectedProjectId == pwq.project.id,
                            onClick = { onSelectProject(pwq) },
                            label = { Text(pwq.project.title) },
                            modifier = Modifier.minimumInteractiveComponentSize()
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
                if (savedCustomers.size > 4) {
                    OutlinedTextField(
                        value = customerFilterQuery,
                        onValueChange = { customerFilterQuery = it },
                        placeholder = { Text("Search saved clients...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (customerFilterQuery.isNotBlank()) {
                            {
                                IconButton(
                                    onClick = { customerFilterQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear client search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_customer_search_input")
                    )
                }
                val filteredCustomers = remember(savedCustomers, customerFilterQuery, state.selectedCustomerId) {
                    if (customerFilterQuery.isBlank()) savedCustomers
                    else savedCustomers.filter { c ->
                        c.id == state.selectedCustomerId ||
                            c.fullName.contains(customerFilterQuery, ignoreCase = true) ||
                            c.phone.contains(customerFilterQuery, ignoreCase = true) ||
                            c.companyOrLabel.contains(customerFilterQuery, ignoreCase = true)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        FilterChip(
                            selected = state.selectedCustomerId == customer.id,
                            onClick = { onSelectCustomer(customer) },
                            label = { Text(customer.fullName) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.clientName,
                onValueChange = { v -> onUpdateState { it.copy(clientName = v, selectedCustomerId = null) } },
                label = { Text("Client Name *") },
                supportingText = if (state.clientName.isBlank()) {
                    { Text("Required before saving quote") }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_client_name")
            )
            OutlinedTextField(
                value = state.title,
                onValueChange = { v -> onUpdateState { it.copy(title = v) } },
                label = { Text("Job / Work Title (Optional)") },
                placeholder = { Text("e.g. Gate Welding or Full Rewiring") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_job_title")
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1.4f)) {
                    DatePickerField(
                        label = "Start Date",
                        dateEpoch = state.projectStartDateEpoch,
                        onDateSelected = { epoch -> onUpdateState { it.copy(projectStartDateEpoch = epoch) } },
                        testTag = "manual_start_date"
                    )
                }
                ManualFocusNumberField(
                    value = state.workerCount.toDouble(),
                    onValueChange = { parsed ->
                        onUpdateState { it.copy(workerCount = parsed.toInt().coerceIn(1, 200)) }
                    },
                    label = "Workers",
                    isInteger = true,
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("manual_workers_input")
                )
            }
        }
    }

    blueprints.forEach { blueprint ->
        ManualBlueprintCard(
            blueprint = blueprint,
            state = state,
            stageNames = stageNames,
            showWorkersField = false,
            onUpdateState = onUpdateState,
            onShowRatePicker = { showRatePicker = true },
            onShowServicePicker = { showServicePicker = true },
            onAddManualRow = onAddManualRow,
            onUpdateManualRow = onUpdateManualRow,
            onRemoveManualRow = onRemoveManualRow
        )
    }

    ManualTransportAndTermsCard(
        state = state,
        stages = draft?.stages.orEmpty(),
        onUpdateState = onUpdateState,
        onEditStageDays = onEditStageDays,
        onEditStageDetails = onEditStageDetails
    )

    ManualReviewSummaryCard(
        state = state,
        draft = draft,
        onJumpToClientStep = {}
    )

    if (showRatePicker) {
        ManualRatePickerDialog(
            rates = marketRates,
            currentTrade = state.selectedTrade,
            onDismiss = { showRatePicker = false },
            onPick = { rate ->
                onPickRateForManual(rate, 1)
                showRatePicker = false
            }
        )
    }

    if (showServicePicker) {
        ManualServicePickerDialog(
            services = availableServices,
            currentTrade = state.selectedTrade,
            onDismiss = { showServicePicker = false },
            onPick = { service ->
                onPickServiceForManual(service)
                showServicePicker = false
            },
            onCreateCustomService = {
                showServicePicker = false
                onQuickAddService()
            }
        )
    }
}

@Composable
private fun ManualDraftRowCard(
    index: Int,
    row: ManualDraftRow,
    stageNames: Triple<String, String, String>,
    namePlaceholder: String,
    specPlaceholder: String,
    isAdjustmentGroup: Boolean,
    onChange: ((ManualDraftRow) -> ManualDraftRow) -> Unit,
    onDelete: () -> Unit
) {
    val isDeduction = row.category == LineItemCategory.DAMAGES_MINUS
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDeduction) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Row ${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = (if (isDeduction) "-" else "") + Formatters.formatNaira(row.totalPrice),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDeduction) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manual_delete_row_${row.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove row ${index + 1}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (isAdjustmentGroup) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = row.category == LineItemCategory.DAMAGES_PLUS,
                        onClick = { onChange { it.copy(category = LineItemCategory.DAMAGES_PLUS) } },
                        label = { Text("+ Buffer / Extra") },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = row.category == LineItemCategory.DAMAGES_MINUS,
                        onClick = { onChange { it.copy(category = LineItemCategory.DAMAGES_MINUS) } },
                        label = { Text("- Deduction / Discount") },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    )
                }
            }

            OutlinedTextField(
                value = row.name,
                onValueChange = { v -> onChange { it.copy(name = v) } },
                label = { Text("Item / Task Name") },
                placeholder = { Text(namePlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_row_name_${row.id}")
            )

            OutlinedTextField(
                value = row.specification,
                onValueChange = { v -> onChange { it.copy(specification = v) } },
                label = { Text("Details / Size / Brand Note (Optional)") },
                placeholder = { Text(specPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ManualFocusNumberField(
                    value = row.quantity,
                    onValueChange = { q -> onChange { it.copy(quantity = q.coerceAtLeast(0.0)) } },
                    label = "Qty",
                    isInteger = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_row_qty_${row.id}")
                )
                OutlinedTextField(
                    value = row.unit,
                    onValueChange = { v -> onChange { it.copy(unit = v) } },
                    label = { Text("Unit") },
                    placeholder = { Text("pcs, bags") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ManualFocusNumberField(
                    value = row.unitPrice,
                    onValueChange = { p -> onChange { applyManualUnitPrice(it, p) } },
                    label = "Unit Price (₦)",
                    isInteger = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_row_price_${row.id}")
                )
                ManualFocusNumberField(
                    value = row.totalPrice,
                    onValueChange = { total -> onChange { applyManualTotalPrice(it, total) } },
                    label = "Total Price (₦)",
                    isInteger = false,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_row_total_${row.id}")
                )
            }

            val stageOptions = remember(stageNames) {
                listOf(
                    1 to "Stage 1",
                    2 to "Stage 2",
                    3 to "Stage 3",
                    0 to "Services"
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(stageOptions, key = { it.first }) { (order, chipLabel) ->
                    val resolvedName = when (order) {
                        1 -> stageNames.first
                        2 -> stageNames.second
                        3 -> stageNames.third
                        else -> "Optional Site & Engineering Services"
                    }
                    FilterChip(
                        selected = row.stageOrder == order,
                        onClick = {
                            onChange { it.copy(stageOrder = order, stageName = resolvedName) }
                        },
                        label = { Text(chipLabel) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualStageDurationRow(
    stage: StageEstimateDraft,
    onEditDays: (Int) -> Unit,
    onEditStageDetails: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onEditStageDetails)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Stage ${stage.stageOrder}: ${stage.stageName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit stage name and milestone",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "Est. finish ${Formatters.formatDate(stage.estimatedCompletionEpoch)} (${stage.milestonePercent}%)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ManualFocusNumberField(
            value = stage.durationDays.toDouble(),
            onValueChange = { d -> onEditDays(d.toInt().coerceIn(1, 365)) },
            label = "Days",
            isInteger = true,
            modifier = Modifier.width(86.dp)
        )
    }
}

@Composable
private fun ManualFocusNumberField(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    isInteger: Boolean,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val formatFn: (Double) -> String = { v ->
        if (v == 0.0) ""
        else if (isInteger || v % 1.0 == 0.0) v.toLong().toString()
        else Formatters.formatQty(v)
    }
    var text by remember { mutableStateOf(formatFn(value)) }

    LaunchedEffect(value, isFocused) {
        if (!isFocused) {
            text = formatFn(value)
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = if (isInteger) raw.filter { it.isDigit() } else raw.filter { it.isDigit() || it == '.' }
            text = filtered
            if (filtered.isEmpty()) {
                onValueChange(0.0)
            } else {
                filtered.toDoubleOrNull()?.let { parsed ->
                    if (parsed >= 0.0) onValueChange(parsed)
                }
            }
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        keyboardOptions = KeyboardOptions(keyboardType = if (isInteger) KeyboardType.Number else KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier.onFocusChanged { isFocused = it.isFocused }
    )
}

@Composable
private fun ManualSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ManualRatePickerDialog(
    rates: List<MaterialRateEntity>,
    currentTrade: TradeType,
    onDismiss: () -> Unit,
    onPick: (MaterialRateEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(rates, query, currentTrade) {
        val base = if (query.isBlank()) rates else rates.filter {
            it.label.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
        }
        base.sortedByDescending { it.category.contains(currentTrade.shortTitle, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pick Saved Market Rate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close rate picker")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search cement, rod, pipe, glass...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.rateKey }) { rate ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onPick(rate) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(rate.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${rate.category} • per ${rate.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.formatNaira(rate.effectiveUnitPriceNgn()),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualServicePickerDialog(
    services: List<ArtisanServiceEntity>,
    currentTrade: TradeType,
    onDismiss: () -> Unit,
    onPick: (ArtisanServiceEntity) -> Unit,
    onCreateCustomService: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(services, query, currentTrade) {
        val base = if (query.isBlank()) services else services.filter {
            it.name.contains(query, ignoreCase = true) || it.tradeCategory.contains(query, ignoreCase = true)
        }
        base.sortedByDescending { it.tradeCategory.contains(currentTrade.shortTitle, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pick Saved Site Service", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close service picker")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search scaffold, pressure test, visit...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = onCreateCustomService,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create New Saved Service")
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { svc ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onPick(svc) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(svc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${svc.tradeCategory} • ${svc.estimatedDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.formatNaira(svc.unitPriceNgn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
