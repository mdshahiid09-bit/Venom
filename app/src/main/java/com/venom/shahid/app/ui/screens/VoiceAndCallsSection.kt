package com.venom.shahid.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.venom.shahid.app.R
import com.venom.shahid.app.ai.LiveVoiceStatus
import com.venom.shahid.app.data.prefs.VenomPreferences
import com.venom.shahid.app.data.prefs.VoiceConfig
import com.venom.shahid.app.ui.VenomViewModel
import com.venom.shahid.app.ui.components.EmptyStateCard
import com.venom.shahid.app.ui.components.ErrorBanner
import com.venom.shahid.app.ui.components.VenomIcon
import com.venom.shahid.app.ui.components.formatTimestamp
import com.venom.shahid.app.ui.theme.VenomDanger

@Composable
fun VoiceAndCallsSection(vm: VenomViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = selectedTab, label = "voice_calls_tabs") { tab ->
                if (tab == 0) GeminiLiveVoiceTab(vm) else IncomingCallsTab(vm)
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { VenomIcon(R.drawable.ic_voice, "Voice") },
                label = { Text("Gemini Live Voice") }
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { VenomIcon(R.drawable.ic_phone, "Calls") },
                label = { Text("Incoming Calls") }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiLiveVoiceTab(vm: VenomViewModel) {
    val context = LocalContext.current
    val savedConfig by vm.voiceConfig.collectAsStateWithLifecycle()
    val liveState by vm.liveVoiceState.collectAsStateWithLifecycle()
    val isCallActive by vm.isCallActive.collectAsStateWithLifecycle()

    var apiKey by remember(savedConfig) { mutableStateOf(savedConfig.geminiApiKey) }
    var primaryModel by remember(savedConfig) { mutableStateOf(savedConfig.primaryModel) }
    var voiceName by remember(savedConfig) { mutableStateOf(savedConfig.voiceName) }
    var customVoiceId by remember(savedConfig) { mutableStateOf(savedConfig.customVoiceModelId) }
    var selectedLangs by remember(savedConfig) { mutableStateOf(savedConfig.languages) }
    var fallbackModel by remember(savedConfig) { mutableStateOf(savedConfig.fallbackModel) }
    var fallbackVoice by remember(savedConfig) { mutableStateOf(savedConfig.fallbackVoice) }
    var voicePickerOpen by remember { mutableStateOf(false) }

    val isRunning = liveState.status == LiveVoiceStatus.CONNECTED ||
        liveState.status == LiveVoiceStatus.CONNECTING ||
        liveState.status == LiveVoiceStatus.PAUSED_FOR_CALL

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Gemini Live Real-Time Voice", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (isCallActive) "Phone call active — AI voice paused" else liveState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (liveState.status == LiveVoiceStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = {
                        if (isRunning) vm.toggleLiveMic() else vm.startLiveVoice()
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(84.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (liveState.isMicActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    VenomIcon(
                        resId = if (liveState.isMicActive) R.drawable.ic_voice else R.drawable.ic_mic_off,
                        contentDescription = "Toggle Mic",
                        size = 34.dp,
                        tint = if (liveState.isMicActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { vm.startLiveVoice() },
                        enabled = !isRunning && !isCallActive,
                        modifier = Modifier.weight(1f)
                    ) { Text("Start") }
                    Button(
                        onClick = { vm.endLiveVoice() },
                        enabled = isRunning,
                        colors = ButtonDefaults.buttonColors(containerColor = VenomDanger),
                        modifier = Modifier.weight(1f)
                    ) { Text("End") }
                }

                if (liveState.status == LiveVoiceStatus.ERROR) {
                    ErrorBanner(liveState.statusMessage, onRetry = { vm.startLiveVoice() })
                }

                if (liveState.transcriptLines.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Live Transcript", style = MaterialTheme.typography.labelLarge)
                            liveState.transcriptLines.takeLast(6).forEach { line ->
                                Text(line, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Voice Configuration", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VenomIcon(R.drawable.ic_key, null, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Get free Gemini API key")
                }

                OutlinedTextField(
                    value = primaryModel,
                    onValueChange = { primaryModel = it },
                    label = { Text("Primary Live Model (BidiGenerateContent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedButton(onClick = { voicePickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Voice (30 HD Voices): $voiceName")
                    }
                    DropdownMenu(expanded = voicePickerOpen, onDismissRequest = { voicePickerOpen = false }) {
                        VenomPreferences.GEMINI_LIVE_VOICES.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(v) },
                                onClick = {
                                    voiceName = v
                                    voicePickerOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customVoiceId,
                    onValueChange = { customVoiceId = it },
                    label = { Text("Custom Voice Model ID (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Voice Languages", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VenomPreferences.SUPPORTED_LANGUAGES.forEach { lang ->
                        val selected = lang in selectedLangs
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedLangs = if (selected && selectedLangs.size > 1) {
                                    selectedLangs - lang
                                } else {
                                    selectedLangs + lang
                                }
                            },
                            label = { Text(lang) }
                        )
                    }
                }

                OutlinedTextField(
                    value = fallbackModel,
                    onValueChange = { fallbackModel = it },
                    label = { Text("Optional Fallback Live Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fallbackVoice,
                    onValueChange = { fallbackVoice = it },
                    label = { Text("Optional Fallback Voice") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        vm.saveVoiceConfig(
                            VoiceConfig(
                                geminiApiKey = apiKey,
                                primaryModel = primaryModel,
                                voiceName = voiceName,
                                customVoiceModelId = customVoiceId,
                                languages = selectedLangs,
                                fallbackModel = fallbackModel,
                                fallbackVoice = fallbackVoice
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Configuration")
                }
            }
        }
    }
}

@Composable
private fun IncomingCallsTab(vm: VenomViewModel) {
    val settings by vm.appSettings.collectAsStateWithLifecycle()
    val callLogs by vm.callAnnouncements.collectAsStateWithLifecycle()
    val isCallActive by vm.isCallActive.collectAsStateWithLifecycle()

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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Incoming Call Announcer", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Announce-only mode. Venom speaks the caller name or number via Text-to-Speech and NEVER answers, rejects, or ends calls.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.callAnnouncerEnabled,
                            onCheckedChange = { vm.setCallAnnouncerEnabled(it) }
                        )
                    }
                    Text(
                        text = if (isCallActive) "Call State: Active — AI mic & audio paused" else "Call State: Idle",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCallActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Text("Recent Call Announcements", style = MaterialTheme.typography.titleMedium)
        }

        if (callLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    iconRes = R.drawable.ic_phone,
                    title = "No Calls Announced Yet",
                    subtitle = "When an incoming call rings, Venom will announce the caller name (or number if unknown) and log it here."
                )
            }
        } else {
            items(callLogs, key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VenomIcon(R.drawable.ic_phone, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.callerLabel, style = MaterialTheme.typography.titleMedium)
                            Text(log.rawNumber, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatTimestamp(log.announcedAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
