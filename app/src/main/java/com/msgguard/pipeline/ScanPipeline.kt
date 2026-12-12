package com.msgguard.pipeline

import com.msgguard.ai.AiClient
import com.msgguard.model.AlertRecord
import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.Verdict
import com.msgguard.model.VerdictLevel
import com.msgguard.model.VerdictSource
import com.msgguard.rules.DomainUtils
import com.msgguard.rules.RuleReason
import com.msgguard.rules.RuleType

/** Shows the scam warning for a verdict. Returns false when it could not be shown. */
fun interface Notifier {
    fun show(msg: IncomingMessage, verdict: Verdict): Boolean
}

/** Saves a shown warning (e.g. to [com.msgguard.alerts.AlertStore]). */
fun interface AlertRecorder {
    fun record(alert: AlertRecord)
}

/**
 * prefilter result -> AI -> notify. Only flagged messages reach the AI; the AI decides the final
 * warning, and the rule verdict (SUSPICIOUS) is used when the AI gives no answer.
 */
class ScanPipeline(
    private val ai: AiClient,
    private val notifier: Notifier,
    private val recorder: AlertRecorder = AlertRecorder {},
) {
    /** Returns the verdict that was shown, or null when no warning was shown. */
    suspend fun process(msg: IncomingMessage, prefilter: PrefilterResult): Verdict? {
        if (!prefilter.flagged) return null
        if (prefilter.allUrlsAllowlisted && prefilter.matchedRules.none { it.startsWith("${RuleType.KEYWORD}:") }) {
            return null
        }

        val verdict = ai.judge(msg, prefilter) ?: Verdict(
            level = VerdictLevel.SUSPICIOUS,
            reason = RuleReason.summarize(prefilter.matchedRules),
            source = VerdictSource.RULE,
        )
        if (verdict.level == VerdictLevel.SAFE) return null

        if (!notifier.show(msg, verdict)) return null
        recorder.record(toAlert(msg, verdict))
        return verdict
    }

    /** No message text: only app, time, verdict and the first URL's registrable domain. */
    private fun toAlert(msg: IncomingMessage, verdict: Verdict) = AlertRecord(
        id = alertId(msg.hash),
        sourceApp = msg.sourcePackage,
        time = msg.postedAt,
        level = verdict.level,
        reason = verdict.reason,
        domain = msg.urls.firstNotNullOfOrNull(DomainUtils::host)?.let(DomainUtils::registrableDomain),
    )

    companion object {
        /** Id of the [AlertRecord] made from the message with this [hash]. */
        fun alertId(hash: String): Long = hash.take(15).toLongOrNull(16) ?: hash.hashCode().toLong()
    }
}
