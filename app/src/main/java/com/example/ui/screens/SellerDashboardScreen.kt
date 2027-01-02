// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import com.example.ui.components.LocationPinSummaryCard
import com.example.ui.components.RemoteThumbnail
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SellerProductEntity
import com.example.data.local.UserSession
import com.example.data.repository.SellerProductDraft
import com.example.data.repository.SellerProductFilter
import com.example.data.repository.computeSellerInventoryStats
import com.example.data.repository.filterAndSortSellerProducts
import com.example.util.Formatters.formatNaira
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SellerDashboardScreen(
    session: UserSession,
    products: List<SellerProductEntity>,
    isSyncing: Boolean,
    isSaving: Boolean,
    toastMessage: String?,
    errorMessage: String?,
    showAddDialogExternal: Boolean,
    onDismissExternalAddDialog: () -> Unit,
    onDismissMessages: () -> Unit,
    onOpenEditShopProfile: () -> Unit,
    onSync: () -> Unit,
    onSaveProduct: (SellerProductDraft, () -> Unit) -> Unit,
    onQuickUpdate: (SellerProductEntity, Double, Int, Boolean, Boolean, () -> Unit) -> Unit,
    onToggleAvailability: (SellerProductEntity, Boolean) -> Unit,
    onDeleteProduct: (SellerProductEntity) -> Unit,
    savedPriceLists: List<com.example.data.local.QuotationWithDetails> = emptyList(),
    onSavePriceList: (com.example.domain.calculator.PriceListDraft, (Long) -> Unit) -> Unit = { _, _ -> },
    onDeletePriceList: (Long) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(SellerProductFilter.ALL) }
    var activeCategoryFilter by remember { mutableStateOf("") }
    var showBulkCsvDialog by remember { mutableStateOf(false) }
    var showFlashDealsDialog by remember { mutableStateOf(false) }
    var showPriceListDialog by remember { mutableStateOf(false) }
    var upgradePromptMessage by remember { mutableStateOf<String?>(null) }
    val isFeaturedShop = remember(session.role, session.planTier) {
        com.example.domain.model.SiteSabiPlanEntitlements.hasFeaturedShopAccess(session.role, session.planTier)
    }
    var editingProduct by remember { mutableStateOf<SellerProductEntity?>(null) }
    var showAddDialogLocal by remember { mutableStateOf(false) }
    var quickUpdatingProduct by remember { mutableStateOf<SellerProductEntity?>(null) }
    var deletingProduct by remember { mutableStateOf<SellerProductEntity?>(null) }

    val showEditor = showAddDialogExternal || showAddDialogLocal || editingProduct != null
    val stats = remember(products) { computeSellerInventoryStats(products) }
    val sellerCategories = remember(session.productCategories) { session.productCategoryList() }
    val availableCategories = remember(sellerCategories, products) {
        (sellerCategories + products.map { it.category }).distinctBy { it.lowercase(Locale.US) }.sorted()
    }
    val filteredProducts = remember(products, searchQuery, activeFilter, activeCategoryFilter) {
        filterAndSortSellerProducts(products, searchQuery, activeFilter, activeCategoryFilter)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("seller_dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Feedback banners
        if (!toastMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = toastMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissMessages) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Dismiss message")
                        }
                    }
                }
            }
        }
        if (!errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissMessages) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Dismiss error")
                        }
                    }
                }
            }
        }

        // Shop Identity Hero Card
        item {
            SellerShopHeaderCard(
                session = session,
                sellerCategories = sellerCategories,
                isSyncing = isSyncing,
                onEditShop = onOpenEditShopProfile,
                onSync = onSync
            )
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SellerKpiTile("Total", stats.totalProducts.toString(), Modifier.weight(1f))
                SellerKpiTile("In Stock", stats.availableCount.toString(), Modifier.weight(1f))
                SellerKpiTile("Out", stats.outOfStockCount.toString(), Modifier.weight(1f))
                SellerKpiTile("Negotiable", stats.negotiableCount.toString(), Modifier.weight(1f))
            }
        }

        // Seller Price List & Discount Quote Studio Launcher
        item {
            Button(
                onClick = { showPriceListDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("seller_open_price_list_btn")
            ) {
                Icon(Icons.Default.PriceChange, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (savedPriceLists.isEmpty()) "Create Price List / Quote (with Discounts)" else "Price List & Quote Studio (${savedPriceLists.size} saved)",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Featured Shop Growth Tools (Bulk CSV Import & Flash Deals)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isFeaturedShop) showBulkCsvDialog = true
                        else upgradePromptMessage = "Free Forever includes unlimited manual price updates. Upgrade to Featured Shop to unlock bulk CSV price import, highlighted map pins, direct review replies, pinned top search priority, and Flash Deals."
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("seller_bulk_csv_btn")
                ) {
                    Text(if (isFeaturedShop) "Bulk CSV Import" else "Bulk CSV (Featured)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        if (isFeaturedShop) showFlashDealsDialog = true
                        else upgradePromptMessage = "Upgrade to Featured Shop to publish Flash Deals (e.g., cement & rod promos) pinned across the SiteSabi marketplace and mobile app."
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("seller_flash_deals_btn")
                ) {
                    Text(if (isFeaturedShop) "Flash Deals" else "Flash Deals (Featured)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search product name, brand, SKU...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seller_product_search_input")
            )
        }

        // Status filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SellerProductFilter.entries) { filter ->
                    val label = if (filter == SellerProductFilter.UNSYNCED && stats.unsyncedCount > 0) {
                        "${filter.label} (${stats.unsyncedCount})"
                    } else filter.label
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("seller_filter_${filter.name.lowercase(Locale.US)}")
                    )
                }
            }
        }

        // Category filter chips
        if (availableCategories.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = activeCategoryFilter.isEmpty(),
                            onClick = { activeCategoryFilter = "" },
                            label = { Text("All Categories") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(availableCategories) { cat ->
                        FilterChip(
                            selected = activeCategoryFilter.equals(cat, ignoreCase = true),
                            onClick = {
                                activeCategoryFilter = if (activeCategoryFilter.equals(cat, ignoreCase = true)) "" else cat
                            },
                            label = { Text(cat, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // Empty state
        if (filteredProducts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (products.isEmpty()) "No products listed yet" else "No matching products",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (products.isEmpty()) {
                                "Tap Add Product to list your prices, stock quantities, and whether each item is negotiable."
                            } else {
                                "Adjust your search or category filter to see other products."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (products.isEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { showAddDialogLocal = true },
                                modifier = Modifier.testTag("seller_empty_add_product_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add First Product")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredProducts, key = { it.productUid }) { product ->
                SellerProductCard(
                    product = product,
                    onToggleAvailable = { available -> onToggleAvailability(product, available) },
                    onQuickUpdate = { quickUpdatingProduct = product },
                    onEdit = { editingProduct = product },
                    onDelete = { deletingProduct = product }
                )
            }
        }
    }

    if (showEditor) {
        AddEditSellerProductDialog(
            initial = editingProduct,
            sellerCategories = sellerCategories,
            isSaving = isSaving,
            session = session,
            onDismiss = {
                editingProduct = null
                showAddDialogLocal = false
                onDismissExternalAddDialog()
            },
            onSave = { draft ->
                onSaveProduct(draft) {
                    editingProduct = null
                    showAddDialogLocal = false
                    onDismissExternalAddDialog()
                }
            }
        )
    }

    if (showBulkCsvDialog) {
        com.example.ui.components.BulkCsvPriceImportDialog(
            session = session,
            onDismiss = { showBulkCsvDialog = false },
            onImported = { _ -> onSync() }
        )
    }

    if (showFlashDealsDialog) {
        com.example.ui.components.SellerFlashDealsDialog(
            session = session,
            onDismiss = { showFlashDealsDialog = false },
            onChanged = { onSync() }
        )
    }

    if (showPriceListDialog) {
        SellerPriceListDialog(
            session = session,
            inventory = products,
            savedLists = savedPriceLists,
            onSave = onSavePriceList,
            onDeleteSaved = onDeletePriceList,
            onDismiss = { showPriceListDialog = false }
        )
    }

    upgradePromptMessage?.let { msg ->
        com.example.ui.components.PlanUpgradePromptDialog(
            title = "Featured Shop Feature",
            message = msg,
            onDismiss = { upgradePromptMessage = null }
        )
    }

    quickUpdatingProduct?.let { product ->
        QuickUpdateProductDialog(
            product = product,
            isSaving = isSaving,
            onDismiss = { quickUpdatingProduct = null },
            onSave = { price, qty, avail, neg ->
                onQuickUpdate(product, price, qty, avail, neg) {
                    quickUpdatingProduct = null
                }
            }
        )
    }

    deletingProduct?.let { product ->
        DeleteProductConfirmDialog(
            product = product,
            onDismiss = { deletingProduct = null },
            onConfirm = {
                onDeleteProduct(product)
                deletingProduct = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerShopHeaderCard(
    session: UserSession,
    sellerCategories: List<String>,
    isSyncing: Boolean,
    onEditShop: () -> Unit,
    onSync: () -> Unit
) {
    val locationText = session.locationSummary()
    val phonesText = listOf(session.businessPhone, session.contactNumbers)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    ElevatedCard(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = session.businessName.ifBlank { "My Shop" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (session.shopNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Shop ${session.shopNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onSync,
                    enabled = !isSyncing,
                    modifier = Modifier.testTag("seller_sync_inventory_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Sync shop inventory",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (session.attendantName.isNotBlank() || session.fullName.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = buildString {
                            append(session.fullName)
                            if (session.attendantName.isNotBlank() && !session.attendantName.equals(session.fullName, ignoreCase = true)) {
                                append(" • Attendant: ${session.attendantName}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (locationText.isNotBlank() || session.businessAddress.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = listOf(locationText, session.businessAddress).filter { it.isNotBlank() }.joinToString(" — "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (phonesText.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = phonesText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (session.contactEmail.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = session.contactEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            LocationPinSummaryCard(
                latitude = session.latitude,
                longitude = session.longitude,
                label = session.businessName.ifBlank { "Shop Location" },
                locationUpdatedAtEpoch = session.locationUpdatedAtEpoch,
                emptyHint = "No shop GPS pin set yet — tap Edit Shop Profile to pin on map."
            )

            if (sellerCategories.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    sellerCategories.take(6).forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (sellerCategories.size > 6) {
                        Text(
                            text = "+${sellerCategories.size - 6} more",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onEditShop,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("seller_edit_shop_profile_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit Shop Profile")
                }
            }
        }
    }
}

@Composable
private fun SellerKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerProductCard(
    product: SellerProductEntity,
    onToggleAvailable: (Boolean) -> Unit,
    onQuickUpdate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }
    val inStockEffective = product.isAvailable && product.stockQuantity > 0

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("seller_product_card_${product.productUid}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (product.imageUrl.isNotBlank()) {
                    RemoteThumbnail(
                        imageUrl = product.imageUrl,
                        contentDescription = product.name,
                        size = 52.dp,
                        widthPx = 240
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf(product.category, product.brandOrSpec).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatNaira(product.priceNgn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "per ${product.unitLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(
                    text = if (inStockEffective) "In Stock (${product.stockQuantity})" else "Out of Stock",
                    isPositive = inStockEffective
                )
                StatusPill(
                    text = if (product.isNegotiable) "Negotiable" else "Fixed Price",
                    isPositive = product.isNegotiable,
                    neutral = !product.isNegotiable
                )
                if (product.minOrderQuantity > 1) {
                    StatusPill(text = "MOQ: ${product.minOrderQuantity}", isPositive = false, neutral = true)
                }
                if (product.skuCode.isNotBlank()) {
                    StatusPill(text = "SKU: ${product.skuCode}", isPositive = false, neutral = true)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (product.isSynced) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = if (product.isSynced) "Synced" else "Pending sync",
                            modifier = Modifier.size(12.dp),
                            tint = if (product.isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = if (product.isSynced) "Synced" else "Offline",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (product.description.isNotBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Switch(
                        checked = product.isAvailable,
                        onCheckedChange = onToggleAvailable,
                        modifier = Modifier.testTag("seller_toggle_avail_${product.productUid}")
                    )
                    Column {
                        Text(
                            text = if (product.isAvailable) "Available" else "Unavailable",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Updated ${dateFmt.format(Date(product.updatedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onQuickUpdate,
                        modifier = Modifier.testTag("seller_quick_update_${product.productUid}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PriceChange,
                            contentDescription = "Quick update price and stock",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("seller_edit_product_${product.productUid}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit product"
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("seller_delete_product_${product.productUid}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete product",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, isPositive: Boolean, neutral: Boolean = false) {
    val bg = when {
        neutral -> MaterialTheme.colorScheme.surfaceContainerHighest
        isPositive -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val fg = when {
        neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        isPositive -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
