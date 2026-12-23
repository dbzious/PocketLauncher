package com.pocketlauncher.ui.settings

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.IconPackInfo
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadCommand
import com.pocketlauncher.input.GamepadInputCapture
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import com.pocketlauncher.ui.components.fadingVerticalScroll
import kotlinx.coroutines.delay

/** Hosts modal dialogs opened from [SettingsScreen] to keep the main screen composable compact. */
@Composable
internal fun SettingsDialogsHost(
    context: Context,
    apps: List<AppInfo>,
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    currentPage: SettingsPage,
    isDualScreenActive: Boolean,
    syncActive: Boolean,
    activeTargetSecondary: Boolean,
    installedPacks: List<IconPackInfo>,
    packVersion: Int,
    materialBgColor: Int,
    showEditCategoriesDialog: Boolean,
    onDismissEditCategories: () -> Unit,
    showHiddenAppsDialog: Boolean,
    onDismissHiddenApps: () -> Unit,
    confirmResetSection: Boolean,
    onDismissResetSection: () -> Unit,
    showGamepadLegendDialog: Boolean,
    onDismissGamepadLegend: () -> Unit,
    showButtonMappingDialog: Boolean,
    onDismissButtonMapping: () -> Unit,
    confirmClearMappings: Boolean,
    onOpenClearMappings: () -> Unit,
    onDismissClearMappings: () -> Unit,
    confirmResetMappings: Boolean,
    onOpenResetMappings: () -> Unit,
    onDismissResetMappings: () -> Unit,
    editingButtonSlot: Pair<GamepadButton, Boolean>?,
    onEditButtonSlot: (Pair<GamepadButton, Boolean>?) -> Unit,
    reassignedNotice: Triple<GamepadCommand, GamepadButton, Boolean>?,
    onReassignedNotice: (Triple<GamepadCommand, GamepadButton, Boolean>?) -> Unit,
    showSwapComboDialog: Boolean,
    onDismissSwapCombo: () -> Unit,
    confirmResetSwapCombo: Boolean,
    onOpenResetSwapCombo: () -> Unit,
    onDismissResetSwapCombo: () -> Unit,
    showIconPackDialog: Boolean,
    onDismissIconPack: () -> Unit,
    shortcutPickerTarget: String?,
    onDismissShortcutPicker: () -> Unit,
    pendingSyncEdit: Pair<Boolean, (ScreenSettings) -> ScreenSettings>?,
    onDismissPendingSyncEdit: () -> Unit,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, transform: (ScreenSettings) -> ScreenSettings) -> Unit,
    onUpdateScreenSettings: (isSecondary: Boolean, (ScreenSettings) -> ScreenSettings) -> Unit
) {
    if (showEditCategoriesDialog) {
        EditCategoriesDialog(
            prefs = prefs,
            screenSettings = screenSettings,
            syncActive = syncActive,
            applySetting = applySetting,
            onDismiss = onDismissEditCategories
        )
    }

    if (showHiddenAppsDialog) {
        HiddenAppsDialog(
            apps = apps,
            screenSettings = screenSettings,
            activeTargetSecondary = activeTargetSecondary,
            packVersion = packVersion,
            materialBgColor = materialBgColor,
            onUpdateScreenSettings = onUpdateScreenSettings,
            onDismiss = onDismissHiddenApps
        )
    }

    if (confirmResetSection) {
        CompactDialog(
            onDismissRequest = onDismissResetSection,
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            content = {
                Text(
                    stringResource(
                        if (currentPage == SettingsPage.SYSTEM) R.string.settings_reset_everything_confirm
                        else R.string.settings_reset_section_confirm
                    )
                )
            },
            footer = {
                CompactDialogButton(onClick = onDismissResetSection) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(onClick = {
                    onDismissResetSection()
                    if (currentPage == SettingsPage.SYSTEM) LauncherSettings.resetAll(context)
                    else LauncherSettings.resetSection(context, currentPage.name, activeTargetSecondary)
                }) {
                    Text(stringResource(R.string.action_reset))
                }
            }
        )
    }

    if (showGamepadLegendDialog) {
        GamepadLegendDialog(
            prefs = prefs,
            isDualScreenActive = isDualScreenActive,
            onDismiss = onDismissGamepadLegend
        )
    }

    if (showButtonMappingDialog) {
        ButtonMappingDialog(
            prefs = prefs,
            onEditSlot = { onEditButtonSlot(it) },
            onClearAll = onOpenClearMappings,
            onResetDefaults = onOpenResetMappings,
            onDismiss = onDismissButtonMapping
        )
    }

    if (confirmClearMappings) {
        ConfirmMappingsActionDialog(
            titleRes = R.string.gamepad_clear_confirm_title,
            messageRes = R.string.gamepad_clear_confirm_message,
            confirmRes = R.string.gamepad_clear_all,
            onConfirm = {
                LauncherSettings.clearAllGamepadBindings(context)
                onDismissClearMappings()
            },
            onDismiss = onDismissClearMappings
        )
    }

    if (confirmResetMappings) {
        ConfirmMappingsActionDialog(
            titleRes = R.string.gamepad_reset_confirm_title,
            messageRes = R.string.gamepad_reset_confirm_message,
            confirmRes = R.string.gamepad_reset_defaults,
            onConfirm = {
                LauncherSettings.resetGamepadBindings(context)
                onDismissResetMappings()
            },
            onDismiss = onDismissResetMappings
        )
    }

    editingButtonSlot?.let { (btn, isLong) ->
        EditButtonSlotDialog(
            context = context,
            prefs = prefs,
            btn = btn,
            isLong = isLong,
            isDualScreenActive = isDualScreenActive,
            onReassigned = onReassignedNotice,
            onDismiss = { onEditButtonSlot(null) }
        )
    }

    reassignedNotice?.let { (cmd, prevBtn, prevIsLong) ->
        ReassignedNoticeDialog(
            cmd = cmd,
            prevBtn = prevBtn,
            prevIsLong = prevIsLong,
            onDismiss = { onReassignedNotice(null) }
        )
    }

    if (showSwapComboDialog) {
        SwapComboCaptureDialog(
            context = context,
            onOpenReset = onOpenResetSwapCombo,
            onDismiss = onDismissSwapCombo
        )
    }

    if (confirmResetSwapCombo) {
        CompactDialog(
            onDismissRequest = onDismissResetSwapCombo,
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
                CompactDialogButton(onClick = onDismissResetSwapCombo) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        LauncherSettings.setSwapCombo(
                            context,
                            GamepadButton.START,
                            GamepadButton.SELECT
                        )
                        onDismissResetSwapCombo()
                        onDismissSwapCombo()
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
                applySetting(packDiff, false) {
                    it.copy(iconPackPackage = pkg)
                }
                onDismissIconPack()
            },
            onDismiss = onDismissIconPack
        )
    }

    shortcutPickerTarget?.let { target ->
        ShortcutAppPickerDialog(
            context = context,
            apps = apps,
            prefs = prefs,
            target = target,
            onDismiss = onDismissShortcutPicker
        )
    }

    pendingSyncEdit?.let { (affectsLayout, transform) ->
        CompactDialog(
            onDismissRequest = onDismissPendingSyncEdit,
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
                CompactDialogButton(onClick = onDismissPendingSyncEdit) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        onUpdateScreenSettings(activeTargetSecondary, transform)
                        onDismissPendingSyncEdit()
                    }
                ) {
                    Text(stringResource(R.string.action_apply_both))
                }
            }
        )
    }
}

@Composable
private fun EditCategoriesDialog(
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    syncActive: Boolean,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, transform: (ScreenSettings) -> ScreenSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val hiddenCatsDiff = syncActive && (
        prefs.primary.hiddenCategories != prefs.secondary.hiddenCategories ||
            prefs.primary.categoryOrder != prefs.secondary.categoryOrder
        )
    val initialOrder = remember(screenSettings.categoryOrder) {
        (screenSettings.categoryOrder + AppCategory.entries).distinct()
    }
    var localOrder by remember { mutableStateOf(initialOrder) }
    val latestOrder by rememberUpdatedState(localOrder)
    var draggingCategory by remember { mutableStateOf<AppCategory?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val rowStepPx = with(density) { 48.dp.toPx() }

    LaunchedEffect(initialOrder, draggingCategory) {
        if (draggingCategory == null) {
            localOrder = initialOrder
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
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
                modifier = Modifier.fadingVerticalScroll(enabled = draggingCategory == null),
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
                                    applySetting(hiddenCatsDiff, false) { current ->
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
                                    applySetting(hiddenCatsDiff, false) { current ->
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
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    } else if (dragOffsetY < -rowStepPx * 0.55f && currentIdx > 0) {
                                                        val mutable = order.toMutableList()
                                                        val moved = mutable.removeAt(currentIdx)
                                                        mutable.add(currentIdx - 1, moved)
                                                        localOrder = mutable
                                                        dragOffsetY += rowStepPx
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    }
                                                }
                                            }
                                            val finalOrder = latestOrder
                                            draggingCategory = null
                                            dragOffsetY = 0f
                                            if (completed) {
                                                applySetting(hiddenCatsDiff, false) { current ->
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
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}

@Composable
private fun HiddenAppsDialog(
    apps: List<AppInfo>,
    screenSettings: ScreenSettings,
    activeTargetSecondary: Boolean,
    packVersion: Int,
    materialBgColor: Int,
    onUpdateScreenSettings: (isSecondary: Boolean, (ScreenSettings) -> ScreenSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHiddenSnapshot = remember(activeTargetSecondary) {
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
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.settings_hidden_apps_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        content = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}

@Composable
private fun GamepadLegendDialog(
    prefs: LauncherPrefs,
    isDualScreenActive: Boolean,
    onDismiss: () -> Unit
) {
    val dpadKeyLabel = stringResource(R.string.legend_key_dpad)
    val dpadDescLabel = stringResource(R.string.legend_desc_dpad)
    val legendPairs = mutableListOf(dpadKeyLabel to dpadDescLabel)
    GamepadButton.remappableEntries.forEach { btn ->
        val btnLabel = stringResource(btn.labelRes)
        val shortCmd = prefs.gamepadShortBindings[btn] ?: GamepadCommand.NONE
        if (shortCmd != GamepadCommand.NONE && (!shortCmd.dualScreenOnly || isDualScreenActive)) {
            legendPairs += btnLabel to stringResource(shortCmd.labelRes)
        }
        val longCmd = prefs.gamepadLongBindings[btn] ?: GamepadCommand.NONE
        if (longCmd != GamepadCommand.NONE && (!longCmd.dualScreenOnly || isDualScreenActive)) {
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
        onDismissRequest = onDismiss,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (index % 2 == 0) MaterialTheme.colorScheme.surfaceContainerHigh
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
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
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}

@Composable
private fun ButtonMappingDialog(
    prefs: LauncherPrefs,
    onEditSlot: (Pair<GamepadButton, Boolean>) -> Unit,
    onClearAll: () -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val mappingMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.84f)
        .coerceAtLeast(260f).dp
    CompactDialog(
        onDismissRequest = onDismiss,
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
                items(GamepadButton.remappableEntries, key = { it.name }) { btn ->
                    val shortCmd = prefs.gamepadShortBindings[btn] ?: GamepadCommand.NONE
                    val longCmd = prefs.gamepadLongBindings[btn] ?: GamepadCommand.NONE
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
                                ButtonMappingSlotRow(
                                    labelRes = R.string.gamepad_short_press,
                                    cmd = shortCmd,
                                    onClick = { onEditSlot(btn to false) }
                                )
                                ButtonMappingSlotRow(
                                    labelRes = R.string.gamepad_long_press,
                                    cmd = longCmd,
                                    onClick = { onEditSlot(btn to true) }
                                )
                            }
                        }
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onClearAll) {
                Text(stringResource(R.string.gamepad_clear_all))
            }
            CompactDialogButton(onClick = onResetDefaults) {
                Text(stringResource(R.string.gamepad_reset_defaults))
            }
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}

@Composable
private fun ButtonMappingSlotRow(
    labelRes: Int,
    cmd: GamepadCommand,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = stringResource(cmd.labelRes),
            style = MaterialTheme.typography.bodySmall,
            color = if (cmd == GamepadCommand.NONE) {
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

@Composable
private fun ConfirmMappingsActionDialog(
    titleRes: Int,
    messageRes: Int,
    confirmRes: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 400.dp,
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        content = {
            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
            CompactDialogButton(onClick = onConfirm) {
                Text(stringResource(confirmRes))
            }
        }
    )
}

@Composable
private fun EditButtonSlotDialog(
    context: Context,
    prefs: LauncherPrefs,
    btn: GamepadButton,
    isLong: Boolean,
    isDualScreenActive: Boolean,
    onReassigned: (Triple<GamepadCommand, GamepadButton, Boolean>) -> Unit,
    onDismiss: () -> Unit
) {
    val currentCmd = if (isLong) {
        prefs.gamepadLongBindings[btn] ?: GamepadCommand.NONE
    } else {
        prefs.gamepadShortBindings[btn] ?: GamepadCommand.NONE
    }
    val slotLabel = if (isLong) {
        stringResource(R.string.gamepad_hold_fmt, stringResource(btn.labelRes))
    } else {
        "${stringResource(btn.labelRes)} · ${stringResource(R.string.gamepad_short_press)}"
    }
    CompactDialog(
        onDismissRequest = onDismiss,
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
            val hubEnabled = LauncherSettings.prefs.value.gameHubEnabled
            val availableCommands = GamepadCommand.entries.filter {
                it.isUserAssignable &&
                    (!it.dualScreenOnly || isDualScreenActive) &&
                    (hubEnabled || it != GamepadCommand.OPEN_POCKET_HUB)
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
                                val prev = LauncherSettings.setGamepadBindingWithConflictCheck(
                                    context = context,
                                    button = btn,
                                    isLongPress = isLong,
                                    command = cmd
                                )
                                onDismiss()
                                if (prev != null) {
                                    onReassigned(Triple(cmd, prev.first, prev.second))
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
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ReassignedNoticeDialog(
    cmd: GamepadCommand,
    prevBtn: GamepadButton,
    prevIsLong: Boolean,
    onDismiss: () -> Unit
) {
    val prevBtnLabel = stringResource(prevBtn.labelRes)
    val prevSlotText = if (prevIsLong) {
        stringResource(R.string.gamepad_hold_fmt, prevBtnLabel)
    } else {
        "$prevBtnLabel (${stringResource(R.string.gamepad_short_press)})"
    }
    CompactDialog(
        onDismissRequest = onDismiss,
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
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done))
            }
        }
    )
}

@Composable
private fun SwapComboCaptureDialog(
    context: Context,
    onOpenReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var heldButtons by remember { mutableStateOf<List<GamepadButton>>(emptyList()) }
    var holdProgress by remember { mutableStateOf(0f) }
    val captureFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        captureFocusRequester.requestFocus()
    }

    DisposableEffect(Unit) {
        GamepadInputCapture.isCapturingSwapCombo = true
        GamepadInputCapture.listener = { btn, pressed ->
            heldButtons = if (pressed) {
                if (btn in heldButtons) heldButtons else heldButtons + btn
            } else {
                heldButtons - btn
            }
        }
        onDispose {
            GamepadInputCapture.isCapturingSwapCombo = false
            GamepadInputCapture.listener = null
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
            LauncherSettings.setSwapCombo(
                context = context,
                first = activePair.first,
                second = activePair.second
            )
            onDismiss()
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .focusRequester(captureFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                val btn = GamepadButton.fromKeyCode(native.keyCode)
                if (btn != null) {
                    when (native.action) {
                        KeyEvent.ACTION_DOWN -> {
                            if (native.repeatCount == 0 && btn !in heldButtons) {
                                heldButtons = heldButtons + btn
                            }
                            true
                        }
                        KeyEvent.ACTION_UP -> {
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
            CompactDialogButton(onClick = onOpenReset) {
                Text(stringResource(R.string.gamepad_reset_defaults))
            }
            CompactDialogButton(
                onClick = {
                    LauncherSettings.setSwapCombo(context, null, null)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.action_disable))
            }
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ShortcutAppPickerDialog(
    context: Context,
    apps: List<AppInfo>,
    prefs: LauncherPrefs,
    target: String,
    onDismiss: () -> Unit
) {
    val selectedKey = if (target == "R3") prefs.r3ShortcutComponent else prefs.l3ShortcutComponent
    val titleRes = if (target == "R3") R.string.settings_r3_shortcut else R.string.settings_l3_shortcut
    CompactDialog(
        onDismissRequest = onDismiss,
        maxHeight = 500.dp,
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        content = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                item(key = "__none__") {
                    val isSelected = selectedKey == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (target == "R3") {
                                    LauncherSettings.setR3ShortcutComponent(context, null)
                                } else {
                                    LauncherSettings.setL3ShortcutComponent(context, null)
                                }
                                onDismiss()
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
                                    LauncherSettings.setR3ShortcutComponent(context, app.componentKey)
                                } else {
                                    LauncherSettings.setL3ShortcutComponent(context, app.componentKey)
                                }
                                onDismiss()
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
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
