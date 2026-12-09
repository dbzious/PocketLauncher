package com.pocketlauncher.ui.components

import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadCommand
import com.pocketlauncher.input.GamepadHint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GamepadHintsTest {
    private val open = GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_open)

    @Test fun resolvesDefaultAndRemappedButtons() {
        assertEquals(GamepadButton.A to false, gamepadBindingForHint(open, LauncherPrefs()))
        val remapped = LauncherPrefs(gamepadShortBindings = mapOf(GamepadButton.X to GamepadCommand.ACTIVATE_PRIMARY))
        assertEquals(GamepadButton.X to false, gamepadBindingForHint(open, remapped))
    }

    @Test fun resolvesLongPressAndOmitsUnassignedActions() {
        val longPress = LauncherPrefs(gamepadShortBindings = emptyMap(), gamepadLongBindings = mapOf(GamepadButton.Y to GamepadCommand.ACTIVATE_PRIMARY))
        assertEquals(GamepadButton.Y to true, gamepadBindingForHint(open, longPress))
        assertNull(gamepadBindingForHint(open, longPress.copy(gamepadLongBindings = emptyMap())))
    }

    @Test fun showsBothShortAndLongAssignmentsForTheSameAction() {
        val prefs = LauncherPrefs(
            gamepadShortBindings = mapOf(GamepadButton.L1 to GamepadCommand.ACTIVATE_PRIMARY),
            gamepadLongBindings = mapOf(GamepadButton.R2 to GamepadCommand.ACTIVATE_PRIMARY)
        )
        assertEquals(listOf(GamepadButton.L1 to false, GamepadButton.R2 to true), gamepadBindingsForHint(open, prefs))
    }
}
