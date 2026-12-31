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
import com.pocketlauncher.ui.settings.snapPercentage
import kotlin.math.roundToInt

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
    enabled: Boolean = true,
    disabledIndices: Set<Int> = emptySet(),
    columnsPerRow: Int? = null,
    onSelect: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val effectiveDisabled = if (enabled) disabledIndices else options.indices.toSet()

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(shape)
            .background(if (focused) colors.secondaryContainer.copy(alpha = if (enabled) 1f else 0.45f) else Color.Transparent)
            .then(if (focused) Modifier.border(2.dp, colors.primary.copy(alpha = if (enabled) 1f else 0.45f), shape) else Modifier)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = (if (focused) colors.onSecondaryContainer else colors.onSurface).copy(alpha = if (enabled) 1f else 0.42f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        com.pocketlauncher.ui.components.ExpressiveSegmentedControl(
            options = options.mapIndexed { idx, label -> idx to label },
            selected = selectedIdx,
            disabledOptions = effectiveDisabled,
            columnsPerRow = columnsPerRow,
            onSelect = { i -> if (enabled) onSelect(i) }
        )
    }
}

@Composable
internal fun HubSliderCard(
    title: String,
    value: Float,
    focused: Boolean,
    onValueChange: (Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val snapped = snapPercentage(value)
    val pct = (snapped * 100f).roundToInt()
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
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Slider(
                value = snapped,
                onValueChange = { raw ->
                    val next = snapPercentage(raw)
                    if (next != snapped) onValueChange(next)
                },
                valueRange = 0f..1f,
                steps = 19,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
