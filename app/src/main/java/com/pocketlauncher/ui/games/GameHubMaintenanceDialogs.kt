package com.pocketlauncher.ui.games

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade

@Composable
internal fun ConfirmDeleteVideosDialog(
    context: Context,
    plan: GameHubStorage.VideoCleanupPlan,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var confirmFocused by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val formattedSize = remember(plan.totalBytes) {
        android.text.format.Formatter.formatShortFileSize(context, plan.totalBytes)
    }

    fun executeDelete() {
        if (isDeleting) return
        isDeleting = true
        onConfirm()
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_LEFT,
            GamepadAction.DPAD_RIGHT -> {
                confirmFocused = !confirmFocused
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (confirmFocused) executeDelete() else onDismiss()
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 380.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.pocket_hub_delete_videos_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.pocket_hub_delete_videos_confirm_summary,
                        plan.totalFiles,
                        formattedSize
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.pocket_hub_delete_videos_confirm_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        },
        footer = {
            OutlinedButton(
                onClick = { if (!isDeleting) onDismiss() },
                shape = CircleShape,
                border = if (!confirmFocused) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { executeDelete() },
                enabled = !isDeleting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                ),
                border = if (confirmFocused) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(stringResource(R.string.pocket_hub_delete_videos_confirm_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun ConfirmCleanOrphansDialog(
    context: Context,
    plan: GameHubStorage.OrphanCleanupPlan,
    onDismiss: () -> Unit,
    onConfirm: (backupToDeleted: Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var backupToDeleted by remember { mutableStateOf(true) }
    // focusZone: 0 = backup toggle, 1 = cancel button, 2 = confirm button
    var focusZone by remember { mutableIntStateOf(2) }
    var isExecuting by remember { mutableStateOf(false) }
    val formattedSize = remember(plan.totalBytes) {
        android.text.format.Formatter.formatShortFileSize(context, plan.totalBytes)
    }

    fun triggerConfirm() {
        if (isExecuting) return
        isExecuting = true
        onConfirm(backupToDeleted)
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                focusZone = 0
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (focusZone == 0) focusZone = 2
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (focusZone == 2) focusZone = 1
                else if (focusZone == 1) focusZone = 2
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (focusZone == 1) focusZone = 2
                else if (focusZone == 2) focusZone = 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                when (focusZone) {
                    0 -> backupToDeleted = !backupToDeleted
                    1 -> onDismiss()
                    2 -> triggerConfirm()
                }
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (backupToDeleted) colors.secondaryContainer else colors.errorContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = if (backupToDeleted) colors.onSecondaryContainer else colors.onErrorContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.pocket_hub_clean_orphans_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.pocket_hub_clean_orphans_confirm_summary,
                        plan.totalFiles,
                        formattedSize
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
                if (plan.totalEmptyDirs > 0 || plan.totalMetadataEntries > 0) {
                    val extras = buildList {
                        if (plan.totalEmptyDirs > 0) {
                            add(stringResource(R.string.pocket_hub_clean_orphans_empty_dirs_count, plan.totalEmptyDirs))
                        }
                        if (plan.totalMetadataEntries > 0) {
                            add(stringResource(R.string.pocket_hub_clean_orphans_metadata_count, plan.totalMetadataEntries))
                        }
                    }.joinToString(" · ")
                    Text(
                        text = extras,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = {
                        focusZone = 0
                        backupToDeleted = !backupToDeleted
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (focusZone == 0) colors.primaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerHigh,
                    border = if (focusZone == 0) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.pocket_hub_clean_orphans_backup_toggle_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.pocket_hub_clean_orphans_backup_toggle_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = backupToDeleted,
                            onCheckedChange = {
                                focusZone = 0
                                backupToDeleted = it
                            }
                        )
                    }
                }
            }
        },
        footer = {
            OutlinedButton(
                onClick = { if (!isExecuting) onDismiss() },
                shape = CircleShape,
                border = if (focusZone == 1) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { triggerConfirm() },
                enabled = !isExecuting,
                shape = CircleShape,
                colors = if (backupToDeleted) {
                    ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                },
                border = if (focusZone == 2) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(
                    text = stringResource(
                        if (backupToDeleted) R.string.pocket_hub_clean_orphans_confirm_backup_btn
                        else R.string.pocket_hub_clean_orphans_confirm_delete_btn
                    ),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

internal enum class HubFolderResetTarget { ROMS, DATA, ESDE }

@Composable
internal fun ConfirmResetFolderDialog(
    target: HubFolderResetTarget,
    inlineOverlay: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var confirmFocused by remember { mutableStateOf(false) }

    val titleRes = when (target) {
        HubFolderResetTarget.ROMS -> R.string.pocket_hub_reset_folder_roms_title
        HubFolderResetTarget.DATA -> R.string.pocket_hub_reset_folder_data_title
        HubFolderResetTarget.ESDE -> R.string.pocket_hub_reset_folder_esde_title
    }
    val bodyRes = when (target) {
        HubFolderResetTarget.ROMS -> R.string.pocket_hub_reset_folder_roms_body
        HubFolderResetTarget.DATA -> R.string.pocket_hub_reset_folder_data_body
        HubFolderResetTarget.ESDE -> R.string.pocket_hub_reset_folder_esde_body
    }

    if (inlineOverlay) {
        RegisterHubModalGamepad(
            hints = remember {
                listOf(
                    GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
                )
            }
        ) { action ->
            when (action) {
                GamepadAction.DPAD_LEFT,
                GamepadAction.DPAD_RIGHT -> {
                    confirmFocused = !confirmFocused
                    true
                }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    if (confirmFocused) onConfirm() else onDismiss()
                    true
                }
                GamepadAction.BACK -> {
                    onDismiss()
                    true
                }
                else -> true
            }
        }
    }

    val dialogFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    if (!inlineOverlay) {
        LaunchedEffect(Unit) {
            runCatching { dialogFocus.requestFocus() }
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = inlineOverlay,
        maxWidth = 380.dp,
        modifier = if (!inlineOverlay) {
            Modifier
                .focusRequester(dialogFocus)
                .focusable()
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
                            if (confirmFocused) onConfirm() else onDismiss()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_B,
                        android.view.KeyEvent.KEYCODE_BACK -> {
                            onDismiss()
                            true
                        }
                        else -> false
                    }
                }
        } else Modifier,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                border = if (!confirmFocused) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                ),
                border = if (confirmFocused) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(stringResource(R.string.pocket_hub_reset_folder_confirm_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun HiddenItemsDialog(
    context: Context,
    hiddenSystemKeys: Set<String>,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val libraryState by GameLibraryRepository.state.collectAsState()
    val hiddenIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val hiddenGames = remember(libraryState.games, hiddenIds) {
        libraryState.games
            .filter { it.id in hiddenIds }
            .sortedBy { it.cleanTitle.lowercase() }
    }
    val hiddenSystems = remember(hiddenSystemKeys) {
        hiddenSystemKeys.map { key ->
            val sysId = key.removePrefix("sys:")
            val sys = GameSystem.fromId(sysId)
            val label = when (key) {
                GameHubCollection.All.key -> context.getString(R.string.game_hub_collection_all)
                GameHubCollection.Favorites.key -> context.getString(R.string.game_hub_collection_favorites)
                GameHubCollection.Recents.key -> context.getString(R.string.game_hub_collection_recents)
                else -> sys?.displayName ?: sysId
            }
            Triple(key, sys, label)
        }.sortedBy { it.third.lowercase() }
    }

    LaunchedEffect(hiddenIds.isEmpty(), hiddenSystemKeys.isEmpty()) {
        if (hiddenIds.isEmpty() && hiddenSystemKeys.isEmpty()) onDismiss()
    }
    if (hiddenGames.isEmpty() && hiddenSystems.isEmpty()) return

    // tab: 0 = Systems, 1 = Games
    var activeTab by remember { mutableIntStateOf(if (hiddenSystems.isNotEmpty()) 0 else 1) }
    val activeListSize = if (activeTab == 0) hiddenSystems.size else hiddenGames.size
    // focusIdx: 0..activeListSize-1 = list item, activeListSize = Close, activeListSize+1 = Restore all
    var focusedIdx by remember(activeTab, activeListSize) { mutableIntStateOf(0) }
    val closeIdx = activeListSize
    val restoreAllIdx = activeListSize + 1
    val safeFocus = focusedIdx.coerceIn(0, if (activeListSize > 0) restoreAllIdx else closeIdx)
    val listState = rememberLazyListState()

    LaunchedEffect(safeFocus, activeTab) {
        if (safeFocus in 0 until activeListSize) {
            listState.animateScrollToItem(safeFocus)
        }
    }

    fun restoreAllActiveTab() {
        if (activeTab == 0) {
            LauncherSettings.restoreAllHiddenSystems(context)
        } else {
            GameLibraryRepository.unhideAllGames(context)
        }
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.pocket_hub_unhide_one_hint),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.PREV_PAGE -> {
                activeTab = 0
                true
            }
            GamepadAction.NEXT_PAGE -> {
                activeTab = 1
                true
            }
            GamepadAction.DPAD_LEFT -> {
                when {
                    safeFocus == restoreAllIdx -> focusedIdx = closeIdx
                    safeFocus < closeIdx -> activeTab = 0
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                when {
                    safeFocus == closeIdx && activeListSize > 0 -> focusedIdx = restoreAllIdx
                    safeFocus < closeIdx -> activeTab = 1
                }
                true
            }
            GamepadAction.DPAD_UP -> {
                focusedIdx = when {
                    safeFocus == closeIdx || safeFocus == restoreAllIdx -> (activeListSize - 1).coerceAtLeast(0)
                    safeFocus > 0 -> safeFocus - 1
                    else -> 0
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                focusedIdx = when {
                    safeFocus < activeListSize - 1 -> safeFocus + 1
                    safeFocus == activeListSize - 1 -> closeIdx
                    else -> safeFocus
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                when {
                    safeFocus == closeIdx -> onDismiss()
                    safeFocus == restoreAllIdx -> restoreAllActiveTab()
                    activeTab == 0 -> hiddenSystems.getOrNull(safeFocus)?.let { (key, _, _) ->
                        LauncherSettings.setGameHubSystemHidden(context, key, false)
                    }
                    else -> hiddenGames.getOrNull(safeFocus)?.let {
                        GameLibraryRepository.unhideGame(context, it.id)
                    }
                }
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 380.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.pocket_hub_hidden_items_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val tabs = listOf(
                        0 to stringResource(R.string.pocket_hub_hidden_tab_systems, hiddenSystems.size),
                        1 to stringResource(R.string.pocket_hub_hidden_tab_games, hiddenGames.size)
                    )
                    tabs.forEach { (tabIdx, label) ->
                        val selected = activeTab == tabIdx
                        val tabShape = RoundedCornerShape(12.dp)
                        Surface(
                            shape = tabShape,
                            color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(tabShape)
                                .clickable { activeTab = tabIdx }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        content = {
            if (activeListSize == 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (activeTab == 0) R.string.pocket_hub_hidden_systems_empty
                            else R.string.pocket_hub_hidden_games_empty
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalFade(listState)
                ) {
                    if (activeTab == 0) {
                        itemsIndexed(hiddenSystems, key = { _, e -> e.first }) { idx, (key, sys, label) ->
                            val isFocused = idx == safeFocus
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isFocused) colors.secondaryContainer else Color.Transparent)
                                    .clickable {
                                        focusedIdx = idx
                                        LauncherSettings.setGameHubSystemHidden(context, key, false)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                if (sys != null) {
                                    GameSystemBadgeMini(system = sys, size = 28.dp, highlighted = isFocused)
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = stringResource(R.string.pocket_hub_unhide_one_hint),
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(hiddenGames, key = { _, g -> g.id }) { idx, game ->
                            val isFocused = idx == safeFocus
                            val sys = remember(game.systemId) { GameSystem.fromId(game.systemId) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isFocused) colors.secondaryContainer else Color.Transparent)
                                    .clickable {
                                        focusedIdx = idx
                                        GameLibraryRepository.unhideGame(context, game.id)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = game.cleanTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sys?.displayName ?: game.systemId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFocused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = stringResource(R.string.pocket_hub_unhide_one_hint),
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                border = if (safeFocus == closeIdx) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Text(stringResource(R.string.action_close))
            }
            if (activeListSize > 0) {
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = { restoreAllActiveTab() },
                    shape = CircleShape,
                    border = if (safeFocus == restoreAllIdx) BorderStroke(2.dp, colors.onSurface) else null
                ) {
                    Text(stringResource(R.string.pocket_hub_restore_all_btn))
                }
            }
        }
    )
}
