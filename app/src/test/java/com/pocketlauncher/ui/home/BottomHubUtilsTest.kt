package com.pocketlauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class BottomHubUtilsTest {

    @Test
    fun formatStopwatchMs_formatsMinutesSecondsAndTenths() {
        assertEquals("00:00.0", formatStopwatchMs(-500L))
        assertEquals("00:00.0", formatStopwatchMs(0L))
        assertEquals("00:05.3", formatStopwatchMs(5_340L))
        assertEquals("01:09.9", formatStopwatchMs(69_950L))
        assertEquals("12:34.5", formatStopwatchMs(754_500L))
    }
}
