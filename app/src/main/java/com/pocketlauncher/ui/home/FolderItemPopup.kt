package com.pocketlauncher.ui.home

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.ui.components.ShortcutPopupMenu

@Composable
internal fun FolderItemPopup(app: AppInfo, label: String, isSecondaryScreen: Boolean, hasSecondaryDisplay: Boolean, gamepadFocus: Boolean, onOpenOppositeScreen: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun open(action: String) {
        val intent = Intent(action).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
    ShortcutPopupMenu(
        appLabel = label, isSecondaryScreen = isSecondaryScreen,
        hasSecondaryDisplay = hasSecondaryDisplay, gamepadFocus = gamepadFocus,
        lockLayout = true, onOpenAppInfo = { open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) },
        onOpenOppositeScreen = onOpenOppositeScreen, onRemoveShortcut = {},
        onUninstallApp = { open(Intent.ACTION_DELETE) }, onDismiss = onDismiss
    )
}
