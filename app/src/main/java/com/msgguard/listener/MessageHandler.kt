package com.msgguard.listener

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.msgguard.model.IncomingMessage
import com.msgguard.model.RuleSet
import com.msgguard.notify.WarningNotifier
import com.msgguard.rules.RuleReason
import com.msgguard.rules.UrlExtractor
import com.msgguard.rules.prefilter
import java.security.MessageDigest

/**
 * Shared path for real notifications and the debug fake-notification hook:
 * allowlist -> dedupe -> prefilter -> warning notification.
 */
object MessageHandler {
    private const val TAG = "MsgGuard"
    private const val RULES_ASSET = "rules.json"

    private val seen = SeenCache(200)

    @Volatile
    private var rules: RuleSet? = null

    fun handle(context: Context, sourcePackage: String, title: String, text: String, postedAt: Long) {
        if (sourcePackage == context.packageName) return
        if (!AppAllowlist.isAllowed(sourcePackage)) return
        if (text.isBlank()) return

        val message = IncomingMessage(
            sourcePackage = sourcePackage,
            title = title,
            text = text,
            urls = UrlExtractor.extract(text),
            postedAt = postedAt,
            hash = sha256("$sourcePackage\u0000$text"),
        )
        if (!seen.markSeen(message.hash)) return

        val ruleSet = loadRules(context) ?: return
        val result = prefilter(message, ruleSet)
        log(context, message, result.matchedRules)
        if (!result.flagged) return

        val shown = WarningNotifier.notify(
            context = context,
            id = message.hash.hashCode(),
            sourceApp = AppAllowlist.displayName(sourcePackage),
            reason = RuleReason.summarize(result.matchedRules),
        )
        if (!shown) Log.w(TAG, "warning not shown: notification permission missing")
    }

    private fun loadRules(context: Context): RuleSet? {
        rules?.let { return it }
        val loaded = try {
            context.assets.open(RULES_ASSET).bufferedReader().use { RuleSet.parse(it.readText()) }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "cannot read bundled rules", e)
            null
        }
        if (loaded == null) Log.e(TAG, "bundled rules invalid")
        rules = loaded
        return loaded
    }

    /** Release builds never log message text. */
    private fun log(context: Context, message: IncomingMessage, matched: List<String>) {
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (debuggable) {
            Log.d(TAG, "pkg=${message.sourcePackage} title=${message.title} text=${message.text} matched=$matched")
        } else {
            Log.i(TAG, "pkg=${message.sourcePackage} len=${message.text.length} flagged=${matched.isNotEmpty()}")
        }
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
