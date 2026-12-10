package com.msgguard.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.msgguard.update.RuleUpdateWorker

/**
 * Debug-only: force one rules.json + blocklist-165.json download now.
 * adb shell am broadcast -n com.msgguard/.debug.DebugRuleUpdateReceiver
 */
class DebugRuleUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        RuleUpdateWorker.runNow(context)
    }
}
