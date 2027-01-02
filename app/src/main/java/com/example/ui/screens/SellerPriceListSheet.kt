// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.QuotationWithDetails
import com.example.data.local.SellerProductEntity
import com.example.data.local.UserSession
import com.example.domain.calculator.DiscountMode
import com.example.domain.calculator.NIGERIA_DEFAULT_VAT_PERCENT
import com.example.domain.calculator.PriceListDraft
import com.example.domain.calculator.PriceListLineItem
import com.example.domain.calculator.SellerPriceListCalculator
import com.example.pdf.SellerPriceListPdfGenerator
import com.example.ui.components.formatWhatsAppDigits
import com.example.util.Formatters.formatNaira
import java.util.Locale
import java.util.UUID

/**
 * Guided Seller Price List & Discount Quote Studio.
 * Lets shop owners pick live inventory items or custom items, apply per-item or order-level
 * reductions (% or ₦), add delivery/loading fees & optional 7.5% VAT, save locally to Room v24,
 * print/export A4 PDF, copy text, or send directly via WhatsApp.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SellerPriceListDialog(
    session: UserSession,
    inventory: List<SellerProductEntity>,
    savedLists: List<QuotationWithDetails>,
    onSave: (PriceListDraft, (Long) -> Unit) -> Unit,
    onDeleteSaved: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Builder, 1 = Saved
    var draft by remember { mutableStateOf(PriceListDraft()) }
    var inventorySearch by remember { mutableStateOf("") }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val computed = remember(draft) { SellerPriceListCalculator.compute(draft) }
    val matchingInventory = remember(inventory, inventorySearch) {
        val q = inventorySearch.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) inventory.take(12)
        else inventory.filter {
            it.name.lowercase(Locale.getDefault()).contains(q) ||
                it.category.lowercase(Locale.getDefault()).contains(q) ||
                it.brandOrSpec.lowercase(Locale.getDefault()).contains(q)
        }.take(20)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Shop Price List & Quote", fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = session.businessName.ifBlank { session.fullName },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("price_list_close_btn")) {
                            Icon(Icons.Default.Close, contentDescription = "Close Price List Studio")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                draft = PriceListDraft()
                                feedbackBanner = "Started a fresh price list."
                                activeTab = 0
                            }
                        ) {
                            Text("New")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                TabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Builder (${draft.items.size})") },
                        modifier = Modifier.testTag("price_list_tab_builder")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Saved (${savedLists.size})") },
                        modifier = Modifier.testTag("price_list_tab_saved")
                    )
                }

                if (!feedbackBanner.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = feedbackBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { feedbackBanner = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss note")
                            }
                        }
                    }
                }

                if (activeTab == 0) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Step 1: Details
                        item {
                            StepHeader("1", "Customer & Price List Header")
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = draft.title,
                                onValueChange = { draft = draft.copy(title = it) },
                                label = { Text("Price List Title") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("price_list_title_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = draft.customerName,
                                    onValueChange = { draft = draft.copy(customerName = it) },
                                    label = { Text("Customer Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = draft.customerPhone,
                                    onValueChange = { draft = draft.copy(customerPhone = it) },
                                    label = { Text("WhatsApp / Phone") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = draft.customerAddress,
                                onValueChange = { draft = draft.copy(customerAddress = it) },
                                label = { Text("Delivery Site / Address (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Step 2: Pick from Shop Inventory
                        item {
                            StepHeader("2", "Pick Items from Your Shop or Add Custom")
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = inventorySearch,
                                onValueChange = { inventorySearch = it },
                                placeholder = { Text("Search your shop items to add...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            if (matchingInventory.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    matchingInventory.forEach { prod ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                            onClick = {
                                                val newItem = PriceListLineItem(
                                                    name = prod.name,
                                                    category = prod.category,
                                                    specification = prod.brandOrSpec,
                                                    unit = prod.unitLabel.ifBlank { "piece" },
                                                    quantity = 1.0,
                                                    unitPrice = prod.priceNgn,
                                                    sellerProductUid = prod.productUid,
                                                    isNegotiable = prod.isNegotiable
                                                )
                                                draft = draft.copy(items = draft.items + newItem)
                                                feedbackBanner = "Added ${prod.name}"
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "${prod.name.take(20)} • ${formatNaira(prod.priceNgn)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            } else {
                                Text(
                                    text = "No matching shop items — tap below to add a custom material line.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    draft = draft.copy(
                                        items = draft.items + PriceListLineItem(
                                            name = "",
                                            unit = "piece",
                                            quantity = 1.0,
                                            unitPrice = 0.0
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("price_list_add_custom_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Custom Item Line")
                            }
                        }

                        // Line items list
                        items(computed.lines, key = { it.item.id }) { line ->
                            PriceListItemEditorCard(
                                line = line,
                                onChange = { updated ->
                                    draft = draft.copy(
                                        items = draft.items.map { if (it.id == updated.id) updated else it }
                                    )
                                },
                                onRemove = {
                                    draft = draft.copy(items = draft.items.filterNot { it.id == line.item.id })
                                }
                            )
                        }

                        // Step 3: Order-level Reductions, Delivery, VAT & Terms
                        item {
                            StepHeader("3", "Order Reduction, Fees & Terms")
                            Spacer(Modifier.height(8.dp))
                            ElevatedCard(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Overall Discount / Trade Reduction",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DiscountMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = draft.orderDiscountMode == mode,
                                                onClick = { draft = draft.copy(orderDiscountMode = mode) },
                                                label = { Text(mode.label) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    if (draft.orderDiscountMode != DiscountMode.NONE) {
                                        var discTxt by remember(draft.orderDiscountMode, draft.localId) {
                                            mutableStateOf(
                                                if (draft.orderDiscountValue > 0.0) draft.orderDiscountValue.toString().removeSuffix(".0") else ""
                                            )
                                        }
                                        OutlinedTextField(
                                            value = discTxt,
                                            onValueChange = { raw ->
                                                discTxt = raw
                                                draft = draft.copy(orderDiscountValue = raw.replace(",", "").toDoubleOrNull() ?: 0.0)
                                            },
                                            label = {
                                                Text(
                                                    if (draft.orderDiscountMode == DiscountMode.PERCENT) "Reduction (%)" else "Reduction Amount (₦)"
                                                )
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("price_list_order_discount_input")
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        var delTxt by remember(draft.localId) {
                                            mutableStateOf(if (draft.deliveryFee > 0.0) draft.deliveryFee.toString().removeSuffix(".0") else "")
                                        }
                                        OutlinedTextField(
                                            value = delTxt,
                                            onValueChange = { raw ->
                                                delTxt = raw
                                                draft = draft.copy(deliveryFee = raw.replace(",", "").toDoubleOrNull() ?: 0.0)
                                            },
                                            label = { Text("Delivery Fee (₦)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        var loadTxt by remember(draft.localId) {
                                            mutableStateOf(if (draft.loadingFee > 0.0) draft.loadingFee.toString().removeSuffix(".0") else "")
                                        }
                                        OutlinedTextField(
                                            value = loadTxt,
                                            onValueChange = { raw ->
                                                loadTxt = raw
                                                draft = draft.copy(loadingFee = raw.replace(",", "").toDoubleOrNull() ?: 0.0)
                                            },
                                            label = { Text("Loading Fee (₦)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Include VAT (${String.format(Locale.US, "%.1f", draft.vatRatePercent)}%)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("Optional Nigerian VAT on net items", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = draft.vatEnabled,
                                            onCheckedChange = { draft = draft.copy(vatEnabled = it, vatRatePercent = NIGERIA_DEFAULT_VAT_PERCENT) }
                                        )
                                    }

                                    var valDaysTxt by remember(draft.localId) { mutableStateOf(draft.validityDays.toString()) }
                                    OutlinedTextField(
                                        value = valDaysTxt,
                                        onValueChange = { raw ->
                                            valDaysTxt = raw.filter { it.isDigit() }
                                            draft = draft.copy(validityDays = (valDaysTxt.toIntOrNull() ?: 7).coerceIn(1, 365))
                                        },
                                        label = { Text("Valid for (days)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = draft.paymentTerms,
                                        onValueChange = { draft = draft.copy(paymentTerms = it) },
                                        label = { Text("Payment Terms") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.deliveryTerms,
                                        onValueChange = { draft = draft.copy(deliveryTerms = it) },
                                        label = { Text("Pickup / Delivery Terms") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.notes,
                                        onValueChange = { draft = draft.copy(notes = it) },
                                        label = { Text("Notes / Disclaimer") },
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Step 4: Live Receipt Ledger Summary
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("price_list_summary_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("LIVE PRICE LIST SUMMARY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    SummaryRow("Subtotal (Before Discount)", formatNaira(computed.grossSubtotal))
                                    if (computed.lineDiscountTotal > 0.0) {
                                        SummaryRow("Item Discounts", "-${formatNaira(computed.lineDiscountTotal)}", isHighlight = true)
                                    }
                                    if (computed.orderDiscountTotal > 0.0) {
                                        SummaryRow("Order Reduction", "-${formatNaira(computed.orderDiscountTotal)}", isHighlight = true)
                                    }
                                    if (computed.totalSavingsNgn > 0.0) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "Total Customer Savings (${String.format(Locale.US, "%.1f", computed.totalSavingsPercent)}%)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    formatNaira(computed.totalSavingsNgn),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                    if (computed.deliveryFee > 0.0) SummaryRow("Delivery Fee", formatNaira(computed.deliveryFee))
                                    if (computed.loadingFee > 0.0) SummaryRow("Loading Fee", formatNaira(computed.loadingFee))
                                    if (draft.vatEnabled && computed.vatAmount > 0.0) SummaryRow("VAT (${String.format(Locale.US, "%.1f", draft.vatRatePercent)}%)", formatNaira(computed.vatAmount))
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("GRAND TOTAL", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                        Text(
                                            formatNaira(computed.grandTotal),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (draft.items.isEmpty() || draft.items.all { it.name.isBlank() }) {
                                                feedbackBanner = "Add at least one item before saving."
                                                return@Button
                                            }
                                            onSave(draft.copy(items = draft.items.filter { it.name.isNotBlank() })) { newId ->
                                                draft = draft.copy(localId = newId)
                                                feedbackBanner = "Price list saved offline to your shop."
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("price_list_save_btn")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save List")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (draft.items.isEmpty()) {
                                                feedbackBanner = "Add at least one item to export PDF."
                                                return@OutlinedButton
                                            }
                                            SellerPriceListPdfGenerator.printPriceList(context, draft, session)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("price_list_pdf_btn")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export PDF")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        onClick = {
                                            if (draft.items.isEmpty()) {
                                                feedbackBanner = "Add at least one item to share on WhatsApp."
                                                return@Button
                                            }
                                            val text = SellerPriceListCalculator.buildShareText(draft, session)
                                            val rawUrl = com.example.util.WhatsAppFlowHelper.buildWhatsAppUrl(draft.customerPhone, text)
                                            val safeUrl = com.example.util.SafeGuards.validateSafeWebUrl(rawUrl)
                                            if (safeUrl != null) {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
                                                    .onFailure { feedbackBanner = "WhatsApp is not installed on this device." }
                                            } else {
                                                feedbackBanner = "Could not build a safe WhatsApp link."
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("price_list_whatsapp_btn")
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("WhatsApp")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val text = SellerPriceListCalculator.buildShareText(draft, session)
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("SiteSabi Price List", text))
                                            feedbackBanner = "Price list copied to clipboard."
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("price_list_copy_btn")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy Text")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Saved Price Lists tab
                    if (savedLists.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("No Saved Price Lists Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Build a shop price list with item or order discounts and save it here for instant PDF or WhatsApp resend.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(savedLists, key = { it.quotation.id }) { record ->
                                val q = record.quotation
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(q.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(formatNaira(q.grandTotal), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(
                                            "${q.quoteNumber} • ${record.items.size} items • ${q.clientName.ifBlank { "General Customer" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (q.damagesMinusTotal > 0.0) {
                                            Text(
                                                "Discounts / Reductions: -${formatNaira(q.damagesMinusTotal)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    draft = SellerPriceListCalculator.fromRoomRecord(record)
                                                    activeTab = 0
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Edit")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val copyDraft = SellerPriceListCalculator.fromRoomRecord(record)
                                                        .copy(localId = 0L, quoteNumber = "", quoteUid = UUID.randomUUID().toString())
                                                    draft = copyDraft
                                                    activeTab = 0
                                                    feedbackBanner = "Duplicated into a new draft."
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Copy")
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(onClick = { onDeleteSaved(q.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete price list", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PriceListItemEditorCard(
    line: com.example.domain.calculator.ComputedLineTotal,
    onChange: (PriceListLineItem) -> Unit,
    onRemove: () -> Unit
) {
    val item = line.item
    var qtyTxt by remember(item.id) {
        mutableStateOf(if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else item.quantity.toString())
    }
    var priceTxt by remember(item.id) {
        mutableStateOf(if (item.unitPrice > 0.0) item.unitPrice.toString().removeSuffix(".0") else "")
    }
    var discTxt by remember(item.id, item.discountMode) {
        mutableStateOf(if (item.discountValue > 0.0) item.discountValue.toString().removeSuffix(".0") else "")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = { onChange(item.copy(name = it)) },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyTxt,
                    onValueChange = { raw ->
                        qtyTxt = raw
                        onChange(item.copy(quantity = raw.toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.7f)
                )
                OutlinedTextField(
                    value = item.unit,
                    onValueChange = { onChange(item.copy(unit = it)) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = priceTxt,
                    onValueChange = { raw ->
                        priceTxt = raw
                        onChange(item.copy(unitPrice = raw.replace(",", "").toDoubleOrNull() ?: 0.0))
                    },
                    label = { Text("Rate (₦)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.Center
            ) {
                DiscountMode.entries.forEach { mode ->
                    FilterChip(
                        selected = item.discountMode == mode,
                        onClick = { onChange(item.copy(discountMode = mode)) },
                        label = { Text(mode.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            if (item.discountMode != DiscountMode.NONE) {
                OutlinedTextField(
                    value = discTxt,
                    onValueChange = { raw ->
                        discTxt = raw
                        onChange(item.copy(discountValue = raw.replace(",", "").toDoubleOrNull() ?: 0.0))
                    },
                    label = {
                        Text(if (item.discountMode == DiscountMode.PERCENT) "Line Discount (%)" else "Line Discount (₦)")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (line.discountNgn > 0.0) {
                    Text(
                        text = "${formatNaira(line.gross)}  (Less ${formatNaira(line.discountNgn)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                } else {
                    Text("Standard rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = formatNaira(line.net),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StepHeader(step: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(step, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onPrimary)
        }
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SummaryRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
