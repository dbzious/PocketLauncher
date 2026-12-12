package com.pocketlauncher.display

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import com.pocketlauncher.SecondaryActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DisplayState(
    val primaryDisplayId: Int = Display.DEFAULT_DISPLAY,
    val secondaryDisplayId: Int? = null,
    val secondaryDisplayName: String? = null
) {
    val hasSecondaryDisplay: Boolean get() = secondaryDisplayId != null
}

class DualDisplayManager(private val context: Context) {

    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    private val _displayState = MutableStateFlow(readDisplays().also { updateGlobalFlag(it) })
    val displayState: StateFlow<DisplayState> = _displayState.asStateFlow()

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refresh()
        override fun onDisplayRemoved(displayId: Int) = refresh()
        override fun onDisplayChanged(displayId: Int) = refresh()
    }

    fun startListening() {
        refresh()
        displayManager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
    }

    fun stopListening() {
        displayManager.unregisterDisplayListener(listener)
    }

    fun refresh() {
        val state = readDisplays()
        _displayState.value = state
        updateGlobalFlag(state)
    }

    companion object {
        private val _hasDualDisplay = MutableStateFlow(false)
        val hasDualDisplay: StateFlow<Boolean> = _hasDualDisplay.asStateFlow()
        val isDualDisplayHardware: Boolean get() = _hasDualDisplay.value

        private fun updateGlobalFlag(state: DisplayState) {
            _hasDualDisplay.value = state.hasSecondaryDisplay
        }
    }

    private fun readDisplays(): DisplayState {
        val displays = displayManager.displays
        val primary = displays.firstOrNull { it.displayId == Display.DEFAULT_DISPLAY }
        val secondary = displays.firstOrNull {
            it.displayId != Display.DEFAULT_DISPLAY && it.state != Display.STATE_OFF
        } ?: displays.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }

        return DisplayState(
            primaryDisplayId = primary?.displayId ?: Display.DEFAULT_DISPLAY,
            secondaryDisplayId = secondary?.displayId,
            secondaryDisplayName = secondary?.name
        )
    }

    fun launchSecondaryActivity(targetDisplayId: Int? = _displayState.value.secondaryDisplayId): Boolean {
        val displayId = targetDisplayId ?: return false
        if (!DefaultHome.canShowSecondary(context)) return false
        // The primary launcher can resume briefly while tasks change displays.
        // Bringing secondary Home forward here would cover the incoming app.
        if (ScreenSwapHelper.transitionRemainingMs() > 0L) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_SECONDARY_HOME)
                setPackage(context.packageName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            }
            val options = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
            context.startActivity(intent, options.toBundle())
            true
        }.getOrDefault(false)
    }
}
