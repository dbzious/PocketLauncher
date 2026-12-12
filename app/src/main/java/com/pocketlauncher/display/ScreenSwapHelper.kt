package com.pocketlauncher.display

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.SparseArray
import android.view.Display
import android.view.accessibility.AccessibilityWindowInfo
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
        observedPackages: Map<Int, String> = emptyMap(),
        currentWindows: () -> SparseArray<List<AccessibilityWindowInfo>> = { windowsByDisplay }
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
        if (!transition.tryBegin(android.os.SystemClock.elapsedRealtime())) return false

        val pm = context.packageManager
        val handler = Handler(Looper.getMainLooper())

        fun launchOnDisplay(pkg: String, displayId: Int) {
            val intent = pm.getLaunchIntentForPackage(pkg)?.apply {
                // Keep the existing task stack when reparenting it to the other display.
                flags = (flags and Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED.inv()) or Intent.FLAG_ACTIVITY_NEW_TASK
            } ?: return
            val bundle = ActivityOptions.makeBasic()
                .setLaunchDisplayId(displayId)
                .toBundle()
            handler.post {
                runCatching { context.applicationContext.startActivity(intent, bundle) }
            }
        }

        fun retryIfReturnedHome(pkg: String, displayId: Int) {
            handler.postDelayed({
                // Some apps close their activity while Android reparents the task.
                // Retry once only when the destination actually fell back to Home;
                // never bring an app over another app the user opened in the meantime.
                val foreground = topApplicationPackage(currentWindows().get(displayId), observedPackages)
                if (LauncherSettings.prefs.value.isDualScreenActive() &&
                    (foreground == context.packageName || foreground in ignoredPackages)) {
                    launchOnDisplay(pkg, displayId)
                }
            }, 1_800L)
        }

        if (topPkg != null) {
            launchOnDisplay(topPkg, secondaryId)
            retryIfReturnedHome(topPkg, secondaryId)
        }
        if (bottomPkg != null) {
            handler.postDelayed({ launchOnDisplay(bottomPkg, primaryId) }, 120L)
            retryIfReturnedHome(bottomPkg, primaryId)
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
