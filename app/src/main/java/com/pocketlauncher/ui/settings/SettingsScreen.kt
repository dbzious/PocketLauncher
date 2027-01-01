package com.pocketlauncher.ui.settings

import com.pocketlauncher.ui.components.fadingVerticalScroll
import com.pocketlauncher.ui.components.verticalFade
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import kotlin.math.roundToInt
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.pocketlauncher.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.CategoryBarPosition
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.FolderShape
import com.pocketlauncher.data.FolderStyle
import com.pocketlauncher.data.IconShape
import com.pocketlauncher.data.IconPackInfo
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.IconSizePreset
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.drawerBottomBleed
import com.pocketlauncher.ui.components.drawerOpenBottomBorder
import com.pocketlauncher.ui.components.CompactDialogButton
import kotlin.math.roundToInt

internal enum class SettingsPage(@StringRes val titleRes: Int) {
    MAIN(R.string.settings_title),
    HOME(R.string.settings_home_title),
    DRAWER(R.string.settings_drawer_title),
    APPEARANCE(R.string.settings_appearance_title),
    GESTURES(R.string.settings_gestures_title),
    CONTROLLER(R.string.settings_controller_navigation_title),
    BOTTOM_HUB(R.string.settings_bottom_hub_title),
    GAME_HUB(R.string.settings_game_hub_title),
    SYSTEM(R.string.settings_system_title)
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    apps: List<AppInfo>,
    prefs: LauncherPrefs,
    displayState: DisplayState,
    initialEditingSecondary: Boolean,
    initialOpenDrawerSettings: Boolean = false,
    initialOpenGameHubSettings: Boolean = false,
    onSyncScreensChange: (Boolean) -> Unit,
    onUpdateScreenSettings: (isSecondary: Boolean, (ScreenSettings) -> ScreenSettings) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onDynamicColorsToggle: (Boolean) -> Unit,
    onSecondaryActionClick: (() -> Unit)?,
    gamepadDispatcher: GamepadDispatcher? = null,
    gamepadHintBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    onPullFractionChange: (Float) -> Unit = {},
    onBack: () -> Unit,
    onOpenPocketHubSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedPacks by IconPackManager.installedPacks.collectAsState()
    val packVersion by IconPackManager.packVersion.collectAsState()
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()

    var currentPage by remember(initialOpenDrawerSettings, initialOpenGameHubSettings) {
        mutableStateOf(
            when {
                initialOpenGameHubSettings -> SettingsPage.GAME_HUB
                initialOpenDrawerSettings -> SettingsPage.DRAWER
                else -> SettingsPage.MAIN
            }
        )
    }
    var editingSecondary by remember { mutableStateOf(initialEditingSecondary) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showHiddenAppsDialog by remember { mutableStateOf(false) }
    var showEditCategoriesDialog by remember { mutableStateOf(false) }
    var showGamepadLegendDialog by remember { mutableStateOf(false) }
    var showButtonMappingDialog by remember { mutableStateOf(false) }
    var showCustomColor by remember { mutableStateOf(false) }
    var editingButtonSlot by remember { mutableStateOf<Pair<com.pocketlauncher.input.GamepadButton, Boolean>?>(null) }
    var confirmClearMappings by remember { mutableStateOf(false) }
    var confirmResetSection by remember { mutableStateOf(false) }
    var showExportBackupDialog by remember { mutableStateOf(false) }
    var includeCredentialsInExport by remember { mutableStateOf(false) }
    val exportScope = androidx.compose.runtime.rememberCoroutineScope()
    val exportBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val includeCreds = includeCredentialsInExport
            exportScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val ok = runCatching {
                    val json = com.pocketlauncher.data.BackupManager.exportJson(
                        context = context.applicationContext,
                        includeCredentials = includeCreds
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: return@runCatching false
                    true
                }.getOrDefault(false)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(
                            if (ok) R.string.settings_backup_exported else R.string.settings_backup_failed
                        ),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    var confirmResetMappings by remember { mutableStateOf(false) }
    var confirmResetSwapCombo by remember { mutableStateOf(false) }
    var reassignedNotice by remember { mutableStateOf<Triple<com.pocketlauncher.input.GamepadCommand, com.pocketlauncher.input.GamepadButton, Boolean>?>(null) }
    var showSwapComboDialog by remember { mutableStateOf(false) }
    var shortcutPickerTarget by remember { mutableStateOf<String?>(null) }
    var pendingSyncEdit by remember { mutableStateOf<Pair<Boolean, (ScreenSettings) -> ScreenSettings>?>(null) }

    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 160.dp.toPx() }
    val maxBlurFadePx = with(density) { 260.dp.toPx() }
    val coroutineScope = rememberCoroutineScope()
    val pullAnim = remember { Animatable(0f) }
    val mainScrollState = rememberScrollState()
    var activeScrollState by remember { mutableStateOf(mainScrollState) }
    var lastMainSubpage by remember { mutableStateOf<SettingsPage?>(null) }
    val focusController = remember { SettingsFocusController() }
    val dismissSettings = { focusController.clear(); onBack() }
    var popupGamepadHandler by remember { mutableStateOf<((GamepadAction) -> Boolean)?>(null) }

    LaunchedEffect(currentPage) {
        focusController.clear()
        val targetKey = lastMainSubpage
        if (currentPage == SettingsPage.MAIN && targetKey != null) {
            var frames = 0
            while (!focusController.hasEntry(targetKey) && frames < 20) {
                androidx.compose.runtime.withFrameNanos {}
                frames++
            }
            if (gamepadDispatcher?.usingGamepad == true) focusController.focus(targetKey, bringIntoView = false)
        } else if (currentPage != SettingsPage.MAIN && gamepadDispatcher?.usingGamepad == true) {
            val hasScopeCard = currentPage != SettingsPage.SYSTEM &&
                currentPage != SettingsPage.BOTTOM_HUB &&
                currentPage != SettingsPage.GAME_HUB &&
                prefs.isDualScreenActive(displayState.hasSecondaryDisplay)
            val skipKey = if (hasScopeCard) SCOPE_SELECTOR_FOCUS_KEY else null
            var frames = 0
            while (!focusController.hasPositionedEntry(skipKey) && frames < 20) {
                androidx.compose.runtime.withFrameNanos {}
                frames++
            }
            focusController.suppressNextBringIntoView = true
            focusController.focusFirst(skipKey = skipKey)
        }
    }

    LaunchedEffect(focusController.focusedKey, focusController.hintVisible, focusController.interactionTick) {
        if (focusController.hintVisible && focusController.focusedKey != null) {
            delay(3000L)
            focusController.hideHint()
        }
    }

    val settingsHintFocus = focusController.focusedKey
    val settingsHintTick = focusController.interactionTick
    val settingsDialogOpen = showExportBackupDialog || confirmResetSection || shortcutPickerTarget != null || showGamepadLegendDialog || showButtonMappingDialog || editingButtonSlot != null || confirmClearMappings || confirmResetMappings || confirmResetSwapCombo || reassignedNotice != null || showSwapComboDialog || showIconPackDialog || showHiddenAppsDialog || showEditCategoriesDialog || pendingSyncEdit != null
    androidx.compose.runtime.SideEffect {
        gamepadDispatcher?.hints = buildList {
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.DPAD_UP, if (settingsHintFocus != null && settingsHintTick >= 0 && focusController.canAdjust()) R.string.gamepad_hint_adjust else R.string.gamepad_hint_navigate))
            if (settingsDialogOpen || popupGamepadHandler != null || showCustomColor || focusController.canActivate())
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select))
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
            if (currentPage == SettingsPage.CONTROLLER && !settingsDialogOpen) add(com.pocketlauncher.input.GamepadHint(GamepadAction.CONTEXT_MENU, R.string.settings_controller_info_hint, com.pocketlauncher.input.GamepadButton.START))
            if (popupGamepadHandler == null && !showCustomColor && !settingsDialogOpen) {
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.FIRST_PAGE, R.string.gamepad_hint_first_item))
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.LAST_PAGE, R.string.gamepad_hint_last_item))
            }
        }
    }
    gamepadDispatcher?.rawKeyHandler = if (currentPage == SettingsPage.CONTROLLER && !settingsDialogOpen && !showCustomColor) { event ->
        if (event.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_START) {
            if (event.action == android.view.KeyEvent.ACTION_UP) showGamepadLegendDialog = true
            true
        } else false
    } else null
    gamepadDispatcher?.handler = { action ->
        val popupHandler = popupGamepadHandler
        if (popupHandler != null) {
            popupHandler(action)
        } else if (showCustomColor) {
            when (action) {
                GamepadAction.BACK -> { showCustomColor = false; true }
                GamepadAction.DPAD_UP, GamepadAction.DPAD_DOWN, GamepadAction.DPAD_LEFT,
                GamepadAction.DPAD_RIGHT, GamepadAction.ACTIVATE_PRIMARY -> false
                else -> true
            }
        } else if (settingsDialogOpen) {
            when (action) {
                GamepadAction.BACK -> {
                    when {
                        reassignedNotice != null -> reassignedNotice = null
                        confirmClearMappings -> confirmClearMappings = false
                        confirmResetSection -> confirmResetSection = false
                        confirmResetMappings -> confirmResetMappings = false
                        confirmResetSwapCombo -> confirmResetSwapCombo = false
                        showExportBackupDialog -> showExportBackupDialog = false
                        editingButtonSlot != null -> editingButtonSlot = null
                        else -> {
                            shortcutPickerTarget = null
                            showGamepadLegendDialog = false
                            showButtonMappingDialog = false
                            showSwapComboDialog = false
                            showIconPackDialog = false
                            showHiddenAppsDialog = false
                            showEditCategoriesDialog = false
                            pendingSyncEdit = null
                        }
                    }
                    true
                }
                GamepadAction.DPAD_UP,
                GamepadAction.DPAD_DOWN,
                GamepadAction.DPAD_LEFT,
                GamepadAction.DPAD_RIGHT,
                GamepadAction.ACTIVATE_PRIMARY -> false
                else -> true
            }
        } else {
            when (action) {
                GamepadAction.DPAD_DOWN -> {
                    focusController.moveDown()
                    true
                }
                GamepadAction.DPAD_UP -> {
                    focusController.moveUp()
                    true
                }
                GamepadAction.DPAD_LEFT -> {
                    focusController.triggerLeft()
                    true
                }
                GamepadAction.DPAD_RIGHT -> {
                    focusController.triggerRight()
                    true
                }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    focusController.triggerActivate()
                    true
                }
                GamepadAction.BACK -> {
                    when (currentPage) {
                        SettingsPage.DRAWER -> if (initialOpenDrawerSettings) dismissSettings() else currentPage = SettingsPage.MAIN
                        SettingsPage.GAME_HUB -> if (initialOpenGameHubSettings) dismissSettings() else currentPage = SettingsPage.MAIN
                        SettingsPage.MAIN -> dismissSettings()
                        else -> currentPage = SettingsPage.MAIN
                    }
                    true
                }
                GamepadAction.FIRST_PAGE -> {
                    focusController.focusFirst()
                    coroutineScope.launch { activeScrollState.animateScrollTo(0) }
                    true
                }
                GamepadAction.LAST_PAGE -> {
                    focusController.focusLast()
                    coroutineScope.launch { activeScrollState.animateScrollTo(activeScrollState.maxValue) }
                    true
                }
                else -> true
            }
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { pullAnim.value }.collect { offset ->
            onPullFractionChange((offset / maxBlurFadePx).coerceIn(0f, 1f))
        }
    }

    val pullNestedScroll = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // Focus relocation may also dispatch nested scroll. Only a touch gesture
                // (which clears controller focus on pointer down) may pull the sheet.
                if (source == NestedScrollSource.UserInput && available.y > 0f && focusController.focusedKey == null) {
                    coroutineScope.launch {
                        pullAnim.snapTo((pullAnim.value + available.y).coerceAtLeast(0f))
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && focusController.focusedKey == null && available.y < 0f && pullAnim.value > 0f) {
                    val consumedY = available.y.coerceAtLeast(-pullAnim.value)
                    coroutineScope.launch {
                        pullAnim.snapTo((pullAnim.value + consumedY).coerceAtLeast(0f))
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pullAnim.value > 0f) {
                    if (pullAnim.value > dismissThresholdPx) {
                        dismissSettings()
                    } else {
                        pullAnim.animateTo(0f)
                    }
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        IconPackManager.discoverIconPacks(context)
    }

    fun navigateBack() {
        when (currentPage) {
            SettingsPage.DRAWER -> if (initialOpenDrawerSettings) dismissSettings() else currentPage = SettingsPage.MAIN
            SettingsPage.GAME_HUB -> if (initialOpenGameHubSettings) dismissSettings() else currentPage = SettingsPage.MAIN
            SettingsPage.MAIN -> dismissSettings()
            else -> currentPage = SettingsPage.MAIN
        }
    }

    BackHandler(enabled = true) {
        navigateBack()
    }

    val hasHardwareDualScreen = displayState.hasSecondaryDisplay
    val isDualScreenActive = prefs.isDualScreenActive(hasHardwareDualScreen)
    val syncActive = isDualScreenActive && prefs.syncScreens
    val activeTargetSecondary = if (!isDualScreenActive || prefs.syncScreens) false else editingSecondary
    val screenSettings = prefs.forScreen(activeTargetSecondary)
    fun applySetting(
        isDiffering: Boolean,
        affectsLayout: Boolean = false,
        transform: (ScreenSettings) -> ScreenSettings
    ) {
        if (syncActive && isDiffering) {
            pendingSyncEdit = affectsLayout to transform
        } else {
            onUpdateScreenSettings(activeTargetSecondary, transform)
        }
    }
    val selectedPackLabel = remember(screenSettings.iconPackPackage, installedPacks, context) {
        if (screenSettings.iconPackPackage == null) {
            context.getString(R.string.settings_icon_pack_default)
        } else {
            installedPacks.firstOrNull { it.packageName == screenSettings.iconPackPackage }?.label
                ?: screenSettings.iconPackPackage
        }
    }

    val sheetTintColor = com.pocketlauncher.ui.components.drawerSurfaceColor(prefs.forScreen(initialEditingSecondary).drawerTransparency)
    val sheetShape = com.pocketlauncher.ui.components.drawerShape

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            focusController.clear()
                        }
                    }
                }
            }
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBack
            )
            .padding(top = 6.dp)
    ) {
        Surface(
            shape = sheetShape,
            color = sheetTintColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullNestedScroll)
                .graphicsLayer {
                    translationY = pullAnim.value
                }
                .drawerBottomBleed(sheetTintColor)
                .drawerOpenBottomBorder(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize().then(com.pocketlauncher.ui.components.etchedGlass())) {
                // Drag handle pill + header (pull down anywhere here dismisses)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    coroutineScope.launch { pullAnim.snapTo(0f) }
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    coroutineScope.launch {
                                        pullAnim.snapTo((pullAnim.value + dragAmount).coerceAtLeast(0f))
                                    }
                                },
                                onDragEnd = {
                                    if (pullAnim.value > dismissThresholdPx) {
                                        dismissSettings()
                                    } else {
                                        coroutineScope.launch { pullAnim.animateTo(0f) }
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch { pullAnim.animateTo(0f) }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { navigateBack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val animationsEnabled = LocalAnimationsEnabled.current
                        AnimatedContent(
                            targetState = currentPage,
                            transitionSpec = {
                                if (!animationsEnabled) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val forward = targetState != SettingsPage.MAIN
                                    (slideInHorizontally(
                                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                                        initialOffsetX = { if (forward) (it * 0.14f).toInt() else -(it * 0.14f).toInt() }
                                    ) + fadeIn(
                                        animationSpec = tween(220, easing = LinearOutSlowInEasing)
                                    )) togetherWith (slideOutHorizontally(
                                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                                        targetOffsetX = { if (forward) -(it * 0.10f).toInt() else (it * 0.10f).toInt() }
                                    ) + fadeOut(
                                        animationSpec = tween(140, easing = FastOutLinearInEasing)
                                    )) using SizeTransform(clip = false)
                                }
                            },
                            label = "settingsHeaderTitle"
                        ) { titlePage ->
                            Text(
                                text = stringResource(if (titlePage == SettingsPage.HOME && prefs.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) R.string.settings_home_single_title else titlePage.titleRes),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                val animationsEnabled = LocalAnimationsEnabled.current
                val isSubpageOpen = currentPage != SettingsPage.MAIN
                var activeSubpage by remember {
                    mutableStateOf<SettingsPage?>(if (initialOpenDrawerSettings) SettingsPage.DRAWER else null)
                }
                if (isSubpageOpen) {
                    activeSubpage = currentPage
                }
                val subpageProgress by animateFloatAsState(
                    targetValue = if (isSubpageOpen) 1f else 0f,
                    animationSpec = if (animationsEnabled) {
                        tween(300, easing = FastOutSlowInEasing)
                    } else {
                        androidx.compose.animation.core.snap()
                    },
                    label = "settingsSubpageProgress"
                )
                LaunchedEffect(isSubpageOpen, subpageProgress) {
                    if (!isSubpageOpen && subpageProgress == 0f) {
                        activeSubpage = null
                    }
                }
                LaunchedEffect(currentPage) {
                    if (currentPage == SettingsPage.MAIN) {
                        activeScrollState = mainScrollState
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = gamepadHintBottomInset)
                        .clipToBounds()
                ) {
                    // Base layer: MAIN remains mounted so mainScrollState is never detached or reset
                    CompositionLocalProvider(LocalSettingsFocus provides if (!isSubpageOpen) focusController else null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = -size.width * 0.12f * subpageProgress
                                    alpha = (1f - subpageProgress).coerceIn(0f, 1f)
                                }
                                .then(
                                    if (subpageProgress > 0.01f) {
                                        Modifier.pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    awaitPointerEvent().changes.forEach { it.consume() }
                                                }
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalFade(mainScrollState)
                                    .verticalScroll(mainScrollState)
                                    .padding(start = 16.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (isDualScreenActive) {
                                    ScopeSelectorCard(
                                        syncScreens = prefs.syncScreens,
                                        editingSecondary = editingSecondary,
                                        onSyncChange = onSyncScreensChange,
                                        onSelectScreen = { editingSecondary = it }
                                    )
                                }
                                SettingsMainPage(
                                    prefs = prefs,
                                    screenSettings = screenSettings,
                                    isDualScreenActive = isDualScreenActive,
                                    selectedPackLabel = selectedPackLabel,
                                    onSelectPage = { page ->
                                        lastMainSubpage = page
                                        currentPage = page
                                    }
                                )
                            }
                            SettingsScrollbar(
                                scrollState = mainScrollState,
                                visible = !isSubpageOpen && subpageProgress == 0f,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }

                    // Top layer: Active subpage
                    val displayedSubpage = if (isSubpageOpen) currentPage else activeSubpage
                    if (displayedSubpage != null && (isSubpageOpen || subpageProgress > 0.001f)) {
                        val subpageScrollState = remember(displayedSubpage) {
                            androidx.compose.foundation.ScrollState(0)
                        }
                        if (isSubpageOpen) {
                            LaunchedEffect(displayedSubpage, subpageScrollState) {
                                activeScrollState = subpageScrollState
                            }
                        }
                        CompositionLocalProvider(LocalSettingsFocus provides if (isSubpageOpen) focusController else null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = size.width * 0.18f * (1f - subpageProgress)
                                        alpha = subpageProgress.coerceIn(0f, 1f)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalFade(subpageScrollState)
                                        .verticalScroll(subpageScrollState)
                                        .padding(start = 16.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (displayedSubpage != SettingsPage.SYSTEM &&
                                        displayedSubpage != SettingsPage.BOTTOM_HUB &&
                                        displayedSubpage != SettingsPage.GAME_HUB &&
                                        isDualScreenActive
                                    ) {
                                        ScopeSelectorCard(
                                            syncScreens = prefs.syncScreens,
                                            editingSecondary = editingSecondary,
                                            onSyncChange = onSyncScreensChange,
                                            onSelectScreen = { editingSecondary = it }
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        when (displayedSubpage) {
                                            SettingsPage.MAIN -> Unit

                SettingsPage.GESTURES -> {
                    SettingsGesturesPage(
                        prefs = prefs,
                        screenSettings = screenSettings,
                        isDualScreenActive = isDualScreenActive,
                        syncActive = syncActive,
                        applySetting = { d, l, t -> applySetting(d, l, t) }
                    )
                }

                SettingsPage.HOME -> {
                    SettingsHomePage(
                        context = context,
                        prefs = prefs,
                        screenSettings = screenSettings,
                        displayState = displayState,
                        syncActive = syncActive,
                        activeTargetSecondary = activeTargetSecondary,
                        applySetting = { d, l, t -> applySetting(d, l, t) }
                    )
                }

                SettingsPage.DRAWER -> {
                    SettingsDrawerPage(
                        prefs = prefs,
                        screenSettings = screenSettings,
                        syncActive = syncActive,
                        applySetting = { d, l, t -> applySetting(d, l, t) },
                        onOpenEditCategories = { showEditCategoriesDialog = true },
                        onOpenHiddenApps = { showHiddenAppsDialog = true }
                    )
                }

                SettingsPage.APPEARANCE -> {
                    SettingsAppearancePage(
                        context = context,
                        prefs = prefs,
                        screenSettings = screenSettings,
                        syncActive = syncActive,
                        installedPacks = installedPacks,
                        selectedPackLabel = selectedPackLabel,
                        showCustomColor = showCustomColor,
                        onShowCustomColorChange = { showCustomColor = it },
                        onOpenIconPackDialog = { showIconPackDialog = true },
                        onHapticToggle = onHapticToggle,
                        applySetting = { d, l, t -> applySetting(d, l, t) }
                    )
                }

                SettingsPage.CONTROLLER -> {
                    SettingsControllerPage(
                        context = context,
                        apps = apps,
                        prefs = prefs,
                        screenSettings = screenSettings,
                        isDualScreenActive = isDualScreenActive,
                        syncActive = syncActive,
                        applySetting = { d, l, t -> applySetting(d, l, t) },
                        onOpenButtonMapping = { showButtonMappingDialog = true },
                        onOpenGamepadLegend = { showGamepadLegendDialog = true },
                        onOpenSwapCombo = { showSwapComboDialog = true },
                        onOpenShortcutPicker = { shortcutPickerTarget = it }
                    )
                }
                SettingsPage.BOTTOM_HUB -> {
                    SettingsBottomHubPage(context = context, prefs = prefs)
                }
                SettingsPage.GAME_HUB -> {
                    SettingsGameHubPage(
                        context = context,
                        prefs = prefs,
                        isDualScreenActive = isDualScreenActive,
                        onOpenPocketHubSettings = onOpenPocketHubSettings
                    )
                }
                SettingsPage.SYSTEM -> {
                    SettingsSystemPage(
                        context = context,
                        prefs = prefs,
                        hasHardwareDualScreen = hasHardwareDualScreen,
                        isDualScreenActive = isDualScreenActive,
                        coroutineScope = coroutineScope,
                        focusController = focusController,
                        onRequestExportBackup = {
                            includeCredentialsInExport = false
                            showExportBackupDialog = true
                        }
                    )
                }
                                        }
                                    }
                                    val openReset = { confirmResetSection = true }
                                    SettingsCard {
                                        Button(
                                            onClick = openReset,
                                            modifier = Modifier.fillMaxWidth().settingsFocusable(onActivate = openReset)
                                        ) {
                                            Text(stringResource(if (displayedSubpage == SettingsPage.SYSTEM) R.string.settings_reset_everything else R.string.settings_reset_section))
                                        }
                                    }
                                } // end subpage Column
                                SettingsScrollbar(
                                    scrollState = subpageScrollState,
                                    visible = isSubpageOpen && subpageProgress == 1f,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            } // end subpage Box
                        } // end CompositionLocalProvider
                    } // end if (displayedSubpage != null)
                } // end two-layer Box
        } // end Column inside Surface
    } // end Surface

    SettingsDialogsHost(
        context = context,
        apps = apps,
        prefs = prefs,
        screenSettings = screenSettings,
        currentPage = currentPage,
        isDualScreenActive = isDualScreenActive,
        syncActive = syncActive,
        activeTargetSecondary = activeTargetSecondary,
        installedPacks = installedPacks,
        packVersion = packVersion,
        materialBgColor = materialBgColor,
        showEditCategoriesDialog = showEditCategoriesDialog,
        onDismissEditCategories = { showEditCategoriesDialog = false },
        showHiddenAppsDialog = showHiddenAppsDialog,
        onDismissHiddenApps = { showHiddenAppsDialog = false },
        confirmResetSection = confirmResetSection,
        onDismissResetSection = { confirmResetSection = false },
        showGamepadLegendDialog = showGamepadLegendDialog,
        onDismissGamepadLegend = { showGamepadLegendDialog = false },
        showButtonMappingDialog = showButtonMappingDialog,
        usingGamepad = gamepadDispatcher?.usingGamepad == true,
        onRegisterPopupGamepadHandler = { popupGamepadHandler = it },
        onDismissButtonMapping = { showButtonMappingDialog = false },
        confirmClearMappings = confirmClearMappings,
        onOpenClearMappings = { confirmClearMappings = true },
        onDismissClearMappings = { confirmClearMappings = false },
        confirmResetMappings = confirmResetMappings,
        onOpenResetMappings = { confirmResetMappings = true },
        onDismissResetMappings = { confirmResetMappings = false },
        editingButtonSlot = editingButtonSlot,
        onEditButtonSlot = { editingButtonSlot = it },
        reassignedNotice = reassignedNotice,
        onReassignedNotice = { reassignedNotice = it },
        showSwapComboDialog = showSwapComboDialog,
        onDismissSwapCombo = { showSwapComboDialog = false },
        confirmResetSwapCombo = confirmResetSwapCombo,
        onOpenResetSwapCombo = { confirmResetSwapCombo = true },
        onDismissResetSwapCombo = { confirmResetSwapCombo = false },
        showIconPackDialog = showIconPackDialog,
        onDismissIconPack = { showIconPackDialog = false },
        shortcutPickerTarget = shortcutPickerTarget,
        onDismissShortcutPicker = { shortcutPickerTarget = null },
        pendingSyncEdit = pendingSyncEdit,
        onDismissPendingSyncEdit = { pendingSyncEdit = null },
        applySetting = ::applySetting,
        onUpdateScreenSettings = onUpdateScreenSettings
    )
    if (showExportBackupDialog) {
        var exportFocusRow by remember { mutableStateOf(1) } // 0 = toggle, 1 = footer
        var exportFooterIdx by remember { mutableStateOf(1) } // 0 = cancel, 1 = export
        val dialogColors = MaterialTheme.colorScheme
        DisposableEffect(Unit) {
            popupGamepadHandler = { act ->
                when (act) {
                    GamepadAction.DPAD_UP -> {
                        exportFocusRow = 0
                        true
                    }
                    GamepadAction.DPAD_DOWN -> {
                        exportFocusRow = 1
                        true
                    }
                    GamepadAction.DPAD_LEFT -> {
                        if (exportFocusRow == 0) includeCredentialsInExport = !includeCredentialsInExport
                        else exportFooterIdx = 0
                        true
                    }
                    GamepadAction.DPAD_RIGHT -> {
                        if (exportFocusRow == 0) includeCredentialsInExport = !includeCredentialsInExport
                        else exportFooterIdx = 1
                        true
                    }
                    GamepadAction.ACTIVATE_PRIMARY -> {
                        if (exportFocusRow == 0) {
                            includeCredentialsInExport = !includeCredentialsInExport
                        } else if (exportFooterIdx == 0) {
                            showExportBackupDialog = false
                        } else {
                            showExportBackupDialog = false
                            exportBackupLauncher.launch("pocketlauncher-backup.json")
                        }
                        true
                    }
                    GamepadAction.BACK -> {
                        showExportBackupDialog = false
                        true
                    }
                    else -> true
                }
            }
            onDispose { popupGamepadHandler = null }
        }
        com.pocketlauncher.ui.components.CompactDialog(
            onDismissRequest = { showExportBackupDialog = false },
            inlineOverlay = true,
            title = {
                Text(
                    text = stringResource(R.string.settings_backup_export_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            content = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val toggleFocused = exportFocusRow == 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (toggleFocused) dialogColors.secondaryContainer else dialogColors.surfaceContainerHigh)
                            .then(
                                if (toggleFocused) Modifier.border(1.5.dp, dialogColors.primary, RoundedCornerShape(14.dp))
                                else Modifier
                            )
                            .clickable {
                                exportFocusRow = 0
                                includeCredentialsInExport = !includeCredentialsInExport
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_backup_include_credentials),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (toggleFocused) dialogColors.onSecondaryContainer else dialogColors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = includeCredentialsInExport,
                            onCheckedChange = { includeCredentialsInExport = it }
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (includeCredentialsInExport) {
                            dialogColors.errorContainer.copy(alpha = 0.72f)
                        } else {
                            dialogColors.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (includeCredentialsInExport) dialogColors.onErrorContainer else dialogColors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_backup_credentials_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (includeCredentialsInExport) dialogColors.onErrorContainer else dialogColors.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            footer = {
                val cancelFocused = exportFocusRow == 1 && exportFooterIdx == 0
                val exportFocused = exportFocusRow == 1 && exportFooterIdx == 1
                com.pocketlauncher.ui.components.CompactDialogButton(
                    onClick = { showExportBackupDialog = false },
                    modifier = if (cancelFocused) {
                        Modifier
                            .clip(CircleShape)
                            .background(dialogColors.secondaryContainer)
                            .border(1.5.dp, dialogColors.primary, CircleShape)
                    } else Modifier
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        fontWeight = if (cancelFocused) FontWeight.Bold else FontWeight.Medium
                    )
                }
                com.pocketlauncher.ui.components.CompactDialogButton(
                    onClick = {
                        showExportBackupDialog = false
                        exportBackupLauncher.launch("pocketlauncher-backup.json")
                    },
                    modifier = if (exportFocused) {
                        Modifier
                            .clip(CircleShape)
                            .background(dialogColors.secondaryContainer)
                            .border(1.5.dp, dialogColors.primary, CircleShape)
                    } else Modifier
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_export),
                        fontWeight = if (exportFocused) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        )
    }
    } // end outer Box
}


