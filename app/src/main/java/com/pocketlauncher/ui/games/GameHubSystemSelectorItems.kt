package com.pocketlauncher.ui.games
import com.pocketlauncher.ui.components.verticalFade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import com.pocketlauncher.data.LauncherSettings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.ui.theme.animSpecOrSnap

@Composable
internal fun ViewModeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SystemSelectorCard(
    collection: GameHubCollection,
    count: Int,
    previewGame: GameEntry?,
    themeLogoUri: String? = null,
    themeBgUri: String? = null,
    backdropDim: Float = 0.55f,
    backdropBlur: Float = 0f,
    cornerStyle: String = "ROUNDED",
    showSystemName: Boolean = true,
    isFocused: Boolean,
    showFocusRing: Boolean,
    isReordering: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = when {
            isReordering -> 1.07f
            isFocused && !compact -> 1.05f
            isFocused -> 1.02f
            else -> 0.96f
        },
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.defaultSpatialSpec()),
        label = "sysCardScale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isFocused || compact) 1f else 0.84f,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardAlpha"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isReordering) colors.tertiaryContainer else if (isFocused) colors.surfaceContainerHigh else colors.surfaceContainerLow,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isReordering -> colors.tertiary
            showFocusRing -> colors.primary
            isFocused -> colors.primary.copy(alpha = 0.72f)
            else -> colors.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastEffectsSpec()),
        label = "sysCardBorder"
    )
    val elevation by animateDpAsState(
        targetValue = if (isReordering) 14.dp else if (isFocused && !compact) 10.dp else if (isFocused) 6.dp else 2.dp,
        animationSpec = animSpecOrSnap(MaterialTheme.motionScheme.fastSpatialSpec()),
        label = "sysCardElev"
    )

    val cornerDp = when (cornerStyle) {
        "SOFT" -> if (compact) 12.dp else 14.dp
        "EXPRESSIVE" -> if (compact) 26.dp else 32.dp
        else -> if (compact) 20.dp else 26.dp
    }
    val shape = RoundedCornerShape(cornerDp)
    Surface(
        shape = shape,
        color = containerColor.copy(alpha = 0.92f),
        tonalElevation = if (isFocused) 4.dp else 0.dp,
        shadowElevation = elevation,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = cardAlpha
            }
            .clip(shape)
            .border(if (isReordering) 3.dp else if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize().then(com.pocketlauncher.ui.components.etchedGlass())) {
            // Theme background or representative game art backdrop
            val artUri = themeBgUri ?: previewGame?.effectiveBackdropUri
            if (!artUri.isNullOrBlank()) {
                val cardBlurDp = com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(
                    backdropBlur,
                    LocalDensity.current.density
                )
                RemoteOrLocalImage(
                    uriString = artUri,
                    contentDescription = null,
                    maxDimension = 256,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (cardBlurDp > 0.2f) {
                                Modifier.blur(cardBlurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                            } else Modifier
                        )
                        .alpha(if (isFocused) (1f - backdropDim * 0.65f).coerceIn(0.20f, 0.90f) else 0.34f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.surface.copy(alpha = (backdropDim * 0.35f).coerceIn(0.08f, 0.45f)),
                                containerColor.copy(alpha = (backdropDim + 0.25f).coerceIn(0.55f, 0.90f))
                            )
                        )
                    )
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tightCard = maxWidth < 130.dp || maxHeight < 115.dp
                val cardPad = when {
                    tightCard -> 8.dp
                    compact -> 12.dp
                    else -> 18.dp
                }
                if (showSystemName) {
                    val availEmblem = (minOf(maxWidth - cardPad * 2, maxHeight - cardPad * 2 - 28.dp) * 0.78f)
                        .coerceIn(34.dp, if (compact) 58.dp else 82.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(cardPad),
                        verticalArrangement = Arrangement.spacedBy(if (tightCard) 4.dp else 8.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CollectionEmblem(
                            collection = collection,
                            themeLogoUri = themeLogoUri,
                            isFocused = isFocused,
                            size = availEmblem
                        )
                        Text(
                            text = collection.label(),
                            style = if (tightCard) MaterialTheme.typography.labelMedium else if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = if (tightCard) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val availEmblem = (minOf(maxWidth - cardPad * 2, maxHeight - cardPad * 2) * 0.84f)
                        .coerceIn(38.dp, if (compact) 68.dp else 97.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(cardPad),
                        contentAlignment = Alignment.Center
                    ) {
                        CollectionEmblem(
                            collection = collection,
                            themeLogoUri = themeLogoUri,
                            isFocused = isFocused,
                            size = availEmblem
                        )
                    }
                }
            }
            if (isReordering) {
                Surface(
                    shape = CircleShape,
                    color = colors.tertiary,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = stringResource(R.string.pocket_hub_move_hint),
                            tint = colors.onTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SystemSelectorListRow(
    collection: GameHubCollection,
    count: Int,
    previewGame: GameEntry?,
    themeLogoUri: String? = null,
    themeBgUri: String? = null,
    backdropDim: Float = 0.55f,
    backdropBlur: Float = 0f,
    cornerStyle: String = "ROUNDED",
    showSystemName: Boolean = true,
    isFocused: Boolean,
    showFocusRing: Boolean,
    isReordering: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(
        when (cornerStyle) {
            "SOFT" -> 10.dp
            "EXPRESSIVE" -> 24.dp
            else -> 18.dp
        }
    )
    val bg = if (isReordering) colors.tertiaryContainer else if (isFocused) colors.surfaceContainerHigh else colors.surfaceContainerLow

    Surface(
        shape = shape,
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .border(
                width = if (isReordering) 3.dp else if (isFocused) 2.dp else 1.dp,
                color = when {
                    isReordering -> colors.tertiary
                    showFocusRing -> colors.primary
                    isFocused -> colors.primary.copy(alpha = 0.55f)
                    else -> colors.outlineVariant.copy(alpha = 0.4f)
                },
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val artUri = themeBgUri ?: previewGame?.effectiveBackdropUri
            if (!artUri.isNullOrBlank()) {
                val rowBlurDp = com.pocketlauncher.data.LauncherSettings.blurFractionToRenderDp(
                    backdropBlur,
                    LocalDensity.current.density
                )
                RemoteOrLocalImage(
                    uriString = artUri,
                    contentDescription = null,
                    maxDimension = 220,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (rowBlurDp > 0.2f) {
                                Modifier.blur(rowBlurDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                            } else Modifier
                        )
                        .alpha(if (isFocused) (1f - backdropDim * 0.65f).coerceIn(0.18f, 0.65f) else 0.18f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                bg.copy(alpha = 0.88f),
                                bg.copy(alpha = 0.55f),
                                bg.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                CollectionEmblem(collection = collection, themeLogoUri = themeLogoUri, isFocused = isFocused, size = 44.dp)
                if (showSystemName) {
                    Text(
                        text = collection.label(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (isReordering) {
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenWith,
                                contentDescription = stringResource(R.string.pocket_hub_move_hint),
                                tint = colors.onTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFocused) colors.primaryContainer else colors.surfaceContainerHighest
                ) {
                    Text(
                        text = stringResource(R.string.game_hub_system_game_count, count),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun GridSizeIconButton(
    cellsPerSide: Int,
    enabled: Boolean,
    focused: Boolean = false,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tint = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (focused) colors.primaryContainer.copy(alpha = 0.65f) else androidx.compose.ui.graphics.Color.Transparent,
        border = if (focused) BorderStroke(2.dp, colors.primary) else null,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(16.dp)) {
                val gap = size.width * 0.14f
                val cell = (size.width - gap * (cellsPerSide - 1)) / cellsPerSide
                val corner = cell * 0.28f
                for (r in 0 until cellsPerSide) {
                    for (c in 0 until cellsPerSide) {
                        drawRoundRect(
                            color = tint,
                            topLeft = androidx.compose.ui.geometry.Offset(c * (cell + gap), r * (cell + gap)),
                            size = androidx.compose.ui.geometry.Size(cell, cell),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollectionEmblem(
    collection: GameHubCollection,
    themeLogoUri: String? = null,
    isFocused: Boolean,
    size: androidx.compose.ui.unit.Dp
) {
    if (!themeLogoUri.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .width((size.value * 1.9f).dp)
                .height(size),
            contentAlignment = Alignment.Center
        ) {
            RemoteOrLocalImage(
                uriString = themeLogoUri,
                contentDescription = collection.label(),
                maxDimension = 320,
                contentScale = ContentScale.Fit,
                showPlaceholder = false,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }
    if (collection is GameHubCollection.System) {
        SystemHardwareEmblem(
            system = collection.system,
            isFocused = isFocused,
            size = size
        )
        return
    }
    if (collection is GameHubCollection.Smart) {
        SmartCollectionEmblem(
            collection = collection.smartCollection,
            isFocused = isFocused,
            size = size
        )
        return
    }
    val colors = MaterialTheme.colorScheme
    val iconSize = (size.value * 0.48f).dp
    Surface(
        shape = RoundedCornerShape(if (size <= 50.dp) 14.dp else 22.dp),
        color = if (isFocused) colors.primaryContainer.copy(alpha = 0.94f) else colors.surfaceContainerHighest.copy(alpha = 0.90f),
        border = BorderStroke(
            1.dp,
            if (isFocused) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (collection) {
                GameHubCollection.All -> Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                GameHubCollection.Favorites -> Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                GameHubCollection.Recents -> Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                is GameHubCollection.Custom -> Icon(
                    imageVector = Icons.Rounded.CollectionsBookmark,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
                is GameHubCollection.Smart -> Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isFocused) colors.onPrimaryContainer else colors.primary,
                    modifier = Modifier.size(iconSize)
                )
                is GameHubCollection.System -> Text(
                    text = collection.system.shortCode,
                    style = if (size <= 50.dp) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isFocused) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}
