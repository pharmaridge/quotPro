// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSession
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.DirectoryProvider
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.RatingTargetType
import com.example.ui.components.RatingBadgeChip
import com.example.ui.components.SubmitRatingDialog
import com.example.ui.viewmodel.DirectoryUiState
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryAndRatingsScreen(
    session: UserSession,
    uiState: DirectoryUiState,
    onBack: () -> Unit,
    onLoadProviders: (roleFilter: String, search: String) -> Unit,
    onLoadProducts: (search: String, sortMode: MarketProductSortMode) -> Unit,
    onChangeSort: (MarketProductSortMode) -> Unit,
    onOpenRating: (RatingTargetType, String, String, String, Double, Int) -> Unit,
    onCloseRating: () -> Unit,
    onSubmitRating: (raterName: String, stars: Int, comment: String) -> Unit,
    onClearMessages: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Service Place, 1 = Market Shops, 2 = Materials
    var searchText by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    val currencyFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "NG")).apply {
            maximumFractionDigits = 0
        }
    }

    LaunchedEffect(activeTab) {
        when (activeTab) {
            0 -> onLoadProviders("PRO", searchText.trim())
            1 -> onLoadProviders("SELLER", searchText.trim())
            else -> onLoadProducts(searchText.trim(), uiState.sortMode)
        }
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
                title = { Text("Directory & Ratings") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("directory_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            when (activeTab) {
                                0 -> onLoadProviders("PRO", searchText.trim())
                                1 -> onLoadProviders("SELLER", searchText.trim())
                                else -> onLoadProducts(searchText.trim(), uiState.sortMode)
                            }
                        },
                        modifier = Modifier.testTag("directory_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh directory")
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Service Place") },
                    modifier = Modifier.testTag("directory_tab_services")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Shops") },
                    modifier = Modifier.testTag("directory_tab_shops")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("Materials") },
                    modifier = Modifier.testTag("directory_tab_materials")
                )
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
                            when (activeTab) {
                                0 -> "Search artisan, engineer, trade, state…"
                                1 -> "Search shop, market, plaza, LGA…"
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
                    onClick = {
                        when (activeTab) {
                            0 -> onLoadProviders("PRO", searchText.trim())
                            1 -> onLoadProviders("SELLER", searchText.trim())
                            else -> onLoadProducts(searchText.trim(), uiState.sortMode)
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("directory_search_button")
                ) {
                    Text("Go")
                }
            }

            if (activeTab == 2) {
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

            val isLive = if (activeTab == 2) uiState.isProductsLive else uiState.isProvidersLive
            Text(
                text = if (isLive) {
                    "Live Supabase Directory • Rate peers, shops & materials"
                } else {
                    "Offline local cache • Connect online for all listings & live ratings"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val isLoading = if (activeTab == 2) uiState.isLoadingProducts else uiState.isLoadingProviders
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (activeTab == 2) {
                if (uiState.products.isEmpty()) {
                    DirectoryEmptyState("No materials found yet. Check your connection or try another search.")
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(uiState.products, key = { it.productUid }) { product ->
                            val priceText = currencyFormat.format(product.priceNgn)
                            DirectoryMaterialCard(
                                product = product,
                                priceText = priceText,
                                canRate = product.sellerUserId != session.userId,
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
                val filteredProviders = uiState.providers.filter {
                    if (activeTab == 0) !it.isSeller else it.isSeller
                }
                if (filteredProviders.isEmpty()) {
                    DirectoryEmptyState(
                        if (activeTab == 0) "No artisans or engineers found."
                        else "No sellers or shops found."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredProviders, key = { it.id }) { provider ->
                            DirectoryProviderCard(
                                provider = provider,
                                isSelf = provider.id == session.userId,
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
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
                    Text(if (isSelf) "You" else "Rate")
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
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
                    Text("Rate Shop")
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
                    Text("Rate Material")
                }
            }
        }
    }
}
