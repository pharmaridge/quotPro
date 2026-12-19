// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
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
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.LimitPeriodType
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.pdf.PdfStylePreset
import com.example.ui.components.OfflineStorageBanner
import com.example.ui.components.OwnerPaymentAndRatesCard
import com.example.ui.components.PasswordOutlinedTextField
import com.example.ui.components.PdfStyleSelectorStrip
import com.example.ui.components.StatusPill
import com.example.ui.components.TradeAccentColor
import com.example.util.Formatters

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
    onUpdateBranding: (fullName: String, businessName: String, businessPhone: String, businessAddress: String) -> Unit,
    onChangePassword: (currentPassword: String, newPassword: String) -> Unit = { _, _ -> },
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var profileTab by remember { mutableIntStateOf(0) }
    var showBrandingDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(session.businessName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(session.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = session.roleDisplayLabel(),
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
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
                                text = "You are signed in as the Quote Ridge App Owner. You create Artisan and Engineer accounts and set their subscription expiry dates and quote limits. Artisans and Engineers use their own business branding on printed PDFs.",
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
                                    text = "Personal PDF Business Branding",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { showBrandingDialog = true },
                                    modifier = Modifier.testTag("edit_branding_btn")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Branding")
                                }
                            }
                            Text(
                                text = "Every quotation PDF generated for your clients stamps \"${session.businessName}\" and \"Prepared by: ${session.fullName}\" on all pages, with \"Powered by Quote Ridge\" in the footer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (session.businessPhone.isNotBlank()) {
                                Text("Phone: ${session.businessPhone}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (session.businessAddress.isNotBlank()) {
                                Text("Address: ${session.businessAddress}", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(4.dp))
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
                        painter = painterResource(id = R.drawable.ic_launcher_badge_1797081889124),
                        contentDescription = "Quote Ridge logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            text = "Quote Ridge",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} • Powered by Quote Ridge",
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
            onSave = { name, biz, phone, addr ->
                onUpdateBranding(name, biz, phone, addr)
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
    onSave: (String, String, String, String) -> Unit
) {
    var fullName by remember(session.userId) { mutableStateOf(session.fullName) }
    var businessName by remember(session.userId) { mutableStateOf(session.businessName) }
    var businessPhone by remember(session.userId) { mutableStateOf(session.businessPhone) }
    var businessAddress by remember(session.userId) { mutableStateOf(session.businessAddress) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Your PDF Branding") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Only your personal business details appear on client PDFs (never the app owner's details).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (validationError != null) {
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text("Your Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branding_full_name")
                )
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it; validationError = null },
                    label = { Text("Your Business Name (PDF Header) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_branding_business_name")
                )
                OutlinedTextField(
                    value = businessPhone,
                    onValueChange = { businessPhone = it },
                    label = { Text("Business Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = businessAddress,
                    onValueChange = { businessAddress = it },
                    label = { Text("Workshop / Office Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank() || businessName.isBlank()) {
                        validationError = "Full Name and Personal Business Name are required."
                    } else {
                        onSave(fullName, businessName, businessPhone, businessAddress)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_branding_btn")
            ) {
                Text("Save Branding")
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
