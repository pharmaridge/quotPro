// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.LimitPeriodType
import com.example.data.local.SubscriptionPaymentConfig
import com.example.data.local.computeLimitWindowBounds
import com.example.data.repository.ManagedUserAccount
import com.example.data.repository.calculateSubscriptionRateEstimate
import com.example.data.repository.computeDurationDays
import com.example.domain.model.ROLE_ARTISAN
import com.example.domain.model.ROLE_SELLER
import com.example.domain.model.ROLE_SITE_ENGINEER
import com.example.domain.model.TradeType
import com.example.domain.model.parseCoordinatePair
import com.example.domain.model.roleDisplayName
import com.example.ui.components.DatePickerField
import com.example.ui.components.FlexibleDurationBuilderPanel
import com.example.ui.components.LocationCoordinatePickerSection
import com.example.ui.components.NigeriaLocationSelector
import com.example.ui.components.PasswordOutlinedTextField
import com.example.ui.components.ProductCategoryMultiSelector
import com.example.ui.components.StatusPill
import com.example.util.Formatters
import java.util.concurrent.TimeUnit

data class CreateUserPayload(
    val email: String,
    val password: String,
    val fullName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val role: String,
    val subscriptionEndEpoch: Long,
    val maxQuotes: Int,
    val maxDevices: Int,
    val allowedVerticals: List<TradeType>,
    val customPlanPriceNgn: Double?,
    val adminNotes: String,
    val quoteLimitPeriod: LimitPeriodType,
    val quoteLimitCustomDays: Int,
    val attendantName: String = "",
    val contactNumbers: String = "",
    val contactEmail: String = "",
    val shopNumber: String = "",
    val state: String = "",
    val lga: String = "",
    val marketOrPlaza: String = "",
    val productCategories: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateUserDialog(
    paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    nowEpoch: Long = System.currentTimeMillis(),
    onDismiss: () -> Unit,
    onCreate: (CreateUserPayload) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(ROLE_ARTISAN) }
    var attendantName by remember { mutableStateOf("") }
    var contactNumbers by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var shopNumber by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var lga by remember { mutableStateOf("") }
    var marketOrPlaza by remember { mutableStateOf("") }
    var productCategories by remember { mutableStateOf("") }
    var latitudeText by remember { mutableStateOf("") }
    var longitudeText by remember { mutableStateOf("") }
    var selectedVerticals by remember { mutableStateOf(TradeType.entries.toList()) }
    var subEndEpoch by remember { mutableStateOf(nowEpoch + TimeUnit.DAYS.toMillis(30)) }
    var maxQuotes by remember { mutableStateOf(25) }
    var quoteLimitPeriod by remember { mutableStateOf(LimitPeriodType.ENTIRE_PLAN) }
    var quoteLimitCustomDaysText by remember { mutableStateOf("14") }
    var maxDevices by remember { mutableStateOf(1) }
    var customDevicesText by remember { mutableStateOf("1") }
    var customLimitText by remember { mutableStateOf("25") }
    var customFeeText by remember { mutableStateOf("") }
    var adminNotes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val isSellerRole = role == ROLE_SELLER

    val quoteLimitCustomDays = quoteLimitCustomDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: 14
    val durationDays = remember(nowEpoch, subEndEpoch) {
        computeDurationDays(nowEpoch, subEndEpoch)
    }
    val rateEstimate = remember(paymentConfig, durationDays, selectedVerticals.size, maxQuotes, quoteLimitPeriod, quoteLimitCustomDays) {
        calculateSubscriptionRateEstimate(
            config = paymentConfig,
            durationDays = durationDays,
            verticalCount = selectedVerticals.size,
            maxQuotes = maxQuotes,
            quoteLimitPeriod = quoteLimitPeriod,
            quoteLimitCustomDays = quoteLimitCustomDays
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Artisan / Engineer / Seller") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 480.dp)
            ) {
                if (validationError != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; validationError = null },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_name")
                    )
                }
                item {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it; validationError = null },
                        label = { Text(if (isSellerRole) "Business / Shop Name *" else "Personal Business Name (on PDFs) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_business")
                    )
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Business Phone (on PDFs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(if (isSellerRole) "Business Shop Address" else "Workshop / Office Address (on PDFs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = contactNumbers,
                        onValueChange = { contactNumbers = it },
                        label = { Text("Extra Contact / WhatsApp Numbers") },
                        placeholder = { Text("e.g. 0801..., 0802...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_contact_numbers")
                    )
                }
                item {
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { contactEmail = it },
                        label = { Text("Public Contact Email (Directory)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_contact_email")
                    )
                }
                item {
                    NigeriaLocationSelector(
                        state = state,
                        lga = lga,
                        marketOrPlaza = marketOrPlaza,
                        onStateChange = { state = it },
                        onLgaChange = { lga = it },
                        onMarketOrPlazaChange = { marketOrPlaza = it }
                    )
                }
                item {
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
                        labelHint = businessName.ifBlank { fullName.ifBlank { "Location" } }
                    )
                }
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; validationError = null },
                        label = { Text("Login Email *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_email")
                    )
                }
                item {
                    PasswordOutlinedTextField(
                        value = password,
                        onValueChange = { password = it; validationError = null },
                        label = "Initial Password (min 6) *",
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        fieldTestTag = "new_user_password",
                        toggleTestTag = "toggle_new_user_password_visibility",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Account Role", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = role == ROLE_ARTISAN,
                            onClick = { role = ROLE_ARTISAN },
                            label = { Text("Artisan") },
                            modifier = Modifier.testTag("create_role_artisan")
                        )
                        FilterChip(
                            selected = role == ROLE_SITE_ENGINEER,
                            onClick = { role = ROLE_SITE_ENGINEER },
                            label = { Text("Engineer") },
                            modifier = Modifier.testTag("create_role_engineer")
                        )
                        FilterChip(
                            selected = role == ROLE_SELLER,
                            onClick = { role = ROLE_SELLER },
                            label = { Text("Seller / Shop") },
                            modifier = Modifier.testTag("create_role_seller")
                        )
                    }
                }
                if (isSellerRole) {
                    item {
                        OutlinedTextField(
                            value = attendantName,
                            onValueChange = { attendantName = it },
                            label = { Text("Sales Attendant / Contact Person") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_user_attendant_name")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = shopNumber,
                            onValueChange = { shopNumber = it },
                            label = { Text("Shop / Suite Number (Letters & Digits)") },
                            placeholder = { Text("e.g. B12, Plaza A-04, Shop 19B") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_user_shop_number")
                        )
                    }
                    item {
                        ProductCategoryMultiSelector(
                            selectedCsv = productCategories,
                            onSelectedCsvChange = { productCategories = it }
                        )
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Seller accounts list shop products, prices, quantities, availability, and negotiable flags directly to the public web directory — no quote caps apply.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    item {
                        Text("Quick Vertical Stack Bundles", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            com.example.data.repository.AdminVerticalPreset.entries.forEach { preset ->
                                AssistChip(
                                    onClick = { selectedVerticals = preset.trades },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("create_vertical_preset_${preset.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        VerticalStackSelector(
                            selectedVerticals = selectedVerticals,
                            onToggle = { trade ->
                                selectedVerticals = toggleVerticalSelection(selectedVerticals, trade)
                            }
                        )
                    }
                    item {
                        Text("Subscription Quote Limit", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(0 to "Block (0)", 10 to "10", 25 to "25", 50 to "50", 100 to "100", -1 to "Unlimited").forEach { (limit, lbl) ->
                                FilterChip(
                                    selected = maxQuotes == limit,
                                    onClick = {
                                        maxQuotes = limit
                                        customLimitText = if (limit >= 0) limit.toString() else ""
                                    },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("create_limit_${if (limit < 0) "unlimited" else limit}")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = customLimitText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }
                                customLimitText = digits
                                val parsed = digits.toIntOrNull()
                                maxQuotes = if (digits.isEmpty() || parsed == null) -1 else parsed.coerceAtLeast(0)
                            },
                            label = { Text("Custom Max Quotes (0 = block, blank = Unlimited)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_custom_limit_input")
                        )
                        Spacer(Modifier.height(6.dp))
                        QuoteLimitPeriodSelector(
                            selectedPeriod = quoteLimitPeriod,
                            customDaysText = quoteLimitCustomDaysText,
                            onPeriodSelected = { quoteLimitPeriod = it },
                            onCustomDaysTextChange = { raw ->
                                quoteLimitCustomDaysText = raw.filter { it.isDigit() }.take(4)
                            },
                            testTagPrefix = "create_quote_period"
                        )
                    }
                }
                item {
                    val devLimitText = if (maxDevices < 0) "Unlimited" else "$maxDevices"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Max Allowed Devices: $devLimitText",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val updated = com.example.data.repository.adjustAdminDeviceLimit(maxDevices, -1)
                                    maxDevices = updated
                                    customDevicesText = updated.toString()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                            ) { Text("-1 Dev") }
                            FilledTonalButton(
                                onClick = {
                                    val updated = com.example.data.repository.adjustAdminDeviceLimit(maxDevices, 1)
                                    maxDevices = updated
                                    customDevicesText = updated.toString()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                            ) { Text("+1 Dev") }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1 to "1 Device", 2 to "2 Devices", 3 to "3 Devices", -1 to "Unlimited").forEach { (limit, lbl) ->
                            FilterChip(
                                selected = maxDevices == limit,
                                onClick = {
                                    maxDevices = limit
                                    customDevicesText = if (limit >= 0) limit.toString() else ""
                                },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("create_device_limit_${if (limit < 0) "unlimited" else limit}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customDevicesText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }
                            customDevicesText = digits
                            val parsed = digits.toIntOrNull()
                            maxDevices = if (digits.isEmpty() || parsed == null) -1 else parsed.coerceAtLeast(1)
                        },
                        label = { Text("Custom Device Limit (blank = Unlimited)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_max_devices_input")
                    )
                }
                item {
                    Text("Subscription Expiry Date & Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7 to "+1W", 30 to "+1M", 90 to "+3M", 180 to "+6M", 365 to "+1Y").forEach { (days, label) ->
                            AssistChip(
                                onClick = { subEndEpoch = nowEpoch + TimeUnit.DAYS.toMillis(days.toLong()) },
                                label = { Text(label) }
                            )
                        }
                    }
                    FlexibleDurationBuilderPanel(
                        selectedEndEpoch = subEndEpoch,
                        currentSavedEndEpoch = nowEpoch + TimeUnit.DAYS.toMillis(30),
                        nowEpoch = nowEpoch,
                        showApplyFromToggle = false,
                        onEndEpochChange = { subEndEpoch = it },
                        testTagPrefix = "create_dur"
                    )
                    DatePickerField(
                        label = "Expires",
                        dateEpoch = subEndEpoch,
                        onDateSelected = { subEndEpoch = it }
                    )
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Calculated Plan Fee Preview: ${Formatters.formatNaira(rateEstimate.totalEstimatedNgn)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${rateEstimate.durationDays}d (${Formatters.formatNaira(rateEstimate.daysCostNgn)}) + ${rateEstimate.verticalCount} vertical(s) (${Formatters.formatNaira(rateEstimate.verticalsCostNgn)}) + ${if (rateEstimate.hasUnlimitedQuotes) "Unlimited" else "${rateEstimate.maxQuotes} quotes ${quoteLimitPeriod.displaySuffix(quoteLimitCustomDays)}"} (${Formatters.formatNaira(rateEstimate.quotesCostNgn)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = customFeeText,
                        onValueChange = { raw ->
                            customFeeText = raw.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Agreed Package Fee Override (₦, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_custom_fee")
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = adminNotes,
                        onValueChange = { adminNotes = it },
                        label = { Text("Owner Note / Payment Ref (visible to user)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_admin_notes")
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
                            validationError = if (isSellerRole) {
                                "Seller Name and Business / Shop Name are required."
                            } else {
                                "Full Name and Personal Business Name are required."
                            }
                        }
                        !email.contains("@") || email.isBlank() -> {
                            validationError = "Enter a valid login email address."
                        }
                        password.length < 6 -> {
                            validationError = "Password must be at least 6 characters."
                        }
                        parsedCoords == null -> {
                            validationError = "Enter valid Latitude and Longitude, or clear both fields."
                        }
                        else -> {
                            val parsedFee = customFeeText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                            onCreate(
                                CreateUserPayload(
                                    email = email.trim(),
                                    password = password,
                                    fullName = fullName.trim(),
                                    businessName = businessName.trim(),
                                    businessPhone = phone.trim(),
                                    businessAddress = address.trim(),
                                    role = role,
                                    subscriptionEndEpoch = subEndEpoch,
                                    maxQuotes = if (isSellerRole) -1 else maxQuotes,
                                    maxDevices = maxDevices,
                                    allowedVerticals = selectedVerticals,
                                    customPlanPriceNgn = parsedFee,
                                    adminNotes = adminNotes.trim(),
                                    quoteLimitPeriod = quoteLimitPeriod,
                                    quoteLimitCustomDays = quoteLimitCustomDays,
                                    attendantName = attendantName.trim(),
                                    contactNumbers = contactNumbers.trim(),
                                    contactEmail = contactEmail.trim(),
                                    shopNumber = shopNumber.trim(),
                                    state = state.trim(),
                                    lga = lga.trim(),
                                    marketOrPlaza = marketOrPlaza.trim(),
                                    productCategories = productCategories.trim(),
                                    latitude = parsedCoords.first,
                                    longitude = parsedCoords.second
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_create_user_btn")
            ) {
                Text("Create User")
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

data class AdminSubscriptionUpdatePayload(
    val targetUserId: String,
    val newEndEpoch: Long,
    val maxQuotes: Int,
    val isActive: Boolean,
    val allowedVerticals: List<TradeType>,
    val resetQuotesUsed: Boolean,
    val maxDevices: Int,
    val role: String,
    val fullName: String,
    val businessName: String,
    val businessPhone: String,
    val businessAddress: String,
    val quotesUsedOverride: Int? = null,
    val customPlanPriceNgn: Double? = null,
    val clearCustomPlanPrice: Boolean = false,
    val adminNotes: String? = null,
    val quoteLimitPeriod: LimitPeriodType = LimitPeriodType.ENTIRE_PLAN,
    val quoteLimitCustomDays: Int = 30,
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
fun ManageSubscriptionDialog(
    user: ManagedUserAccount,
    paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    nowEpoch: Long = System.currentTimeMillis(),
    onDismiss: () -> Unit,
    onOpenResetPassword: () -> Unit = {},
    onRevokeDevices: () -> Unit = {},
    onSave: (AdminSubscriptionUpdatePayload) -> Unit
) {
    val initialVerticals = remember(user.id) { user.enabledTrades() }
    var dialogTab by remember(user.id) { mutableIntStateOf(0) }
    var selectedEnd by remember(user.id) { mutableStateOf(user.subscriptionEndEpoch) }
    var maxQuotes by remember(user.id) { mutableStateOf(user.maxQuotes) }
    var quoteLimitPeriod by remember(user.id) { mutableStateOf(user.quoteLimitPeriod) }
    var quoteLimitCustomDaysText by remember(user.id) {
        mutableStateOf(user.quoteLimitCustomDays.coerceIn(1, 3650).toString())
    }
    var editedQuotesUsed by remember(user.id) { mutableStateOf(user.effectiveQuotesUsed(nowEpoch)) }
    var maxDevices by remember(user.id) { mutableStateOf(user.maxDevices) }
    var customDevicesText by remember(user.id) {
        mutableStateOf(if (user.maxDevices >= 0) user.maxDevices.toString() else "")
    }
    var customLimitText by remember(user.id) {
        mutableStateOf(if (user.maxQuotes >= 0) user.maxQuotes.toString() else "")
    }
    var customFeeText by remember(user.id) {
        mutableStateOf(
            user.customPlanPriceNgn?.let { fee ->
                if (fee % 1.0 == 0.0) fee.toLong().toString() else fee.toString()
            }.orEmpty()
        )
    }
    var adminNotes by remember(user.id) { mutableStateOf(user.adminNotes) }
    var isActive by remember(user.id) { mutableStateOf(user.isActive) }
    var resetQuotesUsed by remember(user.id) { mutableStateOf(user.isExpired(nowEpoch) || user.isQuotaExhausted(nowEpoch)) }
    var selectedVerticals by remember(user.id) { mutableStateOf(initialVerticals) }
    var role by remember(user.id) {
        mutableStateOf(
            when {
                user.isSiteEngineer -> ROLE_SITE_ENGINEER
                user.isSeller -> ROLE_SELLER
                else -> ROLE_ARTISAN
            }
        )
    }
    var fullName by remember(user.id) { mutableStateOf(user.fullName) }
    var businessName by remember(user.id) { mutableStateOf(user.businessName) }
    var businessPhone by remember(user.id) { mutableStateOf(user.businessPhone) }
    var businessAddress by remember(user.id) { mutableStateOf(user.businessAddress) }
    var attendantName by remember(user.id) { mutableStateOf(user.attendantName) }
    var contactNumbers by remember(user.id) { mutableStateOf(user.contactNumbers) }
    var contactEmail by remember(user.id) { mutableStateOf(user.contactEmail) }
    var shopNumber by remember(user.id) { mutableStateOf(user.shopNumber) }
    var state by remember(user.id) { mutableStateOf(user.state) }
    var lga by remember(user.id) { mutableStateOf(user.lga) }
    var marketOrPlaza by remember(user.id) { mutableStateOf(user.marketOrPlaza) }
    var productCategories by remember(user.id) { mutableStateOf(user.productCategories) }
    var latitudeText by remember(user.id) {
        mutableStateOf(user.latitude?.let { String.format(java.util.Locale.US, "%.6f", it) }.orEmpty())
    }
    var longitudeText by remember(user.id) {
        mutableStateOf(user.longitude?.let { String.format(java.util.Locale.US, "%.6f", it) }.orEmpty())
    }
    var validationError by remember(user.id) { mutableStateOf<String?>(null) }
    val isSellerRole = role == ROLE_SELLER

    val quoteLimitCustomDays = quoteLimitCustomDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: user.quoteLimitCustomDays
    val durationDays = remember(nowEpoch, selectedEnd) {
        computeDurationDays(nowEpoch, selectedEnd)
    }
    val rateEstimate = remember(paymentConfig, durationDays, selectedVerticals.size, maxQuotes, quoteLimitPeriod, quoteLimitCustomDays) {
        calculateSubscriptionRateEstimate(
            config = paymentConfig,
            durationDays = durationDays,
            verticalCount = selectedVerticals.size,
            maxQuotes = maxQuotes,
            quoteLimitPeriod = quoteLimitPeriod,
            quoteLimitCustomDays = quoteLimitCustomDays
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Admin Subscriber Control")
                Text(
                    text = if (isSellerRole) {
                        "${fullName.ifBlank { user.fullName }} • Shop Account • ${roleDisplayName(role)}"
                    } else {
                        "${fullName.ifBlank { user.fullName }} • ${selectedVerticals.size} vertical(s) • ${roleDisplayName(role)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 500.dp)
            ) {
                SecondaryTabRow(selectedTabIndex = dialogTab) {
                    Tab(
                        selected = dialogTab == 0,
                        onClick = { dialogTab = 0 },
                        text = { Text("Limits & Days") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_tab_limits")
                    )
                    Tab(
                        selected = dialogTab == 1,
                        onClick = { dialogTab = 1 },
                        text = { Text("Verticals & Role") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_tab_verticals")
                    )
                    Tab(
                        selected = dialogTab == 2,
                        onClick = { dialogTab = 2 },
                        text = { Text("Devices & Brand") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_tab_devices")
                    )
                }

                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (dialogTab) {
                        0 -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("Account Access", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                            StatusPill(
                                                text = if (isActive) "ACTIVE" else "SUSPENDED",
                                                containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                                contentColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                            )
                                        }
                                        Text(
                                            text = if (isActive) "Subscriber can sign in and quote within limits." else "Account paused; blocked immediately.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isActive,
                                        onCheckedChange = { isActive = it },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dialog_sub_active_switch")
                                    )
                                }
                            }

                            if (isSellerRole) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Seller accounts publish shop products, stock quantities, prices, and negotiable status without quotation caps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            val currentPlanLabel = when {
                                maxQuotes < 0 -> "Unlimited"
                                maxQuotes == 0 -> "0 (Blocked)"
                                else -> "$maxQuotes quotes"
                            }
                            val effectiveUsedPreview = if (resetQuotesUsed) 0 else editedQuotesUsed
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Plan Limit: $currentPlanLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (maxQuotes == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (maxQuotes < 0) "Used: $effectiveUsedPreview" else "Used: $effectiveUsedPreview / $maxQuotes",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text("Increase / Reduce Quote Limit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(-10, -5, -1, 1, 5, 10, 25).forEach { delta ->
                                        val lbl = if (delta > 0) "+$delta" else "$delta"
                                        AssistChip(
                                            onClick = {
                                                val updated = com.example.data.repository.adjustAdminQuoteLimit(maxQuotes, delta)
                                                maxQuotes = updated
                                                customLimitText = updated.toString()
                                            },
                                            label = { Text(lbl) },
                                            modifier = Modifier.testTag("dialog_limit_step_${if (delta > 0) "plus_$delta" else "minus_${-delta}"}")
                                        )
                                    }
                                    AssistChip(
                                        onClick = {
                                            maxQuotes = 0
                                            customLimitText = "0"
                                        },
                                        label = { Text("Block (0)") },
                                        modifier = Modifier.testTag("dialog_limit_block_zero")
                                    )
                                }

                                Text("Quick Quota Presets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(10 to "10", 25 to "25", 50 to "50", 100 to "100", -1 to "Unlimited").forEach { (limit, lbl) ->
                                        FilterChip(
                                            selected = maxQuotes == limit,
                                            onClick = {
                                                maxQuotes = limit
                                                customLimitText = if (limit >= 0) limit.toString() else ""
                                            },
                                            label = { Text(lbl) },
                                            modifier = Modifier.testTag("dialog_limit_${if (limit < 0) "unlimited" else limit}")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = customLimitText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }
                                        customLimitText = digits
                                        val parsed = digits.toIntOrNull()
                                        maxQuotes = if (digits.isEmpty() || parsed == null) -1 else parsed.coerceAtLeast(0)
                                    },
                                    label = { Text("Custom Max Quotes (0 = block, blank = Unlimited)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dialog_custom_limit_input")
                                )

                                QuoteLimitPeriodSelector(
                                    selectedPeriod = quoteLimitPeriod,
                                    customDaysText = quoteLimitCustomDaysText,
                                    onPeriodSelected = { quoteLimitPeriod = it },
                                    onCustomDaysTextChange = { raw ->
                                        quoteLimitCustomDaysText = raw.filter { it.isDigit() }.take(4)
                                    },
                                    testTagPrefix = "manage_quote_period"
                                )
                                if (quoteLimitPeriod != LimitPeriodType.ENTIRE_PLAN) {
                                    val cyclePreview = computeLimitWindowBounds(
                                        period = quoteLimitPeriod,
                                        customDays = quoteLimitCustomDays,
                                        subscriptionStartEpoch = user.subscriptionStartEpoch,
                                        subscriptionEndEpoch = selectedEnd,
                                        nowEpoch = nowEpoch
                                    )
                                    Text(
                                        text = "Active Cycle Window: ${Formatters.formatDate(cyclePreview.windowStartEpoch)} – ${Formatters.formatDate(cyclePreview.windowEndEpoch)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Start Fresh Cycle (Reset usage to 0)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "Resets ${user.quotesUsed} used quote(s) back to 0 when renewing.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = resetQuotesUsed,
                                                onCheckedChange = { resetQuotesUsed = it },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("dialog_reset_quota_switch")
                                            )
                                        }
                                        if (!resetQuotesUsed) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Manual Cycle Usage: $editedQuotesUsed",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            editedQuotesUsed = com.example.data.repository.adjustAdminCycleUsage(editedQuotesUsed, -1, maxQuotes)
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .minimumInteractiveComponentSize()
                                                    ) { Text("-1 Used") }
                                                    FilledTonalButton(
                                                        onClick = {
                                                            editedQuotesUsed = com.example.data.repository.adjustAdminCycleUsage(editedQuotesUsed, 1, maxQuotes)
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .minimumInteractiveComponentSize()
                                                    ) { Text("+1 Used") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider()

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val deltaDaysVsCurrent = TimeUnit.MILLISECONDS.toDays(selectedEnd - user.subscriptionEndEpoch)
                                val deltaLabel = when {
                                    selectedEnd <= nowEpoch -> "Will be Expired / Blocked"
                                    deltaDaysVsCurrent > 0 -> "+${deltaDaysVsCurrent}d from current expiry"
                                    deltaDaysVsCurrent < 0 -> "${deltaDaysVsCurrent}d reduced from current expiry"
                                    else -> "Unchanged"
                                }
                                Text("Adjust Expiry Days ($deltaLabel)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(-30 to "-30d", -7 to "-7d", 7 to "+7d", 30 to "+30d", 90 to "+90d", 365 to "+1Yr").forEach { (d, lbl) ->
                                        AssistChip(
                                            onClick = {
                                                selectedEnd = com.example.data.repository.adjustAdminExpiryEpoch(selectedEnd, d, nowEpoch)
                                            },
                                            label = { Text(lbl) },
                                            modifier = Modifier.testTag("dialog_expiry_step_${if (d > 0) "plus_$d" else "minus_${-d}"}")
                                        )
                                    }
                                    AssistChip(
                                        onClick = {
                                            selectedEnd = nowEpoch - TimeUnit.HOURS.toMillis(1)
                                        },
                                        label = { Text("Expire Now") },
                                        modifier = Modifier.testTag("dialog_expiry_expire_now")
                                    )
                                }
                                FlexibleDurationBuilderPanel(
                                    selectedEndEpoch = selectedEnd,
                                    currentSavedEndEpoch = user.subscriptionEndEpoch,
                                    nowEpoch = nowEpoch,
                                    showApplyFromToggle = true,
                                    onEndEpochChange = { selectedEnd = it },
                                    testTagPrefix = "manage_dur"
                                )
                                DatePickerField(
                                    label = "Subscription End Date",
                                    dateEpoch = selectedEnd,
                                    onDateSelected = { selectedEnd = it }
                                )

                                HorizontalDivider()

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Rate Schedule Estimate: ${Formatters.formatNaira(rateEstimate.totalEstimatedNgn)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${rateEstimate.durationDays}d (${Formatters.formatNaira(rateEstimate.daysCostNgn)}) + ${rateEstimate.verticalCount} vertical(s) (${Formatters.formatNaira(rateEstimate.verticalsCostNgn)}) + ${if (rateEstimate.hasUnlimitedQuotes) "Unlimited" else "${rateEstimate.maxQuotes} quotes ${quoteLimitPeriod.displaySuffix(quoteLimitCustomDays)}"} (${Formatters.formatNaira(rateEstimate.quotesCostNgn)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customFeeText,
                                        onValueChange = { raw ->
                                            customFeeText = raw.filter { it.isDigit() || it == '.' }
                                        },
                                        label = { Text("Agreed Package Fee (₦, blank = auto rate)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dialog_custom_fee_input")
                                    )
                                    if (customFeeText.isNotEmpty()) {
                                        TextButton(
                                            onClick = { customFeeText = "" },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Text("Clear")
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = adminNotes,
                                    onValueChange = { adminNotes = it },
                                    label = { Text("Owner Note / Payment Receipt Ref") },
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dialog_admin_notes_input")
                                )
                            }
                        }

                        1 -> {
                            Text("Account Role", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilterChip(
                                    selected = role == ROLE_ARTISAN,
                                    onClick = { role = ROLE_ARTISAN },
                                    label = { Text("Artisan / Workshop") },
                                    modifier = Modifier.testTag("manage_role_artisan")
                                )
                                FilterChip(
                                    selected = role == ROLE_SITE_ENGINEER,
                                    onClick = { role = ROLE_SITE_ENGINEER },
                                    label = { Text("Engineer / QS") },
                                    modifier = Modifier.testTag("manage_role_engineer")
                                )
                                FilterChip(
                                    selected = role == ROLE_SELLER,
                                    onClick = { role = ROLE_SELLER },
                                    label = { Text("Seller / Shop") },
                                    modifier = Modifier.testTag("manage_role_seller")
                                )
                            }

                            HorizontalDivider()

                            if (isSellerRole) {
                                OutlinedTextField(
                                    value = attendantName,
                                    onValueChange = { attendantName = it },
                                    label = { Text("Sales Attendant / Contact Person") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("manage_attendant_name_input")
                                )
                                OutlinedTextField(
                                    value = shopNumber,
                                    onValueChange = { shopNumber = it },
                                    label = { Text("Shop / Suite Number (Letters & Digits)") },
                                    placeholder = { Text("e.g. B12, Plaza A-04, Shop 19B") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("manage_shop_number_input")
                                )
                                ProductCategoryMultiSelector(
                                    selectedCsv = productCategories,
                                    onSelectedCsvChange = { productCategories = it }
                                )
                            } else {
                                Text("Quick Vertical Stack Bundles", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    com.example.data.repository.AdminVerticalPreset.entries.forEach { preset ->
                                        AssistChip(
                                            onClick = { selectedVerticals = preset.trades },
                                            label = { Text(preset.label) },
                                            modifier = Modifier.testTag("vertical_preset_${preset.name.lowercase()}")
                                        )
                                    }
                                }

                                VerticalStackSelector(
                                    selectedVerticals = selectedVerticals,
                                    onToggle = { trade ->
                                        selectedVerticals = toggleVerticalSelection(selectedVerticals, trade)
                                    }
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = com.example.data.repository.summarizeVerticalDelta(initialVerticals, selectedVerticals),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val devLimitText = if (maxDevices < 0) "Unlimited" else "$maxDevices"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Device Cap: $devLimitText (In use: ${user.activeDevicesCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilledTonalButton(
                                            onClick = {
                                                val updated = com.example.data.repository.adjustAdminDeviceLimit(maxDevices, -1)
                                                maxDevices = updated
                                                customDevicesText = updated.toString()
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .minimumInteractiveComponentSize()
                                        ) { Text("-1 Dev") }
                                        FilledTonalButton(
                                            onClick = {
                                                val updated = com.example.data.repository.adjustAdminDeviceLimit(maxDevices, 1)
                                                maxDevices = updated
                                                customDevicesText = updated.toString()
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .minimumInteractiveComponentSize()
                                        ) { Text("+1 Dev") }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(1 to "1 Device", 2 to "2 Devices", 3 to "3 Devices", -1 to "Unlimited").forEach { (limit, lbl) ->
                                        FilterChip(
                                            selected = maxDevices == limit,
                                            onClick = {
                                                maxDevices = limit
                                                customDevicesText = if (limit >= 0) limit.toString() else ""
                                            },
                                            label = { Text(lbl) },
                                            modifier = Modifier.testTag("manage_device_limit_${if (limit < 0) "unlimited" else limit}")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customDevicesText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }
                                        customDevicesText = digits
                                        val parsed = digits.toIntOrNull()
                                        maxDevices = if (digits.isEmpty() || parsed == null) -1 else parsed.coerceAtLeast(1)
                                    },
                                    label = { Text("Custom Device Limit (blank = Unlimited)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("manage_max_devices_input")
                                )
                                OutlinedButton(
                                    onClick = onRevokeDevices,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("dialog_revoke_devices_btn")
                                ) {
                                    Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sign Out All Active Devices")
                                }
                            }

                            HorizontalDivider()

                            Text("Subscriber Profile & PDF Branding", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it; validationError = null },
                                label = { Text("Full Name *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("manage_full_name_input")
                            )
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it; validationError = null },
                                label = { Text(if (isSellerRole) "Business / Shop Name *" else "PDF Business Name *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("manage_business_name_input")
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
                                label = { Text(if (isSellerRole) "Business Shop Address" else "Office / Workshop Address") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = contactNumbers,
                                onValueChange = { contactNumbers = it },
                                label = { Text("Extra Contact / WhatsApp Numbers") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manage_contact_numbers_input")
                            )
                            OutlinedTextField(
                                value = contactEmail,
                                onValueChange = { contactEmail = it },
                                label = { Text("Public Contact Email (Directory)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manage_contact_email_input")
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
                                labelHint = businessName.ifBlank { fullName },
                                locationUpdatedAtEpoch = user.locationUpdatedAtEpoch
                            )

                            OutlinedButton(
                                onClick = onOpenResetPassword,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("dialog_open_reset_pw_btn")
                            ) {
                                Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Change / Reset Subscriber Password")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedCoords = parseCoordinatePair(latitudeText, longitudeText)
                    if (fullName.isBlank() || businessName.isBlank()) {
                        validationError = if (isSellerRole) {
                            "Seller Name and Business / Shop Name are required."
                        } else {
                            "Full Name and PDF Business Name are required."
                        }
                        dialogTab = 2
                    } else if (parsedCoords == null) {
                        validationError = "Enter valid Latitude and Longitude, or clear both fields."
                        dialogTab = 2
                    } else {
                        val usageOverride = if (!resetQuotesUsed && editedQuotesUsed != user.quotesUsed) {
                            editedQuotesUsed
                        } else null
                        val parsedCustomFee = customFeeText.trim().toDoubleOrNull()?.takeIf { it >= 0.0 }
                        val shouldClearFee = user.customPlanPriceNgn != null && customFeeText.trim().isEmpty()
                        val shouldClearCoords = user.hasLocationCoordinates() &&
                            parsedCoords.first == null &&
                            parsedCoords.second == null
                        onSave(
                            AdminSubscriptionUpdatePayload(
                                targetUserId = user.id,
                                newEndEpoch = selectedEnd,
                                maxQuotes = maxQuotes,
                                isActive = isActive,
                                allowedVerticals = selectedVerticals,
                                resetQuotesUsed = resetQuotesUsed,
                                maxDevices = maxDevices,
                                role = role,
                                fullName = fullName.trim(),
                                businessName = businessName.trim(),
                                businessPhone = businessPhone.trim(),
                                businessAddress = businessAddress.trim(),
                                quotesUsedOverride = usageOverride,
                                customPlanPriceNgn = parsedCustomFee,
                                clearCustomPlanPrice = shouldClearFee,
                                adminNotes = adminNotes.trim(),
                                quoteLimitPeriod = quoteLimitPeriod,
                                quoteLimitCustomDays = quoteLimitCustomDays,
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
                                clearLocationCoordinates = shouldClearCoords
                            )
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dialog_save_sub_btn")
            ) {
                Text("Save Changes")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuoteLimitPeriodSelector(
    selectedPeriod: LimitPeriodType,
    customDaysText: String,
    onPeriodSelected: (LimitPeriodType) -> Unit,
    onCustomDaysTextChange: (String) -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Quote Reset Period (Per Week, Month, Year or Custom)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LimitPeriodType.entries.forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { onPeriodSelected(period) },
                    label = { Text(period.shortLabel) },
                    modifier = Modifier.testTag("${testTagPrefix}_${period.name.lowercase()}")
                )
            }
        }
        if (selectedPeriod == LimitPeriodType.CUSTOM_DAYS) {
            OutlinedTextField(
                value = customDaysText,
                onValueChange = onCustomDaysTextChange,
                label = { Text("Custom Reset Duration (Days, 1–3650)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_custom_days_input")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerticalStackSelector(
    selectedVerticals: List<TradeType>,
    onToggle: (TradeType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Stacked Business Verticals (${selectedVerticals.size}/${TradeType.entries.size}, min 1)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TradeType.entries.forEach { trade ->
                val isSelected = trade in selectedVerticals
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(trade) },
                    label = { Text(trade.shortTitle) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("vertical_chip_${trade.name.lowercase()}")
                )
            }
        }
    }
}

fun toggleVerticalSelection(current: List<TradeType>, trade: TradeType): List<TradeType> {
    return if (trade in current) {
        if (current.size <= 1) current else current.filterNot { it == trade }
    } else {
        TradeType.entries.filter { it == trade || it in current }
    }
}

@Composable
fun ResetUserPasswordDialog(
    user: ManagedUserAccount,
    onDismiss: () -> Unit,
    onConfirmReset: (newPassword: String) -> Unit
) {
    var newPassword by remember(user.id) { mutableStateOf("") }
    var confirmPassword by remember(user.id) { mutableStateOf("") }
    var validationError by remember(user.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Subscriber Password") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${user.businessName} • ${user.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Set a new sign-in password for this subscriber. Any existing session on their device will need to sign in with the new password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                PasswordOutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; validationError = null },
                    label = "New Password (min 6 chars) *",
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    fieldTestTag = "reset_user_password",
                    toggleTestTag = "toggle_reset_user_password_visibility",
                    modifier = Modifier.fillMaxWidth()
                )
                PasswordOutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; validationError = null },
                    label = "Confirm New Password *",
                    leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null) },
                    fieldTestTag = "reset_user_confirm_password",
                    toggleTestTag = "toggle_reset_user_confirm_password_visibility",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPassword.length < 6 -> {
                            validationError = "New password must be at least 6 characters."
                        }
                        newPassword != confirmPassword -> {
                            validationError = "Passwords do not match. Re-enter and check with the eye toggle."
                        }
                        else -> onConfirmReset(newPassword)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_reset_password_btn")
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
