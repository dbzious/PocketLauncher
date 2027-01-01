package com.pocketlauncher.input

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import kotlin.math.abs

enum class GamepadAction {
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    ACTIVATE_PRIMARY,
    ACTIVATE_OPPOSITE,
    BACK,
    TOGGLE_SETTINGS,
    OPPOSITE_SETTINGS,
    TOGGLE_DRAWER,
    OPPOSITE_DRAWER,
    PREV_PAGE,
    NEXT_PAGE,
    FIRST_PAGE,
    LAST_PAGE,
    CONTEXT_MENU,
    TOGGLE_EDIT_MODE,
    QUICK_LAUNCH_L3,
    QUICK_LAUNCH_R3,
    SWAP_SCREENS,
    OPEN_POCKET_HUB,
    UNIVERSAL_SEARCH,
    SURPRISE_ME,
    OPEN_ACTIVITY_LOG
}

enum class GamepadButton(
    val keyCode: Int,
    @StringRes val labelRes: Int,
    val extraKeyCode: Int? = null,
    val isRemappable: Boolean = true
) {
    A(KeyEvent.KEYCODE_BUTTON_A, R.string.gamepad_btn_a, KeyEvent.KEYCODE_DPAD_CENTER),
    B(KeyEvent.KEYCODE_BUTTON_B, R.string.gamepad_btn_b),
    X(KeyEvent.KEYCODE_BUTTON_X, R.string.gamepad_btn_x),
    Y(KeyEvent.KEYCODE_BUTTON_Y, R.string.gamepad_btn_y),
    L1(KeyEvent.KEYCODE_BUTTON_L1, R.string.gamepad_btn_l1),
    R1(KeyEvent.KEYCODE_BUTTON_R1, R.string.gamepad_btn_r1),
    L2(KeyEvent.KEYCODE_BUTTON_L2, R.string.gamepad_btn_l2),
    R2(KeyEvent.KEYCODE_BUTTON_R2, R.string.gamepad_btn_r2),
    START(KeyEvent.KEYCODE_BUTTON_START, R.string.gamepad_btn_start),
    SELECT(KeyEvent.KEYCODE_BUTTON_SELECT, R.string.gamepad_btn_select),
    L3(KeyEvent.KEYCODE_BUTTON_THUMBL, R.string.gamepad_btn_l3),
    R3(KeyEvent.KEYCODE_BUTTON_THUMBR, R.string.gamepad_btn_r3),
    DPAD_UP(KeyEvent.KEYCODE_DPAD_UP, R.string.gamepad_btn_dpad_up, isRemappable = false),
    DPAD_DOWN(KeyEvent.KEYCODE_DPAD_DOWN, R.string.gamepad_btn_dpad_down, isRemappable = false),
    DPAD_LEFT(KeyEvent.KEYCODE_DPAD_LEFT, R.string.gamepad_btn_dpad_left, isRemappable = false),
    DPAD_RIGHT(KeyEvent.KEYCODE_DPAD_RIGHT, R.string.gamepad_btn_dpad_right, isRemappable = false);

    fun matchesKeyCode(code: Int): Boolean = code == keyCode || (extraKeyCode != null && code == extraKeyCode)

    companion object {
        val remappableEntries: List<GamepadButton> = entries.filter { it.isRemappable }
        fun fromKeyCode(code: Int): GamepadButton? = entries.firstOrNull { it.matchesKeyCode(code) }
    }
}

enum class GamepadCommand(
    val action: GamepadAction?,
    @StringRes val labelRes: Int,
    val dualScreenOnly: Boolean = false,
    val isUserAssignable: Boolean = true
) {
    NONE(null, R.string.gamepad_cmd_none),
    ACTIVATE_PRIMARY(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_cmd_activate_primary),
    ACTIVATE_OPPOSITE(GamepadAction.ACTIVATE_OPPOSITE, R.string.gamepad_cmd_activate_opposite, dualScreenOnly = true),
    BACK(GamepadAction.BACK, R.string.gamepad_cmd_back),
    TOGGLE_SETTINGS(GamepadAction.TOGGLE_SETTINGS, R.string.gamepad_cmd_toggle_settings),
    OPPOSITE_SETTINGS(GamepadAction.OPPOSITE_SETTINGS, R.string.gamepad_cmd_opposite_settings, dualScreenOnly = true),
    TOGGLE_DRAWER(GamepadAction.TOGGLE_DRAWER, R.string.gamepad_cmd_toggle_drawer),
    OPPOSITE_DRAWER(GamepadAction.OPPOSITE_DRAWER, R.string.gamepad_cmd_opposite_drawer, dualScreenOnly = true),
    PREV_PAGE(GamepadAction.PREV_PAGE, R.string.gamepad_cmd_prev_page),
    NEXT_PAGE(GamepadAction.NEXT_PAGE, R.string.gamepad_cmd_next_page),
    FIRST_PAGE(GamepadAction.FIRST_PAGE, R.string.gamepad_cmd_first_page),
    LAST_PAGE(GamepadAction.LAST_PAGE, R.string.gamepad_cmd_last_page),
    CONTEXT_MENU(GamepadAction.CONTEXT_MENU, R.string.gamepad_cmd_context_menu),
    TOGGLE_EDIT_MODE(GamepadAction.TOGGLE_EDIT_MODE, R.string.gamepad_cmd_toggle_edit),
    OPEN_POCKET_HUB(GamepadAction.OPEN_POCKET_HUB, R.string.gamepad_cmd_open_pocket_hub),
    UNIVERSAL_SEARCH(GamepadAction.UNIVERSAL_SEARCH, R.string.gamepad_cmd_universal_search),
    SURPRISE_ME(GamepadAction.SURPRISE_ME, R.string.gamepad_cmd_surprise_me),
    OPEN_ACTIVITY_LOG(GamepadAction.OPEN_ACTIVITY_LOG, R.string.gamepad_cmd_open_activity_log),
    QUICK_LAUNCH_L3(GamepadAction.QUICK_LAUNCH_L3, R.string.gamepad_cmd_quick_l3, isUserAssignable = false),
    QUICK_LAUNCH_R3(GamepadAction.QUICK_LAUNCH_R3, R.string.gamepad_cmd_quick_r3, isUserAssignable = false),
    SWAP_SCREENS(GamepadAction.SWAP_SCREENS, R.string.gamepad_cmd_swap_screens, dualScreenOnly = true, isUserAssignable = false)
}

fun defaultGamepadShortBindings(): Map<GamepadButton, GamepadCommand> = mapOf(
    GamepadButton.A to GamepadCommand.ACTIVATE_PRIMARY,
    GamepadButton.B to GamepadCommand.BACK,
    GamepadButton.X to GamepadCommand.UNIVERSAL_SEARCH,
    GamepadButton.Y to GamepadCommand.TOGGLE_DRAWER,
    GamepadButton.L1 to GamepadCommand.PREV_PAGE,
    GamepadButton.R1 to GamepadCommand.NEXT_PAGE,
    GamepadButton.L2 to GamepadCommand.FIRST_PAGE,
    GamepadButton.R2 to GamepadCommand.LAST_PAGE,
    GamepadButton.START to GamepadCommand.CONTEXT_MENU,
    GamepadButton.SELECT to GamepadCommand.TOGGLE_EDIT_MODE,
    GamepadButton.L3 to GamepadCommand.QUICK_LAUNCH_L3,
    GamepadButton.R3 to GamepadCommand.QUICK_LAUNCH_R3
)

fun defaultGamepadLongBindings(): Map<GamepadButton, GamepadCommand> = mapOf(
    GamepadButton.A to GamepadCommand.ACTIVATE_OPPOSITE,
    GamepadButton.Y to GamepadCommand.OPPOSITE_DRAWER,
    GamepadButton.START to GamepadCommand.TOGGLE_SETTINGS
)

internal fun legacyGamepadShortBindings(): Map<GamepadButton, GamepadCommand> =
    defaultGamepadShortBindings() + (GamepadButton.X to GamepadCommand.TOGGLE_SETTINGS)

internal fun legacyGamepadLongBindings(): Map<GamepadButton, GamepadCommand> =
    defaultGamepadLongBindings() + mapOf(
        GamepadButton.X to GamepadCommand.OPPOSITE_SETTINGS,
        GamepadButton.START to GamepadCommand.NONE
    )

class GamepadDispatcher {
    var handler: ((GamepadAction) -> Boolean)? = null
    var rawKeyHandler: ((KeyEvent) -> Boolean)? = null
    var usingGamepad by androidx.compose.runtime.mutableStateOf(false)
    var hints by androidx.compose.runtime.mutableStateOf<List<GamepadHint>>(emptyList())
    var hintBounds by androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    var hintScrollable by androidx.compose.runtime.mutableStateOf(false)
    var hintStickX by androidx.compose.runtime.mutableFloatStateOf(0f)
    var rightStickX by androidx.compose.runtime.mutableFloatStateOf(0f)
    var rightStickY by androidx.compose.runtime.mutableFloatStateOf(0f)
    var rightStickReservedForHome by androidx.compose.runtime.mutableStateOf(false)

    fun handleHintStick(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_MOVE ||
            event.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK) return false
        val z = event.getAxisValue(MotionEvent.AXIS_Z)
        val rx = event.getAxisValue(MotionEvent.AXIS_RX)
        val x = if (kotlin.math.abs(z) >= kotlin.math.abs(rx)) z else rx
        rightStickX = if (kotlin.math.abs(x) > .22f) x.coerceIn(-1f, 1f) else 0f
        val rz = event.getAxisValue(MotionEvent.AXIS_RZ)
        val ry = event.getAxisValue(MotionEvent.AXIS_RY)
        val y = if (kotlin.math.abs(rz) >= kotlin.math.abs(ry)) rz else ry
        rightStickY = if (kotlin.math.abs(y) > .22f) y.coerceIn(-1f, 1f) else 0f
        if (rightStickReservedForHome || !usingGamepad || !hintScrollable) { hintStickX = 0f; return rightStickReservedForHome && rightStickX != 0f }
        hintStickX = if (kotlin.math.abs(x) > .22f) x.coerceIn(-1f, 1f) else 0f
        return hintStickX != 0f
    }
}

data class GamepadHint(
    val action: GamepadAction,
    @StringRes val labelRes: Int,
    val buttonOverride: GamepadButton? = null,
    val isHoldOverride: Boolean = false
)

object GamepadInputCapture {
    @Volatile
    var listener: ((GamepadButton, Boolean) -> Unit)? = null
    @Volatile
    var isCapturingSwapCombo: Boolean = false
}

class GamepadInputHandler {
    private val handler = Handler(Looper.getMainLooper())
    private var lastDpadRepeatMs = 0L
    private var lastStickRepeatMs = 0L
    private var activeStickAction: GamepadAction? = null
    private var l2Down = false
    private var r2Down = false
    private var swapComboActive = false

    private class ButtonPressState {
        var isDown = false
        var downTimeMs = 0L
        var longFired = false
        var immediateShortFired = false
        var runnable: Runnable? = null
    }

    private val buttonStates = GamepadButton.entries.associateWith { ButtonPressState() }

    fun cancelPending() {
        buttonStates.values.forEach { state ->
            state.runnable?.let { handler.removeCallbacks(it) }
            state.runnable = null
            state.isDown = false
            state.longFired = false
            state.immediateShortFired = false
        }
        activeStickAction = null
        l2Down = false
        r2Down = false
        swapComboActive = false
        stopDpadRepeat()
    }

    /** Clears stuck press state for a key whose ACTION_UP was consumed by a rawKeyHandler. */
    fun releaseIfStuck(keyCode: Int) {
        val button = GamepadButton.fromKeyCode(keyCode) ?: return
        val state = buttonStates[button] ?: return
        state.runnable?.let { handler.removeCallbacks(it) }
        state.runnable = null
        state.isDown = false
        state.longFired = false
        state.immediateShortFired = false
        if (!checkSwapComboAnyDown()) {
            swapComboActive = false
        }
    }

    private var activeDpadAction: GamepadAction? = null
    private var dpadRepeatRunnable: Runnable? = null

    private fun stopDpadRepeat() {
        dpadRepeatRunnable?.let { handler.removeCallbacks(it) }
        dpadRepeatRunnable = null
        activeDpadAction = null
    }

    private fun startDpadRepeat(action: GamepadAction, onAction: (GamepadAction) -> Boolean) {
        stopDpadRepeat()
        activeDpadAction = action
        val runnable = object : Runnable {
            override fun run() {
                if (activeDpadAction != action) return
                onAction(action)
                handler.postDelayed(this, 75L)
            }
        }
        dpadRepeatRunnable = runnable
        handler.postDelayed(runnable, 260L)
    }

    private fun isInActiveSwapCombo(button: GamepadButton): Boolean {
        val prefs = LauncherSettings.prefs.value
        if (!prefs.screenSwapEnabled) return false
        val c1 = prefs.swapComboFirst ?: return false
        val c2 = prefs.swapComboSecond ?: return false
        if (c1 == c2) return false
        return button == c1 || button == c2
    }

    private fun checkSwapComboBothDown(): Boolean {
        val prefs = LauncherSettings.prefs.value
        if (!prefs.screenSwapEnabled) return false
        val c1 = prefs.swapComboFirst ?: return false
        val c2 = prefs.swapComboSecond ?: return false
        if (c1 == c2) return false
        return buttonStates[c1]?.isDown == true && buttonStates[c2]?.isDown == true
    }

    private fun checkSwapComboAnyDown(): Boolean {
        val prefs = LauncherSettings.prefs.value
        if (!prefs.screenSwapEnabled) return false
        val c1 = prefs.swapComboFirst ?: return false
        val c2 = prefs.swapComboSecond ?: return false
        return buttonStates[c1]?.isDown == true || buttonStates[c2]?.isDown == true
    }

    private fun handleButtonDown(
        button: GamepadButton,
        onAction: (GamepadAction) -> Boolean
    ): Boolean {
        val prefs = LauncherSettings.prefs.value
        val state = buttonStates.getValue(button)
        if (state.isDown) return true

        val shortCmd = prefs.gamepadShortBindings[button] ?: GamepadCommand.NONE
        val longCmd = prefs.gamepadLongBindings[button] ?: GamepadCommand.NONE
        val isStickShortcut = button == GamepadButton.L3 || button == GamepadButton.R3 ||
            shortCmd == GamepadCommand.QUICK_LAUNCH_L3 || shortCmd == GamepadCommand.QUICK_LAUNCH_R3
        if (!isStickShortcut && !prefs.gamepadNavigationEnabled) return false

        state.isDown = true
        state.downTimeMs = SystemClock.uptimeMillis()
        state.longFired = false
        state.immediateShortFired = false
        state.runnable?.let { handler.removeCallbacks(it) }
        state.runnable = null

        val inSwapCombo = isInActiveSwapCombo(button)
        if (checkSwapComboBothDown()) {
            swapComboActive = true
            prefs.swapComboFirst?.let { b1 ->
                buttonStates[b1]?.runnable?.let { handler.removeCallbacks(it) }
                buttonStates[b1]?.runnable = null
            }
            prefs.swapComboSecond?.let { b2 ->
                buttonStates[b2]?.runnable?.let { handler.removeCallbacks(it) }
                buttonStates[b2]?.runnable = null
            }
            return true
        }

        if (longCmd != GamepadCommand.NONE) {
            val runnable = Runnable {
                if (state.isDown && !swapComboActive) {
                    state.longFired = true
                    longCmd.action?.let { onAction(it) }
                }
            }
            state.runnable = runnable
            handler.postDelayed(runnable, 450L)
            return true
        }

        if (!inSwapCombo) {
            state.immediateShortFired = true
            shortCmd.action?.let { return onAction(it) }
        }
        return true
    }

    private fun handleButtonUp(
        button: GamepadButton,
        onAction: (GamepadAction) -> Boolean
    ): Boolean {
        val prefs = LauncherSettings.prefs.value
        val state = buttonStates.getValue(button)
        state.runnable?.let { handler.removeCallbacks(it) }
        state.runnable = null

        val wasDown = state.isDown
        val downTime = state.downTimeMs
        val alreadyFiredLong = state.longFired
        val alreadyFiredShort = state.immediateShortFired
        val wasCombo = swapComboActive
        state.isDown = false
        state.longFired = false
        state.immediateShortFired = false

        if (!checkSwapComboAnyDown()) {
            swapComboActive = false
        }

        val shortCmd = prefs.gamepadShortBindings[button] ?: GamepadCommand.NONE
        val isStickShortcut = button == GamepadButton.L3 || button == GamepadButton.R3 ||
            shortCmd == GamepadCommand.QUICK_LAUNCH_L3 || shortCmd == GamepadCommand.QUICK_LAUNCH_R3
        if (!isStickShortcut && !prefs.gamepadNavigationEnabled) return false

        if (wasDown && !wasCombo && !alreadyFiredLong && !alreadyFiredShort) {
            val elapsed = SystemClock.uptimeMillis() - downTime
            val longCmd = prefs.gamepadLongBindings[button] ?: GamepadCommand.NONE
            if (longCmd != GamepadCommand.NONE || elapsed < 650L) {
                shortCmd.action?.let { onAction(it) }
            }
        }
        // Consume ACTION_UP for gamepad buttons so Android does not synthesize duplicate KEYCODE_BACK
        return wasDown || button != GamepadButton.A
    }

    fun handleKeyEvent(
        event: KeyEvent,
        onAction: (GamepadAction) -> Boolean
    ): Boolean {
        val button = GamepadButton.fromKeyCode(event.keyCode) ?: return false
        val capture = GamepadInputCapture.listener
        if (capture != null) {
            return when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) capture(button, true)
                    true
                }
                KeyEvent.ACTION_UP -> {
                    capture(button, false)
                    true
                }
                else -> true
            }
        }

        val dpadAction = when (button) {
            GamepadButton.DPAD_UP -> GamepadAction.DPAD_UP
            GamepadButton.DPAD_DOWN -> GamepadAction.DPAD_DOWN
            GamepadButton.DPAD_LEFT -> GamepadAction.DPAD_LEFT
            GamepadButton.DPAD_RIGHT -> GamepadAction.DPAD_RIGHT
            else -> null
        }

        if (dpadAction != null) {
            if (!LauncherSettings.prefs.value.gamepadNavigationEnabled) return false
            return when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) {
                        val handled = onAction(dpadAction)
                        if (handled) {
                            startDpadRepeat(dpadAction, onAction)
                        } else {
                            stopDpadRepeat()
                        }
                        handled
                    } else {
                        // Only consume OS repeats when our repeat runnable owns this D-Pad hold
                        activeDpadAction == dpadAction
                    }
                }
                KeyEvent.ACTION_UP -> {
                    val wasActive = activeDpadAction == dpadAction
                    if (wasActive) stopDpadRepeat()
                    wasActive
                }
                else -> false
            }
        }

        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount > 0) true else handleButtonDown(button, onAction)
            }
            KeyEvent.ACTION_UP -> handleButtonUp(button, onAction)
            else -> true
        }
    }

    fun handleGenericMotionEvent(
        event: MotionEvent,
        injectDpadKey: (Int) -> Unit,
        onAction: (GamepadAction) -> Boolean
    ): Boolean {
        if (!LauncherSettings.prefs.value.gamepadNavigationEnabled) return false
        val isJoystick = (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (!isJoystick || event.action != MotionEvent.ACTION_MOVE) return false

        var handled = false

        // Analog L2 / R2 triggers routed through the same short/long press pipeline
        val l2 = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        if (!l2Down && l2 > 0.6f) {
            l2Down = true
            val capture = GamepadInputCapture.listener
            if (capture != null) {
                capture(GamepadButton.L2, true)
                handled = true
            } else {
                handled = handleButtonDown(GamepadButton.L2, onAction) || handled
            }
        } else if (l2Down && l2 < 0.3f) {
            l2Down = false
            val capture = GamepadInputCapture.listener
            if (capture != null) {
                capture(GamepadButton.L2, false)
                handled = true
            } else {
                handled = handleButtonUp(GamepadButton.L2, onAction) || handled
            }
        }

        val r2 = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        )
        if (!r2Down && r2 > 0.6f) {
            r2Down = true
            val capture = GamepadInputCapture.listener
            if (capture != null) {
                capture(GamepadButton.R2, true)
                handled = true
            } else {
                handled = handleButtonDown(GamepadButton.R2, onAction) || handled
            }
        } else if (r2Down && r2 < 0.3f) {
            r2Down = false
            val capture = GamepadInputCapture.listener
            if (capture != null) {
                capture(GamepadButton.R2, false)
                handled = true
            } else {
                handled = handleButtonUp(GamepadButton.R2, onAction) || handled
            }
        }

        // Left stick & Hat axes
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val stickX = event.getAxisValue(MotionEvent.AXIS_X)
        val stickY = event.getAxisValue(MotionEvent.AXIS_Y)

        val x = if (abs(hatX) > 0.5f) hatX else stickX
        val y = if (abs(hatY) > 0.5f) hatY else stickY

        val dirAction: GamepadAction? = when {
            abs(x) < 0.35f && abs(y) < 0.35f -> null
            abs(x) > abs(y) && x < -0.55f -> GamepadAction.DPAD_LEFT
            abs(x) > abs(y) && x > 0.55f -> GamepadAction.DPAD_RIGHT
            abs(y) >= abs(x) && y < -0.55f -> GamepadAction.DPAD_UP
            abs(y) >= abs(x) && y > 0.55f -> GamepadAction.DPAD_DOWN
            else -> activeStickAction
        }

        if (dirAction == null) {
            activeStickAction = null
            return handled
        }

        val now = SystemClock.uptimeMillis()
        if (dirAction != activeStickAction || now - lastStickRepeatMs >= 200L) {
            activeStickAction = dirAction
            lastStickRepeatMs = now
            val consumed = onAction(dirAction)
            if (!consumed) {
                val keyCode = when (dirAction) {
                    GamepadAction.DPAD_UP -> KeyEvent.KEYCODE_DPAD_UP
                    GamepadAction.DPAD_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
                    GamepadAction.DPAD_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
                    GamepadAction.DPAD_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
                    else -> null
                }
                if (keyCode != null) {
                    injectDpadKey(keyCode)
                }
            }
            handled = true
        }

        return handled
    }
}
