package com.pocketlauncher.ui.games

import android.view.HapticFeedbackConstants
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.games.EsDeThemeLoader
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.ui.components.drawerBottomBleed
import com.pocketlauncher.ui.components.drawerOpenBottomBorder
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.delay

internal data class HeroSheetMetrics(
    val heroVisibleProgress: Float,
    val fullBodyHeightDp: Dp
)

internal val LocalHeroSheetMetrics = androidx.compose.runtime.compositionLocalOf<HeroSheetMetrics?> { null }

internal fun clampHeroExtraDrag(rawOffsetPx: Float, maxExtraDragPx: Float): Float =
    rawOffsetPx.coerceIn(0f, maxExtraDragPx.coerceAtLeast(0f))

internal fun computeHeroSheetHeightPx(
    containerHeightPx: Float,
    safeRestTopPx: Float,
    headerChromeHeightPx: Float
): Float = (containerHeightPx - safeRestTopPx).coerceAtLeast(headerChromeHeightPx)

internal fun resolveHeroSheetShowcaseDetent(
    wasShowcase: Boolean,
    offsetPx: Float,
    maxExtraDragPx: Float,
    velocityY: Float
): Boolean {
    if (maxExtraDragPx <= 1f) return false
    return when {
        velocityY > 360f -> true
        velocityY < -360f -> false
        wasShowcase -> offsetPx > maxExtraDragPx * 0.72f
        else -> offsetPx > maxExtraDragPx * 0.28f
    }
}

/**
 * Shared single-screen layout shell combining a full-bleed hero header above a unified
 * drawer-style rounded sheet (notch + header + systems/games body).
 *
 * When [heroVisible] is active:
 * - Shows a subtle drag handle (notch) at the top of the rounded sheet.
 * - Dragging down slides the sheet down smoothly until only the notch + header remain visible
 *   at the bottom as a footer, revealing the full artwork behind.
 * - Dragging back up stops at the default hero position (never dismisses the hero).
 *
 * When [heroSupported] or [heroVisible] is false, collapses cleanly to a flat full-height layout
 * with 0.dp top corners (critically damped + clamped >= 0.dp so corners can never go negative).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PocketHubHeroSheetContainer(
    heroSupported: Boolean,
    heroVisible: Boolean,
    defaultHeroHeightFraction: Float,
    minHeroHeight: Dp,
    maxHeroHeight: Dp,
    sheetBgColor: Color,
    transparentSheetWhenFlat: Boolean,
    bottomInset: Dp,
    hapticEnabled: Boolean,
    syncKey: Any = Unit,
    heroBlurDp: Dp = 0.dp,
    headerBlurDp: Dp = 0.dp,
    onSheetTopInWindowChanged: (Float) -> Unit,
    onRevealFractionChanged: (Float) -> Unit,
    heroContent: (@Composable (isExpandedShowcase: Boolean) -> Unit)?,
    headerContent: @Composable () -> Unit,
    bodyContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isHeroActive = heroSupported && heroVisible && heroContent != null

    var containerTopInWindowPx by remember { mutableFloatStateOf(0f) }
    var headerChromeHeightPx by remember { mutableFloatStateOf(with(density) { 58.dp.toPx() }) }
    var isArtShowcase by remember { mutableStateOf(false) }
    var isDraggingSheet by remember { mutableStateOf(false) }
    val extraDragAnim = remember { Animatable(0f) }
    val motionScheme = MaterialTheme.motionScheme
    val overdragLimitPx = with(density) { 16.dp.toPx() }

    LaunchedEffect(isHeroActive) {
        if (!isHeroActive) {
            isArtShowcase = false
            isDraggingSheet = false
            extraDragAnim.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                containerTopInWindowPx = coords.positionInWindow().y
            }
    ) {
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val defaultHeroHeightDp = (maxHeight * defaultHeroHeightFraction).coerceIn(minHeroHeight, maxHeroHeight)
        val defaultHeroHeightPx = with(density) { defaultHeroHeightDp.toPx() }
        val targetRestTopPx = if (isHeroActive) defaultHeroHeightPx else 0f

        val heroVisibleProgress by animateFloatAsState(
            targetValue = if (isHeroActive) 1f else 0f,
            animationSpec = if (animationsEnabled) {
                androidx.compose.animation.core.tween(
                    durationMillis = 220,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            } else snap(),
            label = "heroSheetVisibleProgress"
        )
        val safeRestTopPx = (defaultHeroHeightPx * heroVisibleProgress).coerceAtLeast(0f)
        val animatedNotchHeightPx = with(density) { (16.dp * heroVisibleProgress).toPx() }
        val baseHeaderHeightPx = (headerChromeHeightPx - animatedNotchHeightPx).coerceAtLeast(with(density) { 44.dp.toPx() })
        val fullBodyHeightDp = with(density) { (containerHeightPx - baseHeaderHeightPx).coerceAtLeast(1f).toDp() }

        val bottomInsetPx = with(density) { bottomInset.toPx() }
        val maxExtraDragPx = if (isHeroActive) {
            (containerHeightPx - targetRestTopPx - headerChromeHeightPx - bottomInsetPx).coerceAtLeast(0f)
        } else 0f
        val maxAllowedTopPx = (containerHeightPx - headerChromeHeightPx - bottomInsetPx).coerceAtLeast(0f)
        val softMinExtraPx = if (animationsEnabled && isHeroActive) -overdragLimitPx else 0f
        val softMaxExtraPx = if (animationsEnabled && isHeroActive) maxExtraDragPx + overdragLimitPx else maxExtraDragPx

        LaunchedEffect(maxExtraDragPx, isHeroActive) {
            if (isHeroActive && !isDraggingSheet && !extraDragAnim.isRunning) {
                val target = if (isArtShowcase) maxExtraDragPx else 0f
                if (kotlin.math.abs(extraDragAnim.value - target) > 1f) {
                    extraDragAnim.snapTo(target)
                }
            }
        }

        // Sync live sheet top & reveal fraction to GameHubWindowBackdrop without recomposing this container
        LaunchedEffect(syncKey, heroSupported, isHeroActive, containerTopInWindowPx, containerHeightPx, headerChromeHeightPx, safeRestTopPx, maxExtraDragPx, maxAllowedTopPx, softMinExtraPx, softMaxExtraPx) {
            if (!heroSupported) return@LaunchedEffect
            snapshotFlow { extraDragAnim.value }.collect { rawExtra ->
                val boundedExtra = rawExtra.coerceIn(softMinExtraPx, softMaxExtraPx)
                val topPx = (safeRestTopPx + boundedExtra).coerceIn(0f, (containerHeightPx - headerChromeHeightPx * 0.7f).coerceAtLeast(0f))
                val frac = if (maxExtraDragPx > 1f) (rawExtra / maxExtraDragPx).coerceIn(0f, 1f) else 0f
                onSheetTopInWindowChanged(containerTopInWindowPx + topPx)
                onRevealFractionChanged(frac)
            }
        }

        fun animateToShowcase(expand: Boolean, releaseVelocityY: Float = 0f) {
            if (expand != isArtShowcase && hapticEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            isArtShowcase = expand
            val target = if (expand) maxExtraDragPx else 0f
            scope.launch {
                if (animationsEnabled) {
                    extraDragAnim.animateTo(
                        targetValue = target,
                        initialVelocity = releaseVelocityY.coerceIn(-4500f, 4500f),
                        animationSpec = spring(
                            dampingRatio = 0.68f,
                            stiffness = 360f
                        )
                    )
                } else {
                    extraDragAnim.snapTo(target)
                }
            }
        }

        // Critically damped effectsSpec + coerceAtLeast(0.dp) ensures corner radius NEVER overshoots negative
        val rawCorner by animateDpAsState(
            targetValue = when {
                !isHeroActive -> 0.dp
                isArtShowcase -> 26.dp
                else -> 32.dp
            },
            animationSpec = if (animationsEnabled) motionScheme.defaultEffectsSpec() else snap(),
            label = "heroSheetCornerDp"
        )
        val safeTopCorner = rawCorner.coerceAtLeast(0.dp)
        val isRounded = safeTopCorner > 0.5.dp

        val notchWidth by animateDpAsState(
            targetValue = if (isDraggingSheet) 48.dp else 34.dp,
            animationSpec = if (animationsEnabled) motionScheme.fastSpatialSpec() else snap(),
            label = "heroNotchWidth"
        )
        val notchColor by animateColorAsState(
            targetValue = if (isDraggingSheet) colors.primary.copy(alpha = 0.85f) else colors.onSurface.copy(alpha = 0.38f),
            animationSpec = if (animationsEnabled) motionScheme.fastEffectsSpec() else snap(),
            label = "heroNotchColor"
        )

        // Layer 1: Hero foreground — tracks extraDragAnim purely in layout phase (ZERO recomposition on drag)
        if (heroContent != null && (isHeroActive || safeRestTopPx > 1f)) {
            val defaultRestPx = with(density) { defaultHeroHeightDp.toPx().coerceAtLeast(1f) }
            val heroAlpha = when {
                targetRestTopPx > 1f -> (safeRestTopPx / targetRestTopPx).coerceIn(0f, 1f)
                isHeroActive -> 1f
                else -> (safeRestTopPx / defaultRestPx).coerceIn(0f, 1f)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val extra = extraDragAnim.value.coerceIn(softMinExtraPx, softMaxExtraPx)
                        val maxH = (containerHeightPx - headerChromeHeightPx * 0.7f).coerceAtLeast(0f)
                        val h = (safeRestTopPx + extra).coerceIn(0f, maxH).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = h, maxHeight = h)
                        )
                        layout(placeable.width, h) {
                            placeable.place(0, 0)
                        }
                    }
                    .graphicsLayer { alpha = heroAlpha }
                    .then(
                        if (heroBlurDp > 0.2.dp) Modifier.blur(heroBlurDp, BlurredEdgeTreatment.Unbounded)
                        else Modifier
                    )
            ) {
                heroContent(isArtShowcase && isHeroActive)
            }
        }

        // Layer 2: Unified drawer-style rounded sheet — translated purely in GPU graphicsLayer (120fps, 0 recomposition)
        val sheetHeightDp = with(density) {
            computeHeroSheetHeightPx(containerHeightPx, safeRestTopPx, headerChromeHeightPx).toDp()
        }
        val effectiveSheetColor = if (!isRounded && transparentSheetWhenFlat) Color.Transparent else sheetBgColor
        val sheetIsTranslucent = isRounded && transparentSheetWhenFlat
        Surface(
            shape = RoundedCornerShape(topStart = safeTopCorner, topEnd = safeTopCorner),
            color = effectiveSheetColor,
            shadowElevation = if (isRounded && !sheetIsTranslucent) 12.dp else 0.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(sheetHeightDp)
                .graphicsLayer {
                    val extra = extraDragAnim.value.coerceIn(softMinExtraPx, softMaxExtraPx)
                    val maxY = (containerHeightPx - headerChromeHeightPx * 0.7f).coerceAtLeast(0f)
                    translationY = (safeRestTopPx + extra).coerceIn(0f, maxY)
                }
                .drawerBottomBleed(effectiveSheetColor)
                .then(
                    if (sheetIsTranslucent) {
                        Modifier.drawerOpenBottomBorder(
                            color = colors.outlineVariant.copy(alpha = 0.34f),
                            cornerRadius = safeTopCorner
                        )
                    } else Modifier
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                val dragMod = if (isHeroActive && maxExtraDragPx > 1f) {
                    Modifier.pointerInput(isHeroActive, maxExtraDragPx, animationsEnabled) {
                        val velocityTracker = VelocityTracker()
                        var rawAccumulator = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                isDraggingSheet = true
                                rawAccumulator = extraDragAnim.value.coerceIn(0f, maxExtraDragPx)
                                scope.launch { extraDragAnim.stop() }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                rawAccumulator += dragAmount
                                val next = when {
                                    rawAccumulator < 0f -> {
                                        if (animationsEnabled) (rawAccumulator * 0.18f).coerceAtLeast(-overdragLimitPx) else 0f
                                    }
                                    rawAccumulator > maxExtraDragPx -> {
                                        if (animationsEnabled) {
                                            maxExtraDragPx + ((rawAccumulator - maxExtraDragPx) * 0.18f).coerceAtMost(overdragLimitPx)
                                        } else maxExtraDragPx
                                    }
                                    else -> rawAccumulator
                                }
                                velocityTracker.addPosition(change.uptimeMillis, Offset(0f, next))
                                scope.launch { extraDragAnim.snapTo(next) }
                            },
                            onDragEnd = {
                                isDraggingSheet = false
                                val velocityY = velocityTracker.calculateVelocity().y
                                val nextShowcase = resolveHeroSheetShowcaseDetent(
                                    wasShowcase = isArtShowcase,
                                    offsetPx = clampHeroExtraDrag(extraDragAnim.value, maxExtraDragPx),
                                    maxExtraDragPx = maxExtraDragPx,
                                    velocityY = velocityY
                                )
                                animateToShowcase(nextShowcase, releaseVelocityY = velocityY)
                            },
                            onDragCancel = {
                                isDraggingSheet = false
                                animateToShowcase(isArtShowcase)
                            }
                        )
                    }
                } else Modifier

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { sz ->
                            if (sz.height > 0) headerChromeHeightPx = sz.height.toFloat()
                        }
                        .then(dragMod)
                        .then(
                            if (headerBlurDp > 0.2.dp) Modifier.blur(headerBlurDp, BlurredEdgeTreatment.Unbounded)
                            else Modifier
                        )
                ) {
                    if (heroVisibleProgress > 0.001f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp * heroVisibleProgress)
                                .graphicsLayer { alpha = heroVisibleProgress }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (isHeroActive) animateToShowcase(!isArtShowcase)
                                },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 2.dp)
                                    .width(notchWidth.coerceAtLeast(24.dp))
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(notchColor)
                            )
                        }
                    }
                    headerContent()
                }

                androidx.compose.runtime.CompositionLocalProvider(
                    LocalHeroSheetMetrics provides HeroSheetMetrics(
                        heroVisibleProgress = heroVisibleProgress,
                        fullBodyHeightDp = fullBodyHeightDp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                val extra = clampHeroExtraDrag(extraDragAnim.value, maxExtraDragPx)
                                val frac = if (maxExtraDragPx > 1f) (extra / maxExtraDragPx).coerceIn(0f, 1f) else 0f
                                alpha = (1f - frac * 1.25f).coerceIn(0f, 1f)
                            }
                    ) {
                        bodyContent()
                    }
                }
            }
        }
    }
}

/**
 * Shared glass media switcher pill (Video / Fanart / Screenshot) reused between
 * dual-screen [GameHubSecondaryPreview] and single-screen expanded [PocketHubSingleScreenGameHero].
 */
@Composable
internal fun HubMediaGalleryPill(
    items: List<Pair<Int, String>>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.size <= 1) return
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.46f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(3.dp)
        ) {
            items.forEachIndexed { idx, (labelRes, _) ->
                val active = idx == selectedIndex
                Surface(
                    shape = CircleShape,
                    color = if (active) colors.primary else Color.Transparent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSelectIndex(idx) }
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) colors.onPrimary else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

/**
 * Single-screen Hero foreground for Step 1 (Systems): publishes the active/slideshow artwork
 * to [GameLibraryRepository] so [GameHubWindowBackdrop] renders it full-bleed behind the status bar
 * and behind the rounded top corners of the drawer-style sheet below, while keeping the system logo
 * and library stats centered above the sheet.
 */
@Composable
internal fun PocketHubSingleScreenSystemHero(
    collection: GameHubCollection,
    gamesInCollection: List<GameEntry>,
    prefs: LauncherPrefs,
    screenKey: String,
    isHeroActive: Boolean,
    modifier: Modifier = Modifier
) {
    val themeAssets by EsDeThemeLoader.activeAssets.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()

    val artGames = remember(gamesInCollection, prefs.gameHubSystemFeaturedGames, collection.key) {
        val withArt = gamesInCollection.filter { !it.effectiveBackdropUri.isNullOrBlank() }
        val featuredId = (collection as? GameHubCollection.System)?.system?.id?.let {
            prefs.gameHubSystemFeaturedGames[it]
        }
        val featured = featuredId?.let { id -> withArt.firstOrNull { it.id == id } }
        if (featured != null) listOf(featured) + withArt.filterNot { it.id == featured.id } else withArt
    }

    val heroLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var slideIdx by remember(collection.key) { mutableIntStateOf(0) }
    LaunchedEffect(heroLifecycleOwner, collection.key, artGames.size, prefs.gameHubSlideshowEnabled, prefs.gameHubSlideshowIntervalSec, isHeroActive) {
        slideIdx = 0
        if (isHeroActive && prefs.gameHubSlideshowEnabled && artGames.size > 1) {
            val intervalMs = prefs.gameHubSlideshowIntervalSec.coerceIn(4, 20) * 1000L
            heroLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(intervalMs)
                    slideIdx = (slideIdx + 1) % artGames.size
                }
            }
        }
    }

    val activeGame = artGames.getOrNull(slideIdx)
    val artUri = activeGame?.effectiveBackdropUri
    LaunchedEffect(isHeroActive, screenKey, artUri) {
        if (isHeroActive) {
            GameLibraryRepository.setSingleScreenHeroBackdrop(screenKey, active = true, artUri = artUri)
        }
    }

    val logoKey = when (collection) {
        is GameHubCollection.System -> collection.system.id
        GameHubCollection.All -> "all"
        GameHubCollection.Favorites -> "favorites"
        GameHubCollection.Recents -> "recents"
        is GameHubCollection.Custom -> com.pocketlauncher.util.TextNormalization
            .stripDiacritics(collection.collection.name)
            .lowercase(java.util.Locale.ROOT)
            .replace(Regex("""[^a-z0-9]+"""), "")
            .takeIf { it.isNotBlank() }
        is GameHubCollection.Smart -> smartCollectionThemeSlug(collection.smartCollection).takeIf { it.isNotBlank() }
    }
    val logoUri = remember(themeAssets, logoKey) {
        if (logoKey != null) themeAssets.systemLogos[logoKey] else null
    }
    val beatenCount = remember(gamesInCollection, raSummaries) {
        gamesInCollection.count { it.isBeaten(raSummaries[it.id]) }
    }
    val totalPlaytime = remember(gamesInCollection) {
        gamesInCollection.sumOf { it.playTimeSeconds }
    }
    val revealFracState = remember(screenKey) {
        GameLibraryRepository.singleScreenHeroRevealFracState(screenKey)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(bottom = 18.dp)
                .graphicsLayer {
                    val frac = revealFracState.floatValue.coerceIn(0f, 1f)
                    val s = 1f + (0.35f * frac)
                    scaleX = s
                    scaleY = s
                }
        ) {
            if (!logoUri.isNullOrBlank()) {
                RemoteOrLocalImage(
                    uriString = logoUri,
                    contentDescription = collection.label(),
                    maxDimension = 512,
                    contentScale = ContentScale.Fit,
                    showPlaceholder = false,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(62.dp)
                )
            } else {
                Text(
                    text = collection.label(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.72f),
                            offset = Offset(0f, 3f),
                            blurRadius = 10f
                        )
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            HeroStatChip(
                icon = Icons.Rounded.SportsEsports,
                text = gamesInCollection.size.toString()
            )
            if (beatenCount > 0) {
                HeroStatChip(
                    icon = Icons.Rounded.EmojiEvents,
                    text = beatenCount.toString(),
                    accent = true
                )
            }
            if (totalPlaytime > 0L) {
                HeroStatChip(
                    icon = Icons.Rounded.Schedule,
                    text = GameLibraryUtils.formatPlayTime(totalPlaytime)
                )
            }
        }
    }
}

/**
 * Single-screen Hero foreground for Step 2 (Games): publishes the selected game's fanart/screenshot
 * to [GameLibraryRepository] so [GameHubWindowBackdrop] renders it full-bleed behind the status bar
 * and behind the rounded top corners of the drawer-style sheet below.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PocketHubSingleScreenGameHero(
    game: GameEntry?,
    prefs: LauncherPrefs,
    screenKey: String,
    isHeroActive: Boolean,
    isExpandedShowcase: Boolean = false,
    onOpenInfo: (GameEntry) -> Unit,
    onOpenManual: ((GameEntry) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val animEnabled = LocalAnimationsEnabled.current
    val motionScheme = MaterialTheme.motionScheme

    val galleryItems = remember(
        game?.id,
        game?.videoUri,
        game?.fanartUri,
        game?.screenshotUri
    ) {
        buildList {
            game?.videoUri?.let { add(R.string.game_hub_gallery_video to it) }
            game?.fanartUri?.let { add(R.string.game_hub_gallery_fanart to it) }
            game?.screenshotUri?.let { add(R.string.game_hub_gallery_screenshot to it) }
        }
    }
    var galleryIndex by remember(game?.id) { mutableIntStateOf(0) }
    val safeGalleryIdx = if (galleryItems.isEmpty()) 0 else galleryIndex.coerceIn(0, galleryItems.lastIndex)
    val activeGalleryItem = if (isExpandedShowcase) galleryItems.getOrNull(safeGalleryIdx) else null
    val activeVideoUri = if (isExpandedShowcase && activeGalleryItem?.first == R.string.game_hub_gallery_video) {
        activeGalleryItem.second
    } else null
    val bgUri = if (activeVideoUri != null) {
        game?.effectiveBackdropUri
    } else {
        activeGalleryItem?.second ?: game?.effectiveBackdropUri
    }
    LaunchedEffect(isHeroActive, screenKey, bgUri, activeVideoUri) {
        if (isHeroActive) {
            GameLibraryRepository.setSingleScreenHeroBackdrop(
                screenKey = screenKey,
                active = true,
                artUri = bgUri,
                videoUri = activeVideoUri
            )
        }
    }

    val marqueeUri = game?.let { it.marqueeUri ?: it.titlescreenUri }
    val system = remember(game?.systemId) { game?.systemId?.let { GameSystem.fromId(it) } }
    val raSummary = game?.let { raSummaries[it.id] }
    val isBeaten = game?.isBeaten(raSummary) == true
    val revealFracState = remember(screenKey) {
        GameLibraryRepository.singleScreenHeroRevealFracState(screenKey)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (game != null) {
            // Top bar: scrollable media gallery switcher (when expanded) + Manual & Info buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isExpandedShowcase && galleryItems.size > 1,
                        enter = if (animEnabled) {
                            fadeIn(motionScheme.defaultEffectsSpec()) +
                                scaleIn(motionScheme.defaultSpatialSpec(), initialScale = 0.86f) +
                                slideInVertically(motionScheme.defaultSpatialSpec()) { -it / 3 }
                        } else EnterTransition.None,
                        exit = if (animEnabled) {
                            fadeOut(motionScheme.fastEffectsSpec()) +
                                scaleOut(motionScheme.fastSpatialSpec(), targetScale = 0.88f) +
                                slideOutVertically(motionScheme.fastSpatialSpec()) { -it / 3 }
                        } else ExitTransition.None
                    ) {
                        HubMediaGalleryPill(
                            items = galleryItems,
                            selectedIndex = safeGalleryIdx,
                            onSelectIndex = { galleryIndex = it }
                        )
                    }
                }
                if (onOpenManual != null && !game.manualUri.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        IconButton(
                            onClick = { onOpenManual(game) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = stringResource(R.string.manual_viewer_button),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    IconButton(
                        onClick = { onOpenInfo(game) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = stringResource(R.string.pocket_hub_game_info_title),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Centered game banner / title — scales continuously 1.0x -> 1.35x tied to sheet drag progress
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 18.dp)
                    .graphicsLayer {
                        val frac = revealFracState.floatValue.coerceIn(0f, 1f)
                        val s = 1f + (0.35f * frac)
                        scaleX = s
                        scaleY = s
                    }
            ) {
                if (prefs.gameHubShowMarquee && !marqueeUri.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = marqueeUri,
                        contentDescription = game.cleanTitle,
                        maxDimension = 720,
                        contentScale = ContentScale.Fit,
                        showPlaceholder = false,
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(65.dp)
                    )
                } else {
                    Text(
                        text = game.cleanTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.78f),
                                offset = Offset(0f, 2f),
                                blurRadius = 8f
                            )
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Centered key metadata strip along bottom (Year · Genre · ★ /5 · Playtime · RA · Emulator)
            val heroContext = androidx.compose.ui.platform.LocalContext.current
            val heroInstalledEmulators = remember(game.systemId, game.androidComponentName) {
                if (game.androidComponentName != null) emptyList()
                else com.pocketlauncher.data.games.EmulatorCatalog.getInstalledEmulatorsForSystem(heroContext, game.systemId)
            }
            val heroEmulatorBadge = remember(
                game.id,
                game.customEmulatorPackage,
                game.customRetroArchCore,
                prefs.gameHubSystemEmulators,
                prefs.gameHubRetroArchCores,
                heroInstalledEmulators
            ) {
                com.pocketlauncher.data.games.EmulatorCatalog.resolveEmulatorBadge(
                    context = heroContext,
                    game = game,
                    prefs = prefs,
                    installedForSystem = heroInstalledEmulators
                )
            }
            val heroEmulatorIcon = rememberPackageIconBitmap(heroEmulatorBadge?.packageName)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                val meta = remember(game.releaseYear, game.genre) {
                    listOfNotNull(
                        game.releaseYear?.takeIf { it.isNotBlank() },
                        game.genre?.takeIf { it.isNotBlank() }?.substringBefore(",")?.trim()
                    ).joinToString(" · ")
                }
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                game.rating?.let { r ->
                    GameLibraryUtils.normalizeRating(r)?.takeIf { it > 0f }?.let { norm ->
                        HeroStatChip(
                            icon = Icons.Rounded.Star,
                            text = String.format(java.util.Locale.US, "%.1f", norm * 5f)
                        )
                    }
                }
                if (game.isMultiDisc) {
                    HeroStatChip(
                        icon = Icons.Rounded.Album,
                        text = game.discs.size.toString()
                    )
                }
                if (game.playTimeSeconds > 0L) {
                    HeroStatChip(
                        icon = Icons.Rounded.Schedule,
                        text = GameLibraryUtils.formatPlayTime(game.playTimeSeconds)
                    )
                }
                if (raSummary != null && raSummary.numTotal > 0) {
                    val earned = maxOf(raSummary.numAwarded, raSummary.numAwardedHardcore)
                    HeroStatChip(
                        icon = Icons.Rounded.EmojiEvents,
                        text = "$earned/${raSummary.numTotal}",
                        accent = isBeaten || earned > 0
                    )
                } else if (isBeaten) {
                    HeroStatChip(
                        icon = Icons.Rounded.EmojiEvents,
                        text = "✓",
                        accent = true
                    )
                }
                heroEmulatorBadge?.let { badge ->
                    HeroStatChip(
                        icon = Icons.Rounded.SportsEsports,
                        iconBitmap = heroEmulatorIcon,
                        text = badge.label,
                        accent = false
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Boolean = false,
    iconBitmap: androidx.compose.ui.graphics.ImageBitmap? = null
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (accent) colors.primary.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) colors.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(
                start = if (iconBitmap != null) 5.dp else 8.dp,
                end = 8.dp,
                top = 3.dp,
                bottom = 3.dp
            )
        ) {
            if (iconBitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = iconBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accent) colors.primary else Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Standard stacked dual-screen icon matching PocketLauncher's dual-screen glyph
 * (wider top display rectangle above a narrower bottom display rectangle).
 */
@Composable
internal fun DualScreenMiniIcon(
    tint: Color,
    size: androidx.compose.ui.unit.Dp = 20.dp
) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = (w * 0.085f).coerceAtLeast(1.4.dp.toPx()))
        val radius = androidx.compose.ui.geometry.CornerRadius(w * 0.13f, w * 0.13f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.08f),
            size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.38f),
            cornerRadius = radius,
            style = stroke
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.56f),
            size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.36f),
            cornerRadius = radius,
            style = stroke
        )
    }
}
