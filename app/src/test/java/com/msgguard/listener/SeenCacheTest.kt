package com.msgguard.listener

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeenCacheTest {
    @Test
    fun sameHashIsSeenOnce() {
        val cache = SeenCache()
        assertTrue(cache.markSeen("a"))
        assertFalse(cache.markSeen("a"))
        assertTrue(cache.markSeen("b"))
    }

    @Test
    fun evictsLeastRecentlyUsedBeyondCapacity() {
        val cache = SeenCache(capacity = 2)
        cache.markSeen("a")
        cache.markSeen("b")
        cache.markSeen("a") // a is now most recent
        cache.markSeen("c") // evicts b
        assertEquals(2, cache.size())
        assertFalse(cache.markSeen("a"))
        assertTrue(cache.markSeen("b"))
    }

    @Test
    fun defaultCapacityIs200() {
        val cache = SeenCache()
        repeat(250) { cache.markSeen("h$it") }
        assertEquals(200, cache.size())
        assertTrue(cache.markSeen("h0"))
        assertFalse(cache.markSeen("h249"))
    }
}
