package com.pocketlauncher.ui.home

import com.pocketlauncher.data.LauncherSettings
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

    @Test
    fun formatMediaAndCountdownMs_formatsMmSs() {
        assertEquals("00:00", formatMediaTimeMs(-100L))
        assertEquals("00:05", formatMediaTimeMs(5_900L))
        assertEquals("03:05", formatMediaTimeMs(185_000L))

        assertEquals("00:00", formatCountdownMs(0L))
        assertEquals("00:01", formatCountdownMs(1L))
        assertEquals("00:01", formatCountdownMs(999L))
        assertEquals("05:00", formatCountdownMs(300_000L))
    }

    @Test
    fun bottomHubOrderAndDefault_respectsOrderAndEnabledFallback() {
        val customOrder = listOf("MEDIA", "SYSTEM", "TRACKPAD")
        val normalized = LauncherSettings.normalizeBottomHubOrder(customOrder)
        assertEquals(listOf("MEDIA", "SYSTEM", "TRACKPAD", "NOTES", "STOPWATCH"), normalized)

        val enabled = setOf("SYSTEM", "NOTES")
        assertEquals(
            listOf("SYSTEM", "NOTES"),
            LauncherSettings.resolveOrderedEnabledTabs(customOrder, enabled)
        )
        assertEquals(
            "SYSTEM",
            LauncherSettings.resolveDefaultBottomHubTab("MEDIA", customOrder, enabled)
        )
        assertEquals(
            "NOTES",
            LauncherSettings.resolveDefaultBottomHubTab("NOTES", customOrder, enabled)
        )
    }
}
