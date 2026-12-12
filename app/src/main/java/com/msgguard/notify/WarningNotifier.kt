package com.msgguard.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.app.Notification
import com.msgguard.MainActivity
import com.msgguard.R

/** Posts the high-importance "possible scam" warning. Never includes the message text. */
object WarningNotifier {
    private const val CHANNEL_ID = "scam_warning"
    const val TITLE = "⚠️ 可能是詐騙訊息"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "詐騙警示", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "收到可疑訊息時提醒"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Returns false when notifications are not allowed (permission missing or disabled). */
    fun notify(context: Context, id: Int, sourceApp: String, reason: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val body = "來自 $sourceApp：$reason"
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val builder = Notification.Builder(context, CHANNEL_ID)
        // The reason may name the scam domain; without this Android adds an "Open link" button for it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) builder.setAllowSystemGeneratedContextualActions(false)
        val notification = builder
            .setSmallIcon(R.drawable.ic_stat_warning)
            .setColor(context.getColor(R.color.alarm))
            .setContentTitle(TITLE)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setCategory(Notification.CATEGORY_MESSAGE)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
        return true
    }
}
