package com.msgguard.ai

import com.msgguard.model.IncomingMessage
import com.msgguard.model.PrefilterResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {
    private fun msg(text: String, title: String = "王小明 0912-345-678", urls: List<String> = emptyList()) =
        IncomingMessage(
            sourcePackage = "com.google.android.apps.messaging",
            title = title,
            text = text,
            urls = urls,
            postedAt = 0L,
            hash = "h",
        )

    private val none = PrefilterResult(flagged = false, matchedRules = emptyList())

    @Test
    fun titleAndSourceAppAreNeverSent() {
        val prompt = PromptBuilder.build(msg("您的包裹地址有誤，請更新"), none)
        assertFalse(prompt.contains("王小明"))
        assertFalse(prompt.contains("0912"))
        assertFalse(prompt.contains("com.google.android.apps.messaging"))
        assertTrue(prompt.contains("您的包裹地址有誤"))
    }

    @Test
    fun urlOnlyInTitleIsNotSent() {
        val m = msg("你好", title = "secret-sender.example.com")
        val r = PrefilterResult(true, listOf("riskyTld:secret-sender.example.com", "keyword:包裹"))
        val prompt = PromptBuilder.build(m, r)
        assertFalse(prompt.contains("secret-sender"))
        assertTrue(prompt.contains("包裹"))
    }

    @Test
    fun textIsTruncatedTo1000Chars() {
        val prompt = PromptBuilder.build(msg("詐".repeat(5000)), none)
        val body = prompt.substringAfter("訊息內容：\n")
        assertEquals(PromptBuilder.MAX_TEXT_CHARS, body.length)
        assertTrue(body.length <= 1000)
    }

    @Test
    fun phoneNumbersAreMasked() {
        val masked = PromptBuilder.maskPhones("請撥 0912-345-678 或 +886 912345678 或 02-2345-6789，驗證碼 123456，金額 50000 元")
        assertFalse(masked.contains("0912-345-678"))
        assertFalse(masked.contains("912345678"))
        assertFalse(masked.contains("2345-6789"))
        assertEquals(3, Regex("""\[電話]""").findAll(masked).count())
        assertTrue(masked.contains("123456"))
        assertTrue(masked.contains("50000"))
    }

    @Test
    fun urlsAndRuleReasonsIncluded() {
        val m = msg("退稅通知 請點 https://tax-gov.top/a", urls = listOf("https://tax-gov.top/a"))
        val r = PrefilterResult(true, listOf("riskyTld:tax-gov.top", "keyword:退稅通知"))
        val prompt = PromptBuilder.build(m, r)
        assertTrue(prompt.contains("- https://tax-gov.top/a"))
        assertTrue(prompt.contains("網址 tax-gov.top 使用詐騙常見網域"))
        assertTrue(prompt.contains("含詐騙常見用語「退稅通知」"))
    }
}
