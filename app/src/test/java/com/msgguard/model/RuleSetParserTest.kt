package com.msgguard.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleSetParserTest {
    @Test
    fun validSampleParses() {
        val json = """
            {
              "version": 3,
              "allowDomains": ["gov.tw"],
              "blockDomains": ["evil.example"],
              "riskyTlds": ["top", "xyz"],
              "shortenerDomains": ["bit.ly"],
              "keywords": ["保證獲利"],
              "updatedAt": "2026-12-09"
            }
        """.trimIndent()

        val rules = RuleSet.parse(json)

        assertEquals(
            RuleSet(
                version = 3,
                allowDomains = listOf("gov.tw"),
                blockDomains = listOf("evil.example"),
                riskyTlds = listOf("top", "xyz"),
                shortenerDomains = listOf("bit.ly"),
                keywords = listOf("保證獲利"),
                updatedAt = "2026-12-09",
            ),
            rules,
        )
    }

    @Test
    fun missingVersionReturnsNull() {
        assertNull(RuleSet.parse("""{"allowDomains": ["gov.tw"]}"""))
    }

    @Test
    fun unknownKeysAreIgnored() {
        val rules = RuleSet.parse("""{"version": 1, "futureField": {"a": 1}}""")
        assertEquals(RuleSet(version = 1), rules)
    }

    @Test
    fun malformedJsonReturnsNull() {
        assertNull(RuleSet.parse("""{"version": 1,"""))
        assertNull(RuleSet.parse("not json"))
        assertNull(RuleSet.parse("""{"version": "abc"}"""))
    }
}
