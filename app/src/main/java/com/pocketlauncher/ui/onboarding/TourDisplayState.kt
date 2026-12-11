package com.pocketlauncher.ui.onboarding

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/** Shared by the two launcher activities, which run in the same process. */
object TourDisplayState {
    private val _dualTourVisible = MutableStateFlow(false)
    val dualTourVisible = _dualTourVisible.asStateFlow()
    private var owner: WeakReference<Any>? = null

    var onControllerKey: ((android.view.KeyEvent) -> Boolean)? = null

    fun setDualTourVisible(visible: Boolean, activity: Any) {
        if (visible) {
            owner = WeakReference(activity)
            _dualTourVisible.value = true
        } else if (owner?.get() === activity) {
            owner = null
            _dualTourVisible.value = false
        }
    }
}
