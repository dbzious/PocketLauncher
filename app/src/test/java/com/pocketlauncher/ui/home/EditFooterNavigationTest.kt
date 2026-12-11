package com.pocketlauncher.ui.home

import com.pocketlauncher.input.GamepadAction
import org.junit.Assert.assertEquals
import org.junit.Test

class EditFooterNavigationTest {
    @Test fun actionsFollowDeviceAndPageAvailability() {
        assertEquals(listOf(3, 4, 7), editFooterActions(false, false))
        assertEquals(listOf(3, 4, 5, 6, 7), editFooterActions(true, true))
        assertEquals(listOf(3, 4, 6, 7), editFooterActions(false, true))
    }

    @Test fun navigationSkipsUnavailableActionsAndReturnsToGrid() {
        val actions = editFooterActions(false, false)
        assertEquals(7, nextEditFooterFocus(4, GamepadAction.DPAD_RIGHT, actions))
        assertEquals(4, nextEditFooterFocus(7, GamepadAction.DPAD_LEFT, actions))
        assertEquals(3, nextEditFooterFocus(3, GamepadAction.DPAD_LEFT, actions))
        assertEquals(-1, nextEditFooterFocus(7, GamepadAction.DPAD_UP, actions))
        assertEquals(-1, nextEditFooterFocus(7, GamepadAction.BACK, actions))
    }
}
