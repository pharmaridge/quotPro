// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.UserSession
import com.example.data.remote.FlashDealDto
import com.example.data.remote.PriceAlertDto
import com.example.data.remote.PriceChangeEventDto
import com.example.data.remote.R2MediaUploader
import com.example.data.repository.PlanEntitlementRepository
import com.example.domain.model.ALL_SELLER_PRODUCT_CATEGORIES
import com.example.domain.model.SiteSabiPlanEntitlements
import com.example.util.Formatters.formatNaira
import kotlinx.coroutines.launch

@Composable
fun PlanUpgradePromptDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = null,
                tint = Color(0xFFB45309)
            )
        },
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("upgrade_prompt_ok_btn")
            ) {
                Text("Got It")
            }
        }
    )
}

@Composable
fun FlashDealsStrip(
    deals: List<FlashDealDto>,
    modifier: Modifier = Modifier,
    title: String = "Flash Deals"
) {
    if (deals.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Color(0xFFD97706),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = Color(0xFFFEF3C7),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "LIMITED PROMO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(deals, key = { it.dealUid }) { deal ->
                val imgUrl = remember(deal.imageUrl) { R2MediaUploader.resolveDeliveryUrl(deal.imageUrl) }
                val discountPct = if (deal.originalPriceNgn > deal.promoPriceNgn && deal.originalPriceNgn > 0.0) {
                    (((deal.originalPriceNgn - deal.promoPriceNgn) / deal.originalPriceNgn) * 100.0).toInt()
                } else {
                    0
                }
                Card(
                    modifier = Modifier
                        .width(248.dp)
                        .testTag("flash_deal_card_${deal.dealUid}"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (imgUrl.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(96.dp)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = imgUrl,
                                    contentDescription = deal.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                                if (discountPct > 0) {
                                    Surface(
                                        color = Color(0xFFDC2626),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                    ) {
                                        Text(
                                            text = "-$discountPct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = deal.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatNaira(deal.promoPriceNgn),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (deal.originalPriceNgn > deal.promoPriceNgn) {
                                    Text(
                                        text = formatNaira(deal.originalPriceNgn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }
                                Text(
                                    text = "/ ${deal.unitLabel.orEmpty().ifBlank { "unit" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = listOfNotNull(
                                    deal.sellerBusinessName?.takeIf { it.isNotBlank() },
                                    deal.state?.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val callNum = deal.sellerPhone?.trim().orEmpty()
                            val waRaw = SiteSabiPlanEntitlements.resolveWhatsappNumber(deal.sellerWhatsapp, callNum)
                            val waDigits = waRaw.replace(Regex("[^0-9]"), "")
                            if (waDigits.isNotEmpty() || callNum.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (waDigits.isNotEmpty()) {
                                        val normWa = if (waDigits.startsWith("0") && waDigits.length == 11) "234${waDigits.drop(1)}" else waDigits
                                        OutlinedButton(
                                            onClick = {
                                                val safeUrl = com.example.util.SafeGuards.buildSafeWhatsAppUrl(
                                                    waDigits,
                                                    "Hello ${deal.sellerBusinessName.orEmpty()}, I saw your Flash Deal \"${deal.title}\" on SiteSabi."
                                                )
                                                if (safeUrl != null) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("WhatsApp", maxLines = 1)
                                        }
                                    }
                                    if (callNum.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                val safeTel = com.example.util.SafeGuards.buildSafeTelUri(callNum)
                                                if (safeTel != null) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Call", maxLines = 1)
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

@Composable
fun BulkCsvPriceImportDialog(
    session: UserSession,
    onDismiss: () -> Unit,
    onImported: (String) -> Unit
) {
    val repo = remember { PlanEntitlementRepository() }
    val scope = rememberCoroutineScope()
    var csvText by remember {
        mutableStateOf(
            "name,category,brand_or_spec,sku_code,unit_label,price_ngn,stock_quantity,is_available,is_negotiable\n"
        )
    }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val previewCount = remember(csvText) { SiteSabiPlanEntitlements.parseBulkPriceCsv(csvText).size }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null) },
        title = { Text("Bulk CSV Price Import") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Paste up to 200 rows. Format: name,category,brand_or_spec,sku_code,unit_label,price_ngn,stock_quantity,is_available,is_negotiable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it; errorMsg = null },
                    label = { Text("CSV Rows") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_csv_input")
                )
                Text(
                    text = "$previewCount valid row(s) detected",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    busy = true
                    errorMsg = null
                    scope.launch {
                        repo.bulkImportSellerCsv(session, csvText)
                            .onSuccess { res ->
                                onImported("Imported ${res.importedCount}, updated ${res.updatedCount} (${res.priceChangesLogged} price alerts triggered).")
                                onDismiss()
                            }
                            .onFailure { err -> errorMsg = err.message ?: "Bulk import failed." }
                        busy = false
                    }
                },
                enabled = !busy && previewCount > 0,
                modifier = Modifier.heightIn(min = 48.dp).testTag("bulk_csv_submit_btn")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Import Prices")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        }
    )
}

@Composable
fun SellerFlashDealsDialog(
    session: UserSession,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    val repo = remember { PlanEntitlementRepository() }
    val scope = rememberCoroutineScope()
    var deals by remember { mutableStateOf<List<FlashDealDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ALL_SELLER_PRODUCT_CATEGORIES.firstOrNull() ?: "Cement & Aggregates") }
    var origPriceText by remember { mutableStateOf("") }
    var promoPriceText by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("bag") }
    var durationDaysText by remember { mutableStateOf("7") }
    var imageUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            loading = true
            repo.listMyFlashDeals(session)
                .onSuccess { deals = it; errorMsg = null }
                .onFailure { errorMsg = it.message }
            loading = false
        }
    }

    LaunchedEffect(session.userId) { refresh() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shop Flash Deals") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Post limited-time cement, rod, or paint promos pinned to the marketplace.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Deal Headline *") },
                    placeholder = { Text("e.g. Dangote Cement Weekend Promo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("flash_deal_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = origPriceText,
                        onValueChange = { origPriceText = it },
                        label = { Text("Normal ₦") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = promoPriceText,
                        onValueChange = { promoPriceText = it },
                        label = { Text("Promo ₦ *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("flash_deal_promo_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it },
                        label = { Text("Days (1–90)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Promo Details") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                val mediaLockReason = remember(session) {
                    SiteSabiPlanEntitlements.mediaUploadLockReason(
                        role = session.role,
                        planTier = session.planTier,
                        subscriptionStartEpoch = session.subscriptionStartEpoch,
                        subscriptionEndEpoch = session.subscriptionEndEpoch,
                        nowEpoch = System.currentTimeMillis()
                    )
                }
                R2ImageField(
                    label = "Promo Photo (optional)",
                    currentUrl = imageUrl,
                    folder = "flash-deals",
                    session = session,
                    lockedReason = mediaLockReason,
                    onUrlChange = { imageUrl = it },
                    testTagPrefix = "flash_deal_photo",
                    previewHeight = 84.dp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active immediately", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                Button(
                    onClick = {
                        saving = true
                        scope.launch {
                            repo.upsertFlashDeal(
                                session = session,
                                title = title,
                                category = category,
                                originalPriceNgn = origPriceText.toDoubleOrNull() ?: 0.0,
                                promoPriceNgn = promoPriceText.toDoubleOrNull() ?: 0.0,
                                unitLabel = unitLabel,
                                description = description,
                                imageUrl = imageUrl,
                                durationDays = durationDaysText.toIntOrNull() ?: 7,
                                isActive = isActive
                            ).onSuccess {
                                title = ""
                                origPriceText = ""
                                promoPriceText = ""
                                description = ""
                                imageUrl = ""
                                refresh()
                                onChanged()
                            }.onFailure { errorMsg = it.message }
                            saving = false
                        }
                    },
                    enabled = !saving && title.isNotBlank() && (promoPriceText.toDoubleOrNull() ?: 0.0) > 0.0,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("flash_deal_publish_btn")
                ) {
                    Text(if (saving) "Publishing..." else "Publish Flash Deal")
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Your Flash Deals (${deals.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    deals.forEach { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${formatNaira(d.promoPriceNgn)} / ${d.unitLabel.orEmpty()} ${if (d.isActive) "• Active" else "• Paused"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        repo.deleteFlashDeal(session, d.dealUid).onSuccess {
                                            refresh()
                                            onChanged()
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete flash deal", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun PriceAlertsDialog(
    session: UserSession,
    onDismiss: () -> Unit
) {
    val repo = remember { PlanEntitlementRepository() }
    val scope = rememberCoroutineScope()
    var alerts by remember { mutableStateOf<List<PriceAlertDto>>(emptyList()) }
    var events by remember { mutableStateOf<List<PriceChangeEventDto>>(emptyList()) }
    var keyword by remember { mutableStateOf("") }
    var stateFilter by remember { mutableStateOf(session.state) }
    var maxPriceText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            busy = true
            repo.listMyPriceAlerts(session).onSuccess { alerts = it }.onFailure { errorMsg = it.message }
            repo.listMatchingPriceChanges(session).onSuccess { events = it }.onFailure { if (errorMsg == null) errorMsg = it.message }
            busy = false
        }
    }

    LaunchedEffect(session.userId) { load() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
        title = { Text("Price-Change Alerts (Pro)") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Material Keyword *") },
                    placeholder = { Text("e.g. Cement, 12mm Rod, Emulsion") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("price_alert_keyword_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stateFilter,
                        onValueChange = { stateFilter = it },
                        label = { Text("State (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = { maxPriceText = it },
                        label = { Text("Max ₦ (opt)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            repo.upsertPriceAlert(
                                session = session,
                                keyword = keyword,
                                state = stateFilter,
                                targetMaxPriceNgn = maxPriceText.toDoubleOrNull()
                            ).onSuccess {
                                keyword = ""
                                maxPriceText = ""
                                errorMsg = null
                                load()
                            }.onFailure { errorMsg = it.message }
                            busy = false
                        }
                    },
                    enabled = !busy && keyword.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("price_alert_add_btn")
                ) {
                    Text("Add Price Alert")
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                HorizontalDivider()
                Text("Saved Alerts (${alerts.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                alerts.forEach { al ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(al.materialKeyword.orEmpty().ifBlank { al.category.orEmpty() }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                buildString {
                                    if (!al.state.isNullOrBlank()) append(al.state)
                                    if (al.targetMaxPriceNgn != null) {
                                        if (isNotEmpty()) append(" • ")
                                        append("≤ ${formatNaira(al.targetMaxPriceNgn)}")
                                    }
                                }.ifBlank { "Any state / price" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    repo.deletePriceAlert(session, al.alertUid).onSuccess { load() }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete alert", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                if (events.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Recent Matching Changes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    events.take(8).forEach { ev ->
                        val dropped = ev.newPriceNgn < ev.oldPriceNgn
                        Text(
                            text = "${ev.productName}: ${formatNaira(ev.oldPriceNgn)} → ${formatNaira(ev.newPriceNgn)} (${ev.sellerBusinessName.orEmpty()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (dropped) Color(0xFF047857) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
