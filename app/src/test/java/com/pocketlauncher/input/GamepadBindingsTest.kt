package com.pocketlauncher.input

import org.junit.Assert.*
import org.junit.Test

class GamepadBindingsTest {
    @Test fun defaultsExposeCoreNavigation() {
        val bindings = defaultGamepadShortBindings()
        assertEquals(GamepadCommand.ACTIVATE_PRIMARY, bindings[GamepadButton.A])
        assertEquals(GamepadCommand.BACK, bindings[GamepadButton.B])
        assertEquals(GamepadCommand.TOGGLE_DRAWER, bindings[GamepadButton.Y])
        assertEquals(GamepadCommand.TOGGLE_EDIT_MODE, bindings[GamepadButton.SELECT])
    }

    @Test fun oppositeScreenActionsAreMarkedDualScreenOnly() {
        assertTrue(GamepadCommand.ACTIVATE_OPPOSITE.dualScreenOnly)
        assertTrue(GamepadCommand.OPPOSITE_SETTINGS.dualScreenOnly)
        assertTrue(GamepadCommand.OPPOSITE_DRAWER.dualScreenOnly)
        assertTrue(GamepadCommand.SWAP_SCREENS.dualScreenOnly)
        assertFalse(GamepadCommand.TOGGLE_DRAWER.dualScreenOnly)
    }

    @Test fun directionButtonsAreNotRemappable() {
        assertFalse(GamepadButton.DPAD_UP in GamepadButton.remappableEntries)
        assertFalse(GamepadButton.DPAD_DOWN in GamepadButton.remappableEntries)
        assertFalse(GamepadButton.DPAD_LEFT in GamepadButton.remappableEntries)
        assertFalse(GamepadButton.DPAD_RIGHT in GamepadButton.remappableEntries)
        assertTrue(GamepadButton.A in GamepadButton.remappableEntries)
    }

    @Test fun defaultBindingsMapXToSearchHoldStartToSettingsAndDropHoldXOppositeSettings() {
        val shortDef = defaultGamepadShortBindings()
        val longDef = defaultGamepadLongBindings()
        assertEquals(GamepadCommand.UNIVERSAL_SEARCH, shortDef[GamepadButton.X])
        assertEquals(GamepadCommand.TOGGLE_SETTINGS, longDef[GamepadButton.START])
        assertFalse(GamepadButton.X in longDef)

        val legacyShort = legacyGamepadShortBindings()
        val legacyLong = legacyGamepadLongBindings()
        assertEquals(GamepadCommand.TOGGLE_SETTINGS, legacyShort[GamepadButton.X])
        assertEquals(GamepadCommand.OPPOSITE_SETTINGS, legacyLong[GamepadButton.X])
        assertEquals(GamepadCommand.NONE, legacyLong[GamepadButton.START])
    }

    @Test fun freshInstallDetectionRecognizesMainActivityPrePopulatedFlag() {
        assertTrue(
            com.pocketlauncher.data.LauncherSettings.isFreshInstallPrefs(
                hasNewInstallFlag = true,
                settingsEmpty = false,
                gridEmpty = true
            )
        )
        assertTrue(
            com.pocketlauncher.data.LauncherSettings.isFreshInstallPrefs(
                hasNewInstallFlag = false,
                settingsEmpty = true,
                gridEmpty = true
            )
        )
        assertFalse(
            com.pocketlauncher.data.LauncherSettings.isFreshInstallPrefs(
                hasNewInstallFlag = false,
                settingsEmpty = false,
                gridEmpty = false
            )
        )
    }
}
