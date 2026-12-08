package com.pocketlauncher.display

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.SparseArray
import android.view.Display
import android.view.accessibility.AccessibilityWindowInfo
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.LauncherSettings

object ScreenSwapHelper {

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.android.launcher3"
    )

    fun swapScreens(
        context: Context,
        windowsByDisplay: SparseArray<List<AccessibilityWindowInfo>>? = null
    ): Boolean {
        val dualManager = DualDisplayManager(context.applicationContext)
        dualManager.refresh()
        val secondaryId = dualManager.displayState.value.secondaryDisplayId ?: return false
        if (LauncherSettings.prefs.value.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) return false

        val primaryId = Display.DEFAULT_DISPLAY

        val topPkg = if (windowsByDisplay != null) {
            findPackageOnDisplay(windowsByDisplay.get(primaryId), context.packageName)
        } else {
            AppRepository.getLastLaunchedPackage(primaryId)
        }
        val bottomPkg = if (windowsByDisplay != null) {
            findPackageOnDisplay(windowsByDisplay.get(secondaryId), context.packageName)
        } else {
            AppRepository.getLastLaunchedPackage(secondaryId)
        }

        if (topPkg == null && bottomPkg == null) return false
        if (topPkg == bottomPkg && topPkg != null) return false

        val pm = context.packageManager
        val handler = Handler(Looper.getMainLooper())

        fun launchOnDisplay(pkg: String, displayId: Int) {
            val intent = pm.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                )
            } ?: return
            val bundle = ActivityOptions.makeBasic()
                .setLaunchDisplayId(displayId)
                .toBundle()
            handler.post {
                runCatching { context.applicationContext.startActivity(intent, bundle) }
            }
        }

        fun bringLauncherToDisplay(displayId: Int) {
            val isPrimary = displayId == primaryId
            val cls = if (isPrimary) {
                com.pocketlauncher.MainActivity::class.java
            } else {
                com.pocketlauncher.SecondaryActivity::class.java
            }
            val intent = Intent(context.applicationContext, cls).apply {
                action = Intent.ACTION_MAIN
                addCategory(if (isPrimary) Intent.CATEGORY_HOME else Intent.CATEGORY_SECONDARY_HOME)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            val bundle = ActivityOptions.makeCustomAnimation(context.applicationContext, 0, 0)
                .setLaunchDisplayId(displayId)
                .toBundle()
            handler.postDelayed({
                runCatching { context.applicationContext.startActivity(intent, bundle) }
            }, 100L)
        }

        if (topPkg != null && bottomPkg != null) {
            launchOnDisplay(topPkg, secondaryId)
            handler.postDelayed({ launchOnDisplay(bottomPkg, primaryId) }, 120L)
        } else if (topPkg != null) {
            launchOnDisplay(topPkg, secondaryId)
            bringLauncherToDisplay(primaryId)
        } else if (bottomPkg != null) {
            launchOnDisplay(bottomPkg, primaryId)
            bringLauncherToDisplay(secondaryId)
        }
        return true
    }

    private fun findPackageOnDisplay(
        windows: List<AccessibilityWindowInfo>?,
        selfPackage: String
    ): String? {
        if (windows.isNullOrEmpty()) return null
        val appWindow = windows
            .filter {
                it.type == AccessibilityWindowInfo.TYPE_APPLICATION
            }
            .maxByOrNull { it.layer } ?: return null
        val pkg = appWindow.root?.packageName?.toString() ?: return null
        if (pkg == selfPackage || pkg in ignoredPackages) return null
        return pkg
    }
}
