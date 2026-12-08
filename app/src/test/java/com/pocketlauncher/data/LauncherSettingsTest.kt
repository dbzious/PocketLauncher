package com.pocketlauncher.data

import org.junit.Assert.*
import org.junit.Test

class LauncherSettingsTest {
    @Test fun dualScreenRequiresBothSelectedModeAndConnectedDisplay() {
        assertTrue(LauncherPrefs(deviceType = DeviceType.DUAL_SCREEN_CONSOLE).isDualScreenActive(true))
        assertFalse(LauncherPrefs(deviceType = DeviceType.DUAL_SCREEN_CONSOLE).isDualScreenActive(false))
        assertFalse(LauncherPrefs(deviceType = DeviceType.CONSOLE).isDualScreenActive(true))
        assertFalse(LauncherPrefs(deviceType = DeviceType.PHONE).isDualScreenActive(true))
    }

    @Test fun screenSettingsAreIndependent() {
        val top = ScreenSettings(gridColumns = 8, gridRows = 4)
        val bottom = ScreenSettings(gridColumns = 4, gridRows = 9)
        val prefs = LauncherPrefs(primary = top, secondary = bottom)
        assertEquals(top, prefs.forScreen(false))
        assertEquals(bottom, prefs.forScreen(true))
    }

    @Test fun iconSizePresetClampsInvalidValues() {
        assertEquals(IconSizePreset.XS, IconSizePreset.fromStep(-10))
        assertEquals(IconSizePreset.M, IconSizePreset.fromStep(2))
        assertEquals(IconSizePreset.XL, IconSizePreset.fromStep(100))
        assertEquals(76, ScreenSettings(iconSizeStep = 100).iconSizeDp)
    }

    @Test fun statusBarModesExposeExpectedVisibility() {
        assertFalse(ScreenSettings(statusBarMode = StatusBarMode.SYSTEM).immersiveMode)
        assertFalse(ScreenSettings(statusBarMode = StatusBarMode.SYSTEM).consoleStatusBar)
        assertTrue(ScreenSettings(statusBarMode = StatusBarMode.NONE).immersiveMode)
        assertFalse(ScreenSettings(statusBarMode = StatusBarMode.NONE).consoleStatusBar)
        assertTrue(ScreenSettings(statusBarMode = StatusBarMode.CONSOLE).immersiveMode)
        assertTrue(ScreenSettings(statusBarMode = StatusBarMode.CONSOLE).consoleStatusBar)
    }

    @Test fun customShortcutLabelFallsBackForBlankValues() {
        val shortcut = HomeItem.Shortcut(packageName = "test", activityName = "Main", label = "Original", col = 0, row = 0)
        assertEquals("Original", shortcut.displayLabel)
        assertEquals("Original", shortcut.copy(customLabel = "  ").displayLabel)
        assertEquals("Custom", shortcut.copy(customLabel = "Custom").displayLabel)
    }
}
