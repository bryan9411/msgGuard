package com.msgguard.listener

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.util.Log
import com.msgguard.BuildConfig
import com.msgguard.ai.AiClient
import com.msgguard.alerts.AlertStore
import com.msgguard.ai.OpenAiClient
import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.RuleSet
import com.msgguard.model.Verdict
import com.msgguard.notify.WarningNotifier
import com.msgguard.pipeline.Notifier
import com.msgguard.pipeline.ScanPipeline
import com.msgguard.rules.UrlExtractor
import com.msgguard.rules.prefilter
import com.msgguard.update.RuleRepository
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Shared path for real notifications and the debug fake-notification hook:
 * allowlist -> dedupe -> (background) prefilter -> [ScanPipeline] (AI, warning notification).
 */
object MessageHandler {
    private const val TAG = "MsgGuard"
    private const val RULES_ASSET = "rules.json"

    private val seen = SeenCache(200)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var pipeline: ScanPipeline? = null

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

        val appContext = context.applicationContext
        scope.launch {
            val ruleSet = loadRules(appContext) ?: return@launch
            val result = prefilter(message, ruleSet)
            log(appContext, message, result.matchedRules)
            val shown = pipeline(appContext).process(message, result)
            if (shown != null) Log.i(TAG, "warning shown level=${shown.level} source=${shown.source}")
        }
    }

    @Volatile
    private var alertStore: AlertStore? = null

    /** Process-wide store of today's warnings (read by the home screen). */
    fun alertStore(context: Context): AlertStore =
        alertStore ?: synchronized(this) {
            alertStore ?: AlertStore(java.io.File(context.applicationContext.filesDir, AlertStore.FILE_NAME))
                .also { alertStore = it }
        }

    private fun pipeline(context: Context): ScanPipeline =
        pipeline ?: ScanPipeline(
            LoggingAiClient(aiClient()),
            AndroidNotifier(context),
            alertStore(context)::add,
        ).also { pipeline = it }

    private fun aiClient(): AiClient {
        val key = BuildConfig.OPENAI_API_KEY
        if (key.isBlank()) {
            Log.w(TAG, "OPENAI_API_KEY missing: using rule verdicts only")
            return object : AiClient {
                override suspend fun judge(msg: IncomingMessage, prefilter: PrefilterResult): Verdict? = null
            }
        }
        return OpenAiClient(apiKey = key)
    }

    /** Logs every AI call (never the message text) so "normal SMS -> 0 AI calls" can be checked in logcat. */
    private class LoggingAiClient(private val delegate: AiClient) : AiClient {
        override suspend fun judge(msg: IncomingMessage, prefilter: PrefilterResult): Verdict? {
            val start = SystemClock.elapsedRealtime()
            Log.i(TAG, "ai call start")
            val verdict = delegate.judge(msg, prefilter)
            Log.i(TAG, "ai call done ms=${SystemClock.elapsedRealtime() - start} level=${verdict?.level ?: "null(fallback)"}")
            return verdict
        }
    }

    private class AndroidNotifier(private val context: Context) : Notifier {
        override fun show(msg: IncomingMessage, verdict: Verdict): Boolean {
            val shown = WarningNotifier.notify(
                context = context,
                id = msg.hash.hashCode(),
                sourceApp = AppAllowlist.displayName(msg.sourcePackage),
                reason = verdict.reason,
            )
            if (!shown) Log.w(TAG, "warning not shown: notification permission missing")
            return shown
        }
    }

    @Volatile
    private var ruleRepository: RuleRepository? = null

    /** Process-wide rules (bundled asset or newer daily download); shared with the update worker. */
    fun ruleRepository(context: Context): RuleRepository =
        ruleRepository ?: synchronized(this) {
            ruleRepository ?: run {
                val app = context.applicationContext
                RuleRepository(java.io.File(app.filesDir, RuleRepository.FILE_NAME)) { readBundledRules(app) }
            }.also { ruleRepository = it }
        }

    private fun loadRules(context: Context): RuleSet? =
        ruleRepository(context).current().also { if (it == null) Log.e(TAG, "no usable rules (bundled invalid)") }

    private fun readBundledRules(context: Context): String? =
        try {
            context.assets.open(RULES_ASSET).bufferedReader().use { it.readText() }
        } catch (e: java.io.IOException) {
            Log.e(TAG, "cannot read bundled rules", e)
            null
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
