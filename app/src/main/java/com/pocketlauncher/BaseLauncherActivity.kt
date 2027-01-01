package com.pocketlauncher

import android.app.ActivityManager
import android.content.Context
import android.graphics.Color
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.input.GamepadInputHandler
import com.pocketlauncher.widget.WidgetHostManager

/**
 * Shared base Activity for [MainActivity] (primary display) and [SecondaryActivity]
 * (secondary display). Centralizes locale attachment, edge-to-edge/immersive bar setup,
 * controller key/motion/touch dispatch, recents exclusion, and synced-grid reflow.
 */
abstract class BaseLauncherActivity : ComponentActivity() {
    protected lateinit var dualDisplayManager: DualDisplayManager
    protected lateinit var widgetHostManager: WidgetHostManager
    protected fun isDualDisplayInitialized(): Boolean = ::dualDisplayManager.isInitialized
    protected fun isWidgetHostInitialized(): Boolean = ::widgetHostManager.isInitialized
    protected val gamepadDispatcher = GamepadDispatcher()
    protected val gamepadInputHandler = GamepadInputHandler()

    protected var homePressTick by mutableIntStateOf(0)
    protected var homePressFromBackground by mutableStateOf(false)
    protected var isActivityStarted = false
    protected var returningFromStop = false
    protected var externalOpenPanel by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LauncherSettings.localizedContext(newBase))
    }

    protected fun setupEdgeToEdgeWindow() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
    }

    protected fun applyImmersiveSystemBars(immersiveMode: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (immersiveMode) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    protected fun excludeTaskFromRecents(exclude: Boolean) {
        runCatching {
            val am = getSystemService(ActivityManager::class.java)
            am?.appTasks?.firstOrNull { it.taskInfo.taskId == taskId }
                ?.setExcludeFromRecents(exclude)
        }
    }

    protected open fun interceptKeyEvent(event: KeyEvent): Boolean = false

    protected open fun interceptGenericMotionEvent(ev: MotionEvent): Boolean = false

    protected open fun onTouchDownEvent(event: MotionEvent) = Unit

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (interceptKeyEvent(event)) return true
        if (gamepadDispatcher.rawKeyHandler?.invoke(event) == true) {
            if (event.action == KeyEvent.ACTION_UP) {
                gamepadInputHandler.releaseIfStuck(event.keyCode)
            }
            gamepadDispatcher.usingGamepad = true
            return true
        }
        val handled = gamepadInputHandler.handleKeyEvent(event) { action ->
            gamepadDispatcher.usingGamepad = true
            dispatchMappedGamepadAction(action)
        }
        if (handled) return true
        if (LauncherSettings.prefs.value.gamepadNavigationEnabled &&
            event.keyCode == KeyEvent.KEYCODE_BUTTON_A
        ) {
            val mapped = KeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                KeyEvent.KEYCODE_DPAD_CENTER,
                event.repeatCount,
                event.metaState,
                event.deviceId,
                event.scanCode
            )
            return super.dispatchKeyEvent(mapped)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (interceptGenericMotionEvent(ev)) return true
        val hintHandled = gamepadDispatcher.handleHintStick(ev)
        val handled = gamepadInputHandler.handleGenericMotionEvent(
            event = ev,
            injectDpadKey = { keyCode ->
                super.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                super.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            },
            onAction = { action ->
                gamepadDispatcher.usingGamepad = true
                dispatchMappedGamepadAction(action)
            }
        )
        if (handled || hintHandled) return true
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            onTouchDownEvent(event)
            if (!gamepadDispatcher.hintBounds.contains(Offset(event.x, event.y))) {
                gamepadDispatcher.usingGamepad = false
            }
        }
        return super.dispatchTouchEvent(event)
    }

    protected fun dispatchMappedGamepadAction(action: GamepadAction): Boolean {
        if (gamepadDispatcher.handler?.invoke(action) == true) return true
        if (action != GamepadAction.ACTIVATE_PRIMARY) return false
        super.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        super.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
        return true
    }

    protected fun reflowSyncedGridsOnSettingsUpdate(before: LauncherPrefs, after: LauncherPrefs) {
        if (before.primary.gridColumns != after.primary.gridColumns ||
            before.primary.gridRows != after.primary.gridRows
        ) {
            val primaryHost = WidgetHostManager.getOrCreate(applicationContext, 1024)
            HomeGridRepository.reflowForGridConfig(
                context = applicationContext,
                screenKey = "primary",
                newConfig = GridConfig(after.primary.gridColumns, after.primary.gridRows)
            ) { widgetId -> primaryHost.deleteWidgetId(widgetId) }
        }
        if (before.secondary.gridColumns != after.secondary.gridColumns ||
            before.secondary.gridRows != after.secondary.gridRows
        ) {
            val secondaryHost = WidgetHostManager.getOrCreate(applicationContext, 1025)
            HomeGridRepository.reflowForGridConfig(
                context = applicationContext,
                screenKey = "secondary",
                newConfig = GridConfig(after.secondary.gridColumns, after.secondary.gridRows)
            ) { widgetId -> secondaryHost.deleteWidgetId(widgetId) }
        }
    }

    override fun onRestart() {
        super.onRestart()
        returningFromStop = true
    }

    override fun onPause() {
        super.onPause()
        AppRepository.cancelPendingLaunchRetry(display?.displayId)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && ::widgetHostManager.isInitialized) {
            widgetHostManager.refreshActiveWidgets(recreateViews = false)
        }
    }
}
