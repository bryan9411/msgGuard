package com.msgguard.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlExtractorTest {
    private fun extract(text: String) = UrlExtractor.extract(text)

    @Test
    fun httpsUrlInChineseText() {
        assertEquals(
            listOf("https://mof-gov.top/pay?id=12"),
            extract("您有一筆退稅未領取，請至https://mof-gov.top/pay?id=12 辦理"),
        )
    }

    @Test
    fun urlWithoutScheme() {
        assertEquals(listOf("etax-refund.xyz/login"), extract("請點 etax-refund.xyz/login 領取"))
    }

    @Test
    fun wwwWithoutScheme() {
        assertEquals(listOf("www.example.com"), extract("官網www.example.com查詢"))
    }

    @Test
    fun fullWidthCharsNormalised() {
        assertEquals(listOf("www.gov.tw"), extract("請登入ｗｗｗ．ｇｏｖ．ｔｗ"))
    }

    @Test
    fun fullWidthSchemeNormalised() {
        assertEquals(listOf("https://bit.ly/abc"), extract("ｈｔｔｐｓ：／／ｂｉｔ．ｌｙ／ａｂｃ"))
    }

    @Test
    fun trailingPunctuationStripped() {
        assertEquals(listOf("https://reurl.cc/x1"), extract("點此 https://reurl.cc/x1. 謝謝"))
        assertEquals(listOf("lihi.cc/abc"), extract("(lihi.cc/abc)"))
        assertEquals(listOf("https://a.com/q?x=1"), extract("https://a.com/q?x=1!!"))
    }

    @Test
    fun stopsAtChineseFullStopAndComma() {
        assertEquals(listOf("https://7-11.com.tw/pkg"), extract("包裹 https://7-11.com.tw/pkg。請於今日領取，謝謝"))
    }

    @Test
    fun multipleUrlsInOrderAndDistinct() {
        assertEquals(
            listOf("https://a.top", "b.xyz", "http://c.cc/d"),
            extract("https://a.top 和 b.xyz 還有 http://c.cc/d 以及 https://a.top"),
        )
    }

    @Test
    fun emailIsNotAUrl() {
        assertEquals(emptyList<String>(), extract("請寄信到 service@gmail.com 聯絡"))
    }

    @Test
    fun plainNumbersAndAbbreviationsIgnored() {
        assertEquals(emptyList<String>(), extract("金額 3.5 萬元，版本 1.2.3，例如 e.g 這樣"))
    }

    @Test
    fun punycodeHost() {
        assertEquals(listOf("xn--fiqs8s.xn--kpry57d/a"), extract("前往 xn--fiqs8s.xn--kpry57d/a"))
    }

    @Test
    fun blankTextReturnsEmpty() {
        assertEquals(emptyList<String>(), extract("  "))
    }

    @Test
    fun portAndIpKept() {
        assertEquals(listOf("http://1.2.3.4:8080/x"), extract("連到 http://1.2.3.4:8080/x"))
    }
}
