package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSession
import com.example.data.repository.ManagedUserAccount
import com.example.ui.components.DatePickerField
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.AuthUiState
import com.example.util.Formatters
import java.util.concurrent.TimeUnit

@Composable
fun AdminUsersScreen(
    session: UserSession,
    authUiState: AuthUiState,
    onRefreshUsers: () -> Unit,
    onCreateUser: (
        email: String,
        password: String,
        fullName: String,
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        role: String,
        subscriptionEndEpoch: Long
    ) -> Unit,
    onUpdateSubscription: (targetUserId: String, newEndEpoch: Long, isActive: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(session.userId) {
        onRefreshUsers()
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSubUser by remember { mutableStateOf<ManagedUserAccount?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Admin User & Subscription Control", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (authUiState.isSupabaseConfigured) {
                                        "Synced with Supabase user accounts only. Client quotations never leave users' devices."
                                    } else {
                                        "Local Offline Admin Mode. Add Supabase secrets to sync user accounts across devices."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onRefreshUsers) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh users")
                            }
                        }
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_create_user_btn")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create New Artisan / Engineer User")
                        }
                    }
                }
            }

            if (authUiState.isAdminBusy) {
                item {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            items(authUiState.managedUsers, key = { it.id }) { user ->
                val expired = user.isExpired()
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(user.businessName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = when {
                                    !user.isActive -> "SUSPENDED"
                                    user.isAdmin -> "ADMIN"
                                    expired -> "EXPIRED"
                                    else -> "ACTIVE"
                                },
                                containerColor = when {
                                    !user.isActive || expired -> MaterialTheme.colorScheme.errorContainer
                                    user.isAdmin -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = when {
                                    !user.isActive || expired -> MaterialTheme.colorScheme.error
                                    user.isAdmin -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (user.isAdmin) "Unlimited Admin Access" else "Sub Ends: ${Formatters.formatDate(user.subscriptionEndEpoch)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            OutlinedButton(
                                onClick = { editingSubUser = user },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("manage_sub_${user.id}")
                            ) {
                                Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Manage Sub")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateUserDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { email, password, fullName, bizName, phone, addr, role, endEpoch ->
                onCreateUser(email, password, fullName, bizName, phone, addr, role, endEpoch)
                showCreateDialog = false
            }
        )
    }

    editingSubUser?.let { target ->
        ManageSubscriptionDialog(
            user = target,
            onDismiss = { editingSubUser = null },
            onSave = { newEnd, active ->
                onUpdateSubscription(target.id, newEnd, active)
                editingSubUser = null
            }
        )
    }
}

@Composable
private fun CreateUserDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, String, Long) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("ARTISAN") }
    var subEndEpoch by remember { mutableStateOf(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create User Account") },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_user_name")
                    )
                }
                item {
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it },
                        label = { Text("Business Name (on PDFs) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_user_business")
                    )
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Business Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Workshop / Business Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Login Email *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_user_email")
                    )
                }
                item {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Initial Password (min 6) *") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_user_password")
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = role == "ARTISAN",
                            onClick = { role = "ARTISAN" },
                            label = { Text("Artisan / Engineer") }
                        )
                        FilterChip(
                            selected = role == "ADMIN",
                            onClick = { role = "ADMIN" },
                            label = { Text("Admin") }
                        )
                    }
                }
                item {
                    Text("Subscription Expiry Date", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30 to "+1M", 90 to "+3M", 365 to "+1Y").forEach { (days, label) ->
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
                    onCreate(email, password, fullName, businessName, phone, address, role, subEndEpoch)
                },
                modifier = Modifier.testTag("confirm_create_user_btn")
            ) {
                Text("Create User")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ManageSubscriptionDialog(
    user: ManagedUserAccount,
    onDismiss: () -> Unit,
    onSave: (Long, Boolean) -> Unit
) {
    var selectedEnd by remember(user.id) { mutableStateOf(user.subscriptionEndEpoch) }
    var isActive by remember(user.id) { mutableStateOf(user.isActive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Subscription") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${user.fullName} — ${user.businessName}", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Account Active")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                Text("Quick Extend from Today", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
        },
        confirmButton = {
            Button(onClick = { onSave(selectedEnd, isActive) }) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
