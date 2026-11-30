package com.venom.shahid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.venom.shahid.app.ui.VenomViewModel
import com.venom.shahid.app.ui.components.BotIdentitySetupDialog
import com.venom.shahid.app.ui.components.StepByStepPermissionDialog
import com.venom.shahid.app.ui.components.VenomIcon
import com.venom.shahid.app.ui.screens.ContactsAndSummariesSection
import com.venom.shahid.app.ui.screens.HomeAndChatSection
import com.venom.shahid.app.ui.screens.ProfileAndSettingsSection
import com.venom.shahid.app.ui.screens.VoiceAndCallsSection
import com.venom.shahid.app.ui.theme.VenomGradient
import com.venom.shahid.app.ui.theme.VenomTheme
import kotlinx.coroutines.launch

enum class DrawerSection(val title: String, val iconRes: Int) {
    HOME_CHAT("Home + Chat", R.drawable.ic_home),
    WHATSAPP_CONTACTS("WhatsApp Contacts + Summaries", R.drawable.ic_contacts),
    VOICE_CALLS("Voice + Calls", R.drawable.ic_voice),
    PROFILE_SETTINGS("Profile + Settings", R.drawable.ic_settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: VenomViewModel = viewModel()
            val settings by vm.appSettings.collectAsStateWithLifecycle()
            VenomTheme(themeMode = settings.themeMode) {
                VenomRootApp(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenomRootApp(vm: VenomViewModel) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val botIdentity by vm.botIdentity.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    var currentSection by remember { mutableStateOf(DrawerSection.HOME_CHAT) }
    var homeChatTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(snackbarMsg) {
        if (!snackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            vm.consumeSnackbar()
        }
    }

    if (!botIdentity.setupCompleted) {
        BotIdentitySetupDialog(
            initialName = botIdentity.botName,
            initialGender = botIdentity.botGender,
            onSave = { name, gender -> vm.saveBotIdentity(name, gender) }
        )
    } else if (!appSettings.onboardingPermissionsDone) {
        StepByStepPermissionDialog(
            onFinished = { vm.completePermissionOnboarding() }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(VenomGradient)
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VenomIcon(R.drawable.ic_venom_logo, null, size = 36.dp, tint = Color(0xFF002016))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = botIdentity.botName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFF002016)
                            )
                            Text(
                                text = if (appSettings.venomActive) "Status: Active" else "Status: Inactive",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF002016).copy(alpha = 0.85f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                DrawerSection.entries.forEach { section ->
                    NavigationDrawerItem(
                        label = { Text(section.title) },
                        selected = currentSection == section,
                        onClick = {
                            currentSection = section
                            scope.launch { drawerState.close() }
                        },
                        icon = { VenomIcon(section.iconRes, null, size = 22.dp) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(currentSection.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (appSettings.venomActive) "Venom Active" else "Venom Standby",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (appSettings.venomActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            VenomIcon(R.drawable.ic_menu, contentDescription = "Open menu")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentSection,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "section_switch"
                ) { section ->
                    when (section) {
                        DrawerSection.HOME_CHAT -> HomeAndChatSection(
                            vm = vm,
                            selectedTab = homeChatTab,
                            onSelectTab = { homeChatTab = it }
                        )
                        DrawerSection.WHATSAPP_CONTACTS -> ContactsAndSummariesSection(vm = vm)
                        DrawerSection.VOICE_CALLS -> VoiceAndCallsSection(vm = vm)
                        DrawerSection.PROFILE_SETTINGS -> ProfileAndSettingsSection(vm = vm)
                    }
                }
            }
        }
    }
}
