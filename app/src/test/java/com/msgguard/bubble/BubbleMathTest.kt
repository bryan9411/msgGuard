package com.msgguard.bubble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleMathTest {
    @Test
    fun snapsToNearestSideEdge() {
        assertEquals(0, BubbleMath.snapX(x = 100, size = 150, screenWidth = 1080))
        assertEquals(930, BubbleMath.snapX(x = 600, size = 150, screenWidth = 1080))
        // Center exactly in the middle goes right.
        assertEquals(930, BubbleMath.snapX(x = 465, size = 150, screenWidth = 1080))
        // Dragged off-screen still lands on an edge.
        assertEquals(0, BubbleMath.snapX(x = -300, size = 150, screenWidth = 1080))
        assertEquals(930, BubbleMath.snapX(x = 2000, size = 150, screenWidth = 1080))
    }

    @Test
    fun clampKeepsBubbleOnScreen() {
        assertEquals(0, BubbleMath.clamp(value = -50, size = 150, screen = 2400))
        assertEquals(2250, BubbleMath.clamp(value = 2390, size = 150, screen = 2400))
        assertEquals(800, BubbleMath.clamp(value = 800, size = 150, screen = 2400))
        // Screen smaller than the bubble never yields a negative range.
        assertEquals(0, BubbleMath.clamp(value = 30, size = 150, screen = 100))
    }

    @Test
    fun fadesAfterThreeSecondsIdle() {
        assertEquals(BubbleMath.ACTIVE_ALPHA, BubbleMath.alphaAfterIdle(0), 0f)
        assertEquals(BubbleMath.ACTIVE_ALPHA, BubbleMath.alphaAfterIdle(2_999), 0f)
        assertTrue(BubbleMath.alphaAfterIdle(3_000) <= 0.5f)
        assertTrue(BubbleMath.ACTIVE_ALPHA < 1f) // always translucent
    }

    @Test
    fun smallMovementIsTap() {
        assertTrue(BubbleMath.isTap(3f, 4f, slop = 5f))
        assertFalse(BubbleMath.isTap(6f, 0f, slop = 5f))
    }

    @Test
    fun badgeHiddenAtZeroAndCappedAboveNine() {
        assertEquals(null, BubbleMath.badgeText(0))
        assertEquals("1", BubbleMath.badgeText(1))
        assertEquals("9", BubbleMath.badgeText(9))
        assertEquals("9+", BubbleMath.badgeText(10))
    }
}
