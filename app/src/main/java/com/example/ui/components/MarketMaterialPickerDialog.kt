// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.RatingTargetType
import com.example.ui.viewmodel.DirectoryUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MarketMaterialPickerDialog(
    uiState: DirectoryUiState,
    defaultCategory: String = "",
    onDismiss: () -> Unit,
    onSearch: (query: String, availableOnly: Boolean, negotiableOnly: Boolean, sortMode: MarketProductSortMode) -> Unit,
    onChangeSort: (MarketProductSortMode) -> Unit,
    onSelectProduct: (DirectoryMarketProduct) -> Unit,
    onRateProduct: (DirectoryMarketProduct) -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var availableOnly by remember { mutableStateOf(true) }
    var negotiableOnly by remember { mutableStateOf(false) }
    var categoryScope by remember(defaultCategory) { mutableStateOf(false) }

    val currencyFormat = remember {
        NumberFormat.getCurrencyInstance(Locale("en", "NG")).apply {
            maximumFractionDigits = 0
        }
    }

    LaunchedEffect(Unit) {
        onSearch("", availableOnly, negotiableOnly, MarketProductSortMode.BEST_VALUE)
    }

    val displayedProducts = remember(uiState.products, categoryScope, defaultCategory) {
        if (categoryScope && defaultCategory.isNotBlank()) {
            uiState.products.filter { it.category.equals(defaultCategory, ignoreCase = true) }
        } else {
            uiState.products
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(12.dp)
                .heightIn(min = 420.dp, max = 720.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Material from Market Place",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (uiState.isProductsLive) {
                                "Sorted by highest user rating & cheapest price"
                            } else {
                                "Offline catalog cache • Sorted by rating & price"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_market_picker_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close market picker")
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
                        placeholder = { Text("Search cement, rod, pipe, paint, cable…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("market_picker_search_input")
                    )
                    Button(
                        onClick = { onSearch(searchText.trim(), availableOnly, negotiableOnly, uiState.sortMode) },
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("market_picker_search_button")
                    ) {
                        Text("Find")
                    }
                }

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
                            modifier = Modifier.testTag("market_sort_${mode.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = availableOnly,
                        onClick = {
                            availableOnly = !availableOnly
                            onSearch(searchText.trim(), availableOnly, negotiableOnly, uiState.sortMode)
                        },
                        label = { Text("In Stock Only") },
                        modifier = Modifier.testTag("market_filter_in_stock")
                    )
                    FilterChip(
                        selected = negotiableOnly,
                        onClick = {
                            negotiableOnly = !negotiableOnly
                            onSearch(searchText.trim(), availableOnly, negotiableOnly, uiState.sortMode)
                        },
                        label = { Text("Negotiable Only") },
                        modifier = Modifier.testTag("market_filter_negotiable")
                    )
                    if (defaultCategory.isNotBlank()) {
                        FilterChip(
                            selected = categoryScope,
                            onClick = { categoryScope = !categoryScope },
                            label = { Text(defaultCategory) },
                            modifier = Modifier.testTag("market_filter_category")
                        )
                    }
                }

                if (uiState.isLoadingProducts) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (displayedProducts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching materials found in Market Place.\nTry clearing filters or searching another keyword.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(displayedProducts, key = { it.productUid }) { product ->
                            MarketPickerProductCard(
                                product = product,
                                priceText = currencyFormat.format(product.priceNgn),
                                onSelect = { onSelectProduct(product) },
                                onRate = { onRateProduct(product) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketPickerProductCard(
    product: DirectoryMarketProduct,
    priceText: String,
    onSelect: () -> Unit,
    onRate: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                        size = 48.dp,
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
                        text = listOf(product.category, product.brandOrSpec)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "per ${product.unitLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RatingBadgeChip(
                    avgRating = product.effectiveRating,
                    ratingCount = product.effectiveRatingCount,
                    fallbackLabel = "New"
                )
                if (product.isUsingSellerRatingFallback) {
                    Text(
                        text = "(Shop rating)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        fontWeight = FontWeight.SemiBold,
                        color = if (product.isNegotiable) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (product.inStock) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Text(
                        text = if (product.inStock) "Qty: ${product.stockQuantity}" else "Out of Stock",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.inStock) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = buildString {
                        append(product.sellerDisplayWithShop)
                        if (product.locationLine.isNotBlank()) {
                            append(" • ")
                            append(product.locationLine)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onRate,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rate_market_product_${product.productUid}")
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rate")
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = onSelect,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("use_market_product_${product.productUid}")
                ) {
                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use in Quote")
                }
            }
        }
    }
}
