package com.pocketlauncher.ui.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.games.EsDeThemeLoader
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import com.pocketlauncher.ui.theme.pocketHubColorScheme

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
    val activeHost by GameLibraryRepository.activeHostScreen.collectAsState()
    val selectedGame by GameLibraryRepository.selectedGame.collectAsState()
    val companionBackdropUri by GameLibraryRepository.companionBackdropUri.collectAsState()
    val companionVideoUri by GameLibraryRepository.companionVideoUri.collectAsState()
    val hubSettingsBlurFracState = remember(screenKey) { GameLibraryRepository.hubSettingsBlurFractionState(screenKey) }
    val hubModalDimFracState = remember(screenKey) { GameLibraryRepository.hubModalDimFractionState(screenKey) }
    val liveBackdropAlphaState = remember(screenKey) { GameLibraryRepository.liveBackdropAlphaState(screenKey) }
    val isCompanion = prefs.isPocketHubDualScreen() && (
        prefs.gameHubPreferredHostScreen != screenKey ||
            (activeHost != null && activeHost != screenKey)
        )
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
        val pick = featured?.takeIf { !it.fanartUri.isNullOrBlank() || !it.screenshotUri.isNullOrBlank() || !it.coverUri.isNullOrBlank() }
            ?: pool.firstOrNull { !it.fanartUri.isNullOrBlank() || !it.screenshotUri.isNullOrBlank() }
            ?: pool.firstOrNull { !it.coverUri.isNullOrBlank() }
        pick?.let { it.fanartUri ?: it.screenshotUri ?: it.coverUri }
    }
    val bgUri = remember(
        isCompanion,
        companionArtUri,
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
            prefs.gameHubUseGameArtBackdrop -> focusedSystemGameArtUri
            !prefs.gameHubThemeUseBackgrounds -> null
            else -> themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, focusedSysId)
        }
    }
    val useWallpaper = !isCompanion && prefs.gameHubUseLauncherWallpaper
    val baseSurfaceColor = if (useWallpaper) {
        hubSurfaceColor.copy(alpha = (1f - drawerTransparency.coerceIn(0f, 1f)).coerceIn(0.10f, 0.92f))
    } else {
        hubSurfaceColor
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = liveBackdropAlphaState.floatValue }
            .background(baseSurfaceColor)
    ) {
        AnimatedContent(
            targetState = bgUri,
            transitionSpec = {
                if (!animationsEnabled) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else if (isCompanion) {
                    val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    (fadeIn(tween(520, easing = ease)) +
                        scaleIn(tween(680, easing = ease), initialScale = 1.07f)) togetherWith
                        (fadeOut(tween(420, easing = ease)) +
                            scaleOut(tween(520, easing = ease), targetScale = 0.97f))
                } else {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                }
            },
            label = "hubWindowBgTransition"
        ) { targetUri ->
            if (!targetUri.isNullOrBlank()) {
                val baseBlurDp = (if (isCompanion) prefs.gameHubCompanionBlurDp else prefs.gameHubBackdropBlurDp).toFloat()
                val hubBlurFrac = hubSettingsBlurFracState.floatValue
                val blurDp = if (hubBlurFrac > 0.01f) maxOf(baseBlurDp, 14f * hubBlurFrac) else baseBlurDp
                val applyBlur = blurDp > 0.2f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isCompanion) {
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
                            .then(
                                if (applyBlur) {
                                    Modifier.blur(
                                        radius = blurDp.dp,
                                        edgeTreatment = BlurredEdgeTreatment.Rectangle
                                    )
                                } else Modifier
                            )
                    )
                    val dim = if (isCompanion) {
                        prefs.gameHubCompanionDim.coerceIn(0f, 0.95f)
                    } else {
                        prefs.gameHubBackdropDim.coerceIn(0f, 0.95f)
                    }
                    if (dim > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = dim))
                        )
                    }
                }
            }
        }
        val activeCompanionVideo = if (isCompanion) companionVideoUri else null
        if (!activeCompanionVideo.isNullOrBlank()) {
            GamePreviewVideoLayer(
                videoUri = activeCompanionVideo,
                dimAlpha = prefs.gameHubCompanionDim.coerceIn(0f, 0.95f),
                soundEnabled = prefs.gameHubVideoSoundEnabled,
                modifier = Modifier.fillMaxSize()
            )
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
