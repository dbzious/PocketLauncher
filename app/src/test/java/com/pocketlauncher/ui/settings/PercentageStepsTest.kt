package com.pocketlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PercentageStepsTest {
    @Test fun directionalStepsHandleExistingNonAlignedValuesAndBoundaries() {
        assertEquals(.25f, nextPercentage(.22f, true), .00001f)
        assertEquals(.20f, nextPercentage(.22f, false), .00001f)
        assertEquals(.30f, nextPercentage(.25f, true), .00001f)
        assertEquals(0f, nextPercentage(0f, false), .00001f)
        assertEquals(1f, nextPercentage(1f, true), .00001f)
    }
    @Test fun touchSnapsToFivePercent() {
        assertEquals(.25f, snapPercentage(.23f), .00001f)
        assertEquals(.20f, snapPercentage(.22f), .00001f)
    }
}
