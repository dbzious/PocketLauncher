package com.pocketlauncher.ui.games

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import kotlinx.coroutines.launch

private sealed class GameOptionItem(val key: String) {
    data object Play : GameOptionItem("play")
    data object PlayOpposite : GameOptionItem("play_opposite")
    data object ToggleFavorite : GameOptionItem("favorite")
    data object Scrape : GameOptionItem("scrape")
    data object PickEmulator : GameOptionItem("emulator")
    data class CollectionToggle(val col: GameCollection) : GameOptionItem("col_${col.id}")
    data object CreateCollection : GameOptionItem("new_col")
    data object HideGame : GameOptionItem("hide")
}

@Composable
internal fun GameOptionsDialog(
    game: GameEntry,
    isDualScreenActive: Boolean,
    onPlay: () -> Unit,
    onPlayOpposite: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val system = GameSystem.fromId(game.systemId)
    val collections by GameLibraryRepository.customCollections.collectAsState()
    val installedEmulators = remember(game.systemId) {
        if (game.androidComponentName != null) emptyList()
        else EmulatorCatalog.getInstalledEmulatorsForSystem(context, game.systemId)
    }

    var showEmulatorPicker by remember { mutableStateOf(false) }
    var showCreateCollection by remember { mutableStateOf(false) }

    val items = remember(game.id, isDualScreenActive, installedEmulators.size, collections) {
        buildList {
            add(GameOptionItem.Play)
            if (isDualScreenActive) add(GameOptionItem.PlayOpposite)
            add(GameOptionItem.ToggleFavorite)
            if (game.androidComponentName == null) add(GameOptionItem.Scrape)
            if (game.androidComponentName == null && installedEmulators.isNotEmpty()) add(GameOptionItem.PickEmulator)
            collections.forEach { add(GameOptionItem.CollectionToggle(it)) }
            add(GameOptionItem.CreateCollection)
            add(GameOptionItem.HideGame)
        }
    }

    var focusedIdx by remember(game.id) { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (items.lastIndex).coerceAtLeast(0))
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(showEmulatorPicker, showCreateCollection) {
        if (!showEmulatorPicker && !showCreateCollection) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(safeFocus) {
        if (items.isNotEmpty()) {
            listState.animateScrollToItem((safeFocus - 1).coerceAtLeast(0))
        }
    }

    fun executeItem(item: GameOptionItem) {
        when (item) {
            GameOptionItem.Play -> {
                onDismiss()
                onPlay()
            }
            GameOptionItem.PlayOpposite -> {
                onDismiss()
                onPlayOpposite()
            }
            GameOptionItem.ToggleFavorite -> GameLibraryRepository.toggleFavorite(context, game.id)
            GameOptionItem.Scrape -> {
                scope.launch {
                    val ok = GameScraper.scrapeGame(context, game)
                    Toast.makeText(
                        context,
                        context.getString(if (ok) R.string.game_hub_scrape_done else R.string.game_hub_scrape_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            GameOptionItem.PickEmulator -> showEmulatorPicker = true
            is GameOptionItem.CollectionToggle -> GameLibraryRepository.toggleGameInCollection(context, item.col.id, game.id)
            GameOptionItem.CreateCollection -> showCreateCollection = true
            GameOptionItem.HideGame -> {
                GameLibraryRepository.hideGame(context, game.id)
                onDismiss()
            }
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 480.dp,
        modifier = Modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                if (showEmulatorPicker || showCreateCollection) return@onPreviewKeyEvent false
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == KeyEvent.ACTION_DOWN && items.isNotEmpty() && focusedIdx > 0) focusedIdx--
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == KeyEvent.ACTION_DOWN && items.isNotEmpty() && focusedIdx < items.lastIndex) focusedIdx++
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        if (native.action == KeyEvent.ACTION_UP) items.getOrNull(safeFocus)?.let(::executeItem)
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_Y -> {
                        if (native.action == KeyEvent.ACTION_UP) GameLibraryRepository.toggleFavorite(context, game.id)
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_B,
                    KeyEvent.KEYCODE_BUTTON_START,
                    KeyEvent.KEYCODE_BACK -> {
                        if (native.action == KeyEvent.ACTION_UP) onDismiss()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (system != null) {
                    GameSystemBadgeMini(system = system, size = 30.dp, highlighted = true)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.cleanTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val statsLine = buildString {
                        append(GameLibraryUtils.formatPlayTime(game.playTimeSeconds))
                        if (game.playCount > 0) {
                            append(" · ")
                            append(stringResource(R.string.game_hub_sessions_count, game.playCount))
                        }
                        if (game.raGameId != null) {
                            append(" · RA #${game.raGameId}")
                        }
                    }
                    Text(
                        text = statsLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
            ) {
                itemsIndexed(items, key = { _, it -> it.key }) { idx, item ->
                    val isFocused = idx == safeFocus
                    when (item) {
                        GameOptionItem.Play -> OptionActionRow(
                            icon = Icons.Rounded.PlayArrow,
                            label = stringResource(R.string.game_hub_play),
                            focused = isFocused,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                        GameOptionItem.PlayOpposite -> OptionActionRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = stringResource(R.string.gamepad_hint_opposite),
                            focused = isFocused,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                        GameOptionItem.ToggleFavorite -> OptionActionRow(
                            icon = if (game.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            label = stringResource(if (game.isFavorite) R.string.game_hub_remove_favorite else R.string.game_hub_add_favorite),
                            focused = isFocused,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                        GameOptionItem.Scrape -> OptionActionRow(
                            icon = Icons.Rounded.CloudDownload,
                            label = stringResource(R.string.game_hub_scrape_game),
                            focused = isFocused,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                        GameOptionItem.PickEmulator -> OptionActionRow(
                            icon = Icons.Rounded.Tune,
                            label = stringResource(R.string.game_hub_detail_emulator_picker_title),
                            focused = isFocused,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                        is GameOptionItem.CollectionToggle -> {
                            val member = game.id in item.col.gameIds
                            val shape = RoundedCornerShape(12.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .then(
                                        if (isFocused) {
                                            Modifier
                                                .background(colors.primaryContainer)
                                                .border(1.5.dp, colors.primary, shape)
                                        } else Modifier.background(colors.surfaceContainerHigh)
                                    )
                                    .clickable { focusedIdx = idx; executeItem(item) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = member,
                                    onCheckedChange = { focusedIdx = idx; executeItem(item) }
                                )
                                Text(
                                    text = item.col.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isFocused) colors.onPrimaryContainer else colors.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        GameOptionItem.CreateCollection -> OptionActionRow(
                            icon = Icons.Rounded.Add,
                            label = stringResource(R.string.game_hub_collection_create),
                            focused = isFocused,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                        GameOptionItem.HideGame -> OptionActionRow(
                            icon = Icons.Rounded.VisibilityOff,
                            label = stringResource(R.string.game_hub_hide_game),
                            focused = isFocused,
                            destructive = true,
                            onClick = { focusedIdx = idx; executeItem(item) }
                        )
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.tour_button_with_key, "B", stringResource(R.string.action_close)))
            }
        }
    )

    if (showEmulatorPicker) {
        val options = remember(installedEmulators, game.customEmulatorPackage) {
            buildList<ControllerPickerOption<String?>> {
                add(
                    ControllerPickerOption(
                        value = null,
                        label = context.getString(R.string.game_hub_detail_emulator_default),
                        selected = game.customEmulatorPackage == null
                    )
                )
                installedEmulators.forEach { emu ->
                    add(
                        ControllerPickerOption(
                            value = emu.packageName,
                            label = emu.definition.displayName,
                            selected = game.customEmulatorPackage == emu.packageName
                        )
                    )
                }
            }
        }
        ControllerPickerDialog(
            title = stringResource(R.string.game_hub_detail_emulator_picker_title),
            options = options,
            onSelect = { pkg ->
                GameLibraryRepository.setCustomEmulator(context, game.id, pkg)
                showEmulatorPicker = false
            },
            onDismiss = { showEmulatorPicker = false }
        )
    }

    if (showCreateCollection) {
        var nameInput by remember { mutableStateOf("") }
        CompactDialog(
            onDismissRequest = { showCreateCollection = false },
            inlineOverlay = true,
            title = { Text(stringResource(R.string.game_hub_collection_create)) },
            content = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.game_hub_collection_name_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            footer = {
                CompactDialogButton(onClick = { showCreateCollection = false }) { Text(stringResource(android.R.string.cancel)) }
                CompactDialogButton(onClick = {
                    val created = GameLibraryRepository.createCollection(context, nameInput)
                    if (created != null) {
                        GameLibraryRepository.toggleGameInCollection(context, created.id, game.id)
                    }
                    showCreateCollection = false
                }) { Text(stringResource(R.string.action_save)) }
            }
        )
    }
}

@Composable
private fun OptionActionRow(
    icon: ImageVector,
    label: String,
    focused: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        focused && destructive -> colors.errorContainer
        focused -> colors.primaryContainer
        else -> colors.surfaceContainerHigh
    }
    val fg = when {
        focused && destructive -> colors.onErrorContainer
        destructive -> colors.error
        focused -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    Surface(
        shape = shape,
        color = bg,
        border = if (focused) BorderStroke(1.5.dp, if (destructive) colors.error else colors.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
