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
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.SubscriptionPlanEntity
import com.example.data.local.UserSession
import com.example.data.repository.SiteSabiGrowthRepository
import com.example.ui.components.AmbientGlassBackdrop
import com.example.ui.components.GlassSurface
import com.example.util.Formatters
import com.example.util.WhatsAppFlowHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionPlansScreen(
    repository: SiteSabiGrowthRepository,
    paymentConfig: SubscriptionPaymentConfig,
    session: UserSession?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPlans by repository.observePlans()
        .collectAsState(initial = SiteSabiGrowthRepository.defaultSubscriptionPlans())
    val isAdmin = session?.isAdmin == true
    val waNumber = paymentConfig.ownerWhatsAppNumber.ifBlank { WhatsAppFlowHelper.OFFICIAL_WHATSAPP_NUMBER }
    val callNumber = paymentConfig.ownerContactPhone.ifBlank { WhatsAppFlowHelper.OFFICIAL_CALL_NUMBER }

    var roleTab by remember(session?.role) {
        mutableIntStateOf(if (session?.isSeller == true) 1 else 0)
    }
    var editingPlan by remember { mutableStateOf<SubscriptionPlanEntity?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isAdmin) {
        repository.syncSubscriptionPlans(includeInactive = isAdmin)
    }

    val displayedPlans = remember(allPlans, roleTab, isAdmin) {
        val targetGroup = if (roleTab == 0) "ARTISAN_ENGINEER" else "SELLER"
        allPlans.filter {
            (isAdmin || it.isActive) && (it.roleGroup == targetGroup || it.roleGroup == "ALL")
        }.sortedWith(compareBy({ it.sortOrder }, { it.priceNgn }))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SiteSabi Plans & Pricing", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("plans_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = {
                                editingPlan = SubscriptionPlanEntity(
                                    planUid = "plan-${System.currentTimeMillis()}",
                                    roleGroup = if (roleTab == 0) "ARTISAN_ENGINEER" else "SELLER",
                                    planTier = "PAID",
                                    planName = "",
                                    priceNgn = 5000.0,
                                    durationDays = 30,
                                    canEditDp = true,
                                    sampleImageSlots = 10
                                )
                            },
                            modifier = Modifier.padding(end = 8.dp).heightIn(min = 48.dp).testTag("plans_admin_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Plan")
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

                    // 3-Step Receipt Confirmation Explainer
                    GlassSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "1-Month Free Trial → Auto Freemium • WhatsApp Activation",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "1. Tap any plan card below to open WhatsApp with your account details & chosen plan.\n" +
                                    "2. Admin acknowledges your request & confirms payment info right on WhatsApp.\n" +
                                    "3. Post your payment receipt in the chat — Admin confirms & activates your upgraded plan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(onClick = { WhatsAppFlowHelper.openDialer(context, callNumber) }, label = { Text("Call $callNumber") }, leadingIcon = { Icon(Icons.Default.Phone, null, Modifier.size(16.dp)) })
                                AssistChip(onClick = {
                                    WhatsAppFlowHelper.openWhatsApp(context, waNumber, "Hello SiteSabi Admin, I need help choosing a subscription plan.")
                                }, label = { Text("WA $waNumber") }, leadingIcon = { Icon(Icons.Default.Chat, null, Modifier.size(16.dp)) })
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = roleTab == 0,
                            onClick = { roleTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("plans_tab_artisans")
                        ) { Text("Artisans & Engineers") }
                        SegmentedButton(
                            selected = roleTab == 1,
                            onClick = { roleTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("plans_tab_sellers")
                        ) { Text("Material Shop Owners") }
                    }

                    displayedPlans.forEach { plan ->
                        val benefits = remember(plan.benefitsText) {
                            plan.benefitsText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
                        }
                        val isPremium = plan.planTier == "PREMIUM"
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isPremium) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                if (isPremium) 1.6.dp else 1.dp,
                                if (isPremium) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.planUid}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(plan.planName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Text(plan.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            plan.isTrialPlan -> MaterialTheme.colorScheme.tertiary
                                            isPremium -> MaterialTheme.colorScheme.primary
                                            plan.planTier == "PAID" -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                plan.isTrialPlan -> "30-DAY TRIAL"
                                                else -> plan.planTier
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (plan.planTier == "FREE" && !plan.isTrialPlan) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (plan.priceNgn <= 0.0) {
                                        if (plan.isTrialPlan) "Free for ${plan.durationDays} days" else "Forever Free"
                                    } else {
                                        "${Formatters.formatNaira(plan.priceNgn)} / ${plan.durationDays} days"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                // Capability pills
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CapabilityBadge(if (plan.maxQuotes < 0) "Unlimited Quotes" else "${plan.maxQuotes} Quotes/mo")
                                    CapabilityBadge("${plan.maxDevices} Device(s)")
                                    CapabilityBadge(if (plan.canEditDp) "Edit DP Unlocked" else "DP Visible (No Edit)")
                                    CapabilityBadge(if (plan.sampleImageSlots > 0) "${plan.sampleImageSlots} Sample Slots" else "Samples Blurred")
                                    if (plan.canBulkCsv) CapabilityBadge("Bulk CSV")
                                    if (plan.canFlashDeals) CapabilityBadge("Flash Deals")
                                    if (plan.canListTools) CapabilityBadge("Tool Leasing")
                                }

                                benefits.forEach { b ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                        Text(b, style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            WhatsAppFlowHelper.openWhatsApp(
                                                context,
                                                waNumber,
                                                WhatsAppFlowHelper.subscriptionPlanMessage(
                                                    userName = session?.fullName.orEmpty(),
                                                    businessName = session?.businessName.orEmpty(),
                                                    userRole = session?.role ?: if (roleTab == 0) "ARTISAN" else "SELLER",
                                                    userPhone = session?.businessPhone.orEmpty(),
                                                    userId = session?.userId.orEmpty(),
                                                    planName = plan.planName,
                                                    planTier = plan.planTier,
                                                    priceNgn = plan.priceNgn,
                                                    durationDays = plan.durationDays,
                                                    benefits = benefits
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("subscribe_wa_${plan.planUid}")
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (plan.priceNgn <= 0.0) "Activate via WhatsApp" else "Pay & Confirm on WhatsApp")
                                    }
                                    if (isAdmin) {
                                        IconButton(onClick = { editingPlan = plan }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit plan")
                                        }
                                        IconButton(onClick = {
                                            scope.launch {
                                                repository.adminDeletePlan(session!!, plan.planUid)
                                                    .onSuccess { statusMsg = "Deleted plan ${plan.planName}." }
                                                    .onFailure { statusMsg = it.message }
                                            }
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete plan", tint = MaterialTheme.colorScheme.error)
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

    editingPlan?.let { initial ->
        if (isAdmin && session != null) {
            PlanEditorDialog(
                initial = initial,
                onDismiss = { editingPlan = null },
                onSave = { updated ->
                    scope.launch {
                        repository.adminSavePlan(session, updated)
                            .onSuccess {
                                statusMsg = "Saved plan: ${updated.planName}."
                                editingPlan = null
                            }
                            .onFailure { statusMsg = it.message ?: "Failed to save plan." }
                    }
                }
            )
        }
    }
}

@Composable
private fun CapabilityBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

@Composable
private fun PlanEditorDialog(
    initial: SubscriptionPlanEntity,
    onDismiss: () -> Unit,
    onSave: (SubscriptionPlanEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial.planName) }
    var tagline by remember { mutableStateOf(initial.tagline) }
    var roleGroup by remember { mutableStateOf(initial.roleGroup) }
    var planTier by remember { mutableStateOf(initial.planTier) }
    var price by remember { mutableStateOf(initial.priceNgn.toLong().toString()) }
    var duration by remember { mutableStateOf(initial.durationDays.toString()) }
    var maxQuotes by remember { mutableStateOf(initial.maxQuotes.toString()) }
    var maxDevices by remember { mutableStateOf(initial.maxDevices.toString()) }
    var sampleSlots by remember { mutableStateOf(initial.sampleImageSlots.toString()) }
    var canEditDp by remember { mutableStateOf(initial.canEditDp) }
    var canBulkCsv by remember { mutableStateOf(initial.canBulkCsv) }
    var canFlashDeals by remember { mutableStateOf(initial.canFlashDeals) }
    var canPriceAlerts by remember { mutableStateOf(initial.canPriceAlerts) }
    var canListTools by remember { mutableStateOf(initial.canListTools) }
    var verifiedBadge by remember { mutableStateOf(initial.verifiedBadge) }
    var customPdfLogo by remember { mutableStateOf(initial.customPdfLogo) }
    var isActive by remember { mutableStateOf(initial.isActive) }
    var benefits by remember { mutableStateOf(initial.benefitsText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admin: Configure Subscription Plan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Plan Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(tagline, { tagline = it }, label = { Text("Card Tagline") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(roleGroup, { roleGroup = it.uppercase() }, label = { Text("Group (ARTISAN_ENGINEER / SELLER)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(planTier, { planTier = it.uppercase() }, label = { Text("Tier (FREE/PAID/PREMIUM)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(price, { price = it }, label = { Text("Price (₦)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(duration, { duration = it }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(maxQuotes, { maxQuotes = it }, label = { Text("Max Quotes (-1=Unlim)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(maxDevices, { maxDevices = it }, label = { Text("Devices") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(sampleSlots, { sampleSlots = it }, label = { Text("Samples") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                ToggleRow("Allow Edit Display Picture (DP)", canEditDp) { canEditDp = it }
                ToggleRow("Verified Badge", verifiedBadge) { verifiedBadge = it }
                ToggleRow("Custom PDF Logo Export", customPdfLogo) { customPdfLogo = it }
                ToggleRow("Live Price Alerts", canPriceAlerts) { canPriceAlerts = it }
                ToggleRow("List Tools for Lease", canListTools) { canListTools = it }
                ToggleRow("Bulk CSV Price Import (Shops)", canBulkCsv) { canBulkCsv = it }
                ToggleRow("Post Flash Deals (Shops)", canFlashDeals) { canFlashDeals = it }
                ToggleRow("Plan Active / Visible", isActive) { isActive = it }
                OutlinedTextField(
                    benefits,
                    { benefits = it },
                    label = { Text("Card Benefits (one per line)") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initial.copy(
                                planName = name.trim(),
                                tagline = tagline.trim(),
                                roleGroup = roleGroup.ifBlank { "ARTISAN_ENGINEER" },
                                planTier = planTier.ifBlank { "PAID" },
                                priceNgn = price.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                durationDays = duration.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                                maxQuotes = maxQuotes.toIntOrNull() ?: -1,
                                maxDevices = maxDevices.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                sampleImageSlots = sampleSlots.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                canEditDp = canEditDp,
                                canBulkCsv = canBulkCsv,
                                canFlashDeals = canFlashDeals,
                                canPriceAlerts = canPriceAlerts,
                                canListTools = canListTools,
                                verifiedBadge = verifiedBadge,
                                customPdfLogo = customPdfLogo,
                                isActive = isActive,
                                benefitsText = benefits.trim()
                            )
                        )
                    }
                }
            ) { Text("Save Plan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
