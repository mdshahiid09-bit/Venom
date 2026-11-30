package com.venom.shahid.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.venom.shahid.app.R
import com.venom.shahid.app.util.PermissionHelper

@Composable
fun BotIdentitySetupDialog(
    initialName: String,
    initialGender: String,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName.ifBlank { "Venom" }) }
    var gender by remember { mutableStateOf(initialGender.ifBlank { "Male" }) }
    val genders = listOf("Male", "Female", "Other")

    AlertDialog(
        onDismissRequest = {},
        shape = RoundedCornerShape(24.dp),
        icon = { VenomIcon(R.drawable.ic_venom_logo, null, size = 36.dp, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Set Up Your Bot Identity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Choose a custom name and gender for your assistant. Every WhatsApp reply will start with [BotName]: so contacts know who is replying.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bot Custom Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Bot Gender", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genders.forEach { option ->
                        FilterChip(
                            selected = gender == option,
                            onClick = { gender = option },
                            label = { Text(option) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim().ifBlank { "Venom" }, gender) }
            ) {
                Text("Continue")
            }
        }
    )
}

@Composable
fun StepByStepPermissionDialog(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val steps = remember { PermissionHelper.getOnboardingSteps(context) }
    var currentIndex by remember { mutableIntStateOf(0) }

    if (steps.isEmpty() || currentIndex >= steps.size) {
        onFinished()
        return
    }

    val currentStep = steps[currentIndex]

    val runtimeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (currentIndex + 1 < steps.size) currentIndex++ else onFinished()
    }

    AlertDialog(
        onDismissRequest = {},
        shape = RoundedCornerShape(24.dp),
        icon = {
            val iconRes = when (currentStep.id) {
                "microphone" -> R.drawable.ic_voice
                "calls" -> R.drawable.ic_phone
                "media" -> R.drawable.ic_attach_photo
                "notification_listener" -> R.drawable.ic_notification
                "battery" -> R.drawable.ic_battery
                else -> R.drawable.ic_shield_alert
            }
            VenomIcon(iconRes, null, size = 34.dp, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Permission ${currentIndex + 1} of ${steps.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(currentStep.title)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / steps.size.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    currentStep.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (currentIndex + 1 < steps.size) currentIndex++ else onFinished()
            }) {
                Text("Skip")
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    currentStep.id == "notification_listener" -> {
                        PermissionHelper.openNotificationListenerSettings(context)
                        if (currentIndex + 1 < steps.size) currentIndex++ else onFinished()
                    }
                    currentStep.id == "battery" -> {
                        PermissionHelper.openBatteryOptimizationSettings(context)
                        if (currentIndex + 1 < steps.size) currentIndex++ else onFinished()
                    }
                    currentStep.runtimePermissions.isNotEmpty() -> {
                        runtimeLauncher.launch(currentStep.runtimePermissions.toTypedArray())
                    }
                    else -> {
                        if (currentIndex + 1 < steps.size) currentIndex++ else onFinished()
                    }
                }
            }) {
                VenomIcon(R.drawable.ic_check, null, size = 18.dp)
                Spacer(Modifier.width(6.dp))
                Text("Grant")
            }
        }
    )
}
