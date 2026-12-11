package com.pocketlauncher.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdateAvailableDialog(version: String, downloading: Boolean, progress: Float?, onDismiss: () -> Unit, onDownload: () -> Unit) {
    CompactDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text(stringResource(R.string.update_available_title, version), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) },
        content = {
            Text(stringResource(R.string.update_available_message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (downloading) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.update_downloading), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                if (progress != null) LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                else LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        },
        footer = {
            CompactDialogButton(enabled = !downloading, onClick = onDismiss) { Text(stringResource(R.string.action_not_now)) }
            CompactDialogButton(enabled = !downloading, onClick = onDownload) { Text(stringResource(R.string.action_update_now)) }
        }
    )
}
