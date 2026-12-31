package com.pocketlauncher.ui.games

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.ui.components.verticalFade

internal data class HubSettingsGroup(
    val titleRes: Int,
    val rows: List<HubSettingRow>
)

internal sealed class HubSettingRow(val key: String) {
    data class GroupHeader(val titleRes: Int) : HubSettingRow("group_header_$titleRes")

    // General
    data object FavoritesFirst : HubSettingRow("fav_first")
    data object PreferMetadataTitles : HubSettingRow("prefer_meta_titles")
    data object ShowSystemBadges : HubSettingRow("show_sys_badges")
    data object ShowSystemNames : HubSettingRow("show_sys_names")
    data object ShowPlaytimeInList : HubSettingRow("show_playtime_list")
    data object UsageStatsPlaytime : HubSettingRow("usage_stats_playtime")
    data object ShowAndroid : HubSettingRow("show_android")
    data object ShowEmpty : HubSettingRow("show_empty")
    data object ShowActivityLog : HubSettingRow("show_activity_log")
    data object ShowSurpriseMe : HubSettingRow("show_surprise_me")
    data object Slideshow : HubSettingRow("slideshow")
    data object SlideshowSpeed : HubSettingRow("slideshow_speed")
    data object LaunchTour : HubSettingRow("tour")

    // Appearance & Hero / Dual Screen
    data object EsDeTheme : HubSettingRow("esde_theme")
    data object ImportEsDeThemeZip : HubSettingRow("import_theme_zip")
    data object BackgroundSource : HubSettingRow("bg_source")
    data object ThemeBgVariant : HubSettingRow("theme_bg_variant")
    data object ThemeColor : HubSettingRow("theme_color")
    data object ViewMode : HubSettingRow("view_mode")
    data object GamesViewMode : HubSettingRow("games_view_mode")
    data object Density : HubSettingRow("density")
    data object GamesDensity : HubSettingRow("games_density")
    data object CornerRadius : HubSettingRow("corner_radius")
    data object GamesCornerRadius : HubSettingRow("games_corner_radius")
    data object CoverFit : HubSettingRow("cover_fit")
    data object ArtStyle : HubSettingRow("art_style")
    data object SystemCardGameArt : HubSettingRow("sys_card_game_art")
    data object ShowMarquee : HubSettingRow("show_marquee")
    data object ShowSingleScreenHero : HubSettingRow("show_single_screen_hero")
    data object HeroDim : HubSettingRow("hero_dim")
    data object HeroBlur : HubSettingRow("hero_blur")
    data object CompanionDim : HubSettingRow("companion_dim")
    data object CompanionBlur : HubSettingRow("companion_blur")
    data object VideoSound : HubSettingRow("video_sound")
    data object DisplayMode : HubSettingRow("display_mode")
    data object PreferredHostScreen : HubSettingRow("preferred_host_screen")
    data object AutoDimBottomOnLaunch : HubSettingRow("auto_dim_bottom")
    data object AutoSyncCompanion : HubSettingRow("auto_sync_companion")
    data object BackdropDim : HubSettingRow("backdrop_dim")
    data object BackdropBlur : HubSettingRow("backdrop_blur")
    data object SystemCardBlur : HubSettingRow("system_card_blur")
    data object SystemCardDim : HubSettingRow("system_card_dim")

    // Library & Folders
    data object RomsFolder : HubSettingRow("roms")
    data object DataFolder : HubSettingRow("data")
    data object EsDeFolder : HubSettingRow("esde")
    data object ScanNow : HubSettingRow("scan")
    data object UnhideAll : HubSettingRow("unhide_all")
    data object UnhideAllSystems : HubSettingRow("unhide_all_systems")

    // Collections
    data object ShowAllGames : HubSettingRow("show_all_games")
    data object ShowFavorites : HubSettingRow("show_favorites")
    data object ShowRecents : HubSettingRow("show_recents")
    data object CreateCollection : HubSettingRow("create_col")
    data object CreateSmartCollection : HubSettingRow("create_smart_col")
    data class CustomCol(val col: GameCollection) : HubSettingRow("col_${col.id}")
    data class SmartCol(val col: com.pocketlauncher.data.games.SmartGameCollection) : HubSettingRow("smart_col_${col.id}")

    // Emulators
    data class SystemEmu(val system: GameSystem) : HubSettingRow("emu_${system.id}")

    // Scraper
    data object ScraperProvider : HubSettingRow("scraper_provider")
    data object ScreenScraperCreds : HubSettingRow("ss_creds")
    data object TgdbApiKey : HubSettingRow("tgdb_key")
    data object SteamGridDbApiKey : HubSettingRow("sgdb_key")
    data object ScraperRegion : HubSettingRow("ss_region")
    data object ScrapeMediaOptions : HubSettingRow("scrape_media_options")
    data object ScrapeMissing : HubSettingRow("scrape_missing")
    data object ScrapeAll : HubSettingRow("scrape_all")
    data object ScrapeAllLibrary : HubSettingRow("scrape_all_library")
    data object ScrapeRetryFailed : HubSettingRow("scrape_retry_failed")
    data object CancelScrape : HubSettingRow("cancel_scrape")
    data object CleanOrphanedData : HubSettingRow("clean_orphaned_data")
    data object DeleteAllVideos : HubSettingRow("delete_all_videos")

    // RetroAchievements
    data object RaCreds : HubSettingRow("ra_creds")
    data object RaGetKey : HubSettingRow("ra_get_key")
    data object RaHardcore : HubSettingRow("ra_hardcore")
    data object RaScanLibrary : HubSettingRow("ra_scan_library")
    data object RaCancelScan : HubSettingRow("ra_cancel_scan")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun SettingsRowsList(
    groups: List<HubSettingsGroup>,
    collapsible: Boolean = false,
    expandedGroups: Set<Int> = emptySet(),
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    scrollState: ScrollState,
    safeFocus: Int,
    showFocus: Boolean,
    secondaryActionSelected: Boolean,
    prefs: LauncherPrefs,
    libraryState: com.pocketlauncher.data.games.GameLibraryState,
    hiddenCount: Int,
    scrapeProgress: com.pocketlauncher.data.games.ScrapeProgress?,
    failedScrapeCount: Int = 0,
    maintenanceProgress: GameLibraryRepository.HubMaintenanceProgress? = null,
    isImportingTheme: Boolean = false,
    themeImportProgress: com.pocketlauncher.data.games.ThemeImportProgress? = null,
    defaultDataPath: String,
    onFocusRow: (Int) -> Unit,
    onToggleGroup: (Int) -> Unit = {},
    onActivate: (HubSettingRow, Boolean) -> Unit,
    onSelectViewMode: (GameHubViewMode) -> Unit,
    onSelectRegion: (String) -> Unit,
    onTogglePref: (HubSettingRow, Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val regions = listOf("eu", "us", "jp", "wor")
    val totalRows = remember(groups) { groups.sumOf { it.rows.size } }

    if (totalRows == 0) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.game_hub_empty_library_body), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        return
    }

    val groupStartOffsets = remember(groups, collapsible, expandedGroups) {
        var acc = 0
        groups.map { g ->
            val start = acc
            if (collapsible) acc += 1
            if (!collapsible || g.titleRes in expandedGroups) acc += g.rows.size
            start
        }
    }

    val marginPx = with(LocalDensity.current) { 36.dp.toPx() }
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalFade(scrollState)
            .verticalScroll(scrollState)
            .padding(bottom = 16.dp + bottomContentPadding)
    ) {
        groups.forEachIndexed { gIdx, group ->
            val baseOffset = groupStartOffsets.getOrElse(gIdx) { 0 }
            val isExpanded = !collapsible || group.titleRes in expandedGroups
            val headerIdx = baseOffset
            val rowsBaseOffset = if (collapsible) baseOffset + 1 else baseOffset
            val groupCardShape = RoundedCornerShape(16.dp)
            Surface(
                shape = groupCardShape,
                color = colors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(com.pocketlauncher.ui.components.etchedGlass())
                        .let {
                            if (animationsEnabled) {
                                it.animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
                            } else it
                        }
                        .padding(vertical = 8.dp)
                ) {
                    if (collapsible) {
                        val headerFocused = showFocus && headerIdx == safeFocus
                        val headerBringIntoView = remember(group.titleRes) { BringIntoViewRequester() }
                        var headerH by remember(group.titleRes) { mutableIntStateOf(0) }
                        var headerW by remember(group.titleRes) { mutableIntStateOf(0) }
                        LaunchedEffect(headerFocused) {
                            if (headerFocused) {
                                headerBringIntoView.bringIntoView(
                                    Rect(
                                        left = 0f,
                                        top = -marginPx,
                                        right = headerW.toFloat().coerceAtLeast(1f),
                                        bottom = headerH.toFloat().coerceAtLeast(1f) + marginPx
                                    )
                                )
                            }
                        }
                        val chevronRotation by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (isExpanded) 180f else 0f,
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastEffectsSpec() else androidx.compose.animation.core.snap(),
                            label = "hubGroupChevron_${group.titleRes}"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(headerBringIntoView)
                                .onSizeChanged { headerW = it.width; headerH = it.height }
                                .padding(horizontal = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (headerFocused) colors.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (headerFocused) Modifier.border(
                                        1.5.dp,
                                        colors.primary,
                                        RoundedCornerShape(12.dp)
                                    ) else Modifier
                                )
                                .clickable {
                                    onFocusRow(headerIdx)
                                    onToggleGroup(group.titleRes)
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = stringResource(group.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (headerFocused) colors.onPrimaryContainer else colors.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isExpanded) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (headerFocused) colors.primary.copy(alpha = 0.22f) else colors.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = group.rows.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (headerFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = if (headerFocused) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(group.titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    if (isExpanded) {
                    if (collapsible && group.rows.isNotEmpty()) {
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }
                    group.rows.forEachIndexed { localIdx, row ->
                        if (localIdx > 0) {
                            HorizontalDivider(
                                color = colors.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        val idx = rowsBaseOffset + localIdx
                        val focused = showFocus && idx == safeFocus
                        val secFocused = focused && secondaryActionSelected
                        val bringIntoViewRequester = remember(row) { BringIntoViewRequester() }
                        var rowHeightPx by remember(row) { mutableIntStateOf(0) }
                        var rowWidthPx by remember(row) { mutableIntStateOf(0) }
                        LaunchedEffect(focused) {
                            if (focused) {
                                val h = rowHeightPx.toFloat().coerceAtLeast(1f)
                                val w = rowWidthPx.toFloat().coerceAtLeast(1f)
                                bringIntoViewRequester.bringIntoView(
                                    Rect(
                                        left = 0f,
                                        top = -marginPx,
                                        right = w,
                                        bottom = h + marginPx
                                    )
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged {
                                    rowWidthPx = it.width
                                    rowHeightPx = it.height
                                }
                                .bringIntoViewRequester(bringIntoViewRequester)
                        ) {
                            when (row) {
                                HubSettingRow.ImportEsDeThemeZip -> {
                                    val importingSub = when {
                                        themeImportProgress?.fraction != null -> {
                                            val pct = (themeImportProgress.fraction * 100f).toInt().coerceIn(0, 100)
                                            stringResource(R.string.pocket_hub_importing_theme_pct, pct, themeImportProgress.extractedFiles)
                                        }
                                        themeImportProgress != null -> {
                                            stringResource(R.string.pocket_hub_importing_theme_files, themeImportProgress.extractedFiles)
                                        }
                                        isImportingTheme -> stringResource(R.string.pocket_hub_importing_theme_files, 0)
                                        else -> stringResource(R.string.pocket_hub_import_theme_zip_sub)
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HubActionItemCard(
                                            icon = Icons.Rounded.FolderOpen,
                                            title = stringResource(R.string.pocket_hub_import_theme_zip),
                                            subtitle = importingSub,
                                            focused = focused,
                                            onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                        )
                                        if (isImportingTheme || themeImportProgress != null) {
                                            val frac = themeImportProgress?.fraction
                                            if (frac != null) {
                                                LinearWavyProgressIndicator(
                                                    progress = { frac.coerceIn(0f, 1f) },
                                                    wavelength = 32.dp,
                                                    amplitude = { 0.55f },
                                                    waveSpeed = 6.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 2.dp)
                                                )
                                            } else {
                                                LinearWavyProgressIndicator(
                                                    wavelength = 32.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                HubSettingRow.EsDeTheme -> {
                                    HubActionItemCard(
                                        icon = Icons.Rounded.Palette,
                                        title = stringResource(R.string.pocket_hub_esde_theme_title),
                                        subtitle = com.pocketlauncher.data.games.EsDeThemeLoader.displayNameForTheme(context, prefs.gameHubEsDeThemeName),
                                        focused = focused,
                                        onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                    )
                                }
                                HubSettingRow.BackgroundSource -> {
                                    val labelRes = when {
                                        prefs.gameHubUseLauncherWallpaper -> R.string.pocket_hub_bg_source_launcher
                                        prefs.gameHubUseGameArtBackdrop -> R.string.pocket_hub_bg_source_game_art
                                        prefs.gameHubThemeUseBackgrounds && !prefs.gameHubEsDeThemeName.isNullOrBlank() -> R.string.pocket_hub_bg_source_theme
                                        prefs.gameHubAmoledSurface -> R.string.pocket_hub_bg_source_amoled
                                        else -> R.string.pocket_hub_bg_source_solid
                                    }
                                    HubActionItemCard(
                                        icon = Icons.Rounded.Palette,
                                        title = stringResource(R.string.pocket_hub_bg_source_title),
                                        subtitle = stringResource(labelRes),
                                        focused = focused,
                                        onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                    )
                                }
                                HubSettingRow.ThemeBgVariant -> {
                                    val assets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
                                    val selectedVariant = assets.backgroundVariants.firstOrNull {
                                        it.id.equals(prefs.gameHubThemeBgVariant, ignoreCase = true)
                                    } ?: assets.backgroundVariants.firstOrNull()
                                    HubActionItemCard(
                                        icon = Icons.Rounded.AutoAwesome,
                                        title = stringResource(R.string.pocket_hub_theme_bg_variant),
                                        subtitle = selectedVariant?.displayName ?: "",
                                        focused = focused,
                                        onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                    )
                                }
                                HubSettingRow.ThemeColor -> HubThemeColorRow(
                                    selectedColorIdx = prefs.gameHubThemeColor,
                                    focused = focused,
                                    onSelectColor = { colorIdx ->
                                        onFocusRow(idx)
                                        LauncherSettings.setGameHubThemeColor(context, colorIdx)
                                    }
                                )
                                HubSettingRow.ViewMode -> {
                                    val mode = GameHubViewMode.fromName(prefs.gameHubSystemViewMode)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.game_hub_settings_view_mode),
                                        options = listOf(stringResource(R.string.game_hub_view_carousel), stringResource(R.string.game_hub_view_grid), stringResource(R.string.game_hub_view_list)),
                                        selectedIdx = mode.ordinal,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); onSelectViewMode(GameHubViewMode.entries[i]) }
                                    )
                                }
                                HubSettingRow.GamesViewMode -> {
                                    val mode = GameHubViewMode.fromName(prefs.gameHubGamesViewMode)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.game_hub_settings_games_view_mode),
                                        options = listOf(stringResource(R.string.game_hub_view_carousel), stringResource(R.string.game_hub_view_grid), stringResource(R.string.game_hub_view_list)),
                                        selectedIdx = mode.ordinal,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubGamesViewMode(context, GameHubViewMode.entries[i].name) }
                                    )
                                }
                                HubSettingRow.Density -> {
                                    val vals = listOf("COMPACT", "COMFORTABLE", "LARGE")
                                    val dIdx = vals.indexOf(prefs.gameHubDensity).let { if (it >= 0) it else 1 }
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_density_title),
                                        options = listOf(stringResource(R.string.pocket_hub_density_compact), stringResource(R.string.pocket_hub_density_comfortable), stringResource(R.string.pocket_hub_density_large)),
                                        selectedIdx = dIdx,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubDensity(context, vals[i]) }
                                    )
                                }
                                HubSettingRow.GamesDensity -> {
                                    val vals = listOf("COMPACT", "COMFORTABLE", "LARGE")
                                    val dIdx = vals.indexOf(prefs.gameHubGamesDensity).let { if (it >= 0) it else 1 }
                                    val gamesCardsEnabled = !prefs.gameHubGamesViewMode.equals("LIST", ignoreCase = true)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_density_title),
                                        options = listOf(stringResource(R.string.pocket_hub_density_compact), stringResource(R.string.pocket_hub_density_comfortable), stringResource(R.string.pocket_hub_density_large)),
                                        selectedIdx = dIdx,
                                        focused = focused,
                                        enabled = gamesCardsEnabled,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubGamesDensity(context, vals[i]) }
                                    )
                                }
                                HubSettingRow.CornerRadius -> {
                                    val vals = listOf("SOFT", "ROUNDED", "EXPRESSIVE")
                                    val cIdx = vals.indexOf(prefs.gameHubCornerRadius).let { if (it >= 0) it else 1 }
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_corners_title),
                                        options = listOf(stringResource(R.string.pocket_hub_corners_soft), stringResource(R.string.pocket_hub_corners_rounded), stringResource(R.string.pocket_hub_corners_expressive)),
                                        selectedIdx = cIdx,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubCornerRadius(context, vals[i]) }
                                    )
                                }
                                HubSettingRow.GamesCornerRadius -> {
                                    val vals = listOf("SOFT", "ROUNDED", "EXPRESSIVE")
                                    val cIdx = vals.indexOf(prefs.gameHubGamesCornerRadius).let { if (it >= 0) it else 1 }
                                    val gamesCardsEnabled = !prefs.gameHubGamesViewMode.equals("LIST", ignoreCase = true)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_corners_title),
                                        options = listOf(stringResource(R.string.pocket_hub_corners_soft), stringResource(R.string.pocket_hub_corners_rounded), stringResource(R.string.pocket_hub_corners_expressive)),
                                        selectedIdx = cIdx,
                                        focused = focused,
                                        enabled = gamesCardsEnabled,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubGamesCornerRadius(context, vals[i]) }
                                    )
                                }
                                HubSettingRow.CoverFit -> {
                                    val vals = listOf("CROP", "FIT")
                                    val cIdx = vals.indexOf(prefs.gameHubCoverFit).let { if (it >= 0) it else 0 }
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_cover_fit_title),
                                        options = listOf(stringResource(R.string.pocket_hub_cover_fit_crop), stringResource(R.string.pocket_hub_cover_fit_fit)),
                                        selectedIdx = cIdx,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubCoverFit(context, vals[i]) }
                                    )
                                }
                                HubSettingRow.ArtStyle -> {
                                    val styles = listOf("AUTO", "COVERS", "3DBOXES", "MIXIMAGES")
                                    val aIdx = styles.indexOfFirst { it.equals(prefs.gameHubArtStyle, ignoreCase = true) }.coerceAtLeast(0)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_art_style_title),
                                        options = listOf(
                                            stringResource(R.string.pocket_hub_art_style_auto),
                                            stringResource(R.string.pocket_hub_art_style_covers),
                                            stringResource(R.string.pocket_hub_art_style_3dboxes),
                                            stringResource(R.string.pocket_hub_art_style_miximages)
                                        ),
                                        selectedIdx = aIdx,
                                        focused = focused,
                                        columnsPerRow = 2,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubArtStyle(context, styles[i]) }
                                    )
                                }
                                is HubSettingRow.GroupHeader -> Unit
                                HubSettingRow.SystemCardGameArt -> HubSwitchCard(stringResource(R.string.pocket_hub_sys_card_game_art), stringResource(R.string.pocket_hub_sys_card_game_art_sub), prefs.gameHubSystemCardGameArt, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowMarquee -> HubSwitchCard(stringResource(R.string.pocket_hub_show_marquee), stringResource(R.string.pocket_hub_show_marquee_sub), prefs.gameHubShowMarquee, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowSingleScreenHero -> HubSwitchCard(stringResource(R.string.pocket_hub_show_hero_section), stringResource(R.string.pocket_hub_show_hero_section_sub), prefs.gameHubShowSingleScreenHero, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowSystemBadges -> HubSwitchCard(stringResource(R.string.pocket_hub_show_sys_badges), stringResource(R.string.pocket_hub_show_sys_badges_sub), prefs.gameHubShowSystemBadges, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowSystemNames -> HubSwitchCard(stringResource(R.string.pocket_hub_show_sys_names), stringResource(R.string.pocket_hub_show_sys_names_sub), prefs.gameHubShowSystemNames, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowPlaytimeInList -> HubSwitchCard(stringResource(R.string.pocket_hub_show_playtime_list), stringResource(R.string.pocket_hub_show_playtime_list_sub), prefs.gameHubShowPlaytimeInList, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.UsageStatsPlaytime -> {
                                    val granted = com.pocketlauncher.data.games.PlaytimeSessionTracker.hasUsageStatsPermission(context)
                                    HubActionItemCard(
                                        icon = Icons.Rounded.History,
                                        title = stringResource(R.string.pocket_hub_playtime_usage_title),
                                        subtitle = stringResource(
                                            if (granted) R.string.pocket_hub_playtime_usage_sub_granted
                                            else R.string.pocket_hub_playtime_usage_sub_denied
                                        ),
                                        focused = focused,
                                        onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                    )
                                }
                                HubSettingRow.BackdropBlur -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_blur_title),
                                        value = prefs.gameHubBackdropBlur,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubBackdropBlur(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.BackdropDim -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_dim_title),
                                        value = prefs.gameHubBackdropDim,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubBackdropDim(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.SystemCardBlur -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_system_card_blur_title),
                                        value = prefs.gameHubSystemCardBlur,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubSystemCardBlur(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.SystemCardDim -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_system_card_dim_title),
                                        value = prefs.gameHubSystemCardDim,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubSystemCardDim(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.HeroDim -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_hero_dim_title),
                                        value = prefs.gameHubHeroDim,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubHeroDim(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.HeroBlur -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_hero_blur_title),
                                        value = prefs.gameHubHeroBlur,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubHeroBlur(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.CompanionDim -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_companion_dim_title),
                                        value = prefs.gameHubCompanionDim,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubCompanionDim(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.CompanionBlur -> {
                                    HubSliderCard(
                                        title = stringResource(R.string.pocket_hub_companion_blur_title),
                                        value = prefs.gameHubCompanionBlur,
                                        focused = focused,
                                        onValueChange = { v ->
                                            onFocusRow(idx)
                                            LauncherSettings.setGameHubCompanionBlur(context, v)
                                        }
                                    )
                                }
                                HubSettingRow.DisplayMode -> {
                                    val modes = listOf("BOTTOM", "BOTH", "TOP")
                                    val mIdx = modes.indexOf(prefs.gameHubDisplayMode).let { if (it >= 0) it else 1 }
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_display_mode_title),
                                        options = listOf(
                                            stringResource(R.string.pocket_hub_screen_bottom),
                                            stringResource(R.string.pocket_hub_screen_both),
                                            stringResource(R.string.pocket_hub_screen_top)
                                        ),
                                        selectedIdx = mIdx,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubDisplayMode(context, modes[i]) }
                                    )
                                }
                                HubSettingRow.PreferredHostScreen -> {
                                    val hostScreens = listOf("secondary", "primary")
                                    val hIdx = hostScreens.indexOf(prefs.gameHubPreferredHostScreen).coerceAtLeast(0)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_selector_screen_title),
                                        options = listOf(
                                            stringResource(R.string.pocket_hub_screen_bottom),
                                            stringResource(R.string.pocket_hub_screen_top)
                                        ),
                                        selectedIdx = hIdx,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubPreferredHostScreen(context, hostScreens[i]) }
                                    )
                                }
                                HubSettingRow.VideoSound -> HubSwitchCard(
                                    stringResource(R.string.pocket_hub_video_sound_title),
                                    stringResource(R.string.pocket_hub_video_sound_sub),
                                    prefs.gameHubVideoSoundEnabled,
                                    focused
                                ) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.AutoSyncCompanion -> HubSwitchCard(
                                    stringResource(R.string.pocket_hub_auto_sync_companion),
                                    stringResource(R.string.pocket_hub_auto_sync_companion_sub),
                                    prefs.gameHubAutoSyncCompanion,
                                    focused
                                ) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.AutoDimBottomOnLaunch -> HubSwitchCard(
                                    stringResource(R.string.pocket_hub_auto_dim_bottom),
                                    stringResource(R.string.pocket_hub_auto_dim_bottom_sub),
                                    prefs.gameHubAutoDimBottomOnLaunch,
                                    focused
                                ) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.FavoritesFirst -> HubSwitchCard(stringResource(R.string.game_hub_settings_favorites_first), stringResource(R.string.game_hub_settings_favorites_first_sub), prefs.gameHubFavoritesFirst, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.PreferMetadataTitles -> HubSwitchCard(stringResource(R.string.game_hub_settings_prefer_metadata_titles), stringResource(R.string.game_hub_settings_prefer_metadata_titles_sub), prefs.gameHubPreferMetadataTitles, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.Slideshow -> HubSwitchCard(stringResource(R.string.game_hub_settings_slideshow), stringResource(R.string.game_hub_settings_slideshow_sub), prefs.gameHubSlideshowEnabled, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.SlideshowSpeed -> {
                                    val steps = listOf(3, 5, 8, 12)
                                    val sIdx = steps.indexOf(prefs.gameHubSlideshowIntervalSec).let { if (it >= 0) it else 1 }
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_slideshow_speed),
                                        options = listOf("3s", "5s", "8s", "12s"),
                                        selectedIdx = sIdx,
                                        focused = focused,
                                        onSelect = { i -> onFocusRow(idx); LauncherSettings.setGameHubSlideshowIntervalSec(context, steps[i]) }
                                    )
                                }
                                HubSettingRow.ShowAndroid -> HubSwitchCard(stringResource(R.string.game_hub_settings_show_android), stringResource(R.string.game_hub_settings_show_android_sub), prefs.gameHubShowAndroidGames, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowAllGames -> HubSwitchCard(stringResource(R.string.game_hub_collection_all), stringResource(R.string.pocket_hub_show_all_games_sub), prefs.gameHubShowAllGames, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowFavorites -> HubSwitchCard(stringResource(R.string.game_hub_collection_favorites), stringResource(R.string.pocket_hub_show_favorites_sub), prefs.gameHubShowFavorites, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowRecents -> HubSwitchCard(stringResource(R.string.game_hub_collection_recents), stringResource(R.string.pocket_hub_show_recents_sub), prefs.gameHubShowRecents, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowEmpty -> HubSwitchCard(stringResource(R.string.game_hub_settings_show_empty_systems), stringResource(R.string.game_hub_settings_show_empty_systems_sub), prefs.gameHubShowEmptySystems, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowActivityLog -> HubSwitchCard(stringResource(R.string.game_hub_settings_show_activity_log), stringResource(R.string.game_hub_settings_show_activity_log_sub), prefs.gameHubShowActivityLog, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.ShowSurpriseMe -> HubSwitchCard(stringResource(R.string.game_hub_settings_show_surprise_me), stringResource(R.string.game_hub_settings_show_surprise_me_sub), prefs.gameHubShowSurpriseMe, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.LaunchTour -> HubActionItemCard(Icons.Rounded.AutoAwesome, stringResource(R.string.game_hub_tour_relaunch), stringResource(R.string.game_hub_tour_relaunch_sub), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })

                                HubSettingRow.RomsFolder -> HubActionItemCard(Icons.Rounded.FolderOpen, stringResource(R.string.settings_game_hub_roms_folder), prefs.gameHubRomsTreeUri?.let { GameHubStorage.formatDisplayPath("", it, context) } ?: stringResource(R.string.settings_game_hub_roms_folder_sub), focused, if (prefs.gameHubRomsTreeUri != null) Icons.Rounded.Close else null, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
                                HubSettingRow.DataFolder -> HubActionItemCard(Icons.Rounded.FolderOpen, stringResource(R.string.settings_game_hub_data_folder), if (prefs.gameHubDataTreeUri == null) stringResource(R.string.settings_game_hub_data_folder_default, defaultDataPath) else GameHubStorage.formatDisplayPath(defaultDataPath, prefs.gameHubDataTreeUri, context), focused, if (prefs.gameHubDataTreeUri != null) Icons.Rounded.Restore else null, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
                                HubSettingRow.EsDeFolder -> HubActionItemCard(Icons.Rounded.FolderOpen, stringResource(R.string.settings_game_hub_media_folder), prefs.gameHubMediaTreeUri?.let { GameHubStorage.formatDisplayPath("", it, context) } ?: stringResource(R.string.settings_game_hub_media_folder_sub), focused, if (prefs.gameHubMediaTreeUri != null) Icons.Rounded.Close else null, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
                                HubSettingRow.ScanNow -> {
                                    val sysCount = libraryState.games.map { it.systemId }.distinct().size
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HubActionItemCard(
                                            icon = Icons.Rounded.Refresh,
                                            title = stringResource(if (libraryState.isScanning) R.string.settings_game_hub_scanning else R.string.settings_game_hub_scan_now),
                                            subtitle = if (libraryState.isScanning && !libraryState.scanCurrentSystem.isNullOrBlank()) stringResource(R.string.game_hub_scanning_system, libraryState.scanCurrentSystem!!, libraryState.scannedGamesCount)
                                            else stringResource(R.string.settings_game_hub_library_summary, libraryState.games.size, sysCount),
                                            focused = focused,
                                            onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                        )
                                        if (libraryState.isScanning) {
                                            LinearWavyProgressIndicator(
                                                progress = { if (libraryState.totalSystemFolders > 0) (libraryState.scannedSystems.size.toFloat() / libraryState.totalSystemFolders.toFloat()).coerceIn(0.05f, 1f) else 0.5f },
                                                wavelength = 36.dp, amplitude = { 0.55f }, waveSpeed = 6.dp, modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                                HubSettingRow.UnhideAll -> HubActionItemCard(Icons.Rounded.Visibility, stringResource(R.string.game_hub_unhide_all, hiddenCount), stringResource(R.string.settings_game_hub_library_section), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.UnhideAllSystems -> HubActionItemCard(Icons.Rounded.Visibility, stringResource(R.string.pocket_hub_unhide_systems, prefs.gameHubHiddenSystems.size), stringResource(R.string.settings_game_hub_library_section), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })

                                HubSettingRow.CreateCollection -> HubActionItemCard(Icons.Rounded.Add, stringResource(R.string.game_hub_collection_create), stringResource(R.string.game_hub_collections_section), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.CreateSmartCollection -> HubActionItemCard(Icons.Rounded.AutoAwesome, stringResource(R.string.smart_col_create_title), stringResource(R.string.smart_col_create_subtitle), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                is HubSettingRow.CustomCol -> HubActionItemCard(Icons.Rounded.Edit, row.col.name, stringResource(R.string.game_hub_system_game_count, row.col.gameIds.size), focused, Icons.Rounded.Delete, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
                                is HubSettingRow.SmartCol -> {
                                    val matchCount = remember(libraryState.games, row.col) {
                                        com.pocketlauncher.data.games.SmartCollectionEvaluator.evaluate(
                                            games = libraryState.games,
                                            rule = row.col.rule,
                                            raSummaries = RetroAchievementsService.summariesByGameId.value,
                                            backlogMap = com.pocketlauncher.data.games.ActivityLogRepository.backlogStatusByGameId.value,
                                            firstSeenMap = com.pocketlauncher.data.games.ActivityLogRepository.firstSeenMsByGameId.value
                                        ).size
                                    }
                                    val shape = RoundedCornerShape(14.dp)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .clip(shape)
                                            .background(if (focused) colors.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                            .then(if (focused && !secFocused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
                                            .clickable { onFocusRow(idx); onActivate(row, false) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                                        ) {
                                            SmartCollectionEmblem(
                                                collection = row.col,
                                                isFocused = focused,
                                                size = 34.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = row.col.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = stringResource(R.string.smart_col_row_subtitle, matchCount),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (secFocused) colors.errorContainer else androidx.compose.ui.graphics.Color.Transparent,
                                                border = if (secFocused) BorderStroke(2.dp, colors.error) else null,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onFocusRow(idx); onActivate(row, true) }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = stringResource(R.string.action_delete),
                                                        tint = if (secFocused) colors.onErrorContainer else colors.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                is HubSettingRow.SystemEmu -> {
                                    val system = row.system
                                    val installed = remember(system.id) { EmulatorCatalog.getInstalledEmulatorsForSystem(context, system.id) }
                                    val cores = remember(system.id) { EmulatorCatalog.retroArchCoresForSystem(system.id) }
                                    val selectedPkg = prefs.gameHubSystemEmulators[system.id]
                                    val selectedCore = prefs.gameHubRetroArchCores[system.id]
                                    val resolvedPkg = selectedPkg ?: installed.firstOrNull()?.packageName
                                    val coreLabel = if (resolvedPkg?.startsWith("com.retroarch") == true && selectedCore != null) {
                                        cores.firstOrNull { it.fileName == selectedCore }?.label
                                    } else null
                                    val customAppLabel = remember(selectedPkg) {
                                        if (selectedPkg == null || installed.any { it.packageName == selectedPkg }) null
                                        else runCatching {
                                            val ai = context.packageManager.getApplicationInfo(selectedPkg, 0)
                                            context.packageManager.getApplicationLabel(ai).toString()
                                        }.getOrNull()
                                    }
                                    val label = when {
                                        selectedPkg != null && coreLabel != null -> EmulatorCatalog.formatRetroArchCoreLabel(coreLabel)
                                        selectedPkg != null -> installed.firstOrNull { it.packageName == selectedPkg }?.definition?.displayName
                                            ?: customAppLabel
                                            ?: selectedPkg.substringAfterLast('.')
                                        else -> EmulatorCatalog.resolveAutoEmulatorLabel(context, system.id)?.let {
                                            stringResource(R.string.settings_game_hub_emulator_auto, it)
                                        } ?: stringResource(R.string.settings_game_hub_emulator_none)
                                    }
                                    val shape = RoundedCornerShape(14.dp)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .clip(shape)
                                            .background(if (focused) colors.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                            .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier)
                                            .clickable { onFocusRow(idx); onActivate(row, false) }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                            GameSystemBadgeMini(system = system, size = 32.dp, highlighted = focused)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(system.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = if (focused) colors.onSecondaryContainer else colors.onSurface)
                                                Text(label, style = MaterialTheme.typography.bodySmall, color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = if (focused) colors.onSecondaryContainer else colors.onSurfaceVariant)
                                        }
                                    }
                                }

                                HubSettingRow.ScraperProvider -> {
                                    val providers = listOf("AUTO", "TGDB", "SCREENSCRAPER", "STEAMGRIDDB")
                                    val hasSgdbKey = !prefs.gameHubSteamGridDbApiKey.isNullOrBlank()
                                    val effectiveProvider = if (!hasSgdbKey && prefs.gameHubScraperProvider.equals("STEAMGRIDDB", ignoreCase = true)) {
                                        "AUTO"
                                    } else {
                                        prefs.gameHubScraperProvider
                                    }
                                    val pIdx = providers.indexOfFirst { it.equals(effectiveProvider, ignoreCase = true) }.coerceAtLeast(0)
                                    HubSegmentedCard(
                                        title = stringResource(R.string.pocket_hub_scraper_provider_title),
                                        options = listOf(
                                            stringResource(R.string.pocket_hub_scraper_provider_auto),
                                            stringResource(R.string.pocket_hub_scraper_provider_tgdb),
                                            stringResource(R.string.pocket_hub_scraper_provider_ss),
                                            stringResource(R.string.pocket_hub_scraper_provider_sgdb)
                                        ),
                                        selectedIdx = pIdx,
                                        focused = focused,
                                        disabledIndices = if (hasSgdbKey) emptySet() else setOf(3),
                                        columnsPerRow = 2
                                    ) { i ->
                                        if (i == 3 && !hasSgdbKey) return@HubSegmentedCard
                                        onFocusRow(idx)
                                        LauncherSettings.setGameHubScraperProvider(context, providers[i])
                                    }
                                }
                                HubSettingRow.TgdbApiKey -> HubActionItemCard(
                                    icon = Icons.Rounded.Key,
                                    title = stringResource(R.string.pocket_hub_tgdb_key_title),
                                    subtitle = when {
                                        !prefs.gameHubTgdbApiKey.isNullOrBlank() -> stringResource(R.string.pocket_hub_tgdb_key_configured)
                                        com.pocketlauncher.BuildConfig.TGDB_PUBLIC_API_KEY.isNotBlank() -> stringResource(R.string.pocket_hub_tgdb_key_builtin)
                                        else -> stringResource(R.string.pocket_hub_tgdb_key_missing)
                                    },
                                    focused = focused,
                                    onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                )
                                HubSettingRow.SteamGridDbApiKey -> HubActionItemCard(
                                    icon = Icons.Rounded.Key,
                                    title = stringResource(R.string.pocket_hub_sgdb_api_key_title),
                                    subtitle = if (!prefs.gameHubSteamGridDbApiKey.isNullOrBlank()) {
                                        stringResource(R.string.pocket_hub_sgdb_api_key_sub_set)
                                    } else {
                                        stringResource(R.string.pocket_hub_sgdb_api_key_sub_unset)
                                    },
                                    focused = focused,
                                    onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                )
                                HubSettingRow.ScreenScraperCreds -> HubActionItemCard(Icons.Rounded.Key, stringResource(R.string.settings_game_hub_scraper_section), prefs.gameHubScreenScraperUser?.let { stringResource(R.string.game_hub_account_linked, it) } ?: stringResource(R.string.game_hub_account_not_linked), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.ScraperRegion -> {
                                    val rIdx = regions.indexOfFirst { it.equals(prefs.gameHubScraperRegion, ignoreCase = true) }.coerceAtLeast(0)
                                    HubSegmentedCard(stringResource(R.string.game_hub_scraper_region_label), listOf("EU", "US", "JP", "WOR"), rIdx, focused) { i -> onFocusRow(idx); onSelectRegion(regions[i]) }
                                }
                                HubSettingRow.ScrapeMediaOptions -> {
                                    val enabledLabels = buildList {
                                        if (prefs.gameHubScrapeMetadata) add(stringResource(R.string.pocket_hub_scrape_opt_metadata))
                                        if (prefs.gameHubScrapeCovers) add(stringResource(R.string.pocket_hub_scrape_opt_covers))
                                        if (prefs.gameHubScrapeBackcovers) add(stringResource(R.string.pocket_hub_scrape_opt_backcovers))
                                        if (prefs.gameHubScrape3dBoxes) add(stringResource(R.string.pocket_hub_scrape_opt_3dboxes))
                                        if (prefs.gameHubScrapeMiximages) add(stringResource(R.string.pocket_hub_scrape_opt_miximages))
                                        if (prefs.gameHubScrapeScreenshots) add(stringResource(R.string.pocket_hub_scrape_opt_screenshots))
                                        if (prefs.gameHubScrapeTitlescreens) add(stringResource(R.string.pocket_hub_scrape_opt_titlescreens))
                                        if (prefs.gameHubScrapeFanart) add(stringResource(R.string.pocket_hub_scrape_opt_fanart))
                                        if (prefs.gameHubScrapeMarquees) add(stringResource(R.string.pocket_hub_scrape_opt_marquees))
                                        if (prefs.gameHubScrapePhysicalMedia) add(stringResource(R.string.pocket_hub_scrape_opt_physical))
                                        if (prefs.gameHubScrapeManuals) add(stringResource(R.string.pocket_hub_scrape_opt_manuals))
                                        if (prefs.gameHubScrapeVideos) add(stringResource(R.string.pocket_hub_scrape_opt_videos))
                                    }
                                    val summary = if (enabledLabels.isEmpty()) {
                                        stringResource(R.string.pocket_hub_scrape_media_none)
                                    } else {
                                        enabledLabels.joinToString(" · ")
                                    }
                                    HubActionItemCard(
                                        icon = Icons.Rounded.Tune,
                                        title = stringResource(R.string.pocket_hub_scrape_media_title),
                                        subtitle = summary,
                                        focused = focused,
                                        onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                    )
                                }
                                HubSettingRow.ScrapeMissing -> HubActionItemCard(Icons.Rounded.CloudDownload, stringResource(R.string.game_hub_scrape_missing), stringResource(R.string.settings_game_hub_scraper_sub), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.ScrapeAll -> HubActionItemCard(Icons.Rounded.CloudDownload, stringResource(R.string.settings_game_hub_scrape_system), stringResource(R.string.pocket_hub_scrape_select_systems), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.ScrapeAllLibrary -> HubActionItemCard(Icons.Rounded.CloudDownload, stringResource(R.string.pocket_hub_scrape_all_library), stringResource(R.string.pocket_hub_scrape_all_library_sub), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.ScrapeRetryFailed -> HubActionItemCard(Icons.Rounded.Refresh, stringResource(R.string.pocket_hub_scrape_retry_failed, failedScrapeCount), stringResource(R.string.settings_game_hub_scraper_sub), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.CancelScrape -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HubActionItemCard(Icons.Rounded.Close, stringResource(android.R.string.cancel), scrapeProgress?.let { stringResource(R.string.settings_game_hub_scraping_progress, it.completed + 1, it.total.coerceAtLeast(1), it.currentTitle) } ?: "", focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                        if (scrapeProgress != null) {
                                            LinearWavyProgressIndicator(progress = { if (scrapeProgress.total > 0) scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat() else 0f }, wavelength = 36.dp, amplitude = { 0.55f }, waveSpeed = 6.dp, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                                HubSettingRow.CleanOrphanedData -> {
                                    val orphanProg = maintenanceProgress?.takeIf { it.active && it.taskKey == "clean_orphans" }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val subText = if (orphanProg != null) {
                                            if (orphanProg.total > 0) {
                                                stringResource(R.string.pocket_hub_maintenance_progress, orphanProg.processed, orphanProg.total, orphanProg.detail)
                                            } else {
                                                orphanProg.detail
                                            }
                                        } else {
                                            stringResource(R.string.pocket_hub_clean_orphans_sub)
                                        }
                                        HubActionItemCard(
                                            icon = Icons.Rounded.CleaningServices,
                                            title = stringResource(R.string.pocket_hub_clean_orphans_title),
                                            subtitle = subText,
                                            focused = focused,
                                            onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                        )
                                        if (orphanProg != null) {
                                            if (orphanProg.total > 0) {
                                                LinearWavyProgressIndicator(
                                                    progress = { (orphanProg.processed.toFloat() / orphanProg.total.toFloat()).coerceIn(0f, 1f) },
                                                    wavelength = 36.dp,
                                                    amplitude = { 0.55f },
                                                    waveSpeed = 6.dp,
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                                )
                                            } else {
                                                LinearWavyProgressIndicator(
                                                    wavelength = 36.dp,
                                                    amplitude = 0.55f,
                                                    waveSpeed = 6.dp,
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                HubSettingRow.DeleteAllVideos -> {
                                    val delVidProg = maintenanceProgress?.takeIf { it.active && it.taskKey == "delete_videos" }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val subText = if (delVidProg != null) {
                                            if (delVidProg.total > 0) {
                                                stringResource(R.string.pocket_hub_maintenance_progress, delVidProg.processed, delVidProg.total, delVidProg.detail)
                                            } else {
                                                delVidProg.detail
                                            }
                                        } else {
                                            stringResource(R.string.pocket_hub_delete_videos_sub)
                                        }
                                        HubActionItemCard(
                                            icon = Icons.Rounded.DeleteOutline,
                                            title = stringResource(R.string.pocket_hub_delete_videos_title),
                                            subtitle = subText,
                                            focused = focused,
                                            onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                        )
                                        if (delVidProg != null) {
                                            if (delVidProg.total > 0) {
                                                LinearWavyProgressIndicator(
                                                    progress = { (delVidProg.processed.toFloat() / delVidProg.total.toFloat()).coerceIn(0f, 1f) },
                                                    wavelength = 36.dp,
                                                    amplitude = { 0.55f },
                                                    waveSpeed = 6.dp,
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                                )
                                            } else {
                                                LinearWavyProgressIndicator(
                                                    wavelength = 36.dp,
                                                    amplitude = 0.55f,
                                                    waveSpeed = 6.dp,
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                HubSettingRow.RaCreds -> HubActionItemCard(Icons.Rounded.EmojiEvents, stringResource(R.string.game_hub_ra_title), prefs.gameHubRaUsername?.let { stringResource(R.string.game_hub_account_linked, it) } ?: stringResource(R.string.game_hub_account_not_linked), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.RaGetKey -> HubActionItemCard(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.settings_game_hub_ra_get_key), RetroAchievementsService.CONTROL_PANEL_URL, focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                                HubSettingRow.RaHardcore -> HubSwitchCard(stringResource(R.string.game_hub_ra_prefer_hardcore), stringResource(R.string.game_hub_ra_prefer_hardcore_sub), prefs.gameHubRaPreferHardcore, focused) { onFocusRow(idx); onTogglePref(row, it) }
                                HubSettingRow.RaScanLibrary -> HubActionItemCard(
                                    icon = Icons.Rounded.Refresh,
                                    title = stringResource(R.string.pocket_hub_ra_scan_library),
                                    subtitle = stringResource(R.string.pocket_hub_ra_scan_library_sub),
                                    focused = focused,
                                    onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                )
                                HubSettingRow.RaCancelScan -> {
                                    val prog by RetroAchievementsService.scanProgress.collectAsState()
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
                                        HubActionItemCard(
                                            icon = Icons.Rounded.Close,
                                            title = stringResource(android.R.string.cancel),
                                            subtitle = prog?.currentTitle ?: "",
                                            focused = focused,
                                            onPrimaryClick = { onFocusRow(idx); onActivate(row, false) }
                                        )
                                        if (prog != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.pocket_hub_ra_scan_title,
                                                        prog!!.completed,
                                                        prog!!.total.coerceAtLeast(1)
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = colors.primaryContainer
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.pocket_hub_ra_scan_linked_badge, prog!!.matchedCount),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            LinearWavyProgressIndicator(
                                                progress = { if (prog!!.total > 0) prog!!.completed.toFloat() / prog!!.total.toFloat() else 0f },
                                                wavelength = 36.dp,
                                                amplitude = { 0.55f },
                                                waveSpeed = 6.dp,
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
