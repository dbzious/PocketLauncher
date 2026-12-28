package com.pocketlauncher.ui.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HubThemeColorRow(
    selectedColorIdx: Int,
    focused: Boolean,
    onSelectColor: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val paletteOrder = remember {
        com.pocketlauncher.ui.theme.themeColorDisplayOrder.filter {
            it in com.pocketlauncher.ui.theme.themeColorChoices.indices
        }
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(shape)
            .background(if (focused) colors.secondaryContainer else Color.Transparent)
            .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = stringResource(R.string.pocket_hub_theme_color_title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) colors.onSecondaryContainer else colors.onSurface
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            val dynamicSelected = selectedColorIdx < 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (dynamicSelected) colors.primary else colors.surfaceContainerHigh,
                border = if (dynamicSelected) BorderStroke(1.5.dp, colors.onPrimary) else BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectColor(-1) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (dynamicSelected) colors.onPrimary else colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.pocket_hub_theme_color_material_you),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (dynamicSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (dynamicSelected) colors.onPrimary else colors.onSurface
                    )
                }
            }
            val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
            paletteOrder.forEach { colorId ->
                val swatch = com.pocketlauncher.ui.theme.pocketHubAccentColor(colorId)
                val sel = selectedColorIdx == colorId
                val swatchScale by animateFloatAsState(
                    targetValue = if (sel) 1.12f else 1f,
                    animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
                    label = "hubSwatchScale_$colorId"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer { scaleX = swatchScale; scaleY = swatchScale }
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (sel) 2.5.dp else 1.dp,
                            color = if (sel) colors.onSurface else colors.outlineVariant.copy(alpha = 0.6f),
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(colorId) }
                ) {
                    if (sel) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HubActionItemCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    focused: Boolean,
    secondaryIcon: ImageVector? = null,
    secondaryFocused: Boolean = false,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val bg = if (focused && !secondaryFocused) colors.secondaryContainer else Color.Transparent
    val fg = if (focused && !secondaryFocused) colors.onSecondaryContainer else colors.onSurface
    val subFg = if (focused && !secondaryFocused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(shape)
            .background(bg)
            .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .clickable(onClick = onPrimaryClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Icon(icon, contentDescription = null, tint = if (focused && !secondaryFocused) colors.onSecondaryContainer else colors.primary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subFg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (secondaryIcon != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (secondaryFocused) colors.errorContainer else colors.surfaceContainerHigh,
                    border = if (secondaryFocused) BorderStroke(1.5.dp, colors.error) else null,
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onSecondaryClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(secondaryIcon, contentDescription = null, tint = if (secondaryFocused) colors.onErrorContainer else colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HubSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    focused: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(shape)
            .background(if (focused) colors.secondaryContainer else Color.Transparent)
            .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .clickable { onToggle(!checked) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = if (focused) colors.onSecondaryContainer else colors.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onToggle)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HubSegmentedCard(
    title: String,
    options: List<String>,
    selectedIdx: Int,
    focused: Boolean,
    onSelect: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    val shape = RoundedCornerShape(14.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(shape)
            .background(if (focused) colors.secondaryContainer else Color.Transparent)
            .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
    ) {
        val innerWidthDp = (maxWidth.value - 20f).coerceAtLeast(160f)
        val estimatedConnectedWidth = options.sumOf { it.length } * 7.5f + options.size * 34f
        val useConnectedBar = options.size in 2..4 && estimatedConnectedWidth <= innerWidthDp

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (useConnectedBar) {
                // Pure Material 3 Expressive Connected Button Group:
                // Outer ends pill-rounded, inner seams tight (5.dp), active segment morphs into a full pill with checkmark.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    options.forEachIndexed { idx, label ->
                        val isSelected = idx == selectedIdx
                        val isFirst = idx == 0
                        val isLast = idx == options.lastIndex
                        val targetStartCorner = if (isSelected || isFirst) 20.dp else 5.dp
                        val targetEndCorner = if (isSelected || isLast) 20.dp else 5.dp
                        val startCorner by animateDpAsState(
                            targetValue = targetStartCorner,
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
                            label = "segStartCorner"
                        )
                        val endCorner by animateDpAsState(
                            targetValue = targetEndCorner,
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
                            label = "segEndCorner"
                        )
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                isSelected -> colors.primary
                                focused -> colors.surfaceContainerHigh
                                else -> colors.surfaceContainerHighest
                            },
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
                            label = "segBg"
                        )
                        val fgColor by animateColorAsState(
                            targetValue = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
                            label = "segFg"
                        )
                        val segShape = RoundedCornerShape(
                            topStart = startCorner,
                            bottomStart = startCorner,
                            topEnd = endCorner,
                            bottomEnd = endCorner
                        )

                        Surface(
                            shape = segShape,
                            color = bgColor,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(segShape)
                                .clickable { onSelect(idx) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = if (animationsEnabled) fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) else androidx.compose.animation.EnterTransition.None,
                                    exit = if (animationsEnabled) fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) else androidx.compose.animation.ExitTransition.None
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = fgColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = fgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                // Multi-row Expressive pill group for wide/many options
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    options.forEachIndexed { idx, label ->
                        val isSelected = idx == selectedIdx
                        val corner by animateDpAsState(
                            targetValue = if (isSelected) 20.dp else 11.dp,
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
                            label = "flowSegCorner"
                        )
                        val chipShape = RoundedCornerShape(corner)
                        Surface(
                            shape = chipShape,
                            color = if (isSelected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(chipShape)
                                .clickable { onSelect(idx) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HubSliderCard(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    focused: Boolean,
    onValueChange: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(shape)
            .background(if (focused) colors.secondaryContainer else Color.Transparent)
            .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surfaceContainerHigh
                ) {
                    Text(
                        text = valueLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
