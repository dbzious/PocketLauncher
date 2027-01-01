package com.pocketlauncher.ui.games

import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.ui.components.anchoredPopupPosition
import kotlin.math.roundToInt
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.launch

private enum class GameOptionQuickIcon {
    TOGGLE_FAVORITE,
    ADD_TO_HOME,
    GAME_INFO,
    VIEW_MANUAL
}

private sealed class GameOptionItem(val key: String) {
    data object Play : GameOptionItem("play")
    data object PlayOpposite : GameOptionItem("play_opposite")
    data object ChooseDisc : GameOptionItem("choose_disc")
    data object LaunchScreen : GameOptionItem("launch_screen")
    data object BacklogSelector : GameOptionItem("backlog_status")
    data object SetAsSystemImage : GameOptionItem("set_sys_img")
    data object Scrape : GameOptionItem("scrape")
    data object PickScrapeMatch : GameOptionItem("pick_scrape_match")
    data object EditMetadata : GameOptionItem("edit_metadata")
    data object PickEmulator : GameOptionItem("emulator")
    data class CollectionToggle(val col: GameCollection) : GameOptionItem("col_${col.id}")
    data object CreateCollection : GameOptionItem("new_col")
    data object HideGame : GameOptionItem("hide")
}

@Composable
internal fun GameOptionsDialog(
    game: GameEntry,
    isDualScreenActive: Boolean,
    targetScreenKey: String = "primary",
    onPlay: () -> Unit,
    onPlayOpposite: () -> Unit,
    onChooseDisc: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val system = GameSystem.fromId(game.systemId)
    val prefs by LauncherSettings.prefs.collectAsState()
    val isFeaturedForSystem = prefs.gameHubSystemFeaturedGames[game.systemId] == game.id
    val hasGameArt = !game.fanartUri.isNullOrBlank() || !game.screenshotUri.isNullOrBlank() || !game.coverUri.isNullOrBlank()
    val collections by GameLibraryRepository.customCollections.collectAsState()
    LaunchedEffect(Unit) {
        com.pocketlauncher.data.games.ActivityLogRepository.loadIfNeeded(context)
    }
    val backlogMap by com.pocketlauncher.data.games.ActivityLogRepository.backlogStatusByGameId.collectAsState()
    val raSummaries by com.pocketlauncher.data.games.RetroAchievementsService.summariesByGameId.collectAsState()
    val effectiveBacklogStatus = remember(game, backlogMap, raSummaries) {
        com.pocketlauncher.data.games.ActivityLogRepository.resolveEffectiveBacklogStatus(
            game = game,
            explicitStatus = backlogMap[game.id],
            raSummary = raSummaries[game.id]
        )
    }
    val selectableStatuses = remember {
        listOf(
            com.pocketlauncher.data.games.BacklogStatus.BACKLOG,
            com.pocketlauncher.data.games.BacklogStatus.PLAYING,
            com.pocketlauncher.data.games.BacklogStatus.COMPLETED,
            com.pocketlauncher.data.games.BacklogStatus.DROPPED
        )
    }
    var focusedStatusIdx by remember(game.id) {
        mutableIntStateOf(selectableStatuses.indexOf(effectiveBacklogStatus).coerceAtLeast(0))
    }

    fun toggleBacklogStatus(status: com.pocketlauncher.data.games.BacklogStatus) {
        val next = if (effectiveBacklogStatus == status) {
            com.pocketlauncher.data.games.BacklogStatus.NONE
        } else {
            status
        }
        com.pocketlauncher.data.games.ActivityLogRepository.setBacklogStatus(context, game.id, next)
    }
    val installedEmulators = remember(game.systemId) {
        if (game.androidComponentName != null) emptyList()
        else EmulatorCatalog.getInstalledEmulatorsForSystem(context, game.systemId)
    }

    var showEmulatorPicker by remember { mutableStateOf(false) }
    var showPreferredScreenPicker by remember { mutableStateOf(false) }
    var showCreateCollection by remember { mutableStateOf(false) }
    var showEditMetadata by remember { mutableStateOf(false) }
    var showPickScrapeMatch by remember { mutableStateOf(false) }
    var showGameInfo by remember { mutableStateOf(false) }
    var showManualViewer by remember { mutableStateOf(false) }

    val quickIcons = remember(game.id, game.manualUri) {
        buildList {
            add(GameOptionQuickIcon.TOGGLE_FAVORITE)
            add(GameOptionQuickIcon.ADD_TO_HOME)
            add(GameOptionQuickIcon.GAME_INFO)
            if (!game.manualUri.isNullOrBlank()) add(GameOptionQuickIcon.VIEW_MANUAL)
        }
    }

    val items = remember(game.id, game.isMultiDisc, onChooseDisc != null, isDualScreenActive, installedEmulators.size, collections, hasGameArt) {
        buildList {
            add(GameOptionItem.Play)
            if (isDualScreenActive) add(GameOptionItem.PlayOpposite)
            if (game.isMultiDisc && onChooseDisc != null) add(GameOptionItem.ChooseDisc)
            if (isDualScreenActive) add(GameOptionItem.LaunchScreen)
            add(GameOptionItem.BacklogSelector)
            if (hasGameArt && system != null) add(GameOptionItem.SetAsSystemImage)
            add(GameOptionItem.Scrape)
            add(GameOptionItem.PickScrapeMatch)
            add(GameOptionItem.EditMetadata)
            if (game.androidComponentName == null) {
                add(GameOptionItem.PickEmulator)
            }
            collections.forEach { add(GameOptionItem.CollectionToggle(it)) }
            add(GameOptionItem.CreateCollection)
            add(GameOptionItem.HideGame)
        }
    }

    val firstCollectionIdx = remember(items) {
        items.indexOfFirst { it is GameOptionItem.CollectionToggle || it is GameOptionItem.CreateCollection }
    }
    val hideIdx = remember(items) { items.indexOfFirst { it is GameOptionItem.HideGame } }

    // Initial focus ALWAYS starts on Play (index 0 in the list below the quick icon bar)
    var isTopIconRowFocused by remember(game.id) { mutableStateOf(false) }
    var focusedTopIconIdx by remember(game.id) { mutableIntStateOf(0) }
    val safeTopIconIdx = focusedTopIconIdx.coerceIn(0, (quickIcons.lastIndex).coerceAtLeast(0))
    if (safeTopIconIdx != focusedTopIconIdx) focusedTopIconIdx = safeTopIconIdx

    var focusedIdx by remember(game.id) { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (items.lastIndex).coerceAtLeast(0))
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    fun executeQuickIcon(iconAction: GameOptionQuickIcon) {
        when (iconAction) {
            GameOptionQuickIcon.TOGGLE_FAVORITE -> GameLibraryRepository.toggleFavorite(context, game.id)
            GameOptionQuickIcon.ADD_TO_HOME -> {
                val cfg = prefs.forScreen(targetScreenKey == "secondary").let {
                    com.pocketlauncher.data.GridConfig(it.gridColumns, it.gridRows)
                }
                val added = com.pocketlauncher.data.HomeGridRepository.addGameShortcut(
                    context = context,
                    screenKey = targetScreenKey,
                    gameId = game.id,
                    systemId = game.systemId,
                    fallbackTitle = game.cleanTitle,
                    config = cfg
                )
                Toast.makeText(
                    context,
                    context.getString(
                        if (added) R.string.pocket_hub_added_to_home_toast
                        else R.string.pocket_hub_home_no_space_toast,
                        game.cleanTitle
                    ),
                    Toast.LENGTH_SHORT
                ).show()
                onDismiss()
            }
            GameOptionQuickIcon.GAME_INFO -> showGameInfo = true
            GameOptionQuickIcon.VIEW_MANUAL -> showManualViewer = true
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
            GameOptionItem.ChooseDisc -> {
                onChooseDisc?.invoke()
            }
            GameOptionItem.LaunchScreen -> {
                showPreferredScreenPicker = true
            }
            GameOptionItem.BacklogSelector -> {
                toggleBacklogStatus(selectableStatuses[focusedStatusIdx.coerceIn(0, selectableStatuses.lastIndex)])
            }
            GameOptionItem.SetAsSystemImage -> {
                val nextId = if (isFeaturedForSystem) null else game.id
                LauncherSettings.setGameHubSystemFeaturedGame(context, game.systemId, nextId)
                val sysName = system?.displayName ?: game.systemId
                Toast.makeText(
                    context,
                    context.getString(
                        if (nextId != null) R.string.pocket_hub_set_system_image_toast
                        else R.string.pocket_hub_remove_system_image_toast,
                        sysName
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
            GameOptionItem.Scrape -> {
                GameScraper.launchSingleGameScrape(context, game)
                onDismiss()
            }
            GameOptionItem.PickScrapeMatch -> showPickScrapeMatch = true
            GameOptionItem.EditMetadata -> showEditMetadata = true
            GameOptionItem.PickEmulator -> showEmulatorPicker = true
            is GameOptionItem.CollectionToggle -> GameLibraryRepository.toggleGameInCollection(context, item.col.id, game.id)
            GameOptionItem.CreateCollection -> showCreateCollection = true
            GameOptionItem.HideGame -> {
                GameLibraryRepository.hideGame(context, game.id)
                onDismiss()
            }
        }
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
                if (!isTopIconRowFocused) {
                    if (focusedIdx > 0) focusedIdx--
                    else if (quickIcons.isNotEmpty()) isTopIconRowFocused = true
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (isTopIconRowFocused) {
                    isTopIconRowFocused = false
                    focusedIdx = 0
                } else if (items.isNotEmpty() && focusedIdx < items.lastIndex) {
                    focusedIdx++
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (isTopIconRowFocused && quickIcons.isNotEmpty()) {
                    focusedTopIconIdx = (safeTopIconIdx - 1).coerceAtLeast(0)
                } else if (items.getOrNull(safeFocus) == GameOptionItem.BacklogSelector) {
                    focusedStatusIdx = (focusedStatusIdx - 1 + selectableStatuses.size) % selectableStatuses.size
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (isTopIconRowFocused && quickIcons.isNotEmpty()) {
                    focusedTopIconIdx = (safeTopIconIdx + 1).coerceAtMost(quickIcons.lastIndex)
                } else if (items.getOrNull(safeFocus) == GameOptionItem.BacklogSelector) {
                    focusedStatusIdx = (focusedStatusIdx + 1) % selectableStatuses.size
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (isTopIconRowFocused) {
                    quickIcons.getOrNull(safeTopIconIdx)?.let(::executeQuickIcon)
                } else {
                    items.getOrNull(safeFocus)?.let(::executeItem)
                }
                true
            }
            GamepadAction.CONTEXT_MENU -> {
                GameLibraryRepository.toggleFavorite(context, game.id)
                true
            }
            GamepadAction.BACK,
            GamepadAction.TOGGLE_SETTINGS -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    LaunchedEffect(showEmulatorPicker, showCreateCollection, showEditMetadata, showGameInfo, showManualViewer) {
        if (!showEmulatorPicker && !showCreateCollection && !showEditMetadata && !showGameInfo && !showManualViewer) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(safeFocus) {
        if (items.isNotEmpty()) {
            listState.animateScrollToItem((safeFocus - 1).coerceAtLeast(0))
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 300.dp,
        modifier = Modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                if (showEmulatorPicker || showCreateCollection || showEditMetadata || showGameInfo || showManualViewer) return@onPreviewKeyEvent false
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == KeyEvent.ACTION_DOWN && !isTopIconRowFocused) {
                            if (focusedIdx > 0) focusedIdx--
                            else if (quickIcons.isNotEmpty()) isTopIconRowFocused = true
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == KeyEvent.ACTION_DOWN) {
                            if (isTopIconRowFocused) {
                                isTopIconRowFocused = false
                                focusedIdx = 0
                            } else if (items.isNotEmpty() && focusedIdx < items.lastIndex) {
                                focusedIdx++
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (native.action == KeyEvent.ACTION_DOWN) {
                            if (isTopIconRowFocused && quickIcons.isNotEmpty()) {
                                focusedTopIconIdx = (safeTopIconIdx - 1).coerceAtLeast(0)
                            } else if (items.getOrNull(safeFocus) == GameOptionItem.BacklogSelector) {
                                focusedStatusIdx = (focusedStatusIdx - 1 + selectableStatuses.size) % selectableStatuses.size
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (native.action == KeyEvent.ACTION_DOWN) {
                            if (isTopIconRowFocused && quickIcons.isNotEmpty()) {
                                focusedTopIconIdx = (safeTopIconIdx + 1).coerceAtMost(quickIcons.lastIndex)
                            } else if (items.getOrNull(safeFocus) == GameOptionItem.BacklogSelector) {
                                focusedStatusIdx = (focusedStatusIdx + 1) % selectableStatuses.size
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        if (native.action == KeyEvent.ACTION_UP) {
                            if (isTopIconRowFocused) {
                                quickIcons.getOrNull(safeTopIconIdx)?.let(::executeQuickIcon)
                            } else {
                                items.getOrNull(safeFocus)?.let(::executeItem)
                            }
                        }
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
                    Text(
                        text = game.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Compact top quick-action icon row (Favorites · Add to Home · Info · Manual)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickIcons.forEachIndexed { iconIdx, iconAction ->
                        val focused = isTopIconRowFocused && iconIdx == safeTopIconIdx
                        val isFavActive = iconAction == GameOptionQuickIcon.TOGGLE_FAVORITE && game.isFavorite
                        val iconVec = when (iconAction) {
                            GameOptionQuickIcon.TOGGLE_FAVORITE -> if (game.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline
                            GameOptionQuickIcon.ADD_TO_HOME -> Icons.AutoMirrored.Rounded.AddToHomeScreen
                            GameOptionQuickIcon.GAME_INFO -> Icons.Rounded.Info
                            GameOptionQuickIcon.VIEW_MANUAL -> Icons.AutoMirrored.Rounded.MenuBook
                        }
                        val contentDesc = when (iconAction) {
                            GameOptionQuickIcon.TOGGLE_FAVORITE -> stringResource(
                                if (game.isFavorite) R.string.game_hub_remove_favorite else R.string.game_hub_add_favorite
                            )
                            GameOptionQuickIcon.ADD_TO_HOME -> stringResource(R.string.pocket_hub_add_to_home)
                            GameOptionQuickIcon.GAME_INFO -> stringResource(R.string.pocket_hub_game_info_title)
                            GameOptionQuickIcon.VIEW_MANUAL -> stringResource(R.string.manual_viewer_button)
                        }
                        Surface(
                            onClick = {
                                isTopIconRowFocused = true
                                focusedTopIconIdx = iconIdx
                                executeQuickIcon(iconAction)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                focused -> colors.primaryContainer
                                isFavActive -> colors.secondaryContainer
                                else -> colors.surfaceContainerHigh
                            },
                            border = if (focused) BorderStroke(1.5.dp, colors.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = iconVec,
                                    contentDescription = contentDesc,
                                    tint = when {
                                        focused -> colors.onPrimaryContainer
                                        isFavActive -> colors.primary
                                        else -> colors.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 285.dp)
                        .verticalFade(listState)
                ) {
                    itemsIndexed(items, key = { _, it -> it.key }) { idx, item ->
                        val isFocused = !isTopIconRowFocused && idx == safeFocus
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (idx == 0) {
                                DialogSectionLabel(stringResource(R.string.pocket_hub_options_section_actions))
                            } else if (idx == firstCollectionIdx) {
                                HorizontalDivider(
                                    color = colors.outlineVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                                DialogSectionLabel(stringResource(R.string.pocket_hub_options_section_collections))
                            } else if (idx == hideIdx) {
                                HorizontalDivider(
                                    color = colors.outlineVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }

                            when (item) {
                                GameOptionItem.Play -> OptionActionRow(
                                    icon = Icons.Rounded.PlayArrow,
                                    label = stringResource(R.string.game_hub_play),
                                    focused = isFocused,
                                    onClick = { isTopIconRowFocused = false; focusedIdx = idx; executeItem(item) }
                                )
                                GameOptionItem.PlayOpposite -> OptionActionRow(
                                    icon = Icons.Rounded.ArrowDownward,
                                    label = stringResource(R.string.menu_open_bottom_screen),
                                    accent = true,
                                    focused = isFocused,
                                    onClick = { isTopIconRowFocused = false; focusedIdx = idx; executeItem(item) }
                                )
                                GameOptionItem.ChooseDisc -> {
                                    val defDisc = LauncherSettings.resolveDefaultDisc(game, prefs.gameHubDefaultDiscs)
                                    val discLabel = if (defDisc != null) {
                                        "${stringResource(R.string.pocket_hub_disc_choose_option)} (${defDisc.label})"
                                    } else {
                                        stringResource(R.string.pocket_hub_disc_choose_option)
                                    }
                                    OptionActionRow(
                                        icon = Icons.Rounded.SportsEsports,
                                        label = discLabel,
                                        focused = isFocused,
                                        onClick = { isTopIconRowFocused = false; focusedIdx = idx; executeItem(item) }
                                    )
                                }
                                GameOptionItem.LaunchScreen -> OptionActionRow(
                                    icon = Icons.Rounded.Tune,
                                    label = stringResource(R.string.preferred_screen_dialog_title),
                                    focused = isFocused,
                                    onClick = { isTopIconRowFocused = false; focusedIdx = idx; executeItem(item) }
                                )
                            GameOptionItem.BacklogSelector -> BacklogStatusSelectorCard(
                                statuses = selectableStatuses,
                                activeStatus = effectiveBacklogStatus,
                                focused = isFocused,
                                focusedStatusIndex = focusedStatusIdx,
                                onSelectStatus = { statusIdx, status ->
                                    focusedIdx = idx
                                    focusedStatusIdx = statusIdx
                                    toggleBacklogStatus(status)
                                }
                            )
                            GameOptionItem.SetAsSystemImage -> OptionActionRow(
                                icon = Icons.Rounded.Image,
                                label = stringResource(
                                    if (isFeaturedForSystem) R.string.pocket_hub_remove_system_image
                                    else R.string.pocket_hub_set_system_image
                                ),
                                focused = isFocused,
                                onClick = { focusedIdx = idx; executeItem(item) }
                            )
                            GameOptionItem.Scrape -> OptionActionRow(
                                icon = Icons.Rounded.CloudDownload,
                                label = stringResource(R.string.game_hub_scrape_game),
                                focused = isFocused,
                                onClick = { focusedIdx = idx; executeItem(item) }
                            )
                            GameOptionItem.PickScrapeMatch -> OptionActionRow(
                                icon = Icons.Rounded.Search,
                                label = stringResource(R.string.pocket_hub_scrape_pick_match),
                                focused = isFocused,
                                onClick = { focusedIdx = idx; executeItem(item) }
                            )
                            GameOptionItem.EditMetadata -> OptionActionRow(
                                icon = Icons.Rounded.Edit,
                                label = stringResource(R.string.pocket_hub_edit_metadata_title),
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
                                        .background(if (isFocused) colors.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                        .clickable { focusedIdx = idx; executeItem(item) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Checkbox(
                                        checked = member,
                                        onCheckedChange = { focusedIdx = idx; executeItem(item) }
                                    )
                                    Text(
                                        text = item.col.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (member) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                                onClick = { isTopIconRowFocused = false; focusedIdx = idx; executeItem(item) }
                            )
                        }
                    }
                }
            }
            }
        },
        footer = {}
    )

    if (showPreferredScreenPicker) {
        com.pocketlauncher.ui.components.PreferredScreenDialog(
            appLabel = game.cleanTitle,
            currentScreenKey = prefs.gameHubGamePreferredScreens[game.id],
            inlineOverlay = true,
            onSelectScreen = { selected ->
                LauncherSettings.setGameHubGamePreferredScreen(context, game.id, selected)
            },
            onDismiss = { showPreferredScreenPicker = false }
        )
    }

    if (showEmulatorPicker) {
        EmulatorPickerDialog(
            title = stringResource(R.string.game_hub_detail_emulator_picker_title),
            system = system,
            selectedPackage = game.customEmulatorPackage,
            selectedCoreFileName = game.customRetroArchCore,
            includeRetroArchCores = true,
            allowConfigureCustomEmulator = false,
            defaultOptionLabel = stringResource(R.string.game_hub_detail_emulator_default),
            onSelect = { pkg, core ->
                GameLibraryRepository.setCustomEmulator(context, game.id, pkg, core)
                showEmulatorPicker = false
            },
            onDismiss = { showEmulatorPicker = false }
        )
    }

    if (showCreateCollection) {
        var nameInput by remember { mutableStateOf("") }
        HubFormDialog(
            title = stringResource(R.string.game_hub_collection_create),
            confirmEnabled = nameInput.isNotBlank(),
            onDismiss = { showCreateCollection = false },
            onConfirm = {
                val created = GameLibraryRepository.createCollection(context, nameInput)
                if (created != null) {
                    GameLibraryRepository.toggleGameInCollection(context, created.id, game.id)
                }
                showCreateCollection = false
            }
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(stringResource(R.string.game_hub_collection_name_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showEditMetadata) {
        GameEditMetadataDialog(
            game = game,
            onDismiss = { showEditMetadata = false }
        )
    }

    if (showPickScrapeMatch) {
        GameScrapeMatchDialog(
            game = game,
            onDismiss = { showPickScrapeMatch = false }
        )
    }

    if (showGameInfo) {
        GameInfoDialog(
            game = game,
            showPhysicalArt = prefs.gameHubShowPhysicalArt,
            onOpenManual = if (!game.manualUri.isNullOrBlank()) {
                {
                    showGameInfo = false
                    showManualViewer = true
                }
            } else null,
            onDismiss = { showGameInfo = false }
        )
    }

    if (showManualViewer && !game.manualUri.isNullOrBlank()) {
        GameManualViewerOverlay(
            game = game,
            manualUri = game.manualUri,
            registerGamepad = true,
            onDismiss = { showManualViewer = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameInfoDialog(
    game: GameEntry,
    showPhysicalArt: Boolean,
    onOpenManual: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val system = remember(game.systemId) { GameSystem.fromId(game.systemId) }
    val raSummaries by com.pocketlauncher.data.games.RetroAchievementsService.summariesByGameId.collectAsState()
    val raSummary = raSummaries[game.id]
    val mediaEntries = remember(game) { game.availableVisualMedia() }
    var selectedMediaIdx by remember(game.id) { mutableIntStateOf(0) }
    val safeMediaIdx = if (mediaEntries.isEmpty()) 0 else selectedMediaIdx.coerceIn(0, mediaEntries.lastIndex)
    val selectedMediaUri = mediaEntries.getOrNull(safeMediaIdx)?.second
    val secondaryArtUri = if (showPhysicalArt) {
        game.physicalMediaUri ?: game.box3dUri ?: game.miximageUri ?: game.screenshotUri
    } else {
        game.screenshotUri
    }
    val ratingText = remember(game.rating) {
        val norm = GameLibraryUtils.normalizeRating(game.rating)
        if (norm != null && norm > 0f) String.format(java.util.Locale.US, "★ %.1f", norm * 5f) else null
    }
    val raText = remember(raSummary) {
        if (raSummary != null && raSummary.numTotal > 0) {
            val earned = maxOf(raSummary.numAwarded, raSummary.numAwardedHardcore)
            "$earned/${raSummary.numTotal}"
        } else "N/A"
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                scope.launch { scrollState.animateScrollTo((scrollState.value - 140).coerceAtLeast(0)) }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                scope.launch { scrollState.animateScrollTo((scrollState.value + 140).coerceAtMost(scrollState.maxValue)) }
                true
            }
            GamepadAction.DPAD_LEFT,
            GamepadAction.PREV_PAGE -> {
                if (mediaEntries.size > 1) {
                    selectedMediaIdx = (safeMediaIdx - 1 + mediaEntries.size) % mediaEntries.size
                }
                true
            }
            GamepadAction.DPAD_RIGHT,
            GamepadAction.NEXT_PAGE -> {
                if (mediaEntries.size > 1) {
                    selectedMediaIdx = (safeMediaIdx + 1) % mediaEntries.size
                }
                true
            }
            GamepadAction.BACK,
            GamepadAction.ACTIVATE_PRIMARY -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 440.dp,
        widthFraction = 0.90f,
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
                    val devPub = listOfNotNull(game.developer, game.publisher).distinct().joinToString(" · ")
                    if (devPub.isNotBlank()) {
                        Text(
                            text = devPub,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 330.dp)
                    .verticalScroll(scrollState)
            ) {
                // Uncropped box art + screenshot / physical media showcase
                val hasCover = !selectedMediaUri.isNullOrBlank() || !game.coverUri.isNullOrBlank() || game.androidComponentName != null
                val hasSecondary = !secondaryArtUri.isNullOrBlank()
                val activeMediaType = mediaEntries.getOrNull(safeMediaIdx)?.first
                val useFitTransparent = activeMediaType in setOf(
                    GameHubStorage.MEDIA_MIXIMAGES,
                    GameHubStorage.MEDIA_3DBOXES,
                    GameHubStorage.MEDIA_PHYSICAL,
                    GameHubStorage.MEDIA_SCREENSHOTS,
                    GameHubStorage.MEDIA_TITLESCREENS,
                    GameHubStorage.MEDIA_FANART
                )
                if (hasCover || hasSecondary) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(156.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceContainerHigh.copy(alpha = 0.7f))
                            .padding(8.dp)
                    ) {
                        val stageW = maxWidth
                        val stageH = maxHeight
                        val coverBitmap = rememberLoadedArtBitmap(game, selectedMediaUri ?: game.coverUri, 540)
                        val coverAspect = remember(coverBitmap, game.systemId) {
                            if (coverBitmap != null && coverBitmap.height > 0) {
                                (coverBitmap.width.toFloat() / coverBitmap.height.toFloat()).coerceIn(0.54f, 1.95f)
                            } else {
                                systemDefaultBoxAspect(game.systemId)
                            }
                        }
                        val showSideBySide = hasSecondary && mediaEntries.size <= 1
                        val maxCoverW = stageW * (if (showSideBySide) 0.56f else 1f)
                        val rawCoverW = stageH * coverAspect
                        val coverW = minOf(rawCoverW, maxCoverW)
                        val coverH = (coverW / coverAspect).coerceAtMost(stageH)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (hasCover) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (useFitTransparent) Color.Transparent else colors.surfaceContainerHighest,
                                    border = if (useFitTransparent) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    shadowElevation = if (useFitTransparent) 0.dp else 4.dp,
                                    modifier = Modifier
                                        .width(coverW)
                                        .height(coverH)
                                ) {
                                    if (coverBitmap != null) {
                                        Image(
                                            bitmap = coverBitmap,
                                            contentDescription = game.cleanTitle,
                                            contentScale = if (useFitTransparent) androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.FillBounds,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        GameArtImage(
                                            game = game,
                                            preferredUri = selectedMediaUri ?: game.coverUri,
                                            maxDimension = 540,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                            if (showSideBySide) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    GameArtImage(
                                        game = game,
                                        preferredUri = secondaryArtUri,
                                        maxDimension = 480,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }
                    if (mediaEntries.size > 1) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            mediaEntries.forEachIndexed { idx, (mediaType, _) ->
                                val selected = idx == safeMediaIdx
                                val labelRes = when (mediaType) {
                                    GameHubStorage.MEDIA_COVERS -> R.string.scrape_review_media_cover
                                    GameHubStorage.MEDIA_BACKCOVERS -> R.string.pocket_hub_scrape_opt_backcovers
                                    GameHubStorage.MEDIA_3DBOXES -> R.string.pocket_hub_scrape_opt_3dboxes
                                    GameHubStorage.MEDIA_MIXIMAGES -> R.string.pocket_hub_scrape_opt_miximages
                                    GameHubStorage.MEDIA_SCREENSHOTS -> R.string.scrape_review_media_screenshot
                                    GameHubStorage.MEDIA_TITLESCREENS -> R.string.pocket_hub_scrape_opt_titlescreens
                                    GameHubStorage.MEDIA_FANART -> R.string.scrape_review_media_fanart
                                    GameHubStorage.MEDIA_PHYSICAL -> R.string.scrape_review_media_physical
                                    else -> R.string.scrape_review_media_cover
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                                    border = if (selected) BorderStroke(1.dp, colors.primary) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedMediaIdx = idx }
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Metadata pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    game.releaseYear?.takeIf { it.isNotBlank() }?.let { GameInfoPill(it) }
                    game.genre?.takeIf { it.isNotBlank() }?.let { GameInfoPill(it) }
                    game.players?.takeIf { it.isNotBlank() }?.let { GameInfoPill(it, icon = Icons.Rounded.Person) }
                    ratingText?.let { GameInfoPill(it) }
                    if (game.playTimeSeconds > 0L) {
                        GameInfoPill(GameLibraryUtils.formatPlayTime(game.playTimeSeconds), icon = Icons.Rounded.Schedule)
                    }
                    GameInfoPill(
                        text = raText,
                        icon = Icons.Rounded.EmojiEvents,
                        accentIcon = raSummary != null && raSummary.numTotal > 0
                    )
                }

                // Full description
                val desc = remember(game.description) {
                    GameLibraryUtils.decodeHtmlEntities(game.description)?.trim()?.takeIf { it.isNotBlank() }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainerHigh.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = desc ?: stringResource(R.string.pocket_hub_game_info_no_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (desc != null) colors.onSurface else colors.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        footer = {
            if (onOpenManual != null) {
                CompactDialogButton(onClick = onOpenManual) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.manual_viewer_button))
                }
            }
        }
    )
}

@Composable
private fun GameInfoPill(
    text: String,
    icon: ImageVector? = null,
    accentIcon: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = colors.surfaceContainerHighest
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accentIcon) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BacklogStatusSelectorCard(
    statuses: List<com.pocketlauncher.data.games.BacklogStatus>,
    activeStatus: com.pocketlauncher.data.games.BacklogStatus,
    focused: Boolean,
    focusedStatusIndex: Int,
    onSelectStatus: (Int, com.pocketlauncher.data.games.BacklogStatus) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        shape = cardShape,
        color = colors.surfaceContainerLow,
        border = BorderStroke(
            width = if (focused) 1.5.dp else 1.dp,
            color = if (focused) colors.primary.copy(alpha = 0.65f) else colors.outlineVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = if (activeStatus != com.pocketlauncher.data.games.BacklogStatus.NONE) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.game_options_section_status),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(activeStatus.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (activeStatus != com.pocketlauncher.data.games.BacklogStatus.NONE) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            for (rowIndex in 0..1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (colIndex in 0..1) {
                        val sIdx = rowIndex * 2 + colIndex
                        val status = statuses.getOrNull(sIdx) ?: continue
                        val selected = status == activeStatus
                        val pillFocused = focused && sIdx == focusedStatusIndex
                        val (activeBg, activeFg, icon) = when (status) {
                            com.pocketlauncher.data.games.BacklogStatus.BACKLOG ->
                                Triple(colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.Bookmark)
                            com.pocketlauncher.data.games.BacklogStatus.PLAYING ->
                                Triple(colors.primaryContainer, colors.onPrimaryContainer, Icons.Rounded.PlayArrow)
                            com.pocketlauncher.data.games.BacklogStatus.COMPLETED ->
                                Triple(colors.tertiaryContainer, colors.onTertiaryContainer, Icons.Rounded.CheckCircle)
                            com.pocketlauncher.data.games.BacklogStatus.DROPPED ->
                                Triple(colors.errorContainer.copy(alpha = 0.85f), colors.onErrorContainer, Icons.Rounded.Close)
                            com.pocketlauncher.data.games.BacklogStatus.NONE ->
                                Triple(colors.surfaceContainerHighest, colors.onSurfaceVariant, Icons.Rounded.Bookmark)
                        }
                        val bg = if (selected) activeBg else colors.surfaceContainerHighest.copy(alpha = 0.58f)
                        val fg = if (selected) activeFg else colors.onSurfaceVariant
                        val pillShape = RoundedCornerShape(10.dp)
                        Surface(
                            shape = pillShape,
                            color = bg,
                            contentColor = fg,
                            border = when {
                                pillFocused -> BorderStroke(2.dp, colors.primary)
                                selected -> BorderStroke(1.dp, fg.copy(alpha = 0.35f))
                                else -> null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .clickable { onSelectStatus(sIdx, status) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(status.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected || pillFocused) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
}

@Composable
private fun OptionActionRow(
    icon: ImageVector,
    label: String,
    focused: Boolean,
    destructive: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val bg = when {
        focused && destructive -> colors.errorContainer
        focused -> colors.secondaryContainer
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val fg = when {
        focused && destructive -> colors.onErrorContainer
        destructive -> colors.error
        focused -> colors.onSecondaryContainer
        accent -> colors.primary
        else -> colors.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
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

private sealed class SystemContextOption(val key: String) {
    data object Open : SystemContextOption("open")
    data object EditCollection : SystemContextOption("edit_collection")
    data object AddToHome : SystemContextOption("add_to_home")
    data object Rescan : SystemContextOption("rescan")
    data object Scrape : SystemContextOption("scrape")
    data object Emulator : SystemContextOption("emulator")
    data object LaunchScreen : SystemContextOption("launch_screen")
    data object Hide : SystemContextOption("hide")
    data object ResetOrder : SystemContextOption("reset_order")
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SystemContextMenuDialog(
    collection: GameHubCollection,
    anchorBounds: IntRect?,
    hasCustomOrder: Boolean,
    targetScreenKey: String = "primary",
    onOpen: () -> Unit,
    onEditSmartCollection: ((com.pocketlauncher.data.games.SmartGameCollection) -> Unit)? = null,
    onHide: () -> Unit,
    onResetOrder: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val system = (collection as? GameHubCollection.System)?.system
    val smartCollection = (collection as? GameHubCollection.Smart)?.smartCollection
    val canEditSmart = smartCollection != null && onEditSmartCollection != null
    val canScrape = system != null
    val canPickEmulator = system != null && system != GameSystem.ANDROID
    val canHide = collection !is GameHubCollection.All

    var showEmulatorPicker by remember { mutableStateOf(false) }
    var showPreferredScreenPicker by remember { mutableStateOf(false) }

    val options = remember(collection.key, canEditSmart, canScrape, canPickEmulator, canHide, hasCustomOrder) {
        buildList {
            add(SystemContextOption.Open)
            if (canEditSmart) add(SystemContextOption.EditCollection)
            add(SystemContextOption.AddToHome)
            if (canScrape) add(SystemContextOption.Rescan)
            if (canScrape) add(SystemContextOption.Scrape)
            if (canPickEmulator) add(SystemContextOption.Emulator)
            if (prefs.isDualScreenActive() && system != null) add(SystemContextOption.LaunchScreen)
            if (hasCustomOrder) add(SystemContextOption.ResetOrder)
            if (canHide) add(SystemContextOption.Hide)
        }
    }

    var focusedIdx by remember(collection.key) { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (options.lastIndex).coerceAtLeast(0))
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    fun execute(opt: SystemContextOption) {
        when (opt) {
            SystemContextOption.Open -> {
                onDismiss()
                onOpen()
            }
            SystemContextOption.EditCollection -> {
                onDismiss()
                if (smartCollection != null) {
                    onEditSmartCollection?.invoke(smartCollection)
                }
            }
            SystemContextOption.AddToHome -> {
                val label = when (collection) {
                    is GameHubCollection.System -> collection.system.displayName
                    GameHubCollection.All -> context.getString(R.string.game_hub_collection_all)
                    GameHubCollection.Favorites -> context.getString(R.string.game_hub_collection_favorites)
                    GameHubCollection.Recents -> context.getString(R.string.game_hub_collection_recents)
                    is GameHubCollection.Custom -> collection.collection.name
                    is GameHubCollection.Smart -> collection.smartCollection.name
                }
                val cfg = prefs.forScreen(targetScreenKey == "secondary").let {
                    com.pocketlauncher.data.GridConfig(it.gridColumns, it.gridRows)
                }
                val added = com.pocketlauncher.data.HomeGridRepository.addGameSystemFolder(
                    context = context,
                    screenKey = targetScreenKey,
                    collectionKey = collection.key,
                    fallbackLabel = label,
                    config = cfg
                )
                Toast.makeText(
                    context,
                    context.getString(
                        if (added) R.string.pocket_hub_added_to_home_toast
                        else R.string.pocket_hub_home_no_space_toast,
                        label
                    ),
                    Toast.LENGTH_SHORT
                ).show()
                onDismiss()
            }
            SystemContextOption.Rescan -> {
                if (system != null) {
                    val appCtx = context.applicationContext
                    GameLibraryRepository.launchRescanSystem(appCtx, system) { count ->
                        val msg = if (count < 0) {
                            appCtx.getString(R.string.pocket_hub_scan_already_running)
                        } else {
                            appCtx.getString(R.string.pocket_hub_system_rescan_done, system.displayName, count)
                        }
                        Toast.makeText(appCtx, msg, Toast.LENGTH_SHORT).show()
                    }
                }
                onDismiss()
            }
            SystemContextOption.Scrape -> {
                if (system != null) {
                    GameScraper.launchSystemsScrape(
                        context = context,
                        systemIds = listOf(system.id),
                        onlyMissing = false,
                        label = system.displayName
                    )
                }
                onDismiss()
            }
            SystemContextOption.Emulator -> showEmulatorPicker = true
            SystemContextOption.LaunchScreen -> showPreferredScreenPicker = true
            SystemContextOption.ResetOrder -> {
                onResetOrder()
                onDismiss()
            }
            SystemContextOption.Hide -> {
                onHide()
                onDismiss()
            }
        }
    }

    if (!showEmulatorPicker && !showPreferredScreenPicker) {
        RegisterHubModalGamepad(
            hints = remember {
                listOf(
                    GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
                )
            },
            dimAndBlurBackdrop = false
        ) { action ->
            when (action) {
                GamepadAction.DPAD_UP -> {
                    if (options.isNotEmpty() && focusedIdx > 0) focusedIdx--
                    true
                }
                GamepadAction.DPAD_DOWN -> {
                    if (options.isNotEmpty() && focusedIdx < options.lastIndex) focusedIdx++
                    true
                }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    options.getOrNull(safeFocus)?.let(::execute)
                    true
                }
                GamepadAction.BACK -> {
                    onDismiss()
                    true
                }
                else -> true
            }
        }

        BackHandler(enabled = true, onBack = onDismiss)

        val density = LocalDensity.current
        val edgeMarginPx = with(density) { 12.dp.roundToPx() }
        val gapPx = with(density) { 6.dp.roundToPx() }
        var containerOriginX by remember { mutableIntStateOf(0) }
        var containerOriginY by remember { mutableIntStateOf(0) }
        var containerSize by remember { mutableStateOf(IntSize.Zero) }
        var popupSize by remember { mutableStateOf(IntSize.Zero) }

        val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
        val ready = popupSize != IntSize.Zero && containerSize != IntSize.Zero
        val popupScale by animateFloatAsState(
            targetValue = if (ready) 1f else 0.94f,
            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else androidx.compose.animation.core.snap(),
            label = "sysCtxScale"
        )
        val popupAlpha by animateFloatAsState(
            targetValue = if (ready) 1f else 0f,
            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else androidx.compose.animation.core.snap(),
            label = "sysCtxAlpha"
        )

        val computedOffset = remember(anchorBounds, containerOriginX, containerOriginY, containerSize, popupSize, edgeMarginPx, gapPx) {
            if (!ready) {
                IntOffset.Zero
            } else {
                val relAnchor = anchorBounds?.let { b ->
                    IntRect(
                        left = b.left - containerOriginX,
                        top = b.top - containerOriginY,
                        right = b.right - containerOriginX,
                        bottom = b.bottom - containerOriginY
                    )
                } ?: IntRect(
                    left = (containerSize.width - popupSize.width) / 2,
                    top = (containerSize.height - popupSize.height) / 2,
                    right = (containerSize.width + popupSize.width) / 2,
                    bottom = (containerSize.height + popupSize.height) / 2
                )
                anchoredPopupPosition(relAnchor, containerSize, popupSize, edgeMarginPx, gapPx)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInWindow()
                    containerOriginX = pos.x.roundToInt()
                    containerOriginY = pos.y.roundToInt()
                    containerSize = coords.size
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .offset { computedOffset }
                    .onSizeChanged { popupSize = it }
                    .graphicsLayer {
                        scaleX = popupScale
                        scaleY = popupScale
                        alpha = if (!ready) 0f else popupAlpha
                    }
                    .width(236.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (system != null) {
                            GameSystemBadgeMini(system = system, size = 24.dp, highlighted = true)
                        } else if (smartCollection != null) {
                            SmartCollectionEmblem(
                                collection = smartCollection,
                                isFocused = true,
                                size = 26.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = collection.label(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(
                        color = colors.outlineVariant.copy(alpha = 0.45f)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        options.forEachIndexed { idx, opt ->
                            val isFocused = idx == safeFocus
                            if (opt == SystemContextOption.Hide && idx > 0) {
                                HorizontalDivider(
                                    color = colors.outlineVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            when (opt) {
                                SystemContextOption.Open -> OptionActionRow(
                                    icon = Icons.Rounded.PlayArrow,
                                    label = stringResource(R.string.pocket_hub_system_open),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.EditCollection -> OptionActionRow(
                                    icon = Icons.Rounded.Edit,
                                    label = stringResource(R.string.smart_col_edit_title),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.AddToHome -> OptionActionRow(
                                    icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                    label = stringResource(R.string.pocket_hub_add_to_home),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.Rescan -> OptionActionRow(
                                    icon = Icons.Rounded.Refresh,
                                    label = stringResource(R.string.pocket_hub_system_rescan),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.Scrape -> OptionActionRow(
                                    icon = Icons.Rounded.CloudDownload,
                                    label = stringResource(R.string.settings_game_hub_scrape_system),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.Emulator -> OptionActionRow(
                                    icon = Icons.Rounded.Tune,
                                    label = stringResource(R.string.pocket_hub_system_emulator),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.LaunchScreen -> OptionActionRow(
                                    icon = Icons.Rounded.Tune,
                                    label = stringResource(R.string.preferred_screen_dialog_title),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.ResetOrder -> OptionActionRow(
                                    icon = Icons.Rounded.Restore,
                                    label = stringResource(R.string.pocket_hub_system_reset_order),
                                    focused = isFocused,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                                SystemContextOption.Hide -> OptionActionRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    label = stringResource(R.string.pocket_hub_system_hide),
                                    focused = isFocused,
                                    destructive = true,
                                    onClick = { focusedIdx = idx; execute(opt) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPreferredScreenPicker && system != null) {
        com.pocketlauncher.ui.components.PreferredScreenDialog(
            appLabel = system.displayName,
            currentScreenKey = prefs.gameHubSystemPreferredScreens[system.id],
            inlineOverlay = true,
            onSelectScreen = { selected ->
                LauncherSettings.setGameHubSystemPreferredScreen(context, system.id, selected)
            },
            onDismiss = {
                showPreferredScreenPicker = false
                onDismiss()
            }
        )
    }

    if (showEmulatorPicker && system != null) {
        EmulatorPickerDialog(
            title = stringResource(R.string.settings_game_hub_pick_app_title, system.displayName),
            system = system,
            selectedPackage = prefs.gameHubSystemEmulators[system.id],
            selectedCoreFileName = prefs.gameHubRetroArchCores[system.id],
            includeRetroArchCores = true,
            onSelect = { pkg, core ->
                LauncherSettings.setGameHubSystemEmulator(context, system.id, pkg)
                LauncherSettings.setGameHubRetroArchCore(context, system.id, core)
                showEmulatorPicker = false
            },
            onDismiss = { showEmulatorPicker = false }
        )
    }
}
