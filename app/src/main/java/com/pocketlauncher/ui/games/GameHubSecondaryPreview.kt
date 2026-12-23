package com.pocketlauncher.ui.games

import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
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
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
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

    LaunchedEffect(displayGame?.id, prefs.gameHubRaUsername, prefs.gameHubRaApiKey) {
        if (displayGame != null && !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank()) {
            RetroAchievementsService.loadForGame(context, displayGame)
        }
    }

    fun launchOnPrimary(targetGame: GameEntry) {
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

    DisposableEffect(Unit) {
        onDispose {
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
            transitionSpec = {
                if (animationsEnabled) {
                    val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                    (fadeIn(tween(155, easing = ease)) +
                        slideInVertically(tween(160, easing = ease)) { (it * 0.008f).toInt() }) togetherWith
                        fadeOut(tween(100))
                } else EnterTransition.None togetherWith ExitTransition.None
            },
            label = "gameHubSecondaryPreview"
        ) { target ->
            if (target == null) {
                // Step 1 Companion View: System slideshow + stats + last played + permanent App Drawer button
                val visibleGames = remember(libraryState.games, hiddenGameIds, prefs.gameHubShowAndroidGames) {
                    libraryState.games.filter { g ->
                        g.id !in hiddenGameIds && (prefs.gameHubShowAndroidGames || g.systemId != GameSystem.ANDROID.id)
                    }
                }
                val activeCol = remember(focusedCollectionKey, customCollections) {
                    when {
                        focusedCollectionKey == null || focusedCollectionKey == GameHubCollection.All.key -> GameHubCollection.All
                        focusedCollectionKey == GameHubCollection.Favorites.key -> GameHubCollection.Favorites
                        focusedCollectionKey == GameHubCollection.Recents.key -> GameHubCollection.Recents
                        focusedCollectionKey?.startsWith("custom:") == true -> {
                            val id = focusedCollectionKey!!.removePrefix("custom:")
                            customCollections.firstOrNull { it.id == id }?.let { GameHubCollection.Custom(it) } ?: GameHubCollection.All
                        }
                        focusedCollectionKey?.startsWith("sys:") == true -> {
                            val sysId = focusedCollectionKey!!.removePrefix("sys:")
                            GameSystem.fromId(sysId)?.let { GameHubCollection.System(it) } ?: GameHubCollection.All
                        }
                        else -> GameSystem.fromId(focusedCollectionKey!!)?.let { GameHubCollection.System(it) } ?: GameHubCollection.All
                    }
                }
                val colGames = remember(activeCol, visibleGames) { gamesForCollection(activeCol, visibleGames) }
                val slideshowUris = remember(colGames) { GameLibraryUtils.collectSlideshowUris(colGames) }
                var slideIndex by remember(focusedCollectionKey, slideshowUris.size) { mutableIntStateOf(0) }

                LaunchedEffect(focusedCollectionKey, slideshowUris, prefs.gameHubSlideshowEnabled, prefs.gameHubSlideshowIntervalSec) {
                    if (prefs.gameHubSlideshowEnabled && slideshowUris.size > 1) {
                        val intervalMs = prefs.gameHubSlideshowIntervalSec.coerceIn(3, 12) * 1000L
                        while (true) {
                            delay(intervalMs)
                            slideIndex = (slideIndex + 1) % slideshowUris.size
                        }
                    }
                }

                val themeAssets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
                val activeThemeKey = when (activeCol) {
                    is GameHubCollection.System -> activeCol.system.id
                    GameHubCollection.All -> "all"
                    GameHubCollection.Favorites -> "favorites"
                    GameHubCollection.Recents -> "recents"
                    is GameHubCollection.Custom -> null
                }
                val themeLogoUri = if (prefs.gameHubThemeUseLogos && activeThemeKey != null) themeAssets.systemLogos[activeThemeKey] else null
                val themeBgUri = if (prefs.gameHubThemeUseBackgrounds) themeAssets.resolveBackgroundUri(prefs.gameHubThemeBgVariant, activeThemeKey) else null
                val currentSlideUri = slideshowUris.getOrNull(slideIndex) ?: themeBgUri
                val hasSlideBg = prefs.gameHubSlideshowEnabled && !currentSlideUri.isNullOrBlank()
                LaunchedEffect(hasSlideBg, currentSlideUri) {
                    GameLibraryRepository.setCompanionBackdropUri(if (hasSlideBg) currentSlideUri else null)
                }
                val totalPlayTime = remember(colGames) { colGames.sumOf { it.playTimeSeconds } }
                val playedCount = remember(colGames) { colGames.count { it.lastPlayedMs > 0L } }
                val lastPlayedGame = remember(colGames) { colGames.filter { it.lastPlayedMs > 0L }.maxByOrNull { it.lastPlayedMs } }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Background artwork + gradient is rendered edge-to-edge by GameHubWindowBackdrop (including status bar)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top bar: subtle stats pill + App Drawer pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (hasSlideBg) Color.Black.copy(alpha = 0.38f) else colors.surfaceContainerHigh.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = stringResource(R.string.game_hub_system_stats_sub, colGames.size, playedCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasSlideBg) Color.White.copy(alpha = 0.94f) else colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenAppDrawer,
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.game_hub_open_app_drawer))
                            }
                        }

                        // Center Hero: System image/logo centered prominently
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!themeLogoUri.isNullOrBlank()) {
                                RemoteOrLocalImage(
                                    uriString = themeLogoUri,
                                    contentDescription = activeCol.label(),
                                    maxDimension = 480,
                                    contentScale = ContentScale.Fit,
                                    showPlaceholder = false,
                                    modifier = Modifier
                                        .height(96.dp)
                                        .fillMaxWidth(0.76f)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CollectionEmblem(
                                        collection = activeCol,
                                        themeLogoUri = null,
                                        isFocused = true,
                                        size = 82.dp
                                    )
                                    Text(
                                        text = activeCol.label(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            shadow = if (hasSlideBg) Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 8f) else Shadow.None
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasSlideBg) Color.White else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Bottom Deck: Equal-height translucent cards (Metrics without labels + Featured Last Played)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surfaceContainerLow.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .weight(0.44f)
                                    .height(72.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(com.pocketlauncher.ui.components.etchedGlass())
                                        .padding(horizontal = 12.dp)
                                ) {
                                    CompactMetricColumn(
                                        icon = Icons.Rounded.SportsEsports,
                                        value = colGames.size.toString(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(30.dp)
                                            .background(colors.outlineVariant.copy(alpha = 0.45f))
                                    )
                                    CompactMetricColumn(
                                        icon = Icons.Rounded.Schedule,
                                        value = GameLibraryUtils.formatPlayTime(totalPlayTime),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surfaceContainerLow.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .weight(0.56f)
                                    .height(72.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(com.pocketlauncher.ui.components.etchedGlass())
                                        .padding(horizontal = 12.dp)
                                ) {
                                    if (lastPlayedGame != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 38.dp, height = 50.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surfaceContainerHigh)
                                        ) {
                                            GameArtImage(
                                                game = lastPlayedGame,
                                                preferredUri = lastPlayedGame.coverUri ?: lastPlayedGame.screenshotUri,
                                                maxDimension = 160,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.game_hub_last_played_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = lastPlayedGame?.cleanTitle ?: stringResource(R.string.game_hub_never_played),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (lastPlayedGame != null) {
                                        Button(
                                            onClick = { launchOnPrimary(lastPlayedGame) },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Step 2 Companion View: Full-screen art with subtle dim + UNDIMMED marquee/title on top + sections below
                val galleryItems = remember(target.id, target.fanartUri, target.screenshotUri, target.titlescreenUri, target.coverUri) {
                    buildList {
                        target.fanartUri?.let { add(R.string.game_hub_gallery_fanart to it) }
                        target.screenshotUri?.let { add(R.string.game_hub_gallery_screenshot to it) }
                        target.titlescreenUri?.let { add(R.string.game_hub_gallery_title to it) }
                        if (isEmpty()) target.coverUri?.let { add(R.string.game_hub_gallery_cover to it) }
                    }
                }
                var galleryIndex by remember(target.id) { mutableIntStateOf(0) }
                val heroArtUri = galleryItems.getOrNull(galleryIndex)?.second ?: target.fanartUri ?: target.screenshotUri ?: target.coverUri
                val raSummary = raSummaries[target.id]
                val isLoadingRa = target.id in raLoadingIds
                val isScrapingThis = scrapeProgress?.active == true && scrapeProgress?.currentTitle == target.cleanTitle

                val installedEmulators = remember(target.systemId) {
                    if (target.androidComponentName != null) emptyList()
                    else EmulatorCatalog.getInstalledEmulatorsForSystem(context, target.systemId)
                }
                val currentEmulatorLabel = remember(target.customEmulatorPackage, prefs.gameHubSystemEmulators, installedEmulators) {
                    val pkg = target.customEmulatorPackage ?: prefs.gameHubSystemEmulators[target.systemId]
                    installedEmulators.firstOrNull { it.packageName == pkg }?.definition?.displayName
                        ?: installedEmulators.firstOrNull()?.definition?.displayName
                        ?: pkg?.substringAfterLast('.')
                        ?: context.getString(R.string.game_hub_detail_emulator_default)
                }

                LaunchedEffect(heroArtUri) {
                    GameLibraryRepository.setCompanionBackdropUri(heroArtUri)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // 1 & 2. Full-screen artwork + gradient rendered seamlessly edge-to-edge by GameHubWindowBackdrop (including status bar)

                    // 3. Foreground content: Vertically centered Hero Title (top screen <-> components) + compact bottom deck
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Hero Box spanning from top of screen directly to the bottom components:
                        // Title/Marquee is centered vertically inside this exact span; Gallery + App Drawer float at TopEnd.
                        val heroLogoUri = if (prefs.gameHubShowMarquee) {
                            target.marqueeUri ?: target.titlescreenUri
                        } else null
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!heroLogoUri.isNullOrBlank()) {
                                    GameArtImage(
                                        game = target,
                                        preferredUri = heroLogoUri,
                                        maxDimension = 480,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxHeight(0.76f)
                                            .fillMaxWidth(0.68f)
                                    )
                                } else {
                                    Text(
                                        text = target.cleanTitle,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.72f),
                                                offset = Offset(0f, 3f),
                                                blurRadius = 10f
                                            )
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                if (galleryItems.size > 1) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surfaceContainerHigh.copy(alpha = 0.62f)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(3.dp)
                                        ) {
                                            galleryItems.forEachIndexed { idx, (labelRes, _) ->
                                                val active = idx == galleryIndex
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (active) colors.primary else Color.Transparent,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable { galleryIndex = idx }
                                                ) {
                                                    Text(
                                                        text = stringResource(labelRes),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (active) colors.onPrimary else colors.onSurface,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }
                                FilledTonalIconButton(
                                    onClick = onOpenAppDrawer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = stringResource(R.string.game_hub_open_app_drawer),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Compact Middle Deck (fixed 104.dp height so Hero Title has maximum space)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surfaceContainerLow.copy(alpha = 0.64f),
                                modifier = Modifier
                                    .weight(0.38f)
                                    .fillMaxHeight()
                            ) {
                                val lastPlayedText = if (target.lastPlayedMs > 0L) {
                                    DateUtils.getRelativeTimeSpanString(
                                        target.lastPlayedMs,
                                        System.currentTimeMillis(),
                                        DateUtils.MINUTE_IN_MILLIS,
                                        DateUtils.FORMAT_ABBREV_RELATIVE
                                    ).toString()
                                } else {
                                    stringResource(R.string.game_hub_never_played)
                                }
                                Column(
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(com.pocketlauncher.ui.components.etchedGlass())
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    ActivityInfoRow(
                                        icon = Icons.Rounded.Schedule,
                                        label = stringResource(R.string.game_hub_playtime_label),
                                        value = GameLibraryUtils.formatPlayTime(target.playTimeSeconds)
                                    )
                                    ActivityInfoRow(
                                        icon = Icons.Rounded.History,
                                        label = stringResource(R.string.game_hub_last_played_label),
                                        value = lastPlayedText
                                    )
                                    if (target.androidComponentName == null && installedEmulators.isNotEmpty()) {
                                        ActivityInfoRow(
                                            icon = Icons.Rounded.Tune,
                                            label = stringResource(R.string.game_hub_detail_emulator_picker_title),
                                            value = currentEmulatorLabel,
                                            onClick = { showEmulatorPicker = true }
                                        )
                                    }
                                }
                            }

                            RetroAchievementsCard(
                                summary = raSummary,
                                isLoading = isLoadingRa,
                                isConfigured = !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank(),
                                isAndroidGame = target.androidComponentName != null,
                                preferHardcore = prefs.gameHubRaPreferHardcore,
                                showRefresh = isNowPlaying && !prefs.gameHubRaUsername.isNullOrBlank() && !prefs.gameHubRaApiKey.isNullOrBlank() && target.androidComponentName == null,
                                onRefresh = {
                                    scope.launch {
                                        RetroAchievementsService.loadForGame(context, target, forceRefresh = true)
                                    }
                                },
                                onClick = { if (raSummary != null) showRaDialog = true },
                                modifier = Modifier
                                    .weight(0.62f)
                                    .fillMaxHeight()
                            )
                        }

                        // Compact Bottom Floating Action Bar
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceContainerLow.copy(alpha = 0.68f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(com.pocketlauncher.ui.components.etchedGlass())
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Button(
                                    onClick = { launchOnPrimary(target) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.game_hub_play), fontWeight = FontWeight.Bold, maxLines = 1)
                                }

                                FilledTonalIconToggleButton(
                                    checked = target.isFavorite,
                                    onCheckedChange = { GameLibraryRepository.toggleFavorite(context, target.id) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = if (target.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = stringResource(R.string.game_hub_favorite_toggle),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                if (target.androidComponentName == null) {
                                    FilledTonalIconButton(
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
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        if (isScrapingThis) {
                                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                        } else {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = stringResource(R.string.game_hub_scrape_game), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                FilledTonalIconButton(
                                    onClick = { showOptionsDialog = true },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.game_hub_options_title),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showRaDialog && raSummary != null) {
                        RetroAchievementsDetailDialog(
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
                        CompactDialog(
                            onDismissRequest = { showEmulatorPicker = false },
                            title = { Text(stringResource(R.string.game_hub_detail_emulator_picker_title)) },
                            content = {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                GameLibraryRepository.setCustomEmulator(context, target.id, null)
                                                showEmulatorPicker = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        RadioButton(
                                            selected = target.customEmulatorPackage == null,
                                            onClick = {
                                                GameLibraryRepository.setCustomEmulator(context, target.id, null)
                                                showEmulatorPicker = false
                                            }
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.game_hub_detail_emulator_default))
                                    }
                                    installedEmulators.forEach { emu ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    GameLibraryRepository.setCustomEmulator(context, target.id, emu.packageName)
                                                    showEmulatorPicker = false
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            RadioButton(
                                                selected = target.customEmulatorPackage == emu.packageName,
                                                onClick = {
                                                    GameLibraryRepository.setCustomEmulator(context, target.id, emu.packageName)
                                                    showEmulatorPicker = false
                                                }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(emu.definition.displayName)
                                        }
                                    }
                                }
                            },
                            footer = {
                                CompactDialogButton(onClick = { showEmulatorPicker = false }) { Text(stringResource(R.string.action_close)) }
                            }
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
    summary: RetroAchievementsSummary,
    preferHardcore: Boolean,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val unlocked = if (preferHardcore && summary.numAwardedHardcore > 0) summary.numAwardedHardcore else maxOf(summary.numAwarded, summary.numAwardedHardcore)
    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 460.dp,
        maxHeight = 460.dp,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!summary.iconUrl.isNullOrBlank()) {
                    RemoteOrLocalImage(
                        uriString = summary.iconUrl,
                        contentDescription = summary.title,
                        maxDimension = 128,
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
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
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 270.dp)
                ) {
                    items(summary.achievements, key = { it.id }) { ach ->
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
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        }
    )
}
