// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.repository.AdvertDraft
import com.example.data.repository.AdvertPlacement
import com.example.data.repository.isAdvertActiveNow
import com.example.data.repository.validateAdvertDraft
import com.example.ui.components.CloudinaryImageField
import com.example.ui.components.RemoteThumbnail
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminAdvertsSection(
    adverts: List<AdvertSubscriptionEntity>,
    busy: Boolean,
    onRefresh: () -> Unit,
    onSave: (AdvertDraft, () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingDraft by remember { mutableStateOf<AdvertDraft?>(null) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }
    val ngn = remember { NumberFormat.getNumberInstance(Locale.US) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Advert Subscriptions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${adverts.count { isAdvertActiveNow(it, "ALL") }} live • ${adverts.size} total",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onRefresh,
                    enabled = !busy,
                    modifier = Modifier.testTag("admin_adverts_refresh_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh adverts")
                }
                Button(
                    onClick = { editingDraft = AdvertDraft() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_adverts_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Ad")
                }
            }
        }

        if (adverts.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No advert subscriptions yet",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Create sponsored banner adverts for the Home, Service Place, Materials Place, or Tool Market screens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            adverts.forEach { advert ->
                val isLive = isAdvertActiveNow(advert, "ALL")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_advert_card_${advert.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RemoteThumbnail(
                            imageUrl = advert.bannerImageUrl,
                            contentDescription = advert.title,
                            size = 56.dp,
                            widthPx = 320
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = advert.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    color = if (isLive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (isLive) "LIVE" else if (!advert.isActive) "PAUSED" else "SCHEDULED/EXP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${AdvertPlacement.fromWire(advert.placement).label} • ₦${ngn.format(advert.priceNgn)} • P${advert.priority}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${dateFmt.format(Date(advert.startEpoch))} – ${dateFmt.format(Date(advert.endEpoch))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = {
                                    editingDraft = AdvertDraft(
                                        id = advert.id,
                                        advertiserUserId = advert.advertiserUserId,
                                        advertiserBusinessName = advert.advertiserBusinessName,
                                        title = advert.title,
                                        subtitle = advert.subtitle,
                                        bannerImageUrl = advert.bannerImageUrl,
                                        targetUrl = advert.targetUrl,
                                        contactPhone = advert.contactPhone,
                                        placement = advert.placement,
                                        priceNgn = advert.priceNgn,
                                        startEpoch = advert.startEpoch,
                                        endEpoch = advert.endEpoch,
                                        priority = advert.priority,
                                        isActive = advert.isActive,
                                        notes = advert.notes
                                    )
                                },
                                modifier = Modifier.testTag("admin_advert_edit_${advert.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit advert")
                            }
                            IconButton(
                                onClick = { deleteConfirmId = advert.id },
                                modifier = Modifier.testTag("admin_advert_delete_${advert.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete advert",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingDraft?.let { initial ->
        AdvertEditorDialog(
            initial = initial,
            busy = busy,
            onDismiss = { editingDraft = null },
            onSave = { draft ->
                onSave(draft) { editingDraft = null }
            }
        )
    }

    deleteConfirmId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Delete Advert?") },
            text = { Text("This sponsored banner will be removed from mobile and web placements.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(id)
                        deleteConfirmId = null
                    },
                    modifier = Modifier.testTag("admin_advert_confirm_delete_btn")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdvertEditorDialog(
    initial: AdvertDraft,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (AdvertDraft) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var businessName by remember { mutableStateOf(initial.advertiserBusinessName) }
    var bannerUrl by remember { mutableStateOf(initial.bannerImageUrl) }
    var targetUrl by remember { mutableStateOf(initial.targetUrl) }
    var contactPhone by remember { mutableStateOf(initial.contactPhone) }
    var placement by remember { mutableStateOf(initial.placement) }
    var priceText by remember { mutableStateOf(if (initial.priceNgn > 0.0) initial.priceNgn.toInt().toString() else "") }
    var priorityText by remember { mutableStateOf(initial.priority.toString()) }
    var durationDaysText by remember {
        val days = ((initial.endEpoch - initial.startEpoch) / 86_400_000L).coerceAtLeast(1L)
        mutableStateOf(days.toString())
    }
    var isActive by remember { mutableStateOf(initial.isActive) }
    var notes by remember { mutableStateOf(initial.notes) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Create Advert Subscription" else "Edit Advert Subscription") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Headline / Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("advert_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Promo Subtitle") },
                    modifier = Modifier.fillMaxWidth().testTag("advert_subtitle_input")
                )
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Advertiser Business Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("advert_business_input")
                )
                CloudinaryImageField(
                    label = "Advert Banner Image",
                    currentUrl = bannerUrl,
                    folder = "buildahia/adverts",
                    onUrlChange = { bannerUrl = it; validationError = null },
                    testTagPrefix = "advert_banner"
                )
                Text("Placement", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdvertPlacement.entries) { p ->
                        FilterChip(
                            selected = placement.equals(p.wireValue, ignoreCase = true),
                            onClick = { placement = p.wireValue },
                            label = { Text(p.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("advert_placement_${p.wireValue.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Fee (₦)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("advert_price_input")
                    )
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it },
                        label = { Text("Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f).testTag("advert_days_input")
                    )
                    OutlinedTextField(
                        value = priorityText,
                        onValueChange = { priorityText = it },
                        label = { Text("Priority") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.7f).testTag("advert_priority_input")
                    )
                }
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Contact Phone (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("advert_phone_input")
                )
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it; validationError = null },
                    label = { Text("Target Link URL (optional)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("advert_target_url_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active / Live", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("advert_active_switch")
                    )
                }
                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = {
                    val start = if (initial.id.isBlank()) System.currentTimeMillis() else initial.startEpoch
                    val days = (durationDaysText.toLongOrNull() ?: 30L).coerceIn(1L, 730L)
                    val draft = initial.copy(
                        title = title,
                        subtitle = subtitle,
                        advertiserBusinessName = businessName,
                        bannerImageUrl = bannerUrl,
                        targetUrl = targetUrl,
                        contactPhone = contactPhone,
                        placement = placement,
                        priceNgn = priceText.toDoubleOrNull() ?: 0.0,
                        startEpoch = start,
                        endEpoch = start + days * 86_400_000L,
                        priority = priorityText.toIntOrNull() ?: 0,
                        isActive = isActive,
                        notes = notes
                    )
                    val err = validateAdvertDraft(draft)
                    if (err != null) {
                        validationError = err
                    } else {
                        onSave(draft)
                    }
                },
                modifier = Modifier.testTag("advert_save_btn")
            ) {
                Text(if (busy) "Saving..." else "Save Advert")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
