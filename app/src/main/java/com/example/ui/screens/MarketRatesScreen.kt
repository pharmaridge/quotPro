// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ArtisanServiceEntity
import com.example.data.local.MaterialRateEntity
import com.example.ui.components.PaginationBar
import com.example.util.Formatters
import com.example.util.paginateItems
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketRatesScreen(
    rates: List<MaterialRateEntity>,
    services: List<ArtisanServiceEntity>,
    onUpdateRate: (MaterialRateEntity, Double, Double, String?, String?, String?) -> Unit,
    onAddCustomMaterial: (label: String, category: String, unit: String, price: Double, unitQuantity: Double) -> Unit,
    onDeleteCustomMaterial: (String) -> Unit,
    onUpdateServicePrice: (ArtisanServiceEntity, Double, Double, String?, String?, String?, String?, Int?) -> Unit,
    onAddCustomService: (name: String, tradeCategory: String, description: String, unitLabel: String, price: Double, unitQuantity: Double, estimatedDays: Int) -> Unit,
    onDeleteCustomService: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Materials, 1 = Artisan Services
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var currentPage by remember { mutableIntStateOf(1) }
    var editingRate by remember { mutableStateOf<MaterialRateEntity?>(null) }
    var editingService by remember { mutableStateOf<ArtisanServiceEntity?>(null) }
    var rateToDelete by remember { mutableStateOf<MaterialRateEntity?>(null) }
    var serviceToDelete by remember { mutableStateOf<ArtisanServiceEntity?>(null) }
    var showAddMaterialDialog by remember { mutableStateOf(false) }
    var showAddServiceDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val categories = remember(rates, services, activeTab) {
        val list = if (activeTab == 0) rates.map { it.category } else services.map { it.tradeCategory }
        listOf("All") + list.distinct()
    }
    LaunchedEffect(activeTab) {
        selectedCategory = "All"
        currentPage = 1
    }
    LaunchedEffect(selectedCategory, searchQuery) {
        currentPage = 1
    }

    val filteredRates = remember(rates, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        rates.filter { rate ->
            (selectedCategory == "All" || rate.category == selectedCategory) &&
                (q.isEmpty() || rate.label.contains(q, ignoreCase = true) || rate.category.contains(q, ignoreCase = true))
        }
    }
    val filteredServices = remember(services, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        services.filter { svc ->
            (selectedCategory == "All" || svc.tradeCategory == selectedCategory) &&
                (q.isEmpty() || svc.name.contains(q, ignoreCase = true) || svc.tradeCategory.contains(q, ignoreCase = true))
        }
    }
    val ratesSlice = remember(filteredRates, currentPage) {
        paginateItems(filteredRates, requestedPage = currentPage, pageSize = 12)
    }
    val servicesSlice = remember(filteredServices, currentPage) {
        paginateItems(filteredServices, requestedPage = currentPage, pageSize = 12)
    }
    val activeSlice = if (activeTab == 0) ratesSlice else servicesSlice
    LaunchedEffect(activeSlice.currentPage) {
        if (currentPage != activeSlice.currentPage) currentPage = activeSlice.currentPage
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Materials & Work Rates",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Saved on your phone for quick offline pricing. Tap any item to change price.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (activeTab == 0) showAddMaterialDialog = true else showAddServiceDialog = true
                        },
                        modifier = Modifier.testTag("catalog_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (activeTab == 0) "Material" else "Service")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search materials, labor rates, or services...") },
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
                        .testTag("catalog_search_input")
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PrimaryTabRow(selectedTabIndex = activeTab) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = {
                                Text(
                                    text = "Materials (${rates.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tab_materials_catalog")
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = {
                                Text(
                                    text = "Extra Services (${services.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tab_services_catalog")
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (activeTab == 0) {
                if (filteredRates.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No matching materials found. Clear search or switch category.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (searchQuery.isNotBlank() || selectedCategory != "All") {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedCategory = "All"
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("clear_rates_filters_btn")
                                    ) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(ratesSlice.items, key = { it.rateKey }) { rate ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingRate = rate }
                                .testTag("rate_item_${rate.rateKey}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val unitScopeLabel = if (rate.unitQuantity > 1.0) {
                                        "per ${Formatters.formatQty(rate.unitQuantity)} ${rate.unit}s"
                                    } else {
                                        "per ${rate.unit}"
                                    }
                                    Text("${rate.category} • $unitScopeLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(rate.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (rate.unitQuantity > 1.0) {
                                        Text(
                                            text = "Equivalent: ${Formatters.formatNaira(rate.effectiveUnitPriceNgn())} per ${rate.unit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "Updated ${Formatters.formatDate(rate.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatNaira(rate.unitPriceNgn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Edit rate", modifier = Modifier.size(18.dp))
                                    if (rate.isCustom) {
                                        IconButton(
                                            onClick = { rateToDelete = rate },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_rate_${rate.rateKey}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete custom material", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        PaginationBar(
                            slice = ratesSlice,
                            onPageChange = { newPage ->
                                currentPage = newPage
                                coroutineScope.launch { listState.animateScrollToItem(3) }
                            },
                            testTagPrefix = "catalog_rates",
                            itemLabel = "materials"
                        )
                    }
                }
            } else {
                if (filteredServices.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No matching extra services found. Clear search or switch category.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (searchQuery.isNotBlank() || selectedCategory != "All") {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedCategory = "All"
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("clear_services_filters_btn")
                                    ) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(servicesSlice.items, key = { it.id }) { svc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingService = svc }
                                .testTag("service_item_${svc.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val svcScopeLabel = if (svc.unitQuantity > 1.0) {
                                        "per ${Formatters.formatQty(svc.unitQuantity)} ${svc.unitLabel}"
                                    } else {
                                        "per ${svc.unitLabel}"
                                    }
                                    Text(
                                        text = "${svc.tradeCategory} • $svcScopeLabel • ${svc.estimatedDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(svc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (svc.unitQuantity > 1.0) {
                                        Text(
                                            text = "Equivalent: ${Formatters.formatNaira(svc.effectiveUnitPriceNgn())} per ${svc.unitLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (svc.description.isNotBlank()) {
                                        Text(svc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "Updated ${Formatters.formatDate(svc.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatNaira(svc.unitPriceNgn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(Icons.Default.Edit, contentDescription = "Edit service price", modifier = Modifier.size(18.dp))
                                    if (svc.isCustom) {
                                        IconButton(
                                            onClick = { serviceToDelete = svc },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_service_${svc.id}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete custom service", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        PaginationBar(
                            slice = servicesSlice,
                            onPageChange = { newPage ->
                                currentPage = newPage
                                coroutineScope.launch { listState.animateScrollToItem(3) }
                            },
                            testTagPrefix = "catalog_services",
                            itemLabel = "services"
                        )
                    }
                }
            }
        }
    }

    editingRate?.let { rate ->
        var labelText by remember(rate.rateKey) { mutableStateOf(rate.label) }
        var categoryText by remember(rate.rateKey) { mutableStateOf(rate.category) }
        var unitText by remember(rate.rateKey) { mutableStateOf(rate.unit) }
        var priceText by remember(rate.rateKey) { mutableStateOf(Formatters.formatQty(rate.unitPriceNgn)) }
        var batchQtyText by remember(rate.rateKey) { mutableStateOf(Formatters.formatQty(rate.unitQuantity.coerceAtLeast(1.0))) }
        var errMsg by remember { mutableStateOf<String?>(null) }
        val parsedPrice = priceText.toDoubleOrNull()
        val parsedQty = batchQtyText.toDoubleOrNull()
        val activeUnit = if (rate.isCustom) unitText.trim().ifBlank { rate.unit } else rate.unit
        AlertDialog(
            onDismissRequest = { editingRate = null },
            title = { Text("Edit Rate & Pricing Batch") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (rate.isCustom) {
                        OutlinedTextField(
                            value = labelText,
                            onValueChange = { labelText = it; errMsg = null },
                            label = { Text("Material Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_rate_label_input")
                        )
                        Text("Category", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MATERIAL_CATALOG_CATEGORIES) { cat ->
                                FilterChip(
                                    selected = categoryText == cat,
                                    onClick = { categoryText = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = unitText,
                            onValueChange = { unitText = it; errMsg = null },
                            label = { Text("Unit Label") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_rate_unit_input")
                        )
                    } else {
                        Text(rate.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${rate.category} • Linked to trade estimator",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (errMsg != null) {
                        Text(errMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = batchQtyText,
                            onValueChange = { batchQtyText = it; errMsg = null },
                            label = { Text("For Every ($activeUnit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("edit_rate_batch_qty_input")
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it; errMsg = null },
                            label = { Text("Price (₦)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("edit_rate_price_input")
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1.0, 10.0, 50.0, 100.0, 150.0)) { qtyPreset ->
                            FilterChip(
                                selected = parsedQty != null && kotlin.math.abs(parsedQty - qtyPreset) < 0.01,
                                onClick = {
                                    batchQtyText = Formatters.formatQty(qtyPreset)
                                    errMsg = null
                                },
                                label = { Text("Per ${Formatters.formatQty(qtyPreset)}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    if (parsedPrice != null && parsedPrice >= 0.0 && parsedQty != null && parsedQty >= 1.0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (parsedQty > 1.0) {
                                    "${Formatters.formatNaira(parsedPrice)} for every ${Formatters.formatQty(parsedQty)} $activeUnit = ${Formatters.formatNaira(parsedPrice / parsedQty)} per $activeUnit"
                                } else {
                                    "${Formatters.formatNaira(parsedPrice)} per 1 $activeUnit"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = priceText.toDoubleOrNull()
                        val q = batchQtyText.toDoubleOrNull()
                        when {
                            rate.isCustom && labelText.isBlank() -> errMsg = "Material name is required."
                            q == null || q < 1.0 -> errMsg = "Batch size must be at least 1."
                            p == null || p < 0.0 -> errMsg = "Enter a valid non-negative price."
                            else -> {
                                onUpdateRate(
                                    rate,
                                    p,
                                    q,
                                    if (rate.isCustom) labelText else null,
                                    if (rate.isCustom) categoryText else null,
                                    if (rate.isCustom) unitText else null
                                )
                                editingRate = null
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_rate_btn")
                ) {
                    Text("Save Price")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingRate = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    editingService?.let { svc ->
        var nameText by remember(svc.id) { mutableStateOf(svc.name) }
        var tradeCatText by remember(svc.id) { mutableStateOf(svc.tradeCategory) }
        var descText by remember(svc.id) { mutableStateOf(svc.description) }
        var unitText by remember(svc.id) { mutableStateOf(svc.unitLabel) }
        var daysText by remember(svc.id) { mutableStateOf(svc.estimatedDays.toString()) }
        var priceText by remember(svc.id) { mutableStateOf(Formatters.formatQty(svc.unitPriceNgn)) }
        var batchQtyText by remember(svc.id) { mutableStateOf(Formatters.formatQty(svc.unitQuantity.coerceAtLeast(1.0))) }
        var errMsg by remember { mutableStateOf<String?>(null) }
        val parsedPrice = priceText.toDoubleOrNull()
        val parsedQty = batchQtyText.toDoubleOrNull()
        val activeUnitLabel = if (svc.isCustom) unitText.trim().ifBlank { svc.unitLabel } else svc.unitLabel
        AlertDialog(
            onDismissRequest = { editingService = null },
            title = { Text("Edit Service Fee & Details") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (svc.isCustom) {
                        OutlinedTextField(
                            value = nameText,
                            onValueChange = { nameText = it; errMsg = null },
                            label = { Text("Service Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_service_name_input")
                        )
                        Text("Trade Category", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SERVICE_CATALOG_CATEGORIES) { cat ->
                                FilterChip(
                                    selected = tradeCatText == cat,
                                    onClick = { tradeCatText = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    } else {
                        Text(svc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${svc.tradeCategory} • Preset work service",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it },
                        label = { Text("Description / Scope Note") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_service_desc_input")
                    )
                    if (errMsg != null) {
                        Text(errMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = batchQtyText,
                            onValueChange = { batchQtyText = it; errMsg = null },
                            label = { Text("Every ($activeUnitLabel)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("edit_service_batch_qty_input")
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it; errMsg = null },
                            label = { Text("Fee (₦)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("edit_service_price_input")
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1.0, 10.0, 50.0, 100.0, 150.0)) { qtyPreset ->
                            FilterChip(
                                selected = parsedQty != null && kotlin.math.abs(parsedQty - qtyPreset) < 0.01,
                                onClick = {
                                    batchQtyText = Formatters.formatQty(qtyPreset)
                                    errMsg = null
                                },
                                label = { Text("Per ${Formatters.formatQty(qtyPreset)}") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (svc.isCustom) {
                            OutlinedTextField(
                                value = unitText,
                                onValueChange = { unitText = it },
                                label = { Text("Unit Label") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("edit_service_unit_input")
                            )
                        }
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it.filter { ch -> ch.isDigit() }; errMsg = null },
                            label = { Text("Est. Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_service_days_input")
                        )
                    }
                    if (parsedPrice != null && parsedPrice >= 0.0 && parsedQty != null && parsedQty >= 1.0 && parsedQty > 1.0) {
                        Text(
                            text = "Equivalent: ${Formatters.formatNaira(parsedPrice / parsedQty)} per $activeUnitLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = priceText.toDoubleOrNull()
                        val q = batchQtyText.toDoubleOrNull()
                        val d = daysText.toIntOrNull()
                        when {
                            svc.isCustom && nameText.isBlank() -> errMsg = "Service name is required."
                            q == null || q < 1.0 -> errMsg = "Batch size must be at least 1."
                            p == null || p < 0.0 -> errMsg = "Enter a valid non-negative fee."
                            d == null || d < 1 -> errMsg = "Estimated days must be at least 1."
                            else -> {
                                onUpdateServicePrice(
                                    svc,
                                    p,
                                    q,
                                    if (svc.isCustom) nameText else null,
                                    if (svc.isCustom) tradeCatText else null,
                                    descText,
                                    if (svc.isCustom) unitText else null,
                                    d
                                )
                                editingService = null
                            }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_service_btn")
                ) {
                    Text("Save Fee")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingService = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    rateToDelete?.let { rate ->
        AlertDialog(
            onDismissRequest = { rateToDelete = null },
            title = { Text("Delete Custom Material?") },
            text = { Text("Remove \"${rate.label}\" from your saved market rates catalog?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCustomMaterial(rate.rateKey)
                        rateToDelete = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_delete_rate_btn")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { rateToDelete = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    serviceToDelete?.let { svc ->
        AlertDialog(
            onDismissRequest = { serviceToDelete = null },
            title = { Text("Delete Custom Service?") },
            text = { Text("Remove \"${svc.name}\" from your extra work & engineering services catalog?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCustomService(svc.id)
                        serviceToDelete = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_delete_service_btn")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { serviceToDelete = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddMaterialDialog) {
        AddCustomMaterialDialog(
            onDismiss = { showAddMaterialDialog = false },
            onAdd = { label, cat, unit, price, unitQuantity ->
                onAddCustomMaterial(label, cat, unit, price, unitQuantity)
                showAddMaterialDialog = false
            }
        )
    }

    if (showAddServiceDialog) {
        AddCustomServiceDialog(
            onDismiss = { showAddServiceDialog = false },
            onAdd = { name, cat, desc, unit, price, unitQuantity, days ->
                onAddCustomService(name, cat, desc, unit, price, unitQuantity, days)
                showAddServiceDialog = false
            }
        )
    }
}

private val MATERIAL_CATALOG_CATEGORIES = listOf(
    "Aluminum",
    "Welding",
    "Blockwork & Masonry",
    "Iron Bending",
    "Woodwork & Roofing",
    "Excavation & Concrete",
    "Plastering & Rendering",
    "Painting",
    "Cabinetry & Joinery",
    "Glass & Cubicles",
    "Electrical",
    "Plumbing",
    "Borehole & Water",
    "Solar & Power",
    "Tiling",
    "P.O.P. & Ceilings",
    "Interlocking & Paving",
    "Landscaping & Garden",
    "HVAC & AC",
    "CCTV & Security",
    "Smart & Access",
    "Scaffolding & Hire",
    "Architecture",
    "Site Engineering",
    "Survey & Geotech"
)

private val SERVICE_CATALOG_CATEGORIES = MATERIAL_CATALOG_CATEGORIES + "General Engineering"

@Composable
private fun AddCustomMaterialDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Double, Double) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Aluminum") }
    var unit by remember { mutableStateOf("unit") }
    var unitQtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Material") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; validationError = null },
                    label = { Text("Material Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_material_name_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MATERIAL_CATALOG_CATEGORIES) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitQtyText,
                        onValueChange = { unitQtyText = it; validationError = null },
                        label = { Text("Every Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(0.95f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; validationError = null },
                        label = { Text("Price (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull()
                    val q = unitQtyText.toDoubleOrNull()
                    when {
                        label.isBlank() -> validationError = "Material name is required."
                        q == null || q < 1.0 -> validationError = "Batch quantity must be at least 1."
                        p == null || p < 0.0 -> validationError = "Enter a valid price in Naira."
                        else -> onAdd(label, category, unit, p, q)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_material_confirm_btn")
            ) {
                Text("Add")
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
private fun AddCustomServiceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, Double, Double, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tradeCat by remember { mutableStateOf("General Engineering") }
    var desc by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("service") }
    var unitQtyText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf("") }
    var daysText by remember { mutableStateOf("1") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Artisan / Engineer Service") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Service Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_service_name_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SERVICE_CATALOG_CATEGORIES) { cat ->
                        FilterChip(selected = tradeCat == cat, onClick = { tradeCat = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitQtyText,
                        onValueChange = { unitQtyText = it; validationError = null },
                        label = { Text("Every Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(0.95f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; validationError = null },
                        label = { Text("Fee (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.05f)
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull()
                    val q = unitQtyText.toDoubleOrNull()
                    val d = (daysText.toIntOrNull() ?: 1).coerceAtLeast(1)
                    when {
                        name.isBlank() -> validationError = "Service name is required."
                        q == null || q < 1.0 -> validationError = "Batch quantity must be at least 1."
                        p == null || p < 0.0 -> validationError = "Enter a valid fee in Naira."
                        else -> onAdd(name, tradeCat, desc, unitLabel, p, q, d)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_service_confirm_btn")
            ) {
                Text("Add Service")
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
