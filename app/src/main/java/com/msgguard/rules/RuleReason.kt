package com.msgguard.rules

/** Maps matched rule ids (see [RuleType]) to short zh-TW reasons for notifications. */
object RuleReason {
    fun of(rule: String): String {
        val type = rule.substringBefore(':')
        val value = rule.substringAfter(':', "")
        return when (type) {
            RuleType.BLOCK_DOMAIN -> "網址 $value 已列入詐騙網址名單"
            RuleType.LOOKALIKE -> "網址 $value 疑似仿冒官方網站"
            RuleType.RISKY_TLD -> "網址 $value 使用詐騙常見網域"
            RuleType.SHORTENER -> "使用縮網址 $value 隱藏真實網址"
            RuleType.KEYWORD -> "含詐騙常見用語「$value」"
            else -> "符合可疑訊息規則"
        }
    }

    /** First [max] distinct reasons joined for a notification body. */
    fun summarize(rules: List<String>, max: Int = 2): String =
        rules.map(::of).distinct().take(max).joinToString("；")
}
