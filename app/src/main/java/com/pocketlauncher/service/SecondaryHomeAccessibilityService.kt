package com.pocketlauncher.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.Display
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
            ScreenSwapHelper.swapScreens(applicationContext, windowsOnAllDisplays, observedWindowPackages) { windowsOnAllDisplays }
        }
    }

    companion object {
        private var activeInstance: java.lang.ref.WeakReference<SecondaryHomeAccessibilityService>? = null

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
            return ScreenSwapHelper.swapScreens(svc.applicationContext, svc.windowsOnAllDisplays, svc.observedWindowPackages) { svc.windowsOnAllDisplays }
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

    override fun onInterrupt() {}
}
