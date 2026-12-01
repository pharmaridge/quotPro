package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.ProjectWithQuotations
import com.example.data.local.UserSession
import com.example.domain.model.LineItemCategory
import com.example.domain.model.LineItemDraft
import com.example.domain.model.TradeType
import com.example.ui.components.DatePickerField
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
    var editingItem by remember { mutableStateOf<LineItemDraft?>(null) }
    val enabledTrades = remember(session) { session.enabledTrades() }

    LaunchedEffect(enabledTrades, state.selectedTrade) {
        if (state.selectedTrade !in enabledTrades && enabledTrades.isNotEmpty()) {
            onSelectTrade(enabledTrades.first())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quotation Studio") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("builder_back_btn")) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ESTIMATED GRAND TOTAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = Formatters.formatNaira(grandTotal),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onSave,
                        enabled = !state.isSaving,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("save_quote_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Quote")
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
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Branded Stamp Info
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PDF Header: ${session.businessName} (${session.fullName}) • Footer: Powered by Quote Ridge",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Trade Selector (Stacked Business Verticals assigned to this account)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(enabledTrades) { trade ->
                        FilterChip(
                            selected = state.selectedTrade == trade,
                            onClick = { onSelectTrade(trade) },
                            label = { Text(trade.shortTitle) },
                            modifier = Modifier.testTag("builder_trade_${trade.name.lowercase()}")
                        )
                    }
                }

                // Client & Project Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. Client & Project Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (savedProjects.isNotEmpty()) {
                            Text(
                                text = "Link to Saved Room Project",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = state.selectedProjectId == null,
                                        onClick = { onSelectProject(null) },
                                        label = { Text("Auto / New Project") }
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
                                text = "Quick-fill Saved Client Profile",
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
                            label = { Text("Project Title (Optional)") },
                            placeholder = { Text("e.g. 3-Bedroom Duplex Windows & Doors") },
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
                            label = "Project Start Date",
                            dateEpoch = state.projectStartDateEpoch,
                            onDateSelected = { epoch -> onUpdateState { it.copy(projectStartDateEpoch = epoch) } },
                            testTag = "builder_start_date"
                        )
                    }
                }

                // Trade Specifications & Dimensions Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. ${state.selectedTrade.title} Dimensions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        when (state.selectedTrade) {
                            TradeType.ALUMINUM -> AluminumConfigSection(
                                config = state.aluminumConfig,
                                onChange = { cfg -> onUpdateState { it.copy(aluminumConfig = cfg) } }
                            )
                            TradeType.WELDING -> WeldingConfigSection(
                                config = state.weldingConfig,
                                onChange = { cfg -> onUpdateState { it.copy(weldingConfig = cfg) } }
                            )
                            TradeType.BLOCKWORK -> BlockworkConfigSection(
                                config = state.blockworkConfig,
                                blockDamageSummary = state.editableDraft?.blockDamageSummary,
                                onChange = { cfg -> onUpdateState { it.copy(blockworkConfig = cfg) } }
                            )
                            TradeType.ROOFING_WOOD -> RoofingWoodConfigSection(
                                config = state.roofingWoodConfig,
                                onChange = { cfg -> onUpdateState { it.copy(roofingWoodConfig = cfg) } }
                            )
                        }
                    }
                }

                // Artisan & Site Engineer Services (Room Catalog)
                if (availableServices.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("3. Artisan & Site Services (Room)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Tap services to include in this quotation:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                            var qtyStr by remember(selected.serviceId) {
                                                mutableStateOf(Formatters.formatQty(selected.quantity))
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
                                                modifier = Modifier.width(72.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Labor, Workers & Logistics Card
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
                            Text("4. Labor Workers & Logistics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            var workersText by remember(state.workerCount) { mutableStateOf(state.workerCount.toString()) }
                            OutlinedTextField(
                                value = workersText,
                                onValueChange = { raw ->
                                    workersText = raw
                                    raw.toIntOrNull()?.let { w ->
                                        if (w >= 1) onUpdateState { it.copy(workerCount = w) }
                                    }
                                },
                                label = { Text("No. of Workers") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("builder_workers_input")
                            )

                            val effectiveLabor = state.customLaborFee ?: state.editableDraft?.laborFee ?: 0.0
                            var laborText by remember(state.customLaborFee, state.editableDraft?.laborFee) {
                                mutableStateOf(effectiveLabor.toLong().toString())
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
                                label = { Text("Labor Fee (₦)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("builder_labor_input")
                            )
                        }
                        var logisticsText by remember(state.logisticsFee) { mutableStateOf(state.logisticsFee.toLong().toString()) }
                        OutlinedTextField(
                            value = logisticsText,
                            onValueChange = { raw ->
                                logisticsText = raw
                                raw.toDoubleOrNull()?.let { l ->
                                    if (l >= 0.0) onUpdateState { it.copy(logisticsFee = l) }
                                }
                            },
                            label = { Text("Transport & Site Logistics (₦)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = { v -> onUpdateState { it.copy(notes = v) } },
                            label = { Text("Additional Client Notes / Payment Terms") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Stage-by-Stage Completion Dates Card
                val draft = state.editableDraft
                if (draft != null) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "5. Estimated Conclusion by Stages",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            draft.stages.forEach { stage ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${stage.stageOrder}. ${stage.stageName}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Est. Completion: ${Formatters.formatDate(stage.estimatedCompletionEpoch)} (${stage.milestonePercent}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    var daysText by remember(stage.id, stage.durationDays) { mutableStateOf(stage.durationDays.toString()) }
                                    OutlinedTextField(
                                        value = daysText,
                                        onValueChange = { raw ->
                                            daysText = raw
                                            raw.toIntOrNull()?.let { d ->
                                                if (d >= 1) onEditStageDays(stage.id, d)
                                            }
                                        },
                                        label = { Text("Days") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.width(74.dp)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }

                    // Calculated Bill of Materials & Services Preview
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "6. Materials & Services Breakdown (Tap to Adjust)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            draft.lineItems.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingItem = item }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                Spacer(Modifier.height(16.dp))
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
