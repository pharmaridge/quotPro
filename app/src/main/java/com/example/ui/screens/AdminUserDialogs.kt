// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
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
import com.example.data.repository.ManagedUserAccount
import com.example.domain.model.TradeType
import com.example.ui.components.DatePickerField
import com.example.ui.components.PasswordOutlinedTextField
import com.example.ui.components.StatusPill
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateUserDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, String, Long, Int, Int, List<TradeType>) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("ARTISAN") }
    var selectedVerticals by remember { mutableStateOf(TradeType.entries.toList()) }
    var subEndEpoch by remember { mutableStateOf(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)) }
    var maxQuotes by remember { mutableStateOf(25) }
    var maxDevices by remember { mutableStateOf(1) }
    var customLimitText by remember { mutableStateOf("25") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Artisan / Engineer") },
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
                        label = { Text("Personal Business Name (on PDFs) *") },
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
                        label = { Text("Workshop / Office Address (on PDFs)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
                    Text("Account Role", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = role == "ARTISAN",
                            onClick = { role = "ARTISAN" },
                            label = { Text("Artisan") }
                        )
                        FilterChip(
                            selected = role == "SITE_ENGINEER",
                            onClick = { role = "SITE_ENGINEER" },
                            label = { Text("Site Engineer") }
                        )
                    }
                }
                item {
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
                        listOf(10 to "10", 25 to "25", 50 to "50", 100 to "100", -1 to "Unlimited").forEach { (limit, lbl) ->
                            FilterChip(
                                selected = maxQuotes == limit,
                                onClick = {
                                    maxQuotes = limit
                                    customLimitText = if (limit > 0) limit.toString() else ""
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customLimitText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }
                            customLimitText = digits
                            val parsed = digits.toIntOrNull()
                            maxQuotes = if (parsed != null && parsed > 0) parsed else -1
                        },
                        label = { Text("Custom Max Quotes (blank = Unlimited)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Max Allowed Devices", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1 to "1 Device", 2 to "2 Devices", 3 to "3 Devices", -1 to "Unlimited").forEach { (limit, lbl) ->
                            FilterChip(
                                selected = maxDevices == limit,
                                onClick = { maxDevices = limit },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("create_device_limit_${if (limit < 0) "unlimited" else limit}")
                            )
                        }
                    }
                }
                item {
                    Text("Subscription Expiry Date", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30 to "+1M", 90 to "+3M", 180 to "+6M", 365 to "+1Y").forEach { (days, label) ->
                            AssistChip(
                                onClick = { subEndEpoch = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.toLong()) },
                                label = { Text(label) }
                            )
                        }
                    }
                    DatePickerField(
                        label = "Expires",
                        dateEpoch = subEndEpoch,
                        onDateSelected = { subEndEpoch = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.isBlank() || businessName.isBlank() -> {
                            validationError = "Full Name and Personal Business Name are required."
                        }
                        !email.contains("@") || email.isBlank() -> {
                            validationError = "Enter a valid login email address."
                        }
                        password.length < 6 -> {
                            validationError = "Password must be at least 6 characters."
                        }
                        else -> {
                            onCreate(
                                email, password, fullName, businessName, phone, address,
                                role, subEndEpoch, maxQuotes, maxDevices, selectedVerticals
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageSubscriptionDialog(
    user: ManagedUserAccount,
    onDismiss: () -> Unit,
    onOpenResetPassword: () -> Unit = {},
    onRevokeDevices: () -> Unit = {},
    onSave: (Long, Int, Boolean, List<TradeType>, Boolean, Int) -> Unit
) {
    var selectedEnd by remember(user.id) { mutableStateOf(user.subscriptionEndEpoch) }
    var maxQuotes by remember(user.id) { mutableStateOf(user.maxQuotes) }
    var maxDevices by remember(user.id) { mutableStateOf(user.maxDevices) }
    var customLimitText by remember(user.id) { mutableStateOf(if (user.maxQuotes > 0) user.maxQuotes.toString() else "") }
    var isActive by remember(user.id) { mutableStateOf(user.isActive) }
    var resetQuotesUsed by remember(user.id) { mutableStateOf(user.isExpired() || user.isQuotaExhausted()) }
    var selectedVerticals by remember(user.id) { mutableStateOf(user.enabledTrades()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subscription & Usage Limits") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${user.businessName} • ${user.roleDisplayLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = listOf(user.email, user.businessPhone).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (user.businessAddress.isNotBlank()) {
                        Text(
                            text = "Address: ${user.businessAddress}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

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
                                Text("Subscription Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                StatusPill(
                                    text = if (isActive) "ACTIVE" else "SUSPENDED",
                                    containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                    contentColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = if (isActive) "User can sign in and build quotes within limits." else "Account is paused; user is blocked at sign-in.",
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

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (user.maxQuotes < 0) {
                            "Quotes Used This Cycle: ${user.quotesUsed} (Unlimited plan)"
                        } else {
                            "Quotes Used This Cycle: ${user.quotesUsed} / ${user.maxQuotes}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (user.isQuotaExhausted()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    text = "Resets ${user.quotesUsed} used quote(s) back to 0 when re-subscribing.",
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
                    }
                    Text("Quote Usage Limit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(10 to "10", 25 to "25", 50 to "50", 100 to "100", -1 to "Unlimited").forEach { (limit, lbl) ->
                            FilterChip(
                                selected = maxQuotes == limit,
                                onClick = {
                                    maxQuotes = limit
                                    customLimitText = if (limit > 0) limit.toString() else ""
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
                            maxQuotes = if (parsed != null && parsed > 0) parsed else -1
                        },
                        label = { Text("Custom Max Quotes (blank = Unlimited)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_custom_limit_input")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Set Expiry from Today", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(30 to "+30d", 90 to "+90d", 180 to "+6M", 365 to "+1Yr").forEach { (d, lbl) ->
                            AssistChip(
                                onClick = { selectedEnd = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(d.toLong()) },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    DatePickerField(
                        label = "Subscription End",
                        dateEpoch = selectedEnd,
                        onDateSelected = { selectedEnd = it }
                    )
                }

                VerticalStackSelector(
                    selectedVerticals = selectedVerticals,
                    onToggle = { trade ->
                        selectedVerticals = toggleVerticalSelection(selectedVerticals, trade)
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val devLimitText = if (user.maxDevices < 0) "Unlimited" else "${user.maxDevices}"
                    Text(
                        text = "Device Limit (Active now: ${user.activeDevicesCount} / $devLimitText)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1 to "1 Device", 2 to "2 Devices", 3 to "3 Devices", -1 to "Unlimited").forEach { (limit, lbl) ->
                            FilterChip(
                                selected = maxDevices == limit,
                                onClick = { maxDevices = limit },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("manage_device_limit_${if (limit < 0) "unlimited" else limit}")
                            )
                        }
                    }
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
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedEnd, maxQuotes, isActive, selectedVerticals, resetQuotesUsed, maxDevices) },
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
fun VerticalStackSelector(
    selectedVerticals: List<TradeType>,
    onToggle: (TradeType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Stacked Business Verticals (min 1)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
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
