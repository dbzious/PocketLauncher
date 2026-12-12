package com.pocketlauncher.ui.components

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.content.pm.PackageInstaller
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo

@Composable
fun rememberUninstallAppHandler(onHide: (AppInfo) -> Unit): (AppInfo) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<AppInfo?>(null) }
    var failed by remember { mutableStateOf<AppInfo?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val app = pending
        pending = null
        val status = result.data?.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_SUCCESS)
        if (app != null && (result.resultCode == Activity.RESULT_FIRST_USER || (status != null && status != PackageInstaller.STATUS_SUCCESS && status != PackageInstaller.STATUS_PENDING_USER_ACTION))) failed = app
    }
    failed?.let { app ->
        CompactDialog(
            onDismissRequest = { failed = null },
            title = { Text(stringResource(R.string.uninstall_failed_title)) },
            content = { Text(stringResource(R.string.uninstall_failed_message, app.label)) },
            footer = {
                CompactDialogButton(onClick = { failed = null }) { Text(stringResource(R.string.action_cancel)) }
                CompactDialogButton(onClick = { failed = null; onHide(app) }) { Text(stringResource(R.string.menu_hide_app)) }
            }
        )
    }
    return { app ->
        val flags = runCatching { context.packageManager.getApplicationInfo(app.packageName, 0).flags }.getOrDefault(0)
        val protectedSystemApp = flags and ApplicationInfo.FLAG_SYSTEM != 0 && flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
        if (protectedSystemApp) failed = app else {
            pending = app
            val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)).putExtra(Intent.EXTRA_RETURN_RESULT, true)
            runCatching { launcher.launch(intent) }.onFailure { pending = null; failed = app }
        }
    }
}
