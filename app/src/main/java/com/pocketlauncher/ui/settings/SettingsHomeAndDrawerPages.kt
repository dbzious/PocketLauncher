package com.pocketlauncher.ui.settings

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.CategoryBarPosition
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.DockStyle
import com.pocketlauncher.data.IconSizePreset
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.data.SearchBarPosition
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.ui.components.ExpressiveSegmentedControl
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SettingsHomePage(
    context: Context,
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    displayState: DisplayState,
    syncActive: Boolean,
    activeTargetSecondary: Boolean,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, update: (ScreenSettings) -> ScreenSettings) -> Unit
) {
    val configuration = LocalConfiguration.current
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
                    applySetting(colsDiff, true) {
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
                    applySetting(rowsDiff, true) {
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
                    applySetting(iconSizeDiff, false) {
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
                    applySetting(labelsDiff, false) {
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
                    applySetting(lockLayoutDiff, false) {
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
                    applySetting(dockEnabledDiff, false) {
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsFocusable(
                                onLeft = { applySetting(dockStyleDiff, false) { it.copy(dockStyle = DockStyle.CONSOLE) } },
                                onRight = { applySetting(dockStyleDiff, false) { it.copy(dockStyle = DockStyle.PHONE) } }
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.settings_dock_style), style = MaterialTheme.typography.bodyLarge)
                        ExpressiveSegmentedControl(
                            options = DockStyle.entries.map { it to stringResource(it.labelRes) },
                            selected = screenSettings.dockStyle,
                            onSelect = { style ->
                                applySetting(dockStyleDiff, false) { it.copy(dockStyle = style) }
                            }
                        )
                    }
                }
                AnimatedVisibility(visible = screenSettings.dockStyle == DockStyle.CONSOLE) {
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
                                            applySetting(dockPosDiff, false) { it.copy(dockPosition = prev) }
                                        },
                                        onRight = {
                                            val entries = DockPosition.entries
                                            val next = entries[(entries.indexOf(screenSettings.dockPosition) + 1).coerceAtMost(entries.lastIndex)]
                                            applySetting(dockPosDiff, false) { it.copy(dockPosition = next) }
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
                                ExpressiveSegmentedControl(
                                    options = DockPosition.entries.map { it to stringResource(it.shortLabelRes) },
                                    selected = screenSettings.dockPosition,
                                    onSelect = { pos ->
                                        applySetting(dockPosDiff, false) { it.copy(dockPosition = pos) }
                                    }
                                )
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
                            applySetting(dockCountDiff, false) {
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
                                    applySetting(dockAlphaDiff, false) {
                                        it.copy(dockBackgroundAlpha = 1f - nextPercentage(1f - it.dockBackgroundAlpha, increase = false))
                                    }
                                },
                                onRight = {
                                    applySetting(dockAlphaDiff, false) {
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
                                applySetting(dockAlphaDiff, false) {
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
                AnimatedVisibility(visible = screenSettings.dockStyle == DockStyle.PHONE) {
                    Column {
                        SectionDivider()
                        val sameDiff = syncActive && prefs.primary.dockIconSizeMatchesHome != prefs.secondary.dockIconSizeMatchesHome
                        DifferingSettingWrapper(isDiffering = sameDiff) {
                            SwitchRow(
                                title = stringResource(R.string.settings_icon_same_home),
                                subtitle = stringResource(R.string.settings_icon_same_home_sub),
                                checked = screenSettings.dockIconSizeMatchesHome,
                                onCheckedChange = { enabled ->
                                    applySetting(sameDiff, false) { it.copy(dockIconSizeMatchesHome = enabled) }
                                }
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = screenSettings.dockStyle != DockStyle.PHONE || !screenSettings.dockIconSizeMatchesHome) {
                    Column {
                        SectionDivider()
                        DifferingSettingWrapper(isDiffering = dockSizeDiff) {
                            val step = IconSizePreset.entries.indices.minByOrNull { abs(IconSizePreset.entries[it].dp - screenSettings.dockIconSizeDp) } ?: 0
                            IconSizeSliderRow(
                                selectedStep = step,
                                onStepChange = { selected ->
                                    applySetting(dockSizeDiff, true) { it.copy(dockIconSizeDp = IconSizePreset.fromStep(selected).dp) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsDrawerPage(
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    syncActive: Boolean,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, update: (ScreenSettings) -> ScreenSettings) -> Unit,
    onOpenEditCategories: () -> Unit,
    onOpenHiddenApps: () -> Unit
) {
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
                    applySetting(drawerColsDiff, false) {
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
            SwitchRow(
                title = stringResource(R.string.settings_icon_same_home),
                subtitle = stringResource(R.string.settings_icon_same_home_sub),
                checked = screenSettings.drawerIconSizeMatchesHome,
                onCheckedChange = { enabled ->
                    applySetting(sameDiff, false) { it.copy(drawerIconSizeMatchesHome = enabled) }
                }
            )
        }
        AnimatedVisibility(visible = !screenSettings.drawerIconSizeMatchesHome) {
            Column {
                SectionDivider()
                DifferingSettingWrapper(isDiffering = sizeDiff) {
                    IconSizeSliderRow(
                        selectedStep = screenSettings.drawerIconSizeStep,
                        onStepChange = { step ->
                            applySetting(sizeDiff, false) { it.copy(drawerIconSizeStep = step) }
                        }
                    )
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
                        SearchBarPosition.entries.forEach { pos ->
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
                                    applySetting(searchDiff, false) {
                                        it.copy(
                                            drawerSearchPosition = pos,
                                            drawerSearchAtBottom = pos == SearchBarPosition.BOTTOM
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
                                    applySetting(catsDiff || catPosDiff, false) {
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
                        onClick = onOpenEditCategories,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsFocusable(onActivate = onOpenEditCategories)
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
                    applySetting(sysAppsDiff, false) {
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
                    .settingsFocusable(onActivate = onOpenHiddenApps)
                    .clickable { onOpenHiddenApps() }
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
