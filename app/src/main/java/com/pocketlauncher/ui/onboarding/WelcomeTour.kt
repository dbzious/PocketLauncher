package com.pocketlauncher.ui.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.focusable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadInputHandler
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.service.SecondaryHomeAccessibilityService
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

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
    var page by rememberSaveable { mutableIntStateOf(initialPage) }
    LaunchedEffect(page) { onPageChanged(page) }
    val lastPage = if (isDualScreen) 7 else 5
    page = page.coerceIn(0, lastPage)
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
    val isDualPage = isDualScreen && page == 4
    val controllerHandler by rememberUpdatedState<(android.view.KeyEvent) -> Boolean> { event ->
        val keyCode = event.keyCode
        if (keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_B ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_X ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_Y) {
            if (event.action == android.view.KeyEvent.ACTION_UP) {
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_BUTTON_A -> if (page == lastPage) onFinish() else page++
                    android.view.KeyEvent.KEYCODE_BUTTON_B -> if (page > 0) page-- else Unit
                    android.view.KeyEvent.KEYCODE_BUTTON_X -> onFinish()
                    android.view.KeyEvent.KEYCODE_BUTTON_Y -> when {
                        page == 1 && !defaultEnabled -> onDefaultHome()
                        page == 2 && !accessibilityEnabled -> onAccessibility()
                        page == 2 && accessibilityEnabled -> LauncherSettings.setAnimationsEnabled(context, !prefs.animationsEnabled)
                        page == 3 -> LauncherSettings.updateScreenSettings(context, false) { it.copy(contextualGamepadHintsEnabled = !prefs.primary.contextualGamepadHintsEnabled) }
                        isDualPage && accessibilityEnabled -> LauncherSettings.setScreenSwapEnabled(context, !prefs.screenSwapEnabled)
                        isDualScreen && page == 5 -> LauncherSettings.setBottomScreenToolsEnabled(context, !prefs.bottomScreenToolsEnabled)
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
            Modifier.focusRequester(focusRequester).onPreviewKeyEvent { event ->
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
            }.focusable()
        },
        title = { slide ->
            val title = when {
                slide == 0 -> R.string.tour_welcome_title
                slide == 1 -> R.string.tour_default_title
                slide == 2 -> R.string.tour_accessibility_title
                slide == 3 -> R.string.tour_controller_title
                isDualScreen && slide == 4 -> R.string.tour_dual_title
                isDualScreen && slide == 5 -> R.string.tour_bottom_hub_title
                slide == lastPage -> R.string.tour_ready_title
                else -> R.string.tour_home_title
            }
            Text(stringResource(title), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        },
        content = { slide ->
            val body = when {
                slide == 0 -> R.string.tour_welcome_body
                slide == 1 -> R.string.tour_default_body
                slide == 2 -> if (isDualScreen) R.string.tour_accessibility_dual else R.string.tour_accessibility_single
                slide == 3 -> R.string.tour_controller_body
                isDualScreen && slide == 4 -> R.string.tour_dual_body
                isDualScreen && slide == 5 -> R.string.tour_bottom_hub_body
                slide == lastPage -> R.string.tour_ready_body
                else -> R.string.tour_home_body
            }
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(body), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 25.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (slide == lastPage) Text(stringResource(R.string.tour_ready_revisit), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 25.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (slide == 1 || slide == 2) {
                    val enabled = if (slide == 1) defaultEnabled else accessibilityEnabled
                    if (enabled) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.status_enabled), color = MaterialTheme.colorScheme.primary)
                    } else Button(modifier = Modifier.focusProperties { canFocus = false }, onClick = if (slide == 1) onDefaultHome else onAccessibility) {
                        TourKeyBadge(stringResource(R.string.gamepad_btn_y))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (slide == 1) R.string.settings_choose_default_launcher else R.string.accessibility_dialog_confirm))
                    }
                    if (slide == 2) {
                        Spacer(Modifier.height(10.dp))
                        TourToggle(
                            title = stringResource(R.string.settings_animations_title),
                            checked = prefs.animationsEnabled,
                            showBadge = accessibilityEnabled,
                            onCheckedChange = { LauncherSettings.setAnimationsEnabled(context, it) }
                        )
                    }
                }
                if (slide == 3) TourToggle(
                    title = stringResource(R.string.settings_gamepad_hints),
                    checked = prefs.primary.contextualGamepadHintsEnabled,
                    onCheckedChange = { enabled -> LauncherSettings.updateScreenSettings(context, false) { it.copy(contextualGamepadHintsEnabled = enabled) } }
                )
                if (isDualScreen && slide == 4) {
                    val first = prefs.swapComboFirst
                    val second = prefs.swapComboSecond
                    Text(if (first != null && second != null && first != second) stringResource(R.string.tour_swap_combo, stringResource(first.labelRes), stringResource(second.labelRes)) else stringResource(R.string.tour_swap_unassigned), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 25.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TourToggle(title = stringResource(R.string.tour_swap_toggle), checked = prefs.screenSwapEnabled, enabled = accessibilityEnabled,
                        onCheckedChange = { LauncherSettings.setScreenSwapEnabled(context, it) })
                    if (!accessibilityEnabled) Text(stringResource(R.string.tour_swap_accessibility_needed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isDualScreen && slide == 5) {
                    TourToggle(
                        title = stringResource(R.string.settings_bottom_screen_tools),
                        checked = prefs.bottomScreenToolsEnabled,
                        onCheckedChange = { LauncherSettings.setBottomScreenToolsEnabled(context, it) }
                    )
                }
            }
        },
        footer = {
            TourAction(stringResource(R.string.gamepad_btn_x), stringResource(R.string.tour_skip), onClick = onFinish)
            if (page > 0) TourAction(stringResource(R.string.gamepad_btn_b), stringResource(R.string.tour_back)) { page-- }
            TourAction(stringResource(R.string.gamepad_btn_a), stringResource(if (page == lastPage) R.string.tour_finish else R.string.tour_next), primary = true) {
                if (page == lastPage) onFinish() else page++
            }
        }
    )
}

@Composable
private fun TourKeyBadge(label: String) {
    Box(Modifier.size(24.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .14f), CircleShape), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun TourAction(key: String, label: String, primary: Boolean = false, onClick: () -> Unit) {
    val modifier = Modifier.focusProperties { canFocus = false }
    if (primary) Button(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp)) {
        TourKeyBadge(key); Spacer(Modifier.width(6.dp)); Text(label, maxLines = 1)
    } else TextButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 8.dp)) {
        TourKeyBadge(key); Spacer(Modifier.width(6.dp)); Text(label, maxLines = 1)
    }
}

@Composable
private fun TourToggle(title: String, checked: Boolean, enabled: Boolean = true, showBadge: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showBadge) TourKeyBadge(stringResource(R.string.gamepad_btn_y))
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = .38f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled, modifier = Modifier.focusProperties { canFocus = false })
    }
}
