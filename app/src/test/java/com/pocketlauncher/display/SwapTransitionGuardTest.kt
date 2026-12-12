package com.pocketlauncher.display

import org.junit.Assert.*
import org.junit.Test

class SwapTransitionGuardTest {
    @Test fun preventsOverlappingTransfersAndReleasesAtDeadline() {
        val guard = SwapTransitionGuard(2_000)
        assertTrue(guard.tryBegin(1_000))
        assertEquals(1_500, guard.remainingMs(1_500))
        assertFalse(guard.tryBegin(2_999))
        assertEquals(0, guard.remainingMs(3_000))
        assertTrue(guard.tryBegin(3_000))
    }
}
