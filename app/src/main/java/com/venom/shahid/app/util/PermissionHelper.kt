package com.venom.shahid.app.util

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.venom.shahid.app.service.WhatsAppAutoReplyService

data class PermissionStatusItem(
    val id: String,
    val title: String,
    val description: String,
    val granted: Boolean,
    val isSystemSetting: Boolean = false,
    val runtimePermissions: List<String> = emptyList()
)

object PermissionHelper {

    fun isGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, WhatsAppAutoReplyService::class.java).flattenToString()
        return enabledListeners.split(":").any {
            it.equals(expected, ignoreCase = true) || it.contains(context.packageName)
        }
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = runCatching {
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }.getOrElse {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun mediaPermissions(): List<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun callPermissions(): List<String> = listOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS
    )

    fun getAllPermissionStatuses(context: Context): List<PermissionStatusItem> {
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else true

        val mediaPerms = mediaPermissions()
        val mediaGranted = mediaPerms.all { isGranted(context, it) }

        val callPerms = callPermissions()
        val callGranted = callPerms.all { isGranted(context, it) }

        return listOf(
            PermissionStatusItem(
                id = "network",
                title = "Internet & Network State",
                description = "Required for Gemini Live voice, AI chat, model fetching, and image generation.",
                granted = isGranted(context, Manifest.permission.INTERNET) &&
                    isGranted(context, Manifest.permission.ACCESS_NETWORK_STATE) &&
                    isGranted(context, Manifest.permission.ACCESS_WIFI_STATE),
                isSystemSetting = false
            ),
            PermissionStatusItem(
                id = "notifications",
                title = "Post Notifications",
                description = "Shows persistent live voice controls and instant fraud safety alerts.",
                granted = notifGranted,
                runtimePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else emptyList()
            ),
            PermissionStatusItem(
                id = "microphone",
                title = "Microphone (Voice & Foreground Service)",
                description = "Used exclusively during active Gemini Live real-time voice conversations.",
                granted = isGranted(context, Manifest.permission.RECORD_AUDIO),
                runtimePermissions = listOf(Manifest.permission.RECORD_AUDIO)
            ),
            PermissionStatusItem(
                id = "calls",
                title = "Phone State, Call Log & Contacts",
                description = "Announces incoming caller names via speech and pauses AI audio during active calls.",
                granted = callGranted,
                runtimePermissions = callPerms
            ),
            PermissionStatusItem(
                id = "media",
                title = "Photos & Media Access",
                description = "Allows attaching photos for AI vision analysis and saving generated images.",
                granted = mediaGranted,
                runtimePermissions = mediaPerms
            ),
            PermissionStatusItem(
                id = "notification_listener",
                title = "Notification Access (WhatsApp)",
                description = "Reads incoming WhatsApp notifications to auto-reply to Favourite contacts only.",
                granted = isNotificationListenerEnabled(context),
                isSystemSetting = true
            ),
            PermissionStatusItem(
                id = "battery",
                title = "Battery Optimization Exemption",
                description = "Keeps Venom's WhatsApp assistant and live voice service running reliably in background.",
                granted = isBatteryOptimizationIgnored(context),
                isSystemSetting = true
            )
        )
    }

    fun getOnboardingSteps(context: Context): List<PermissionStatusItem> {
        return getAllPermissionStatuses(context).filter { it.id != "network" }
    }
}
