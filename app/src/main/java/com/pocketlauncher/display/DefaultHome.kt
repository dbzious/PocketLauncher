package com.pocketlauncher.display

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Resolve the user's actual primary Home choice, not the secondary-home resolver. */
object DefaultHome {
    fun canShowSecondary(context: Context): Boolean =
        isPocketLauncher(context) || LauncherPresence.primaryVisible || LauncherPresence.choosingHomeForTour

    fun isPocketLauncher(context: Context): Boolean {
        val manager = context.getSystemService(RoleManager::class.java)
        if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            return manager.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == context.packageName
    }
}
