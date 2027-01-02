// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.CustomerProfileEntity
import com.example.data.local.CustomerWithQuotations
import com.example.data.local.ProjectEntity
import com.example.domain.model.TradeType
import com.example.ui.components.DatePickerField
import com.example.ui.components.StatusPill
import com.example.util.Formatters

@Composable
fun ProjectFormDialog(
    initialProject: ProjectEntity? = null,
    enabledTrades: List<TradeType>,
    savedCustomers: List<CustomerProfileEntity>,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        siteAddress: String,
        trade: TradeType,
        description: String,
        status: String,
        customerId: Long?,
        startDateEpoch: Long
    ) -> Unit
) {
    var title by remember(initialProject?.id) { mutableStateOf(initialProject?.title.orEmpty()) }
    var siteAddress by remember(initialProject?.id) { mutableStateOf(initialProject?.siteAddress.orEmpty()) }
    var description by remember(initialProject?.id) { mutableStateOf(initialProject?.description.orEmpty()) }
    var selectedTrade by remember(initialProject?.id, enabledTrades) {
        val matched = TradeType.entries.find { it.name == initialProject?.tradeCategory }
        mutableStateOf(matched ?: enabledTrades.firstOrNull() ?: TradeType.ALUMINUM)
    }
    var selectedStatus by remember(initialProject?.id) { mutableStateOf(initialProject?.status ?: "PLANNING") }
    var selectedCustomerId by remember(initialProject?.id) { mutableStateOf(initialProject?.customerId) }
    var startDateEpoch by remember(initialProject?.id) {
        mutableStateOf(initialProject?.startDateEpoch ?: System.currentTimeMillis())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialProject == null) "Create Local Project" else "Edit Project") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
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
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Project Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_title_input")
                )
                OutlinedTextField(
                    value = siteAddress,
                    onValueChange = { siteAddress = it },
                    label = { Text("Site Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Scope Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(
                    label = "Planned Start Date",
                    dateEpoch = startDateEpoch,
                    onDateSelected = { startDateEpoch = it }
                )
                Text("Trade Vertical", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(enabledTrades) { trade ->
                        FilterChip(
                            selected = selectedTrade == trade,
                            onClick = { selectedTrade = trade },
                            label = { Text(trade.shortTitle) }
                        )
                    }
                }
                Text("Project Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("PLANNING", "IN_PROGRESS", "ON_HOLD", "COMPLETED")) { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.replace('_', ' ')) },
                            modifier = Modifier.testTag("project_form_status_${st.lowercase()}")
                        )
                    }
                }
                if (savedCustomers.isNotEmpty()) {
                    Text("Link Saved Client (Optional)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCustomerId == null,
                                onClick = { selectedCustomerId = null },
                                label = { Text("None") }
                            )
                        }
                        items(savedCustomers, key = { it.id }) { client ->
                            FilterChip(
                                selected = selectedCustomerId == client.id,
                                onClick = {
                                    selectedCustomerId = client.id
                                    if (siteAddress.isBlank() && client.siteAddress.isNotBlank()) {
                                        siteAddress = client.siteAddress
                                    }
                                },
                                label = { Text(client.fullName) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        validationError = "Project title is required."
                    } else {
                        onSubmit(
                            title,
                            siteAddress,
                            selectedTrade,
                            description,
                            selectedStatus,
                            selectedCustomerId,
                            startDateEpoch
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_project_confirm_btn")
            ) {
                Text(if (initialProject == null) "Save Project" else "Update Project")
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
fun ClientsDirectoryDialog(
    customers: List<CustomerWithQuotations>,
    onDismiss: () -> Unit,
    onSaveClient: (
        existingId: Long,
        fullName: String,
        phone: String,
        email: String,
        companyOrLabel: String,
        siteAddress: String,
        notes: String
    ) -> Unit,
    onDeleteClient: (Long) -> Unit
) {
    var editingClient by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    var showCreateClient by remember { mutableStateOf(false) }
    var clientToDelete by remember { mutableStateOf<CustomerProfileEntity?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Client Directory (Room)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${customers.size} saved client profile(s) on this device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(
                            onClick = { showCreateClient = true },
                            modifier = Modifier.testTag("add_client_profile_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close clients dialog")
                        }
                    }
                }
                HorizontalDivider()
                if (customers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("No Saved Clients Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Tap Add above or save a quotation to store client contacts, site addresses, company labels & notes locally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(customers, key = { it.customer.id }) { item ->
                            val c = item.customer
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = c.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (c.companyOrLabel.isNotBlank()) {
                                                Text(
                                                    text = c.companyOrLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(
                                                text = "${item.quotations.size} quote(s)",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            IconButton(
                                                onClick = { editingClient = c },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit client", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { clientToDelete = c },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete client",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    val contactLine = listOf(c.phone, c.email).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (contactLine.isNotBlank()) {
                                        Text(contactLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (c.siteAddress.isNotBlank()) {
                                        Text("Site: ${c.siteAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (c.notes.isNotBlank()) {
                                        Text("Note: ${c.notes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (item.quotations.isNotEmpty()) {
                                        Text(
                                            text = "Total Quoted: ${Formatters.formatNaira(item.quotations.sumOf { it.grandTotal })}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = "Added ${Formatters.formatDate(c.createdAt)} • Updated ${Formatters.formatDate(c.updatedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateClient || editingClient != null) {
        val target = editingClient
        ClientEditorDialog(
            initial = target,
            onDismiss = {
                showCreateClient = false
                editingClient = null
            },
            onSave = { name, phone, email, company, addr, notes ->
                onSaveClient(target?.id ?: 0L, name, phone, email, company, addr, notes)
                showCreateClient = false
                editingClient = null
            }
        )
    }

    clientToDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { clientToDelete = null },
            title = { Text("Remove Client Profile?") },
            text = { Text("Delete ${c.fullName} from saved clients? Existing saved quotations will stay intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClient(c.id)
                        clientToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { clientToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ClientEditorDialog(
    initial: CustomerProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var fullName by remember(initial?.id) { mutableStateOf(initial?.fullName.orEmpty()) }
    var phone by remember(initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
    var email by remember(initial?.id) { mutableStateOf(initial?.email.orEmpty()) }
    var company by remember(initial?.id) { mutableStateOf(initial?.companyOrLabel.orEmpty()) }
    var address by remember(initial?.id) { mutableStateOf(initial?.siteAddress.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Client Profile" else "Edit Client Profile") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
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
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = { Text("Client Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Company / Estate Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Site Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Client Notes") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.isBlank() -> {
                            validationError = "Client full name is required."
                        }
                        email.isNotBlank() && !email.contains("@") -> {
                            validationError = "Enter a valid email address or leave it blank."
                        }
                        else -> {
                            onSave(fullName, phone, email, company, address, notes)
                        }
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Save Client")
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
