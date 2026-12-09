package com.msgguard.listener

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTextExtractorTest {

    @Test
    fun latestMessagingStyleMessageWinsOverBigTextAndText() {
        val result = NotificationTextExtractor.combine(
            title = "0912345678",
            text = "truncated",
            bigText = "big",
            messages = listOf("舊訊息", "最新訊息", " "),
        )
        assertEquals(ExtractedText("0912345678", "最新訊息"), result)
    }

    @Test
    fun bigTextWinsOverText() {
        val result = NotificationTextExtractor.combine("t", "短", "完整內容 http://mof-gov.top", emptyList())
        assertEquals("完整內容 http://mof-gov.top", result.text)
    }

    @Test
    fun fallsBackToTextAndHandlesNulls() {
        assertEquals(ExtractedText("", "hi"), NotificationTextExtractor.combine(null, " hi ", " ", emptyList()))
        assertEquals(ExtractedText("", ""), NotificationTextExtractor.combine(null, null, null, emptyList()))
    }
}
