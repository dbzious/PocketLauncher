package com.pocketlauncher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled

/**
 * Animates an [Animatable] to [targetValue] when [animationsEnabled] is true,
 * or snaps instantaneously when the user has disabled animations in Launcher Settings.
 */
suspend fun <T, V : AnimationVector> Animatable<T, V>.animateToOrSnap(
    targetValue: T,
    animationsEnabled: Boolean,
    animationSpec: AnimationSpec<T> = spring()
) {
    if (animationsEnabled) {
        animateTo(targetValue, animationSpec = animationSpec)
    } else {
        snapTo(targetValue)
    }
}

/**
 * Shared Material 3 Expressive connected segmented button group with morphing pill corners
 * and animated selection checkmark, respecting [LocalAnimationsEnabled].
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ExpressiveSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    disabledOptions: Set<T> = emptySet(),
    columnsPerRow: Int? = null
) {
    val colors = MaterialTheme.colorScheme
    val animEnabled = LocalAnimationsEnabled.current
    val useFlow = columnsPerRow == null && (options.size > 4 || options.any { it.second.length > 14 })

    @Composable
    fun SegmentChip(
        option: T,
        label: String,
        index: Int,
        total: Int,
        chipModifier: Modifier
    ) {
        val isDisabled = option in disabledOptions
        val isSelected = option == selected && !isDisabled
        val outerR = 20.dp
        val innerR = 6.dp
        val startCorner by animateDpAsState(
            targetValue = if (isSelected || useFlow || index == 0) outerR else innerR,
            animationSpec = if (animEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
            label = "segStartR_$index"
        )
        val endCorner by animateDpAsState(
            targetValue = if (isSelected || useFlow || index == total - 1) outerR else innerR,
            animationSpec = if (animEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
            label = "segEndR_$index"
        )
        val shape = RoundedCornerShape(
            topStart = startCorner,
            bottomStart = startCorner,
            topEnd = endCorner,
            bottomEnd = endCorner
        )
        Surface(
            shape = shape,
            color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerHigh,
            border = if (isSelected) BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)) else null,
            modifier = chipModifier
                .alpha(if (isDisabled) 0.42f else 1f)
                .clip(shape)
                .clickable(enabled = !isDisabled) { onSelect(option) }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                if (isDisabled) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .padding(end = 5.dp)
                            .size(13.dp)
                    )
                } else {
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = if (animEnabled) fadeIn() + expandHorizontally() else EnterTransition.None,
                        exit = if (animEnabled) fadeOut() + shrinkHorizontally() else ExitTransition.None
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier
                                .padding(end = 5.dp)
                                .size(15.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (columnsPerRow != null && columnsPerRow > 0) {
        androidx.compose.foundation.layout.Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            options.chunked(columnsPerRow).forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowItems.forEachIndexed { localIdx, (opt, label) ->
                        SegmentChip(opt, label, localIdx, rowItems.size, Modifier.weight(1f))
                    }
                    repeat(columnsPerRow - rowItems.size) {
                        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    } else if (useFlow) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            options.forEachIndexed { idx, (opt, label) ->
                SegmentChip(opt, label, idx, options.size, Modifier)
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            options.forEachIndexed { idx, (opt, label) ->
                SegmentChip(opt, label, idx, options.size, Modifier.weight(1f))
            }
        }
    }
}
