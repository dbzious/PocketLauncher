package com.pocketlauncher.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pocketlauncher.R
import com.pocketlauncher.data.DeviceType
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadInputHandler
import com.pocketlauncher.service.SecondaryHomeAccessibilityService
import kotlinx.coroutines.launch

enum class WelcomeTourSlide {
    WELCOME,
    SETUP,
    CONTROLLER,
    DUAL_SCREEN,
    POCKET_HUB,
    READY
}

/**
 * Pure slide list resolver for the streamlined Welcome Tour:
 * - Dual-screen console: 6 slides
 * - Single-screen console: 5 slides
 * - Phone: 4 slides (no controller or dual-screen slides)
 */
fun welcomeTourSlidesFor(isDualScreen: Boolean, isPhone: Boolean): List<WelcomeTourSlide> = buildList {
    add(WelcomeTourSlide.WELCOME)
    add(WelcomeTourSlide.SETUP)
    if (!isPhone) add(WelcomeTourSlide.CONTROLLER)
    if (isDualScreen && !isPhone) add(WelcomeTourSlide.DUAL_SCREEN)
    add(WelcomeTourSlide.POCKET_HUB)
    add(WelcomeTourSlide.READY)
}

/** Kept outside the home composition to avoid growing its generated Compose method. */
@Composable
fun WelcomeTour(
    initialPage: Int = 0,
    onPageChanged: (Int) -> Unit = {},
    prefs: LauncherPrefs,
    isDualScreen: Boolean,
    isDefaultHome: () -> Boolean,
    onDefaultHome: () -> Unit,
    onAccessibility: () -> Unit,
    onFinish: () -> Unit
) {
    val isPhone = prefs.deviceType == DeviceType.PHONE
    val slides = remember(isDualScreen, isPhone) { welcomeTourSlidesFor(isDualScreen, isPhone) }
    var page by rememberSaveable { mutableIntStateOf(initialPage) }
    LaunchedEffect(page) { onPageChanged(page) }
    val lastPage = slides.lastIndex.coerceAtLeast(0)
    page = page.coerceIn(0, lastPage)
    val currentSlide = slides[page]
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val inputHandler = remember { GamepadInputHandler() }
    var injectingKey by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { focusRequester.requestFocus() }
    }
    var defaultEnabled by remember { mutableStateOf(isDefaultHome()) }
    var accessibilityEnabled by remember { mutableStateOf(SecondaryHomeAccessibilityService.isEnabled(context)) }
    val owner = LocalLifecycleOwner.current
    val focusScope = rememberCoroutineScope()
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                defaultEnabled = isDefaultHome()
                accessibilityEnabled = SecondaryHomeAccessibilityService.isEnabled(context)
                focusScope.launch {
                    withFrameNanos { }
                    runCatching { focusRequester.requestFocus() }
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val isDualPage = currentSlide == WelcomeTourSlide.DUAL_SCREEN
    val controllerHandler by rememberUpdatedState<(android.view.KeyEvent) -> Boolean> { event ->
        val keyCode = event.keyCode
        if (keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_B ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_X ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_Y ||
            (keyCode == android.view.KeyEvent.KEYCODE_BUTTON_R1 && currentSlide == WelcomeTourSlide.DUAL_SCREEN)
        ) {
            if (event.action == android.view.KeyEvent.ACTION_UP) {
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_BUTTON_A -> if (page == lastPage) onFinish() else page++
                    android.view.KeyEvent.KEYCODE_BUTTON_B -> if (page > 0) page-- else Unit
                    android.view.KeyEvent.KEYCODE_BUTTON_X -> onFinish()
                    android.view.KeyEvent.KEYCODE_BUTTON_Y -> when (currentSlide) {
                        WelcomeTourSlide.SETUP -> when {
                            !defaultEnabled -> onDefaultHome()
                            !accessibilityEnabled -> onAccessibility()
                            else -> LauncherSettings.setAnimationsEnabled(context, !prefs.animationsEnabled)
                        }
                        WelcomeTourSlide.CONTROLLER -> LauncherSettings.updateScreenSettings(context, false) {
                            it.copy(contextualGamepadHintsEnabled = !prefs.primary.contextualGamepadHintsEnabled)
                        }
                        WelcomeTourSlide.DUAL_SCREEN -> if (accessibilityEnabled) {
                            LauncherSettings.setScreenSwapEnabled(context, !prefs.screenSwapEnabled)
                        }
                        WelcomeTourSlide.POCKET_HUB -> LauncherSettings.setGameHubEnabled(context, !prefs.gameHubEnabled)
                        else -> Unit
                    }
                    android.view.KeyEvent.KEYCODE_BUTTON_R1 -> if (currentSlide == WelcomeTourSlide.DUAL_SCREEN) {
                        LauncherSettings.setBottomScreenToolsEnabled(context, !prefs.bottomScreenToolsEnabled)
                    }
                }
            }
            true
        } else false
    }

    DisposableEffect(Unit) {
        val handler: (android.view.KeyEvent) -> Boolean = { controllerHandler(it) }
        TourDisplayState.onControllerKey = handler
        onDispose { if (TourDisplayState.onControllerKey === handler) TourDisplayState.onControllerKey = null }
    }

    TourFrame(
        page = page,
        lastPage = lastPage,
        isDualPage = isDualPage,
        transparency = prefs.primary.drawerTransparency,
        blurRadius = prefs.primary.maxBlurRadius.toInt(),
        wallpaperDim = prefs.primary.wallpaperDim,
        onDismissRequest = { if (page > 0) page-- else onFinish() },
        modifier = Modifier.composed {
            val focusManager = LocalFocusManager.current
            val view = LocalView.current
            Modifier
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (injectingKey) return@onPreviewKeyEvent false
                    if (controllerHandler(event.nativeKeyEvent)) return@onPreviewKeyEvent true
                    inputHandler.handleKeyEvent(event.nativeKeyEvent) { action ->
                        when (action) {
                            GamepadAction.DPAD_UP -> focusManager.moveFocus(FocusDirection.Up)
                            GamepadAction.DPAD_DOWN -> focusManager.moveFocus(FocusDirection.Down)
                            GamepadAction.DPAD_LEFT -> focusManager.moveFocus(FocusDirection.Left)
                            GamepadAction.DPAD_RIGHT -> focusManager.moveFocus(FocusDirection.Right)
                            GamepadAction.BACK -> { if (page > 0) page-- else onFinish(); true }
                            GamepadAction.ACTIVATE_PRIMARY -> {
                                injectingKey = true
                                try {
                                    view.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
                                    view.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
                                } finally { injectingKey = false }
                                true
                            }
                            else -> true
                        }
                    }
                }
                .focusable()
        },
        title = { idx ->
            val slide = slides.getOrElse(idx) { WelcomeTourSlide.READY }
            val titleRes = when (slide) {
                WelcomeTourSlide.WELCOME -> R.string.tour_welcome_title
                WelcomeTourSlide.SETUP -> R.string.tour_setup_title
                WelcomeTourSlide.CONTROLLER -> R.string.tour_controller_title
                WelcomeTourSlide.DUAL_SCREEN -> R.string.tour_dual_title
                WelcomeTourSlide.POCKET_HUB -> R.string.tour_pocket_hub_title
                WelcomeTourSlide.READY -> R.string.tour_ready_title
            }
            Text(
                stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        content = { idx ->
            val slide = slides.getOrElse(idx) { WelcomeTourSlide.READY }
            val bodyRes = when (slide) {
                WelcomeTourSlide.WELCOME -> R.string.tour_welcome_body
                WelcomeTourSlide.SETUP -> if (isDualScreen) R.string.tour_setup_body_dual else R.string.tour_setup_body_single
                WelcomeTourSlide.CONTROLLER -> R.string.tour_controller_body
                WelcomeTourSlide.DUAL_SCREEN -> R.string.tour_dual_combined_body
                WelcomeTourSlide.POCKET_HUB -> R.string.tour_pocket_hub_body
                WelcomeTourSlide.READY -> R.string.tour_ready_body
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (slide) {
                    WelcomeTourSlide.SETUP -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (defaultEnabled) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.tour_default_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            } else {
                                Button(
                                    modifier = Modifier.weight(1f).focusProperties { canFocus = false },
                                    onClick = onDefaultHome
                                ) {
                                    if (!isPhone) {
                                        TourKeyBadge(stringResource(R.string.gamepad_btn_y))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(stringResource(R.string.settings_choose_default_launcher), maxLines = 1)
                                }
                            }
                            if (accessibilityEnabled) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.tour_accessibility_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            } else {
                                FilledTonalButton(
                                    modifier = Modifier.weight(1f).focusProperties { canFocus = false },
                                    onClick = onAccessibility
                                ) {
                                    if (defaultEnabled && !isPhone) {
                                        TourKeyBadge(stringResource(R.string.gamepad_btn_y))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(stringResource(R.string.accessibility_dialog_confirm), maxLines = 1)
                                }
                            }
                        }
                        TourToggle(
                            title = stringResource(R.string.settings_animations_title),
                            checked = prefs.animationsEnabled,
                            showBadge = !isPhone && defaultEnabled && accessibilityEnabled,
                            onCheckedChange = { LauncherSettings.setAnimationsEnabled(context, it) }
                        )
                    }
                    WelcomeTourSlide.CONTROLLER -> {
                        TourToggle(
                            title = stringResource(R.string.settings_gamepad_hints),
                            checked = prefs.primary.contextualGamepadHintsEnabled,
                            showBadge = !isPhone,
                            onCheckedChange = { enabled ->
                                LauncherSettings.updateScreenSettings(context, false) {
                                    it.copy(contextualGamepadHintsEnabled = enabled)
                                }
                            }
                        )
                    }
                    WelcomeTourSlide.DUAL_SCREEN -> {
                        TourToggle(
                            title = stringResource(R.string.tour_swap_toggle),
                            checked = prefs.screenSwapEnabled,
                            enabled = accessibilityEnabled,
                            showBadge = !isPhone,
                            badgeLabel = stringResource(R.string.gamepad_btn_y),
                            onCheckedChange = { LauncherSettings.setScreenSwapEnabled(context, it) }
                        )
                        if (!accessibilityEnabled) {
                            Text(
                                stringResource(R.string.tour_swap_accessibility_needed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TourToggle(
                            title = stringResource(R.string.settings_bottom_screen_tools),
                            checked = prefs.bottomScreenToolsEnabled,
                            showBadge = !isPhone,
                            badgeLabel = stringResource(R.string.gamepad_btn_r1),
                            onCheckedChange = { LauncherSettings.setBottomScreenToolsEnabled(context, it) }
                        )
                    }
                    WelcomeTourSlide.POCKET_HUB -> {
                        TourToggle(
                            title = stringResource(R.string.settings_pocket_hub_enable),
                            checked = prefs.gameHubEnabled,
                            showBadge = !isPhone,
                            onCheckedChange = { LauncherSettings.setGameHubEnabled(context, it) }
                        )
                    }
                    WelcomeTourSlide.READY -> {
                        Text(
                            stringResource(R.string.tour_home_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            stringResource(R.string.tour_ready_revisit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> Unit
                }
            }
        },
        footer = {
            TourAction(stringResource(R.string.gamepad_btn_x), stringResource(R.string.tour_skip), showBadge = !isPhone, onClick = onFinish)
            if (page > 0) TourAction(stringResource(R.string.gamepad_btn_b), stringResource(R.string.tour_back), showBadge = !isPhone) { page-- }
            TourAction(
                stringResource(R.string.gamepad_btn_a),
                stringResource(if (page == lastPage) R.string.tour_finish else R.string.tour_next),
                primary = true,
                showBadge = !isPhone
            ) {
                if (page == lastPage) onFinish() else page++
            }
        }
    )
}

@Composable
internal fun TourKeyBadge(label: String, enabled: Boolean = true) {
    val alpha = if (enabled) 1f else 0.38f
    Box(
        Modifier
            .height(24.dp)
            .widthIn(min = 24.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f * alpha), CircleShape)
            .padding(horizontal = if (label.length > 1) 6.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = LocalContentColor.current.copy(alpha = alpha),
            maxLines = 1
        )
    }
}

@Composable
internal fun TourAction(key: String, label: String, primary: Boolean = false, showBadge: Boolean = true, onClick: () -> Unit) {
    val modifier = Modifier.focusProperties { canFocus = false }
    if (primary) {
        Button(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp)) {
            if (showBadge) { TourKeyBadge(key); Spacer(Modifier.width(6.dp)) }
            Text(label, maxLines = 1)
        }
    } else {
        TextButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 8.dp)) {
            if (showBadge) { TourKeyBadge(key); Spacer(Modifier.width(6.dp)) }
            Text(label, maxLines = 1)
        }
    }
}

@Composable
internal fun TourToggle(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    showBadge: Boolean = true,
    badgeLabel: String = stringResource(R.string.gamepad_btn_y),
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showBadge) TourKeyBadge(badgeLabel, enabled = enabled)
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled, modifier = Modifier.focusProperties { canFocus = false })
    }
}
