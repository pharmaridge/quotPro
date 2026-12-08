// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
    onUpdateRate: (MaterialRateEntity, Double) -> Unit,
    onAddCustomMaterial: (label: String, category: String, unit: String, price: Double) -> Unit,
    onDeleteCustomMaterial: (String) -> Unit,
    onUpdateServicePrice: (ArtisanServiceEntity, Double) -> Unit,
    onAddCustomService: (name: String, tradeCategory: String, description: String, unitLabel: String, price: Double, estimatedDays: Int) -> Unit,
    onDeleteCustomService: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Materials, 1 = Artisan Services
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var currentPage by remember { mutableIntStateOf(1) }
    var editingRate by remember { mutableStateOf<MaterialRateEntity?>(null) }
    var editingService by remember { mutableStateOf<ArtisanServiceEntity?>(null) }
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
                            Text(
                                text = "No matching materials found. Clear search or switch category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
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
                                    Text("${rate.category} • per ${rate.unit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(rate.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                                            onClick = { onDeleteCustomMaterial(rate.rateKey) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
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
                            Text(
                                text = "No matching extra services found. Clear search or switch category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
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
                                    Text(
                                        text = "${svc.tradeCategory} • per ${svc.unitLabel} • ${svc.estimatedDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(svc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (svc.description.isNotBlank()) {
                                        Text(svc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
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
                                            onClick = { onDeleteCustomService(svc.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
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
        var priceText by remember(rate.rateKey) { mutableStateOf(rate.unitPriceNgn.toLong().toString()) }
        var errMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { editingRate = null },
            title = { Text("Edit Material Price") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rate.label, style = MaterialTheme.typography.bodyMedium)
                    if (errMsg != null) {
                        Text(errMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errMsg = null },
                        label = { Text("Unit Price (₦ per ${rate.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = priceText.toDoubleOrNull()
                        if (p == null || p < 0.0) {
                            errMsg = "Enter a valid non-negative price."
                        } else {
                            onUpdateRate(rate, p)
                            editingRate = null
                        }
                    }
                ) {
                    Text("Save Price")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRate = null }) { Text("Cancel") }
            }
        )
    }

    editingService?.let { svc ->
        var priceText by remember(svc.id) { mutableStateOf(svc.unitPriceNgn.toLong().toString()) }
        var errMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { editingService = null },
            title = { Text("Edit Service Fee") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(svc.name, style = MaterialTheme.typography.bodyMedium)
                    if (errMsg != null) {
                        Text(errMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; errMsg = null },
                        label = { Text("Service Fee (₦ per ${svc.unitLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = priceText.toDoubleOrNull()
                        if (p == null || p < 0.0) {
                            errMsg = "Enter a valid non-negative fee."
                        } else {
                            onUpdateServicePrice(svc, p)
                            editingService = null
                        }
                    }
                ) {
                    Text("Save Fee")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingService = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddMaterialDialog) {
        AddCustomMaterialDialog(
            onDismiss = { showAddMaterialDialog = false },
            onAdd = { label, cat, unit, price ->
                onAddCustomMaterial(label, cat, unit, price)
                showAddMaterialDialog = false
            }
        )
    }

    if (showAddServiceDialog) {
        AddCustomServiceDialog(
            onDismiss = { showAddServiceDialog = false },
            onAdd = { name, cat, desc, unit, price, days ->
                onAddCustomService(name, cat, desc, unit, price, days)
                showAddServiceDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomMaterialDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Double) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Aluminum") }
    var unit by remember { mutableStateOf("unit") }
    var priceText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Material") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; validationError = null },
                    label = { Text("Material Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            "Aluminum",
                            "Welding",
                            "Blockwork & Masonry",
                            "Woodwork & Roofing",
                            "Electrical",
                            "Plumbing",
                            "Solar & Power",
                            "Tiling",
                            "P.O.P. & Ceilings"
                        )
                    ) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; validationError = null },
                        label = { Text("Price (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull()
                    when {
                        label.isBlank() -> validationError = "Material name is required."
                        p == null || p < 0.0 -> validationError = "Enter a valid price in Naira."
                        else -> onAdd(label, category, unit, p)
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCustomServiceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, Double, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tradeCat by remember { mutableStateOf("Site Engineering") }
    var desc by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("service") }
    var priceText by remember { mutableStateOf("") }
    var daysText by remember { mutableStateOf("1") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Artisan / Engineer Service") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Service Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            "Aluminum",
                            "Welding",
                            "Blockwork & Masonry",
                            "Woodwork & Roofing",
                            "Electrical",
                            "Plumbing",
                            "Solar & Power",
                            "Tiling",
                            "P.O.P. & Ceilings",
                            "Site Engineering"
                        )
                    ) { cat ->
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
                        value = unitLabel,
                        onValueChange = { unitLabel = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; validationError = null },
                        label = { Text("Fee (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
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
                    val p = priceText.toDoubleOrNull()
                    val d = daysText.toIntOrNull() ?: 1
                    when {
                        name.isBlank() -> validationError = "Service name is required."
                        p == null || p < 0.0 -> validationError = "Enter a valid fee in Naira."
                        else -> onAdd(name, tradeCat, desc, unitLabel, p, d)
                    }
                }
            ) {
                Text("Add Service")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
