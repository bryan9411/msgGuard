package com.msgguard.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.msgguard.listener.MessageListenerService

/** Snapshot of the four things the app needs before it can protect the user. */
data class PermissionStatus(
    val listenerEnabled: Boolean,
    val notificationsAllowed: Boolean,
    val overlayAllowed: Boolean,
    val batteryUnrestricted: Boolean,
) {
    val allGranted: Boolean
        get() = listenerEnabled && notificationsAllowed && overlayAllowed && batteryUnrestricted

    companion object {
        fun read(context: Context): PermissionStatus = PermissionStatus(
            listenerEnabled = isListenerEnabled(context),
            notificationsAllowed = areNotificationsAllowed(context),
            overlayAllowed = Settings.canDrawOverlays(context),
            batteryUnrestricted = context.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(context.packageName),
        )

        fun listenerComponent(context: Context): ComponentName =
            ComponentName(context, MessageListenerService::class.java)

        private fun isListenerEnabled(context: Context): Boolean {
            val component = listenerComponent(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                return context.getSystemService(NotificationManager::class.java)
                    .isNotificationListenerAccessGranted(component)
            }
            val enabled = Settings.Secure.getString(
                context.contentResolver, "enabled_notification_listeners",
            ) ?: return false
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == component }
        }

        private fun areNotificationsAllowed(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) return false
            return context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        }
    }
}
