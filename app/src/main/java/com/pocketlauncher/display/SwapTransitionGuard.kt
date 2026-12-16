package com.pocketlauncher.display

/** Prevents transient Home events and duplicate swaps from interrupting a display transfer. */
internal class SwapTransitionGuard(private val durationMs: Long = 2_000L) {
    private var deadlineMs: Long = 0L

    fun remainingMs(nowMs: Long): Long = (deadlineMs - nowMs).coerceAtLeast(0L)

    fun tryBegin(nowMs: Long): Boolean {
        if (remainingMs(nowMs) > 0) return false
        deadlineMs = nowMs + durationMs
        return true
    }
}
