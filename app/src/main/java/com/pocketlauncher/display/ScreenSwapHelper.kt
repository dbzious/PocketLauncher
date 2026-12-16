package com.pocketlauncher.display

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.SparseArray
import android.view.Display
import android.view.accessibility.AccessibilityWindowInfo
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.LauncherSettings

object ScreenSwapHelper {
    private val transition = SwapTransitionGuard()

    fun transitionRemainingMs(): Long = transition.remainingMs(android.os.SystemClock.elapsedRealtime())

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.android.launcher3"
    )

    fun swapScreens(
        context: Context,
        windowsByDisplay: SparseArray<List<AccessibilityWindowInfo>>,
        observedPackages: Map<Int, String> = emptyMap()
    ): Boolean {
        val dualManager = DualDisplayManager(context.applicationContext)
        dualManager.refresh()
        val secondaryId = dualManager.displayState.value.secondaryDisplayId ?: return false
        if (LauncherSettings.prefs.value.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) return false

        val primaryId = Display.DEFAULT_DISPLAY

        // A null root can be a protected app window, not an empty screen. Resolve
        // only against an accessibility event for the same window ID; if neither
        // source identifies it, leave both apps untouched.
        val topWindow = topApplicationPackage(windowsByDisplay.get(primaryId), observedPackages) ?: return false
        val bottomWindow = topApplicationPackage(windowsByDisplay.get(secondaryId), observedPackages) ?: return false
        val topPkg = topWindow.takeUnless { it == context.packageName || it in ignoredPackages }
        val bottomPkg = bottomWindow.takeUnless { it == context.packageName || it in ignoredPackages }

        if (topPkg == null && bottomPkg == null) return false
        if (topPkg == bottomPkg && topPkg != null) return false
        // Resolve both components before moving either task. Never partially swap
        // simply because one of the visible apps cannot be launched.
        val pm = context.packageManager
        val topComponent = topPkg?.let { pm.getLaunchIntentForPackage(it)?.component }
        val bottomComponent = bottomPkg?.let { pm.getLaunchIntentForPackage(it)?.component }
        if (topPkg != null && topComponent == null || bottomPkg != null && bottomComponent == null) return false
        if (!transition.tryBegin(android.os.SystemClock.elapsedRealtime())) return false

        if (topComponent != null) {
            AppRepository.launchComponent(context, topComponent, secondaryId)
        }
        if (bottomComponent != null) {
            Handler(Looper.getMainLooper()).postDelayed({
                AppRepository.launchComponent(context, bottomComponent, primaryId)
            }, 120L)
        }
        return true
    }

    internal fun topApplicationPackage(
        windows: List<AccessibilityWindowInfo>?,
        observedPackages: Map<Int, String> = emptyMap()
    ): String? {
        val window = windows?.asSequence()?.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            ?.maxByOrNull { it.layer } ?: return null
        return window.root?.packageName?.toString()?.takeIf { it.isNotBlank() }
            ?: observedPackages[window.id]
    }
}
