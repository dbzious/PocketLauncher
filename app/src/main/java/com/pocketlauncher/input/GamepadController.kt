package com.pocketlauncher.input

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.pocketlauncher.data.LauncherSettings
import kotlin.math.abs

enum class GamepadAction {
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    BUTTON_A,
    BUTTON_A_LONG,
    BUTTON_B,
    BUTTON_X,
    BUTTON_Y,
    BUTTON_L1,
    BUTTON_R1,
    BUTTON_L2,
    BUTTON_R2,
    BUTTON_L3,
    BUTTON_R3,
    BUTTON_START,
    BUTTON_SELECT
}

class GamepadDispatcher {
    var handler: ((GamepadAction) -> Boolean)? = null
}

class GamepadInputHandler {
    private val handler = Handler(Looper.getMainLooper())
    private var lastDpadRepeatMs = 0L
    private var lastStickRepeatMs = 0L
    private var activeStickAction: GamepadAction? = null
    private var l2Down = false
    private var r2Down = false
    private var aButtonDown = false
    private var aLongPressFired = false
    private var aLongPressRunnable: Runnable? = null

    fun cancelPending() {
        aLongPressRunnable?.let { handler.removeCallbacks(it) }
        aLongPressRunnable = null
        aButtonDown = false
        aLongPressFired = false
        activeStickAction = null
        l2Down = false
        r2Down = false
    }

    fun handleKeyEvent(
        event: KeyEvent,
        onAction: (GamepadAction) -> Boolean
    ): Boolean {
        val action = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.DPAD_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DPAD_DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.DPAD_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.DPAD_RIGHT
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> GamepadAction.BUTTON_A
            KeyEvent.KEYCODE_BUTTON_B -> GamepadAction.BUTTON_B
            KeyEvent.KEYCODE_BUTTON_X -> GamepadAction.BUTTON_X
            KeyEvent.KEYCODE_BUTTON_Y -> GamepadAction.BUTTON_Y
            KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.BUTTON_L1
            KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.BUTTON_R1
            KeyEvent.KEYCODE_BUTTON_L2 -> GamepadAction.BUTTON_L2
            KeyEvent.KEYCODE_BUTTON_R2 -> GamepadAction.BUTTON_R2
            KeyEvent.KEYCODE_BUTTON_THUMBL -> GamepadAction.BUTTON_L3
            KeyEvent.KEYCODE_BUTTON_THUMBR -> GamepadAction.BUTTON_R3
            KeyEvent.KEYCODE_BUTTON_START -> GamepadAction.BUTTON_START
            KeyEvent.KEYCODE_BUTTON_SELECT -> GamepadAction.BUTTON_SELECT
            else -> return false
        }

        val isStickShortcut = action == GamepadAction.BUTTON_L3 || action == GamepadAction.BUTTON_R3
        if (!isStickShortcut && !LauncherSettings.prefs.value.gamepadNavigationEnabled) return false

        if (action == GamepadAction.BUTTON_A) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount > 0 || aButtonDown) return true
                    aButtonDown = true
                    aLongPressFired = false
                    aLongPressRunnable?.let { handler.removeCallbacks(it) }
                    val runnable = Runnable {
                        if (aButtonDown) {
                            aLongPressFired = true
                            onAction(GamepadAction.BUTTON_A_LONG)
                        }
                    }
                    aLongPressRunnable = runnable
                    handler.postDelayed(runnable, 450L)
                    return true
                }
                KeyEvent.ACTION_UP -> {
                    aLongPressRunnable?.let { handler.removeCallbacks(it) }
                    aLongPressRunnable = null
                    val wasDown = aButtonDown
                    val alreadyFiredLong = aLongPressFired
                    aButtonDown = false
                    aLongPressFired = false
                    if (wasDown && !alreadyFiredLong) {
                        onAction(GamepadAction.BUTTON_A)
                    }
                    return true
                }
            }
            return true
        }

        val isDpad = action == GamepadAction.DPAD_UP ||
            action == GamepadAction.DPAD_DOWN ||
            action == GamepadAction.DPAD_LEFT ||
            action == GamepadAction.DPAD_RIGHT

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (!isDpad && event.repeatCount > 0) {
                return true
            }
            if (isDpad && event.repeatCount > 0) {
                val now = SystemClock.uptimeMillis()
                if (now - lastDpadRepeatMs < 150L) return true
                lastDpadRepeatMs = now
            } else if (isDpad) {
                lastDpadRepeatMs = SystemClock.uptimeMillis()
            }
            return onAction(action)
        }

        if (event.action == KeyEvent.ACTION_UP) {
            // Consume BUTTON_B up so Android does not synthesize a duplicate KEYCODE_BACK
            if (action == GamepadAction.BUTTON_B ||
                action == GamepadAction.BUTTON_X ||
                action == GamepadAction.BUTTON_Y ||
                action == GamepadAction.BUTTON_L1 ||
                action == GamepadAction.BUTTON_R1 ||
                action == GamepadAction.BUTTON_L2 ||
                action == GamepadAction.BUTTON_R2 ||
                action == GamepadAction.BUTTON_L3 ||
                action == GamepadAction.BUTTON_R3 ||
                action == GamepadAction.BUTTON_START ||
                action == GamepadAction.BUTTON_SELECT
            ) {
                return true
            }
        }
        return false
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

        // Analog L2 / R2 triggers
        val l2 = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE)
        )
        if (!l2Down && l2 > 0.6f) {
            l2Down = true
            handled = onAction(GamepadAction.BUTTON_L2) || handled
        } else if (l2Down && l2 < 0.3f) {
            l2Down = false
        }

        val r2 = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS)
        )
        if (!r2Down && r2 > 0.6f) {
            r2Down = true
            handled = onAction(GamepadAction.BUTTON_R2) || handled
        } else if (r2Down && r2 < 0.3f) {
            r2Down = false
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
