package com.venom.shahid.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.venom.shahid.app.R
import com.venom.shahid.app.data.prefs.UserProfile
import com.venom.shahid.app.data.prefs.VenomPreferences
import com.venom.shahid.app.ui.VenomViewModel
import com.venom.shahid.app.ui.components.VenomIcon
import com.venom.shahid.app.ui.theme.VenomAmber
import com.venom.shahid.app.util.DeveloperInfo
import com.venom.shahid.app.util.PermissionHelper

@Composable
fun ProfileAndSettingsSection(vm: VenomViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = selectedTab, label = "profile_settings_tabs") { tab ->
                if (tab == 0) UserPersonalInfoTab(vm) else SettingsAndPermissionsTab(vm)
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { VenomIcon(R.drawable.ic_profile, "Personal Info") },
                label = { Text("Personal Info") }
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { VenomIcon(R.drawable.ic_settings, "Settings") },
                label = { Text("Settings & Permissions") }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserPersonalInfoTab(vm: VenomViewModel) {
    val savedProfile by vm.userProfile.collectAsStateWithLifecycle()

    var name by remember(savedProfile) { mutableStateOf(savedProfile.name) }
    var gender by remember(savedProfile) { mutableStateOf(savedProfile.gender) }
    var occupation by remember(savedProfile) { mutableStateOf(savedProfile.occupation) }
    var age by remember(savedProfile) { mutableStateOf(savedProfile.age) }
    var religionSelection by remember(savedProfile) { mutableStateOf(savedProfile.religionSelection) }
    var religionDetails by remember(savedProfile) { mutableStateOf(savedProfile.religionDetails) }
    var languages by remember(savedProfile) { mutableStateOf(savedProfile.languages) }

    val parsedAge = age.trim().toIntOrNull()
    val showUnder12Warning = parsedAge != null && parsedAge < 12

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("User Personal Information", style = MaterialTheme.typography.titleLarge)
        Text(
            "All fields are optional. Saved details are used by Venom as helpful context across Chat, WhatsApp, and Voice.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Gender (Optional)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Male", "Female", "Other").forEach { option ->
                FilterChip(
                    selected = gender == option,
                    onClick = { gender = if (gender == option) "" else option },
                    label = { Text(option) }
                )
            }
        }

        OutlinedTextField(
            value = occupation,
            onValueChange = { occupation = it },
            label = { Text("Occupation (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = age,
            onValueChange = { age = it.filter { ch -> ch.isDigit() }.take(3) },
            label = { Text("Age (Optional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(visible = showUnder12Warning) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VenomAmber.copy(alpha = 0.18f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    VenomIcon(R.drawable.ic_warning, null, tint = VenomAmber)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Warning: Age entered is below 12. Parental guidance is recommended when using AI assistants. You can still save your profile.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        Text("Religion (Optional)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Prefer not to say", "Muslim", "Other").forEach { option ->
                FilterChip(
                    selected = religionSelection == option,
                    onClick = { religionSelection = option },
                    label = { Text(option) }
                )
            }
        }

        AnimatedVisibility(visible = religionSelection == "Muslim") {
            OutlinedTextField(
                value = religionDetails,
                onValueChange = { religionDetails = it },
                label = { Text("Religion Context (e.g., Islamic greetings / preferences)") },
                placeholder = { Text("Optional preferences for AI context") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Languages (Default: Hinglish)", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VenomPreferences.SUPPORTED_LANGUAGES.forEach { lang ->
                val selected = lang in languages
                FilterChip(
                    selected = selected,
                    onClick = {
                        languages = if (selected && languages.size > 1) languages - lang else languages + lang
                    },
                    label = { Text(lang) }
                )
            }
        }

        Button(
            onClick = {
                vm.saveUserProfile(
                    UserProfile(
                        name = name,
                        gender = gender,
                        occupation = occupation,
                        age = age,
                        religionSelection = religionSelection,
                        religionDetails = religionDetails,
                        languages = languages
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Personal Information")
        }
    }
}

@Composable
private fun SettingsAndPermissionsTab(vm: VenomViewModel) {
    val context = LocalContext.current
    val settings by vm.appSettings.collectAsStateWithLifecycle()
    val identity by vm.botIdentity.collectAsStateWithLifecycle()

    var botName by remember(identity) { mutableStateOf(identity.botName) }
    var botGender by remember(identity) { mutableStateOf(identity.botGender) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val permissions = remember(refreshTick) {
        PermissionHelper.getAllPermissionStatuses(context)
    }

    val runtimeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Theme & Global Toggles
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Appearance & Global Controls", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DARK", "LIGHT", "SYSTEM").forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { vm.setThemeMode(mode) },
                            label = { Text(mode) }
                        )
                    }
                }
                ToggleRow(
                    title = "Global Long-Term Memory",
                    subtitle = "Default memory setting for WhatsApp contacts (per-contact toggle overrides this).",
                    checked = settings.globalLongTermMemory,
                    onCheckedChange = { vm.setGlobalLongTermMemory(it) }
                )
                ToggleRow(
                    title = "WhatsApp Auto-Reply",
                    subtitle = "Auto-reply to Favourite contacts using NotificationListenerService.",
                    checked = settings.whatsAppAutoReplyEnabled,
                    onCheckedChange = { vm.setWhatsAppAutoReplyEnabled(it) }
                )
                ToggleRow(
                    title = "Incoming Call Announcer",
                    subtitle = "Announce caller name/number via speech without answering or rejecting.",
                    checked = settings.callAnnouncerEnabled,
                    onCheckedChange = { vm.setCallAnnouncerEnabled(it) }
                )
            }
        }

        // Bot Identity
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Bot Identity", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = botName,
                    onValueChange = { botName = it },
                    label = { Text("Bot Custom Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Male", "Female", "Other").forEach { g ->
                        FilterChip(
                            selected = botGender == g,
                            onClick = { botGender = g },
                            label = { Text(g) }
                        )
                    }
                }
                Button(
                    onClick = { vm.saveBotIdentity(botName, botGender) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Bot Identity")
                }
            }
        }

        // Permissions Dashboard
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Permissions & System Access", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { refreshTick++ }) {
                        VenomIcon(R.drawable.ic_refresh, null, size = 16.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }

                permissions.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.labelLarge)
                                Text(item.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (item.granted) "Granted" else "Not Granted",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(onClick = {
                                when {
                                    item.id == "notification_listener" -> PermissionHelper.openNotificationListenerSettings(context)
                                    item.id == "battery" -> PermissionHelper.openBatteryOptimizationSettings(context)
                                    item.runtimePermissions.isNotEmpty() -> runtimeLauncher.launch(item.runtimePermissions.toTypedArray())
                                    else -> PermissionHelper.openAppSettings(context)
                                }
                            }) {
                                Text(if (item.granted) "Open" else "Grant")
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { vm.reopenPermissionOnboarding() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Re-run Step-by-Step Permission Wizard")
                }
            }
        }

        // Hard-Coded Developer Details
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Developer Details", style = MaterialTheme.typography.titleMedium)
                Text("Developer Name: ${DeveloperInfo.DEVELOPER_NAME}", style = MaterialTheme.typography.bodyMedium)
                Text("Application: ${DeveloperInfo.APP_NAME} (${DeveloperInfo.PACKAGE_ID})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}


@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
