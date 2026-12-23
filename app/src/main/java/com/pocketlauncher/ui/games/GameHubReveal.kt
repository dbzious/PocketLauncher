package com.pocketlauncher.ui.games

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    val hubSurfaceColor = pocketHubColorScheme(prefs).surface
    val themeAssets by EsDeThemeLoader.activeAssets.collectAsState()
    val focusedCollectionKey by GameLibraryRepository.focusedCollectionKey.collectAsState()
    val activeHost by GameLibraryRepository.activeHostScreen.collectAsState()
    val selectedGame by GameLibraryRepository.selectedGame.collectAsState()
    val companionBackdropUri by GameLibraryRepository.companionBackdropUri.collectAsState()
    val liveBackdropAlphaState = remember(screenKey) { GameLibraryRepository.liveBackdropAlphaState(screenKey) }
    val isCompanion = (prefs.isDualScreenActive() && prefs.gameHubPreferredHostScreen != screenKey) ||
        (activeHost != null && activeHost != screenKey)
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
    val bgUri = remember(
        isCompanion,
        companionArtUri,
        prefs.gameHubUseLauncherWallpaper,
        prefs.gameHubThemeUseBackgrounds,
        prefs.gameHubThemeBgVariant,
        focusedSysId,
        themeAssets
    ) {
        when {
            isCompanion -> companionArtUri
            prefs.gameHubUseLauncherWallpaper -> null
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
        Crossfade(
            targetState = bgUri,
            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.defaultEffectsSpec() else tween(0),
            label = "hubWindowBgCrossfade"
        ) { targetUri ->
            if (!targetUri.isNullOrBlank()) {
                val blurDp = if (isCompanion) prefs.gameHubCompanionBlurDp else prefs.gameHubBackdropBlurDp
                val applyBlur = blurDp > 0
                Box(modifier = Modifier.fillMaxSize()) {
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
    }
}
