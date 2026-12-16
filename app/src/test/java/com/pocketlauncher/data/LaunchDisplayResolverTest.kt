package com.pocketlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchDisplayResolverTest {
    @Test fun automaticLaunchStaysOnOriginatingDisplay() {
        assertEquals(0, resolveLaunchDisplayId(null, 0))
        assertEquals(2, resolveLaunchDisplayId(null, 2))
    }

    @Test fun explicitDestinationOverridesOriginatingDisplay() {
        assertEquals(2, resolveLaunchDisplayId(2, 0))
        assertEquals(0, resolveLaunchDisplayId(0, 2))
    }

    @Test fun callerWithoutDisplayFallsBackToPrimary() {
        assertEquals(0, resolveLaunchDisplayId(null, null))
        assertEquals(2, resolveLaunchDisplayId(2, null))
    }
}
