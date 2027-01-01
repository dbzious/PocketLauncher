package com.pocketlauncher.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.ui.components.CompactConfirmDialog
import com.pocketlauncher.ui.games.GameHubWelcomeTour
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsGameHubPage(
    context: Context,
    prefs: LauncherPrefs,
    isDualScreenActive: Boolean = prefs.isDualScreenActive(),
    onOpenPocketHubSettings: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var showTourDialog by remember { mutableStateOf(false) }
    val isHubConfigured = !prefs.gameHubRomsTreeUri.isNullOrBlank() || prefs.gameHubTourCompleted

    LaunchedEffect(Unit) {
        GameLibraryRepository.loadCacheIfNeeded(context)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Master toggle card (+ host screen selector on dual-screen when in BOTH mode)
        SettingsCard {
            SwitchRow(
                title = stringResource(R.string.settings_pocket_hub_enable),
                subtitle = stringResource(R.string.settings_pocket_hub_enable_sub),
                checked = prefs.gameHubEnabled,
                onCheckedChange = { LauncherSettings.setGameHubEnabled(context, it) }
            )
            if (isDualScreenActive && prefs.gameHubEnabled && prefs.gameHubDisplayMode == "BOTH") {
                SectionDivider()
                val isBottomHost = prefs.gameHubPreferredHostScreen == "secondary"
                SwitchRow(
                    title = stringResource(R.string.settings_game_hub_host_screen_title),
                    subtitle = stringResource(
                        if (isBottomHost) R.string.settings_game_hub_host_screen_bottom
                        else R.string.settings_game_hub_host_screen_top
                    ),
                    checked = isBottomHost,
                    onCheckedChange = { bottom ->
                        LauncherSettings.setGameHubPreferredHostScreen(
                            context,
                            if (bottom) "secondary" else "primary"
                        )
                    }
                )
            }
        }

        val parentFocus = LocalSettingsFocus.current
        CompositionLocalProvider(
            LocalSettingsFocus provides if (prefs.gameHubEnabled) parentFocus else null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (prefs.gameHubEnabled) 1f else 0.40f)
                    .focusProperties { canFocus = prefs.gameHubEnabled }
                    .then(
                        if (!prefs.gameHubEnabled) {
                            Modifier.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        } else Modifier
                    )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Direct shortcut to in-hub Settings + Setup Assistant
                    SettingsCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.pocket_hub_group_assistant),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_game_hub_in_hub_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val primaryAction = {
                                if (isHubConfigured) onOpenPocketHubSettings() else showTourDialog = true
                            }
                            Button(
                                onClick = primaryAction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = primaryAction)
                            ) {
                                Icon(
                                    imageVector = if (isHubConfigured) Icons.Rounded.Tune else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(
                                        if (isHubConfigured) R.string.settings_game_hub_open_settings
                                        else R.string.game_hub_tour_relaunch
                                    )
                                )
                            }
                            if (isHubConfigured) {
                                FilledTonalButton(
                                    onClick = { showTourDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(onActivate = { showTourDialog = true })
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.game_hub_tour_relaunch))
                                }
                            }
                        }
                    }

                    // Maintenance / Danger zone card
                    var showDeleteAllDialog by remember { mutableStateOf(false) }
                    var isDeletingAll by remember { mutableStateOf(false) }
                    SettingsCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_game_hub_maintenance_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = stringResource(R.string.settings_game_hub_delete_all_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showDeleteAllDialog = true },
                                enabled = !isDeletingAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { if (!isDeletingAll) showDeleteAllDialog = true })
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_game_hub_delete_all_title),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (showDeleteAllDialog) {
                        CompactConfirmDialog(
                            title = stringResource(R.string.settings_game_hub_delete_all_confirm_title),
                            body = stringResource(R.string.settings_game_hub_delete_all_confirm_body),
                            confirmLabel = stringResource(R.string.settings_game_hub_delete_all_confirm_btn),
                            cancelLabel = stringResource(android.R.string.cancel),
                            destructive = true,
                            confirmEnabled = !isDeletingAll,
                            onDismiss = { if (!isDeletingAll) showDeleteAllDialog = false },
                            onConfirm = {
                                if (!isDeletingAll) {
                                    scope.launch {
                                        isDeletingAll = true
                                        GameLibraryRepository.deleteAllPocketHubData(context)
                                        isDeletingAll = false
                                        showDeleteAllDialog = false
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.settings_game_hub_delete_all_done),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showTourDialog) {
        GameHubWelcomeTour(
            prefs = prefs,
            isDualScreenActive = isDualScreenActive,
            onFinish = {
                showTourDialog = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
        )
    }
}
