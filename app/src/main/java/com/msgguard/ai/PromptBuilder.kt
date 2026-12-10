package com.msgguard.ai

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.rules.DomainUtils
import com.msgguard.rules.RuleReason
import com.msgguard.rules.RuleType
import com.msgguard.rules.UrlExtractor

/**
 * Builds the minimal AI input for one message. Pure; never throws.
 * Sends only the message body (phone numbers masked, <= [MAX_TEXT_CHARS]), its URLs and
 * matched rule reasons. Never sends the notification title (sender / contact name) or source app.
 */
object PromptBuilder {
    const val MAX_TEXT_CHARS = 1000
    const val MAX_URLS = 10
    const val MAX_URL_CHARS = 200
    const val PHONE_PLACEHOLDER = "[電話]"

    // Taiwan mobile (09xx-xxx-xxx, +886 9xx...) and landline (0x-xxxx-xxxx), not inside longer digit runs.
    private val phone = Regex(
        """(?<![\d+])(?:\+?886[-\s]?|0)(?:9\d{2}[-\s]?\d{3}[-\s]?\d{3}|[2-8]\d?[-\s]?\d{3,4}[-\s]?\d{4})(?!\d)""",
    )

    fun build(msg: IncomingMessage, prefilter: PrefilterResult): String {
        val text = maskPhones(msg.text).take(MAX_TEXT_CHARS)
        // URLs from the body only: the title may carry the sender and is never sent.
        val urls = (msg.urls + UrlExtractor.extract(msg.text)).distinct()
            .take(MAX_URLS)
            .map { it.take(MAX_URL_CHARS) }
        val sentHosts = urls.mapNotNull { DomainUtils.host(it) }.toSet()
        val reasons = prefilter.matchedRules
            .filter { rule ->
                val type = rule.substringBefore(':')
                // Domain rules only for hosts we actually send; keyword values come from rules.json.
                type == RuleType.KEYWORD || rule.substringAfter(':', "") in sentHosts
            }
            .map(RuleReason::of)
            .distinct()

        return buildString {
            append("訊息內容：\n").append(text)
            if (urls.isNotEmpty()) {
                append("\n\n訊息中的網址：")
                urls.forEach { append("\n- ").append(it) }
            }
            if (reasons.isNotEmpty()) {
                append("\n\n本機規則命中：")
                reasons.forEach { append("\n- ").append(it) }
            }
        }
    }

    fun maskPhones(text: String): String = phone.replace(text, PHONE_PLACEHOLDER)
}
