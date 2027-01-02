// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.LimitPeriodType
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.domain.model.parseCoordinatePair
import com.example.pdf.PdfStylePreset
import com.example.ui.components.R2ImageField
import com.example.ui.components.LocationCoordinatePickerSection
import com.example.ui.components.LocationPinSummaryCard
import com.example.ui.components.NigeriaLocationSelector
import com.example.ui.components.OfflineStorageBanner
import com.example.ui.components.OwnerPaymentAndRatesCard
import com.example.ui.components.PasswordOutlinedTextField
import com.example.ui.components.PdfStyleSelectorStrip
import com.example.ui.components.PlanTierBadge
import com.example.ui.components.ProductCategoryMultiSelector
import com.example.ui.components.RemoteThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.util.Formatters

data class ProfileBrandingPayload(
    val fullName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val attendantName: String = "",
    val contactNumbers: String = "",
    val contactEmail: String = "",
    val shopNumber: String = "",
    val state: String = "",
    val lga: String = "",
    val marketOrPlaza: String = "",
    val productCategories: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val clearLocationCoordinates: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    session: UserSession,
    nowEpoch: Long = System.currentTimeMillis(),
    themeMode: AppThemeMode,
    pdfStylePreset: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE,
    quoteCount: Int,
    isSupabaseConfigured: Boolean,
    pendingOfflineSyncCount: Int = 0,
    paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    isSyncing: Boolean,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onChangePdfStylePreset: (PdfStylePreset) -> Unit = {},
    onSyncProfile: () -> Unit,
    onRefreshPaymentSettings: () -> Unit = onSyncProfile,
    onOpenAdminOwnerSettings: (() -> Unit)? = null,
    onUpdateBranding: (ProfileBrandingPayload) -> Unit,
    onUpdateLogo: (String) -> Unit = {},
    onUpdateWhatsappNumber: (String) -> Unit = {},
    onChangePassword: (currentPassword: String, newPassword: String) -> Unit = { _, _ -> },
    onLogout: () -> Unit,
    growthRepository: com.example.data.repository.SiteSabiGrowthRepository? = null,
    onOpenPlans: () -> Unit = {},
    onOpenAdverts: () -> Unit = {},
    onOpenAboutUs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var profileTab by remember { mutableIntStateOf(0) }
    var showBrandingDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var logoUrlDraft by remember(session.logoUrl) { mutableStateOf(session.logoUrl) }
    var whatsappDraft by remember(session.whatsappNumber) { mutableStateOf(session.whatsappNumber) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrimaryTabRow(selectedTabIndex = profileTab) {
                    Tab(
                        selected = profileTab == 0,
                        onClick = { profileTab = 0 },
                        text = {
                            Text(
                                text = "Account & Brand",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (profileTab == 0) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_tab_account")
                    )
                    Tab(
                        selected = profileTab == 1,
                        onClick = { profileTab = 1 },
                        text = {
                            Text(
                                text = "Plan & Theme",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (profileTab == 1) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_tab_plan")
                    )
                }
            }

            if (profileTab == 0) {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (session.logoUrl.isNotBlank()) {
                                RemoteThumbnail(
                                    imageUrl = session.logoUrl,
                                    contentDescription = "${session.businessName} logo",
                                    size = 52.dp,
                                    circular = false
                                )
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (session.isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Business,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(session.businessName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(session.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(
                                    text = session.roleDisplayLabel(),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                PlanTierBadge(planTier = session.planTier, role = session.role, showFree = !session.isAdmin)
                            }
                        }

                        if (!session.isAdmin) {
                            val nowMs = System.currentTimeMillis()
                            val planLabel = com.example.domain.model.SiteSabiPlanEntitlements.planDisplayLabel(session.role, session.planTier)
                            val trialDays = com.example.domain.model.SiteSabiPlanEntitlements.trialDaysRemaining(
                                session.role, session.planTier, session.subscriptionStartEpoch, nowMs
                            )
                            Text(
                                text = if (trialDays > 0) {
                                    "Plan: $planLabel • $trialDays day(s) left in Pro trial"
                                } else {
                                    "Plan: $planLabel"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider()

                        if (session.isAdmin) {
                            Text(
                                text = "App Owner Administration",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "You are signed in as the SiteSabi App Owner. You create Artisan and Engineer accounts and set their subscription expiry dates and quote limits. Artisans and Engineers use their own business branding on printed PDFs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (session.isSeller) "Shop Profile & Public Directory" else "Personal PDF Business Branding",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { showBrandingDialog = true },
                                    modifier = Modifier.testTag("edit_branding_btn")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (session.isSeller) "Edit Shop" else "Edit Branding")
                                }
                            }
                            Text(
                                text = if (session.isSeller) {
                                    "Clients browsing the directory see \"${session.businessName}\", your shop number, attendant, contact details, location, and live product listings."
                                } else {
                                    "Every quotation PDF generated for your clients stamps \"${session.businessName}\" and \"Prepared by: ${session.fullName}\" on all pages, with \"Powered by SiteSabi\" in the footer."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val effectiveNow = nowEpoch
                            val canEditDp = remember(
                                session.role,
                                session.planTier,
                                session.subscriptionStartEpoch,
                                session.subscriptionEndEpoch,
                                effectiveNow
                            ) {
                                com.example.domain.model.SiteSabiPlanEntitlements.canEditDisplayPicture(
                                    role = session.role,
                                    planTier = session.planTier,
                                    subscriptionStartEpoch = session.subscriptionStartEpoch,
                                    subscriptionEndEpoch = session.subscriptionEndEpoch,
                                    nowEpoch = effectiveNow
                                )
                            }
                            val shouldBlurSamples = remember(
                                session.role,
                                session.planTier,
                                session.subscriptionStartEpoch,
                                session.subscriptionEndEpoch,
                                effectiveNow
                            ) {
                                com.example.domain.model.SiteSabiPlanEntitlements.shouldBlurPortfolioImages(
                                    role = session.role,
                                    planTier = session.planTier,
                                    subscriptionStartEpoch = session.subscriptionStartEpoch,
                                    subscriptionEndEpoch = session.subscriptionEndEpoch,
                                    nowEpoch = effectiveNow
                                )
                            }
                            val effTier = com.example.domain.model.SiteSabiPlanEntitlements.effectivePlanTier(
                                role = session.role,
                                planTier = session.planTier,
                                subscriptionStartEpoch = session.subscriptionStartEpoch,
                                subscriptionEndEpoch = session.subscriptionEndEpoch,
                                nowEpoch = effectiveNow
                            )
                            val sampleSlots = com.example.domain.model.SiteSabiPlanEntitlements.defaultSampleImageSlots(session.role, effTier)
                            val logoUploadLockReason = remember(
                                session.role,
                                session.planTier,
                                session.subscriptionStartEpoch,
                                session.subscriptionEndEpoch,
                                effectiveNow
                            ) {
                                com.example.domain.model.SiteSabiPlanEntitlements.mediaUploadLockReason(
                                    role = session.role,
                                    planTier = session.planTier,
                                    subscriptionStartEpoch = session.subscriptionStartEpoch,
                                    subscriptionEndEpoch = session.subscriptionEndEpoch,
                                    nowEpoch = effectiveNow
                                )
                            }
                            if (canEditDp) {
                                R2ImageField(
                                    label = "Display Picture / Business Logo",
                                    currentUrl = logoUrlDraft,
                                    folder = "logos",
                                    session = session,
                                    onUrlChange = { logoUrlDraft = it },
                                    testTagPrefix = "profile_logo",
                                    previewHeight = 92.dp,
                                    lockedReason = logoUploadLockReason
                                )
                                if (logoUrlDraft.trim() != session.logoUrl.trim()) {
                                    Button(
                                        onClick = { onUpdateLogo(logoUrlDraft.trim()) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("profile_save_logo_btn")
                                    ) {
                                        Text("Save Display Picture")
                                    }
                                }
                            } else {
                                // Freemium Rule: Display Picture stays visible & crisp, WITHOUT the Edit DP button!
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth().testTag("freemium_dp_notice")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Display Picture (Freemium — View Only)",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Your Display Picture remains visible on your profile, but editing is locked on Freemium. Upgrade on WhatsApp to edit your DP & unblur work samples.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = onOpenPlans,
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("freemium_upgrade_dp_btn")
                                        ) {
                                            Text("Plans")
                                        }
                                    }
                                }
                            }

                            if (growthRepository != null) {
                                val mySamples by growthRepository.observeSamplesForOwner(session.userId)
                                    .collectAsState(initial = emptyList())
                                val sampleScope = rememberCoroutineScope()
                                LaunchedEffect(session.userId) {
                                    growthRepository.syncMySamples(session)
                                }
                                com.example.ui.components.PortfolioSamplesManagerSection(
                                    session = session,
                                    samples = mySamples,
                                    canUploadSamples = canEditDp && sampleSlots > 0,
                                    shouldBlur = shouldBlurSamples,
                                    sampleSlots = sampleSlots,
                                    onAddSample = { title, url, caption ->
                                        sampleScope.launch {
                                            growthRepository.addPortfolioSample(session, title, url, "WORK_SAMPLE", caption)
                                        }
                                    },
                                    onDeleteSample = { uid ->
                                        sampleScope.launch {
                                            growthRepository.deletePortfolioSample(session, uid)
                                        }
                                    },
                                    onOpenPlans = onOpenPlans
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenPlans,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_open_plans_btn")
                                ) { Text("Plans", maxLines = 1) }
                                OutlinedButton(
                                    onClick = onOpenAdverts,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_open_adverts_btn")
                                ) { Text("Ads", maxLines = 1) }
                                OutlinedButton(
                                    onClick = onOpenAboutUs,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_open_about_btn")
                                ) { Text("About", maxLines = 1) }
                            }
                            if (session.isSeller && session.attendantName.isNotBlank()) {
                                Text("Attendant / Contact Person: ${session.attendantName}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (session.isSeller && session.shopNumber.isNotBlank()) {
                                Text("Shop / Suite Number: ${session.shopNumber}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            if (session.businessPhone.isNotBlank()) {
                                Text("Phone: ${session.businessPhone}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (session.whatsappNumber.isNotBlank()) {
                                Text("WhatsApp: ${session.whatsappNumber}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            if (session.contactNumbers.isNotBlank()) {
                                Text("Extra Contact Numbers: ${session.contactNumbers}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedTextField(
                                value = whatsappDraft,
                                onValueChange = { whatsappDraft = it },
                                label = { Text("Direct WhatsApp Number") },
                                placeholder = { Text("e.g. 08012345678 or +234...") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_whatsapp_input")
                            )
                            if (whatsappDraft.trim() != session.whatsappNumber.trim()) {
                                Button(
                                    onClick = { onUpdateWhatsappNumber(whatsappDraft.trim()) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_save_whatsapp_btn")
                                ) {
                                    Text("Save WhatsApp Number")
                                }
                            }
                            if (session.contactEmail.isNotBlank()) {
                                Text("Public Email: ${session.contactEmail}", style = MaterialTheme.typography.bodySmall)
                            }
                            val locSummary = session.locationSummary()
                            if (locSummary.isNotBlank()) {
                                Text(
                                    text = "Directory Location: $locSummary",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (session.businessAddress.isNotBlank()) {
                                Text("Address: ${session.businessAddress}", style = MaterialTheme.typography.bodySmall)
                            }
                            LocationPinSummaryCard(
                                latitude = session.latitude,
                                longitude = session.longitude,
                                label = session.businessName.ifBlank { session.fullName },
                                locationUpdatedAtEpoch = session.locationUpdatedAtEpoch,
                                emptyHint = "No GPS map pin saved yet — tap Edit to pin your location."
                            )
                            Spacer(Modifier.height(4.dp))
                            if (session.isSeller) {
                                Text(
                                    text = "Product Categories Sold",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val categories = session.productCategoryList()
                                    if (categories.isEmpty()) {
                                        StatusPill(
                                            text = "No categories selected yet",
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        categories.forEach { cat ->
                                            StatusPill(
                                                text = cat,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Assigned Business Verticals",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    session.enabledTrades().forEach { trade ->
                                        val accent = TradeAccentColor(trade)
                                        StatusPill(
                                            text = trade.shortTitle,
                                            containerColor = accent.copy(alpha = 0.14f),
                                            contentColor = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Subscription & Build Info", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        if (session.isAdmin) {
                            Text("App Owner Plan: Unlimited Administration", style = MaterialTheme.typography.bodyMedium)
                        } else if (session.isSeller) {
                            Text(
                                text = "Subscription Period: ${Formatters.formatDate(session.subscriptionStartEpoch)} – ${Formatters.formatDate(session.subscriptionEndEpoch)} (${session.daysRemaining(nowEpoch)} day(s) left)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Shop Listing Plan: Unlimited Products (No Quote Cap)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            val devLimit = if (session.maxDevices < 0) "Unlimited" else "${session.maxDevices}"
                            Text(
                                text = "Devices: ${session.activeDevicesCount} / $devLimit active",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Subscription Period: ${Formatters.formatDate(session.subscriptionStartEpoch)} – ${Formatters.formatDate(session.subscriptionEndEpoch)} (${session.daysRemaining(nowEpoch)} day(s) left)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val usedInWindow = session.effectiveQuotesUsed(nowEpoch)
                            val periodSuffix = session.quoteLimitPeriod.displaySuffix(session.quoteLimitCustomDays)
                            val quotaLine = if (session.maxQuotes < 0) {
                                "Cycle Quote Usage: $usedInWindow created (Unlimited $periodSuffix) • Saved on Device: $quoteCount"
                            } else {
                                "Cycle Quote Usage: $usedInWindow / ${session.maxQuotes} $periodSuffix • Saved on Device: $quoteCount"
                            }
                            Text(
                                text = quotaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (session.quoteLimitPeriod != LimitPeriodType.ENTIRE_PLAN) {
                                val cycleBounds = session.activeLimitWindow(nowEpoch)
                                Text(
                                    text = "Cycle Window: ${Formatters.formatDate(cycleBounds.windowStartEpoch)} – ${Formatters.formatDate(cycleBounds.windowEndEpoch)} (resets ${Formatters.formatDate(cycleBounds.windowEndEpoch)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("profile_cycle_window_text")
                                )
                            }
                            val devLimit = if (session.maxDevices < 0) "Unlimited" else "${session.maxDevices}"
                            Text(
                                text = "Devices: ${session.activeDevicesCount} / $devLimit active",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Auth Source: ${session.authSource}  •  Build: ${BuildConfig.BUILD_ENV} v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = onSyncProfile,
                            enabled = !isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sync_profile_btn")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Subscription Status")
                        }

                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            enabled = !isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_change_password_btn")
                        ) {
                            Icon(Icons.Default.LockReset, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Change My Sign-In Password")
                        }
                    }
                }

                // Appearance / Theme Switcher Card (9 curated themes)
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("App Appearance & Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Active: ${themeMode.label}. Choose System, Light, Dark, or any signature studio palette below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(AppThemeMode.entries, key = { it.name }) { mode ->
                                val selected = themeMode == mode
                                val swatchPrimary = Color(mode.primaryHex)
                                val swatchBg = Color(mode.bgHex)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .width(114.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onChangeThemeMode(mode) }
                                        .testTag("theme_mode_${mode.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchPrimary)
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = when (mode.isDark) {
                                                        null -> "Auto"
                                                        true -> "Dark"
                                                        false -> "Light"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = mode.shortLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Default Final PDF Format / Style Card (7 distinct styles)
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Default PDF Format Style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "${pdfStylePreset.label}: ${pdfStylePreset.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PdfStyleSelectorStrip(
                            selectedStyle = pdfStylePreset,
                            onSelectStyle = onChangePdfStylePreset
                        )
                    }
                }

                OwnerPaymentAndRatesCard(
                    config = paymentConfig,
                    session = session,
                    nowEpoch = nowEpoch,
                    defaultExpandedCalculator = false,
                    onRefreshSettings = onRefreshPaymentSettings,
                    onEditOwnerSettings = if (session.isAdmin) onOpenAdminOwnerSettings else null
                )
            }

            OfflineStorageBanner(
                isSupabaseConfigured = isSupabaseConfigured,
                pendingOfflineSyncCount = pendingOfflineSyncCount,
                onSyncNow = if (pendingOfflineSyncCount > 0) onSyncProfile else null
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sitesabi_logo),
                        contentDescription = "SiteSabi logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            text = "SiteSabi",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} • Powered by SiteSabi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_logout_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showBrandingDialog && !session.isAdmin) {
        EditBrandingDialog(
            session = session,
            onDismiss = { showBrandingDialog = false },
            onSave = { payload ->
                onUpdateBranding(payload)
                showBrandingDialog = false
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangeMyPasswordDialog(
            onDismiss = { showChangePasswordDialog = false },
            onConfirmChange = { currentPw, newPw ->
                onChangePassword(currentPw, newPw)
                showChangePasswordDialog = false
            }
        )
    }
}

@Composable
private fun ChangeMyPasswordDialog(
    onDismiss: () -> Unit,
    onConfirmChange: (currentPassword: String, newPassword: String) -> Unit
) {
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Sign-In Password") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Updating your password automatically signs out any other devices using this account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                PasswordOutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it; errorMsg = null },
                    label = "Current Password *",
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    fieldTestTag = "self_current_password",
                    toggleTestTag = "toggle_self_current_password_visibility",
                    modifier = Modifier.fillMaxWidth()
                )
                PasswordOutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it; errorMsg = null },
                    label = "New Password (min 6 chars) *",
                    leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null) },
                    fieldTestTag = "self_new_password",
                    toggleTestTag = "toggle_self_new_password_visibility",
                    modifier = Modifier.fillMaxWidth()
                )
                PasswordOutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it; errorMsg = null },
                    label = "Confirm New Password *",
                    leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null) },
                    fieldTestTag = "self_confirm_password",
                    toggleTestTag = "toggle_self_confirm_password_visibility",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        currentPw.isBlank() -> errorMsg = "Enter your current password."
                        newPw.length < 6 -> errorMsg = "New password must be at least 6 characters."
                        newPw != confirmPw -> errorMsg = "New passwords do not match."
                        else -> onConfirmChange(currentPw, newPw)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_self_password_btn")
            ) {
                Text("Update Password")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditBrandingDialog(
    session: UserSession,
    onDismiss: () -> Unit,
    onSave: (ProfileBrandingPayload) -> Unit
) {
    var fullName by remember(session.userId) { mutableStateOf(session.fullName) }
    var businessName by remember(session.userId) { mutableStateOf(session.businessName) }
    var businessPhone by remember(session.userId) { mutableStateOf(session.businessPhone) }
    var businessAddress by remember(session.userId) { mutableStateOf(session.businessAddress) }
    var attendantName by remember(session.userId) { mutableStateOf(session.attendantName) }
    var contactNumbers by remember(session.userId) { mutableStateOf(session.contactNumbers) }
    var contactEmail by remember(session.userId) { mutableStateOf(session.contactEmail) }
    var shopNumber by remember(session.userId) { mutableStateOf(session.shopNumber) }
    var state by remember(session.userId) { mutableStateOf(session.state) }
    var lga by remember(session.userId) { mutableStateOf(session.lga) }
    var marketOrPlaza by remember(session.userId) { mutableStateOf(session.marketOrPlaza) }
    var productCategories by remember(session.userId) { mutableStateOf(session.productCategories) }
    var latitudeText by remember(session.userId) {
        mutableStateOf(session.latitude?.let { String.format(java.util.Locale.US, "%.6f", it) }.orEmpty())
    }
    var longitudeText by remember(session.userId) {
        mutableStateOf(session.longitude?.let { String.format(java.util.Locale.US, "%.6f", it) }.orEmpty())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (session.isSeller) "Edit Shop Profile & Directory" else "Edit Your PDF Branding & Location") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (session.isSeller) {
                        "Keep your shop number, attendant name, location, contact details, and categories accurate so clients can find you."
                    } else {
                        "Only your personal business details appear on client PDFs and the public directory."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text(if (session.isSeller) "Seller / Owner Name *" else "Your Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branding_full_name")
                )
                if (session.isSeller) {
                    OutlinedTextField(
                        value = attendantName,
                        onValueChange = { attendantName = it },
                        label = { Text("Sales Attendant / Representative") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_branding_attendant_name")
                    )
                }
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it; validationError = null },
                    label = { Text(if (session.isSeller) "Business / Shop Name *" else "Your Business Name (PDF Header) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branding_business_name")
                )
                if (session.isSeller) {
                    OutlinedTextField(
                        value = shopNumber,
                        onValueChange = { shopNumber = it },
                        label = { Text("Shop / Suite Number (Letters & Digits)") },
                        placeholder = { Text("e.g. B12, Plaza A-04, Shop 19B") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_branding_shop_number")
                    )
                }
                OutlinedTextField(
                    value = businessPhone,
                    onValueChange = { businessPhone = it },
                    label = { Text("Primary Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactNumbers,
                    onValueChange = { contactNumbers = it },
                    label = { Text("Extra Contact / WhatsApp Numbers") },
                    placeholder = { Text("e.g. 0801..., 0802...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branding_contact_numbers")
                )
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Public Contact Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branding_contact_email")
                )
                OutlinedTextField(
                    value = businessAddress,
                    onValueChange = { businessAddress = it },
                    label = { Text(if (session.isSeller) "Business Shop Address" else "Workshop / Office Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                NigeriaLocationSelector(
                    state = state,
                    lga = lga,
                    marketOrPlaza = marketOrPlaza,
                    onStateChange = { state = it },
                    onLgaChange = { lga = it },
                    onMarketOrPlazaChange = { marketOrPlaza = it }
                )
                LocationCoordinatePickerSection(
                    latitudeText = latitudeText,
                    longitudeText = longitudeText,
                    onCoordinatesChanged = { lat, lng ->
                        latitudeText = lat
                        longitudeText = lng
                        validationError = null
                    },
                    onClearCoordinates = {
                        latitudeText = ""
                        longitudeText = ""
                        validationError = null
                    },
                    stateHint = state,
                    labelHint = businessName.ifBlank { session.fullName },
                    locationUpdatedAtEpoch = session.locationUpdatedAtEpoch
                )
                if (session.isSeller) {
                    ProductCategoryMultiSelector(
                        selectedCsv = productCategories,
                        onSelectedCsvChange = { productCategories = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedCoords = parseCoordinatePair(latitudeText, longitudeText)
                    when {
                        fullName.isBlank() || businessName.isBlank() -> {
                            validationError = "Full Name and Business / Shop Name are required."
                        }
                        parsedCoords == null -> {
                            validationError = "Enter valid Latitude and Longitude, or clear both fields."
                        }
                        else -> {
                            val clearCoords = session.hasLocationCoordinates() &&
                                parsedCoords.first == null &&
                                parsedCoords.second == null
                            onSave(
                                ProfileBrandingPayload(
                                    fullName = fullName.trim(),
                                    businessName = businessName.trim(),
                                    businessPhone = businessPhone.trim(),
                                    businessAddress = businessAddress.trim(),
                                    attendantName = attendantName.trim(),
                                    contactNumbers = contactNumbers.trim(),
                                    contactEmail = contactEmail.trim(),
                                    shopNumber = shopNumber.trim(),
                                    state = state.trim(),
                                    lga = lga.trim(),
                                    marketOrPlaza = marketOrPlaza.trim(),
                                    productCategories = productCategories.trim(),
                                    latitude = parsedCoords.first,
                                    longitude = parsedCoords.second,
                                    clearLocationCoordinates = clearCoords
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_branding_btn")
            ) {
                Text(if (session.isSeller) "Save Shop Profile" else "Save Branding")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Cancel")
            }
        }
    )
}
