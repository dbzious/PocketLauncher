package com.pocketlauncher.ui.games

import android.text.format.DateUtils
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.data.games.RetroAchievementsSummary
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameHubSecondaryPreview(
    game: GameEntry?,
    prefs: LauncherPrefs,
    primaryDisplayId: Int,
    enableSwipeUpDrawer: Boolean = true,
    onOpenAppDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val animationsEnabled = LocalAnimationsEnabled.current

    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val smartCollections by GameLibraryRepository.smartCollections.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val focusedCollectionKey by GameLibraryRepository.focusedCollectionKey.collectAsState()
    val activeSessionGame by GameLibraryRepository.activeSessionGame.collectAsState()
    val isGameRunningOnTop by GameLibraryRepository.isGameRunningOnTop.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val raLoadingIds by RetroAchievementsService.loadingGameIds.collectAsState()
    val scrapeProgress by GameScraper.progress.collectAsState()

    val displayGame = remember(game, activeSessionGame, isGameRunningOnTop) {
        com.pocketlauncher.data.games.PocketHubDualScreenPolicy.resolveCompanionDisplayGame(
            selectedGame = game,
            activeSessionGame = activeSessionGame,
            isGameRunningOnTop = isGameRunningOnTop
        )
    }
    val isNowPlaying = isGameRunningOnTop && activeSessionGame != null && displayGame?.id == activeSessionGame?.id

    var showEmulatorPicker by remember(displayGame?.id) { mutableStateOf(false) }
    var showOptionsDialog by remember(displayGame?.id) { mutableStateOf(false) }
    var showRaDialog by remember(displayGame?.id) { mutableStateOf(false) }
    var showManualViewer by remember(displayGame?.id) { mutableStateOf(false) }

    LaunchedEffect(prefs.gameHubRaUsername, prefs.gameHubRaApiKey, libraryState.games.size) {
        RetroAchievementsService.syncUserCompletionAwardsIfNeeded(context)
    }

    LaunchedEffect(displayGame?.id, prefs.gameHubRaUsername, prefs.gameHubRaApiKey) {
        if (displayGame != null && !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank()) {
            RetroAchievementsService.loadForGame(context, displayGame)
        }
    }

    fun launchOnPrimary(targetGame: GameEntry) {
        scope.launch {
            kotlinx.coroutines.yield()
            val preferredPkg = prefs.gameHubSystemEmulators[targetGame.systemId]
            val raCore = prefs.gameHubRetroArchCores[targetGame.systemId]
            val res = EmulatorCatalog.launchGame(
                context = context,
                game = targetGame,
                preferredSystemEmulatorPkg = preferredPkg,
                retroArchCoreFileName = raCore,
                targetDisplayId = primaryDisplayId
            )
            if (res.isFailure) {
                val isNoEmu = res.exceptionOrNull()?.message == "NO_EMULATOR"
                Toast.makeText(
                    context,
                    context.getString(if (isNoEmu) R.string.game_hub_no_emulator_toast else R.string.game_hub_launch_failed),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                GameLibraryRepository.onGameLaunchedOnTop(targetGame, prefs.gameHubAutoDimBottomOnLaunch)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            GameLibraryRepository.setCompanionVideoUri(null)
            if (GameLibraryRepository.activeHostScreen.value == null && !GameLibraryRepository.isGameRunningOnTop.value) {
                GameLibraryRepository.setCompanionBackdropUri(null)
            }
        }
    }

    val density = LocalDensity.current
    val swipeUpThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (enableSwipeUpDrawer) {
                    Modifier.pointerInput(Unit) {
                        var totalDy = 0f
                        var triggered = false
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f; triggered = false },
                            onVerticalDrag = { _, dragAmount ->
                                totalDy += dragAmount
                                if (!triggered && totalDy < -swipeUpThresholdPx) {
                                    triggered = true
                                    onOpenAppDrawer()
                                }
                            }
                        )
                    }
                } else Modifier
            ),
        color = Color.Transparent
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = displayGame,
            contentKey = { it?.id },
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val transform = if (animationsEnabled) {
                    val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    (fadeIn(tween(155, easing = ease)) +
                        slideInVertically(tween(160, easing = ease)) { (it * 0.008f).toInt() }) togetherWith
                        fadeOut(tween(100))
                } else EnterTransition.None togetherWith ExitTransition.None
                transform.using(null)
            },
            label = "gameHubSecondaryPreview"
        ) { target ->
            if (target == null) {
                LaunchedEffect(Unit) {
                    GameLibraryRepository.setCompanionVideoUri(null)
                }
                // Step 1 Companion View: System slideshow + stats + last played + permanent App Drawer button
                val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
                    libraryState.games.filter { g ->
                        g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
                    }
                }
                val activeCol = remember(focusedCollectionKey, customCollections, smartCollections) {
                    when {
                        focusedCollectionKey == null || focusedCollectionKey == GameHubCollection.All.key -> GameHubCollection.All
                        focusedCollectionKey == GameHubCollection.Favorites.key -> GameHubCollection.Favorites
                        focusedCollectionKey == GameHubCollection.Recents.key -> GameHubCollection.Recents
                        focusedCollectionKey?.startsWith("custom:") == true -> {
                            val id = focusedCollectionKey!!.removePrefix("custom:")
                            customCollections.firstOrNull { it.id == id }?.let { GameHubCollection.Custom(it) } ?: GameHubCollection.All
                        }
                        focusedCollectionKey?.startsWith("smart:") == true -> {
                            val id = focusedCollectionKey!!.removePrefix("smart:")
                            smartCollections.firstOrNull { it.id == id }?.let { GameHubCollection.Smart(it) } ?: GameHubCollection.All
                        }
                        focusedCollectionKey?.startsWith("sys:") == true -> {
                            val sysId = focusedCollectionKey!!.removePrefix("sys:")
                            GameSystem.fromId(sysId)?.let { GameHubCollection.System(it) } ?: GameHubCollection.All
                        }
                        else -> GameSystem.fromId(focusedCollectionKey!!)?.let { GameHubCollection.System(it) } ?: GameHubCollection.All
                    }
                }
                val colGames = remember(activeCol, visibleGames) { gamesForCollection(activeCol, visibleGames) }
                val featuredGameId = (activeCol as? GameHubCollection.System)?.let { prefs.gameHubSystemFeaturedGames[it.system.id] }
                val slideshowUris = remember(colGames, featuredGameId) {
                    GameLibraryUtils.collectSlideshowUris(colGames, featuredGameId = featuredGameId)
                }
                var slideIndex by remember(focusedCollectionKey, featuredGameId, slideshowUris.size) { mutableIntStateOf(0) }

                val previewLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                LaunchedEffect(previewLifecycleOwner, focusedCollectionKey, slideshowUris, prefs.gameHubSlideshowEnabled, prefs.gameHubSlideshowIntervalSec) {
                    if (prefs.gameHubSlideshowEnabled && slideshowUris.size > 1) {
                        val intervalMs = prefs.gameHubSlideshowIntervalSec.coerceIn(3, 12) * 1000L
                        previewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            while (true) {
                                delay(intervalMs)
                                slideIndex = (slideIndex + 1) % slideshowUris.size
                            }
                        }
                    }
                }

                val themeAssets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
                val activeThemeKey = when (activeCol) {
                    is GameHubCollection.System -> activeCol.system.id
                    GameHubCollection.All -> "all"
                    GameHubCollection.Favorites -> "favorites"
                    GameHubCollection.Recents -> "recents"
                    is GameHubCollection.Custom -> com.pocketlauncher.util.TextNormalization
                        .stripDiacritics(activeCol.collection.name)
                        .lowercase(java.util.Locale.ROOT)
                        .replace(Regex("""[^a-z0-9]+"""), "")
                        .takeIf { it.isNotBlank() }
                    is GameHubCollection.Smart -> smartCollectionThemeSlug(activeCol.smartCollection).takeIf { it.isNotBlank() }
                }
                val themeLogoUri = if (activeThemeKey != null) themeAssets.systemLogos[activeThemeKey] else null
                val themeBgUri = if (prefs.gameHubThemeUseBackgrounds) themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, activeThemeKey) else null
                val currentSlideUri = slideshowUris.getOrNull(slideIndex) ?: themeBgUri
                val hasSlideBg = prefs.gameHubSlideshowEnabled && !currentSlideUri.isNullOrBlank()
                LaunchedEffect(hasSlideBg, currentSlideUri) {
                    GameLibraryRepository.setCompanionBackdropUri(if (hasSlideBg) currentSlideUri else null)
                }
                val completedCount = remember(colGames, raSummaries) {
                    colGames.count { it.isBeaten(raSummaries[it.id]) }
                }
                val lastPlayedGame = remember(colGames) { colGames.filter { it.lastPlayedMs > 0L }.maxByOrNull { it.lastPlayedMs } }

                val sysBreathScale by if (animationsEnabled) {
                    val breathTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "sysLogoBreath")
                    breathTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.028f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = tween(
                                durationMillis = 3200,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                        ),
                        label = "sysLogoBreathScale"
                    )
                } else {
                    remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
                }
                val sysDensity = LocalDensity.current
                val sysPillBg = Color(0xFF1B1C22).copy(alpha = 0.74f)
                val sysPillBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Dead-center System Hero Logo with 3D drop shadow and smooth GPU-composited breathing scale
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(if (!themeLogoUri.isNullOrBlank()) 0.61f else 0.88f)
                            .fillMaxHeight(if (!themeLogoUri.isNullOrBlank()) 0.40f else 0.56f)
                            .graphicsLayer {
                                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                                scaleX = sysBreathScale
                                scaleY = sysBreathScale
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!themeLogoUri.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .height(83.dp)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                RemoteOrLocalImage(
                                    uriString = themeLogoUri,
                                    contentDescription = null,
                                    maxDimension = 480,
                                    contentScale = ContentScale.Fit,
                                    showPlaceholder = false,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = 0.56f)),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationY = with(sysDensity) { 7.dp.toPx() }
                                        }
                                        .blur(10.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                                )
                                RemoteOrLocalImage(
                                    uriString = themeLogoUri,
                                    contentDescription = null,
                                    maxDimension = 480,
                                    contentScale = ContentScale.Fit,
                                    showPlaceholder = false,
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = 0.36f)),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationY = with(sysDensity) { 2.5.dp.toPx() }
                                        }
                                        .blur(3.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                                )
                                RemoteOrLocalImage(
                                    uriString = themeLogoUri,
                                    contentDescription = activeCol.label(),
                                    maxDimension = 480,
                                    contentScale = ContentScale.Fit,
                                    showPlaceholder = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            PocketHubSystemHeroWordmark(
                                collection = activeCol,
                                onDarkBackdrop = hasSlideBg
                            )
                        }
                    }

                    // Bottom-Start: Compact dark glass metrics capsule (Games · Beaten/Completed)
                    Surface(
                        shape = CircleShape,
                        color = sysPillBg,
                        border = sysPillBorder,
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = colGames.size.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.94f),
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(14.dp)
                                    .background(Color.White.copy(alpha = 0.20f))
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = completedCount.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.94f),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Bottom-End: Compact dark glass Last Played capsule
                    Surface(
                        shape = CircleShape,
                        color = sysPillBg,
                        border = sysPillBorder,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .widthIn(max = 270.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(
                                start = if (lastPlayedGame != null) 6.dp else 13.dp,
                                end = if (lastPlayedGame != null) 5.dp else 13.dp,
                                top = 4.dp,
                                bottom = 4.dp
                            )
                        ) {
                            if (lastPlayedGame != null) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHigh)
                                ) {
                                    GameArtImage(
                                        game = lastPlayedGame,
                                        preferredUri = lastPlayedGame.coverUri ?: lastPlayedGame.screenshotUri,
                                        maxDimension = 128,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = lastPlayedGame.cleanTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.94f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Button(
                                    onClick = { launchOnPrimary(lastPlayedGame) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.game_hub_never_played),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Step 2 Companion View: Video (if available) or Fanart first, then Screenshot
                val galleryItems = remember(
                    target.id,
                    target.videoUri,
                    target.fanartUri,
                    target.screenshotUri
                ) {
                    buildList {
                        target.videoUri?.let { add(R.string.game_hub_gallery_video to it) }
                        target.fanartUri?.let { add(R.string.game_hub_gallery_fanart to it) }
                        target.screenshotUri?.let { add(R.string.game_hub_gallery_screenshot to it) }
                    }
                }
                var galleryIndex by remember(target.id) { mutableIntStateOf(0) }
                val activeGalleryItem = galleryItems.getOrNull(galleryIndex)
                val activeVideoUri = if (activeGalleryItem?.first == R.string.game_hub_gallery_video) {
                    activeGalleryItem.second
                } else null
                val heroArtUri = if (activeVideoUri != null) {
                    target.fanartUri ?: target.screenshotUri ?: target.coverUri
                } else {
                    activeGalleryItem?.second ?: target.fanartUri ?: target.screenshotUri ?: target.coverUri
                }
                val raSummary = raSummaries[target.id]
                val isLoadingRa = target.id in raLoadingIds
                val isScrapingThis = scrapeProgress?.active == true && scrapeProgress?.currentTitle == target.cleanTitle

                val installedEmulators = remember(target.systemId) {
                    if (target.androidComponentName != null) emptyList()
                    else EmulatorCatalog.getInstalledEmulatorsForSystem(context, target.systemId)
                }
                val currentEmulatorBadge = remember(
                    target.customEmulatorPackage,
                    target.customRetroArchCore,
                    prefs.gameHubSystemEmulators,
                    prefs.gameHubRetroArchCores,
                    installedEmulators
                ) {
                    EmulatorCatalog.resolveEmulatorBadge(context, target, prefs, installedEmulators)
                }
                val currentEmulatorLabel = currentEmulatorBadge?.label
                    ?: context.getString(R.string.game_hub_detail_emulator_default)
                val currentEmulatorIcon = rememberPackageIconBitmap(currentEmulatorBadge?.packageName)

                LaunchedEffect(heroArtUri) {
                    GameLibraryRepository.setCompanionBackdropUri(heroArtUri)
                }
                LaunchedEffect(activeVideoUri) {
                    GameLibraryRepository.setCompanionVideoUri(activeVideoUri)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // 1 & 2. Ethereal oval hero artwork / edge-to-edge video rendered seamlessly by GameHubWindowBackdrop

                    // Very subtle breathing scale for the hero logo/title
                    val heroBreathScale by if (animationsEnabled) {
                        val breathTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "heroLogoBreath")
                        breathTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.028f,
                            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                animation = tween(
                                    durationMillis = 3200,
                                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                                ),
                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                            ),
                            label = "heroLogoBreathScale"
                        )
                    } else {
                        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
                    }
                    val density = LocalDensity.current
                    val systemInfo = remember(target.systemId) { GameSystem.fromId(target.systemId) }
                    val pillBg = Color(0xFF1B1C22).copy(alpha = 0.74f)
                    val pillBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))

                    // 3. Full-canvas Hero Title + sleek floating corner pills (artwork unobstructed)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        val heroLogoUri = if (prefs.gameHubShowMarquee) {
                            target.marqueeUri ?: target.titlescreenUri
                        } else null

                        // Dead-center Hero Logo / Title with 3D relief shadow and smooth GPU-composited breathing scale
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.61f)
                                .fillMaxHeight(0.45f)
                                .graphicsLayer {
                                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                                    scaleX = heroBreathScale
                                    scaleY = heroBreathScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!heroLogoUri.isNullOrBlank()) {
                                val isTitleScreenFallback = target.marqueeUri.isNullOrBlank()
                                if (isTitleScreenFallback) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .graphicsLayer {
                                                shadowElevation = with(density) { 18.dp.toPx() }
                                                shape = RoundedCornerShape(18.dp)
                                                clip = true
                                            }
                                    ) {
                                        GameArtImage(
                                            game = target,
                                            preferredUri = heroLogoUri,
                                            maxDimension = 520,
                                            contentScale = ContentScale.Fit,
                                            showPlaceholder = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Soft drop shadow following logo silhouette
                                        GameArtImage(
                                            game = target,
                                            preferredUri = heroLogoUri,
                                            maxDimension = 520,
                                            contentScale = ContentScale.Fit,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = 0.56f)),
                                            showPlaceholder = false,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    translationY = with(density) { 7.dp.toPx() }
                                                }
                                                .blur(10.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                                        )
                                        // Crisp contact shadow
                                        GameArtImage(
                                            game = target,
                                            preferredUri = heroLogoUri,
                                            maxDimension = 520,
                                            contentScale = ContentScale.Fit,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = 0.36f)),
                                            showPlaceholder = false,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    translationY = with(density) { 2.5.dp.toPx() }
                                                }
                                                .blur(3.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                                        )
                                        // Foreground marquee logo
                                        GameArtImage(
                                            game = target,
                                            preferredUri = heroLogoUri,
                                            maxDimension = 520,
                                            contentScale = ContentScale.Fit,
                                            showPlaceholder = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = target.cleanTitle,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 22.sp,
                                        lineHeight = 28.sp,
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.82f),
                                            offset = Offset(0f, 6f),
                                            blurRadius = 18f
                                        )
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Top-Start: Sleek dark glass capsule (Year · ★ Rating / 5)
                        val metaLabel = remember(target.releaseYear, target.rating) {
                            buildList<String> {
                                target.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
                                target.rating?.let { r ->
                                    GameLibraryUtils.normalizeRating(r)?.takeIf { it > 0f }?.let { norm ->
                                        add("★ ${String.format(java.util.Locale.ROOT, "%.1f", norm * 5f)}")
                                    }
                                }
                            }.joinToString(" · ")
                        }
                        // Top bar: Meta pill on start + scrollable Gallery switcher pill on end
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                        ) {
                            if (metaLabel.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = pillBg,
                                    border = pillBorder,
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Text(
                                        text = metaLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.94f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            HubMediaGalleryPill(
                                items = galleryItems,
                                selectedIndex = galleryIndex,
                                onSelectIndex = { galleryIndex = it },
                                modifier = Modifier.weight(1.4f, fill = false)
                            )
                        }

                        // Bottom-Start: Compact dark glass status capsule (Playtime · Emulator · RetroAchievements)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.BottomStart)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = pillBg,
                                border = pillBorder
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = GameLibraryUtils.formatPlayTime(target.playTimeSeconds),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 1
                                        )
                                    }
                                    if (target.isMultiDisc) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(14.dp)
                                                .background(Color.White.copy(alpha = 0.20f))
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Album,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = target.discs.size.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White.copy(alpha = 0.92f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (target.androidComponentName == null && installedEmulators.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(14.dp)
                                                .background(Color.White.copy(alpha = 0.20f))
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showEmulatorPicker = true }
                                        ) {
                                            if (currentEmulatorIcon != null) {
                                                androidx.compose.foundation.Image(
                                                    bitmap = currentEmulatorIcon,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .clip(CircleShape)
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Tune,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.82f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = currentEmulatorLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White.copy(alpha = 0.90f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            val raConfigured = !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank()
                            if (target.androidComponentName == null && raConfigured && (isLoadingRa || raSummary != null)) {
                                Surface(
                                    shape = CircleShape,
                                    color = pillBg,
                                    border = pillBorder,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = raSummary != null) { showRaDialog = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        if (isLoadingRa && raSummary == null) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = colors.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else if (raSummary != null) {
                                            val unlocked = if (prefs.gameHubRaPreferHardcore && raSummary.numAwardedHardcore > 0) {
                                                raSummary.numAwardedHardcore
                                            } else {
                                                maxOf(raSummary.numAwarded, raSummary.numAwardedHardcore)
                                            }
                                            Icon(
                                                Icons.Rounded.EmojiEvents,
                                                contentDescription = null,
                                                tint = if (raSummary.isBeatenOrCompleted) colors.primary else Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "$unlocked/${raSummary.numTotal}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White.copy(alpha = 0.94f),
                                                maxLines = 1
                                            )
                                            if (isNowPlaying) {
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    contentDescription = stringResource(R.string.pocket_hub_refresh_ra),
                                                    tint = colors.primary,
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            scope.launch {
                                                                RetroAchievementsService.loadForGame(context, target, forceRefresh = true)
                                                            }
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom-End: Compact dark glass action capsule (Play · Favorite · Scrape · Options)
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = pillBorder,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Button(
                                    onClick = { launchOnPrimary(target) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.game_hub_play), fontWeight = FontWeight.Bold, maxLines = 1)
                                }

                                if (!target.manualUri.isNullOrBlank()) {
                                    if (isNowPlaying) {
                                        Button(
                                            onClick = { showManualViewer = true },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.secondaryContainer,
                                                contentColor = colors.onSecondaryContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.manual_viewer_button), fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { showManualViewer = true },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MenuBook,
                                                contentDescription = stringResource(R.string.manual_viewer_button),
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { GameLibraryRepository.toggleFavorite(context, target.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (target.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = stringResource(R.string.game_hub_favorite_toggle),
                                        tint = if (target.isFavorite) colors.primary else Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    enabled = !isScrapingThis,
                                    onClick = {
                                        scope.launch {
                                            val ok = GameScraper.scrapeGame(context, target)
                                            Toast.makeText(
                                                context,
                                                context.getString(if (ok) R.string.game_hub_scrape_done else R.string.game_hub_scrape_failed),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    if (isScrapingThis) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(15.dp))
                                    } else {
                                        Icon(
                                            Icons.Rounded.CloudDownload,
                                            contentDescription = stringResource(R.string.game_hub_scrape_game),
                                            tint = Color.White.copy(alpha = 0.88f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { showOptionsDialog = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.game_hub_options_title),
                                        tint = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showRaDialog && raSummary != null) {
                        RetroAchievementsDetailDialog(
                            game = target,
                            summary = raSummary,
                            preferHardcore = prefs.gameHubRaPreferHardcore,
                            onDismiss = { showRaDialog = false }
                        )
                    }

                    if (showOptionsDialog) {
                        GameOptionsDialog(
                            game = target,
                            isDualScreenActive = true,
                            onPlay = { launchOnPrimary(target) },
                            onPlayOpposite = { launchOnPrimary(target) },
                            onDismiss = { showOptionsDialog = false }
                        )
                    }

                    if (showEmulatorPicker && target.androidComponentName == null) {
                        EmulatorPickerDialog(
                            title = stringResource(R.string.game_hub_detail_emulator_picker_title),
                            system = systemInfo,
                            selectedPackage = target.customEmulatorPackage,
                            selectedCoreFileName = target.customRetroArchCore,
                            includeRetroArchCores = true,
                            allowConfigureCustomEmulator = false,
                            defaultOptionLabel = stringResource(R.string.game_hub_detail_emulator_default),
                            onSelect = { pkg, core ->
                                GameLibraryRepository.setCustomEmulator(context, target.id, pkg, core)
                                showEmulatorPicker = false
                            },
                            onDismiss = { showEmulatorPicker = false }
                        )
                    }
                    if (showManualViewer && !target.manualUri.isNullOrBlank()) {
                        GameManualViewerOverlay(
                            game = target,
                            manualUri = target.manualUri,
                            registerGamepad = false,
                            onDismiss = { showManualViewer = false }
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CompactMetricColumn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActivityInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val rowMod = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = rowMod
    ) {
        Surface(
            shape = CircleShape,
            color = colors.primaryContainer.copy(alpha = 0.75f),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(14.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (onClick != null) colors.primary else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RetroAchievementsCard(
    summary: RetroAchievementsSummary?,
    isLoading: Boolean,
    isConfigured: Boolean,
    isAndroidGame: Boolean,
    preferHardcore: Boolean,
    showRefresh: Boolean = false,
    onRefresh: () -> Unit = {},
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val raShape = RoundedCornerShape(18.dp)
    Surface(
        shape = raShape,
        color = colors.surfaceContainerLow.copy(alpha = 0.64f),
        modifier = modifier
            .clip(raShape)
            .then(if (summary != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(com.pocketlauncher.ui.components.etchedGlass())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.game_hub_ra_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (summary != null) {
                    val showHardcore = preferHardcore && summary.isHardcore
                    Surface(
                        shape = CircleShape,
                        color = if (showHardcore) colors.primaryContainer else colors.secondaryContainer
                    ) {
                        Text(
                            text = if (showHardcore) stringResource(R.string.game_hub_ra_hardcore) else stringResource(R.string.game_hub_ra_softcore),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showHardcore) colors.onPrimaryContainer else colors.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (showRefresh) {
                    FilledTonalIconButton(
                        onClick = onRefresh,
                        enabled = !isLoading,
                        modifier = Modifier.size(24.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(strokeWidth = 1.8.dp, modifier = Modifier.size(12.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.pocket_hub_refresh_ra),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            when {
                isAndroidGame -> Text(stringResource(R.string.game_hub_ra_unavailable_android), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                !isConfigured -> Text(stringResource(R.string.game_hub_ra_not_linked), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                isLoading && summary == null -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.game_hub_ra_loading), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                summary == null -> Text(stringResource(R.string.game_hub_ra_no_match), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                else -> {
                    val unlocked = if (preferHardcore && summary.numAwardedHardcore > 0) summary.numAwardedHardcore else maxOf(summary.numAwarded, summary.numAwardedHardcore)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.game_hub_ra_progress, unlocked, summary.numTotal, summary.completionPercent),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.game_hub_ra_points, summary.pointsEarned, summary.pointsTotal),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        LinearWavyProgressIndicator(
                            progress = { (summary.completionPercent / 100f).coerceIn(0f, 1f) },
                            wavelength = 28.dp,
                            amplitude = { if (summary.completionPercent in 1..99) 0.5f else 0f },
                            waveSpeed = 5.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RetroAchievementsDetailDialog(
    game: GameEntry,
    summary: RetroAchievementsSummary,
    preferHardcore: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusReq = remember { FocusRequester() }
    val loadingIds by RetroAchievementsService.loadingGameIds.collectAsState()
    val isLoadingFull = game.id in loadingIds

    // Auto-fetch full achievement list (unlocked + locked + points) if only a stub summary was cached
    LaunchedEffect(game.id, summary.numTotal, summary.achievements.size) {
        if (summary.numTotal > 0 && summary.achievements.size < summary.numTotal) {
            RetroAchievementsService.loadForGame(context, game, forceRefresh = true)
        }
    }

    val sortedAchievements = remember(summary.achievements) {
        summary.achievements.sortedWith(
            compareByDescending<com.pocketlauncher.data.games.RetroAchievementItem> { it.earned || it.earnedHardcore }
                .thenByDescending { it.dateEarned ?: "" }
                .thenByDescending { it.points }
        )
    }
    val unlocked = if (preferHardcore && summary.numAwardedHardcore > 0) summary.numAwardedHardcore else maxOf(summary.numAwarded, summary.numAwardedHardcore)

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_scroll),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                val targetIdx = (listState.firstVisibleItemIndex - 2).coerceAtLeast(0)
                scope.launch { listState.animateScrollToItem(targetIdx) }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                val maxIdx = (sortedAchievements.lastIndex).coerceAtLeast(0)
                val targetIdx = (listState.firstVisibleItemIndex + 2).coerceAtMost(maxIdx)
                scope.launch { listState.animateScrollToItem(targetIdx) }
                true
            }
            GamepadAction.BACK,
            GamepadAction.ACTIVATE_PRIMARY -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    LaunchedEffect(Unit) { runCatching { focusReq.requestFocus() } }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 380.dp,
        maxHeight = 460.dp,
        modifier = Modifier
            .focusRequester(focusReq)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == android.view.KeyEvent.ACTION_DOWN) {
                            scope.launch { listState.animateScrollToItem((listState.firstVisibleItemIndex - 2).coerceAtLeast(0)) }
                        }
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == android.view.KeyEvent.ACTION_DOWN) {
                            val maxIdx = (sortedAchievements.lastIndex).coerceAtLeast(0)
                            scope.launch { listState.animateScrollToItem((listState.firstVisibleItemIndex + 2).coerceAtMost(maxIdx)) }
                        }
                        true
                    }
                    android.view.KeyEvent.KEYCODE_BUTTON_B,
                    android.view.KeyEvent.KEYCODE_BUTTON_A,
                    android.view.KeyEvent.KEYCODE_BACK -> {
                        if (native.action == android.view.KeyEvent.ACTION_UP) onDismiss()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!summary.iconUrl.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = summary.iconUrl,
                        contentDescription = summary.title,
                        maxDimension = 128,
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.primary, modifier = Modifier.size(28.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(summary.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${stringResource(R.string.game_hub_ra_progress, unlocked, summary.numTotal, summary.completionPercent)} · ${stringResource(R.string.game_hub_ra_points, summary.pointsEarned, summary.pointsTotal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary
                    )
                }
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LinearWavyProgressIndicator(
                    progress = { (summary.completionPercent / 100f).coerceIn(0f, 1f) },
                    wavelength = 28.dp,
                    amplitude = { if (summary.completionPercent in 1..99) 0.5f else 0f },
                    waveSpeed = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                if (sortedAchievements.isEmpty() && isLoadingFull) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 270.dp)
                        .verticalFade(listState)
                ) {
                    items(sortedAchievements, key = { it.id }) { ach ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ach.earned) colors.primaryContainer.copy(alpha = 0.35f) else colors.surfaceContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                RemoteOrLocalImage(
                                    uriString = ach.badgeUrl,
                                    contentDescription = ach.title,
                                    maxDimension = 96,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .alpha(if (ach.earned) 1f else 0.45f)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ach.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (ach.earned) colors.onSurface else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ach.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (ach.earned) colors.primary else colors.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "${ach.points}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ach.earned) colors.onPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        }
    )
}

@Composable
internal fun GamePreviewVideoLayer(
    videoUri: String,
    dimAlpha: Float,
    soundEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animationsEnabled = LocalAnimationsEnabled.current
    var videoReady by remember(videoUri) { mutableStateOf(false) }
    val videoAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (videoReady) 1f else 0f,
        animationSpec = if (animationsEnabled) tween(durationMillis = 240) else androidx.compose.animation.core.snap(),
        label = "gamePreviewVideoAlpha"
    )
    val videoScope = rememberCoroutineScope()
    val playerRef = remember(videoUri) { arrayOf<android.media.MediaPlayer?>(null) }
    val surfaceRef = remember(videoUri) { arrayOf<android.view.Surface?>(null) }
    val prepareJobRef = remember(videoUri) { arrayOf<kotlinx.coroutines.Job?>(null) }

    fun releasePlayer() {
        prepareJobRef[0]?.cancel()
        prepareJobRef[0] = null
        playerRef[0]?.let { mp ->
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        playerRef[0] = null
        surfaceRef[0]?.let { s -> runCatching { s.release() } }
        surfaceRef[0] = null
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(videoUri, lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    runCatching {
                        playerRef[0]?.takeIf { it.isPlaying }?.pause()
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    runCatching {
                        if (videoReady) playerRef[0]?.start()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            releasePlayer()
        }
    }

    LaunchedEffect(soundEnabled) {
        val vol = if (soundEnabled) 1f else 0f
        runCatching { playerRef[0]?.setVolume(vol, vol) }
    }

    Box(modifier = modifier.graphicsLayer { alpha = videoAlpha }) {
        key(videoUri) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    android.view.TextureView(ctx).apply {
                        isOpaque = false
                        surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                            private fun applyCenterCrop(vw: Int, vh: Int, viewW: Int, viewH: Int) {
                                if (vw <= 0 || vh <= 0 || viewW <= 0 || viewH <= 0) return
                                val videoRatio = vw.toFloat() / vh.toFloat()
                                val viewRatio = viewW.toFloat() / viewH.toFloat()
                                val sx = if (videoRatio > viewRatio) videoRatio / viewRatio else 1f
                                val sy = if (videoRatio < viewRatio) viewRatio / videoRatio else 1f
                                val m = android.graphics.Matrix()
                                m.setScale(sx, sy, viewW / 2f, viewH / 2f)
                                setTransform(m)
                            }

                            override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                                releasePlayer()
                                val surf = android.view.Surface(st)
                                surfaceRef[0] = surf
                                val appCtx = ctx.applicationContext
                                val parsedUri = android.net.Uri.parse(videoUri)
                                prepareJobRef[0] = videoScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    val mp = runCatching {
                                        android.media.MediaPlayer().apply {
                                            setDataSource(appCtx, parsedUri)
                                        }
                                    }.getOrNull() ?: return@launch
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        if (surfaceRef[0] !== surf) {
                                            runCatching { mp.release() }
                                            return@withContext
                                        }
                                        runCatching {
                                            mp.setSurface(surf)
                                            mp.isLooping = true
                                            val vol = if (soundEnabled) 1f else 0f
                                            mp.setVolume(vol, vol)
                                            mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                                applyCenterCrop(vw, vh, width, height)
                                            }
                                            mp.setOnPreparedListener { readyMp ->
                                                applyCenterCrop(readyMp.videoWidth, readyMp.videoHeight, width, height)
                                                readyMp.start()
                                                videoReady = true
                                            }
                                            mp.setOnErrorListener { _, _, _ ->
                                                videoReady = false
                                                true
                                            }
                                            playerRef[0] = mp
                                            mp.prepareAsync()
                                        }.onFailure {
                                            runCatching { mp.release() }
                                        }
                                    }
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {
                                playerRef[0]?.let { mp ->
                                    applyCenterCrop(mp.videoWidth, mp.videoHeight, w, h)
                                }
                            }

                            override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
                                releasePlayer()
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) = Unit
                        }
                    }
                },
                update = { _ -> },
                modifier = Modifier.fillMaxSize()
            )
        }
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.85f)))
            )
        }
    }
}
