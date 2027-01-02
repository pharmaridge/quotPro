// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ToolListingEntity
import com.example.data.local.UserSession
import com.example.data.repository.TOOL_LISTING_CATEGORIES
import com.example.data.repository.ToolCondition
import com.example.data.repository.ToolLeasePeriod
import com.example.data.repository.ToolListingDraft
import com.example.data.repository.ToolListingType
import com.example.data.repository.validateToolListingDraft
import com.example.ui.components.R2ImageField
import com.example.ui.components.NigeriaLocationSelector

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToolListingEditorDialog(
    session: UserSession,
    existing: ToolListingEntity?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ToolListingDraft) -> Unit
) {
    var toolName by remember(existing?.listingUid) { mutableStateOf(existing?.toolName.orEmpty()) }
    var category by remember(existing?.listingUid) { mutableStateOf(existing?.category ?: TOOL_LISTING_CATEGORIES.first()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var listingType by remember(existing?.listingUid) { mutableStateOf(existing?.listingType ?: ToolListingType.LEASE.wireValue) }
    var condition by remember(existing?.listingUid) { mutableStateOf(existing?.toolCondition ?: ToolCondition.GOOD.wireValue) }
    var leaseRateText by remember(existing?.listingUid) {
        mutableStateOf(existing?.leaseRateNgn?.takeIf { it > 0.0 }?.toInt()?.toString().orEmpty())
    }
    var leasePeriod by remember(existing?.listingUid) { mutableStateOf(existing?.leasePeriod ?: ToolLeasePeriod.DAY.wireValue) }
    var salePriceText by remember(existing?.listingUid) {
        mutableStateOf(existing?.salePriceNgn?.takeIf { it > 0.0 }?.toInt()?.toString().orEmpty())
    }
    var depositText by remember(existing?.listingUid) {
        mutableStateOf(existing?.depositNgn?.takeIf { it > 0.0 }?.toInt()?.toString().orEmpty())
    }
    var qtyText by remember(existing?.listingUid) { mutableStateOf((existing?.quantityAvailable ?: 1).toString()) }
    var isAvailable by remember(existing?.listingUid) { mutableStateOf(existing?.isAvailable ?: true) }
    var isNegotiable by remember(existing?.listingUid) { mutableStateOf(existing?.isNegotiable ?: false) }
    var description by remember(existing?.listingUid) { mutableStateOf(existing?.description.orEmpty()) }
    var locationState by remember(existing?.listingUid) { mutableStateOf(existing?.locationState?.ifBlank { session.state } ?: session.state) }
    var locationLga by remember(existing?.listingUid) { mutableStateOf(existing?.locationLga?.ifBlank { session.lga } ?: session.lga) }
    var locationArea by remember(existing?.listingUid) { mutableStateOf(existing?.locationArea?.ifBlank { session.marketOrPlaza } ?: session.marketOrPlaza) }
    var contactPhone by remember(existing?.listingUid) { mutableStateOf(existing?.contactPhone?.ifBlank { session.businessPhone } ?: session.businessPhone) }
    var imageUrl by remember(existing?.listingUid) { mutableStateOf(existing?.imageUrl.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val showsLease = listingType == ToolListingType.LEASE.wireValue || listingType == ToolListingType.LEASE_OR_SALE.wireValue
    val showsSale = listingType == ToolListingType.SALE.wireValue || listingType == ToolListingType.LEASE_OR_SALE.wireValue

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "List Tool for Lease or Sale" else "Edit Tool Listing",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Offer unused site tools & equipment directly to fellow Artisans and Site Engineers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = toolName,
                    onValueChange = { toolName = it; validationError = null },
                    label = { Text("Tool / Equipment Name *") },
                    placeholder = { Text("e.g. Bosch Rotary Hammer, 5kVA Generator, Scaffold Set") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tool_form_name")
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("tool_form_category"),
                        singleLine = true
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        TOOL_LISTING_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Text("Listing Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolListingType.entries.forEach { type ->
                        FilterChip(
                            selected = listingType == type.wireValue,
                            onClick = { listingType = type.wireValue; validationError = null },
                            label = { Text(type.label) },
                            modifier = Modifier.testTag("tool_type_${type.wireValue.lowercase()}")
                        )
                    }
                }

                Text("Condition", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond.wireValue,
                            onClick = { condition = cond.wireValue },
                            label = { Text(cond.label) },
                            modifier = Modifier.testTag("tool_cond_${cond.wireValue.lowercase()}")
                        )
                    }
                }

                if (showsLease) {
                    OutlinedTextField(
                        value = leaseRateText,
                        onValueChange = { leaseRateText = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                        label = { Text("Lease Rate (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tool_form_lease_rate")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolLeasePeriod.entries.forEach { p ->
                            FilterChip(
                                selected = leasePeriod == p.wireValue,
                                onClick = { leasePeriod = p.wireValue },
                                label = { Text("per ${p.shortLabel}") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = depositText,
                        onValueChange = { depositText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Refundable Security Deposit (₦, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tool_form_deposit")
                    )
                }

                if (showsSale) {
                    OutlinedTextField(
                        value = salePriceText,
                        onValueChange = { salePriceText = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                        label = { Text("Sale Price (₦) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tool_form_sale_price")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("tool_form_qty")
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Contact Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f).testTag("tool_form_phone")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available now", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isAvailable,
                        onCheckedChange = { isAvailable = it },
                        modifier = Modifier.testTag("tool_form_available")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Price negotiable", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isNegotiable,
                        onCheckedChange = { isNegotiable = it },
                        modifier = Modifier.testTag("tool_form_negotiable")
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes / Terms (optional)") },
                    placeholder = { Text("Accessories included, pickup hours, ID required, etc.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("tool_form_description")
                )

                val toolUploadLockReason = remember(
                    session.role,
                    session.planTier,
                    session.subscriptionStartEpoch,
                    session.subscriptionEndEpoch
                ) {
                    com.example.domain.model.SiteSabiPlanEntitlements.mediaUploadLockReason(
                        role = session.role,
                        planTier = session.planTier,
                        subscriptionStartEpoch = session.subscriptionStartEpoch,
                        subscriptionEndEpoch = session.subscriptionEndEpoch,
                        nowEpoch = System.currentTimeMillis()
                    )
                }
                R2ImageField(
                    label = "Tool Photo (optional)",
                    currentUrl = imageUrl,
                    folder = "tools",
                    session = session,
                    onUrlChange = { imageUrl = it; validationError = null },
                    testTagPrefix = "tool_photo",
                    previewHeight = 100.dp,
                    lockedReason = toolUploadLockReason
                )

                NigeriaLocationSelector(
                    state = locationState,
                    lga = locationLga,
                    marketOrPlaza = locationArea,
                    onStateChange = { locationState = it },
                    onLgaChange = { locationLga = it },
                    onMarketOrPlazaChange = { locationArea = it },
                    title = "Pickup Location (State • LGA • Area)",
                    showMarketSuggestions = false
                )

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val draft = ToolListingDraft(
                                id = existing?.id ?: 0L,
                                listingUid = existing?.listingUid.orEmpty(),
                                toolName = toolName,
                                category = category,
                                listingType = listingType,
                                toolCondition = condition,
                                leaseRateNgn = leaseRateText.toDoubleOrNull() ?: 0.0,
                                leasePeriod = leasePeriod,
                                salePriceNgn = salePriceText.toDoubleOrNull() ?: 0.0,
                                depositNgn = depositText.toDoubleOrNull() ?: 0.0,
                                quantityAvailable = qtyText.toIntOrNull() ?: 1,
                                isAvailable = isAvailable,
                                isNegotiable = isNegotiable,
                                description = description,
                                locationState = locationState,
                                locationLga = locationLga,
                                locationArea = locationArea,
                                contactPhone = contactPhone,
                                imageUrl = imageUrl.trim(),
                                createdAt = existing?.createdAt ?: 0L
                            )
                            val err = validateToolListingDraft(draft)
                            if (err != null) {
                                validationError = err
                            } else {
                                onSave(draft)
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tool_form_save")
                    ) {
                        Text(if (isSaving) "Saving…" else if (existing == null) "Publish Tool" else "Save Changes")
                    }
                }
            }
        }
    }
}
