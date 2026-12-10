package com.msgguard.rules

import java.text.Normalizer

/** Pulls URLs (with or without scheme) out of message text. Pure; never throws. */
object UrlExtractor {
    private const val URL_CHARS = """[A-Za-z0-9\-._~:/?#\[\]@!$&'()*+,;=%]"""
    private const val LABEL = """[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"""
    private const val TLD = """(?:[a-z]{2,63}|xn--[a-z0-9-]{2,59})"""

    private val withScheme = Regex("""https?://$URL_CHARS+""", RegexOption.IGNORE_CASE)

    // Not preceded by '@' (emails), '/' or another host char, so we don't match inside other tokens.
    private val withoutScheme = Regex(
        """(?<![@\w.\-/])(?:$LABEL\.)+$TLD(?::\d{1,5})?(?:/$URL_CHARS*)?(?![\w\-])""",
        RegexOption.IGNORE_CASE,
    )

    private const val TRAILING_PUNCT = ".,;:!?'\")]}"

    /** Distinct URLs in order of appearance, after full-width normalisation and trailing punctuation strip. */
    fun extract(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        // NFKC maps full-width letters/digits/symbols (ｇｏｖ．ｔｗ／) to ASCII.
        val normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
        val found = mutableListOf<Pair<Int, String>>()
        val covered = mutableListOf<IntRange>()

        for (m in withScheme.findAll(normalized)) {
            val url = stripTrailing(m.value)
            if (url.length > "https://".length) {
                found += m.range.first to url
                covered += m.range
            }
        }
        for (m in withoutScheme.findAll(normalized)) {
            if (covered.any { m.range.first in it }) continue
            found += m.range.first to stripTrailing(m.value)
        }
        return found.sortedBy { it.first }.map { it.second }.distinct()
    }

    private fun stripTrailing(url: String): String {
        var end = url.length
        while (end > 0 && url[end - 1] in TRAILING_PUNCT) {
            // Keep a closing paren that balances one inside the URL, e.g. wiki links.
            if (url[end - 1] == ')' && url.substring(0, end - 1).count { it == '(' } >
                url.substring(0, end - 1).count { it == ')' }
            ) break
            end--
        }
        return url.substring(0, end)
    }
}
