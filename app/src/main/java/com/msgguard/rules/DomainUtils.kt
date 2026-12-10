package com.msgguard.rules

import java.text.Normalizer

/** Host / registrable-domain helpers and lookalike detection. Pure; never throws. */
object DomainUtils {
    /** Second-level suffixes where the registrable domain needs three labels. */
    private val multiLabelSuffixes = setOf(
        "com.tw", "gov.tw", "org.tw", "net.tw", "edu.tw", "idv.tw", "mil.tw",
        "game.tw", "ebiz.tw", "club.tw",
        "com.hk", "org.hk", "gov.hk", "com.cn", "gov.cn", "co.jp", "co.uk", "com.au",
    )

    /** Tokens scammers put in hostnames to look official. */
    private val officialTokens = listOf("gov", "tax", "post")

    private val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    /** Lowercased host of a URL (scheme optional), or null if none. Strips userinfo, port, trailing dot. */
    fun host(url: String): String? {
        var s = Normalizer.normalize(url.trim(), Normalizer.Form.NFKC)
        val schemeEnd = s.indexOf("://")
        if (schemeEnd >= 0) s = s.substring(schemeEnd + 3)
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringAfterLast('@')
        if (s.startsWith("[")) return null // IPv6 literal: not handled
        s = s.substringBefore(':').trimEnd('.').lowercase()
        return s.ifEmpty { null }
    }

    /** e.g. `www.etax.nat.gov.tw` -> `nat.gov.tw`, `a.b.example.top` -> `example.top`. IPs returned as-is. */
    fun registrableDomain(host: String): String {
        val h = host.lowercase().trimEnd('.')
        if (ipv4.matches(h)) return h
        val labels = h.split('.')
        if (labels.size <= 2) return h
        val lastTwo = labels.takeLast(2).joinToString(".")
        val take = if (lastTwo in multiLabelSuffixes) 3 else 2
        return labels.takeLast(take).joinToString(".")
    }

    fun isPunycode(host: String): Boolean =
        host.lowercase().split('.').any { it.startsWith("xn--") }

    /** True when [host] equals [domain] or is a subdomain of it. */
    fun isUnder(host: String, domain: String): Boolean {
        val h = host.lowercase().trimEnd('.')
        val d = domain.lowercase().trimEnd('.')
        return h == d || h.endsWith(".$d")
    }

    fun isAllowlisted(host: String, allowDomains: List<String>): Boolean =
        allowDomains.any { isUnder(host, it) }

    /**
     * Host imitates an official domain: not under any allowlisted domain, and either
     * carries a gov/tax/post token, or its registrable domain is within edit distance 2
     * of an allowlisted one (1 for short names, to avoid flagging e.g. cna.com.tw vs cht.com.tw).
     */
    fun isLookalike(host: String, allowDomains: List<String>): Boolean {
        val h = host.lowercase().trimEnd('.')
        if (isAllowlisted(h, allowDomains)) return false
        if (officialTokens.any { h.contains(it) }) return true
        val reg = registrableDomain(h)
        return allowDomains.any { allowed ->
            val a = allowed.lowercase()
            val nameLen = a.substringBefore('.').length
            val maxDist = if (nameLen < 5) 1 else 2
            val d = editDistance(reg, a)
            d in 1..maxDist
        }
    }

    internal fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }
}
