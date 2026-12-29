package com.pocketlauncher.ui.settings

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.FolderShape
import com.pocketlauncher.data.FolderStyle
import com.pocketlauncher.data.IconPackInfo
import com.pocketlauncher.data.IconShape
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.data.StatusBarMode
import com.pocketlauncher.data.UiSoundPack
import com.pocketlauncher.audio.SoundEffectManager
import com.pocketlauncher.ui.components.CustomThemeColorDialog
import com.pocketlauncher.ui.components.ThemeColorChoices
import com.pocketlauncher.ui.home.composeIconShape
import com.pocketlauncher.ui.theme.themeColorDisplayOrder
import kotlin.math.roundToInt

@Composable
internal fun SettingsAppearancePage(
    context: Context,
    prefs: LauncherPrefs,
    screenSettings: ScreenSettings,
    syncActive: Boolean,
    installedPacks: List<IconPackInfo>,
    selectedPackLabel: String,
    showCustomColor: Boolean,
    onShowCustomColorChange: (Boolean) -> Unit,
    onOpenIconPackDialog: () -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    applySetting: (isDiffering: Boolean, affectsLayout: Boolean, update: (ScreenSettings) -> ScreenSettings) -> Unit
) {
    val packDiff = syncActive && prefs.primary.iconPackPackage != prefs.secondary.iconPackPackage
    val shapeDiff = syncActive && prefs.primary.folderShape != prefs.secondary.folderShape
    val folderStyleDiff = syncActive && prefs.primary.folderStyle != prefs.secondary.folderStyle
    val iconShapeDiff = syncActive && prefs.primary.iconShape != prefs.secondary.iconShape

    SettingsCard {
        Text(stringResource(R.string.appearance_section_icons), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        DifferingSettingWrapper(isDiffering = packDiff) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsFocusable(onActivate = onOpenIconPackDialog)
                    .clickable { onOpenIconPackDialog() }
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
                    applySetting(tintDiff, false) { it.copy(tintAdaptiveIcons = enabled) }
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
                            applySetting(iconShapeDiff, false) { it.copy(iconShape = prev) }
                        },
                        onRight = {
                            val entries = IconShape.entries
                            val next = entries[(entries.indexOf(screenSettings.iconShape) + 1).coerceAtMost(entries.lastIndex)]
                            applySetting(iconShapeDiff, false) { it.copy(iconShape = next) }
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
                                val previewShape = composeIconShape(shape) ?: RoundedCornerShape(10.dp)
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
                                            applySetting(iconShapeDiff, false) {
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
                            applySetting(shapeDiff, false) { it.copy(folderShape = prev) }
                        },
                        onRight = {
                            val entries = FolderShape.entries
                            val next = entries[(entries.indexOf(screenSettings.folderShape) + 1).coerceAtMost(entries.lastIndex)]
                            applySetting(shapeDiff, false) { it.copy(folderShape = next) }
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
                                    applySetting(shapeDiff, false) {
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
        SectionDivider()
        DifferingSettingWrapper(isDiffering = folderStyleDiff) {
            SegmentedSettingRow(
                title = stringResource(R.string.settings_folder_style),
                options = FolderStyle.entries.map { it to stringResource(it.labelRes) },
                selected = screenSettings.folderStyle,
                onSelect = { style ->
                    applySetting(folderStyleDiff, false) {
                        it.copy(folderStyle = style)
                    }
                }
            )
        }
    }

    SettingsCard {
        Text(stringResource(R.string.appearance_section_panels), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        val transparencyDiff = syncActive && prefs.primary.drawerTransparency != prefs.secondary.drawerTransparency
        DifferingSettingWrapper(isDiffering = transparencyDiff) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsFocusable(
                        onLeft = { applySetting(transparencyDiff, false) { it.copy(drawerTransparency = nextPercentage(it.drawerTransparency, increase = false)) } },
                        onRight = { applySetting(transparencyDiff, false) { it.copy(drawerTransparency = nextPercentage(it.drawerTransparency, increase = true)) } }
                    )
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_drawer_transparency), style = MaterialTheme.typography.bodyLarge)
                    Text("${(screenSettings.drawerTransparency * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = screenSettings.drawerTransparency,
                    onValueChange = { value ->
                        applySetting(transparencyDiff, false) { it.copy(drawerTransparency = snapPercentage(value)) }
                    },
                    valueRange = 0f..1f,
                    steps = 19
                )
            }
        }
        SectionDivider()
        val blurDiff = syncActive && prefs.primary.maxBlurRadius != prefs.secondary.maxBlurRadius
        DifferingSettingWrapper(isDiffering = blurDiff) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsFocusable(
                        onLeft = { applySetting(blurDiff, false) { it.copy(maxBlurRadius = nextPercentage(screenSettings.maxBlurRadius / 150f, increase = false) * 150f) } },
                        onRight = { applySetting(blurDiff, false) { it.copy(maxBlurRadius = nextPercentage(screenSettings.maxBlurRadius / 150f, increase = true) * 150f) } }
                    )
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_max_blur), style = MaterialTheme.typography.bodyLarge)
                    Text("${(screenSettings.maxBlurRadius / 150f * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = screenSettings.maxBlurRadius,
                    onValueChange = { value ->
                        applySetting(blurDiff, false) {
                            it.copy(maxBlurRadius = snapPercentage(value / 150f) * 150f)
                        }
                    },
                    valueRange = 0f..150f,
                    steps = 19
                )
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
                            applySetting(dimDiff, false) {
                                it.copy(wallpaperDim = nextPercentage(it.wallpaperDim, increase = false).coerceAtMost(0.7f))
                            }
                        },
                        onRight = {
                            applySetting(dimDiff, false) {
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
                        applySetting(dimDiff, false) {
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
                onCheckedChange = { value -> applySetting(dynamicDiff, false) { it.copy(useDynamicColors = value) } }
            )
        }
        SectionDivider()
        DifferingSettingWrapper(isDiffering = colorDiff) {
            Column {
                Text(stringResource(R.string.settings_theme_color), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.alpha(if (screenSettings.useDynamicColors) 0.45f else 1f))
                val chooseColor: (Int) -> Unit = { color -> applySetting(colorDiff, false) { it.copy(useDynamicColors = false, themeColor = color.coerceIn(0, 12)) } }
                ThemeColorChoices(
                    modifier = if (screenSettings.useDynamicColors) Modifier else Modifier.settingsFocusable(
                        onLeft = { chooseColor(themeColorDisplayOrder[(themeColorDisplayOrder.indexOf(screenSettings.themeColor) - 1).coerceAtLeast(0)]) },
                        onRight = { chooseColor(themeColorDisplayOrder[(themeColorDisplayOrder.indexOf(screenSettings.themeColor) + 1).coerceIn(0, themeColorDisplayOrder.lastIndex)]) },
                        onActivate = { if (screenSettings.themeColor == 12) onShowCustomColorChange(true) }
                    ),
                    selected = screenSettings.themeColor,
                    customColor = screenSettings.customThemeColor,
                    enabled = !screenSettings.useDynamicColors,
                    onSelect = chooseColor,
                    onCustom = { onShowCustomColorChange(true) }
                )
            }
        }
        if (showCustomColor) {
            CustomThemeColorDialog(
                initialColor = screenSettings.customThemeColor,
                onDismiss = { onShowCustomColorChange(false) },
                onApply = { color ->
                    applySetting(colorDiff, false) { it.copy(useDynamicColors = false, themeColor = 12, customThemeColor = color or (0xFF shl 24)) }
                    onShowCustomColorChange(false)
                }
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
        DifferingSettingWrapper(isDiffering = statusBarDiff) {
            SegmentedSettingRow(
                title = stringResource(R.string.settings_status_bar_mode),
                options = StatusBarMode.entries.map { it to stringResource(it.labelRes) },
                selected = screenSettings.statusBarMode,
                onSelect = { mode ->
                    applySetting(statusBarDiff, false) {
                        it.copy(statusBarMode = mode)
                    }
                }
            )
        }
        AnimatedVisibility(visible = screenSettings.statusBarMode == StatusBarMode.CONSOLE) {
            Column {
                SectionDivider()
                SwitchRow(
                    title = stringResource(R.string.settings_console_bar_temp),
                    subtitle = stringResource(R.string.settings_console_bar_temp_sub),
                    checked = prefs.consoleStatusBarShowTemp,
                    onCheckedChange = { LauncherSettings.setConsoleStatusBarShowTemp(context, it) }
                )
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
                LauncherSettings.setUiSoundsEnabled(context, it)
                if (it) SoundEffectManager.playPreview(context, prefs.uiSoundPack)
            }
        )
        AnimatedVisibility(visible = prefs.uiSoundsEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionDivider()
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_ui_sound_pack),
                    options = UiSoundPack.entries.map { it to stringResource(it.labelRes) },
                    selected = prefs.uiSoundPack,
                    onSelect = { pack ->
                        LauncherSettings.setUiSoundPack(context, pack)
                        SoundEffectManager.playPreview(context, pack)
                    }
                )
                SectionDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsFocusable(
                            onLeft = {
                                val next = (prefs.uiSoundVolume - 0.1f).coerceIn(0.1f, 1.0f)
                                LauncherSettings.setUiSoundVolume(context, next)
                                SoundEffectManager.playNavTick()
                            },
                            onRight = {
                                val next = (prefs.uiSoundVolume + 0.1f).coerceIn(0.1f, 1.0f)
                                LauncherSettings.setUiSoundVolume(context, next)
                                SoundEffectManager.playNavTick()
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_ui_sound_volume),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "${(prefs.uiSoundVolume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = prefs.uiSoundVolume,
                        onValueChange = { v ->
                            val snapped = ((v * 10f).roundToInt() / 10f).coerceIn(0.1f, 1.0f)
                            if (snapped != prefs.uiSoundVolume) {
                                LauncherSettings.setUiSoundVolume(context, snapped)
                                SoundEffectManager.playNavTick()
                            }
                        },
                        valueRange = 0.1f..1.0f,
                        steps = 8
                    )
                }
            }
        }
    }
}
