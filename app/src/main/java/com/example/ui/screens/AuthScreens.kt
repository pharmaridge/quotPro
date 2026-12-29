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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LimitPeriodType
import com.example.data.local.RememberedAccountHint
import com.example.data.local.SubscriptionBlockReason
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.UserSession
import com.example.domain.model.parseCoordinatePair
import com.example.ui.components.LocationCoordinatePickerSection
import com.example.ui.components.NigeriaLocationSelector
import com.example.ui.components.OfflineStorageBanner
import com.example.ui.components.OwnerPaymentAndRatesCard
import com.example.ui.components.PasswordOutlinedTextField
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldDeep
import com.example.ui.viewmodel.AuthUiState
import com.example.util.Formatters

@Composable
fun AuthGateScreen(
    uiState: AuthUiState,
    onLogin: (String, String) -> Unit,
    onBootstrapAdmin: (
        email: String,
        password: String,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        contactNumbers: String,
        contactEmail: String,
        state: String,
        lga: String,
        marketOrPlaza: String,
        latitude: Double?,
        longitude: Double?
    ) -> Unit,
    onClearMessages: () -> Unit,
    onDismissForcedLogout: () -> Unit = {},
    onRecheckSetup: () -> Unit = {},
    onRemoveRememberedAccount: (String) -> Unit = {},
    onBackToHome: (() -> Unit)? = null
) {
    if (onBackToHome != null && !uiState.needsFirstRunSetup && !uiState.isCheckingSetup) {
        BackHandler(onBack = onBackToHome)
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // First-run App Owner (Admin) fields
    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("Quote Ridge") }
    var businessPhone by remember { mutableStateOf("") }
    var businessAddress by remember { mutableStateOf("") }
    var contactNumbers by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var lga by remember { mutableStateOf("") }
    var marketOrPlaza by remember { mutableStateOf("") }
    var latitudeText by remember { mutableStateOf("") }
    var longitudeText by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (onBackToHome != null && !uiState.needsFirstRunSetup && !uiState.isCheckingSetup) {
                    TextButton(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_back_to_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Market Place"
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Market Place")
                    }
                }
                // Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_artisan_hero),
                        contentDescription = "Quote Ridge engineering and artisan blueprints",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        EmeraldDeep.copy(alpha = 0.25f),
                                        EmeraldDeep.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_badge_1797081889124),
                            contentDescription = "Quote Ridge brand logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column {
                            Surface(
                                color = BrassGold,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "OFFLINE-FIRST QUOTATIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF1E1400),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Quote Ridge",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "25 Building & Pre-Construction Verticals: Architecture • Site Engineering • Land Survey & Soil Test • Excavation & Concrete • Blockwork • Iron Bending • Roofing & Formwork • Plastering • Painting • Cabinetry • Glass & Cubicles • Tiling • P.O.P. • Aluminum • Welding • Electrical • Plumbing • Borehole • Solar • AC/HVAC • Interlock • Landscaping • CCTV • Smart Access • Scaffolding",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                OfflineStorageBanner(isSupabaseConfigured = uiState.isSupabaseConfigured)

                if (uiState.isSupabaseSchemaMissing) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Supabase RPC functions not found yet",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = "Run supabase/schema.sql in your Supabase SQL Editor to install bootstrap_first_admin and login_user and reload the schema cache, then tap Recheck.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            OutlinedButton(
                                onClick = onRecheckSetup,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("recheck_supabase_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recheck Connection")
                            }
                        }
                    }
                }

                if (uiState.forcedLogoutMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forced_logout_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Devices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = uiState.forcedLogoutMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissForcedLogout,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dismiss_forced_logout_btn")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss sign-out notice")
                            }
                        }
                    }
                }

                if (uiState.errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearMessages) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss error")
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (uiState.isCheckingSetup && uiState.errorMessage == null && !uiState.isSupabaseSchemaMissing) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                                    .testTag("checking_setup_indicator"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Checking account setup...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (uiState.needsFirstRunSetup) {
                            Text(
                                text = "Create App Owner (Admin)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "This Admin account belongs to the owner of Quote Ridge. It creates Artisan, Engineer & Seller accounts and sets their subscription limits. Each subscriber gets their own business/shop profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("App Owner Full Name *") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_full_name")
                            )
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it },
                                label = { Text("Platform / Owner Organization") },
                                leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_business_name")
                            )
                            OutlinedTextField(
                                value = businessPhone,
                                onValueChange = { businessPhone = it },
                                label = { Text("Owner Support Phone (Optional)") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_phone")
                            )
                            OutlinedTextField(
                                value = businessAddress,
                                onValueChange = { businessAddress = it },
                                label = { Text("Owner Office Address (Optional)") },
                                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_address")
                            )
                            OutlinedTextField(
                                value = contactNumbers,
                                onValueChange = { contactNumbers = it },
                                label = { Text("Extra Contact Numbers (Optional)") },
                                leadingIcon = { Icon(Icons.Default.Call, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_contact_numbers")
                            )
                            OutlinedTextField(
                                value = contactEmail,
                                onValueChange = { contactEmail = it },
                                label = { Text("Public Support Email (Optional)") },
                                leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_contact_email")
                            )
                            NigeriaLocationSelector(
                                state = state,
                                lga = lga,
                                marketOrPlaza = marketOrPlaza,
                                onStateChange = { state = it },
                                onLgaChange = { lga = it },
                                onMarketOrPlazaChange = { marketOrPlaza = it },
                                title = "Owner Location (Optional)",
                                showMarketSuggestions = false
                            )
                            LocationCoordinatePickerSection(
                                latitudeText = latitudeText,
                                longitudeText = longitudeText,
                                onCoordinatesChanged = { lat, lng ->
                                    latitudeText = lat
                                    longitudeText = lng
                                },
                                onClearCoordinates = {
                                    latitudeText = ""
                                    longitudeText = ""
                                },
                                stateHint = state,
                                labelHint = businessName.ifBlank { "Owner Office" },
                                title = "Office GPS Coordinates & Map Pin (Optional)"
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Owner Admin Email *") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_email")
                            )
                            PasswordOutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Password (min 6 chars) *",
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                fieldTestTag = "setup_password",
                                toggleTestTag = "toggle_setup_password_visibility",
                                visibilityResetKey = uiState.needsFirstRunSetup,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val parsedCoords = parseCoordinatePair(latitudeText, longitudeText)
                            val coordsInvalid = parsedCoords == null

                            Button(
                                onClick = {
                                    onBootstrapAdmin(
                                        email,
                                        password,
                                        fullName,
                                        businessName,
                                        businessPhone,
                                        businessAddress,
                                        contactNumbers,
                                        contactEmail,
                                        state,
                                        lga,
                                        marketOrPlaza,
                                        parsedCoords?.first,
                                        parsedCoords?.second
                                    )
                                },
                                enabled = !uiState.isLoading && !coordsInvalid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("setup_submit_button")
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Create Owner Admin Account")
                                }
                            }
                        } else {
                            Text(
                                text = "Sign In to Quote Ridge",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Log in with the credentials set up by the Quote Ridge Admin. Once signed in, you can also sign back in offline on this phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (uiState.rememberedAccounts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Saved for Offline Sign-In (tap to fill email)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(uiState.rememberedAccounts, key = { it.userId }) { hint ->
                                            val isSelected = email.trim().equals(hint.email, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                ),
                                                modifier = Modifier
                                                    .widthIn(min = 170.dp, max = 240.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        email = hint.email
                                                        password = ""
                                                    }
                                                    .testTag("remembered_account_chip_${hint.userId}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = hint.fullName.ifBlank { hint.email },
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = hint.businessName.ifBlank { hint.email },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        StatusPill(
                                                            text = hint.roleDisplayLabel(),
                                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onRemoveRememberedAccount(hint.userId) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("remove_remembered_${hint.userId}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Forget saved account",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email Address") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email")
                            )
                            PasswordOutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = "Password",
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                fieldTestTag = "login_password",
                                toggleTestTag = "toggle_login_password_visibility",
                                visibilityResetKey = uiState.needsFirstRunSetup,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { onLogin(email, password) },
                                enabled = !uiState.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_submit_button")
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Sign In")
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
fun SubscriptionExpiredScreen(
    session: UserSession,
    nowEpoch: Long = System.currentTimeMillis(),
    clockTampered: Boolean = false,
    pendingOfflineSyncCount: Int = 0,
    paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    isLoading: Boolean,
    errorMessage: String? = null,
    successMessage: String? = null,
    onRefresh: () -> Unit,
    onRefreshPaymentSettings: () -> Unit = onRefresh,
    onClearMessages: () -> Unit = {},
    onLogout: () -> Unit
) {
    val reason = session.blockReason(nowEpoch, clockTampered)
    val (headline, explanation, heroIcon) = when (reason) {
        SubscriptionBlockReason.SUSPENDED -> Triple(
            "Account Suspended",
            "Your account access has been paused by the Quote Ridge Administrator. Contact the Admin to restore access, then tap Refresh Status.",
            Icons.Default.PauseCircle
        )
        SubscriptionBlockReason.CLOCK_TAMPERED -> Triple(
            "Device Clock Mismatch",
            "Your phone's date or time was moved backwards behind your last verified server time. Turn on Automatic date & time in Android Settings, then tap Refresh Subscription Status.",
            Icons.Default.Schedule
        )
        SubscriptionBlockReason.DAYS_EXPIRED -> Triple(
            "Subscription Days Expired",
            "Your subscription window ended on ${Formatters.formatDate(session.subscriptionEndEpoch)}. Ask the Quote Ridge Administrator to re-subscribe your account, then tap Refresh Status.",
            Icons.Default.EventBusy
        )
        SubscriptionBlockReason.QUOTA_REACHED -> Triple(
            "Quotation Limit Reached",
            "You have used ${session.effectiveQuotesUsed(nowEpoch)} of ${session.maxQuotes} quotation(s) allowed ${session.quoteLimitPeriod.displaySuffix(session.quoteLimitCustomDays)}. Ask the Quote Ridge Administrator to re-subscribe your account, then tap Refresh Status.",
            Icons.Default.Block
        )
        SubscriptionBlockReason.NONE -> Triple(
            "Subscription Verification Required",
            "Tap Refresh Subscription Status to verify your active plan.",
            Icons.Default.VerifiedUser
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = heroIcon,
                        contentDescription = headline,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${session.fullName} (${session.businessName})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Expiry Date: ${Formatters.formatDate(session.subscriptionEndEpoch)} (${session.daysRemaining(nowEpoch)} day(s) left)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reason == SubscriptionBlockReason.DAYS_EXPIRED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (session.maxQuotes < 0) {
                                    "Cycle Quotes: ${session.effectiveQuotesUsed(nowEpoch)} created (Unlimited ${session.quoteLimitPeriod.displaySuffix(session.quoteLimitCustomDays)})"
                                } else {
                                    "Cycle Quotes: ${session.effectiveQuotesUsed(nowEpoch)} / ${session.maxQuotes} ${session.quoteLimitPeriod.displaySuffix(session.quoteLimitCustomDays)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reason == SubscriptionBlockReason.QUOTA_REACHED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            if (session.quoteLimitPeriod != LimitPeriodType.ENTIRE_PLAN) {
                                val cycleBounds = session.activeLimitWindow(nowEpoch)
                                Text(
                                    text = "Cycle Window: ${Formatters.formatDate(cycleBounds.windowStartEpoch)} – ${Formatters.formatDate(cycleBounds.windowEndEpoch)} (resets ${Formatters.formatDate(cycleBounds.windowEndEpoch)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("expired_cycle_window_text")
                                )
                            }
                            if (pendingOfflineSyncCount > 0) {
                                Text(
                                    text = "$pendingOfflineSyncCount offline quote usage record(s) queued — tap Refresh Subscription Status when online to sync.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("expired_pending_sync_notice")
                                )
                            }
                        }
                    }

                    val feedback = errorMessage ?: successMessage
                    if (feedback != null) {
                        val isErr = errorMessage != null
                        Surface(
                            color = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = feedback,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onClearMessages,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("refresh_subscription_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Refresh Subscription Status")
                        }
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("expired_logout_button")
                    ) {
                        Text("Sign Out")
                    }
                }
            }

            OwnerPaymentAndRatesCard(
                config = paymentConfig,
                session = session,
                nowEpoch = nowEpoch,
                defaultExpandedCalculator = true,
                onRefreshSettings = onRefreshPaymentSettings
            )
            }
        }
    }
}
