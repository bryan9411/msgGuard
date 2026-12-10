package com.msgguard.bubble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import com.msgguard.MainActivity
import com.msgguard.R
import com.msgguard.listener.MessageHandler
import com.msgguard.ui.PermissionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the bubble on screen and the "protection on" notification posted.
 * Watches the notification-listener setting so the bubble turns grey as soon as access is revoked,
 * and today's alerts so the badge count follows new warnings and resets on a new day.
 */
class BubbleService : Service() {
    private var bubble: BubbleView? = null
    private val handler = Handler(Looper.getMainLooper())

    private val listenerObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) = refreshStatus()
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // DATE_CHANGED fires at midnight; TIME_SET/TIMEZONE_CHANGED when the user changes the clock.
    private val dayReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            MessageHandler.alertStore(context).today()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        goForeground(PermissionStatus.read(this).listenerEnabled)
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(ENABLED_LISTENERS), false, listenerObserver,
        )
        registerReceiver(
            dayReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "overlay permission missing; bubble not shown")
            stopSelf()
            return START_NOT_STICKY
        }
        if (bubble == null) showBubble()
        refreshStatus()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        bubble?.refit()
    }

    override fun onDestroy() {
        contentResolver.unregisterContentObserver(listenerObserver)
        unregisterReceiver(dayReceiver)
        scope.cancel()
        bubble?.detach()
        bubble = null
        super.onDestroy()
    }

    private fun showBubble() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val view = BubbleView(
            context = this,
            onTap = ::openApp,
            onMoved = { x, y -> prefs.edit().putInt(KEY_X, x).putInt(KEY_Y, y).apply() },
        )
        // First run: right edge, a third of the way down.
        val metrics = resources.displayMetrics
        view.attach(
            prefs.getInt(KEY_X, metrics.widthPixels),
            prefs.getInt(KEY_Y, (metrics.heightPixels * 0.35f).toInt()),
        )
        bubble = view
        val store = MessageHandler.alertStore(this)
        store.today()
        scope.launch { store.alerts.collect { view.alertCount = it.size } }
    }

    private fun refreshStatus() {
        val protecting = PermissionStatus.read(this).listenerEnabled
        bubble?.protecting = protecting
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(protecting))
    }

    private fun openApp() {
        // Holding SYSTEM_ALERT_WINDOW exempts this from background activity-start limits.
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
        )
    }

    private fun goForeground(protecting: Boolean) {
        val notification = buildNotification(protecting)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(protecting: Boolean): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(getString(if (protecting) R.string.protection_on_title else R.string.protection_off_title))
            .setContentText(getString(if (protecting) R.string.protection_on_text else R.string.protection_off_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, getString(R.string.protection_channel_name), NotificationManager.IMPORTANCE_LOW,
        ).apply { setShowBadge(false) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "MsgGuard"
        private const val CHANNEL_ID = "protection_status"
        private const val NOTIFICATION_ID = 1
        private const val ENABLED_LISTENERS = "enabled_notification_listeners"
        private const val PREFS = "bubble"
        private const val KEY_X = "x"
        private const val KEY_Y = "y"

        /** Starts (or refreshes) the bubble. Safe to call repeatedly; no-op without overlay permission. */
        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            context.startForegroundService(Intent(context, BubbleService::class.java))
        }
    }
}
