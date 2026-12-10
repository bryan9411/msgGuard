package com.msgguard.bubble

import kotlin.math.max

/** Pure geometry/timing rules for the floating bubble, kept Android-free for unit tests. */
object BubbleMath {
    const val ACTIVE_ALPHA = 0.85f
    const val IDLE_ALPHA = 0.4f
    const val IDLE_DELAY_MS = 3_000L

    /** Keeps a bubble of [size] fully on a screen axis of length [screen]. */
    fun clamp(value: Int, size: Int, screen: Int): Int = value.coerceIn(0, max(0, screen - size))

    /** Snaps to whichever side edge the bubble's center is closer to. */
    fun snapX(x: Int, size: Int, screenWidth: Int): Int {
        val center = x + size / 2
        return if (center * 2 < screenWidth) 0 else max(0, screenWidth - size)
    }

    fun alphaAfterIdle(idleMs: Long): Float = if (idleMs >= IDLE_DELAY_MS) IDLE_ALPHA else ACTIVE_ALPHA

    /** A touch that moved no more than [slop] pixels counts as a tap, not a drag. */
    fun isTap(dx: Float, dy: Float, slop: Float): Boolean = dx * dx + dy * dy <= slop * slop

    /** Text of the red alert-count badge; null hides it. */
    fun badgeText(count: Int): String? = when {
        count <= 0 -> null
        count > 9 -> "9+"
        else -> count.toString()
    }
}
