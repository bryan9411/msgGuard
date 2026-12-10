package com.msgguard.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.msgguard.listener.MessageHandler

/**
 * Debug-only: feeds a fake notification through the same path as real ones.
 * adb shell am broadcast -n com.msgguard/.debug.DebugFakeNotificationReceiver \
 *   --es pkg jp.naver.line.android --es title 王小明 --es text '...'
 */
class DebugFakeNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra("pkg") ?: return
        MessageHandler.handle(
            context = context,
            sourcePackage = pkg,
            title = intent.getStringExtra("title").orEmpty(),
            text = intent.getStringExtra("text").orEmpty(),
            postedAt = System.currentTimeMillis(),
        )
    }
}
