package com.msgguard.model

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledRulesTest {
    // Gradle runs unit tests with the module directory (app/) as the working directory.
    private val rules = RuleSet.parse(File("src/main/assets/rules.json").readText())

    @Test
    fun bundledRulesParse() {
        assertNotNull(rules)
        assertEquals(1, rules!!.version)
    }

    @Test
    fun bundledRulesMeetMinimumCounts() {
        val r = rules!!
        assertTrue("keywords ${r.keywords.size}", r.keywords.size >= 30)
        assertTrue("riskyTlds ${r.riskyTlds.size}", r.riskyTlds.size >= 10)
        assertTrue("shortenerDomains ${r.shortenerDomains.size}", r.shortenerDomains.size >= 10)
        assertTrue("allowDomains ${r.allowDomains.size}", r.allowDomains.size >= 15)
        assertTrue("blockDomains ${r.blockDomains.size}", r.blockDomains.isNotEmpty())
    }

    @Test
    fun bundledEntriesAreNormalized() {
        val r = rules!!
        val domains = r.allowDomains + r.blockDomains + r.shortenerDomains + r.riskyTlds
        domains.forEach { assertEquals("not lowercase/trimmed: $it", it.trim().lowercase(), it) }
        listOf(r.allowDomains, r.blockDomains, r.riskyTlds, r.shortenerDomains, r.keywords).forEach {
            assertEquals("duplicates in $it", it.size, it.toSet().size)
        }
        assertTrue(r.blockDomains.none { b -> r.allowDomains.any { b == it || b.endsWith(".$it") } })
    }
}
