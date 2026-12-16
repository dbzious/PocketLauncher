package com.pocketlauncher.ui.home

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.ui.components.ShortcutPopupMenu

@Composable
internal fun FolderItemPopup(app: AppInfo, label: String, isSecondaryScreen: Boolean, hasSecondaryDisplay: Boolean, gamepadFocus: Boolean, lockLayout: Boolean, preferredScreen: String?, onLaunchShortcut: (String, String) -> Unit, onEdit: () -> Unit, onRemove: (() -> Unit)?, onChangeCategory: (() -> Unit)? = null, onChangePreferredScreen: () -> Unit, onUninstall: (AppInfo) -> Unit, onOpenOppositeScreen: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun open(action: String) {
        val intent = Intent(action).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
    var shortcuts by remember(app.packageName) { mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>?>(null) }
    LaunchedEffect(app.packageName) { shortcuts = com.pocketlauncher.data.AppShortcutsManager.loadShortcutsForPackage(context, app.packageName) }
    if (shortcuts != null) ShortcutPopupMenu(
        appLabel = label, isSecondaryScreen = isSecondaryScreen,
        hasSecondaryDisplay = hasSecondaryDisplay, gamepadFocus = gamepadFocus,
        lockLayout = lockLayout, preferredScreen = preferredScreen,
        nativeShortcuts = shortcuts.orEmpty(), onLaunchShortcut = { onLaunchShortcut(it.packageName, it.id) },
        onEditShortcut = onEdit, onChangeCategory = onChangeCategory, onChangePreferredScreen = onChangePreferredScreen,
        showRemoveShortcut = onRemove != null,
        onOpenAppInfo = { open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) },
        onOpenOppositeScreen = onOpenOppositeScreen, onRemoveShortcut = { onRemove?.invoke() },
        onUninstallApp = { onUninstall(app) }, onDismiss = onDismiss
    )
}
