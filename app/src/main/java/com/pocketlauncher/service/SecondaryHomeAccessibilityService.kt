package com.pocketlauncher.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import com.pocketlauncher.SecondaryActivity
import com.pocketlauncher.display.DualDisplayManager

class SecondaryHomeAccessibilityService : AccessibilityService() {

    private lateinit var dualDisplayManager: DualDisplayManager
    private lateinit var displayManager: DisplayManager

    @Volatile
    private var cachedSecondaryDisplayId: Int? = null

    @Volatile
    private var cachedBundle: Bundle? = null

    private val cachedIntent: Intent by lazy {
        Intent(applicationContext, SecondaryActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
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
        dualDisplayManager = DualDisplayManager(applicationContext)
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.registerDisplayListener(displayListener, null)
        updateCachedDisplay()
    }

    override fun onDestroy() {
        if (::displayManager.isInitialized) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
        }
        super.onDestroy()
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

    private fun launchSecondaryHomeFast() {
        if (cachedSecondaryDisplayId == null || cachedBundle == null) {
            updateCachedDisplay()
        }
        val bundle = cachedBundle ?: return
        runCatching { startActivity(cachedIntent, bundle) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        if (pkg == "com.android.launcher3" &&
            cls == "com.android.launcher3.secondarydisplay.SecondaryDisplayLauncher"
        ) {
            launchSecondaryHomeFast()
        }
    }

    override fun onInterrupt() {}
}
