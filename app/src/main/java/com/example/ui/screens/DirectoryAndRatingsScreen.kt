// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSession
import com.example.domain.model.ALL_SELLER_PRODUCT_CATEGORIES
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.DirectoryProvider
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.MyExistingRating
import com.example.domain.model.NIGERIA_STATES
import com.example.domain.model.RatingTargetType
import com.example.domain.model.TradeType
import com.example.domain.model.formatDistanceKm
import com.example.domain.model.haversineDistanceKm
import com.example.domain.model.isValidCoordinates
import com.example.domain.model.lgasForState
import com.example.domain.model.ratingTargetKey
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.local.PortfolioSampleEntity
import com.example.data.repository.SiteSabiGrowthRepository
import com.example.ui.components.AdvertBannerStrip
import com.example.ui.components.BlurredSampleImage
import com.example.ui.components.DirectoryListSkeleton
import com.example.ui.components.GlassSurface
import com.example.ui.components.PlanTierBadge
import com.example.ui.components.PlanUpgradePromptDialog
import com.example.ui.components.PortfolioSamplesSkeleton
import com.example.ui.components.PriceAlertsDialog
import com.example.ui.components.RatingBadgeChip
import com.example.ui.components.RemoteThumbnail
import com.example.ui.components.SubmitRatingDialog
import com.example.ui.components.captureDeviceLocation
import com.example.ui.components.formatWhatsAppDigits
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
    activeAdverts: List<AdvertSubscriptionEntity> = emptyList(),
    onSetUserCoordinates: (Double?, Double?) -> Unit = { _, _ -> },
    onToggleNearestProviders: (Boolean) -> Unit = {},
    growthRepository: SiteSabiGrowthRepository? = null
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
    var verticalMenuOpen by remember { mutableStateOf(false) }
    var showManualCoords by rememberSaveable { mutableStateOf(false) }
    var manualLatText by rememberSaveable { mutableStateOf("") }
    var manualLngText by rememberSaveable { mutableStateOf("") }
    var isLocatingGps by remember { mutableStateOf(false) }
    var gpsStatusHint by remember { mutableStateOf<String?>(null) }
    var showPriceAlertsDialog by remember { mutableStateOf(false) }
    var showPriceAlertsUpgrade by remember { mutableStateOf(false) }
    var marketFlashDeals by remember {
        mutableStateOf<List<com.example.data.remote.FlashDealDto>>(emptyList())
    }
    var viewingSamplesProvider by remember { mutableStateOf<DirectoryProvider?>(null) }
    var viewingSamplesList by remember { mutableStateOf<List<PortfolioSampleEntity>>(emptyList()) }
    var isLoadingSamples by remember { mutableStateOf(false) }
    var samplesError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val hasActiveCoords = isValidCoordinates(uiState.userLatitude, uiState.userLongitude)

    val triggerGpsCapture: () -> Unit = {
        isLocatingGps = true
        gpsStatusHint = "Acquiring GPS coordinates…"
        captureDeviceLocation(
            context = context,
            onSuccess = { lat, lng, isApprox ->
                isLocatingGps = false
                manualLatText = String.format(Locale.US, "%.5f", lat)
                manualLngText = String.format(Locale.US, "%.5f", lng)
                gpsStatusHint = if (isApprox) "Approximate location set" else "Exact GPS set"
                onSetUserCoordinates(lat, lng)
            },
            onError = { msg ->
                isLocatingGps = false
                gpsStatusHint = msg
            }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerGpsCapture()
        } else {
            isLocatingGps = false
            gpsStatusHint = "Permission denied. Enter Lat/Lng manually."
            showManualCoords = true
        }
    }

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
        if (portal == DirectoryPortal.MARKET_PLACE) {
            com.example.data.repository.PlanEntitlementRepository()
                .listActiveFlashDeals(state = stateFilter, category = categoryFilter)
                .onSuccess { marketFlashDeals = it }
        }
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.statusMessage ?: uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    LaunchedEffect(viewingSamplesProvider?.id) {
        val target = viewingSamplesProvider ?: return@LaunchedEffect
        val repo = growthRepository
        if (repo == null) {
            viewingSamplesList = emptyList()
            isLoadingSamples = false
            samplesError = "Samples gallery unavailable offline."
            return@LaunchedEffect
        }
        isLoadingSamples = true
        samplesError = null
        viewingSamplesList = emptyList()
        repo.fetchPublicSamples(target.id)
            .onSuccess { viewingSamplesList = it }
            .onFailure { samplesError = it.message ?: "Could not load samples." }
        isLoadingSamples = false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (portal) {
                            DirectoryPortal.HOME -> "Directory & Ratings"
                            DirectoryPortal.SERVICE_PLACE -> "Service Space"
                            DirectoryPortal.MARKET_PLACE -> "Materials Market"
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

                // Unified Glassmorphic Filter Panel (State, LGA, Market/Plaza, Vertical/Category + GPS/Manual Coordinates Nearest)
                AnimatedVisibility(visible = showFilters) {
                    val lgaOptions = remember(stateFilter) { lgasForState(stateFilter) }
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        alpha = 0.82f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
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
                                if (portal == DirectoryPortal.SERVICE_PLACE) {
                                    val selectedVerticalLabel = remember(categoryFilter) {
                                        if (categoryFilter.isBlank()) "All Verticals"
                                        else TradeType.entries.firstOrNull {
                                            it.name.equals(categoryFilter, ignoreCase = true) ||
                                                it.title.equals(categoryFilter, ignoreCase = true)
                                        }?.shortTitle ?: categoryFilter
                                    }
                                    ExposedDropdownMenuBox(
                                        expanded = verticalMenuOpen,
                                        onExpandedChange = { verticalMenuOpen = it },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = selectedVerticalLabel,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Vertical") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = verticalMenuOpen) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                                .testTag("directory_filter_vertical")
                                        )
                                        ExposedDropdownMenu(
                                            expanded = verticalMenuOpen,
                                            onDismissRequest = { verticalMenuOpen = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("All Verticals") },
                                                onClick = {
                                                    categoryFilter = ""
                                                    verticalMenuOpen = false
                                                    triggerReload()
                                                }
                                            )
                                            TradeType.entries.forEach { trade ->
                                                DropdownMenuItem(
                                                    text = { Text(trade.title) },
                                                    onClick = {
                                                        categoryFilter = trade.name
                                                        verticalMenuOpen = false
                                                        triggerReload()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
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

                            // Coordinate / Nearest Filter Bar (Service Space & Materials Market)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    enabled = !isLocatingGps,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("directory_use_gps_button")
                                ) {
                                    if (isLocatingGps) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Filled.MyLocation,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (hasActiveCoords) "Update GPS" else "Use My Coordinates")
                                }

                                OutlinedButton(
                                    onClick = { showManualCoords = !showManualCoords },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("directory_toggle_manual_coords")
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Lat/Lng")
                                }

                                if (hasActiveCoords) {
                                    FilterChip(
                                        selected = if (portal == DirectoryPortal.MARKET_PLACE && marketSubTab == 1) {
                                            uiState.sortMode == MarketProductSortMode.NEAREST
                                        } else {
                                            uiState.sortProvidersByNearest
                                        },
                                        onClick = {
                                            if (portal == DirectoryPortal.MARKET_PLACE && marketSubTab == 1) {
                                                val next = if (uiState.sortMode == MarketProductSortMode.NEAREST) {
                                                    MarketProductSortMode.BEST_VALUE
                                                } else {
                                                    MarketProductSortMode.NEAREST
                                                }
                                                onChangeSort(next)
                                            } else {
                                                onToggleNearestProviders(!uiState.sortProvidersByNearest)
                                            }
                                        },
                                        label = {
                                            Text(
                                                "Nearest • ${
                                                    String.format(
                                                        Locale.US,
                                                        "%.3f, %.3f",
                                                        uiState.userLatitude,
                                                        uiState.userLongitude
                                                    )
                                                }"
                                            )
                                        },
                                        modifier = Modifier.testTag("directory_nearest_active_chip")
                                    )
                                    TextButton(
                                        onClick = {
                                            manualLatText = ""
                                            manualLngText = ""
                                            gpsStatusHint = null
                                            onSetUserCoordinates(null, null)
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("directory_clear_coords_button")
                                    ) {
                                        Text("Clear GPS")
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showManualCoords) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = manualLatText,
                                        onValueChange = { manualLatText = it },
                                        label = { Text("Lat") },
                                        placeholder = { Text("6.5244") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("directory_manual_lat_input")
                                    )
                                    OutlinedTextField(
                                        value = manualLngText,
                                        onValueChange = { manualLngText = it },
                                        label = { Text("Lng") },
                                        placeholder = { Text("3.3792") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("directory_manual_lng_input")
                                    )
                                    Button(
                                        onClick = {
                                            val lat = manualLatText.trim().toDoubleOrNull()
                                            val lng = manualLngText.trim().toDoubleOrNull()
                                            if (isValidCoordinates(lat, lng)) {
                                                gpsStatusHint = "Filtering nearest to entered coordinates"
                                                onSetUserCoordinates(lat, lng)
                                                showManualCoords = false
                                            } else {
                                                gpsStatusHint = "Enter valid latitude (-90..90) and longitude (-180..180)."
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("directory_apply_manual_coords")
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }

                            if (!gpsStatusHint.isNullOrBlank()) {
                                Text(
                                    text = gpsStatusHint.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (stateFilter.isNotBlank() || lgaFilter.isNotBlank() || marketFilter.isNotBlank() || categoryFilter.isNotBlank() || hasActiveCoords) {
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
                                            manualLatText = ""
                                            manualLngText = ""
                                            gpsStatusHint = null
                                            onSetUserCoordinates(null, null)
                                            triggerReload()
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("directory_clear_filters")
                                    ) {
                                        Text("Clear All Filters")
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
                        if (session != null && (session.role.equals("ARTISAN", true) || session.role.equals("SITE_ENGINEER", true) || session.isAdmin)) {
                            val canAlerts = com.example.domain.model.SiteSabiPlanEntitlements.canUsePriceAlerts(
                                session.role,
                                session.planTier,
                                session.subscriptionStartEpoch,
                                System.currentTimeMillis()
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    if (canAlerts) showPriceAlertsDialog = true else showPriceAlertsUpgrade = true
                                },
                                label = { Text(if (canAlerts) "Price Alerts" else "Price Alerts (Pro)") },
                                modifier = Modifier.testTag("directory_price_alerts_btn")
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
                    DirectoryListSkeleton(
                        itemCount = 5,
                        contentDescription = if (showingMaterials) "Loading materials market listings" else "Loading service providers",
                        modifier = Modifier.weight(1f)
                    )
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
                                    placement = "MATERIALS_PLACE",
                                    isRegistered = session != null,
                                    viewerRole = session?.role.orEmpty(),
                                    activeVertical = categoryFilter,
                                    viewerState = stateFilter.ifBlank { session?.state.orEmpty() },
                                    viewerLga = lgaFilter.ifBlank { session?.lga.orEmpty() },
                                    viewerPlace = marketFilter.ifBlank { session?.marketOrPlaza.orEmpty() }
                                )
                                com.example.ui.components.FlashDealsStrip(
                                    deals = marketFlashDeals,
                                    title = "Flash Deals in Materials"
                                )
                            }
                            items(uiState.products, key = { it.productUid }) { product ->
                                val priceText = currencyFormat.format(product.priceNgn)
                                val myProductRating = uiState.myRatingsByKey[ratingTargetKey(RatingTargetType.PRODUCT, product.productUid)]
                                val myShopRating = uiState.myRatingsByKey[ratingTargetKey(RatingTargetType.SELLER, product.sellerUserId)]
                                val distKm = haversineDistanceKm(
                                    uiState.userLatitude,
                                    uiState.userLongitude,
                                    product.latitude,
                                    product.longitude
                                )
                                DirectoryMaterialCard(
                                    product = product,
                                    priceText = priceText,
                                    distanceLabel = formatDistanceKm(distKm),
                                    canRate = session == null || product.sellerUserId != session.userId,
                                    myProductRating = myProductRating,
                                    myShopRating = myShopRating,
                                    onCall = {
                                        val phone = product.businessPhone.ifBlank { product.contactNumbers.split(",").firstOrNull()?.trim().orEmpty() }
                                        val safeTel = com.example.util.SafeGuards.buildSafeTelUri(phone)
                                        if (safeTel != null) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)))
                                            }
                                        }
                                    },
                                    onWhatsApp = {
                                        val waRaw = com.example.domain.model.SiteSabiPlanEntitlements.resolveWhatsappNumber(
                                            product.whatsappNumber,
                                            product.businessPhone
                                        )
                                        com.example.util.WhatsAppFlowHelper.openWhatsApp(
                                            context = context,
                                            rawPhone = waRaw,
                                            message = com.example.util.WhatsAppFlowHelper.sellerCatalogPhotosMessage(
                                                shopName = product.sellerDisplayWithShop,
                                                productName = product.name,
                                                category = product.category,
                                                priceNgn = product.priceNgn,
                                                skuCode = product.skuCode,
                                                location = product.locationLine,
                                                buyerName = session?.fullName.orEmpty()
                                            )
                                        )
                                    },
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
                                    placement = if (isSellerView) "MATERIALS_PLACE" else "SERVICE_PLACE",
                                    isRegistered = session != null,
                                    viewerRole = session?.role.orEmpty(),
                                    activeVertical = categoryFilter,
                                    viewerState = stateFilter.ifBlank { session?.state.orEmpty() },
                                    viewerLga = lgaFilter.ifBlank { session?.lga.orEmpty() },
                                    viewerPlace = marketFilter.ifBlank { session?.marketOrPlaza.orEmpty() }
                                )
                            }
                            items(filteredProviders, key = { it.id }) { provider ->
                                val myRating = uiState.myRatingsByKey[ratingTargetKey(provider.ratingTargetType, provider.id)]
                                val distKm = haversineDistanceKm(
                                    uiState.userLatitude,
                                    uiState.userLongitude,
                                    provider.latitude,
                                    provider.longitude
                                )
                                DirectoryProviderCard(
                                    provider = provider,
                                    distanceLabel = formatDistanceKm(distKm),
                                    isSelf = session != null && provider.id == session.userId,
                                    myRating = myRating,
                                    onCall = {
                                        val safeTel = com.example.util.SafeGuards.buildSafeTelUri(provider.primaryPhone)
                                        if (safeTel != null) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)))
                                            }
                                        }
                                    },
                                    onWhatsApp = {
                                        val waRaw = com.example.domain.model.SiteSabiPlanEntitlements.resolveWhatsappNumber(
                                            provider.whatsappNumber,
                                            provider.primaryPhone
                                        )
                                        val msg = if (provider.isSeller) {
                                            com.example.util.WhatsAppFlowHelper.sellerCatalogPhotosMessage(
                                                shopName = provider.displayTitle,
                                                location = provider.locationLine,
                                                buyerName = session?.fullName.orEmpty()
                                            )
                                        } else {
                                            com.example.util.WhatsAppFlowHelper.providerRequestSamplesMessage(
                                                providerName = provider.displayTitle,
                                                roleLabel = com.example.domain.model.roleDisplayName(provider.role),
                                                verticalLabel = provider.allowedVerticals,
                                                location = provider.locationLine,
                                                clientName = session?.fullName.orEmpty()
                                            )
                                        }
                                        com.example.util.WhatsAppFlowHelper.openWhatsApp(context, waRaw, msg)
                                    },
                                    onOpenMap = {
                                        val lat = provider.latitude
                                        val lng = provider.longitude
                                        if (lat != null && lng != null && lat.isFinite() && lng.isFinite()) {
                                            val safeUrl = com.example.util.SafeGuards.validateSafeWebUrl(
                                                "https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=16/$lat/$lng"
                                            )
                                            if (safeUrl != null) {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                                }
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
                                    },
                                    onViewSamples = if (growthRepository != null) {
                                        { viewingSamplesProvider = provider }
                                    } else null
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

    if (showPriceAlertsDialog && session != null) {
        PriceAlertsDialog(
            session = session,
            onDismiss = { showPriceAlertsDialog = false }
        )
    }
    if (showPriceAlertsUpgrade) {
        PlanUpgradePromptDialog(
            title = "Upgrade to Pro for Price Alerts",
            message = "Get notified when building material prices drop or rise across your chosen categories and states on SiteSabi.",
            onDismiss = { showPriceAlertsUpgrade = false }
        )
    }

    val samplesTarget = viewingSamplesProvider
    if (samplesTarget != null) {
        PublicProviderSamplesDialog(
            provider = samplesTarget,
            samples = viewingSamplesList,
            isLoading = isLoadingSamples,
            errorMessage = samplesError,
            onDismiss = { viewingSamplesProvider = null },
            onAskViaWhatsApp = {
                val waRaw = com.example.domain.model.SiteSabiPlanEntitlements.resolveWhatsappNumber(
                    samplesTarget.whatsappNumber,
                    samplesTarget.primaryPhone
                )
                val msg = if (samplesTarget.isSeller) {
                    com.example.util.WhatsAppFlowHelper.sellerCatalogPhotosMessage(
                        shopName = samplesTarget.displayTitle,
                        location = samplesTarget.locationLine,
                        buyerName = session?.fullName.orEmpty()
                    )
                } else {
                    com.example.util.WhatsAppFlowHelper.providerRequestSamplesMessage(
                        providerName = samplesTarget.displayTitle,
                        roleLabel = com.example.domain.model.roleDisplayName(samplesTarget.role),
                        verticalLabel = samplesTarget.allowedVerticals,
                        location = samplesTarget.locationLine,
                        clientName = session?.fullName.orEmpty()
                    )
                }
                com.example.util.WhatsAppFlowHelper.openWhatsApp(context, waRaw, msg)
            }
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
            text = "Same two-card flow as SiteSabi Directory. Each user or device can submit strictly 1 rating per artisan, engineer, shop, or material.",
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
                            contentDescription = "Service Space",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Service Space",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Browse verified Artisans & Engineers by vertical dropdown, nearest GPS coordinate, call or WhatsApp, and rate once per device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Service Space",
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
                        text = "Materials Market",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Explore material shops and compare products ranked by nearest GPS, highest rating & cheapest price. Rate once per user/device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Materials Market",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DirectoryProviderCard(
    provider: DirectoryProvider,
    distanceLabel: String = "",
    isSelf: Boolean,
    myRating: MyExistingRating?,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onOpenMap: () -> Unit,
    onRate: () -> Unit,
    onViewSamples: (() -> Unit)? = null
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
                        PlanTierBadge(planTier = provider.planTier, role = provider.role)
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

            if (provider.locationLine.isNotBlank() || distanceLabel.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (provider.locationLine.isNotBlank()) {
                        Text(
                            text = provider.locationLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (distanceLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "$distanceLabel away",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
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

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onViewSamples != null) {
                    TextButton(
                        onClick = onViewSamples,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("view_samples_provider_${provider.id}")
                    ) {
                        Icon(
                            Icons.Filled.PhotoLibrary,
                            contentDescription = if (provider.isSeller) "View shop catalog photos" else "View work samples",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (provider.isSeller) "Catalog" else "Samples")
                    }
                }
                if (provider.primaryPhone.isNotBlank() || provider.whatsappNumber.isNotBlank()) {
                    TextButton(onClick = onWhatsApp, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (provider.isSeller) "Catalog WA" else "Samples WA")
                    }
                }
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
private fun PublicProviderSamplesDialog(
    provider: DirectoryProvider,
    samples: List<PortfolioSampleEntity>,
    isLoading: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onAskViaWhatsApp: () -> Unit
) {
    val hasPhone = provider.whatsappNumber.isNotBlank() || provider.primaryPhone.isNotBlank()
    val hasBlurred = samples.any { it.isBlurred }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (provider.isSeller) "${provider.displayTitle} — Catalog" else "${provider.displayTitle} — Work Samples",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = provider.locationLine.ifBlank { com.example.domain.model.roleDisplayName(provider.role) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    isLoading -> {
                        PortfolioSamplesSkeleton(
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    !errorMessage.isNullOrBlank() -> {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    samples.isEmpty() -> {
                        Text(
                            text = "No uploaded photos yet. Tap below to request photos directly on WhatsApp.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        if (hasBlurred) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Some gallery photos are blurred pending the provider's subscription renewal. Their display picture stays clear; ask via WhatsApp for more samples.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(samples, key = { it.sampleUid }) { sample ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    BlurredSampleImage(
                                        imageUrl = sample.imageUrl,
                                        title = sample.title.ifBlank { "Sample" },
                                        isBlurred = sample.isBlurred,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp),
                                        onUnlockClick = if (hasPhone) onAskViaWhatsApp else null
                                    )
                                    if (sample.title.isNotBlank()) {
                                        Text(
                                            text = sample.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (sample.caption.isNotBlank()) {
                                        Text(
                                            text = sample.caption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (hasPhone) {
                Button(
                    onClick = onAskViaWhatsApp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("samples_dialog_whatsapp_button")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask via WA")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("samples_dialog_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun DirectoryMaterialCard(
    product: DirectoryMarketProduct,
    priceText: String,
    distanceLabel: String = "",
    canRate: Boolean,
    myProductRating: MyExistingRating?,
    myShopRating: MyExistingRating?,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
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
                        PlanTierBadge(planTier = product.planTier, role = "SELLER")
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
                if (distanceLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "$distanceLabel away",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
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
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                val hasContact = product.businessPhone.isNotBlank() || product.whatsappNumber.isNotBlank()
                if (hasContact) {
                    TextButton(
                        onClick = onWhatsApp,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Photos WA")
                    }
                }
                if (product.businessPhone.isNotBlank()) {
                    TextButton(
                        onClick = onCall,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call")
                    }
                }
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
