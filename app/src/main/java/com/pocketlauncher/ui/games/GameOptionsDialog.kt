package com.pocketlauncher.ui.games

import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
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

private sealed class GameOptionItem(val key: String) {
    data object Play : GameOptionItem("play")
    data object PlayOpposite : GameOptionItem("play_opposite")
    data object ToggleFavorite : GameOptionItem("favorite")
    data object SetAsSystemImage : GameOptionItem("set_sys_img")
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
    val prefs by LauncherSettings.prefs.collectAsState()
    val isFeaturedForSystem = prefs.gameHubSystemFeaturedGames[game.systemId] == game.id
    val hasGameArt = !game.fanartUri.isNullOrBlank() || !game.screenshotUri.isNullOrBlank() || !game.coverUri.isNullOrBlank()
    val collections by GameLibraryRepository.customCollections.collectAsState()
    val installedEmulators = remember(game.systemId) {
        if (game.androidComponentName != null) emptyList()
        else EmulatorCatalog.getInstalledEmulatorsForSystem(context, game.systemId)
    }

    var showEmulatorPicker by remember { mutableStateOf(false) }
    var showCreateCollection by remember { mutableStateOf(false) }

    val items = remember(game.id, isDualScreenActive, installedEmulators.size, collections, hasGameArt) {
        buildList {
            add(GameOptionItem.Play)
            if (isDualScreenActive) add(GameOptionItem.PlayOpposite)
            add(GameOptionItem.ToggleFavorite)
            if (hasGameArt && system != null) add(GameOptionItem.SetAsSystemImage)
            if (game.androidComponentName == null) add(GameOptionItem.Scrape)
            if (game.androidComponentName == null && installedEmulators.isNotEmpty()) add(GameOptionItem.PickEmulator)
            collections.forEach { add(GameOptionItem.CollectionToggle(it)) }
            add(GameOptionItem.CreateCollection)
            add(GameOptionItem.HideGame)
        }
    }

    val firstCollectionIdx = remember(items) {
        items.indexOfFirst { it is GameOptionItem.CollectionToggle || it is GameOptionItem.CreateCollection }
    }
    val hideIdx = remember(items) { items.indexOfFirst { it is GameOptionItem.HideGame } }

    var focusedIdx by remember(game.id) { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (items.lastIndex).coerceAtLeast(0))
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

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
                if (items.isNotEmpty() && focusedIdx > 0) focusedIdx--
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (items.isNotEmpty() && focusedIdx < items.lastIndex) focusedIdx++
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                items.getOrNull(safeFocus)?.let(::executeItem)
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

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 300.dp,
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
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(items, key = { _, it -> it.key }) { idx, item ->
                    val isFocused = idx == safeFocus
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
                                onClick = { focusedIdx = idx; executeItem(item) }
                            )
                        }
                    }
                }
            }
        },
        footer = {}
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
    data object Emulator : SystemContextOption("emulator")
    data object Hide : SystemContextOption("hide")
    data object ResetOrder : SystemContextOption("reset_order")
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SystemContextMenuDialog(
    collection: GameHubCollection,
    anchorBounds: IntRect?,
    hasCustomOrder: Boolean,
    onOpen: () -> Unit,
    onHide: () -> Unit,
    onResetOrder: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val system = (collection as? GameHubCollection.System)?.system
    val canPickEmulator = system != null && system != GameSystem.ANDROID
    val canHide = collection !is GameHubCollection.All

    var showEmulatorPicker by remember { mutableStateOf(false) }

    val options = remember(collection.key, canPickEmulator, canHide, hasCustomOrder) {
        buildList {
            add(SystemContextOption.Open)
            if (canPickEmulator) add(SystemContextOption.Emulator)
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
            SystemContextOption.Emulator -> showEmulatorPicker = true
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

    if (!showEmulatorPicker) {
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

        val ready = popupSize != IntSize.Zero && containerSize != IntSize.Zero
        val popupScale by animateFloatAsState(
            targetValue = if (ready) 1f else 0.94f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "sysCtxScale"
        )
        val popupAlpha by animateFloatAsState(
            targetValue = if (ready) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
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
                                SystemContextOption.Emulator -> OptionActionRow(
                                    icon = Icons.Rounded.Tune,
                                    label = stringResource(R.string.pocket_hub_system_emulator),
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

    if (showEmulatorPicker && system != null) {
        val installed = remember(system.id) { EmulatorCatalog.getInstalledEmulatorsForSystem(context, system.id) }
        val cores = remember(system.id) { EmulatorCatalog.retroArchCoresForSystem(system.id) }
        val selectedPkg = prefs.gameHubSystemEmulators[system.id]
        val selectedCore = prefs.gameHubRetroArchCores[system.id]
        val emuOptions = remember(system.id, installed, cores, selectedPkg, selectedCore) {
            buildList<ControllerPickerOption<Pair<String?, String?>>> {
                add(
                    ControllerPickerOption(
                        null to null,
                        context.getString(R.string.settings_game_hub_emulator_auto_label),
                        selectedPkg == null
                    )
                )
                installed.forEach { emu ->
                    if (emu.packageName.startsWith("com.retroarch") && cores.isNotEmpty()) {
                        cores.forEach { core ->
                            add(
                                ControllerPickerOption(
                                    emu.packageName to core.fileName,
                                    "${emu.definition.displayName} · ${core.label}",
                                    selectedPkg == emu.packageName && selectedCore == core.fileName
                                )
                            )
                        }
                    } else {
                        add(
                            ControllerPickerOption(
                                emu.packageName to null,
                                emu.definition.displayName,
                                selectedPkg == emu.packageName
                            )
                        )
                    }
                }
            }
        }
        ControllerPickerDialog(
            title = stringResource(R.string.settings_game_hub_pick_app_title, system.displayName),
            options = emuOptions,
            onSelect = { (pkg, core) ->
                LauncherSettings.setGameHubSystemEmulator(context, system.id, pkg)
                LauncherSettings.setGameHubRetroArchCore(context, system.id, core)
                showEmulatorPicker = false
            },
            onDismiss = { showEmulatorPicker = false }
        )
    }
}
