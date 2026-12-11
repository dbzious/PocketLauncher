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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import com.pocketlauncher.data.IconPackInfo
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.IconSizePreset
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import kotlin.math.roundToInt

private data class SettingsControlCallbacks(
    val onActivate: (() -> Unit)? = null,
    val onLeft: (() -> Unit)? = null,
    val onRight: (() -> Unit)? = null
)

private class SettingsControlEntry(
    var y: Float = Float.MAX_VALUE,
    var verticalGroup: Any? = null,
    var callbacks: SettingsControlCallbacks = SettingsControlCallbacks()
)

private class SettingsFocusController {
    var focusedKey by mutableStateOf<Any?>(null)
    var interactionTick by mutableIntStateOf(0)
    private val entries = mutableMapOf<Any, SettingsControlEntry>()

    fun canActivate(): Boolean = focusedKey == null || entries[focusedKey]?.callbacks?.onActivate != null
    fun canAdjust(): Boolean = entries[focusedKey]?.callbacks?.let { it.onLeft != null || it.onRight != null } == true

    fun updateCallbacks(key: Any, callbacks: SettingsControlCallbacks, verticalGroup: Any?) {
        val entry = entries.getOrPut(key) { SettingsControlEntry() }
        entry.callbacks = callbacks
        entry.verticalGroup = verticalGroup
    }

    fun updateY(key: Any, y: Float) {
        val entry = entries.getOrPut(key) { SettingsControlEntry() }
        entry.y = y
    }

    fun unregister(key: Any) {
        entries.remove(key)
        if (focusedKey == key) {
            focusedKey = null
        }
    }

    private fun sortedKeys(): List<Any> {
        return entries.entries.sortedBy { it.value.y }.map { it.key }
    }

    fun moveDown() {
        val group = entries[focusedKey]?.verticalGroup
        val keys = sortedKeys().filter { it == focusedKey || group == null || entries[it]?.verticalGroup !== group }
        if (keys.isEmpty()) return
        val idx = keys.indexOf(focusedKey)
        focusedKey = if (idx < 0) keys.first() else keys[(idx + 1).coerceAtMost(keys.lastIndex)]
        interactionTick++
    }

    fun moveUp() {
        val group = entries[focusedKey]?.verticalGroup
        val keys = sortedKeys().filter { it == focusedKey || group == null || entries[it]?.verticalGroup !== group }
        if (keys.isEmpty()) return
        val idx = keys.indexOf(focusedKey)
        focusedKey = if (idx < 0) keys.first() else keys[(idx - 1).coerceAtLeast(0)]
        interactionTick++
    }

    fun focusFirst() {
        val keys = sortedKeys()
        if (keys.isEmpty()) return
        focusedKey = keys.first()
        interactionTick++
    }

    fun focusLast() {
        val keys = sortedKeys()
        if (keys.isEmpty()) return
        focusedKey = keys.last()
        interactionTick++
    }

    fun clear() {
        focusedKey = null
    }

    fun focus(key: Any) {
        if (key in entries) { focusedKey = key; interactionTick++ }
    }

    fun triggerActivate() {
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onActivate?.invoke()
    }

    fun triggerLeft() {
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onLeft?.invoke()
    }

    fun triggerRight() {
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onRight?.invoke()
    }
}

private val LocalSettingsFocus = compositionLocalOf<SettingsFocusController?> { null }

private fun Modifier.settingsFocusable(
    onActivate: (() -> Unit)? = null,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    focusKey: Any? = null,
    verticalGroup: Any? = null
): Modifier = composed {
    val controller = LocalSettingsFocus.current ?: return@composed this
    val key = focusKey ?: remember { Any() }
    val callbacks = SettingsControlCallbacks(onActivate, onLeft, onRight)
    SideEffect {
        controller.updateCallbacks(key, callbacks, verticalGroup)
    }
    DisposableEffect(key) {
        onDispose { controller.unregister(key) }
    }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val isFocused = controller.focusedKey == key
    val density = LocalDensity.current
    val focusSize = remember { arrayOf(androidx.compose.ui.unit.IntSize.Zero) }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            val margin = with(density) { 24.dp.toPx() }
            val size = focusSize[0]
            bringIntoViewRequester.bringIntoView(androidx.compose.ui.geometry.Rect(0f, -margin, size.width.toFloat(), size.height + margin))
        }
    }

    this
        .then(Modifier.onSizeChanged { focusSize[0] = it })
        .onGloballyPositioned { coords ->
            controller.updateY(key, coords.positionInWindow().y)
        }
        .bringIntoViewRequester(bringIntoViewRequester)
        .then(
            if (isFocused) {
                Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        RoundedCornerShape(14.dp)
                    )
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(14.dp)
                    )
            } else {
                Modifier
            }
        )
        .padding(horizontal = 10.dp, vertical = 6.dp)
}

private enum class SettingsPage(@StringRes val titleRes: Int) {
    MAIN(R.string.settings_title),
    HOME(R.string.settings_home_title),
    DRAWER(R.string.settings_drawer_title),
    APPEARANCE(R.string.settings_appearance_title),
    GESTURES(R.string.settings_gestures_title),
    CONTROLLER(R.string.settings_controller_navigation_title),
    SYSTEM(R.string.settings_system_title)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    apps: List<AppInfo>,
    prefs: LauncherPrefs,
    displayState: DisplayState,
    initialEditingSecondary: Boolean,
    initialOpenDrawerSettings: Boolean = false,
    onSyncScreensChange: (Boolean) -> Unit,
    onUpdateScreenSettings: (isSecondary: Boolean, (ScreenSettings) -> ScreenSettings) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onDynamicColorsToggle: (Boolean) -> Unit,
    onSecondaryActionClick: (() -> Unit)?,
    gamepadDispatcher: GamepadDispatcher? = null,
    gamepadHintBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    onPullFractionChange: (Float) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val installedPacks by IconPackManager.installedPacks.collectAsState()
    val packVersion by IconPackManager.packVersion.collectAsState()
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()

    var currentPage by remember(initialOpenDrawerSettings) {
        mutableStateOf(if (initialOpenDrawerSettings) SettingsPage.DRAWER else SettingsPage.MAIN)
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
    val scrollState = rememberScrollState()
    val focusController = remember { SettingsFocusController() }
    val dismissSettings = { focusController.clear(); onBack() }
    var popupGamepadHandler by remember { mutableStateOf<((GamepadAction) -> Boolean)?>(null) }

    LaunchedEffect(currentPage) {
        focusController.clear()
        scrollState.scrollTo(0)
    }

    LaunchedEffect(focusController.focusedKey, focusController.interactionTick) {
        if (focusController.focusedKey != null) {
            delay(3000L)
            focusController.clear()
        }
    }

    val settingsHintFocus = focusController.focusedKey
    val settingsHintTick = focusController.interactionTick
    val settingsDialogOpen = confirmResetSection || shortcutPickerTarget != null || showGamepadLegendDialog || showButtonMappingDialog || editingButtonSlot != null || confirmClearMappings || confirmResetMappings || confirmResetSwapCombo || reassignedNotice != null || showSwapComboDialog || showIconPackDialog || showHiddenAppsDialog || showEditCategoriesDialog || pendingSyncEdit != null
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
                        SettingsPage.MAIN -> dismissSettings()
                        else -> currentPage = SettingsPage.MAIN
                    }
                    true
                }
                GamepadAction.FIRST_PAGE -> {
                    focusController.focusFirst()
                    coroutineScope.launch { scrollState.animateScrollTo(0) }
                    true
                }
                GamepadAction.LAST_PAGE -> {
                    focusController.focusLast()
                    coroutineScope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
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
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    shape = sheetShape
                )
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
                        Text(
                            text = stringResource(if (currentPage == SettingsPage.HOME && prefs.deviceType != com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) R.string.settings_home_single_title else currentPage.titleRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                CompositionLocalProvider(LocalSettingsFocus provides focusController) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(bottom = gamepadHintBottomInset)) {
                val trackHeightPx = with(density) { maxHeight.toPx() }
                val thumbHeightDp = 46.dp
                val thumbHeightPx = with(density) { thumbHeightDp.toPx() }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalFade(scrollState).verticalScroll(scrollState)
                        .padding(start = 16.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            // Prominent Global vs Per-Screen selector (hidden on global System page or in single-screen mode)
            if (currentPage != SettingsPage.SYSTEM && isDualScreenActive) {
                ScopeSelectorCard(
                    syncScreens = prefs.syncScreens,
                    editingSecondary = editingSecondary,
                    onSyncChange = onSyncScreensChange,
                    onSelectScreen = { editingSecondary = it }
                )
            }

            when (currentPage) {
                SettingsPage.MAIN -> {
                    SettingsCategoryRow(
                        icon = Icons.Rounded.Home,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = stringResource(if (prefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) R.string.settings_home_title else R.string.settings_home_single_title),
                        subtitle = stringResource(
                            R.string.settings_home_subtitle,
                            screenSettings.gridColumns,
                            screenSettings.gridRows,
                            IconSizePreset.fromStep(screenSettings.iconSizeStep).label
                        ),
                        onClick = { currentPage = SettingsPage.HOME }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Rounded.Apps,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = stringResource(R.string.settings_drawer_title),
                        subtitle = stringResource(R.string.settings_drawer_subtitle, screenSettings.drawerColumns),
                        onClick = { currentPage = SettingsPage.DRAWER }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Rounded.Palette,
                        iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        title = stringResource(R.string.settings_appearance_title),
                        subtitle = stringResource(R.string.settings_appearance_subtitle, selectedPackLabel),
                        onClick = { currentPage = SettingsPage.APPEARANCE }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Rounded.Tune,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = stringResource(R.string.settings_gestures_title),
                        subtitle = stringResource(R.string.settings_gestures_subtitle),
                        onClick = { currentPage = SettingsPage.GESTURES }
                    )
                    if (prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE) SettingsCategoryRow(
                        icon = Icons.Rounded.TabletAndroid,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = stringResource(R.string.settings_controller_navigation_title),
                        subtitle = stringResource(R.string.settings_controller_navigation_subtitle),
                        onClick = { currentPage = SettingsPage.CONTROLLER }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Rounded.TabletAndroid,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        title = stringResource(R.string.settings_system_title),
                        subtitle = stringResource(
                            if (isDualScreenActive) {
                                R.string.settings_system_subtitle_connected
                            } else {
                                R.string.settings_system_subtitle_default
                            }
                        ),
                        onClick = { currentPage = SettingsPage.SYSTEM }
                    )
                }

                SettingsPage.GESTURES -> {
                    if (isDualScreenActive) SettingsCard {
                        Text(stringResource(R.string.settings_section_icon_gestures), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        if (isDualScreenActive) {
                            val iconDiff = syncActive && prefs.primary.iconSwipeGesturesEnabled != prefs.secondary.iconSwipeGesturesEnabled
                            DifferingSettingWrapper(isDiffering = iconDiff) {
                                SwitchRow(
                                    title = stringResource(R.string.settings_icon_swipe_gestures),
                                    subtitle = stringResource(R.string.settings_icon_swipe_gestures_sub),
                                    checked = screenSettings.iconSwipeGesturesEnabled,
                                    onCheckedChange = { enabled -> applySetting(isDiffering = iconDiff) { it.copy(iconSwipeGesturesEnabled = enabled) } }
                                )
                            }
                            SectionDivider()
                            val pairDiff = syncActive && prefs.primary.pairSwipeGesturesEnabled != prefs.secondary.pairSwipeGesturesEnabled
                            DifferingSettingWrapper(isDiffering = pairDiff) {
                                SwitchRow(
                                    title = stringResource(R.string.settings_pair_swipe_gestures),
                                    subtitle = stringResource(R.string.settings_pair_swipe_gestures_sub),
                                    checked = screenSettings.pairSwipeGesturesEnabled,
                                    onCheckedChange = { enabled -> applySetting(isDiffering = pairDiff) { it.copy(pairSwipeGesturesEnabled = enabled) } }
                                )
                            }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_section_screen_gestures), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        listOf(false, true).forEach { twoFingers ->
                            if (twoFingers) SectionDivider()
                            val selected = if (twoFingers) screenSettings.swipeDownTwoFingers else screenSettings.swipeDownOneFinger
                            val actionDiff = syncActive && if (twoFingers) prefs.primary.swipeDownTwoFingers != prefs.secondary.swipeDownTwoFingers else prefs.primary.swipeDownOneFinger != prefs.secondary.swipeDownOneFinger
                            var expanded by remember { mutableStateOf(false) }
                            DifferingSettingWrapper(isDiffering = actionDiff) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { expanded = true }.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(if (twoFingers) R.string.gesture_two_fingers else R.string.gesture_one_finger), modifier = Modifier.weight(1f))
                                Box {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(stringResource(selected.labelRes), color = MaterialTheme.colorScheme.primary)
                                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                    }
                                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                        com.pocketlauncher.data.SwipeDownAction.entries.forEach { action ->
                                            DropdownMenuItem(text = { Text(stringResource(action.labelRes)) }, onClick = {
                                                applySetting(isDiffering = actionDiff) { current ->
                                                    if (twoFingers) current.copy(swipeDownTwoFingers = action) else current.copy(swipeDownOneFinger = action)
                                                }
                                                expanded = false
                                            })
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }

                SettingsPage.HOME -> {
                    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
                    val primarySize = displaySizeDp(context, displayState.primaryDisplayId, configuration.screenWidthDp, configuration.screenHeightDp)
                    val primaryLimits = gridSizeLimits(primarySize.first, primarySize.second, prefs.primary)
                    val secondarySize = displayState.secondaryDisplayId?.let { displaySizeDp(context, it, configuration.screenWidthDp, configuration.screenHeightDp) }
                    val secondaryLimits = secondarySize?.let { gridSizeLimits(it.first, it.second, prefs.secondary) }
                    val activeLimits = when {
                        syncActive && secondaryLimits != null -> minOf(primaryLimits.first, secondaryLimits.first) to minOf(primaryLimits.second, secondaryLimits.second)
                        activeTargetSecondary && secondaryLimits != null -> secondaryLimits
                        else -> primaryLimits
                    }
                    val maxGridColumns = activeLimits.first
                    val maxGridRows = activeLimits.second
                    val colsDiff = syncActive && prefs.primary.gridColumns != prefs.secondary.gridColumns
                    val rowsDiff = syncActive && prefs.primary.gridRows != prefs.secondary.gridRows
                    val iconSizeDiff = syncActive && prefs.primary.iconSizeStep != prefs.secondary.iconSizeStep
                    val labelsDiff = syncActive && prefs.primary.showIconLabels != prefs.secondary.showIconLabels
                    val lockLayoutDiff = syncActive && prefs.primary.lockLayout != prefs.secondary.lockLayout
                    val dockEnabledDiff = syncActive && prefs.primary.dockEnabled != prefs.secondary.dockEnabled
                    val dockPosDiff = syncActive && prefs.primary.dockPosition != prefs.secondary.dockPosition
                    val dockCountDiff = syncActive && prefs.primary.dockIconCount != prefs.secondary.dockIconCount
                    val dockSizeDiff = syncActive && prefs.primary.dockIconSizeDp != prefs.secondary.dockIconSizeDp
                    val dockAlphaDiff = syncActive && prefs.primary.dockBackgroundAlpha != prefs.secondary.dockBackgroundAlpha

                    SettingsCard {
                        Text(stringResource(R.string.settings_section_grid), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = colsDiff) {
                            StepperRow(
                                label = stringResource(R.string.settings_columns),
                                value = screenSettings.gridColumns,
                                min = 3,
                                max = maxGridColumns,
                                onValueChange = { cols ->
                                    applySetting(isDiffering = colsDiff, affectsLayout = true) {
                                        it.copy(gridColumns = cols)
                                    }
                                }
                            )
                        }
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = rowsDiff) {
                            StepperRow(
                                label = stringResource(R.string.settings_rows),
                                value = screenSettings.gridRows,
                                min = 3,
                                max = maxGridRows,
                                onValueChange = { rows ->
                                    applySetting(isDiffering = rowsDiff, affectsLayout = true) {
                                        it.copy(gridRows = rows)
                                    }
                                }
                            )
                        }
                    }

                    SettingsCard {
                        Text(stringResource(R.string.settings_section_icons), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = iconSizeDiff) {
                            IconSizeSliderRow(
                                selectedStep = screenSettings.iconSizeStep,
                                onStepChange = { step ->
                                    applySetting(isDiffering = iconSizeDiff) {
                                        it.copy(iconSizeStep = step)
                                    }
                                }
                            )
                        }
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = labelsDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_show_labels),
                                subtitle = stringResource(R.string.settings_show_labels_sub),
                                checked = screenSettings.showIconLabels,
                                onCheckedChange = { show ->
                                    applySetting(isDiffering = labelsDiff) {
                                        it.copy(showIconLabels = show)
                                    }
                                }
                            )
                        }
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = lockLayoutDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_lock_layout),
                                subtitle = stringResource(R.string.settings_lock_layout_sub),
                                checked = screenSettings.lockLayout,
                                onCheckedChange = { locked ->
                                    applySetting(isDiffering = lockLayoutDiff) {
                                        it.copy(lockLayout = locked)
                                    }
                                }
                            )
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_section_dock), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = dockEnabledDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_show_dock),
                                subtitle = stringResource(R.string.settings_show_dock_sub),
                                checked = screenSettings.dockEnabled,
                                onCheckedChange = { enabled ->
                                    applySetting(isDiffering = dockEnabledDiff) {
                                        it.copy(dockEnabled = enabled)
                                    }
                                }
                            )
                        }

                        AnimatedVisibility(visible = screenSettings.dockEnabled) {
                          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionDivider()
                            val dockStyleDiff = syncActive && prefs.primary.dockStyle != prefs.secondary.dockStyle
                            DifferingSettingWrapper(isDiffering = dockStyleDiff) {
                                Column(modifier = Modifier.fillMaxWidth().settingsFocusable(
                                    onLeft = { applySetting(isDiffering = dockStyleDiff) { it.copy(dockStyle = com.pocketlauncher.data.DockStyle.CONSOLE) } },
                                    onRight = { applySetting(isDiffering = dockStyleDiff) { it.copy(dockStyle = com.pocketlauncher.data.DockStyle.PHONE) } }
                                ), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.settings_dock_style), style = MaterialTheme.typography.bodyLarge)
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        com.pocketlauncher.data.DockStyle.entries.forEachIndexed { index, style ->
                                            SegmentedButton(selected = screenSettings.dockStyle == style, onClick = {
                                                applySetting(isDiffering = dockStyleDiff) { it.copy(dockStyle = style) }
                                            }, shape = SegmentedButtonDefaults.itemShape(index, com.pocketlauncher.data.DockStyle.entries.size)) {
                                                Text(stringResource(style.labelRes))
                                            }
                                        }
                                    }
                                }
                            }
                            AnimatedVisibility(visible = screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.CONSOLE) {
                            Column {
                            SectionDivider()
                            DifferingSettingWrapper(isDiffering = dockPosDiff) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(
                                            onLeft = {
                                                val entries = DockPosition.entries
                                                val prev = entries[(entries.indexOf(screenSettings.dockPosition) - 1).coerceAtLeast(0)]
                                                applySetting(isDiffering = dockPosDiff) { it.copy(dockPosition = prev) }
                                            },
                                            onRight = {
                                                val entries = DockPosition.entries
                                                val next = entries[(entries.indexOf(screenSettings.dockPosition) + 1).coerceAtMost(entries.lastIndex)]
                                                applySetting(isDiffering = dockPosDiff) { it.copy(dockPosition = next) }
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_dock_position),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        DockPosition.entries.forEachIndexed { idx, pos ->
                                            SegmentedButton(
                                                selected = screenSettings.dockPosition == pos,
                                                onClick = {
                                                    applySetting(isDiffering = dockPosDiff) {
                                                        it.copy(dockPosition = pos)
                                                    }
                                                },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = idx,
                                                    count = DockPosition.entries.size
                                                )
                                            ) {
                                                Text(stringResource(pos.shortLabelRes))
                                            }
                                        }
                                    }
                                }
                            }
                            }
                            }
                            SectionDivider()
                            DifferingSettingWrapper(isDiffering = dockCountDiff) {
                                StepperRow(
                                    label = stringResource(R.string.settings_dock_icons),
                                    value = screenSettings.dockIconCount,
                                    min = 3,
                                    max = 7,
                                    onValueChange = { count ->
                                        applySetting(isDiffering = dockCountDiff) {
                                            it.copy(dockIconCount = count)
                                        }
                                    }
                                )
                            }
                            SectionDivider()
                            DifferingSettingWrapper(isDiffering = dockAlphaDiff) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(
                                            onLeft = {
                                                applySetting(isDiffering = dockAlphaDiff) {
                                                    it.copy(dockBackgroundAlpha = 1f - nextPercentage(1f - it.dockBackgroundAlpha, increase = false))
                                                }
                                            },
                                            onRight = {
                                                applySetting(isDiffering = dockAlphaDiff) {
                                                    it.copy(dockBackgroundAlpha = 1f - nextPercentage(1f - it.dockBackgroundAlpha, increase = true))
                                                }
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_dock_alpha),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${((1f - screenSettings.dockBackgroundAlpha) * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = 1f - screenSettings.dockBackgroundAlpha,
                                        onValueChange = { alphaVal ->
                                            applySetting(isDiffering = dockAlphaDiff) {
                                                it.copy(dockBackgroundAlpha = 1f - snapPercentage(alphaVal))
                                            }
                                        },
                                        valueRange = 0f..1f,
                                        steps = 19
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_dock_opaque),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_dock_invisible),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            AnimatedVisibility(visible = screenSettings.dockStyle == com.pocketlauncher.data.DockStyle.PHONE) {
                              Column {
                                SectionDivider()
                                val sameDiff = syncActive && prefs.primary.dockIconSizeMatchesHome != prefs.secondary.dockIconSizeMatchesHome
                                DifferingSettingWrapper(isDiffering = sameDiff) {
                                    SwitchRow(title = stringResource(R.string.settings_icon_same_home), subtitle = stringResource(R.string.settings_icon_same_home_sub), checked = screenSettings.dockIconSizeMatchesHome, onCheckedChange = { enabled ->
                                        applySetting(isDiffering = sameDiff) { it.copy(dockIconSizeMatchesHome = enabled) }
                                    })
                                }
                              }
                            }
                            AnimatedVisibility(visible = screenSettings.dockStyle != com.pocketlauncher.data.DockStyle.PHONE || !screenSettings.dockIconSizeMatchesHome) {
                                Column {
                                    SectionDivider()
                                    DifferingSettingWrapper(isDiffering = dockSizeDiff) {
                                        val step = IconSizePreset.entries.indices.minByOrNull { kotlin.math.abs(IconSizePreset.entries[it].dp - screenSettings.dockIconSizeDp) } ?: 0
                                        IconSizeSliderRow(selectedStep = step, onStepChange = { selected ->
                                            applySetting(isDiffering = dockSizeDiff, affectsLayout = true) { it.copy(dockIconSizeDp = IconSizePreset.fromStep(selected).dp) }
                                        })
                                    }
                                }
                            }
                          }
                        }

                    }
                }

                SettingsPage.DRAWER -> {
                    val drawerColsDiff = syncActive && prefs.primary.drawerColumns != prefs.secondary.drawerColumns
                    val catsDiff = syncActive && prefs.primary.showCategories != prefs.secondary.showCategories
                    val catPosDiff = syncActive && prefs.primary.categoryBarPosition != prefs.secondary.categoryBarPosition
                    val hiddenCatsDiff = syncActive && (
                        prefs.primary.hiddenCategories != prefs.secondary.hiddenCategories ||
                            prefs.primary.categoryOrder != prefs.secondary.categoryOrder
                        )
                    val sysAppsDiff = syncActive && prefs.primary.showSystemApps != prefs.secondary.showSystemApps

                    SettingsCard {
                        Text(stringResource(R.string.settings_section_drawer_layout), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = drawerColsDiff) {
                            StepperRow(
                                label = stringResource(R.string.settings_drawer_columns),
                                value = screenSettings.drawerColumns,
                                min = 3,
                                max = 8,
                                onValueChange = { cols ->
                                    applySetting(isDiffering = drawerColsDiff) {
                                        it.copy(drawerColumns = cols)
                                    }
                                }
                            )
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_icon_size), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val sameDiff = syncActive && prefs.primary.drawerIconSizeMatchesHome != prefs.secondary.drawerIconSizeMatchesHome
                        val sizeDiff = syncActive && prefs.primary.drawerIconSizeStep != prefs.secondary.drawerIconSizeStep
                        DifferingSettingWrapper(isDiffering = sameDiff) {
                            SwitchRow(title = stringResource(R.string.settings_icon_same_home), subtitle = stringResource(R.string.settings_icon_same_home_sub), checked = screenSettings.drawerIconSizeMatchesHome, onCheckedChange = { enabled ->
                                applySetting(isDiffering = sameDiff) { it.copy(drawerIconSizeMatchesHome = enabled) }
                            })
                        }
                        AnimatedVisibility(visible = !screenSettings.drawerIconSizeMatchesHome) {
                            Column {
                                SectionDivider()
                                DifferingSettingWrapper(isDiffering = sizeDiff) {
                                    IconSizeSliderRow(selectedStep = screenSettings.drawerIconSizeStep, onStepChange = { step ->
                                        applySetting(isDiffering = sizeDiff) { it.copy(drawerIconSizeStep = step) }
                                    })
                                }
                            }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_search_position), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val searchDiff = syncActive && prefs.primary.drawerSearchAtBottom != prefs.secondary.drawerSearchAtBottom
                        DifferingSettingWrapper(isDiffering = searchDiff) {
                            Column(modifier = Modifier.fillMaxWidth().settingsFocusable(
                                onLeft = { applySetting(isDiffering = searchDiff) { it.copy(drawerSearchAtBottom = false) } },
                                onRight = { applySetting(isDiffering = searchDiff) { it.copy(drawerSearchAtBottom = true) } }
                            )) {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    listOf(false, true).forEachIndexed { index, bottom ->
                                        SegmentedButton(selected = screenSettings.drawerSearchAtBottom == bottom, onClick = {
                                            applySetting(isDiffering = searchDiff) { it.copy(drawerSearchAtBottom = bottom) }
                                        }, shape = SegmentedButtonDefaults.itemShape(index, 2)) {
                                            Text(stringResource(if (bottom) R.string.pos_bottom else R.string.pos_top))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_section_categories), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = catsDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_show_categories),
                                subtitle = stringResource(R.string.settings_show_categories_sub),
                                checked = screenSettings.showCategories,
                                onCheckedChange = { show ->
                                    applySetting(isDiffering = catsDiff) {
                                        it.copy(showCategories = show)
                                    }
                                }
                            )
                        }
                        AnimatedVisibility(visible = screenSettings.showCategories) {
                          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp > androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp) {
                            SectionDivider()
                            DifferingSettingWrapper(isDiffering = catPosDiff) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(
                                            onLeft = {
                                                val entries = CategoryBarPosition.entries
                                                val prev = entries[(entries.indexOf(screenSettings.categoryBarPosition) - 1).coerceAtLeast(0)]
                                                applySetting(isDiffering = catPosDiff) { it.copy(categoryBarPosition = prev) }
                                            },
                                            onRight = {
                                                val entries = CategoryBarPosition.entries
                                                val next = entries[(entries.indexOf(screenSettings.categoryBarPosition) + 1).coerceAtMost(entries.lastIndex)]
                                                applySetting(isDiffering = catPosDiff) { it.copy(categoryBarPosition = next) }
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_category_bar_pos),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                        CategoryBarPosition.entries.forEachIndexed { idx, pos ->
                                            SegmentedButton(
                                                selected = screenSettings.categoryBarPosition == pos,
                                                onClick = {
                                                    applySetting(isDiffering = catPosDiff) {
                                                        it.copy(categoryBarPosition = pos)
                                                    }
                                                },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = idx,
                                                    count = CategoryBarPosition.entries.size
                                                )
                                            ) {
                                                Text(stringResource(pos.labelRes))
                                            }
                                        }
                                    }
                                }
                            }
                            }
                            SectionDivider()
                            DifferingSettingWrapper(isDiffering = hiddenCatsDiff) {
                                OutlinedButton(
                                    onClick = { showEditCategoriesDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(onActivate = { showEditCategoriesDialog = true })
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.settings_edit_categories))
                                }
                            }
                          }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_section_visibility), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = sysAppsDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_show_system_apps),
                                subtitle = stringResource(R.string.settings_show_system_apps_sub),
                                checked = screenSettings.showSystemApps,
                                onCheckedChange = { show ->
                                    applySetting(isDiffering = sysAppsDiff) {
                                        it.copy(showSystemApps = show)
                                    }
                                }
                            )
                        }
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = syncActive && prefs.primary.hiddenPackages != prefs.secondary.hiddenPackages) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsFocusable(onActivate = { showHiddenAppsDialog = true })
                                .clickable { showHiddenAppsDialog = true }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_hidden_apps_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_hidden_apps_count, screenSettings.hiddenPackages.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        }
                    }
                }

                SettingsPage.APPEARANCE -> {
                    val packDiff = syncActive && prefs.primary.iconPackPackage != prefs.secondary.iconPackPackage
                    val shapeDiff = syncActive && prefs.primary.folderShape != prefs.secondary.folderShape

                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_icons), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        DifferingSettingWrapper(isDiffering = packDiff) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { showIconPackDialog = true })
                                    .clickable { showIconPackDialog = true }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                installedPacks.firstOrNull { it.packageName == screenSettings.iconPackPackage }?.icon?.let { packIcon ->
                                    Image(bitmap = packIcon, contentDescription = null, modifier = Modifier.size(40.dp).clip(CircleShape))
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_icon_pack),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = selectedPackLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SectionDivider()
                        val tintDiff = syncActive && prefs.primary.tintAdaptiveIcons != prefs.secondary.tintAdaptiveIcons
                        DifferingSettingWrapper(isDiffering = tintDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_tint_adaptive_icons),
                                subtitle = stringResource(R.string.settings_tint_adaptive_icons_sub),
                                checked = screenSettings.tintAdaptiveIcons,
                                onCheckedChange = { enabled ->
                                    applySetting(isDiffering = tintDiff) { it.copy(tintAdaptiveIcons = enabled) }
                                }
                            )
                        }
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = shapeDiff) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(
                                        onLeft = {
                                            val entries = FolderShape.entries
                                            val prev = entries[(entries.indexOf(screenSettings.folderShape) - 1).coerceAtLeast(0)]
                                            applySetting(isDiffering = shapeDiff) { it.copy(folderShape = prev) }
                                        },
                                        onRight = {
                                            val entries = FolderShape.entries
                                            val next = entries[(entries.indexOf(screenSettings.folderShape) + 1).coerceAtMost(entries.lastIndex)]
                                            applySetting(isDiffering = shapeDiff) { it.copy(folderShape = next) }
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_folder_shape),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FolderShape.entries.forEach { shape ->
                                        val selected = screenSettings.folderShape == shape
                                        val previewShape = when (shape) {
                                            FolderShape.CIRCLE -> CircleShape
                                            FolderShape.SQUIRCLE -> RoundedCornerShape(36)
                                            FolderShape.PIXEL -> RoundedCornerShape(26)
                                            FolderShape.ROUNDED -> RoundedCornerShape(14)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(64.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(
                                                            2.dp,
                                                            MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(16.dp)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable {
                                                    applySetting(isDiffering = shapeDiff) {
                                                        it.copy(folderShape = shape)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(previewShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            repeat(2) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    repeat(2) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(9.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (selected) MaterialTheme.colorScheme.primary
                                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_panels), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val transparencyDiff = syncActive && prefs.primary.drawerTransparency != prefs.secondary.drawerTransparency
                        DifferingSettingWrapper(isDiffering = transparencyDiff) {
                            Column(modifier = Modifier.fillMaxWidth().settingsFocusable(
                                onLeft = { applySetting(isDiffering = transparencyDiff) { it.copy(drawerTransparency = nextPercentage(it.drawerTransparency, increase = false)) } },
                                onRight = { applySetting(isDiffering = transparencyDiff) { it.copy(drawerTransparency = nextPercentage(it.drawerTransparency, increase = true)) } }
                            )) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.settings_drawer_transparency), style = MaterialTheme.typography.bodyLarge)
                                    Text("${(screenSettings.drawerTransparency * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = screenSettings.drawerTransparency, onValueChange = { value ->
                                    applySetting(isDiffering = transparencyDiff) { it.copy(drawerTransparency = snapPercentage(value)) }
                                }, valueRange = 0f..1f, steps = 19)
                            }
                        }
                        SectionDivider()
                        val blurDiff = syncActive && prefs.primary.maxBlurRadius != prefs.secondary.maxBlurRadius
                        DifferingSettingWrapper(isDiffering = blurDiff) {
                            Column(modifier = Modifier.fillMaxWidth().settingsFocusable(
                                onLeft = { applySetting(isDiffering = blurDiff) { it.copy(maxBlurRadius = nextPercentage(screenSettings.maxBlurRadius / 150f, increase = false) * 150f) } },
                                onRight = { applySetting(isDiffering = blurDiff) { it.copy(maxBlurRadius = nextPercentage(screenSettings.maxBlurRadius / 150f, increase = true) * 150f) } }
                            )) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.settings_max_blur), style = MaterialTheme.typography.bodyLarge)
                                    Text("${(screenSettings.maxBlurRadius / 150f * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(value = screenSettings.maxBlurRadius, onValueChange = { value ->
                                    applySetting(isDiffering = blurDiff) {
                                        it.copy(maxBlurRadius = snapPercentage(value / 150f) * 150f)
                                    }
                                }, valueRange = 0f..150f, steps = 19)
                            }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_wallpaper), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val dimDiff = syncActive && prefs.primary.wallpaperDim != prefs.secondary.wallpaperDim
                        DifferingSettingWrapper(isDiffering = dimDiff) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(
                                        onLeft = {
                                            applySetting(isDiffering = dimDiff) {
                                                it.copy(wallpaperDim = nextPercentage(it.wallpaperDim, increase = false).coerceAtMost(0.7f))
                                            }
                                        },
                                        onRight = {
                                            applySetting(isDiffering = dimDiff) {
                                                it.copy(wallpaperDim = nextPercentage(it.wallpaperDim, increase = true).coerceAtMost(0.7f))
                                            }
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_wallpaper_dim),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(screenSettings.wallpaperDim * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = screenSettings.wallpaperDim,
                                    onValueChange = { dimVal ->
                                        applySetting(isDiffering = dimDiff) {
                                            it.copy(wallpaperDim = snapPercentage(dimVal).coerceAtMost(0.7f))
                                        }
                                    },
                                    valueRange = 0f..0.7f,
                                    steps = 13
                                )
                            }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_colors), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val dynamicDiff = syncActive && prefs.primary.useDynamicColors != prefs.secondary.useDynamicColors
                        val colorDiff = syncActive && (prefs.primary.useDynamicColors != prefs.secondary.useDynamicColors || prefs.primary.themeColor != prefs.secondary.themeColor || prefs.primary.customThemeColor != prefs.secondary.customThemeColor)
                        DifferingSettingWrapper(isDiffering = dynamicDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_dynamic_colors),
                                subtitle = stringResource(R.string.settings_dynamic_colors_sub),
                                checked = screenSettings.useDynamicColors,
                                onCheckedChange = { value -> applySetting(isDiffering = dynamicDiff) { it.copy(useDynamicColors = value) } }
                            )
                        }
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = colorDiff) {
                            Column {
                                Text(stringResource(R.string.settings_theme_color), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.alpha(if (screenSettings.useDynamicColors) 0.45f else 1f))
                                val chooseColor: (Int) -> Unit = { color -> applySetting(isDiffering = colorDiff) { it.copy(useDynamicColors = false, themeColor = color.coerceIn(0, 12)) } }
                                com.pocketlauncher.ui.components.ThemeColorChoices(
                                    modifier = if (screenSettings.useDynamicColors) Modifier else Modifier.settingsFocusable(
                                        onLeft = { chooseColor(com.pocketlauncher.ui.theme.themeColorDisplayOrder[(com.pocketlauncher.ui.theme.themeColorDisplayOrder.indexOf(screenSettings.themeColor) - 1).coerceAtLeast(0)]) },
                                        onRight = { chooseColor(com.pocketlauncher.ui.theme.themeColorDisplayOrder[(com.pocketlauncher.ui.theme.themeColorDisplayOrder.indexOf(screenSettings.themeColor) + 1).coerceIn(0, com.pocketlauncher.ui.theme.themeColorDisplayOrder.lastIndex)]) },
                                        onActivate = { if (screenSettings.themeColor == 12) showCustomColor = true }
                                    ),
                                    selected = screenSettings.themeColor,
                                    customColor = screenSettings.customThemeColor,
                                    enabled = !screenSettings.useDynamicColors,
                                    onSelect = chooseColor,
                                    onCustom = { showCustomColor = true }
                                )
                            }
                        }
                        if (showCustomColor) {
                            com.pocketlauncher.ui.components.CustomThemeColorDialog(
                                initialColor = screenSettings.customThemeColor,
                                onDismiss = { showCustomColor = false },
                                onApply = { color -> applySetting(isDiffering = colorDiff) { it.copy(useDynamicColors = false, themeColor = 12, customThemeColor = color or (0xFF shl 24)) }; showCustomColor = false }
                            )
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_feedback), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        SwitchRow(
                            title = stringResource(R.string.settings_haptic),
                            subtitle = stringResource(R.string.settings_haptic_sub),
                            checked = prefs.hapticEnabled,
                            onCheckedChange = onHapticToggle
                        )
                    }
                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_status), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val statusBarDiff = syncActive && prefs.primary.statusBarMode != prefs.secondary.statusBarMode
                        var statusBarMenuExpanded by remember { mutableStateOf(false) }
                        DifferingSettingWrapper(isDiffering = statusBarDiff) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { statusBarMenuExpanded = true })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { statusBarMenuExpanded = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_status_bar_mode),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = stringResource(screenSettings.statusBarMode.labelRes),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = statusBarMenuExpanded,
                                        onDismissRequest = { statusBarMenuExpanded = false }
                                    ) {
                                        com.pocketlauncher.data.StatusBarMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(mode.labelRes),
                                                        fontWeight = if (mode == screenSettings.statusBarMode) {
                                                            FontWeight.SemiBold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                },
                                                trailingIcon = if (mode == screenSettings.statusBarMode) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else null,
                                                onClick = {
                                                    statusBarMenuExpanded = false
                                                    applySetting(isDiffering = statusBarDiff) {
                                                        it.copy(statusBarMode = mode)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.appearance_section_sound), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        SwitchRow(
                            title = stringResource(R.string.settings_ui_sounds),
                            subtitle = stringResource(R.string.settings_ui_sounds_sub),
                            checked = prefs.uiSoundsEnabled,
                            onCheckedChange = {
                                com.pocketlauncher.data.LauncherSettings.setUiSoundsEnabled(context, it)
                            }
                        )
                    }
                }

                SettingsPage.CONTROLLER -> {
                    if (prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE) SettingsCard {
                        Text(stringResource(R.string.settings_section_controller), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        SwitchRow(
                            title = stringResource(R.string.settings_gamepad_nav),
                            subtitle = stringResource(R.string.settings_gamepad_nav_sub),
                            checked = prefs.gamepadNavigationEnabled,
                            onCheckedChange = {
                                com.pocketlauncher.data.LauncherSettings.setGamepadNavigationEnabled(context, it)
                            },
                            trailingAction = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(stringResource(R.string.settings_controller_info_start), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                }
                                IconButton(onClick = { showGamepadLegendDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = stringResource(R.string.settings_gamepad_legend_title),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                }
                            }
                        )

                        AnimatedVisibility(visible = prefs.gamepadNavigationEnabled) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val hintsDiffer = syncActive && prefs.primary.contextualGamepadHintsEnabled != prefs.secondary.contextualGamepadHintsEnabled
                                DifferingSettingWrapper(isDiffering = hintsDiffer) {
                                    SwitchRow(
                                        title = stringResource(R.string.settings_gamepad_hints),
                                        subtitle = stringResource(R.string.settings_gamepad_hints_sub),
                                        checked = screenSettings.contextualGamepadHintsEnabled,
                                        onCheckedChange = { show -> applySetting(isDiffering = hintsDiffer) { it.copy(contextualGamepadHintsEnabled = show) } }
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(onActivate = { showButtonMappingDialog = true })
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showButtonMappingDialog = true }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.settings_gamepad_mapping),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_gamepad_mapping_sub),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (isDualScreenActive) SwitchRow(
                                    title = stringResource(R.string.tour_swap_toggle),
                                    subtitle = stringResource(R.string.tour_swap_toggle_sub),
                                    checked = prefs.screenSwapEnabled,
                                    onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setScreenSwapEnabled(context, it) }
                                )
                                val swapComboSummary = if (prefs.swapComboFirst != null &&
                                    prefs.swapComboSecond != null &&
                                    prefs.swapComboFirst != prefs.swapComboSecond
                                ) {
                                    stringResource(
                                        R.string.settings_swap_combo_hold_fmt,
                                        stringResource(prefs.swapComboFirst.labelRes),
                                        stringResource(prefs.swapComboSecond.labelRes)
                                    )
                                } else {
                                    stringResource(R.string.settings_swap_combo_disabled)
                                }
                                AnimatedVisibility(visible = isDualScreenActive && prefs.screenSwapEnabled) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(onActivate = { showSwapComboDialog = true })
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showSwapComboDialog = true }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.settings_swap_combo),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = swapComboSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                }
                            }
                        }

                        val noneLabel = stringResource(R.string.settings_shortcut_none)
                        val topScreenLabel = stringResource(R.string.settings_top_screen)
                        val bottomScreenLabel = stringResource(R.string.settings_bottom_screen)
                        val r3Label = remember(prefs.r3ShortcutComponent, apps, noneLabel) {
                            prefs.r3ShortcutComponent?.let { key ->
                                apps.firstOrNull { it.componentKey == key }?.label
                            } ?: noneLabel
                        }
                        val l3Label = remember(prefs.l3ShortcutComponent, apps, noneLabel) {
                            prefs.l3ShortcutComponent?.let { key ->
                                apps.firstOrNull { it.componentKey == key }?.label
                            } ?: noneLabel
                        }

                        SectionDivider()

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { shortcutPickerTarget = "R3" })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { shortcutPickerTarget = "R3" }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_r3_shortcut),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isDualScreenActive && prefs.r3ShortcutComponent != null) {
                                            stringResource(
                                                R.string.settings_shortcut_screen_sub,
                                                if (prefs.r3ShortcutSecondary) bottomScreenLabel else topScreenLabel,
                                                r3Label
                                            )
                                        } else {
                                            r3Label
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isDualScreenActive && prefs.r3ShortcutComponent != null) {
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(
                                            onLeft = {
                                                com.pocketlauncher.data.LauncherSettings
                                                    .setR3ShortcutSecondary(context, false)
                                            },
                                            onRight = {
                                                com.pocketlauncher.data.LauncherSettings
                                                    .setR3ShortcutSecondary(context, true)
                                            }
                                        )
                                ) {
                                    SegmentedButton(
                                        selected = !prefs.r3ShortcutSecondary,
                                        onClick = {
                                            com.pocketlauncher.data.LauncherSettings
                                                .setR3ShortcutSecondary(context, false)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                                    ) {
                                        Text(topScreenLabel, maxLines = 1, softWrap = false)
                                    }
                                    SegmentedButton(
                                        selected = prefs.r3ShortcutSecondary,
                                        onClick = {
                                            com.pocketlauncher.data.LauncherSettings
                                                .setR3ShortcutSecondary(context, true)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                                    ) {
                                        Text(bottomScreenLabel, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }

                        SectionDivider()

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { shortcutPickerTarget = "L3" })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { shortcutPickerTarget = "L3" }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_l3_shortcut),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isDualScreenActive && prefs.l3ShortcutComponent != null) {
                                            stringResource(
                                                R.string.settings_shortcut_screen_sub,
                                                if (prefs.l3ShortcutSecondary) bottomScreenLabel else topScreenLabel,
                                                l3Label
                                            )
                                        } else {
                                            l3Label
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isDualScreenActive && prefs.l3ShortcutComponent != null) {
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(
                                            onLeft = {
                                                com.pocketlauncher.data.LauncherSettings
                                                    .setL3ShortcutSecondary(context, false)
                                            },
                                            onRight = {
                                                com.pocketlauncher.data.LauncherSettings
                                                    .setL3ShortcutSecondary(context, true)
                                            }
                                        )
                                ) {
                                    SegmentedButton(
                                        selected = !prefs.l3ShortcutSecondary,
                                        onClick = {
                                            com.pocketlauncher.data.LauncherSettings
                                                .setL3ShortcutSecondary(context, false)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                                    ) {
                                        Text(topScreenLabel, maxLines = 1, softWrap = false)
                                    }
                                    SegmentedButton(
                                        selected = prefs.l3ShortcutSecondary,
                                        onClick = {
                                            com.pocketlauncher.data.LauncherSettings
                                                .setL3ShortcutSecondary(context, true)
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                                    ) {
                                        Text(bottomScreenLabel, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }

                    }
                }

                SettingsPage.SYSTEM -> {
                    var isCheckingUpdates by remember { mutableStateOf(false) }
                    if (prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE) SettingsCard {
                        val openTour = {
                            val target = com.pocketlauncher.display.LauncherPresence.primaryActivityClass() ?: com.pocketlauncher.MainActivity::class.java
                            val intent = Intent(context, target).apply {
                                action = Intent.ACTION_MAIN
                                if (com.pocketlauncher.display.DefaultHome.isPocketLauncher(context)) addCategory(Intent.CATEGORY_HOME)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                                putExtra("open_welcome_tour", true)
                            }
                            val options = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY)
                            runCatching { context.startActivity(intent, options.toBundle()) }
                            Unit
                        }
                        Button(onClick = openTour, modifier = Modifier.fillMaxWidth().settingsFocusable(onActivate = openTour)) {
                            Text(stringResource(R.string.welcome_tour_start))
                        }
                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_section_device), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        var languageMenuExpanded by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier.fillMaxWidth().settingsFocusable(onActivate = { languageMenuExpanded = true })
                                .clickable { languageMenuExpanded = true }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.settings_language), modifier = Modifier.weight(1f))
                            Box {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(prefs.appLanguage.labelRes), color = MaterialTheme.colorScheme.primary)
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                                }
                                DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                                    com.pocketlauncher.data.AppLanguage.entries.forEach { language ->
                                        DropdownMenuItem(text = { Text(stringResource(language.labelRes)) }, onClick = {
                                            languageMenuExpanded = false
                                            com.pocketlauncher.data.LauncherSettings.setAppLanguage(context, language)
                                        })
                                    }
                                }
                            }
                        }
                        SectionDivider()
                        if (hasHardwareDualScreen) {
                            SwitchRow(
                                title = stringResource(R.string.settings_use_secondary_screen),
                                subtitle = stringResource(R.string.settings_use_secondary_screen_sub),
                                checked = prefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE,
                                onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setUseSecondaryScreen(context, it) }
                            )
                            SectionDivider()
                        }

                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsFocusable(
                                    onActivate = {
                                        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                )
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_choose_default_launcher))
                        }

                        SectionDivider()

                        var isAccessibilityEnabled by remember {
                            mutableStateOf(
                                com.pocketlauncher.service.SecondaryHomeAccessibilityService.isEnabled(context)
                            )
                        }
                        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner) {
                            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                    isAccessibilityEnabled =
                                        com.pocketlauncher.service.SecondaryHomeAccessibilityService.isEnabled(context)
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsFocusable(
                                    onActivate = {
                                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_accessibility_service),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(if (isDualScreenActive) R.string.settings_accessibility_service_sub else R.string.settings_accessibility_service_sub_single),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = stringResource(
                                    if (isAccessibilityEnabled) R.string.status_enabled else R.string.status_disabled
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isAccessibilityEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }

                    }
                    SettingsCard {
                        Text(stringResource(R.string.settings_section_updates), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        SwitchRow(
                            title = stringResource(R.string.settings_auto_updates),
                            subtitle = stringResource(R.string.settings_auto_updates_sub),
                            checked = prefs.autoCheckUpdates,
                            onCheckedChange = {
                                com.pocketlauncher.data.LauncherSettings.setAutoCheckUpdates(context, it)
                            }
                        )

                        val triggerUpdateCheck = {
                            if (!isCheckingUpdates) {
                                isCheckingUpdates = true
                                coroutineScope.launch {
                                    val result = com.pocketlauncher.update.UpdateManager
                                        .checkForUpdatesManually(context)
                                    isCheckingUpdates = false
                                    when (result) {
                                        com.pocketlauncher.update.UpdateCheckResult.UpToDate -> {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.update_up_to_date),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        com.pocketlauncher.update.UpdateCheckResult.Error -> {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.update_check_failed),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        is com.pocketlauncher.update.UpdateCheckResult.UpdateAvailable -> Unit
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = triggerUpdateCheck,
                            enabled = !isCheckingUpdates,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsFocusable(onActivate = triggerUpdateCheck)
                        ) {
                            if (isCheckingUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_checking_updates))
                            } else {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_check_updates))
                            }
                        }

                        val exportBackupLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.CreateDocument("application/json")
                        ) { uri ->
                            if (uri != null) {
                                val ok = runCatching {
                                    val json = com.pocketlauncher.data.BackupManager.exportJson(context)
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        out.write(json.toByteArray(Charsets.UTF_8))
                                    } ?: return@runCatching false
                                    true
                                }.getOrDefault(false)
                                Toast.makeText(
                                    context,
                                    context.getString(
                                        if (ok) R.string.settings_backup_exported else R.string.settings_backup_failed
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        val importBackupLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.OpenDocument()
                        ) { uri ->
                            if (uri != null) {
                                val result = runCatching {
                                    val raw = context.contentResolver.openInputStream(uri)?.use { inp ->
                                        inp.bufferedReader(Charsets.UTF_8).readText()
                                    } ?: return@runCatching null
                                    com.pocketlauncher.data.BackupManager.importJson(context, raw)
                                }.getOrNull()
                                Toast.makeText(
                                    context,
                                    when {
                                        result == null -> context.getString(R.string.settings_backup_failed)
                                        result.skippedItems > 0 -> context.getString(R.string.settings_backup_imported_partial, result.skippedItems)
                                        else -> context.getString(R.string.settings_backup_imported)
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        SectionDivider()

                        Text(
                            text = stringResource(R.string.settings_backup_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val backupGroup = remember { Any() }
                        val exportFocus = remember { Any() }
                        val importFocus = remember { Any() }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportBackupLauncher.launch("pocketlauncher-backup.json") },
                                modifier = Modifier
                                    .weight(1f)
                                    .settingsFocusable(
                                        onActivate = { exportBackupLauncher.launch("pocketlauncher-backup.json") },
                                        onRight = { focusController.focus(importFocus) },
                                        focusKey = exportFocus,
                                        verticalGroup = backupGroup
                                    )
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_backup_export), maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .settingsFocusable(
                                        onActivate = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                        onLeft = { focusController.focus(exportFocus) },
                                        focusKey = importFocus,
                                        verticalGroup = backupGroup
                                    )
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_backup_import), maxLines = 1, softWrap = false)
                            }
                        }

                        val appVersion = remember(context) {
                            runCatching {
                                context.packageManager.getPackageInfo(context.packageName, 0).versionName
                            }.getOrNull() ?: "0.1"
                        }
                        SectionDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.settings_version_format, appVersion),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            if (currentPage != SettingsPage.MAIN) {
                val openReset = { confirmResetSection = true }
                SettingsCard {
                    Button(onClick = openReset, modifier = Modifier.fillMaxWidth().settingsFocusable(onActivate = openReset)) {
                        Text(stringResource(if (currentPage == SettingsPage.SYSTEM) R.string.settings_reset_everything else R.string.settings_reset_section))
                    }
                }
            }
                } // end Column
                if (scrollState.maxValue > 0 && trackHeightPx > thumbHeightPx) {
                    val verticalPadPx = with(density) { 10.dp.toPx() }
                    val travelPx = (trackHeightPx - thumbHeightPx - verticalPadPx * 2f).coerceAtLeast(0f)
                    val fraction = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
                    val thumbOffsetY = (verticalPadPx + travelPx * fraction).toInt()
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 6.dp)
                            .offset { androidx.compose.ui.unit.IntOffset(0, thumbOffsetY) }
                            .width(4.dp)
                            .height(thumbHeightDp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                } // end BoxWithConstraints
                } // end CompositionLocalProvider
        } // end Column inside Surface
    } // end Surface

    if (showEditCategoriesDialog) {
        val view = LocalView.current
        val hiddenCatsDiff = syncActive && (
            prefs.primary.hiddenCategories != prefs.secondary.hiddenCategories ||
                prefs.primary.categoryOrder != prefs.secondary.categoryOrder
            )
        val initialOrder = remember(screenSettings.categoryOrder) {
            (screenSettings.categoryOrder + com.pocketlauncher.data.AppCategory.entries).distinct()
        }
        var localOrder by remember { mutableStateOf(initialOrder) }
        val latestOrder by rememberUpdatedState(localOrder)
        var draggingCategory by remember { mutableStateOf<com.pocketlauncher.data.AppCategory?>(null) }
        var dragOffsetY by remember { mutableStateOf(0f) }
        val rowStepPx = with(density) { 48.dp.toPx() }

        LaunchedEffect(initialOrder, draggingCategory) {
            if (draggingCategory == null) {
                localOrder = initialOrder
            }
        }

        CompactDialog(
            onDismissRequest = { showEditCategoriesDialog = false },
            maxHeight = 500.dp,
            title = {
                Text(
                    text = stringResource(R.string.settings_edit_categories),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Column(
                    modifier = Modifier
                        .fadingVerticalScroll(enabled = draggingCategory == null),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                        localOrder.forEach { category ->
                            key(category.name) {
                                val isVisible = category !in screenSettings.hiddenCategories
                                val isDraggingThis = draggingCategory == category
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDraggingThis) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDraggingThis) {
                                                translationY = dragOffsetY
                                                scaleX = 1.02f
                                                scaleY = 1.02f
                                            }
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isDraggingThis) {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            applySetting(isDiffering = hiddenCatsDiff) { current ->
                                                val nextHidden = if (isVisible) {
                                                    current.hiddenCategories + category
                                                } else {
                                                    current.hiddenCategories - category
                                                }
                                                current.copy(hiddenCategories = nextHidden)
                                            }
                                        }
                                        .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(category.labelRes),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Checkbox(
                                        checked = isVisible,
                                        onCheckedChange = { checked ->
                                            applySetting(isDiffering = hiddenCatsDiff) { current ->
                                                val nextHidden = if (checked) {
                                                    current.hiddenCategories - category
                                                } else {
                                                    current.hiddenCategories + category
                                                }
                                                current.copy(hiddenCategories = nextHidden)
                                            }
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .pointerInput(category) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    down.consume()
                                                    view.performHapticFeedback(
                                                        HapticFeedbackConstants.CLOCK_TICK
                                                    )
                                                    draggingCategory = category
                                                    dragOffsetY = 0f
                                                    val completed = drag(down.id) { change ->
                                                        val dy = change.positionChange().y
                                                        change.consume()
                                                        dragOffsetY += dy
                                                        val order = latestOrder
                                                        val currentIdx = order.indexOf(category)
                                                        if (currentIdx >= 0) {
                                                            if (dragOffsetY > rowStepPx * 0.55f && currentIdx < order.lastIndex) {
                                                                val mutable = order.toMutableList()
                                                                val moved = mutable.removeAt(currentIdx)
                                                                mutable.add(currentIdx + 1, moved)
                                                                localOrder = mutable
                                                                dragOffsetY -= rowStepPx
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.CLOCK_TICK
                                                                )
                                                            } else if (dragOffsetY < -rowStepPx * 0.55f && currentIdx > 0) {
                                                                val mutable = order.toMutableList()
                                                                val moved = mutable.removeAt(currentIdx)
                                                                mutable.add(currentIdx - 1, moved)
                                                                localOrder = mutable
                                                                dragOffsetY += rowStepPx
                                                                view.performHapticFeedback(
                                                                    HapticFeedbackConstants.CLOCK_TICK
                                                                )
                                                            }
                                                        }
                                                    }
                                                    val finalOrder = latestOrder
                                                    draggingCategory = null
                                                    dragOffsetY = 0f
                                                    if (completed) {
                                                        applySetting(isDiffering = hiddenCatsDiff) { current ->
                                                            current.copy(categoryOrder = finalOrder)
                                                        }
                                                    } else {
                                                        localOrder = initialOrder
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
            },
            footer = {
                CompactDialogButton(
                    onClick = { showEditCategoriesDialog = false }
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (showHiddenAppsDialog) {
        val initialHiddenSnapshot = remember(showHiddenAppsDialog, activeTargetSecondary) {
            screenSettings.hiddenPackages
        }
        val sortedApps = remember(apps, initialHiddenSnapshot) {
            val deduped = apps.distinctBy { it.packageName }
            val hiddenFirst = deduped
                .filter { it.packageName in initialHiddenSnapshot }
                .sortedBy { it.label.lowercase() }
            val visibleRest = deduped
                .filter { it.packageName !in initialHiddenSnapshot }
                .sortedBy { it.label.lowercase() }
            hiddenFirst + visibleRest
        }

        CompactDialog(
            onDismissRequest = { showHiddenAppsDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.settings_hidden_apps_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                        items(sortedApps, key = { it.packageName }) { app ->
                            val isHidden = app.packageName in screenSettings.hiddenPackages
                            val bmp = remember(
                                app.componentKey,
                                screenSettings.iconPackPackage,
                                packVersion,
                                materialBgColor
                            ) {
                                IconPackManager.resolveIcon(
                                    app,
                                    screenSettings.iconPackPackage,
                                    materialBgColor
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onUpdateScreenSettings(activeTargetSecondary) { current ->
                                            val updated = current.hiddenPackages.toMutableSet()
                                            if (!updated.add(app.packageName)) {
                                                updated.remove(app.packageName)
                                            }
                                            current.copy(hiddenPackages = updated)
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isHidden,
                                    onCheckedChange = { checked ->
                                        onUpdateScreenSettings(activeTargetSecondary) { current ->
                                            val updated = current.hiddenPackages.toMutableSet()
                                            if (checked) updated.add(app.packageName)
                                            else updated.remove(app.packageName)
                                            current.copy(hiddenPackages = updated)
                                        }
                                    }
                                )
                                Spacer(Modifier.width(6.dp))
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
            },
            footer = {
                CompactDialogButton(onClick = { showHiddenAppsDialog = false }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (confirmResetSection) {
        CompactDialog(
            onDismissRequest = { confirmResetSection = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            content = { Text(stringResource(if (currentPage == SettingsPage.SYSTEM) R.string.settings_reset_everything_confirm else R.string.settings_reset_section_confirm)) },
            footer = {
                CompactDialogButton(onClick = { confirmResetSection = false }) { Text(stringResource(R.string.action_cancel)) }
                CompactDialogButton(onClick = {
                    confirmResetSection = false
                    if (currentPage == SettingsPage.SYSTEM) com.pocketlauncher.data.LauncherSettings.resetAll(context)
                    else com.pocketlauncher.data.LauncherSettings.resetSection(context, currentPage.name, activeTargetSecondary)
                }) { Text(stringResource(R.string.action_reset)) }
            }
        )
    }

    if (showGamepadLegendDialog) {
        val dpadKeyLabel = stringResource(R.string.legend_key_dpad)
        val dpadDescLabel = stringResource(R.string.legend_desc_dpad)
        val legendPairs = mutableListOf(dpadKeyLabel to dpadDescLabel)
        com.pocketlauncher.input.GamepadButton.remappableEntries.forEach { btn ->
            val btnLabel = stringResource(btn.labelRes)
            val shortCmd = prefs.gamepadShortBindings[btn] ?: com.pocketlauncher.input.GamepadCommand.NONE
            if (shortCmd != com.pocketlauncher.input.GamepadCommand.NONE &&
                (!shortCmd.dualScreenOnly || isDualScreenActive)
            ) {
                legendPairs += btnLabel to stringResource(shortCmd.labelRes)
            }
            val longCmd = prefs.gamepadLongBindings[btn] ?: com.pocketlauncher.input.GamepadCommand.NONE
            if (longCmd != com.pocketlauncher.input.GamepadCommand.NONE &&
                (!longCmd.dualScreenOnly || isDualScreenActive)
            ) {
                legendPairs += stringResource(R.string.gamepad_hold_fmt, btnLabel) to stringResource(longCmd.labelRes)
            }
        }
        val c1 = prefs.swapComboFirst
        val c2 = prefs.swapComboSecond
        if (isDualScreenActive && prefs.screenSwapEnabled && c1 != null && c2 != null && c1 != c2) {
            legendPairs += stringResource(
                R.string.settings_swap_combo_hold_fmt,
                stringResource(c1.labelRes),
                stringResource(c2.labelRes)
            ) to stringResource(R.string.legend_desc_l3_r3_long)
        }
        CompactDialog(
            onDismissRequest = { showGamepadLegendDialog = false },
            dimBehind = false,
            usePlatformDefaultWidth = false,
            widthFraction = 0.72f,
            maxWidth = 576.dp,
            maxHeight = 520.dp,
            title = {
                Text(
                    text = stringResource(R.string.settings_gamepad_legend_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Column(
                    modifier = Modifier.fadingVerticalScroll(),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    legendPairs.forEachIndexed { index, (keyText, descText) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().background(if (index % 2 == 0) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(0.38f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = keyText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            }
                            Text(
                                text = descText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            footer = {
                CompactDialogButton(onClick = { showGamepadLegendDialog = false }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (showButtonMappingDialog) {
        val mappingMaxHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.84f)
            .coerceAtLeast(260f).dp
        CompactDialog(
            onDismissRequest = { showButtonMappingDialog = false },
            usePlatformDefaultWidth = false,
            widthFraction = 0.80f,
            maxWidth = 900.dp,
            maxHeight = mappingMaxHeight,
            title = {
                Text(
                    text = stringResource(R.string.settings_gamepad_mapping),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                LazyColumn(
                    contentPadding = PaddingValues(top = 6.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(com.pocketlauncher.input.GamepadButton.remappableEntries, key = { it.name }) { btn ->
                        val shortCmd = prefs.gamepadShortBindings[btn] ?: com.pocketlauncher.input.GamepadCommand.NONE
                        val longCmd = prefs.gamepadLongBindings[btn] ?: com.pocketlauncher.input.GamepadCommand.NONE
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier.width(62.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = stringResource(btn.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { editingButtonSlot = btn to false }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.gamepad_short_press),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(96.dp)
                                        )
                                        Text(
                                            text = stringResource(shortCmd.labelRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (shortCmd == com.pocketlauncher.input.GamepadCommand.NONE) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { editingButtonSlot = btn to true }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.gamepad_long_press),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(96.dp)
                                        )
                                        Text(
                                            text = stringResource(longCmd.labelRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (longCmd == com.pocketlauncher.input.GamepadCommand.NONE) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            footer = {
                CompactDialogButton(
                    onClick = { confirmClearMappings = true }
                ) {
                    Text(stringResource(R.string.gamepad_clear_all))
                }
                CompactDialogButton(
                    onClick = { confirmResetMappings = true }
                ) {
                    Text(stringResource(R.string.gamepad_reset_defaults))
                }
                CompactDialogButton(onClick = { showButtonMappingDialog = false }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (confirmClearMappings) {
        CompactDialog(
            onDismissRequest = { confirmClearMappings = false },
            maxWidth = 400.dp,
            title = {
                Text(
                    text = stringResource(R.string.gamepad_clear_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.gamepad_clear_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = { confirmClearMappings = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        com.pocketlauncher.data.LauncherSettings.clearAllGamepadBindings(context)
                        confirmClearMappings = false
                    }
                ) {
                    Text(stringResource(R.string.gamepad_clear_all))
                }
            }
        )
    }

    if (confirmResetMappings) {
        CompactDialog(
            onDismissRequest = { confirmResetMappings = false },
            maxWidth = 400.dp,
            title = {
                Text(
                    text = stringResource(R.string.gamepad_reset_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.gamepad_reset_confirm_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = { confirmResetMappings = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        com.pocketlauncher.data.LauncherSettings.resetGamepadBindings(context)
                        confirmResetMappings = false
                    }
                ) {
                    Text(stringResource(R.string.gamepad_reset_defaults))
                }
            }
        )
    }

    editingButtonSlot?.let { (btn, isLong) ->
        val currentCmd = if (isLong) {
            prefs.gamepadLongBindings[btn] ?: com.pocketlauncher.input.GamepadCommand.NONE
        } else {
            prefs.gamepadShortBindings[btn] ?: com.pocketlauncher.input.GamepadCommand.NONE
        }
        val slotLabel = if (isLong) {
            stringResource(R.string.gamepad_hold_fmt, stringResource(btn.labelRes))
        } else {
            "${stringResource(btn.labelRes)} · ${stringResource(R.string.gamepad_short_press)}"
        }
        CompactDialog(
            onDismissRequest = { editingButtonSlot = null },
            maxWidth = 440.dp,
            maxHeight = 520.dp,
            title = {
                Column {
                    Text(
                        text = stringResource(R.string.gamepad_choose_action),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = slotLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            content = {
                val availableCommands = com.pocketlauncher.input.GamepadCommand.entries.filter {
                    it.isUserAssignable && (!it.dualScreenOnly || isDualScreenActive)
                }
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(availableCommands, key = { it.name }) { cmd ->
                        val selected = cmd == currentCmd
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val prev = com.pocketlauncher.data.LauncherSettings
                                        .setGamepadBindingWithConflictCheck(
                                            context = context,
                                            button = btn,
                                            isLongPress = isLong,
                                            command = cmd
                                        )
                                    editingButtonSlot = null
                                    if (prev != null) {
                                        reassignedNotice = Triple(cmd, prev.first, prev.second)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(
                                text = stringResource(cmd.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            footer = {
                CompactDialogButton(onClick = { editingButtonSlot = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    reassignedNotice?.let { (cmd, prevBtn, prevIsLong) ->
        val prevBtnLabel = stringResource(prevBtn.labelRes)
        val prevSlotText = if (prevIsLong) {
            stringResource(R.string.gamepad_hold_fmt, prevBtnLabel)
        } else {
            "$prevBtnLabel (${stringResource(R.string.gamepad_short_press)})"
        }
        CompactDialog(
            onDismissRequest = { reassignedNotice = null },
            maxWidth = 400.dp,
            title = {
                Text(
                    text = stringResource(R.string.gamepad_reassigned_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(
                        R.string.gamepad_reassigned_message,
                        stringResource(cmd.labelRes),
                        prevSlotText
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = { reassignedNotice = null }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (showSwapComboDialog) {
        var heldButtons by remember { mutableStateOf<List<com.pocketlauncher.input.GamepadButton>>(emptyList()) }
        var holdProgress by remember { mutableStateOf(0f) }
        val captureFocusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            captureFocusRequester.requestFocus()
        }

        DisposableEffect(Unit) {
            com.pocketlauncher.input.GamepadInputCapture.isCapturingSwapCombo = true
            com.pocketlauncher.input.GamepadInputCapture.listener = { btn, pressed ->
                heldButtons = if (pressed) {
                    if (btn in heldButtons) heldButtons else heldButtons + btn
                } else {
                    heldButtons - btn
                }
            }
            onDispose {
                com.pocketlauncher.input.GamepadInputCapture.isCapturingSwapCombo = false
                com.pocketlauncher.input.GamepadInputCapture.listener = null
            }
        }

        val activePair = if (heldButtons.size == 2) heldButtons[0] to heldButtons[1] else null
        LaunchedEffect(activePair) {
            if (activePair == null) {
                holdProgress = 0f
            } else {
                val totalMs = 2000L
                val stepMs = 40L
                var elapsed = 0L
                while (elapsed < totalMs) {
                    delay(stepMs)
                    elapsed += stepMs
                    holdProgress = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
                }
                com.pocketlauncher.data.LauncherSettings.setSwapCombo(
                    context = context,
                    first = activePair.first,
                    second = activePair.second
                )
                showSwapComboDialog = false
            }
        }

        CompactDialog(
            onDismissRequest = { showSwapComboDialog = false },
            modifier = Modifier
                .focusRequester(captureFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    val btn = com.pocketlauncher.input.GamepadButton.fromKeyCode(native.keyCode)
                    if (btn != null) {
                        when (native.action) {
                            android.view.KeyEvent.ACTION_DOWN -> {
                                if (native.repeatCount == 0 && btn !in heldButtons) {
                                    heldButtons = heldButtons + btn
                                }
                                true
                            }
                            android.view.KeyEvent.ACTION_UP -> {
                                heldButtons = heldButtons - btn
                                true
                            }
                            else -> true
                        }
                    } else {
                        false
                    }
                },
            maxWidth = 440.dp,
            title = {
                Text(
                    text = stringResource(R.string.settings_swap_combo),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_swap_combo_capture_msg),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (activePair != null) {
                                    stringResource(
                                        R.string.settings_swap_combo_holding,
                                        stringResource(activePair.first.labelRes),
                                        stringResource(activePair.second.labelRes)
                                    )
                                } else {
                                    stringResource(R.string.settings_swap_combo_waiting)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (activePair != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            LinearProgressIndicator(
                                progress = { holdProgress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            footer = {
                CompactDialogButton(
                    onClick = { confirmResetSwapCombo = true }
                ) {
                    Text(stringResource(R.string.gamepad_reset_defaults))
                }
                CompactDialogButton(
                    onClick = {
                        com.pocketlauncher.data.LauncherSettings.setSwapCombo(context, null, null)
                        showSwapComboDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_disable))
                }
                CompactDialogButton(onClick = { showSwapComboDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (confirmResetSwapCombo) {
        CompactDialog(
            onDismissRequest = { confirmResetSwapCombo = false },
            maxWidth = 400.dp,
            title = {
                Text(
                    text = stringResource(R.string.settings_swap_combo_reset_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.settings_swap_combo_reset_msg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = { confirmResetSwapCombo = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        com.pocketlauncher.data.LauncherSettings.setSwapCombo(
                            context,
                            com.pocketlauncher.input.GamepadButton.START,
                            com.pocketlauncher.input.GamepadButton.SELECT
                        )
                        confirmResetSwapCombo = false
                        showSwapComboDialog = false
                    }
                ) {
                    Text(stringResource(R.string.gamepad_reset_defaults))
                }
            }
        )
    }

    if (showIconPackDialog) {
        IconPackPickerDialog(
            packs = installedPacks,
            selectedPackage = screenSettings.iconPackPackage,
            onSelect = { pkg ->
                val packDiff = syncActive && prefs.primary.iconPackPackage != prefs.secondary.iconPackPackage
                applySetting(isDiffering = packDiff) {
                    it.copy(iconPackPackage = pkg)
                }
                showIconPackDialog = false
            },
            onDismiss = { showIconPackDialog = false }
        )
    }

    shortcutPickerTarget?.let { target ->
        val selectedKey = if (target == "R3") prefs.r3ShortcutComponent else prefs.l3ShortcutComponent
        val titleRes = if (target == "R3") R.string.settings_r3_shortcut else R.string.settings_l3_shortcut
        CompactDialog(
            onDismissRequest = { shortcutPickerTarget = null },
            maxHeight = 500.dp,
            title = {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item(key = "__none__") {
                        val isSelected = selectedKey == null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (target == "R3") {
                                        com.pocketlauncher.data.LauncherSettings.setR3ShortcutComponent(context, null)
                                    } else {
                                        com.pocketlauncher.data.LauncherSettings.setL3ShortcutComponent(context, null)
                                    }
                                    shortcutPickerTarget = null
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_shortcut_none),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    items(apps, key = { it.componentKey }) { app ->
                        val isSelected = selectedKey == app.componentKey
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (target == "R3") {
                                        com.pocketlauncher.data.LauncherSettings.setR3ShortcutComponent(
                                            context,
                                            app.componentKey
                                        )
                                    } else {
                                        com.pocketlauncher.data.LauncherSettings.setL3ShortcutComponent(
                                            context,
                                            app.componentKey
                                        )
                                    }
                                    shortcutPickerTarget = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            app.icon?.let { bmp ->
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            footer = {
                CompactDialogButton(onClick = { shortcutPickerTarget = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    pendingSyncEdit?.let { (affectsLayout, transform) ->
        CompactDialog(
            onDismissRequest = { pendingSyncEdit = null },
            title = {
                Text(
                    text = stringResource(R.string.settings_diff_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(
                        if (affectsLayout) R.string.settings_diff_message_layout
                        else R.string.settings_diff_message_simple
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = { pendingSyncEdit = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        onUpdateScreenSettings(activeTargetSecondary, transform)
                        pendingSyncEdit = null
                    }
                ) {
                    Text(stringResource(R.string.action_apply_both))
                }
            }
        )
    }
    } // end outer Box
}

@Composable
private fun DifferingSettingWrapper(
    isDiffering: Boolean,
    content: @Composable () -> Unit
) {
    if (!isDiffering) {
        content()
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.62f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            content()
            Text(
                text = stringResource(R.string.settings_diff_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun ScopeSelectorCard(
    syncScreens: Boolean,
    editingSecondary: Boolean,
    onSyncChange: (Boolean) -> Unit,
    onSelectScreen: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.settingsFocusable(
            onLeft = {
                if (!syncScreens) {
                    if (editingSecondary) onSelectScreen(false) else onSyncChange(true)
                }
            },
            onRight = {
                if (syncScreens) {
                    onSyncChange(false)
                    onSelectScreen(false)
                } else if (!editingSecondary) {
                    onSelectScreen(true)
                }
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_screen_to_configure),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScopeIconOption(
                    label = stringResource(R.string.settings_scope_both),
                    selected = syncScreens,
                    topThick = true,
                    bottomThick = true,
                    onClick = { onSyncChange(true) },
                    modifier = Modifier.weight(1f)
                )
                ScopeIconOption(
                    label = stringResource(R.string.screen_1),
                    selected = !syncScreens && !editingSecondary,
                    topThick = true,
                    bottomThick = false,
                    onClick = {
                        onSyncChange(false)
                        onSelectScreen(false)
                    },
                    modifier = Modifier.weight(1f)
                )
                ScopeIconOption(
                    label = stringResource(R.string.screen_2),
                    selected = !syncScreens && editingSecondary,
                    topThick = false,
                    bottomThick = true,
                    onClick = {
                        onSyncChange(false)
                        onSelectScreen(true)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScopeIconOption(
    label: String,
    selected: Boolean,
    topThick: Boolean,
    bottomThick: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = if (selected) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Two stacked rectangles: top 5:3, bottom 4:3 (same height, narrower width), white lines
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 18.dp)
                        .border(
                            width = if (topThick) 2.5.dp else 1.dp,
                            color = Color.White.copy(alpha = if (topThick) 1f else 0.45f),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 18.dp)
                        .border(
                            width = if (bottomThick) 2.5.dp else 1.dp,
                            color = Color.White.copy(alpha = if (bottomThick) 1f else 0.45f),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .settingsFocusable(onActivate = onClick)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun IconSizeSliderRow(
    selectedStep: Int,
    onStepChange: (Int) -> Unit
) {
    val preset = IconSizePreset.fromStep(selectedStep)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsFocusable(
                onLeft = { if (selectedStep > 0) onStepChange(selectedStep - 1) },
                onRight = { if (selectedStep < 4) onStepChange(selectedStep + 1) }
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_icon_size),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = preset.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Slider(
            value = selectedStep.toFloat(),
            onValueChange = { onStepChange(it.roundToInt().coerceIn(0, 4)) },
            valueRange = 0f..4f,
            steps = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconSizePreset.entries.forEachIndexed { index, item ->
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (index == selectedStep) FontWeight.Bold else FontWeight.Normal,
                    color = if (index == selectedStep) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun IconPackPickerDialog(
    packs: List<IconPackInfo>,
    selectedPackage: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.settings_icon_pack),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item {
                        IconPackOptionRow(
                            label = stringResource(R.string.settings_icon_pack_default),
                            icon = null,
                            selected = selectedPackage == null,
                            onClick = { onSelect(null) }
                        )
                    }
                    if (packs.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.settings_icon_pack_none),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        items(packs, key = { it.packageName }) { pack ->
                            IconPackOptionRow(
                                label = pack.label,
                                icon = pack.icon,
                                selected = selectedPackage == pack.packageName,
                                onClick = { onSelect(pack.packageName) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 12.dp,
                            vertical = 4.dp
                        )
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun IconPackOptionRow(
    label: String,
    icon: ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = label,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .settingsFocusable(
                onLeft = { if (value > min) onValueChange(value - 1) },
                onRight = { if (value < max) onValueChange(value + 1) }
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { if (value > min) onValueChange(value - 1) },
                enabled = value > min
            ) {
                Icon(
                    Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_less),
                    tint = if (value > min) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = { if (value < max) onValueChange(value + 1) },
                enabled = value < max
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_more),
                    tint = if (value < max) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .settingsFocusable(
                onActivate = { if (enabled) onCheckedChange(!checked) },
                onLeft = { if (enabled && checked) onCheckedChange(false) },
                onRight = { if (enabled && !checked) onCheckedChange(true) }
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailingAction != null) {
            trailingAction()
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
