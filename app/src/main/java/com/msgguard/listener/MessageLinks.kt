package com.msgguard.listener

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.os.Build

/**
 * Where each warned message can be opened: the tap action of its original notification, which for chat
 * apps opens that conversation. Memory only (a PendingIntent cannot be saved), so it is lost when the
 * process restarts; [open] then falls back to the source app's main screen.
 */
object MessageLinks {
    enum class Result { MESSAGE, APP_ONLY, FAILED }

    private const val MAX = 50

    private val links = object : LinkedHashMap<Long, PendingIntent>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, PendingIntent>) = size > MAX
    }

    fun remember(alertId: Long, intent: PendingIntent) = synchronized(links) { links[alertId] = intent }

    fun open(context: Context, alertId: Long, sourceApp: String): Result {
        val link = synchronized(links) { links[alertId] }
        if (link != null) {
            try {
                link.send(context, 0, null, null, null, null, senderOptions())
                return Result.MESSAGE
            } catch (_: PendingIntent.CanceledException) {
                synchronized(links) { links.remove(alertId) }
            }
        }
        val launch = context.packageManager.getLaunchIntentForPackage(sourceApp) ?: return Result.FAILED
        return try {
            context.startActivity(launch)
            Result.APP_ONLY
        } catch (_: ActivityNotFoundException) {
            Result.FAILED
        }
    }

    /** Android 14+: the sender must lend its visible state or the activity start is blocked. */
    private fun senderOptions() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else {
            null
        }
}
