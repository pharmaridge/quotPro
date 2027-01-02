// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AdvertPackageEntity
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.data.repository.SiteSabiGrowthRepository
import com.example.ui.components.AmbientGlassBackdrop
import com.example.ui.components.GlassSurface
import com.example.util.Formatters
import com.example.util.WhatsAppFlowHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvertSubscriptionsScreen(
    repository: SiteSabiGrowthRepository,
    paymentConfig: SubscriptionPaymentConfig,
    session: UserSession?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packages by repository.observeAdvertPackages()
        .collectAsState(initial = SiteSabiGrowthRepository.defaultAdvertPackages())
    val isAdmin = session?.isAdmin == true
    val waNumber = paymentConfig.ownerWhatsAppNumber.ifBlank { WhatsAppFlowHelper.OFFICIAL_WHATSAPP_NUMBER }

    var selectedTake by remember { mutableStateOf("ALL") }
    var targetState by remember { mutableStateOf("") }
    var targetLga by remember { mutableStateOf("") }
    var targetMarket by remember { mutableStateOf("") }
    var targetVertical by remember { mutableStateOf("ALL") }
    var editingPkg by remember { mutableStateOf<AdvertPackageEntity?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isAdmin) {
        repository.syncAdvertPackages(includeInactive = isAdmin)
    }

    val takes = listOf(
        "ALL" to "All Takes",
        "UNREGISTERED" to "Guests",
        "CLIENT" to "Clients / Market",
        "ARTISAN" to "Artisans & Eng.",
        "SELLER" to "Shop Owners"
    )

    val filtered = remember(packages, selectedTake, isAdmin) {
        packages.filter { pkg ->
            (isAdmin || pkg.isActive) && (selectedTake == "ALL" || pkg.targetAudience == selectedTake || pkg.targetAudience == "ALL")
        }.sortedWith(compareBy({ it.sortOrder }, { it.priceNgn }))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Advert Subscriptions", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("adverts_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = {
                                editingPkg = AdvertPackageEntity(
                                    packageUid = "adpkg-${System.currentTimeMillis()}",
                                    packageName = "",
                                    adTier = "TARGETED_LOCAL",
                                    targetAudience = "CLIENT",
                                    scopeType = "STATE",
                                    targetVertical = "ALL",
                                    priceNgn = 20000.0,
                                    durationDays = 30
                                )
                            },
                            modifier = Modifier.padding(end = 8.dp).heightIn(min = 48.dp).testTag("adverts_admin_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Take")
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientGlassBackdrop()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    statusMsg?.let { msg ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(msg, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Targeting configurator passed directly into the WhatsApp booking message
                    GlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Target Your Campaign Scope", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "Pick who should see your Cloudinary-hosted banner, by State, LGA, Market/Plaza, and Trade Vertical. Your selections auto-fill your WhatsApp booking message.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                takes.forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedTake == key,
                                        onClick = { selectedTake = key },
                                        label = { Text(label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(targetState, { targetState = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(targetLga, { targetLga = it }, label = { Text("LGA") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(targetMarket, { targetMarket = it }, label = { Text("Market / Plaza") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(targetVertical, { targetVertical = it }, label = { Text("Vertical (or ALL)") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    filtered.forEach { pkg ->
                        val benefits = remember(pkg.benefitsText) {
                            pkg.benefitsText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                        }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("advert_pkg_card_${pkg.packageUid}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pkg.packageName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                        Text(pkg.scopeType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Text(
                                    "${Formatters.formatNaira(pkg.priceNgn)} / ${pkg.durationDays} days • ${pkg.maxSlots} slot(s)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "Audience: ${pkg.targetAudience}",
                                        "Tier: ${pkg.adTier}",
                                        "Vertical: ${pkg.targetVertical}"
                                    ).forEach { labelText ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                                        ) {
                                            Text(
                                                text = labelText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                benefits.forEach { b ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Text(b, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            WhatsAppFlowHelper.openWhatsApp(
                                                context,
                                                waNumber,
                                                WhatsAppFlowHelper.advertPackageMessage(
                                                    advertiserName = session?.fullName.orEmpty(),
                                                    businessName = session?.businessName.orEmpty(),
                                                    advertiserPhone = session?.businessPhone.orEmpty(),
                                                    packageName = pkg.packageName,
                                                    adTier = pkg.adTier,
                                                    targetAudience = pkg.targetAudience,
                                                    scopeType = pkg.scopeType,
                                                    targetState = targetState.trim(),
                                                    targetLga = targetLga.trim(),
                                                    targetMarketOrPlace = targetMarket.trim(),
                                                    targetVertical = targetVertical.trim().ifBlank { pkg.targetVertical },
                                                    priceNgn = pkg.priceNgn,
                                                    durationDays = pkg.durationDays,
                                                    maxSlots = pkg.maxSlots
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("book_advert_wa_${pkg.packageUid}")
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Book on WhatsApp")
                                    }
                                    if (isAdmin && session != null) {
                                        IconButton(onClick = { editingPkg = pkg }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit advert package")
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                repository.adminDeleteAdvertPackage(session, pkg.packageUid)
                                                    .onSuccess { statusMsg = "Deleted package ${pkg.packageName}." }
                                                    .onFailure { statusMsg = it.message }
                                            }
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete advert package", tint = MaterialTheme.colorScheme.error)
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

    editingPkg?.let { initial ->
        if (isAdmin && session != null) {
            AdvertPackageEditorDialog(
                initial = initial,
                onDismiss = { editingPkg = null },
                onSave = { updated ->
                    scope.launch {
                        repository.adminSaveAdvertPackage(session, updated)
                            .onSuccess {
                                statusMsg = "Saved advert package: ${updated.packageName}."
                                editingPkg = null
                            }
                            .onFailure { statusMsg = it.message ?: "Failed to save package." }
                    }
                }
            )
        }
    }
}

@Composable
private fun AdvertPackageEditorDialog(
    initial: AdvertPackageEntity,
    onDismiss: () -> Unit,
    onSave: (AdvertPackageEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.packageName) }
    var desc by remember { mutableStateOf(initial.description) }
    var adTier by remember { mutableStateOf(initial.adTier) }
    var audience by remember { mutableStateOf(initial.targetAudience) }
    var scopeType by remember { mutableStateOf(initial.scopeType) }
    var vertical by remember { mutableStateOf(initial.targetVertical) }
    var price by remember { mutableStateOf(initial.priceNgn.toLong().toString()) }
    var days by remember { mutableStateOf(initial.durationDays.toString()) }
    var slots by remember { mutableStateOf(initial.maxSlots.toString()) }
    var benefits by remember { mutableStateOf(initial.benefitsText) }
    var isActive by remember { mutableStateOf(initial.isActive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admin: Configure Advert Package") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Package Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(adTier, { adTier = it.uppercase() }, label = { Text("Tier (VERTICAL_GUEST/TARGETED_LOCAL/ALL_USERS)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(audience, { audience = it.uppercase() }, label = { Text("Audience (ALL/UNREGISTERED/CLIENT/ARTISAN/SELLER)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(scopeType, { scopeType = it.uppercase() }, label = { Text("Scope (MARKET/LGA/STATE/NATIONAL)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(vertical, { vertical = it.uppercase() }, label = { Text("Vertical") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(price, { price = it }, label = { Text("Price (₦)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(days, { days = it }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(slots, { slots = it }, label = { Text("Slots") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(benefits, { benefits = it }, label = { Text("Benefits (one per line)") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Package Active / Visible")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                packageName = name.trim(),
                                description = desc.trim(),
                                adTier = adTier.ifBlank { "ALL_USERS" },
                                targetAudience = audience.ifBlank { "ALL" },
                                scopeType = scopeType.ifBlank { "STATE" },
                                targetVertical = vertical.ifBlank { "ALL" },
                                priceNgn = price.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                durationDays = days.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                                maxSlots = slots.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                benefitsText = benefits.trim(),
                                isActive = isActive
                            )
                        )
                    }
                }
            ) { Text("Save Package") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
