package com.pocketlauncher.ui.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EsDeThemeLoader
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import com.pocketlauncher.ui.theme.pocketHubColorScheme

private data class HubBackdropFrameState(
    val uri: String?,
    val isCompanion: Boolean,
    val useWallpaper: Boolean,
    val baseBlurDp: Float,
    val dim: Float
)

/**
 * Full-window backdrop (covering status and navigation bars) for PocketHub.
 * Renders the solid theme/AMOLED surface and, when a theme background or companion
 * artwork is active, renders it continuously behind the system bars too.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameHubWindowBackdrop(
    prefs: LauncherPrefs,
    screenKey: String,
    drawerTransparency: Float = 0.25f,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val hubColorScheme = pocketHubColorScheme(prefs)
    val hubSurfaceColor = hubColorScheme.surface
    val themeAssets by EsDeThemeLoader.activeAssets.collectAsState()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val focusedCollectionKey by GameLibraryRepository.focusedCollectionKey.collectAsState()
    val selectedGame by GameLibraryRepository.selectedGame.collectAsState()
    val companionBackdropUri by GameLibraryRepository.companionBackdropUri.collectAsState()
    val companionVideoUri by GameLibraryRepository.companionVideoUri.collectAsState()
    val hubSettingsBlurFracState = remember(screenKey) { GameLibraryRepository.hubSettingsBlurFractionState(screenKey) }
    val searchBackdropBlurFracState = remember(screenKey) { GameLibraryRepository.searchBackdropBlurFractionState(screenKey) }
    val hubModalDimFracState = remember(screenKey) { GameLibraryRepository.hubModalDimFractionState(screenKey) }
    val liveBackdropAlphaState = remember(screenKey) { GameLibraryRepository.liveBackdropAlphaState(screenKey) }
    val singleScreenHero by remember(screenKey) { GameLibraryRepository.singleScreenHeroState(screenKey) }.collectAsState()
    val singleScreenHeroBottomPxState = remember(screenKey) { GameLibraryRepository.singleScreenHeroBottomPxState(screenKey) }
    val singleScreenHeroRevealFracState = remember(screenKey) { GameLibraryRepository.singleScreenHeroRevealFracState(screenKey) }
    val singleHeroAlpha by animateFloatAsState(
        targetValue = if (singleScreenHero.active) 1f else 0f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "singleScreenHeroBackdropAlpha"
    )
    val isCompanion = prefs.isPocketHubDualScreen() && prefs.gameHubPreferredHostScreen != screenKey
    val companionArtUri = remember(isCompanion, companionBackdropUri, selectedGame) {
        if (!isCompanion) null
        else companionBackdropUri ?: selectedGame?.let { it.fanartUri ?: it.screenshotUri ?: it.coverUri }
    }
    val focusedSysId = remember(focusedCollectionKey) {
        when {
            focusedCollectionKey == null -> null
            focusedCollectionKey == GameHubCollection.All.key -> "all"
            focusedCollectionKey == GameHubCollection.Favorites.key -> "favorites"
            focusedCollectionKey == GameHubCollection.Recents.key -> "recents"
            focusedCollectionKey!!.startsWith("custom:") -> null
            focusedCollectionKey!!.startsWith("sys:") -> focusedCollectionKey!!.removePrefix("sys:")
            else -> focusedCollectionKey
        }
    }
    val focusedSystemGameArtUri = remember(
        isCompanion,
        prefs.gameHubUseGameArtBackdrop,
        prefs.gameHubSystemFeaturedGames,
        focusedSysId,
        libraryState.games,
        hiddenGameIds
    ) {
        if (isCompanion || !prefs.gameHubUseGameArtBackdrop) return@remember null
        val visible = libraryState.games.filter { it.id !in hiddenGameIds }
        val pool = when (focusedSysId) {
            null, "all" -> visible
            "favorites" -> visible.filter { it.isFavorite }
            "recents" -> GameHubNavigation.recentGames(visible)
            else -> visible.filter { it.systemId == focusedSysId }
        }
        val featuredId = focusedSysId?.let { prefs.gameHubSystemFeaturedGames[it] }
        val featured = featuredId?.let { id -> pool.firstOrNull { it.id == id } }
        val pick = featured?.takeIf { !it.effectiveBackdropUri.isNullOrBlank() }
            ?: pool.firstOrNull { !it.fanartUri.isNullOrBlank() || !it.screenshotUri.isNullOrBlank() }
            ?: pool.firstOrNull { !it.effectiveBackdropUri.isNullOrBlank() }
        pick?.effectiveBackdropUri
    }
    val bgUri = remember(
        isCompanion,
        companionArtUri,
        selectedGame,
        prefs.gameHubUseLauncherWallpaper,
        prefs.gameHubUseGameArtBackdrop,
        focusedSystemGameArtUri,
        prefs.gameHubThemeUseBackgrounds,
        prefs.gameHubThemeBgVariant,
        focusedSysId,
        themeAssets
    ) {
        when {
            isCompanion -> companionArtUri
            prefs.gameHubUseLauncherWallpaper -> null
            prefs.gameHubUseGameArtBackdrop ->
                selectedGame?.effectiveBackdropUri ?: focusedSystemGameArtUri
            !prefs.gameHubThemeUseBackgrounds -> null
            else -> themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, focusedSysId)
        }
    }
    val useWallpaper = !isCompanion && prefs.gameHubUseLauncherWallpaper
    val densityValue = LocalDensity.current.density
    val searchOverlayOpen by GameLibraryRepository.searchOverlayOpen.collectAsState()
    val isSearchBlurActive by remember(searchBackdropBlurFracState, liveBackdropAlphaState) {
        derivedStateOf {
            liveBackdropAlphaState.floatValue > 0.01f && searchBackdropBlurFracState.floatValue > 0.001f
        }
    }
    val searchTargetBlurDp = maxOf(22f, LauncherSettings.blurFractionToRenderDp(1f, densityValue))
    val hasActiveSingleHeroArt = !isCompanion && singleScreenHero.active && !singleScreenHero.artUri.isNullOrBlank()
    val currentLiveArtUri = bgUri ?: singleScreenHero.artUri.takeIf { hasActiveSingleHeroArt }
    var frozenSearchArtUri by remember(screenKey) { mutableStateOf<String?>(null) }
    if (!searchOverlayOpen && !isSearchBlurActive) {
        frozenSearchArtUri = currentLiveArtUri
    }
    val useBlurredHubArtOverlay = !useWallpaper || hasActiveSingleHeroArt || (!frozenSearchArtUri.isNullOrBlank() && isSearchBlurActive)
    val backdropFrameState = HubBackdropFrameState(
        uri = bgUri,
        isCompanion = isCompanion,
        useWallpaper = useWallpaper,
        baseBlurDp = LauncherSettings.blurFractionToRenderDp(
            if (isCompanion) prefs.gameHubCompanionBlur else prefs.gameHubBackdropBlur,
            densityValue
        ),
        dim = (if (isCompanion) prefs.gameHubCompanionDim else prefs.gameHubBackdropDim).coerceIn(0f, 1f)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = liveBackdropAlphaState.floatValue }
    ) {
        val swapDir = if (screenKey == "secondary") -1 else 1
        AnimatedContent(
            targetState = backdropFrameState,
            contentKey = { Triple(it.uri, it.isCompanion, it.useWallpaper) },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val transform = if (!animationsEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else if (initialState.isCompanion != targetState.isCompanion) {
                    val slideSpec = tween<IntOffset>(durationMillis = 160, easing = FastOutSlowInEasing)
                    if (targetState.isCompanion) {
                        val enter = slideInVertically(slideSpec) { (it * 0.12f * swapDir).toInt() } +
                            fadeIn(tween(150))
                        val exit = if (initialState.useWallpaper) {
                            fadeOut(tween(120, delayMillis = 60))
                        } else {
                            slideOutVertically(slideSpec) { (it * 0.12f * swapDir).toInt() } +
                                fadeOut(tween(110))
                        }
                        (enter togetherWith exit).apply { targetContentZIndex = 1f }
                    } else {
                        val enter = if (targetState.useWallpaper) {
                            fadeIn(tween(90))
                        } else {
                            slideInVertically(slideSpec) { (it * 0.12f * swapDir).toInt() } +
                                fadeIn(tween(150))
                        }
                        val exit = slideOutVertically(slideSpec) { (it * 0.12f * swapDir).toInt() } +
                            fadeOut(tween(140))
                        (enter togetherWith exit).apply {
                            targetContentZIndex = if (targetState.useWallpaper) -1f else 1f
                        }
                    }
                } else if (targetState.isCompanion) {
                    val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    ((fadeIn(tween(520, easing = ease)) +
                        scaleIn(tween(680, easing = ease), initialScale = 1.07f)) togetherWith
                        (fadeOut(tween(180, delayMillis = 360, easing = ease)) +
                            scaleOut(tween(520, easing = ease), targetScale = 0.97f))).apply {
                        targetContentZIndex = 1f
                    }
                } else {
                    (fadeIn(tween(240)) togetherWith fadeOut(tween(180, delayMillis = 120))).apply {
                        targetContentZIndex = 1f
                    }
                }
                transform.using(null)
            },
            label = "hubWindowBgTransition"
        ) { frame ->
            val targetUri = frame.uri
            if (frame.useWallpaper) {
                val effectiveWallpaperDim = if (!useBlurredHubArtOverlay && isSearchBlurActive) {
                    val frac = searchBackdropBlurFracState.floatValue.coerceIn(0f, 1f)
                    val targetDim = frame.dim.coerceAtMost(0.32f)
                    frame.dim + (targetDim - frame.dim) * frac
                } else {
                    frame.dim
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(hubSurfaceColor.copy(alpha = effectiveWallpaperDim))
                )
            } else if (!targetUri.isNullOrBlank()) {
                val frameIsCompanion = frame.isCompanion
                val baseBlurDp = frame.baseBlurDp
                val hubBlurFrac = hubSettingsBlurFracState.floatValue
                val blurDp = if (hubBlurFrac > 0.01f) maxOf(baseBlurDp, 14f * hubBlurFrac) else baseBlurDp
                val applyBlur = blurDp > 0.2f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(hubSurfaceColor)
                        .then(
                            if (frameIsCompanion) {
                                Modifier.drawWithContent {
                                    drawContent()
                                    val w = size.width
                                    val h = size.height
                                    // Clean, natural photographic elliptical vignette (bright untouched center, soft dark charcoal edges/corners)
                                    val ovalCenter = Offset(w * 0.50f, h * 0.48f)
                                    val rx = w * 0.56f
                                    val ry = h * 0.54f
                                    val baseRadius = minOf(rx, ry).coerceAtLeast(1f)
                                    val vignetteColor = Color(0xFF14151A)
                                    withTransform({
                                        scale(
                                            scaleX = rx / baseRadius,
                                            scaleY = ry / baseRadius,
                                            pivot = ovalCenter
                                        )
                                    }) {
                                        drawRect(
                                            brush = Brush.radialGradient(
                                                colorStops = arrayOf(
                                                    0.00f to Color.Transparent,
                                                    0.48f to Color.Transparent,
                                                    0.72f to vignetteColor.copy(alpha = 0.22f),
                                                    0.88f to vignetteColor.copy(alpha = 0.62f),
                                                    1.00f to vignetteColor.copy(alpha = 0.88f)
                                                ),
                                                center = ovalCenter,
                                                radius = baseRadius
                                            ),
                                            topLeft = Offset(-w, -h),
                                            size = Size(w * 3f, h * 3f)
                                        )
                                    }
                                    // Subtle edge grounding at top/bottom for corner pills without muddying center art
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.00f to vignetteColor.copy(alpha = 0.34f),
                                                0.16f to Color.Transparent,
                                                0.78f to Color.Transparent,
                                                1.00f to vignetteColor.copy(alpha = 0.50f)
                                            )
                                        ),
                                        size = size
                                    )
                                }
                            } else Modifier
                        )
                ) {
                    RemoteOrLocalImage(
                        uriString = targetUri,
                        contentDescription = null,
                        maxDimension = 960,
                        contentScale = ContentScale.Crop,
                        showPlaceholder = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(
                                radius = if (applyBlur) blurDp.dp else 0.dp,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle
                            )
                    )
                    val dim = frame.dim
                    if (dim > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = dim))
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(hubSurfaceColor)
                )
            }
        }
        val activeCompanionVideo = if (isCompanion) companionVideoUri else null
        if (!activeCompanionVideo.isNullOrBlank()) {
            GamePreviewVideoLayer(
                videoUri = activeCompanionVideo,
                dimAlpha = prefs.gameHubCompanionDim.coerceIn(0f, 1f),
                soundEnabled = prefs.gameHubVideoSoundEnabled,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Full-bleed single-screen hero artwork/video extending behind the status bar and behind the
        // rounded top corners of the drawer-style sheet below. Clipped & scrimmed purely in GPU draw
        // phase so dragging the sheet never recomposes or re-measures the image.
        if (!isCompanion && singleHeroAlpha > 0.01f) {
            val density = LocalDensity.current
            val statusBarTopPx = WindowInsets.statusBars.getTop(density)
            val fallbackBandPx = with(density) { statusBarTopPx + 188.dp.toPx() }
            val hubBlurFrac = hubSettingsBlurFracState.floatValue
            val baseHeroBlurDp = LauncherSettings.blurFractionToRenderDp(prefs.gameHubHeroBlur, densityValue)
            val heroBlurDp = if (hubBlurFrac > 0.01f) maxOf(baseHeroBlurDp, 14f * hubBlurFrac).dp else baseHeroBlurDp.dp
            val baseHeroDim = prefs.gameHubHeroDim.coerceIn(0f, 1f)
            val sheetCutoutPath = remember { Path() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val sFrac = if (!useBlurredHubArtOverlay) searchBackdropBlurFracState.floatValue.coerceIn(0f, 1f) else 0f
                        alpha = singleHeroAlpha * (1f - sFrac)
                    }
                    .drawWithContent {
                        val measured = singleScreenHeroBottomPxState.floatValue
                        val sheetTop = (if (measured > 1f) measured else fallbackBandPx)
                            .coerceIn(0f, size.height.coerceAtLeast(1f))
                        val revealFrac = singleScreenHeroRevealFracState.floatValue.coerceIn(0f, 1f)
                        val cornerRadiusPx = with(density) { (32.dp - 6.dp * revealFrac).toPx() }
                        val clipBottom = (sheetTop + cornerRadiusPx + 2f)
                            .coerceIn(1f, size.height.coerceAtLeast(1f))
                        sheetCutoutPath.reset()
                        sheetCutoutPath.addRoundRect(
                            RoundRect(
                                left = 0f,
                                top = sheetTop,
                                right = size.width,
                                bottom = size.height + cornerRadiusPx + 4f,
                                topLeftCornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                                topRightCornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                                bottomRightCornerRadius = CornerRadius.Zero,
                                bottomLeftCornerRadius = CornerRadius.Zero
                            )
                        )
                        clipRect(left = 0f, top = 0f, right = size.width, bottom = clipBottom) {
                            clipPath(sheetCutoutPath, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                                if (baseHeroDim > 0.005f) {
                                    val effectiveDim = (baseHeroDim * (1f - 0.35f * revealFrac)).coerceIn(0f, 1f)
                                    val topAlpha = (effectiveDim * 0.85f + effectiveDim * effectiveDim * 0.15f).coerceIn(0f, 1f)
                                    val midAlpha = effectiveDim
                                    val bottomAlpha = (effectiveDim * 1.15f).coerceIn(0f, 1f)
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = topAlpha),
                                            0.48f to Color.Black.copy(alpha = midAlpha),
                                            1f to Color.Black.copy(alpha = bottomAlpha),
                                            startY = 0f,
                                            endY = clipBottom
                                        ),
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, clipBottom)
                                    )
                                }
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(
                            radius = if (heroBlurDp > 0.2.dp) heroBlurDp else 0.dp,
                            edgeTreatment = BlurredEdgeTreatment.Rectangle
                        )
                        .graphicsLayer {
                            if (animationsEnabled) {
                                val revealFrac = singleScreenHeroRevealFracState.floatValue.coerceIn(0f, 1f)
                                val parallaxScale = 1.05f - (0.05f * revealFrac)
                                scaleX = parallaxScale
                                scaleY = parallaxScale
                            }
                        }
                ) {
                    Crossfade(
                        targetState = singleScreenHero.artUri,
                        animationSpec = if (animationsEnabled) tween(260) else snap(),
                        label = "singleScreenHeroWindowArt"
                    ) { uri ->
                        if (!uri.isNullOrBlank()) {
                            RemoteOrLocalImage(
                                uriString = uri,
                                contentDescription = null,
                                maxDimension = 960,
                                contentScale = ContentScale.Crop,
                                showPlaceholder = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                hubColorScheme.primaryContainer.copy(alpha = 0.62f),
                                                hubColorScheme.surfaceContainerHigh
                                            )
                                        )
                                    )
                            )
                        }
                    }
                    val activeHeroVideo = singleScreenHero.videoUri
                    if (!activeHeroVideo.isNullOrBlank()) {
                        GamePreviewVideoLayer(
                            videoUri = activeHeroVideo,
                            dimAlpha = 0f,
                            soundEnabled = prefs.gameHubVideoSoundEnabled,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        // Dedicated GPU-composited full-bleed blurred overlay for Universal Search inside PocketHub.
        // Uses maxDimension = 960 (same cache key as the live backdrop/hero for a synchronous frame-0
        // cache hit) and a fixed blur radius faded cleanly by alpha over the frozen Hub art
        // (including behind status & navigation bars) so there is zero pop-in, zero RenderEffect
        // thrashing, and zero wallpaper/asset fighting.
        if (useBlurredHubArtOverlay && isSearchBlurActive) {
            val lockedArtUri = frozenSearchArtUri ?: currentLiveArtUri
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = searchBackdropBlurFracState.floatValue.coerceIn(0f, 1f) }
                    .background(hubSurfaceColor)
            ) {
                if (!lockedArtUri.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = lockedArtUri,
                        contentDescription = null,
                        maxDimension = 960,
                        contentScale = ContentScale.Crop,
                        showPlaceholder = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(
                                radius = searchTargetBlurDp.dp,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = maxOf(backdropFrameState.dim, 0.30f).coerceAtMost(0.55f)))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        hubColorScheme.primaryContainer.copy(alpha = 0.26f),
                                        hubSurfaceColor
                                    )
                                )
                            )
                    )
                }
            }
        }
        val modalDimFrac = hubModalDimFracState.floatValue
        if (modalDimFrac > 0.005f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Color.Black.copy(alpha = 0.52f * modalDimFrac))
            )
        }
    }
}
