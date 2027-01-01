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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Warning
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

@Composable
internal fun SettingsMainPage(
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    isDualScreenActive: Boolean,
    selectedPackLabel: String,
    onSelectPage: (SettingsPage) -> Unit
) {
    SettingsCard {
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
            focusKey = SettingsPage.HOME,
            onClick = { onSelectPage(SettingsPage.HOME) }
        )
        SectionDivider()
        SettingsCategoryRow(
            icon = Icons.Rounded.Apps,
            iconBg = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            title = stringResource(R.string.settings_drawer_title),
            subtitle = stringResource(R.string.settings_drawer_subtitle, screenSettings.drawerColumns),
            focusKey = SettingsPage.DRAWER,
            onClick = { onSelectPage(SettingsPage.DRAWER) }
        )
        SectionDivider()
        SettingsCategoryRow(
            icon = Icons.Rounded.Palette,
            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            title = stringResource(R.string.settings_appearance_title),
            subtitle = stringResource(R.string.settings_appearance_subtitle, selectedPackLabel),
            focusKey = SettingsPage.APPEARANCE,
            onClick = { onSelectPage(SettingsPage.APPEARANCE) }
        )
        SectionDivider()
        SettingsCategoryRow(
            icon = Icons.Rounded.Tune,
            iconBg = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            title = stringResource(R.string.settings_gestures_title),
            subtitle = stringResource(R.string.settings_gestures_subtitle),
            focusKey = SettingsPage.GESTURES,
            onClick = { onSelectPage(SettingsPage.GESTURES) }
        )
        if (prefs.deviceType != com.pocketlauncher.data.DeviceType.PHONE) {
            SectionDivider()
            SettingsCategoryRow(
                icon = Icons.Rounded.SportsEsports,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                title = stringResource(R.string.settings_controller_navigation_title),
                subtitle = stringResource(R.string.settings_controller_navigation_subtitle),
                focusKey = SettingsPage.CONTROLLER,
                onClick = { onSelectPage(SettingsPage.CONTROLLER) }
            )
        }
        if (isDualScreenActive) {
            SectionDivider()
            val hubIconTint = MaterialTheme.colorScheme.onTertiaryContainer
            val hubIconBg = MaterialTheme.colorScheme.tertiaryContainer
            SettingsCategoryRow(
                icon = Icons.Rounded.AutoAwesome,
                iconBg = hubIconBg,
                iconTint = hubIconTint,
                title = stringResource(R.string.settings_bottom_hub_title),
                subtitle = stringResource(R.string.settings_bottom_hub_subtitle),
                focusKey = SettingsPage.BOTTOM_HUB,
                iconContent = {
                    Box(
                        modifier = Modifier.size(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawRoundRect(
                                color = hubIconTint.copy(alpha = 0.78f),
                                topLeft = androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.06f),
                                size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.38f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                            )
                            drawRoundRect(
                                color = hubIconTint,
                                topLeft = androidx.compose.ui.geometry.Offset(w * 0.21f, h * 0.54f),
                                size = androidx.compose.ui.geometry.Size(w * 0.58f, h * 0.40f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = hubIconBg,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(y = 5.3.dp)
                                .size(9.dp)
                        )
                    }
                },
                onClick = { onSelectPage(SettingsPage.BOTTOM_HUB) }
            )
        }
        SectionDivider()
        SettingsCategoryRow(
            icon = Icons.Rounded.VideogameAsset,
            iconBg = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            title = stringResource(R.string.settings_game_hub_title),
            subtitle = stringResource(R.string.settings_game_hub_subtitle),
            focusKey = SettingsPage.GAME_HUB,
            onClick = { onSelectPage(SettingsPage.GAME_HUB) }
        )
        SectionDivider()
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
            focusKey = SettingsPage.SYSTEM,
            onClick = { onSelectPage(SettingsPage.SYSTEM) }
        )
    }
}

@Composable
internal fun SettingsGesturesPage(
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    isDualScreenActive: Boolean,
    syncActive: Boolean,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, transform: (ScreenSettings) -> ScreenSettings) -> Unit
) {
    if (isDualScreenActive) SettingsCard {
        Text(stringResource(R.string.settings_section_icon_gestures), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        val iconDiff = syncActive && prefs.primary.iconSwipeGesturesEnabled != prefs.secondary.iconSwipeGesturesEnabled
        DifferingSettingWrapper(isDiffering = iconDiff) {
            SwitchRow(
                title = stringResource(R.string.settings_icon_swipe_gestures),
                subtitle = stringResource(R.string.settings_icon_swipe_gestures_sub),
                checked = screenSettings.iconSwipeGesturesEnabled,
                onCheckedChange = { enabled -> applySetting(iconDiff, false) { it.copy(iconSwipeGesturesEnabled = enabled) } }
            )
        }
        SectionDivider()
        val pairDiff = syncActive && prefs.primary.pairSwipeGesturesEnabled != prefs.secondary.pairSwipeGesturesEnabled
        DifferingSettingWrapper(isDiffering = pairDiff) {
            SwitchRow(
                title = stringResource(R.string.settings_pair_swipe_gestures),
                subtitle = stringResource(R.string.settings_pair_swipe_gestures_sub),
                checked = screenSettings.pairSwipeGesturesEnabled,
                onCheckedChange = { enabled -> applySetting(pairDiff, false) { it.copy(pairSwipeGesturesEnabled = enabled) } }
            )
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
                            com.pocketlauncher.data.SwipeDownAction.entries
                                .filter { prefs.gameHubEnabled || it != com.pocketlauncher.data.SwipeDownAction.POCKET_HUB }
                                .forEach { action ->
                                DropdownMenuItem(text = { Text(stringResource(action.labelRes)) }, onClick = {
                                    applySetting(actionDiff, false) { current ->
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

@Composable
internal fun SettingsBottomHubPage(
    context: android.content.Context,
    prefs: LauncherPrefs
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var serviceActive by remember {
        mutableStateOf(com.pocketlauncher.service.SecondaryHomeAccessibilityService.isAvailable())
    }
    var mediaAccessActive by remember {
        mutableStateOf(com.pocketlauncher.service.BottomHubMediaListenerService.isNotificationAccessEnabled(context))
    }
    var brightnessAccessActive by remember {
        mutableStateOf(Settings.System.canWrite(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                serviceActive = com.pocketlauncher.service.SecondaryHomeAccessibilityService.isAvailable()
                mediaAccessActive = com.pocketlauncher.service.BottomHubMediaListenerService.isNotificationAccessEnabled(context)
                brightnessAccessActive = Settings.System.canWrite(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCard {
            SwitchRow(
                title = stringResource(R.string.settings_bottom_screen_tools),
                subtitle = stringResource(R.string.settings_bottom_screen_tools_sub),
                checked = prefs.bottomScreenToolsEnabled,
                onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setBottomScreenToolsEnabled(context, it) }
            )
            SectionDivider()
            SwitchRow(
                title = stringResource(R.string.settings_hide_dock_in_bottom_hub),
                subtitle = stringResource(R.string.settings_hide_dock_in_bottom_hub_sub),
                checked = prefs.hideDockInBottomHub,
                enabled = prefs.bottomScreenToolsEnabled,
                onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setHideDockInBottomHub(context, it) }
            )
        }

        SettingsCard {
            Text(
                text = stringResource(R.string.tools_tab_trackpad),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsFocusable(
                        onLeft = {
                            com.pocketlauncher.data.LauncherSettings.setTrackpadSensitivity(
                                context,
                                (prefs.trackpadSensitivity - 0.15f).coerceAtLeast(0.8f)
                            )
                        },
                        onRight = {
                            com.pocketlauncher.data.LauncherSettings.setTrackpadSensitivity(
                                context,
                                (prefs.trackpadSensitivity + 0.15f).coerceAtMost(3.0f)
                            )
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_trackpad_sensitivity),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(prefs.trackpadSensitivity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = prefs.trackpadSensitivity,
                    onValueChange = { com.pocketlauncher.data.LauncherSettings.setTrackpadSensitivity(context, it) },
                    valueRange = 0.8f..3.0f
                )
            }
            SectionDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsFocusable(
                        onLeft = {
                            com.pocketlauncher.data.LauncherSettings.setTrackpadScrollSensitivity(
                                context,
                                (prefs.trackpadScrollSensitivity - 0.15f).coerceAtLeast(0.4f)
                            )
                        },
                        onRight = {
                            com.pocketlauncher.data.LauncherSettings.setTrackpadScrollSensitivity(
                                context,
                                (prefs.trackpadScrollSensitivity + 0.15f).coerceAtMost(2.5f)
                            )
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_trackpad_scroll_sensitivity),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(prefs.trackpadScrollSensitivity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = prefs.trackpadScrollSensitivity,
                    onValueChange = { com.pocketlauncher.data.LauncherSettings.setTrackpadScrollSensitivity(context, it) },
                    valueRange = 0.4f..2.5f
                )
            }
            SectionDivider()
            SwitchRow(
                title = stringResource(R.string.settings_trackpad_invert_scroll),
                subtitle = stringResource(R.string.settings_trackpad_invert_scroll_sub),
                checked = prefs.trackpadInvertScroll,
                onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setTrackpadInvertScroll(context, it) }
            )
            SectionDivider()
            SwitchRow(
                title = stringResource(R.string.settings_trackpad_haptic),
                subtitle = stringResource(R.string.settings_trackpad_haptic_sub),
                checked = prefs.trackpadHapticEnabled,
                onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setTrackpadHapticEnabled(context, it) }
            )
        }

        val enabledTabs = prefs.enabledBottomHubTabs
        val orderedTabs = com.pocketlauncher.data.LauncherSettings.normalizeBottomHubOrder(prefs.bottomHubTabOrder)
        SettingsCard {
            Text(
                text = stringResource(R.string.settings_bottom_hub_panels_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            orderedTabs.forEachIndexed { idx, tabKey ->
                if (idx > 0) SectionDivider()
                val (icon, titleRes, descRes) = when (tabKey) {
                    "TRACKPAD" -> Triple(Icons.Rounded.Mouse, R.string.tools_tab_trackpad, R.string.settings_bottom_hub_panel_trackpad_desc)
                    "MEDIA" -> Triple(Icons.Rounded.MusicNote, R.string.tools_tab_media, R.string.settings_bottom_hub_panel_media_desc)
                    "NOTES" -> Triple(Icons.Rounded.EditNote, R.string.tools_tab_notes, R.string.settings_bottom_hub_panel_notes_desc)
                    "STOPWATCH" -> Triple(Icons.Rounded.Timer, R.string.tools_tab_stopwatch, R.string.settings_bottom_hub_panel_stopwatch_desc)
                    else -> Triple(Icons.Rounded.Tune, R.string.tools_tab_system, R.string.settings_bottom_hub_panel_system_desc)
                }
                val isChecked = tabKey in enabledTabs
                BottomHubPanelToggleRow(
                    icon = icon,
                    title = stringResource(titleRes),
                    description = stringResource(descRes),
                    checked = isChecked,
                    enabled = enabledTabs.size > 1 || !isChecked,
                    isDefault = prefs.bottomHubDefaultTab == tabKey,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < orderedTabs.lastIndex,
                    onSetDefault = {
                        if (isChecked) com.pocketlauncher.data.LauncherSettings.setBottomHubDefaultTab(context, tabKey)
                    },
                    onMoveUp = { com.pocketlauncher.data.LauncherSettings.moveBottomHubTab(context, tabKey, -1) },
                    onMoveDown = { com.pocketlauncher.data.LauncherSettings.moveBottomHubTab(context, tabKey, 1) },
                    onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setBottomHubTabEnabled(context, tabKey, it) }
                )
            }
        }

        SettingsCard {
            Text(
                text = stringResource(R.string.settings_bottom_hub_permissions_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            BottomHubPermissionRow(
                title = stringResource(
                    if (serviceActive) R.string.settings_accessibility_status_active
                    else R.string.settings_accessibility_status_inactive
                ),
                description = stringResource(R.string.tools_accessibility_body),
                isGranted = serviceActive,
                buttonLabel = stringResource(R.string.tools_accessibility_open),
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
            SectionDivider()
            BottomHubPermissionRow(
                title = stringResource(
                    if (mediaAccessActive) R.string.settings_bottom_hub_media_active
                    else R.string.settings_bottom_hub_media_inactive
                ),
                description = stringResource(R.string.settings_bottom_hub_media_desc),
                isGranted = mediaAccessActive,
                buttonLabel = stringResource(R.string.settings_bottom_hub_grant),
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
            SectionDivider()
            BottomHubPermissionRow(
                title = stringResource(
                    if (brightnessAccessActive) R.string.settings_bottom_hub_brightness_active
                    else R.string.settings_bottom_hub_brightness_inactive
                ),
                description = stringResource(R.string.settings_bottom_hub_brightness_desc),
                isGranted = brightnessAccessActive,
                buttonLabel = stringResource(R.string.settings_bottom_hub_grant),
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                android.net.Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun BottomHubPermissionRow(
    title: String,
    description: String,
    isGranted: Boolean,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (!isGranted) {
                    Modifier
                        .settingsFocusable(onActivate = onAction)
                        .clickable(onClick = onAction)
                } else Modifier
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!isGranted) {
            OutlinedButton(onClick = onAction) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun BottomHubPanelToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    isDefault: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onSetDefault: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val toggle = {
        if (enabled) onCheckedChange(!checked)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .settingsFocusable(
                onActivate = toggle,
                onLeft = { if (enabled && checked) onCheckedChange(false) },
                onRight = { if (enabled && !checked) onCheckedChange(true) }
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = toggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onSetDefault,
            enabled = checked,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(R.string.settings_bottom_hub_default_panel),
                tint = if (isDefault && checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.settings_bottom_hub_move_up),
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.settings_bottom_hub_move_down),
                modifier = Modifier.size(18.dp)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled
        )
    }
}

@Composable
internal fun SettingsControllerPage(
    context: android.content.Context,
    apps: List<AppInfo>,
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    isDualScreenActive: Boolean,
    syncActive: Boolean,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, transform: (ScreenSettings) -> ScreenSettings) -> Unit,
    onOpenButtonMapping: () -> Unit,
    onOpenGamepadLegend: () -> Unit,
    onOpenSwapCombo: () -> Unit,
    onOpenShortcutPicker: (String) -> Unit
) {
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
                                IconButton(onClick = { onOpenGamepadLegend() }) {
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
                                        onCheckedChange = { show -> applySetting(hintsDiffer, false) { it.copy(contextualGamepadHintsEnabled = show) } }
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsFocusable(onActivate = { onOpenButtonMapping() })
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenButtonMapping() }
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
                                        .settingsFocusable(onActivate = { onOpenSwapCombo() })
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenSwapCombo() }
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
                                    .settingsFocusable(onActivate = { onOpenShortcutPicker("R3") })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenShortcutPicker("R3") }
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
                                com.pocketlauncher.ui.components.ExpressiveSegmentedControl(
                                    options = listOf(false to topScreenLabel, true to bottomScreenLabel),
                                    selected = prefs.r3ShortcutSecondary,
                                    onSelect = { com.pocketlauncher.data.LauncherSettings.setR3ShortcutSecondary(context, it) },
                                    modifier = Modifier.settingsFocusable(
                                        onLeft = { com.pocketlauncher.data.LauncherSettings.setR3ShortcutSecondary(context, false) },
                                        onRight = { com.pocketlauncher.data.LauncherSettings.setR3ShortcutSecondary(context, true) }
                                    )
                                )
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
                                    .settingsFocusable(onActivate = { onOpenShortcutPicker("L3") })
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenShortcutPicker("L3") }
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
                                com.pocketlauncher.ui.components.ExpressiveSegmentedControl(
                                    options = listOf(false to topScreenLabel, true to bottomScreenLabel),
                                    selected = prefs.l3ShortcutSecondary,
                                    onSelect = { com.pocketlauncher.data.LauncherSettings.setL3ShortcutSecondary(context, it) },
                                    modifier = Modifier.settingsFocusable(
                                        onLeft = { com.pocketlauncher.data.LauncherSettings.setL3ShortcutSecondary(context, false) },
                                        onRight = { com.pocketlauncher.data.LauncherSettings.setL3ShortcutSecondary(context, true) }
                                    )
                                )
                            }
                        }

                    }
}

@Composable
internal fun SettingsSystemPage(
    context: android.content.Context,
    prefs: LauncherPrefs,
    hasHardwareDualScreen: Boolean,
    isDualScreenActive: Boolean,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    focusController: SettingsFocusController,
    onRequestExportBackup: () -> Unit
) {
                    var isCheckingUpdates by remember { mutableStateOf(false) }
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
                        SectionDivider()
                        SwitchRow(
                            title = stringResource(R.string.settings_animations_title),
                            subtitle = stringResource(R.string.settings_animations_sub),
                            checked = prefs.animationsEnabled,
                            onCheckedChange = { com.pocketlauncher.data.LauncherSettings.setAnimationsEnabled(context, it) }
                        )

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

                        val importScope = rememberCoroutineScope()
                        var pendingBackupImport by remember {
                            mutableStateOf<Pair<String, com.pocketlauncher.data.BackupManager.BackupSummary>?>(null)
                        }
                        var isRestoringBackup by remember { mutableStateOf(false) }
                        val importBackupLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.OpenDocument()
                        ) { uri ->
                            if (uri != null) {
                                importScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    val inspected = runCatching {
                                        val raw = context.contentResolver.openInputStream(uri)?.use { inp ->
                                            inp.bufferedReader(Charsets.UTF_8).readText()
                                        } ?: return@runCatching null
                                        val summary = com.pocketlauncher.data.BackupManager.inspectBackup(
                                            context.applicationContext,
                                            raw
                                        ) ?: return@runCatching null
                                        raw to summary
                                    }.getOrNull()
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        if (inspected == null) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.settings_backup_failed),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            pendingBackupImport = inspected
                                        }
                                    }
                                }
                            }
                        }

                        pendingBackupImport?.let { (rawJson, summary) ->
                            BackupImportPreviewDialog(
                                summary = summary,
                                isRestoring = isRestoringBackup,
                                onDismiss = {
                                    if (!isRestoringBackup) pendingBackupImport = null
                                },
                                onConfirm = {
                                    if (!isRestoringBackup) {
                                        isRestoringBackup = true
                                        importScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                            val result = runCatching {
                                                com.pocketlauncher.data.BackupManager.importJson(
                                                    context.applicationContext,
                                                    rawJson
                                                )
                                            }.getOrNull()
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                isRestoringBackup = false
                                                pendingBackupImport = null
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
                                    }
                                }
                            )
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
                                onClick = onRequestExportBackup,
                                modifier = Modifier
                                    .weight(1f)
                                    .settingsFocusable(
                                        onActivate = onRequestExportBackup,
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
}

@Composable
private fun BackupImportPreviewDialog(
    summary: com.pocketlauncher.data.BackupManager.BackupSummary,
    isRestoring: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var confirmFocused by remember { mutableStateOf(true) }
    val focusReq = remember { androidx.compose.ui.focus.FocusRequester() }
    val formattedDate = remember(summary.exportedAtMillis) {
        summary.exportedAtMillis?.let { millis ->
            java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.MEDIUM,
                java.text.DateFormat.SHORT
            ).format(java.util.Date(millis))
        }
    }

    LaunchedEffect(Unit) { runCatching { focusReq.requestFocus() } }

    com.pocketlauncher.ui.components.CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.settings_backup_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusReq)
                    .onPreviewKeyEvent { keyEvent ->
                        val native = keyEvent.nativeKeyEvent
                        val isDown = native.action == android.view.KeyEvent.ACTION_DOWN
                        val isUp = native.action == android.view.KeyEvent.ACTION_UP
                        when (native.keyCode) {
                            android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                if (isDown) confirmFocused = !confirmFocused
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BUTTON_A,
                            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                            android.view.KeyEvent.KEYCODE_ENTER -> {
                                if (isUp && !isRestoring) {
                                    if (confirmFocused) onConfirm() else onDismiss()
                                }
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BUTTON_B,
                            android.view.KeyEvent.KEYCODE_BACK -> {
                                if (isUp && !isRestoring) onDismiss()
                                true
                            }
                            else -> false
                        }
                    }
                    .focusable()
            ) {
                val deviceLabel = summary.sourceDevice
                    ?: stringResource(R.string.settings_backup_preview_device_unknown)
                Text(
                    text = stringResource(R.string.settings_backup_preview_device, deviceLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                val metaParts = buildList {
                    formattedDate?.let { add(stringResource(R.string.settings_backup_preview_date, it)) }
                    add(stringResource(R.string.settings_backup_preview_schema, summary.schemaVersion))
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )

                SectionDivider()

                Text(
                    text = stringResource(
                        R.string.settings_backup_preview_home_summary,
                        summary.homeAppAndShortcutCount,
                        summary.homeFolderCount,
                        summary.homeWidgetCount,
                        summary.dockItemCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface
                )
                if (summary.screenCount > 0 || summary.totalPages > 0) {
                    Text(
                        text = stringResource(
                            R.string.settings_backup_preview_screens_pages,
                            summary.screenCount,
                            summary.totalPages
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                if (summary.hasPocketHubData) {
                    Text(
                        text = stringResource(
                            R.string.settings_backup_preview_hub_summary,
                            summary.pocketHubCollectionsCount,
                            summary.pocketHubMetadataCount,
                            summary.pocketHubHiddenCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface
                    )
                    if (summary.hasActivityLog) {
                        Text(
                            text = stringResource(R.string.settings_backup_preview_hub_activity),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (summary.includesCredentials) R.string.settings_backup_preview_creds_included
                        else R.string.settings_backup_preview_creds_excluded
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.includesCredentials) colors.primary else colors.onSurfaceVariant
                )

                if (summary.needsFolderRelink) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.tertiaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.settings_backup_preview_folders_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isRestoring,
                shape = CircleShape,
                border = if (!confirmFocused) {
                    androidx.compose.foundation.BorderStroke(2.dp, colors.primary)
                } else {
                    androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConfirm,
                enabled = !isRestoring,
                shape = CircleShape,
                border = if (confirmFocused) androidx.compose.foundation.BorderStroke(2.dp, colors.onSurface) else null
            ) {
                if (isRestoring) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.onPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_backup_restoring))
                } else {
                    Text(
                        text = stringResource(R.string.settings_backup_preview_restore_btn),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    )
}
