package com.msgguard.ai

/** Pure helpers for the OpenAI key the user pastes on the device. */
object ApiKey {
    private val format = Regex("""sk-[A-Za-z0-9_\-]{16,}""")

    /** Strips whitespace / line breaks a paste may carry; null when it does not look like an OpenAI key. */
    fun normalize(input: String): String? {
        val key = input.filterNot { it.isWhitespace() }
        return key.takeIf { format.matches(it) }
    }

    /** Shows only the prefix and last 4 chars, e.g. "sk-…abcd". */
    fun mask(key: String): String = "sk-…" + key.takeLast(4)
}
