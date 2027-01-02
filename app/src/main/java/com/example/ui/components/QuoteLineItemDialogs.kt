// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.GENERAL_ENGINEERING_CATEGORY
import com.example.domain.model.LineItemCategory
import com.example.domain.model.TradeType
import com.example.domain.model.catalogCategory
import com.example.util.Formatters

@Composable
fun PaymentTermsPresetStrip(
    currentNotes: String,
    onSelectPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember {
        listOf(
            "70% Mobilization • 14-day material price validity" to "70% Mobilization (14d)",
            "60% Deposit • 30% Mid-Work • 10% Handover" to "60 / 30 / 10 Split",
            "80% Materials Advance • 20% Balance on Commissioning" to "80 / 20 Advance",
            "Material price valid 7 days; client provides water & site access" to "7-Day Price Validity"
        )
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        items(presets) { (presetText, chipLabel) ->
            FilterChip(
                selected = currentNotes.contains(presetText, ignoreCase = true),
                onClick = { onSelectPreset(presetText) },
                label = { Text(chipLabel) }
            )
        }
    }
}

@Composable
fun AddCustomLineItemDialog(
    stageOptions: List<Pair<Int, String>>,
    onDismiss: () -> Unit,
    onAdd: (
        category: LineItemCategory,
        name: String,
        specification: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        stageOrder: Int,
        stageName: String
    ) -> Unit
) {
    val categories = remember {
        listOf(
            LineItemCategory.MATERIAL to "Material",
            LineItemCategory.LABOR to "Labor",
            LineItemCategory.SERVICE to "Service",
            LineItemCategory.DAMAGES_PLUS to "+Buffer",
            LineItemCategory.DAMAGES_MINUS to "-Deduction"
        )
    }
    val resolvedStages = remember(stageOptions) {
        val base = stageOptions.toMutableList()
        if (base.none { it.first == 0 }) {
            base.add(0 to "Optional Site & Engineering Services")
        }
        base
    }

    var selectedCategory by remember { mutableStateOf(LineItemCategory.MATERIAL) }
    var selectedStage by remember(resolvedStages) {
        mutableStateOf(resolvedStages.firstOrNull { it.first > 0 } ?: resolvedStages.first())
    }
    var name by remember { mutableStateOf("") }
    var spec by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("pcs") }
    var rateText by remember { mutableStateOf("") }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val parsedQty = qtyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedRate = rateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewTotal = parsedQty * parsedRate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Line Item") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                errMsg?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { (cat, label) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                if (cat == LineItemCategory.SERVICE) {
                                    resolvedStages.find { it.first == 0 }?.let { selectedStage = it }
                                } else if (selectedStage.first == 0) {
                                    resolvedStages.firstOrNull { it.first > 0 }?.let { selectedStage = it }
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("add_item_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                Text("Assign to Work Stage", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(resolvedStages, key = { it.first }) { pair ->
                        val chipTitle = if (pair.first == 0) "Extra Services" else "Stage ${pair.first}"
                        FilterChip(
                            selected = selectedStage.first == pair.first,
                            onClick = { selectedStage = pair },
                            label = { Text(chipTitle) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errMsg = null },
                    label = { Text("Item / Job Name *") },
                    placeholder = { Text("e.g. Scaffolding Hire or Extra Lintels") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_item_name_input")
                )
                OutlinedTextField(
                    value = spec,
                    onValueChange = { spec = it },
                    label = { Text("Specification / Brand Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; errMsg = null },
                        label = { Text("Qty *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_item_qty_input")
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("pcs, bags, lot") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_item_unit_input")
                    )
                }
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it; errMsg = null },
                    label = { Text("Unit Rate (₦) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_item_rate_input")
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Line Amount", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = (if (selectedCategory == LineItemCategory.DAMAGES_MINUS) "-" else "") + Formatters.formatNaira(previewTotal),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedCategory == LineItemCategory.DAMAGES_MINUS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = qtyText.toDoubleOrNull()
                    val r = rateText.toDoubleOrNull()
                    when {
                        name.isBlank() -> errMsg = "Item name is required."
                        q == null || q < 0.0 -> errMsg = "Enter a valid non-negative quantity."
                        r == null || r < 0.0 -> errMsg = "Enter a valid non-negative rate."
                        else -> {
                            onAdd(
                                selectedCategory,
                                name,
                                spec,
                                q,
                                unit.ifBlank { "unit" },
                                r,
                                selectedStage.first,
                                selectedStage.second
                            )
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_add_item_btn")
            ) {
                Text("Add Line")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditLineItemFlexibleDialog(
    title: String = "Adjust Line Item",
    initialName: String,
    initialSpecification: String,
    initialQuantity: Double,
    initialUnit: String,
    initialUnitPrice: Double,
    canResetOverride: Boolean = false,
    onResetOverride: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onApply: (
        name: String,
        specification: String,
        quantity: Double,
        unit: String,
        unitPrice: Double
    ) -> Unit,
    initialCategory: LineItemCategory? = null,
    categoryOptions: List<Pair<LineItemCategory, String>> = emptyList(),
    initialStageOrder: Int? = null,
    stageOptions: List<Pair<Int, String>> = emptyList(),
    onApplyExtended: ((
        name: String,
        specification: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        category: LineItemCategory?,
        stageOrder: Int?,
        stageName: String?
    ) -> Unit)? = null
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var specInput by remember(initialSpecification) { mutableStateOf(initialSpecification) }
    var qtyInput by remember(initialQuantity) { mutableStateOf(Formatters.formatQty(initialQuantity)) }
    var unitInput by remember(initialUnit) { mutableStateOf(initialUnit) }
    var rateInput by remember(initialUnitPrice) {
        mutableStateOf(
            if (initialUnitPrice % 1.0 == 0.0) initialUnitPrice.toLong().toString() else initialUnitPrice.toString()
        )
    }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedStage by remember(initialStageOrder, stageOptions) {
        mutableStateOf(
            stageOptions.find { it.first == initialStageOrder }
                ?: if (initialStageOrder != null) initialStageOrder to (if (initialStageOrder == 0) "Optional Site & Engineering Services" else "Stage $initialStageOrder") else null
        )
    }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val liveQty = qtyInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val liveRate = rateInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                errMsg?.let { message ->
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (categoryOptions.isNotEmpty() && selectedCategory != null) {
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categoryOptions) { (cat, label) ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(label) },
                                modifier = Modifier.testTag("edit_item_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
                if (stageOptions.isNotEmpty()) {
                    Text("Work Stage", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(stageOptions, key = { it.first }) { pair ->
                            val chipTitle = if (pair.first == 0) "Extra Services" else "Stage ${pair.first}"
                            FilterChip(
                                selected = selectedStage?.first == pair.first,
                                onClick = { selectedStage = pair },
                                label = { Text(chipTitle) },
                                modifier = Modifier.testTag("edit_item_stage_${pair.first}")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it; errMsg = null },
                    label = { Text("Item Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_item_name_input")
                )
                OutlinedTextField(
                    value = specInput,
                    onValueChange = { specInput = it },
                    label = { Text("Specification / Note") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it; errMsg = null },
                        label = { Text("Quantity *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_item_qty_input")
                    )
                    OutlinedTextField(
                        value = unitInput,
                        onValueChange = { unitInput = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = rateInput,
                    onValueChange = { rateInput = it; errMsg = null },
                    label = { Text("Unit Rate (₦) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_item_rate_input")
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Updated Line Total", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = (if (selectedCategory == LineItemCategory.DAMAGES_MINUS) "-" else "") + Formatters.formatNaira(liveQty * liveRate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedCategory == LineItemCategory.DAMAGES_MINUS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (canResetOverride || onDelete != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canResetOverride && onResetOverride != null) {
                            TextButton(
                                onClick = onResetOverride,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset Rate")
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        if (onDelete != null) {
                            TextButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dialog_delete_item_btn")
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Remove line item",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Remove Item", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qVal = qtyInput.toDoubleOrNull()
                    val rVal = rateInput.toDoubleOrNull()
                    when {
                        nameInput.isBlank() -> errMsg = "Item name cannot be blank."
                        qVal == null || qVal < 0.0 || rVal == null || rVal < 0.0 ->
                            errMsg = "Enter valid non-negative numbers."
                        else -> {
                            val cleanName = nameInput.trim()
                            val cleanSpec = specInput.trim()
                            val cleanUnit = unitInput.trim().ifBlank { initialUnit }
                            if (onApplyExtended != null) {
                                onApplyExtended(
                                    cleanName,
                                    cleanSpec,
                                    qVal,
                                    cleanUnit,
                                    rVal,
                                    selectedCategory,
                                    selectedStage?.first,
                                    selectedStage?.second
                                )
                            } else {
                                onApply(cleanName, cleanSpec, qVal, cleanUnit, rVal)
                            }
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_edit_item_btn")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun QuickSiteServiceDialog(
    defaultTrade: TradeType,
    allowGeneralCategory: Boolean = true,
    onDismiss: () -> Unit,
    onAdd: (
        name: String,
        trade: TradeType,
        description: String,
        unitLabel: String,
        unitPriceNgn: Double,
        estimatedDays: Int,
        unitQuantity: Double
    ) -> Unit,
    onAddWithCategory: ((
        name: String,
        tradeCategoryKey: String,
        description: String,
        unitLabel: String,
        unitPriceNgn: Double,
        estimatedDays: Int,
        unitQuantity: Double
    ) -> Unit)? = null
) {
    val defaultCatalogCategory = defaultTrade.catalogCategory()
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember(defaultTrade, allowGeneralCategory) { mutableStateOf(defaultCatalogCategory) }
    var unitLabel by remember { mutableStateOf("service") }
    var priceText by remember { mutableStateOf("") }
    var batchQtyText by remember { mutableStateOf("1") }
    var daysText by remember { mutableStateOf("1") }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Add Site Service") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Saved to your service catalog and attached to this quote immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                errMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Text("Service Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedCategory == defaultCatalogCategory,
                        onClick = { selectedCategory = defaultCatalogCategory },
                        label = { Text(defaultTrade.shortTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quick_service_cat_trade")
                    )
                    if (allowGeneralCategory) {
                        FilterChip(
                            selected = selectedCategory == GENERAL_ENGINEERING_CATEGORY,
                            onClick = { selectedCategory = GENERAL_ENGINEERING_CATEGORY },
                            label = { Text("General", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("quick_service_cat_general")
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errMsg = null },
                    label = { Text("Service Name *") },
                    placeholder = { Text("e.g. Scaffolding & Site Hoisting") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_service_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = batchQtyText,
                        onValueChange = { batchQtyText = it; errMsg = null },
                        label = { Text("Every N Units") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it },
                        label = { Text("Unit Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errMsg = null },
                        label = { Text("Price (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("quick_service_price_input")
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it },
                        label = { Text("Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    val batch = batchQtyText.toDoubleOrNull() ?: 1.0
                    val days = daysText.toIntOrNull() ?: 1
                    when {
                        name.isBlank() -> errMsg = "Service name is required."
                        price == null || price < 0.0 -> errMsg = "Enter a valid price in Naira."
                        batch <= 0.0 -> errMsg = "Batch size must be positive."
                        else -> {
                            val cleanUnit = unitLabel.ifBlank { "service" }
                            if (onAddWithCategory != null) {
                                onAddWithCategory(
                                    name,
                                    selectedCategory,
                                    description,
                                    cleanUnit,
                                    price,
                                    days.coerceAtLeast(1),
                                    batch
                                )
                            } else {
                                onAdd(
                                    name,
                                    defaultTrade,
                                    description,
                                    cleanUnit,
                                    price,
                                    days.coerceAtLeast(1),
                                    batch
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_quick_service_btn")
            ) {
                Text("Add & Attach")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}
