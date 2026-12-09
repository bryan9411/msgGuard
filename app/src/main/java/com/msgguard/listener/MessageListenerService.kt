package com.msgguard.listener

import android.content.pm.ApplicationInfo
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.msgguard.model.IncomingMessage
import java.security.MessageDigest

/**
 * Spike (T02): maps every posted notification to [IncomingMessage] and logs it.
 * Release builds log only source package + text length; full text only in debug builds.
 */
class MessageListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        Log.i(TAG, "listener connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val message = toIncomingMessage(sbn) ?: return
        if (isDebuggable()) {
            Log.d(TAG, "pkg=${message.sourcePackage} title=${message.title} text=${message.text}")
        } else {
            Log.i(TAG, "pkg=${message.sourcePackage} len=${message.text.length}")
        }
    }

    private fun toIncomingMessage(sbn: StatusBarNotification): IncomingMessage? {
        val extracted = NotificationTextExtractor.extract(sbn.notification)
        if (extracted.text.isEmpty()) return null
        return IncomingMessage(
            sourcePackage = sbn.packageName,
            title = extracted.title,
            text = extracted.text,
            urls = emptyList(), // URL extraction lands in T06
            postedAt = sbn.postTime,
            hash = sha256("${sbn.packageName}\u0000${extracted.text}"),
        )
    }

    private fun isDebuggable(): Boolean =
        applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())
            .joinToString("") { "%02x".format(it) }

    companion object {
        const val TAG = "MsgGuard"
    }
}
