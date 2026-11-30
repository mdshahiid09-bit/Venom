package com.venom.shahid.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.venom.shahid.app.R
import com.venom.shahid.app.data.local.ContactEntity
import com.venom.shahid.app.ui.AsyncStatus
import com.venom.shahid.app.ui.VenomViewModel
import com.venom.shahid.app.ui.components.EmptyStateCard
import com.venom.shahid.app.ui.components.ErrorBanner
import com.venom.shahid.app.ui.components.ShimmerLoadingCard
import com.venom.shahid.app.ui.components.VenomIcon
import com.venom.shahid.app.ui.components.formatTimestamp

@Composable
fun ContactsAndSummariesSection(vm: VenomViewModel) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var selectedContactForSummary by remember { mutableStateOf<Long?>(null) }
    var editingContact by remember { mutableStateOf<ContactEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var contactToDelete by remember { mutableStateOf<ContactEntity?>(null) }

    if (selectedContactForSummary != null) {
        ContactSummaryDetailScreen(
            vm = vm,
            contactId = selectedContactForSummary!!,
            onBack = { selectedContactForSummary = null }
        )
        return
    }

    val filtered = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                it.phoneNumber.contains(searchQuery, ignoreCase = true) ||
                it.relationship.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingContact = null
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                VenomIcon(R.drawable.ic_add, "Add Contact", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 14.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search contacts by name, number, or relation...") },
                leadingIcon = { VenomIcon(R.drawable.ic_search, null, size = 20.dp) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        iconRes = R.drawable.ic_contacts,
                        title = if (contacts.isEmpty()) "No WhatsApp Contacts Yet" else "No Matching Contacts",
                        subtitle = "Add contacts and mark them as Favourite so Venom auto-replies via WhatsApp notifications with adaptive tone and fraud protection.",
                        actionLabel = "Add First Contact",
                        onAction = {
                            editingContact = null
                            showAddDialog = true
                        }
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        ContactCard(
                            contact = contact,
                            onEdit = {
                                editingContact = contact
                                showAddDialog = true
                            },
                            onDelete = { contactToDelete = contact },
                            onOpenSummary = { selectedContactForSummary = contact.id }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditContactDialog(
            initial = editingContact,
            onDismiss = { showAddDialog = false },
            onOpenHistory = { id ->
                showAddDialog = false
                selectedContactForSummary = id
            },
            onSave = { entity ->
                vm.saveContact(entity)
                showAddDialog = false
            }
        )
    }

    if (contactToDelete != null) {
        AlertDialog(
            onDismissRequest = { contactToDelete = null },
            title = { Text("Delete Contact?") },
            text = { Text("Delete '${contactToDelete!!.fullName}' and all stored WhatsApp conversation history for this contact?") },
            dismissButton = { TextButton(onClick = { contactToDelete = null }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    vm.deleteContact(contactToDelete!!)
                    contactToDelete = null
                }) { Text("Delete") }
            }
        )
    }
}

@Composable
private fun ContactCard(
    contact: ContactEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenSummary: () -> Unit
) {
    val relationLabel = if (contact.relationship == "Custom") {
        contact.customRelationship.ifBlank { "Custom" }
    } else contact.relationship

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VenomIcon(
                    resId = if (contact.isFavourite) R.drawable.ic_star else R.drawable.ic_star_outline,
                    contentDescription = null,
                    tint = if (contact.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(contact.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${contact.phoneNumber} • $relationLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) { VenomIcon(R.drawable.ic_edit, "Edit") }
                IconButton(onClick = onDelete) { VenomIcon(R.drawable.ic_delete, "Delete", tint = MaterialTheme.colorScheme.error) }
            }
            if (contact.customInstructions.isNotBlank()) {
                Text(
                    "Instructions: ${contact.customInstructions}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (contact.isFavourite) "Auto-Reply: Favourite ON" else "Ignored (Not Favourite)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (contact.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenSummary) {
                    VenomIcon(R.drawable.ic_summary, null, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Summary & History")
                }
            }
        }
    }
}

@Composable
private fun AddEditContactDialog(
    initial: ContactEntity?,
    onDismiss: () -> Unit,
    onOpenHistory: (Long) -> Unit,
    onSave: (ContactEntity) -> Unit
) {
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
    var relationship by remember { mutableStateOf(initial?.relationship ?: "Friend") }
    var customRelation by remember { mutableStateOf(initial?.customRelationship ?: "") }
    var instructions by remember { mutableStateOf(initial?.customInstructions ?: "") }
    var isFavourite by remember { mutableStateOf(initial?.isFavourite ?: true) }
    var memoryMode by remember {
        mutableStateOf(
            when (initial?.longTermMemoryOverride) {
                true -> "ON"
                false -> "OFF"
                null -> "GLOBAL"
            }
        )
    }
    var relationMenuOpen by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val relationOptions = listOf("Friend", "Brother", "Mother", "Sir", "Boss", "Custom")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add WhatsApp Contact" else "Edit Contact") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorMsg != null) {
                    ErrorBanner(errorMsg!!)
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("WhatsApp Mobile Number *") },
                    placeholder = { Text("+91 9876543210") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(onClick = { relationMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Relationship: $relationship")
                    }
                    DropdownMenu(expanded = relationMenuOpen, onDismissRequest = { relationMenuOpen = false }) {
                        relationOptions.forEach { rel ->
                            DropdownMenuItem(
                                text = { Text(rel) },
                                onClick = {
                                    relationship = rel
                                    relationMenuOpen = false
                                }
                            )
                        }
                    }
                }
                if (relationship == "Custom") {
                    OutlinedTextField(
                        value = customRelation,
                        onValueChange = { customRelation = it },
                        label = { Text("Custom Relationship Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Custom Instructions for AI") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Favourite (Enable Auto-Reply)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isFavourite, onCheckedChange = { isFavourite = it })
                }
                Text("Long-Term Memory", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("GLOBAL" to "Default", "ON" to "On", "OFF" to "Off").forEach { (key, label) ->
                        FilterChip(
                            selected = memoryMode == key,
                            onClick = { memoryMode = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (initial != null) {
                    TextButton(onClick = { onOpenHistory(initial.id) }) {
                        VenomIcon(R.drawable.ic_history, null, size = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("View Conversation History & Summary")
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = {
                val cleanName = fullName.trim()
                val digits = phone.filter { it.isDigit() }
                if (cleanName.isBlank()) {
                    errorMsg = "Full Name is required."
                    return@Button
                }
                if (digits.length < 7 || digits.length > 15) {
                    errorMsg = "Enter a valid WhatsApp mobile number (7–15 digits)."
                    return@Button
                }
                val memOverride = when (memoryMode) {
                    "ON" -> true
                    "OFF" -> false
                    else -> null
                }
                onSave(
                    ContactEntity(
                        id = initial?.id ?: 0L,
                        fullName = cleanName,
                        phoneNumber = phone.trim(),
                        relationship = relationship,
                        customRelationship = if (relationship == "Custom") customRelation.trim() else "",
                        customInstructions = instructions.trim(),
                        isFavourite = isFavourite,
                        longTermMemoryOverride = memOverride,
                        aiSummary = initial?.aiSummary ?: "",
                        lastSummaryUpdated = initial?.lastSummaryUpdated ?: 0L
                    )
                )
            }) { Text("Save") }
        }
    )
}

@Composable
private fun ContactSummaryDetailScreen(
    vm: VenomViewModel,
    contactId: Long,
    onBack: () -> Unit
) {
    val contact by vm.observeContact(contactId).collectAsStateWithLifecycle(initialValue = null)
    val messages by vm.observeWhatsAppMessages(contactId).collectAsStateWithLifecycle(initialValue = emptyList())
    val alerts by vm.observeSafetyAlerts(contactId).collectAsStateWithLifecycle(initialValue = emptyList())
    val summaryStatus by vm.summaryStatus.collectAsStateWithLifecycle()

    var confirmClearMem by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { VenomIcon(R.drawable.ic_arrow_back, "Back") }
            Column(modifier = Modifier.weight(1f)) {
                Text(contact?.fullName ?: "Contact Summary", style = MaterialTheme.typography.titleMedium)
                Text(contact?.phoneNumber.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { confirmClearMem = true }) {
                VenomIcon(R.drawable.ic_memory, null, size = 16.dp)
                Spacer(Modifier.width(4.dp))
                Text("Clear Memory")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VenomIcon(R.drawable.ic_summary, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("AI Conversation Summary", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { vm.generateContactSummary(contactId) }) {
                                VenomIcon(R.drawable.ic_refresh, null, size = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh")
                            }
                        }
                        when (val st = summaryStatus) {
                            is AsyncStatus.Loading -> ShimmerLoadingCard(height = 80.dp)
                            is AsyncStatus.Error -> ErrorBanner(st.message, onRetry = { vm.generateContactSummary(contactId) })
                            else -> {}
                        }
                        val summaryText = contact?.aiSummary.orEmpty()
                        if (summaryText.isBlank()) {
                            Text(
                                "No AI summary generated yet. Tap Refresh once messages are recorded to summarize what was discussed, what the contact said, and any requirements asked.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(summaryText, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Updated: ${formatTimestamp(contact?.lastSummaryUpdated ?: 0L)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text("Safety Alerts (${alerts.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (alerts.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            "No fraud or safety alerts triggered for this contact.",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(alerts, key = { it.id }) { alert ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VenomIcon(R.drawable.ic_shield_alert, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(6.dp))
                                Text(alert.alertType, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                            }
                            Text("Message: ${alert.triggerText}", style = MaterialTheme.typography.bodyMedium)
                            Text("Action: ${alert.actionTaken}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatTimestamp(alert.timestamp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text("Full Conversation History (${messages.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        iconRes = R.drawable.ic_history,
                        title = "No WhatsApp History Yet",
                        subtitle = "Incoming messages from this Favourite contact and Venom's replies will be logged here on-device."
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.isFromBot) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(msg.senderName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(msg.messageText, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${formatTimestamp(msg.timestamp)}${if (!msg.includedInMemory) " • Cleared from memory" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClearMem) {
        AlertDialog(
            onDismissRequest = { confirmClearMem = false },
            title = { Text("Clear Long-Term Memory?") },
            text = { Text("Venom will keep the archived history for your review, but will no longer use past messages as AI memory context for this contact.") },
            dismissButton = { TextButton(onClick = { confirmClearMem = false }) { Text("Cancel") } },
            confirmButton = {
                Button(onClick = {
                    vm.clearContactMemory(contactId)
                    confirmClearMem = false
                }) { Text("Clear Memory") }
            }
        )
    }
}
