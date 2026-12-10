package com.msgguard.rules

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import com.msgguard.model.RuleSet
import java.text.Normalizer

/** Rule ids in [PrefilterResult.matchedRules] are "<type>:<value>", e.g. "keyword:退稅通知". */
object RuleType {
    const val BLOCK_DOMAIN = "block"
    const val LOOKALIKE = "lookalike"
    const val RISKY_TLD = "riskyTld"
    const val SHORTENER = "shortener"
    const val KEYWORD = "keyword"
}

/**
 * On-device check deciding whether a message is worth sending to AI. Pure; never throws.
 * URLs come from [IncomingMessage.urls] plus any found in title/text.
 */
fun prefilter(msg: IncomingMessage, rules: RuleSet): PrefilterResult {
    val content = Normalizer.normalize("${msg.title}\n${msg.text}", Normalizer.Form.NFKC)
    val urls = (msg.urls + UrlExtractor.extract(content)).distinct()
    val hosts = urls.mapNotNull { DomainUtils.host(it) }.distinct()

    val matched = linkedSetOf<String>()
    var allAllowlisted = hosts.isNotEmpty()

    for (host in hosts) {
        if (DomainUtils.isAllowlisted(host, rules.allowDomains)) continue
        allAllowlisted = false
        if (isBlocked(host, rules.blockDomainSet)) {
            matched += "${RuleType.BLOCK_DOMAIN}:$host"
        }
        if (DomainUtils.isLookalike(host, rules.allowDomains) || DomainUtils.isPunycode(host)) {
            matched += "${RuleType.LOOKALIKE}:$host"
        }
        if (host.substringAfterLast('.') in rules.riskyTlds) {
            matched += "${RuleType.RISKY_TLD}:$host"
        }
        if (rules.shortenerDomains.any { DomainUtils.isUnder(host, it) }) {
            matched += "${RuleType.SHORTENER}:$host"
        }
    }

    val lowered = content.lowercase()
    for (kw in rules.keywords) {
        val k = Normalizer.normalize(kw, Normalizer.Form.NFKC).lowercase()
        if (k.isNotEmpty() && lowered.contains(k)) matched += "${RuleType.KEYWORD}:$kw"
    }

    return PrefilterResult(
        flagged = matched.isNotEmpty(),
        matchedRules = matched.toList(),
        allUrlsAllowlisted = allAllowlisted,
    )
}

/** True when [host] or any of its parent domains is in [blocked]. */
private fun isBlocked(host: String, blocked: Set<String>): Boolean {
    var h = host.lowercase().trimEnd('.')
    while (h.isNotEmpty()) {
        if (h in blocked) return true
        val dot = h.indexOf('.')
        if (dot < 0) return false
        h = h.substring(dot + 1)
    }
    return false
}
