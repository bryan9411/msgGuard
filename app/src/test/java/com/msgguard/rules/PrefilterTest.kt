package com.msgguard.rules

import com.msgguard.model.IncomingMessage
import com.msgguard.model.RuleSet
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrefilterTest {
    // Gradle runs unit tests with the module directory (app/) as the working directory.
    private val rules = RuleSet.parse(File("src/main/assets/rules.json").readText())!!
    private val samples = Json.parseToJsonElement(File("src/test/resources/messages.json").readText()).jsonObject
    private val scam = samples.getValue("scam").jsonArray.map { it.jsonPrimitive.content }
    private val normal = samples.getValue("normal").jsonArray.map { it.jsonPrimitive.content }

    private fun msg(text: String, urls: List<String> = emptyList()) =
        IncomingMessage("com.google.android.apps.messaging", "", text, urls, 0L, "h")

    @Test
    fun sampleCounts() {
        assertTrue(scam.size >= 10)
        assertTrue(normal.size >= 10)
    }

    @Test
    fun allScamSamplesFlaggedWithReasons() {
        scam.forEach { text ->
            val r = prefilter(msg(text), rules)
            assertTrue("not flagged: $text", r.flagged)
            assertTrue("no reason: $text", r.matchedRules.isNotEmpty())
            r.matchedRules.forEach { assertTrue(RuleReason.of(it).isNotBlank()) }
        }
    }

    @Test
    fun atMostOneNormalSampleFlagged() {
        val flagged = normal.filter { prefilter(msg(it), rules).flagged }
        assertTrue("flagged normals: $flagged", flagged.size <= 1)
    }

    @Test
    fun allowlistedOnlyUrlsAreNoted() {
        val r = prefilter(msg("帳單請至 https://www.cht.com.tw 查詢"), rules)
        assertFalse(r.flagged)
        assertTrue(r.allUrlsAllowlisted)
        assertFalse(prefilter(msg("沒有網址"), rules).allUrlsAllowlisted)
        assertFalse(prefilter(msg("https://www.cht.com.tw 與 https://x.top"), rules).allUrlsAllowlisted)
    }

    @Test
    fun matchesEachRuleType() {
        assertTrue("block:etaxnatgov.tw" in prefilter(msg("https://etaxnatgov.tw/a"), rules).matchedRules)
        assertTrue("lookalike:esunbenk.com" in prefilter(msg("https://esunbenk.com"), rules).matchedRules)
        assertTrue("riskyTld:a.shop" in prefilter(msg("https://a.shop"), rules).matchedRules)
        assertTrue("shortener:bit.ly" in prefilter(msg("https://bit.ly/x"), rules).matchedRules)
        assertTrue("keyword:升級VIP" in prefilter(msg("立即升級ＶＩＰ"), rules).matchedRules)
        // URLs passed in IncomingMessage.urls are checked too.
        assertTrue(prefilter(msg("點此", listOf("https://reurl.cc/a")), rules).flagged)
    }

    @Test
    fun reasonText() {
        assertEquals("含詐騙常見用語「退稅通知」", RuleReason.of("keyword:退稅通知"))
        assertEquals(
            "網址 x.top 使用詐騙常見網域；使用縮網址 bit.ly 隱藏真實網址",
            RuleReason.summarize(listOf("riskyTld:x.top", "shortener:bit.ly", "keyword:急用")),
        )
    }
}
