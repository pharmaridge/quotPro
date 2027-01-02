// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
import com.example.data.local.UserSession
import com.example.domain.model.SiteSabiPlanEntitlements
import com.example.ui.components.CloudinaryAdvertImageField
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
    modifier: Modifier = Modifier,
    session: UserSession? = null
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
                    text = "${adverts.count { isAdvertActiveNow(it, "ALL") }} live • ${adverts.size} total • Cloudinary Free",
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
                        text = "Create tiered & targeted banner adverts (Cloudinary Free) for guests, specific verticals, states/LGAs, or all users.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            adverts.forEach { advert ->
                val isLive = isAdvertActiveNow(advert, "ALL")
                val tierLabel = SiteSabiPlanEntitlements.adTierLabel(advert.adTier)
                val targetSummary = buildList {
                    if (advert.targetAudience.isNotBlank() && !advert.targetAudience.equals("ALL", true)) add(advert.targetAudience)
                    if (advert.targetVertical.isNotBlank()) add(advert.targetVertical)
                    if (advert.targetState.isNotBlank()) add(advert.targetState)
                    if (advert.targetLga.isNotBlank()) add(advert.targetLga)
                    if (advert.targetPlace.isNotBlank()) add(advert.targetPlace)
                }.joinToString(" • ").ifBlank { "All users" }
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
                                text = "$tierLabel • ${AdvertPlacement.fromWire(advert.placement).label} • ₦${ngn.format(advert.priceNgn)} • P${advert.priority}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Target: $targetSummary",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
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
                                        contactWhatsapp = advert.contactWhatsapp,
                                        placement = advert.placement,
                                        adTier = advert.adTier,
                                        targetAudience = advert.targetAudience,
                                        targetVertical = advert.targetVertical,
                                        targetState = advert.targetState,
                                        targetLga = advert.targetLga,
                                        targetPlace = advert.targetPlace,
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
            session = session,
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

private val ADVERT_TIERS = listOf(
    "VERTICAL_GUEST" to "Guest Vertical",
    "TARGETED_LOCAL" to "Targeted Local",
    "ALL_USERS" to "All Users"
)

private val ADVERT_AUDIENCES = listOf(
    "ALL" to "All",
    "UNREGISTERED" to "Guests",
    "ARTISAN" to "Artisans",
    "SITE_ENGINEER" to "Engineers",
    "SELLER" to "Shop Owners",
    "CLIENT" to "Clients"
)

@Composable
private fun AdvertEditorDialog(
    initial: AdvertDraft,
    busy: Boolean,
    session: UserSession?,
    onDismiss: () -> Unit,
    onSave: (AdvertDraft) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var businessName by remember { mutableStateOf(initial.advertiserBusinessName) }
    var bannerUrl by remember { mutableStateOf(initial.bannerImageUrl) }
    var targetUrl by remember { mutableStateOf(initial.targetUrl) }
    var contactPhone by remember { mutableStateOf(initial.contactPhone) }
    var contactWhatsapp by remember { mutableStateOf(initial.contactWhatsapp) }
    var placement by remember { mutableStateOf(initial.placement) }
    var adTier by remember { mutableStateOf(initial.adTier.ifBlank { "ALL_USERS" }) }
    var targetAudience by remember { mutableStateOf(initial.targetAudience.ifBlank { "ALL" }) }
    var targetVertical by remember { mutableStateOf(initial.targetVertical) }
    var targetState by remember { mutableStateOf(initial.targetState) }
    var targetLga by remember { mutableStateOf(initial.targetLga) }
    var targetPlace by remember { mutableStateOf(initial.targetPlace) }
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
                CloudinaryAdvertImageField(
                    label = "Advert Banner Image (Cloudinary Free)",
                    currentUrl = bannerUrl,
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
                Text("Advert Tier", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ADVERT_TIERS) { (wire, label) ->
                        FilterChip(
                            selected = adTier.equals(wire, ignoreCase = true),
                            onClick = {
                                adTier = wire
                                if (wire == "VERTICAL_GUEST" && targetAudience == "ALL") {
                                    targetAudience = "UNREGISTERED"
                                } else if (wire == "ALL_USERS") {
                                    targetAudience = "ALL"
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("advert_tier_${wire.lowercase()}")
                        )
                    }
                }
                Text("Target Audience", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ADVERT_AUDIENCES) { (wire, label) ->
                        FilterChip(
                            selected = targetAudience.equals(wire, ignoreCase = true),
                            onClick = { targetAudience = wire },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("advert_audience_${wire.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = targetVertical,
                    onValueChange = { targetVertical = it },
                    label = { Text("Target Vertical (blank = all verticals)") },
                    placeholder = { Text("e.g. MASONRY, PLUMBING, CEMENT") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("advert_target_vertical_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = targetState,
                        onValueChange = { targetState = it },
                        label = { Text("Target State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("advert_target_state_input")
                    )
                    OutlinedTextField(
                        value = targetLga,
                        onValueChange = { targetLga = it },
                        label = { Text("Target LGA") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("advert_target_lga_input")
                    )
                }
                OutlinedTextField(
                    value = targetPlace,
                    onValueChange = { targetPlace = it },
                    label = { Text("Target Market / Plaza / Place (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("advert_target_place_input")
                )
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
                    label = { Text("Call Phone Number (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("advert_phone_input")
                )
                OutlinedTextField(
                    value = contactWhatsapp,
                    onValueChange = { contactWhatsapp = it },
                    label = { Text("WhatsApp Number (defaults to call phone)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("advert_whatsapp_input")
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
                        contactWhatsapp = contactWhatsapp.ifBlank { contactPhone },
                        placement = placement,
                        adTier = adTier,
                        targetAudience = targetAudience,
                        targetVertical = targetVertical.trim(),
                        targetState = targetState.trim(),
                        targetLga = targetLga.trim(),
                        targetPlace = targetPlace.trim(),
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
