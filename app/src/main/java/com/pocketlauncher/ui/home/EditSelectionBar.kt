package com.pocketlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.ui.components.etchedGlass

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EditSelectionBar(focused: Int, canGroup: Boolean, canDelete: Boolean, onGroup: () -> Unit, onDelete: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val barShape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier,
        shape = barShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
        shadowElevation = 6.dp
    ) {
        Column(Modifier.then(etchedGlass()).padding(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(Triple(Icons.Rounded.Folder, R.string.action_group_folder, onGroup), Triple(Icons.Rounded.Delete, R.string.action_delete, onDelete), Triple(Icons.Rounded.Check, R.string.action_done, onDone)).forEachIndexed { index, (icon, label, action) ->
                val itemScale by animateFloatAsState(
                    targetValue = if (focused == index) 1.08f else 1f,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "editBarScale_$index"
                )
                IconButton(
                    onClick = action,
                    enabled = when (index) { 0 -> canGroup; 1 -> canDelete; else -> true },
                    modifier = Modifier
                        .graphicsLayer { scaleX = itemScale; scaleY = itemScale }
                        .then(if (focused == index) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)) else Modifier)
                ) {
                    if (index == 0) {
                        val folderTint = LocalContentColor.current
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = stringResource(label), tint = folderTint)
                            val cutout = MaterialTheme.colorScheme.surfaceContainerHighest
                            androidx.compose.foundation.Canvas(Modifier.size(12.dp).offset(y = 1.dp)) {
                                val stroke = 2.4.dp.toPx()
                                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                                val length = size.minDimension * .32f
                                drawLine(cutout, androidx.compose.ui.geometry.Offset(center.x - length, center.y), androidx.compose.ui.geometry.Offset(center.x + length, center.y), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                drawLine(cutout, androidx.compose.ui.geometry.Offset(center.x, center.y - length), androidx.compose.ui.geometry.Offset(center.x, center.y + length), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            }
                        }
                    } else {
                        Icon(icon, contentDescription = stringResource(label), tint = if (index == 1 && canDelete) MaterialTheme.colorScheme.error else LocalContentColor.current)
                    }
                }
            }
        }
    }
}
