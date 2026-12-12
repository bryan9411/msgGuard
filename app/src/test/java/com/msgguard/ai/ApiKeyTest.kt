package com.msgguard.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiKeyTest {
    private val key = "sk-proj-AbC_123-xyz7890abcdEFGH"

    @Test
    fun acceptsKeyAndStripsPastedWhitespace() {
        assertEquals(key, ApiKey.normalize(key))
        assertEquals(key, ApiKey.normalize("  $key\n"))
        assertEquals(key, ApiKey.normalize("sk-proj-AbC_123-\nxyz7890abcdEFGH"))
    }

    @Test
    fun rejectsNonKeys() {
        assertNull(ApiKey.normalize(""))
        assertNull(ApiKey.normalize("hello world"))
        assertNull(ApiKey.normalize("sk-short"))
        assertNull(ApiKey.normalize("Bearer $key"))
        assertNull(ApiKey.normalize("$key!"))
    }

    @Test
    fun maskShowsOnlyLastFour() {
        assertEquals("sk-…EFGH", ApiKey.mask(key))
    }
}
