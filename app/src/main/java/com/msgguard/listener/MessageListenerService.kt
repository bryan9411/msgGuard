package com.msgguard.listener

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.msgguard.update.RuleUpdateWorker

/** Feeds posted notifications from allowlisted apps into [MessageHandler], which runs the scan pipeline on a background coroutine. */
class MessageListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        Log.i(TAG, "listener connected")
        // Also scheduled here so updates run after a reboot even if the app is never opened.
        RuleUpdateWorker.schedule(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        if (!AppAllowlist.isAllowed(sbn.packageName)) return
        // Skip status/progress notifications (e.g. "Messages is doing work in the background") and group summaries.
        if (sbn.isOngoing) return
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extracted = NotificationTextExtractor.extract(sbn.notification)
        MessageHandler.handle(
            this, sbn.packageName, extracted.title, extracted.text, sbn.postTime, sbn.notification.contentIntent,
        )
    }

    companion object {
        const val TAG = "MsgGuard"
    }
}
