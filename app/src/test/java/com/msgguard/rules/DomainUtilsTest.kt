package com.msgguard.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainUtilsTest {
    private val allow = listOf(
        "gov.tw", "bot.com.tw", "esunbank.com.tw", "ctbcbank.com", "cht.com.tw", "7-11.com.tw",
    )

    @Test
    fun hostFromVariousForms() {
        assertEquals("etax.nat.gov.tw", DomainUtils.host("https://ETAX.nat.gov.tw/etwmain/"))
        assertEquals("mof-gov.top", DomainUtils.host("mof-gov.top/pay?id=1"))
        assertEquals("evil.top", DomainUtils.host("http://user:pw@evil.top:8080/x"))
        assertEquals("a.com", DomainUtils.host("a.com."))
        assertEquals("www.gov.tw", DomainUtils.host("ｗｗｗ．ｇｏｖ．ｔｗ"))
        assertNull(DomainUtils.host("https://"))
    }

    @Test
    fun registrableDomainHandlesTwSuffixes() {
        assertEquals("nat.gov.tw", DomainUtils.registrableDomain("etax.nat.gov.tw"))
        assertEquals("bot.com.tw", DomainUtils.registrableDomain("www.bot.com.tw"))
        assertEquals("abc.org.tw", DomainUtils.registrableDomain("x.abc.org.tw"))
        assertEquals("example.top", DomainUtils.registrableDomain("gov.tw.example.top"))
        assertEquals("ctbcbank.com", DomainUtils.registrableDomain("ctbcbank.com"))
        assertEquals("1.2.3.4", DomainUtils.registrableDomain("1.2.3.4"))
    }

    @Test
    fun punycodeFlag() {
        assertTrue(DomainUtils.isPunycode("xn--fiqs8s.xn--kpry57d"))
        assertTrue(DomainUtils.isPunycode("www.xn--80ak6aa92e.com"))
        assertFalse(DomainUtils.isPunycode("example.com"))
    }

    @Test
    fun officialDomainsAreNotLookalikes() {
        assertFalse(DomainUtils.isLookalike("etax.nat.gov.tw", allow))
        assertFalse(DomainUtils.isLookalike("www.gov.tw", allow))
        assertFalse(DomainUtils.isLookalike("www.bot.com.tw", allow))
        assertFalse(DomainUtils.isLookalike("ctbcbank.com", allow))
    }

    @Test
    fun govTokenOutsideAllowlistIsLookalike() {
        assertTrue(DomainUtils.isLookalike("gov.tw.example.top", allow))
        assertTrue(DomainUtils.isLookalike("mof-gov.top", allow))
        assertTrue(DomainUtils.isLookalike("etax-refund.xyz", allow))
        assertTrue(DomainUtils.isLookalike("post-tw.cc", allow))
    }

    @Test
    fun nearMissOfAllowlistedDomainIsLookalike() {
        assertTrue(DomainUtils.isLookalike("esunbankk.com.tw", allow))
        assertTrue(DomainUtils.isLookalike("ctbcbank.co", allow))
        assertTrue(DomainUtils.isLookalike("www.ctbcbamk.com", allow))
        assertTrue(DomainUtils.isLookalike("b0t.com.tw", allow))
    }

    @Test
    fun shortNamesNeedCloserMatch() {
        // cht.com.tw vs cna.com.tw is distance 2 but a real news site.
        assertFalse(DomainUtils.isLookalike("www.cna.com.tw", allow))
    }

    @Test
    fun unrelatedDomainIsNotLookalike() {
        assertFalse(DomainUtils.isLookalike("google.com", allow))
        assertFalse(DomainUtils.isLookalike("shopee.tw", allow))
    }

    @Test
    fun suffixTrickIsNotAllowlisted() {
        assertFalse(DomainUtils.isAllowlisted("evilgov.tw", allow))
        assertTrue(DomainUtils.isAllowlisted("www.gov.tw", allow))
    }

    @Test
    fun editDistanceBasics() {
        assertEquals(0, DomainUtils.editDistance("abc", "abc"))
        assertEquals(1, DomainUtils.editDistance("abc", "abd"))
        assertEquals(2, DomainUtils.editDistance("cht", "cna"))
    }
}
