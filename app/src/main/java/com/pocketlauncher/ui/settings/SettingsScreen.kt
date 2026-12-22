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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import com.pocketlauncher.ui.components.CompactDialogButton
import kotlin.math.roundToInt

internal data class SettingsControlCallbacks(
    val onActivate: (() -> Unit)? = null,
    val onLeft: (() -> Unit)? = null,
    val onRight: (() -> Unit)? = null
)

private class SettingsControlEntry(
    var y: Float = Float.MAX_VALUE,
    var verticalGroup: Any? = null,
    var callbacks: SettingsControlCallbacks = SettingsControlCallbacks()
)

internal class SettingsFocusController {
    var focusedKey by mutableStateOf<Any?>(null)
    var hintVisible by mutableStateOf(false)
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
        hintVisible = true
        interactionTick++
    }

    fun moveUp() {
        val group = entries[focusedKey]?.verticalGroup
        val keys = sortedKeys().filter { it == focusedKey || group == null || entries[it]?.verticalGroup !== group }
        if (keys.isEmpty()) return
        val idx = keys.indexOf(focusedKey)
        focusedKey = if (idx < 0) keys.first() else keys[(idx - 1).coerceAtLeast(0)]
        hintVisible = true
        interactionTick++
    }

    fun hasPositionedEntry(skipKey: Any? = null): Boolean =
        entries.any { (k, v) -> k != skipKey && v.y < Float.MAX_VALUE }

    fun hasEntry(key: Any): Boolean = entries[key]?.let { it.y < Float.MAX_VALUE } == true

    fun focusFirst(skipKey: Any? = null) {
        val keys = sortedKeys().let { if (skipKey != null) it.filter { k -> k != skipKey } else it }
        if (keys.isEmpty()) return
        focusedKey = keys.first()
        hintVisible = true
        interactionTick++
    }

    fun focusLast() {
        val keys = sortedKeys()
        if (keys.isEmpty()) return
        focusedKey = keys.last()
        hintVisible = true
        interactionTick++
    }

    fun clear() {
        focusedKey = null
        hintVisible = false
    }

    fun hideHint() {
        hintVisible = false
    }

    fun focus(key: Any) {
        if (key in entries) { focusedKey = key; hintVisible = true; interactionTick++ }
    }

    fun triggerActivate() {
        hintVisible = true
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onActivate?.invoke()
    }

    fun triggerLeft() {
        hintVisible = true
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onLeft?.invoke()
    }

    fun triggerRight() {
        hintVisible = true
        interactionTick++
        val keys = sortedKeys()
        if (focusedKey == null && keys.isNotEmpty()) {
            focusedKey = keys.first()
            return
        }
        entries[focusedKey]?.callbacks?.onRight?.invoke()
    }
}

internal val SCOPE_SELECTOR_FOCUS_KEY = Any()

private val LocalSettingsFocus = compositionLocalOf<SettingsFocusController?> { null }

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
internal fun Modifier.settingsFocusable(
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
    val showFocusHighlight = isFocused && controller.hintVisible
    val focusAlpha by animateFloatAsState(
        targetValue = if (showFocusHighlight) 1f else 0f,
        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(androidx.compose.animation.core.tween(if (showFocusHighlight) 140 else 380)),
        label = "settingsFocusAlpha"
    )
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
            if (focusAlpha > 0.01f) {
                Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f * focusAlpha),
                        RoundedCornerShape(14.dp)
                    )
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = focusAlpha),
                        RoundedCornerShape(14.dp)
                    )
            } else {
                Modifier
            }
        )
        .padding(horizontal = 10.dp, vertical = 6.dp)
}

internal enum class SettingsPage(@StringRes val titleRes: Int) {
    MAIN(R.string.settings_title),
    HOME(R.string.settings_home_title),
    DRAWER(R.string.settings_drawer_title),
    APPEARANCE(R.string.settings_appearance_title),
    GESTURES(R.string.settings_gestures_title),
    CONTROLLER(R.string.settings_controller_navigation_title),
    BOTTOM_HUB(R.string.settings_bottom_hub_title),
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
    var savedMainScroll by remember { mutableIntStateOf(0) }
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
            scrollState.scrollTo(savedMainScroll)
            if (gamepadDispatcher?.usingGamepad == true) focusController.focus(targetKey)
        } else {
            scrollState.scrollTo(0)
            if (gamepadDispatcher?.usingGamepad == true) {
                var frames = 0
                while (!focusController.hasPositionedEntry(SCOPE_SELECTOR_FOCUS_KEY) && frames < 20) {
                    androidx.compose.runtime.withFrameNanos {}
                    frames++
                }
                focusController.focusFirst(skipKey = SCOPE_SELECTOR_FOCUS_KEY)
            }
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
            if (currentPage != SettingsPage.SYSTEM && currentPage != SettingsPage.BOTTOM_HUB && isDualScreenActive) {
                ScopeSelectorCard(
                    syncScreens = prefs.syncScreens,
                    editingSecondary = editingSecondary,
                    onSyncChange = onSyncScreensChange,
                    onSelectScreen = { editingSecondary = it }
                )
            }

            val pageSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.IntOffset>()
            val pageEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    val forward = targetState != SettingsPage.MAIN
                    val slideIn = slideInHorizontally(
                        animationSpec = pageSpatialSpec,
                        initialOffsetX = { if (forward) it / 4 else -it / 4 }
                    ) + fadeIn(animationSpec = pageEffectsSpec)
                    val slideOut = slideOutHorizontally(
                        animationSpec = pageSpatialSpec,
                        targetOffsetX = { if (forward) -it / 6 else it / 6 }
                    ) + fadeOut(animationSpec = pageEffectsSpec)
                    slideIn togetherWith slideOut
                },
                label = "settingsPageTransition"
            ) { activePage ->
            CompositionLocalProvider(LocalSettingsFocus provides if (activePage == currentPage) focusController else null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            when (activePage) {
                SettingsPage.MAIN -> {
                    SettingsMainPage(
                        prefs = prefs,
                        screenSettings = screenSettings,
                        isDualScreenActive = isDualScreenActive,
                        selectedPackLabel = selectedPackLabel,
                        onSelectPage = { page ->
                            savedMainScroll = scrollState.value
                            lastMainSubpage = page
                            currentPage = page
                        }
                    )
                }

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
                        val searchDiff = syncActive && prefs.primary.drawerSearchPosition != prefs.secondary.drawerSearchPosition
                        var searchMenuExpanded by remember { mutableStateOf(false) }
                        DifferingSettingWrapper(isDiffering = searchDiff) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { searchMenuExpanded = true })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { searchMenuExpanded = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_search_position),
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
                                                text = stringResource(screenSettings.drawerSearchPosition.labelRes),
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
                                        expanded = searchMenuExpanded,
                                        onDismissRequest = { searchMenuExpanded = false }
                                    ) {
                                        com.pocketlauncher.data.SearchBarPosition.entries.forEach { pos ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(pos.labelRes),
                                                        fontWeight = if (pos == screenSettings.drawerSearchPosition) {
                                                            FontWeight.SemiBold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                },
                                                trailingIcon = if (pos == screenSettings.drawerSearchPosition) {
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
                                                    searchMenuExpanded = false
                                                    applySetting(isDiffering = searchDiff) {
                                                        it.copy(
                                                            drawerSearchPosition = pos,
                                                            drawerSearchAtBottom = pos == com.pocketlauncher.data.SearchBarPosition.BOTTOM
                                                        )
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
                        Text(stringResource(R.string.settings_section_categories), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        val activeCatPos = if (!screenSettings.showCategories) CategoryBarPosition.HIDDEN else screenSettings.categoryBarPosition
                        var categoryMenuExpanded by remember { mutableStateOf(false) }
                        DifferingSettingWrapper(isDiffering = catsDiff || catPosDiff) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(onActivate = { categoryMenuExpanded = true })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { categoryMenuExpanded = true }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_category_bar_pos),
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
                                                text = stringResource(activeCatPos.labelRes),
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
                                        expanded = categoryMenuExpanded,
                                        onDismissRequest = { categoryMenuExpanded = false }
                                    ) {
                                        CategoryBarPosition.entries.forEach { pos ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = stringResource(pos.labelRes),
                                                        fontWeight = if (pos == activeCatPos) {
                                                            FontWeight.SemiBold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                },
                                                trailingIcon = if (pos == activeCatPos) {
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
                                                    categoryMenuExpanded = false
                                                    applySetting(isDiffering = catsDiff || catPosDiff) {
                                                        it.copy(
                                                            showCategories = pos != CategoryBarPosition.HIDDEN,
                                                            categoryBarPosition = pos
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(visible = activeCatPos != CategoryBarPosition.HIDDEN) {
                          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    val iconShapeDiff = syncActive && prefs.primary.iconShape != prefs.secondary.iconShape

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
                        DifferingSettingWrapper(isDiffering = iconShapeDiff) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .settingsFocusable(
                                        onLeft = {
                                            val entries = IconShape.entries
                                            val prev = entries[(entries.indexOf(screenSettings.iconShape) - 1).coerceAtLeast(0)]
                                            applySetting(isDiffering = iconShapeDiff) { it.copy(iconShape = prev) }
                                        },
                                        onRight = {
                                            val entries = IconShape.entries
                                            val next = entries[(entries.indexOf(screenSettings.iconShape) + 1).coerceAtMost(entries.lastIndex)]
                                            applySetting(isDiffering = iconShapeDiff) { it.copy(iconShape = next) }
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_icon_shape),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(screenSettings.iconShape.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconShape.entries.chunked(5).forEach { rowShapes ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowShapes.forEach { shape ->
                                                val selected = screenSettings.iconShape == shape
                                                val previewShape = com.pocketlauncher.ui.home.composeIconShape(shape) ?: RoundedCornerShape(10.dp)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(54.dp)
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
                                                            applySetting(isDiffering = iconShapeDiff) {
                                                                it.copy(iconShape = shape)
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (shape == IconShape.DEFAULT) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Apps,
                                                            contentDescription = stringResource(shape.labelRes),
                                                            tint = if (selected) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(30.dp)
                                                                .clip(previewShape)
                                                                .background(
                                                                    if (selected) MaterialTheme.colorScheme.primary
                                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(5 - rowShapes.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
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
                SettingsPage.SYSTEM -> {
                    SettingsSystemPage(
                        context = context,
                        prefs = prefs,
                        hasHardwareDualScreen = hasHardwareDualScreen,
                        isDualScreenActive = isDualScreenActive,
                        coroutineScope = coroutineScope,
                        focusController = focusController
                    )
                }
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
    } // end outer Box
}

