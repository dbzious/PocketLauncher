package com.pocketlauncher.data.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketHubDualScreenPolicyTest {

    private fun sampleGame(id: String, title: String) = GameEntry(
        id = id,
        title = title,
        cleanTitle = title,
        systemId = "gba",
        fileName = "$id.gba"
    )

    @Test
    fun autoSyncCompanionOnHostEnter_respectsDualAndSetting() {
        assertTrue(
            PocketHubDualScreenPolicy.shouldAutoSyncCompanionOnHostEnter(
                isDualScreenActive = true,
                autoSyncEnabled = true,
                isHostScreen = true
            )
        )
        assertFalse(
            PocketHubDualScreenPolicy.shouldAutoSyncCompanionOnHostEnter(
                isDualScreenActive = true,
                autoSyncEnabled = false,
                isHostScreen = true
            )
        )
        assertFalse(
            PocketHubDualScreenPolicy.shouldAutoSyncCompanionOnHostEnter(
                isDualScreenActive = false,
                autoSyncEnabled = true,
                isHostScreen = true
            )
        )
        assertFalse(
            PocketHubDualScreenPolicy.shouldAutoSyncCompanionOnHostEnter(
                isDualScreenActive = true,
                autoSyncEnabled = true,
                isHostScreen = false
            )
        )
    }

    @Test
    fun autoReturnCompanionOnHostExit_onlyWhenStillOnCompanionPage() {
        assertTrue(
            PocketHubDualScreenPolicy.shouldAutoReturnCompanionOnHostExit(
                isDualScreenActive = true,
                isCurrentlyOnCompanionPage = true
            )
        )
        // User already swiped bottom screen back to Home / Bottom Hub: leave it untouched.
        assertFalse(
            PocketHubDualScreenPolicy.shouldAutoReturnCompanionOnHostExit(
                isDualScreenActive = true,
                isCurrentlyOnCompanionPage = false
            )
        )
    }

    @Test
    fun liveCompanionIndicator_highlightsOnlyWhenOtherScreenActiveAndCurrentFree() {
        // Host open on primary, secondary is on Home -> highlight gamepad icon on secondary
        assertTrue(
            PocketHubDualScreenPolicy.shouldShowLiveCompanionIndicator(
                isDualScreenActive = true,
                activeHostScreen = "primary",
                currentScreenKey = "secondary",
                isGameRunningOnTop = false,
                isCurrentScreenOnPocketHubPage = false
            )
        )
        // Secondary is already on PocketHub page -> no extra highlight needed (selected state handles it)
        assertFalse(
            PocketHubDualScreenPolicy.shouldShowLiveCompanionIndicator(
                isDualScreenActive = true,
                activeHostScreen = "primary",
                currentScreenKey = "secondary",
                isGameRunningOnTop = false,
                isCurrentScreenOnPocketHubPage = true
            )
        )
        // Game running on top, secondary swiped back to Home -> highlight gamepad icon on secondary
        assertTrue(
            PocketHubDualScreenPolicy.shouldShowLiveCompanionIndicator(
                isDualScreenActive = true,
                activeHostScreen = null,
                currentScreenKey = "secondary",
                isGameRunningOnTop = true,
                isCurrentScreenOnPocketHubPage = false
            )
        )
        // Single-screen mode -> never highlight
        assertFalse(
            PocketHubDualScreenPolicy.shouldShowLiveCompanionIndicator(
                isDualScreenActive = false,
                activeHostScreen = "primary",
                currentScreenKey = "secondary",
                isGameRunningOnTop = true,
                isCurrentScreenOnPocketHubPage = false
            )
        )
    }

    @Test
    fun autoDim_onlyAppliesWhenSecondaryIsOnCompanionPage() {
        assertTrue(
            PocketHubDualScreenPolicy.shouldApplyAutoDim(
                isGameRunningOnTop = true,
                autoDimEnabled = true,
                isSecondaryOnPocketHubPage = true
            )
        )
        // User swiped bottom screen to Home / Bottom Hub -> pause auto-dim
        assertFalse(
            PocketHubDualScreenPolicy.shouldApplyAutoDim(
                isGameRunningOnTop = true,
                autoDimEnabled = true,
                isSecondaryOnPocketHubPage = false
            )
        )
        assertFalse(
            PocketHubDualScreenPolicy.shouldApplyAutoDim(
                isGameRunningOnTop = true,
                autoDimEnabled = false,
                isSecondaryOnPocketHubPage = true
            )
        )
    }

    @Test
    fun resolveCompanionDisplayGame_prioritizesActiveSessionWhenRunning() {
        val browsed = sampleGame("g1", "Metroid Fusion")
        val running = sampleGame("g2", "Pokemon Unbound")

        assertEquals(
            running,
            PocketHubDualScreenPolicy.resolveCompanionDisplayGame(
                selectedGame = browsed,
                activeSessionGame = running,
                isGameRunningOnTop = true
            )
        )
        assertEquals(
            browsed,
            PocketHubDualScreenPolicy.resolveCompanionDisplayGame(
                selectedGame = browsed,
                activeSessionGame = running,
                isGameRunningOnTop = false
            )
        )
        assertNull(
            PocketHubDualScreenPolicy.resolveCompanionDisplayGame(
                selectedGame = null,
                activeSessionGame = null,
                isGameRunningOnTop = false
            )
        )
    }

    @Test
    fun formatSessionDuration_formatsMinutesAndHours() {
        assertEquals("00:00", PocketHubDualScreenPolicy.formatSessionDuration(-5))
        assertEquals("00:42", PocketHubDualScreenPolicy.formatSessionDuration(42))
        assertEquals("05:09", PocketHubDualScreenPolicy.formatSessionDuration(309))
        assertEquals("1:02:03", PocketHubDualScreenPolicy.formatSessionDuration(3723))
    }
}
