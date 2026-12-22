package com.pocketlauncher.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.pocketlauncher.SecondaryActivity
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.display.ScreenSwapHelper

class SecondaryHomeAccessibilityService : AccessibilityService() {

    private lateinit var dualDisplayManager: DualDisplayManager
    private lateinit var displayManager: DisplayManager
    private val handler = Handler(Looper.getMainLooper())
    private var comboFirstDown = false
    private var comboSecondDown = false
    private var comboTriggered = false
    private var lastRequestedQuickSettings: Boolean? = null
    private val observedWindowPackages = LinkedHashMap<Int, String>()
    private val swapComboRunnable = Runnable {
        if (LauncherSettings.prefs.value.screenSwapEnabled && comboFirstDown && comboSecondDown && !comboTriggered) {
            comboTriggered = true
            ScreenSwapHelper.swapScreens(applicationContext, windowsOnAllDisplays, observedWindowPackages)
        }
    }

    companion object {
        private var activeInstance: java.lang.ref.WeakReference<SecondaryHomeAccessibilityService>? = null

        fun isAvailable(): Boolean = activeInstance?.get() != null

        fun setCursorVisible(visible: Boolean) {
            val service = activeInstance?.get() ?: return
            service.handler.post { service.setCursorOverlayVisible(visible) }
        }

        fun moveCursorBy(dx: Float, dy: Float) {
            val service = activeInstance?.get() ?: return
            service.handler.post { service.moveCursorOverlayBy(dx, dy) }
        }

        fun tapAtCursor() {
            val service = activeInstance?.get() ?: return
            service.handler.post { service.dispatchCursorTap(durationMs = 45L) }
        }

        fun longPressAtCursor() {
            val service = activeInstance?.get() ?: return
            service.handler.post { service.dispatchCursorTap(durationMs = 550L) }
        }

        fun scrollAtCursor(dy: Float) {
            val service = activeInstance?.get() ?: return
            service.handler.post { service.dispatchCursorScroll(dy) }
        }

        fun performTopGlobalAction(action: Int): Boolean {
            val service = activeInstance?.get() ?: return false
            return service.performGlobalAction(action)
        }

        fun swapScreens(): Boolean {
            val service = activeInstance?.get() ?: return false
            return ScreenSwapHelper.swapScreens(
                service.applicationContext,
                service.windowsOnAllDisplays,
                service.observedWindowPackages
            )
        }

        fun openSystemPanel(quickSettings: Boolean): Boolean {
            val service = activeInstance?.get() ?: return false
            val dismissAvailable = service.systemActions.any { it.id == GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE }
            if (!dismissAvailable) service.lastRequestedQuickSettings = null
            if (dismissAvailable && service.lastRequestedQuickSettings == quickSettings) {
                val dismissed = service.performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                if (dismissed) service.lastRequestedQuickSettings = null
                return dismissed
            }
            if (dismissAvailable && service.lastRequestedQuickSettings == false && quickSettings) {
                val display = service.displayManager.getDisplay(Display.DEFAULT_DISPLAY)
                if (display != null) {
                    val metrics = android.util.DisplayMetrics()
                    @Suppress("DEPRECATION")
                    display.getRealMetrics(metrics)
                    val path = Path().apply {
                        moveTo(metrics.widthPixels * 0.5f, metrics.heightPixels * 0.12f)
                        lineTo(metrics.widthPixels * 0.5f, metrics.heightPixels * 0.78f)
                    }
                    val gesture = GestureDescription.Builder()
                        .setDisplayId(display.displayId)
                        .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
                        .build()
                    if (service.dispatchGesture(gesture, null, null)) {
                        service.lastRequestedQuickSettings = true
                        return true
                    }
                }
            }
            val opened = service.performGlobalAction(if (quickSettings) GLOBAL_ACTION_QUICK_SETTINGS else GLOBAL_ACTION_NOTIFICATIONS)
            if (opened) service.lastRequestedQuickSettings = quickSettings
            return opened
        }

        fun swapFromService(): Boolean {
            val svc = activeInstance?.get() ?: return false
            return ScreenSwapHelper.swapScreens(svc.applicationContext, svc.windowsOnAllDisplays, svc.observedWindowPackages)
        }

        fun isEnabled(context: Context): Boolean {
            val expected = android.content.ComponentName(
                context,
                SecondaryHomeAccessibilityService::class.java
            ).flattenToString()
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }

    @Volatile
    private var cachedSecondaryDisplayId: Int? = null

    @Volatile
    private var cachedBundle: Bundle? = null

    private val cachedIntent: Intent by lazy {
        Intent(applicationContext, SecondaryActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_SECONDARY_HOME)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = updateCachedDisplay()
        override fun onDisplayRemoved(displayId: Int) = updateCachedDisplay()
        override fun onDisplayChanged(displayId: Int) {}
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        LauncherSettings.load(applicationContext)
        dualDisplayManager = DualDisplayManager(applicationContext)
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.registerDisplayListener(displayListener, null)
        updateCachedDisplay()
        activeInstance = java.lang.ref.WeakReference(this)
        SecondaryActivity.closeIfHomeNotSelected(this)
    }

    override fun onDestroy() {
        removeCursorOverlay()
        activeInstance = null
        handler.removeCallbacks(swapComboRunnable)
        handler.removeCallbacks(restoreSecondaryAfterSwap)
        if (::displayManager.isInitialized) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
        }
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        if (com.pocketlauncher.input.GamepadInputCapture.isCapturingSwapCombo) return false
        val prefs = LauncherSettings.prefs.value
        if (!prefs.screenSwapEnabled) {
            comboFirstDown = false
            comboSecondDown = false
            comboTriggered = false
            handler.removeCallbacks(swapComboRunnable)
            return false
        }
        val firstBtn = prefs.swapComboFirst
        val secondBtn = prefs.swapComboSecond
        if (firstBtn != null && secondBtn != null && firstBtn != secondBtn) {
            val matchesFirst = firstBtn.matchesKeyCode(event.keyCode)
            val matchesSecond = secondBtn.matchesKeyCode(event.keyCode)
            if (matchesFirst || matchesSecond) {
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (matchesFirst) comboFirstDown = true
                        if (matchesSecond) comboSecondDown = true
                        if (comboFirstDown && comboSecondDown && !comboTriggered && event.repeatCount == 0) {
                            handler.removeCallbacks(swapComboRunnable)
                            handler.postDelayed(swapComboRunnable, 750L)
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        if (matchesFirst) comboFirstDown = false
                        if (matchesSecond) comboSecondDown = false
                        if (!comboFirstDown || !comboSecondDown) {
                            handler.removeCallbacks(swapComboRunnable)
                            comboTriggered = false
                        }
                    }
                }
            }
        }
        return false
    }

    private fun updateCachedDisplay() {
        dualDisplayManager.refresh()
        val secId = dualDisplayManager.displayState.value.secondaryDisplayId
        cachedSecondaryDisplayId = secId
        cachedBundle = secId?.let { id ->
            ActivityOptions.makeCustomAnimation(applicationContext, 0, 0)
                .setLaunchDisplayId(id)
                .toBundle()
        }
    }

    private val restoreSecondaryAfterSwap = Runnable {
        val displayId = cachedSecondaryDisplayId ?: return@Runnable
        if (com.pocketlauncher.display.DefaultHome.isPocketLauncher(this) &&
            LauncherSettings.prefs.value.isDualScreenActive() &&
            ScreenSwapHelper.topApplicationPackage(windowsOnAllDisplays.get(displayId), observedWindowPackages) == "com.android.launcher3") {
            launchSecondaryHomeFast()
        }
    }

    private fun launchSecondaryHomeFast() {
        if (!com.pocketlauncher.display.DefaultHome.isPocketLauncher(this)) return
        if (cachedSecondaryDisplayId == null || cachedBundle == null) {
            updateCachedDisplay()
        }
        val bundle = cachedBundle ?: return
        runCatching { startActivity(cachedIntent, bundle) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val eventPackage = event.packageName?.toString()
        if (event.windowId >= 0 && !eventPackage.isNullOrBlank()) {
            observedWindowPackages.remove(event.windowId)
            observedWindowPackages[event.windowId] = eventPackage
            if (observedWindowPackages.size > 100) observedWindowPackages.remove(observedWindowPackages.keys.first())
        }
        val isDefaultHome = com.pocketlauncher.display.DefaultHome.isPocketLauncher(this)
        if (!isDefaultHome) {
            SecondaryActivity.closeIfHomeNotSelected(this)
            return
        }
        if (LauncherSettings.prefs.value.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        if (pkg == "com.android.launcher3" &&
            cls == "com.android.launcher3.secondarydisplay.SecondaryDisplayLauncher"
        ) {
            val remaining = ScreenSwapHelper.transitionRemainingMs()
            if (remaining > 0L) {
                // The system briefly exposes its secondary Home while moving an app.
                // Check the final foreground window before restoring PocketLauncher.
                handler.removeCallbacks(restoreSecondaryAfterSwap)
                handler.postDelayed(restoreSecondaryAfterSwap, remaining + 100L)
            } else {
                launchSecondaryHomeFast()
            }
        }
    }

    private var cursorWindowManager: WindowManager? = null
    private var cursorView: View? = null
    private var cursorLayoutParams: WindowManager.LayoutParams? = null
    private var cursorX = -1f
    private var cursorY = -1f
    private var topDisplayWidth = 1080
    private var topDisplayHeight = 1920
    private var cursorSizePx = 72

    private fun ensureTopDisplayMetrics() {
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val metrics = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        display.getRealMetrics(metrics)
        if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
            topDisplayWidth = metrics.widthPixels
            topDisplayHeight = metrics.heightPixels
        }
        cursorSizePx = (24 * resources.displayMetrics.density).toInt().coerceAtLeast(28)
        if (cursorX < 0f || cursorY < 0f) {
            cursorX = topDisplayWidth * 0.5f
            cursorY = topDisplayHeight * 0.5f
        }
    }

    private fun setCursorOverlayVisible(visible: Boolean) {
        if (!visible) {
            removeCursorOverlay()
            return
        }
        ensureTopDisplayMetrics()
        if (cursorView != null) {
            cursorView?.visibility = View.VISIBLE
            return
        }
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val displayContext = createDisplayContext(display)
        val wm = displayContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val view = ImageView(displayContext).apply {
            setImageResource(com.pocketlauncher.R.drawable.ic_cursor_arrow)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val lp = WindowManager.LayoutParams(
            cursorSizePx,
            cursorSizePx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val hotSpotX = (cursorSizePx * (4.6f / 24f)).toInt()
            val hotSpotY = (cursorSizePx * (3.4f / 24f)).toInt()
            x = cursorX.toInt() - hotSpotX
            y = cursorY.toInt() - hotSpotY
        }
        runCatching {
            wm.addView(view, lp)
            cursorWindowManager = wm
            cursorView = view
            cursorLayoutParams = lp
        }
    }

    private fun moveCursorOverlayBy(dx: Float, dy: Float) {
        ensureTopDisplayMetrics()
        if (cursorView == null) setCursorOverlayVisible(true)
        cursorX = (cursorX + dx).coerceIn(1f, (topDisplayWidth - 2).toFloat())
        cursorY = (cursorY + dy).coerceIn(1f, (topDisplayHeight - 2).toFloat())
        val wm = cursorWindowManager ?: return
        val view = cursorView ?: return
        val lp = cursorLayoutParams ?: return
        val hotSpotX = (cursorSizePx * (4.6f / 24f)).toInt()
        val hotSpotY = (cursorSizePx * (3.4f / 24f)).toInt()
        lp.x = cursorX.toInt() - hotSpotX
        lp.y = cursorY.toInt() - hotSpotY
        runCatching { wm.updateViewLayout(view, lp) }
    }

    private fun removeCursorOverlay() {
        val wm = cursorWindowManager
        val view = cursorView
        if (wm != null && view != null) {
            runCatching { wm.removeViewImmediate(view) }
        }
        cursorWindowManager = null
        cursorView = null
        cursorLayoutParams = null
    }

    private fun dispatchCursorTap(durationMs: Long) {
        ensureTopDisplayMetrics()
        val x = cursorX.coerceIn(1f, (topDisplayWidth - 2).toFloat())
        val y = cursorY.coerceIn(1f, (topDisplayHeight - 2).toFloat())
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .setDisplayId(Display.DEFAULT_DISPLAY)
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    private fun dispatchCursorScroll(dy: Float) {
        ensureTopDisplayMetrics()
        val x = cursorX.coerceIn(1f, (topDisplayWidth - 2).toFloat())
        val startY = cursorY.coerceIn(1f, (topDisplayHeight - 2).toFloat())
        val endY = (startY + dy).coerceIn(1f, (topDisplayHeight - 2).toFloat())
        if (kotlin.math.abs(endY - startY) < 2f) return
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .setDisplayId(Display.DEFAULT_DISPLAY)
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 140L))
            .build()
        runCatching { dispatchGesture(gesture, null, null) }
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        removeCursorOverlay()
        return super.onUnbind(intent)
    }
}
