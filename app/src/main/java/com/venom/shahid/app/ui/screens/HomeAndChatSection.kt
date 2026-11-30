package com.venom.shahid.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.venom.shahid.app.R
import com.venom.shahid.app.data.local.ChatMessageEntity
import com.venom.shahid.app.data.local.DownloadItemEntity
import com.venom.shahid.app.data.prefs.AiProviderPreset
import com.venom.shahid.app.data.prefs.ProviderConfig
import com.venom.shahid.app.ui.AsyncStatus
import com.venom.shahid.app.ui.VenomViewModel
import com.venom.shahid.app.ui.components.EmptyStateCard
import com.venom.shahid.app.ui.components.ErrorBanner
import com.venom.shahid.app.ui.components.ShimmerLoadingCard
import com.venom.shahid.app.ui.components.VenomIcon
import com.venom.shahid.app.ui.components.formatTimestamp
import com.venom.shahid.app.ui.theme.VenomDanger
import com.venom.shahid.app.ui.theme.VenomGradient

@Composable
fun HomeAndChatSection(
    vm: VenomViewModel,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(targetState = selectedTab, label = "home_chat_tabs") { tab ->
                when (tab) {
                    0 -> HomeDashboardTab(vm = vm, onOpenChat = { onSelectTab(1) })
                    1 -> ChatTab(vm = vm, onOpenDownloads = { onSelectTab(2) })
                    else -> DownloadsTab(vm = vm)
                }
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                icon = { VenomIcon(R.drawable.ic_home, "Home") },
                label = { Text("Home") }
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                icon = { VenomIcon(R.drawable.ic_chat, "Chat") },
                label = { Text("Chat") }
            )
            NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { onSelectTab(2) },
                icon = { VenomIcon(R.drawable.ic_download, "Downloads") },
                label = { Text("Downloads") }
            )
        }
    }
}

@Composable
private fun HomeDashboardTab(
    vm: VenomViewModel,
    onOpenChat: () -> Unit
) {
    val settings by vm.appSettings.collectAsStateWithLifecycle()
    val identity by vm.botIdentity.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val alerts by vm.recentSafetyAlerts.collectAsStateWithLifecycle()
    val isCallActive by vm.isCallActive.collectAsStateWithLifecycle()

    val pulseTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(152.dp)
                .scale(if (settings.venomActive) pulseScale else 1f)
                .clip(CircleShape)
                .background(
                    if (settings.venomActive) VenomGradient
                    else androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            VenomIcon(
                resId = R.drawable.ic_venom_logo,
                contentDescription = "Venom Status",
                size = 68.dp,
                tint = if (settings.venomActive) Color(0xFF002016) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = "${identity.botName} is ${if (settings.venomActive) "Active" else "Inactive"}",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = if (isCallActive) {
                "Phone call detected — AI audio and mic are paused."
            } else if (settings.venomActive) {
                "Monitoring Favourite WhatsApp chats, fraud protection, and incoming call announcements."
            } else {
                "Tap Start to activate Venom background protection and assistant services."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = { vm.toggleVenomAssistant() },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (settings.venomActive) VenomDanger else MaterialTheme.colorScheme.primary
            )
        ) {
            VenomIcon(R.drawable.ic_power, null, size = 22.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (settings.venomActive) "End Venom Session" else "Start Venom",
                style = MaterialTheme.typography.titleMedium
            )
        }

        OutlinedButton(
            onClick = onOpenChat,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            VenomIcon(R.drawable.ic_chat, null, size = 20.dp)
            Spacer(Modifier.width(10.dp))
            Text("Open AI Chat (Text, Vision & Image Gen)")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatusStatCard(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_star,
                label = "Favourite Contacts",
                value = contacts.count { it.isFavourite }.toString()
            )
            StatusStatCard(
                modifier = Modifier.weight(1f),
                icon = R.drawable.ic_shield_alert,
                label = "Safety Alerts",
                value = alerts.size.toString()
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Active Configuration", style = MaterialTheme.typography.titleMedium)
                Text("Chat & WhatsApp Provider: ${settings.activeProvider.displayName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("WhatsApp Auto-Reply: ${if (settings.whatsAppAutoReplyEnabled) "Enabled" else "Paused"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Call Announcer: ${if (settings.callAnnouncerEnabled) "Enabled (Announce Only)" else "Off"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Global Long-Term Memory: ${if (settings.globalLongTermMemory) "On" else "Off"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatusStatCard(
    modifier: Modifier,
    icon: Int,
    label: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            VenomIcon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ChatTab(
    vm: VenomViewModel,
    onOpenDownloads: () -> Unit
) {
    val settings by vm.appSettings.collectAsStateWithLifecycle()
    val messages by vm.chatMessages.collectAsStateWithLifecycle()
    val chatStatus by vm.chatStatus.collectAsStateWithLifecycle()
    val fetchedModels by vm.fetchedModels.collectAsStateWithLifecycle()
    val fetchStatus by vm.modelsFetchStatus.collectAsStateWithLifecycle()

    var showConfigPanel by remember { mutableStateOf(false) }
    var selectedPreset by remember(settings.activeProvider) { mutableStateOf(settings.activeProvider) }
    val savedConfig by vm.observeProviderConfig(selectedPreset).collectAsStateWithLifecycle(
        initialValue = ProviderConfig(selectedPreset)
    )

    var apiKey by remember(savedConfig) { mutableStateOf(savedConfig.apiKey) }
    var baseUrl by remember(savedConfig) { mutableStateOf(savedConfig.baseUrl) }
    var modelId by remember(savedConfig) { mutableStateOf(savedConfig.modelId) }
    var customModel by remember(savedConfig) { mutableStateOf(savedConfig.customModelName) }
    var modelsMenuExpanded by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var imageGenMode by remember { mutableStateOf(false) }
    var fullScreenImage by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) attachedUri = uri }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilterChip(
                selected = showConfigPanel,
                onClick = { showConfigPanel = !showConfigPanel },
                label = { Text("Provider: ${settings.activeProvider.displayName}") },
                leadingIcon = { VenomIcon(R.drawable.ic_key, null, size = 16.dp) }
            )
            Row {
                IconButton(onClick = onOpenDownloads) {
                    VenomIcon(R.drawable.ic_download, "Downloads")
                }
                IconButton(onClick = { vm.clearChatHistory() }) {
                    VenomIcon(R.drawable.ic_delete, "Clear Chat")
                }
            }
        }

        AnimatedVisibility(visible = showConfigPanel) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState())
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("AI Provider Configuration", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AiProviderPreset.entries) { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = { selectedPreset = preset },
                                label = { Text(preset.displayName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = modelId,
                                onValueChange = { modelId = it },
                                label = { Text("Model ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            DropdownMenu(
                                expanded = modelsMenuExpanded && fetchedModels.isNotEmpty(),
                                onDismissRequest = { modelsMenuExpanded = false }
                            ) {
                                fetchedModels.take(40).forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m) },
                                        onClick = {
                                            modelId = m
                                            modelsMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = {
                            vm.fetchModels(ProviderConfig(selectedPreset, apiKey, baseUrl, modelId, customModel))
                            modelsMenuExpanded = true
                        }) {
                            Text("Fetch models")
                        }
                    }

                    when (val st = fetchStatus) {
                        is AsyncStatus.Loading -> ShimmerLoadingCard(height = 32.dp)
                        is AsyncStatus.Error -> ErrorBanner(st.message)
                        is AsyncStatus.Success -> Text(st.message, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        AsyncStatus.Idle -> {}
                    }

                    OutlinedTextField(
                        value = customModel,
                        onValueChange = { customModel = it },
                        label = { Text("Custom Model Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            vm.saveProviderConfig(ProviderConfig(selectedPreset, apiKey, baseUrl, modelId, customModel))
                            showConfigPanel = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Configuration")
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        iconRes = R.drawable.ic_chat,
                        title = "Start a Conversation",
                        subtitle = "Configure Gemini, Groq, OpenRouter, or a Custom OpenAI-compatible provider above, then chat, upload a photo for analysis, or toggle Image Generation.",
                        actionLabel = "Configure Provider",
                        onAction = { showConfigPanel = true }
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            msg = msg,
                            onViewImage = { fullScreenImage = it },
                            onDownloadImage = { vm.downloadImage(it) }
                        )
                    }
                    if (chatStatus is AsyncStatus.Loading) {
                        item { ShimmerLoadingCard(height = 68.dp) }
                    }
                }
            }
        }

        if (attachedUri != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = attachedUri,
                    contentDescription = "Attached preview",
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
                Text("Photo attached for vision analysis", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { attachedUri = null }) {
                    VenomIcon(R.drawable.ic_close, "Remove photo", size = 18.dp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                VenomIcon(R.drawable.ic_attach_photo, "Attach photo", tint = MaterialTheme.colorScheme.secondary)
            }
            IconButton(onClick = { imageGenMode = !imageGenMode }) {
                VenomIcon(
                    R.drawable.ic_image_gen,
                    "Toggle image generation",
                    tint = if (imageGenMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(if (imageGenMode) "Describe image to generate..." else "Ask Venom anything...") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                shape = RoundedCornerShape(16.dp)
            )
            IconButton(
                onClick = {
                    val toSend = inputText
                    val img = attachedUri
                    inputText = ""
                    attachedUri = null
                    vm.sendChatMessage(toSend, img, imageGenMode)
                },
                enabled = chatStatus !is AsyncStatus.Loading
            ) {
                VenomIcon(R.drawable.ic_send, "Send", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }

    if (fullScreenImage != null) {
        Dialog(onDismissRequest = { fullScreenImage = null }) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = fullScreenImage,
                        contentDescription = "Full image",
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { vm.downloadImage(fullScreenImage!!) }) {
                            VenomIcon(R.drawable.ic_download, null, size = 18.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Download")
                        }
                        TextButton(onClick = { fullScreenImage = null }) { Text("Close") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    msg: ChatMessageEntity,
    onViewImage: (String) -> Unit,
    onDownloadImage: (String) -> Unit
) {
    val isUser = msg.role == "user"
    val isError = msg.role == "error"
    val bubbleColor = when {
        isUser -> MaterialTheme.colorScheme.primaryContainer
        isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surface
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!msg.attachedImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = msg.attachedImageUri,
                        contentDescription = "Uploaded photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onViewImage(msg.attachedImageUri) },
                        contentScale = ContentScale.Crop
                    )
                }
                if (msg.content.isNotBlank()) {
                    Text(
                        text = msg.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!msg.generatedImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = msg.generatedImageUrl,
                        contentDescription = "Generated image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onViewImage(msg.generatedImageUrl) },
                        contentScale = ContentScale.Crop
                    )
                    OutlinedButton(onClick = { onDownloadImage(msg.generatedImageUrl) }) {
                        VenomIcon(R.drawable.ic_download, null, size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Download to Gallery")
                    }
                }
                Text(
                    text = "${msg.providerUsed} • ${formatTimestamp(msg.timestamp)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DownloadsTab(vm: VenomViewModel) {
    val downloads by vm.downloads.collectAsStateWithLifecycle()

    if (downloads.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                iconRes = R.drawable.ic_download,
                title = "No Downloads Yet",
                subtitle = "Images you download from Chat will appear here with live progress and Gallery/Downloads status."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(downloads, key = { it.id }) { item: DownloadItemEntity ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VenomIcon(R.drawable.ic_download, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(item.fileName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.deleteDownloadRecord(item.id) }) {
                            VenomIcon(R.drawable.ic_delete, "Remove")
                        }
                    }
                    when (item.status) {
                        "IN_PROGRESS" -> {
                            LinearProgressIndicator(progress = { item.progress / 100f }, modifier = Modifier.fillMaxWidth())
                            Text("Downloading... ${item.progress}%", style = MaterialTheme.typography.labelMedium)
                        }
                        "COMPLETED" -> {
                            Text("Completed • Saved to Gallery/Downloads", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        else -> {
                            ErrorBanner(item.errorMessage.ifBlank { "Download failed" }, onRetry = { vm.downloadImage(item.sourceUrl) })
                        }
                    }
                    Text(formatTimestamp(item.timestamp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
