// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSession
import com.example.domain.model.ALL_SELLER_PRODUCT_CATEGORIES
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.DirectoryProvider
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.MyExistingRating
import com.example.domain.model.NIGERIA_STATES
import com.example.domain.model.RatingTargetType
import com.example.domain.model.lgasForState
import com.example.domain.model.ratingTargetKey
import com.example.data.local.AdvertSubscriptionEntity
import com.example.ui.components.AdvertBannerStrip
import com.example.ui.components.PlanTierBadge
import com.example.ui.components.RatingBadgeChip
import com.example.ui.components.RemoteThumbnail
import com.example.ui.components.SubmitRatingDialog
import com.example.ui.viewmodel.DirectoryUiState
import java.text.NumberFormat
import java.util.Locale

private enum class DirectoryPortal {
    HOME,
    SERVICE_PLACE,
    MARKET_PLACE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryAndRatingsScreen(
    session: UserSession?,
    uiState: DirectoryUiState,
    onBack: () -> Unit,
    onLoadProviders: (roleFilter: String, search: String, category: String, state: String, lga: String, market: String) -> Unit,
    onLoadProducts: (search: String, category: String, state: String, lga: String, market: String, sortMode: MarketProductSortMode) -> Unit,
    onChangeSort: (MarketProductSortMode) -> Unit,
    onOpenRating: (RatingTargetType, String, String, String, Double, Int) -> Unit,
    onCloseRating: () -> Unit,
    onSubmitRating: (raterName: String, stars: Int, comment: String) -> Unit,
    onClearMessages: () -> Unit,
    initialPortal: String = "HOME",
    exitOnBackFromInitial: Boolean = false,
    activeAdverts: List<AdvertSubscriptionEntity> = emptyList()
) {
    val context = LocalContext.current
    var portalName by rememberSaveable(initialPortal) { mutableStateOf(initialPortal) }
    val portal = remember(portalName) {
        runCatching { DirectoryPortal.valueOf(portalName) }.getOrDefault(DirectoryPortal.HOME)
    }
    var marketSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Shops, 1 = Materials
    var searchText by rememberSaveable { mutableStateOf("") }
    var stateFilter by rememberSaveable { mutableStateOf("") }
    var lgaFilter by rememberSaveable { mutableStateOf("") }
    var marketFilter by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf("") }
    var showFilters by rememberSaveable { mutableStateOf(true) }
    var stateMenuOpen by remember { mutableStateOf(false) }
    var lgaMenuOpen by remember { mutableStateOf(false) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val triggerReload: () -> Unit = {
        when {
            portal == DirectoryPortal.SERVICE_PLACE ->
                onLoadProviders("PRO", searchText.trim(), categoryFilter.trim(), stateFilter.trim(), lgaFilter.trim(), marketFilter.trim())
            portal == DirectoryPortal.MARKET_PLACE && marketSubTab == 0 ->
                onLoadProviders("SELLER", searchText.trim(), categoryFilter.trim(), stateFilter.trim(), lgaFilter.trim(), marketFilter.trim())
            portal == DirectoryPortal.MARKET_PLACE ->
                onLoadProducts(searchText.trim(), categoryFilter.trim(), stateFilter.trim(), lgaFilter.trim(), marketFilter.trim(), uiState.sortMode)
        }
    }

    val navigateBack: () -> Unit = {
        if (portal != DirectoryPortal.HOME && !exitOnBackFromInitial) {
            portalName = DirectoryPortal.HOME.name
            searchText = ""
            stateFilter = ""
            lgaFilter = ""
            marketFilter = ""
            categoryFilter = ""
        } else {
            onBack()
        }
    }

    BackHandler(onBack = navigateBack)

    val currencyFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "NG")).apply {
            maximumFractionDigits = 0
        }
    }

    LaunchedEffect(portal, marketSubTab) {
        triggerReload()
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.statusMessage ?: uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (portal) {
                            DirectoryPortal.HOME -> "Directory & Ratings"
                            DirectoryPortal.SERVICE_PLACE -> "Service Place"
                            DirectoryPortal.MARKET_PLACE -> "Market Place"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navigateBack,
                        modifier = Modifier.testTag("directory_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (portal != DirectoryPortal.HOME) {
                        IconButton(
                            onClick = { showFilters = !showFilters },
                            modifier = Modifier.testTag("directory_toggle_filters_button")
                        ) {
                            Icon(
                                if (showFilters) Icons.Filled.Close else Icons.Filled.FilterList,
                                contentDescription = if (showFilters) "Hide filters" else "Show filters"
                            )
                        }
                        IconButton(
                            onClick = triggerReload,
                            modifier = Modifier.testTag("directory_refresh_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh directory")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (portal == DirectoryPortal.HOME) {
                DirectoryPortalHomeView(
                    ratedCount = uiState.myRatingsByKey.size,
                    onOpenServicePlace = {
                        searchText = ""
                        portalName = DirectoryPortal.SERVICE_PLACE.name
                    },
                    onOpenMarketPlace = {
                        searchText = ""
                        marketSubTab = 0
                        portalName = DirectoryPortal.MARKET_PLACE.name
                    }
                )
            } else {
                if (portal == DirectoryPortal.MARKET_PLACE) {
                    PrimaryTabRow(selectedTabIndex = marketSubTab) {
                        Tab(
                            selected = marketSubTab == 0,
                            onClick = { marketSubTab = 0 },
                            text = { Text("Shops") },
                            modifier = Modifier.testTag("directory_tab_shops")
                        )
                        Tab(
                            selected = marketSubTab == 1,
                            onClick = { marketSubTab = 1 },
                            text = { Text("Materials") },
                            modifier = Modifier.testTag("directory_tab_materials")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = {
                            Text(
                                when {
                                    portal == DirectoryPortal.SERVICE_PLACE -> "Search artisan, engineer, trade, state…"
                                    marketSubTab == 0 -> "Search shop, market, plaza, LGA…"
                                    else -> "Search material, brand, shop…"
                                }
                            )
                        },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("directory_search_input")
                    )
                    Button(
                        onClick = triggerReload,
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("directory_search_button")
                    ) {
                        Text("Go")
                    }
                }

                // Service-Place-style Filter Panel (State dropdown, LGA dropdown, Market/Plaza, Category — no State cards!)
                if (showFilters) {
                    val lgaOptions = remember(stateFilter) { lgasForState(stateFilter) }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                            .testTag("directory_filter_state")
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
                                                triggerReload()
                                            }
                                        )
                                        NIGERIA_STATES.forEach { st ->
                                            DropdownMenuItem(
                                                text = { Text(st) },
                                                onClick = {
                                                    stateFilter = st
                                                    lgaFilter = ""
                                                    stateMenuOpen = false
                                                    triggerReload()
                                                }
                                            )
                                        }
                                    }
                                }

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
                                            .testTag("directory_filter_lga")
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
                                                triggerReload()
                                            }
                                        )
                                        lgaOptions.forEach { lga ->
                                            DropdownMenuItem(
                                                text = { Text(lga) },
                                                onClick = {
                                                    lgaFilter = lga
                                                    lgaMenuOpen = false
                                                    triggerReload()
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = marketFilter,
                                    onValueChange = { marketFilter = it },
                                    label = { Text("Market / Plaza / Area") },
                                    placeholder = { Text("e.g. Dei-Dei, Alaba") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("directory_filter_market")
                                )
                                if (portal == DirectoryPortal.MARKET_PLACE) {
                                    ExposedDropdownMenuBox(
                                        expanded = categoryMenuOpen,
                                        onExpandedChange = { categoryMenuOpen = it },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = categoryFilter.ifBlank { "All Categories" },
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Category") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuOpen) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                                .testTag("directory_filter_category")
                                        )
                                        ExposedDropdownMenu(
                                            expanded = categoryMenuOpen,
                                            onDismissRequest = { categoryMenuOpen = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("All Categories") },
                                                onClick = {
                                                    categoryFilter = ""
                                                    categoryMenuOpen = false
                                                    triggerReload()
                                                }
                                            )
                                            ALL_SELLER_PRODUCT_CATEGORIES.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat) },
                                                    onClick = {
                                                        categoryFilter = cat
                                                        categoryMenuOpen = false
                                                        triggerReload()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (stateFilter.isNotBlank() || lgaFilter.isNotBlank() || marketFilter.isNotBlank() || categoryFilter.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            stateFilter = ""
                                            lgaFilter = ""
                                            marketFilter = ""
                                            categoryFilter = ""
                                            searchText = ""
                                            triggerReload()
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("directory_clear_filters")
                                    ) {
                                        Text("Clear Filters")
                                    }
                                }
                            }
                        }
                    }
                }

                val showingMaterials = portal == DirectoryPortal.MARKET_PLACE && marketSubTab == 1
                if (showingMaterials) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MarketProductSortMode.entries.forEach { mode ->
                            FilterChip(
                                selected = uiState.sortMode == mode,
                                onClick = { onChangeSort(mode) },
                                label = { Text(mode.shortLabel) },
                                modifier = Modifier.testTag("directory_sort_${mode.name.lowercase()}")
                            )
                        }
                    }
                }

                val isLive = if (showingMaterials) uiState.isProductsLive else uiState.isProvidersLive
                Text(
                    text = if (isLive) {
                        "Live Directory • Strictly 1 rating per user or device (updates overwrite your previous rating)"
                    } else {
                        "Offline cache • Strictly 1 rating per user or device"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val isLoading = if (showingMaterials) uiState.isLoadingProducts else uiState.isLoadingProviders
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (showingMaterials) {
                    if (uiState.products.isEmpty()) {
                        DirectoryEmptyState("No materials found yet. Check your connection or try another search.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            item {
                                AdvertBannerStrip(
                                    adverts = activeAdverts,
                                    placement = "MATERIALS_PLACE"
                                )
                            }
                            items(uiState.products, key = { it.productUid }) { product ->
                                val priceText = currencyFormat.format(product.priceNgn)
                                val myProductRating = uiState.myRatingsByKey[ratingTargetKey(RatingTargetType.PRODUCT, product.productUid)]
                                val myShopRating = uiState.myRatingsByKey[ratingTargetKey(RatingTargetType.SELLER, product.sellerUserId)]
                                DirectoryMaterialCard(
                                    product = product,
                                    priceText = priceText,
                                    canRate = session == null || product.sellerUserId != session.userId,
                                    myProductRating = myProductRating,
                                    myShopRating = myShopRating,
                                    onRate = {
                                        onOpenRating(
                                            RatingTargetType.PRODUCT,
                                            product.productUid,
                                            product.name,
                                            "${product.sellerDisplayWithShop} • $priceText/${product.unitLabel}",
                                            product.productAvgRating,
                                            product.productRatingCount
                                        )
                                    },
                                    onRateShop = {
                                        onOpenRating(
                                            RatingTargetType.SELLER,
                                            product.sellerUserId,
                                            product.sellerDisplayWithShop,
                                            product.locationLine,
                                            product.sellerAvgRating,
                                            product.sellerRatingCount
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else {
                    val isSellerView = portal == DirectoryPortal.MARKET_PLACE
                    val filteredProviders = uiState.providers.filter {
                        if (isSellerView) it.isSeller else !it.isSeller
                    }
                    if (filteredProviders.isEmpty()) {
                        DirectoryEmptyState(
                            if (isSellerView) "No sellers or shops found."
                            else "No artisans or engineers found."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            item {
                                AdvertBannerStrip(
                                    adverts = activeAdverts,
                                    placement = if (isSellerView) "MATERIALS_PLACE" else "SERVICE_PLACE"
                                )
                            }
                            items(filteredProviders, key = { it.id }) { provider ->
                                val myRating = uiState.myRatingsByKey[ratingTargetKey(provider.ratingTargetType, provider.id)]
                                DirectoryProviderCard(
                                    provider = provider,
                                    isSelf = session != null && provider.id == session.userId,
                                    myRating = myRating,
                                    onCall = {
                                        val phone = provider.primaryPhone
                                        if (phone.isNotBlank()) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                            }
                                        }
                                    },
                                    onOpenMap = {
                                        val lat = provider.latitude
                                        val lng = provider.longitude
                                        if (lat != null && lng != null) {
                                            val mapUri = Uri.parse("https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=16/$lat/$lng")
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, mapUri))
                                            }
                                        }
                                    },
                                    onRate = {
                                        onOpenRating(
                                            provider.ratingTargetType,
                                            provider.id,
                                            provider.displayTitle,
                                            listOf(
                                                provider.role.replace('_', ' '),
                                                provider.locationLine
                                            ).filter { it.isNotBlank() }.joinToString(" • "),
                                            provider.avgRating,
                                            provider.ratingCount
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeTarget = uiState.activeRatingTarget
    if (activeTarget != null) {
        SubmitRatingDialog(
            target = activeTarget,
            reviews = uiState.activeTargetReviews,
            deviceId = uiState.deviceId,
            defaultRaterName = uiState.savedRaterName,
            session = session,
            isLoadingReviews = uiState.isLoadingReviews,
            isSubmitting = uiState.isSubmittingRating,
            errorMessage = uiState.errorMessage,
            onDismiss = onCloseRating,
            onSubmit = onSubmitRating
        )
    }
}

@Composable
private fun DirectoryPortalHomeView(
    ratedCount: Int,
    onOpenServicePlace: () -> Unit,
    onOpenMarketPlace: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Choose where to browse or rate",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Same two-card flow as BuildAhia Directory. Each user or device can submit strictly 1 rating per artisan, engineer, shop, or material.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenServicePlace)
                .testTag("directory_portal_service_place")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "Service Place",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Service Place",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Browse verified Artisans & Engineers, view locations, call peers, and leave or update your single rating.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Service Place",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenMarketPlace)
                .testTag("directory_portal_market_place")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = "Market Place",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Market Place",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Explore material shops and compare products ranked by highest rating & cheapest price. Rate shops or materials once per user/device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Market Place",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (ratedCount > 0) {
                        "You have submitted $ratedCount unique rating${if (ratedCount == 1) "" else "s"} from this user/device. Re-rating updates your existing entry."
                    } else {
                        "1 rating allowed per user or device for each artisan, engineer, shop, or material."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DirectoryEmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DirectoryProviderCard(
    provider: DirectoryProvider,
    isSelf: Boolean,
    myRating: MyExistingRating?,
    onCall: () -> Unit,
    onOpenMap: () -> Unit,
    onRate: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (provider.logoUrl.isNotBlank()) {
                    RemoteThumbnail(
                        imageUrl = provider.logoUrl,
                        contentDescription = "${provider.displayTitle} logo",
                        size = 46.dp,
                        circular = false,
                        widthPx = 220
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = provider.displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        PlanTierBadge(planTier = provider.planTier)
                    }
                    Text(
                        text = buildString {
                            append(provider.role.replace('_', ' '))
                            if (provider.shopNumber.isNotBlank()) append(" • Shop ${provider.shopNumber}")
                            if (isSelf) append(" (You)")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                RatingBadgeChip(
                    avgRating = provider.avgRating,
                    ratingCount = provider.ratingCount
                )
            }

            if (provider.locationLine.isNotBlank()) {
                Text(
                    text = provider.locationLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val skillsLine = if (provider.isSeller) provider.productCategories else provider.allowedVerticals
            if (skillsLine.isNotBlank()) {
                Text(
                    text = skillsLine.replace(",", ", "),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }
            if (provider.isSeller && provider.productCount > 0) {
                Text(
                    text = "${provider.availableProductCount} in stock / ${provider.productCount} listed products",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (provider.primaryPhone.isNotBlank()) {
                    TextButton(onClick = onCall, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call")
                    }
                }
                if (provider.latitude != null && provider.longitude != null) {
                    TextButton(onClick = onOpenMap, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Map")
                    }
                }
                Button(
                    onClick = onRate,
                    enabled = !isSelf,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rate_provider_${provider.id}")
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        when {
                            isSelf -> "You"
                            myRating != null && myRating.isAccountLocked -> "View Rating"
                            myRating != null -> "Update ${myRating.rating}★"
                            else -> "Rate"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectoryMaterialCard(
    product: DirectoryMarketProduct,
    priceText: String,
    canRate: Boolean,
    myProductRating: MyExistingRating?,
    myShopRating: MyExistingRating?,
    onRate: () -> Unit,
    onRateShop: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        size = 50.dp,
                        widthPx = 240
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        PlanTierBadge(planTier = product.planTier)
                    }
                    Text(
                        text = listOf(product.category, product.brandOrSpec).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$priceText / ${product.unitLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RatingBadgeChip(
                    avgRating = product.effectiveRating,
                    ratingCount = product.effectiveRatingCount,
                    fallbackLabel = "New"
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (product.isNegotiable) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                ) {
                    Text(
                        text = if (product.isNegotiable) "Negotiable" else "Fixed Price",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    text = product.sellerDisplayWithShop + (if (product.locationLine.isNotBlank()) " • ${product.locationLine}" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = onRateShop,
                    enabled = canRate,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        when {
                            myShopRating != null && myShopRating.isAccountLocked -> "View Shop"
                            myShopRating != null -> "Shop ${myShopRating.rating}★"
                            else -> "Rate Shop"
                        }
                    )
                }
                Button(
                    onClick = onRate,
                    enabled = canRate,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("directory_rate_product_${product.productUid}")
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        when {
                            myProductRating != null && myProductRating.isAccountLocked -> "View Rating"
                            myProductRating != null -> "Update ${myProductRating.rating}★"
                            else -> "Rate Material"
                        }
                    )
                }
            }
        }
    }
}
