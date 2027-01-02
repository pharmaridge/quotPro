// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SellerProductEntity
import com.example.data.repository.SellerProductDraft
import com.example.domain.model.ALL_SELLER_PRODUCT_CATEGORIES
import com.example.domain.model.SELLER_PRODUCT_UNITS
import com.example.data.local.UserSession
import com.example.ui.components.R2ImageField
import com.example.util.Formatters.formatNaira
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditSellerProductDialog(
    initial: SellerProductEntity?,
    sellerCategories: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (SellerProductDraft) -> Unit,
    session: UserSession? = null
) {
    val preferredCategories = remember(sellerCategories) {
        (sellerCategories + ALL_SELLER_PRODUCT_CATEGORIES).distinctBy { it.lowercase(Locale.US) }
    }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(
            initial?.category
                ?: sellerCategories.firstOrNull()
                ?: ALL_SELLER_PRODUCT_CATEGORIES.first()
        )
    }
    var brandOrSpec by remember { mutableStateOf(initial?.brandOrSpec.orEmpty()) }
    var skuCode by remember { mutableStateOf(initial?.skuCode.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var unitLabel by remember { mutableStateOf(initial?.unitLabel ?: "piece") }
    var priceText by remember {
        mutableStateOf(
            if (initial != null && initial.priceNgn > 0.0) {
                if (initial.priceNgn % 1.0 == 0.0) initial.priceNgn.toLong().toString()
                else initial.priceNgn.toString()
            } else ""
        )
    }
    var stockQtyText by remember { mutableStateOf(initial?.stockQuantity?.toString() ?: "10") }
    var minOrderText by remember { mutableStateOf(initial?.minOrderQuantity?.toString() ?: "1") }
    var isAvailable by remember { mutableStateOf(initial?.isAvailable ?: true) }
    var isNegotiable by remember { mutableStateOf(initial?.isNegotiable ?: false) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var localError by remember { mutableStateOf<String?>(null) }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Shop Product" else "Edit Product Details",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        localError = null
                    },
                    label = { Text("Product Name *") },
                    placeholder = { Text("e.g. Dangote 3X Cement 50kg") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_product_name_input")
                )

                Text(
                    text = "Product Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    preferredCategories.take(12).forEach { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Selected / Custom Category") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_product_category_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Unit Price (₦) *") },
                        placeholder = { Text("e.g. 9500") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("seller_product_price_input")
                    )
                    OutlinedTextField(
                        value = stockQtyText,
                        onValueChange = { stockQtyText = it.filter { c -> c.isDigit() } },
                        label = { Text("Stock Qty") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("seller_product_qty_input")
                    )
                }

                Text(
                    text = "Selling Unit",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SELLER_PRODUCT_UNITS.forEach { u ->
                        FilterChip(
                            selected = unitLabel.equals(u, ignoreCase = true),
                            onClick = { unitLabel = u },
                            label = { Text(u, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = minOrderText,
                    onValueChange = { minOrderText = it.filter { c -> c.isDigit() } },
                    label = { Text("Minimum Order Quantity") },
                    placeholder = { Text("1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_product_moq_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Available / In Stock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isAvailable) "Buyers can order this item" else "Hidden as Out of Stock",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isAvailable,
                                onCheckedChange = { isAvailable = it },
                                modifier = Modifier.testTag("seller_product_available_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Price is Negotiable",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isNegotiable) "Shows 'Negotiable' badge to buyers" else "Shows 'Fixed Price'",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isNegotiable,
                                onCheckedChange = { isNegotiable = it },
                                modifier = Modifier.testTag("seller_product_negotiable_switch")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = brandOrSpec,
                    onValueChange = { brandOrSpec = it },
                    label = { Text("Brand / Size / Specification") },
                    placeholder = { Text("e.g. 50kg, 12mm TMT, 2.5mm Coleman") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_product_brand_input")
                )

                OutlinedTextField(
                    value = skuCode,
                    onValueChange = { skuCode = it },
                    label = { Text("SKU / Shelf Code (optional)") },
                    placeholder = { Text("e.g. CEM-01 or A12-04") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_product_sku_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Product Description / Delivery Notes") },
                    placeholder = { Text("Quality grade, bulk discount, pickup or delivery info...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_product_description_input")
                )

                val productUploadLockReason = remember(
                    session?.role,
                    session?.planTier,
                    session?.subscriptionStartEpoch,
                    session?.subscriptionEndEpoch
                ) {
                    session?.let {
                        com.example.domain.model.SiteSabiPlanEntitlements.mediaUploadLockReason(
                            role = it.role,
                            planTier = it.planTier,
                            subscriptionStartEpoch = it.subscriptionStartEpoch,
                            subscriptionEndEpoch = it.subscriptionEndEpoch,
                            nowEpoch = System.currentTimeMillis()
                        )
                    }
                }
                R2ImageField(
                    label = "Product Photo (optional)",
                    currentUrl = imageUrl,
                    folder = "products",
                    session = session,
                    onUrlChange = { imageUrl = it; localError = null },
                    testTagPrefix = "seller_product_photo",
                    previewHeight = 100.dp,
                    lockedReason = productUploadLockReason
                )

                if (initial != null) {
                    Text(
                        text = "Added: ${dateFmt.format(Date(initial.createdAt))} • Updated: ${dateFmt.format(Date(initial.updatedAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (localError != null) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val parsedPrice = priceText.toDoubleOrNull()
                    if (cleanName.isBlank()) {
                        localError = "Enter a product name."
                        return@Button
                    }
                    if (parsedPrice == null || parsedPrice < 0.0) {
                        localError = "Enter a valid price in Naira."
                        return@Button
                    }
                    val parsedQty = stockQtyText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val parsedMoq = minOrderText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    onSave(
                        SellerProductDraft(
                            id = initial?.id ?: 0L,
                            productUid = initial?.productUid.orEmpty(),
                            name = cleanName,
                            category = category.trim().ifBlank { "General Building Materials" },
                            brandOrSpec = brandOrSpec.trim(),
                            skuCode = skuCode.trim(),
                            description = description.trim(),
                            unitLabel = unitLabel.trim().ifBlank { "piece" },
                            priceNgn = parsedPrice,
                            stockQuantity = parsedQty,
                            isAvailable = isAvailable,
                            isNegotiable = isNegotiable,
                            minOrderQuantity = parsedMoq,
                            imageUrl = imageUrl.trim(),
                            createdAt = initial?.createdAt ?: 0L
                        )
                    )
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("seller_product_save_button")
            ) {
                Text(if (isSaving) "Saving..." else if (initial == null) "Add Product" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun QuickUpdateProductDialog(
    product: SellerProductEntity,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (priceNgn: Double, stockQty: Int, isAvailable: Boolean, isNegotiable: Boolean) -> Unit
) {
    var priceText by remember {
        mutableStateOf(
            if (product.priceNgn % 1.0 == 0.0) product.priceNgn.toLong().toString()
            else product.priceNgn.toString()
        )
    }
    var qtyText by remember { mutableStateOf(product.stockQuantity.toString()) }
    var isAvailable by remember { mutableStateOf(product.isAvailable) }
    var isNegotiable by remember { mutableStateOf(product.isNegotiable) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Update • ${product.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current: ${formatNaira(product.priceNgn)} / ${product.unitLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it.filter { c -> c.isDigit() || c == '.' }
                        localError = null
                    },
                    label = { Text("New Price (₦ per ${product.unitLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_update_price_input")
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                    label = { Text("Stock Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_update_qty_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available / In Stock", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isAvailable,
                        onCheckedChange = { isAvailable = it },
                        modifier = Modifier.testTag("quick_update_available_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Price Negotiable", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isNegotiable,
                        onCheckedChange = { isNegotiable = it },
                        modifier = Modifier.testTag("quick_update_negotiable_switch")
                    )
                }
                if (localError != null) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull()
                    if (price == null || price < 0.0) {
                        localError = "Enter a valid Naira price."
                        return@Button
                    }
                    val qty = qtyText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    onSave(price, qty, isAvailable, isNegotiable)
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("quick_update_save_button")
            ) {
                Text(if (isSaving) "Updating..." else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DeleteProductConfirmDialog(
    product: SellerProductEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove Product?") },
        text = {
            Column {
                Text("Remove \"${product.name}\" from your shop catalog and public directory?")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "You can add it back anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_product_button")
            ) {
                Text("Remove")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
