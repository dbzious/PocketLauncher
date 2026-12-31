package com.pocketlauncher.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.games.GameHubWelcomeTour
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsGameHubPage(
    context: Context,
    prefs: LauncherPrefs
) {
    val scope = rememberCoroutineScope()
    var showTourDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        GameLibraryRepository.loadCacheIfNeeded(context)
    }

    val romsPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubRomsTreeUri(context, uri.toString())
            GameLibraryRepository.launchRescan(context)
        }
    }

    val dataPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubDataTreeUri(context, uri.toString())
            GameLibraryRepository.launchRescan(context)
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubMediaTreeUri(context, uri.toString())
            scope.launch {
                com.pocketlauncher.data.games.EsDeThemeLoader.refreshThemes(
                    context,
                    uri.toString(),
                    prefs.gameHubEsDeThemeName,
                    force = true
                )
            }
            GameLibraryRepository.launchRescan(context)
        }
    }

    val defaultDataPath = remember { GameHubStorage.defaultDisplayPath(context) }
    val currentDataPath = remember(prefs.gameHubDataTreeUri, defaultDataPath) {
        GameHubStorage.formatDisplayPath(defaultDataPath, prefs.gameHubDataTreeUri, context)
    }
    var pendingFolderReset by remember { mutableStateOf<com.pocketlauncher.ui.games.HubFolderResetTarget?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Master toggle card
        SettingsCard {
            SwitchRow(
                title = stringResource(R.string.settings_pocket_hub_enable),
                subtitle = stringResource(R.string.settings_pocket_hub_enable_sub),
                checked = prefs.gameHubEnabled,
                onCheckedChange = { LauncherSettings.setGameHubEnabled(context, it) }
            )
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
                // Folders & Storage card (initial setup)
                SettingsCard {
                    Text(
                        text = stringResource(R.string.settings_game_hub_folders_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    GameHubFolderRow(
                        title = stringResource(R.string.settings_game_hub_roms_folder),
                        subtitle = prefs.gameHubRomsTreeUri?.let { GameHubStorage.formatDisplayPath("", it, context) }
                            ?: stringResource(R.string.settings_game_hub_roms_folder_sub),
                        hasSelection = prefs.gameHubRomsTreeUri != null,
                        onPick = { romsPickerLauncher.launch(null) },
                        onClear = {
                            pendingFolderReset = com.pocketlauncher.ui.games.HubFolderResetTarget.ROMS
                        }
                    )
                    SectionDivider()
                    GameHubFolderRow(
                        title = stringResource(R.string.settings_game_hub_data_folder),
                        subtitle = if (prefs.gameHubDataTreeUri == null) {
                            stringResource(R.string.settings_game_hub_data_folder_default, defaultDataPath)
                        } else {
                            currentDataPath
                        },
                        hasSelection = prefs.gameHubDataTreeUri != null,
                        clearIcon = Icons.Rounded.Restore,
                        onPick = { dataPickerLauncher.launch(null) },
                        onClear = {
                            pendingFolderReset = com.pocketlauncher.ui.games.HubFolderResetTarget.DATA
                        }
                    )
                    SectionDivider()
                    GameHubFolderRow(
                        title = stringResource(R.string.settings_game_hub_media_folder),
                        subtitle = prefs.gameHubMediaTreeUri?.let { GameHubStorage.formatDisplayPath("", it, context) }
                            ?: stringResource(R.string.settings_game_hub_media_folder_sub),
                        hasSelection = prefs.gameHubMediaTreeUri != null,
                        onPick = { mediaPickerLauncher.launch(null) },
                        onClear = {
                            pendingFolderReset = com.pocketlauncher.ui.games.HubFolderResetTarget.ESDE
                        }
                    )
                }

                // Setup assistant & in-hub settings guidance card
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

                // Maintenance / Danger card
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

                pendingFolderReset?.let { target ->
                    com.pocketlauncher.ui.games.ConfirmResetFolderDialog(
                        target = target,
                        inlineOverlay = false,
                        onDismiss = { pendingFolderReset = null },
                        onConfirm = {
                            pendingFolderReset = null
                            when (target) {
                                com.pocketlauncher.ui.games.HubFolderResetTarget.ROMS ->
                                    LauncherSettings.setGameHubRomsTreeUri(context, null)
                                com.pocketlauncher.ui.games.HubFolderResetTarget.DATA ->
                                    LauncherSettings.setGameHubDataTreeUri(context, null)
                                com.pocketlauncher.ui.games.HubFolderResetTarget.ESDE ->
                                    LauncherSettings.setGameHubMediaTreeUri(context, null)
                            }
                            scope.launch { GameLibraryRepository.rescan(context) }
                        }
                    )
                }

                if (showDeleteAllDialog) {
                    val dialogFocus = remember { FocusRequester() }
                    var confirmFocused by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        runCatching { dialogFocus.requestFocus() }
                    }
                    CompactDialog(
                        onDismissRequest = { if (!isDeletingAll) showDeleteAllDialog = false },
                        modifier = Modifier
                            .focusRequester(dialogFocus)
                            .onPreviewKeyEvent { keyEvent ->
                                val native = keyEvent.nativeKeyEvent
                                if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                                when (native.keyCode) {
                                    android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                        confirmFocused = !confirmFocused
                                        true
                                    }
                                    android.view.KeyEvent.KEYCODE_BUTTON_A,
                                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                    android.view.KeyEvent.KEYCODE_ENTER -> {
                                        if (!isDeletingAll) {
                                            if (confirmFocused) {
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
                                            } else {
                                                showDeleteAllDialog = false
                                            }
                                        }
                                        true
                                    }
                                    android.view.KeyEvent.KEYCODE_BUTTON_B,
                                    android.view.KeyEvent.KEYCODE_BACK -> {
                                        if (!isDeletingAll) showDeleteAllDialog = false
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .focusable(),
                        title = {
                            Text(
                                text = stringResource(R.string.settings_game_hub_delete_all_confirm_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        content = {
                            Text(
                                text = stringResource(R.string.settings_game_hub_delete_all_confirm_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        footer = {
                            CompactDialogButton(
                                onClick = { if (!isDeletingAll) showDeleteAllDialog = false },
                                modifier = if (!confirmFocused) {
                                    Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary,
                                        RoundedCornerShape(999.dp)
                                    )
                                } else Modifier
                            ) {
                                Text(stringResource(android.R.string.cancel))
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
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
                                },
                                enabled = !isDeletingAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                border = if (confirmFocused) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                                } else null
                            ) {
                                Text(stringResource(R.string.settings_game_hub_delete_all_confirm_btn))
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
            isDualScreenActive = prefs.isDualScreenActive(),
            onFinish = {
                showTourDialog = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
        )
    }
}

@Composable
private fun GameHubFolderRow(
    title: String,
    subtitle: String,
    hasSelection: Boolean,
    clearIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Close,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    val focusController = LocalSettingsFocus.current
    val rowGroup = remember { Any() }
    val pickKey = remember { Any() }
    val clearKey = remember { Any() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .settingsFocusable(
                    focusKey = pickKey,
                    verticalGroup = rowGroup,
                    onActivate = onPick,
                    onRight = if (hasSelection) {
                        {
                            focusController?.let {
                                it.focusedKey = clearKey
                                it.hintVisible = true
                                it.interactionTick++
                            }
                        }
                    } else null
                )
                .clickable(onClick = onPick)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(onClick = onPick) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.settings_game_hub_choose))
            }
        }
        if (hasSelection) {
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .settingsFocusable(
                        focusKey = clearKey,
                        verticalGroup = rowGroup,
                        onActivate = onClear,
                        onLeft = {
                            focusController?.let {
                                it.focusedKey = pickKey
                                it.hintVisible = true
                                it.interactionTick++
                            }
                        }
                    )
            ) {
                Icon(clearIcon, contentDescription = stringResource(R.string.cd_clear), modifier = Modifier.size(18.dp))
            }
        }
    }
}
