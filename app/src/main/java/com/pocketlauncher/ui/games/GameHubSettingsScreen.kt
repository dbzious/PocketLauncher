package com.pocketlauncher.ui.games

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import com.pocketlauncher.ui.components.verticalFade
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import kotlinx.coroutines.launch

internal enum class PocketHubSettingsSection(
    val labelRes: Int,
    val icon: ImageVector
) {
    GENERAL(R.string.pocket_hub_settings_sec_general, Icons.Rounded.Tune),
    APPEARANCE(R.string.pocket_hub_settings_sec_appearance, Icons.Rounded.Palette),
    BOTTOM_SCREEN(R.string.pocket_hub_settings_sec_dual_screen, Icons.Rounded.TabletAndroid),
    LIBRARY(R.string.pocket_hub_settings_sec_library, Icons.Rounded.FolderOpen),
    COLLECTIONS(R.string.pocket_hub_settings_sec_collections, Icons.Rounded.CollectionsBookmark),
    EMULATORS(R.string.pocket_hub_settings_sec_emulators, Icons.Rounded.SportsEsports),
    SCRAPER(R.string.pocket_hub_settings_sec_scraper, Icons.Rounded.CloudDownload),
    RETROACHIEVEMENTS(R.string.pocket_hub_settings_sec_ra, Icons.Rounded.EmojiEvents)
}

private data class HubSettingsGroup(
    val titleRes: Int,
    val rows: List<HubSettingRow>
)

private sealed class HubSettingRow(val key: String) {
    // General
    data object FavoritesFirst : HubSettingRow("fav_first")
    data object ShowSystemBadges : HubSettingRow("show_sys_badges")
    data object ShowSystemNames : HubSettingRow("show_sys_names")
    data object ShowPlaytimeInList : HubSettingRow("show_playtime_list")
    data object ShowAndroid : HubSettingRow("show_android")
    data object ShowEmpty : HubSettingRow("show_empty")
    data object Slideshow : HubSettingRow("slideshow")
    data object SlideshowSpeed : HubSettingRow("slideshow_speed")
    data object LaunchTour : HubSettingRow("tour")

    // Appearance
    data object EsDeTheme : HubSettingRow("esde_theme")
    data object ImportEsDeThemeZip : HubSettingRow("import_theme_zip")
    data object BackgroundSource : HubSettingRow("bg_source")
    data object ThemeBgVariant : HubSettingRow("theme_bg_variant")
    data object ThemeColor : HubSettingRow("theme_color")
    data object ViewMode : HubSettingRow("view_mode")
    data object GamesViewMode : HubSettingRow("games_view_mode")
    data object Density : HubSettingRow("density")
    data object CornerRadius : HubSettingRow("corner_radius")
    data object CoverFit : HubSettingRow("cover_fit")
    data object SystemCardGameArt : HubSettingRow("sys_card_game_art")
    data object ShowPhysicalArt : HubSettingRow("physical_art")
    data object ShowMarquee : HubSettingRow("show_marquee")
    data object ShowSingleScreenHero : HubSettingRow("show_single_screen_hero")
    data object CompanionDim : HubSettingRow("companion_dim")
    data object CompanionBlur : HubSettingRow("companion_blur")
    data object VideoSound : HubSettingRow("video_sound")
    data object DisplayMode : HubSettingRow("display_mode")
    data object PreferredHostScreen : HubSettingRow("preferred_host_screen")
    data object AutoDimBottomOnLaunch : HubSettingRow("auto_dim_bottom")
    data object AutoSyncCompanion : HubSettingRow("auto_sync_companion")
    data object BackdropDim : HubSettingRow("backdrop_dim")
    data object BackdropBlur : HubSettingRow("backdrop_blur")

    // 2. Library & Folders
    data object RomsFolder : HubSettingRow("roms")
    data object DataFolder : HubSettingRow("data")
    data object EsDeFolder : HubSettingRow("esde")
    data object ScanNow : HubSettingRow("scan")
    data object UnhideAll : HubSettingRow("unhide_all")
    data object UnhideAllSystems : HubSettingRow("unhide_all_systems")

    // 3. Collections
    data object CreateCollection : HubSettingRow("create_col")
    data class CustomCol(val col: GameCollection) : HubSettingRow("col_${col.id}")

    // 4. Emulators
    data class SystemEmu(val system: GameSystem) : HubSettingRow("emu_${system.id}")

    // 5. Scraper
    data object ScraperProvider : HubSettingRow("scraper_provider")
    data object ScreenScraperCreds : HubSettingRow("ss_creds")
    data object TgdbApiKey : HubSettingRow("tgdb_key")
    data object ScraperRegion : HubSettingRow("ss_region")
    data object ScrapeMediaOptions : HubSettingRow("scrape_media_options")
    data object ScrapeMissing : HubSettingRow("scrape_missing")
    data object ScrapeAll : HubSettingRow("scrape_all")
    data object ScrapeAllLibrary : HubSettingRow("scrape_all_library")
    data object CancelScrape : HubSettingRow("cancel_scrape")
    data object CleanOrphanedData : HubSettingRow("clean_orphaned_data")
    data object DeleteAllVideos : HubSettingRow("delete_all_videos")

    // 6. RetroAchievements
    data object RaCreds : HubSettingRow("ra_creds")
    data object RaGetKey : HubSettingRow("ra_get_key")
    data object RaHardcore : HubSettingRow("ra_hardcore")
    data object RaScanLibrary : HubSettingRow("ra_scan_library")
    data object RaCancelScan : HubSettingRow("ra_cancel_scan")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GameHubSettingsScreen(
    prefs: LauncherPrefs,
    isDualScreenActive: Boolean,
    usingGamepad: Boolean,
    gamepadHintBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    initialSection: PocketHubSettingsSection? = null,
    onRegisterActionHandler: (((GamepadAction) -> Boolean)?) -> Unit,
    onPullFractionChange: (Float) -> Unit = {},
    onLaunchTour: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val scrapeProgress by GameScraper.progress.collectAsState()
    val maintenanceProgress by GameLibraryRepository.maintenanceProgress.collectAsState()
    val raScanProgress by RetroAchievementsService.scanProgress.collectAsState()
    val availableThemes by com.pocketlauncher.data.games.EsDeThemeLoader.availableThemes.collectAsState()
    val importedThemes by com.pocketlauncher.data.games.EsDeThemeLoader.importedThemes.collectAsState()
    val activeThemeAssets by com.pocketlauncher.data.games.EsDeThemeLoader.activeAssets.collectAsState()
    val isImportingTheme by com.pocketlauncher.data.games.EsDeThemeLoader.isImporting.collectAsState()
    val themeImportProgress by com.pocketlauncher.data.games.EsDeThemeLoader.importProgress.collectAsState()

    val themeZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = com.pocketlauncher.data.games.EsDeThemeLoader.importThemeZip(context, uri)
                if (res.isSuccess) {
                    val name = res.getOrThrow()
                    LauncherSettings.setGameHubEsDeThemeName(context, name)
                    com.pocketlauncher.data.games.EsDeThemeLoader.refreshThemes(context, prefs.gameHubMediaTreeUri, name, force = true)
                    Toast.makeText(context, context.getString(R.string.pocket_hub_theme_import_ok, name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.pocket_hub_theme_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var activeSectionIndex by remember { mutableIntStateOf(0) }
    var focusInDrawer by remember { mutableStateOf(false) }
    var focusedRowIndex by remember { mutableIntStateOf(0) }
    var secondaryActionSelected by remember { mutableStateOf(false) }

    var newCollectionDialog by remember { mutableStateOf(false) }
    var renameCollectionTarget by remember { mutableStateOf<GameCollection?>(null) }
    var emuPickerSystem by remember { mutableStateOf<GameSystem?>(null) }
    var scrapePickerOnlyMissing by remember { mutableStateOf<Boolean?>(null) }
    var showSsCredsDialog by remember { mutableStateOf(false) }
    var showTgdbKeyDialog by remember { mutableStateOf(false) }
    var showRaCredsDialog by remember { mutableStateOf(false) }
    var showThemePickerDialog by remember { mutableStateOf(false) }
    var showBgSourcePickerDialog by remember { mutableStateOf(false) }
    var showBgVariantPickerDialog by remember { mutableStateOf(false) }
    var showScrapeMediaDialog by remember { mutableStateOf(false) }
    var showDeleteVideosDialog by remember { mutableStateOf(false) }
    var showHiddenGamesDialog by remember { mutableStateOf(false) }
    var showHiddenSystemsDialog by remember { mutableStateOf(false) }
    var isCleaningOrphans by remember { mutableStateOf(false) }

    val anyDialogOpen = newCollectionDialog || renameCollectionTarget != null ||
        emuPickerSystem != null || scrapePickerOnlyMissing != null ||
        showSsCredsDialog || showTgdbKeyDialog || showRaCredsDialog ||
        showThemePickerDialog || showBgSourcePickerDialog || showBgVariantPickerDialog ||
        showScrapeMediaDialog || showDeleteVideosDialog ||
        showHiddenGamesDialog || showHiddenSystemsDialog

    val contentScrollState = rememberScrollState()
    val drawerListState = rememberLazyListState()
    val sectionStripState = rememberLazyListState()
    val sections = remember(isDualScreenActive) {
        PocketHubSettingsSection.entries.filter { isDualScreenActive || it != PocketHubSettingsSection.BOTTOM_SCREEN }
    }
    LaunchedEffect(initialSection, sections) {
        if (initialSection != null) {
            val targetIdx = sections.indexOf(initialSection)
            if (targetIdx >= 0) {
                activeSectionIndex = targetIdx
                focusInDrawer = false
            }
        }
    }
    val activeSection = sections.getOrElse(activeSectionIndex) { PocketHubSettingsSection.GENERAL }
    val defaultDataPath = remember { GameHubStorage.defaultDisplayPath(context) }
    val detectedSystems = remember(libraryState.games) {
        libraryState.games.map { it.systemId }
            .distinct()
            .mapNotNull { GameSystem.fromId(it) }
            .filter { it != GameSystem.ANDROID }
            .sortedWith(GameSystem.FAMILY_ALPHA_COMPARATOR)
    }

    val groups: List<HubSettingsGroup> = remember(
        activeSection,
        isDualScreenActive,
        prefs.gameHubDisplayMode,
        prefs.gameHubEsDeThemeName,
        prefs.gameHubThemeUseBackgrounds,
        prefs.gameHubSlideshowEnabled,
        activeThemeAssets.backgroundVariants.size,
        hiddenGameIds.size,
        prefs.gameHubHiddenSystems.size,
        customCollections,
        detectedSystems,
        scrapeProgress?.active,
        raScanProgress?.active
    ) {
        when (activeSection) {
            PocketHubSettingsSection.GENERAL -> buildList {
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_lists,
                        rows = listOf(
                            HubSettingRow.FavoritesFirst,
                            HubSettingRow.ShowAndroid,
                            HubSettingRow.ShowEmpty
                        )
                    )
                )
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_assistant,
                        rows = listOf(HubSettingRow.LaunchTour)
                    )
                )
            }
            PocketHubSettingsSection.BOTTOM_SCREEN -> buildList {
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_display_mode,
                        rows = buildList {
                            add(HubSettingRow.DisplayMode)
                            if (prefs.gameHubDisplayMode != "BOTH") {
                                add(HubSettingRow.ShowSingleScreenHero)
                            }
                        }
                    )
                )
                if (prefs.gameHubDisplayMode == "BOTH") {
                    add(
                        HubSettingsGroup(
                            titleRes = R.string.pocket_hub_group_bottom_screen,
                            rows = buildList {
                                add(HubSettingRow.PreferredHostScreen)
                                add(HubSettingRow.VideoSound)
                                add(HubSettingRow.Slideshow)
                                if (prefs.gameHubSlideshowEnabled) add(HubSettingRow.SlideshowSpeed)
                                add(HubSettingRow.ShowMarquee)
                                add(HubSettingRow.CompanionDim)
                                add(HubSettingRow.CompanionBlur)
                                add(HubSettingRow.AutoSyncCompanion)
                                add(HubSettingRow.AutoDimBottomOnLaunch)
                            }
                        )
                    )
                }
            }
            PocketHubSettingsSection.APPEARANCE -> buildList {
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_theme,
                        rows = buildList {
                            add(HubSettingRow.EsDeTheme)
                            add(HubSettingRow.ImportEsDeThemeZip)
                            add(HubSettingRow.BackgroundSource)
                            if (!prefs.gameHubEsDeThemeName.isNullOrBlank()) {
                                if (prefs.gameHubThemeUseBackgrounds && activeThemeAssets.backgroundVariants.isNotEmpty()) {
                                    add(HubSettingRow.ThemeBgVariant)
                                }
                            }
                        }
                    )
                )
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_color_surface,
                        rows = listOf(
                            HubSettingRow.ThemeColor
                        )
                    )
                )
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_layout_shape,
                        rows = buildList {
                            add(HubSettingRow.ViewMode)
                            add(HubSettingRow.GamesViewMode)
                            add(HubSettingRow.Density)
                            add(HubSettingRow.CornerRadius)
                            if (!isDualScreenActive) {
                                add(HubSettingRow.ShowSingleScreenHero)
                            }
                        }
                    )
                )
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_artwork_bg,
                        rows = buildList {
                            add(HubSettingRow.SystemCardGameArt)
                            add(HubSettingRow.ShowSystemNames)
                            add(HubSettingRow.ShowSystemBadges)
                            add(HubSettingRow.ShowPlaytimeInList)
                            add(HubSettingRow.CoverFit)
                            add(HubSettingRow.ShowPhysicalArt)
                            add(HubSettingRow.BackdropDim)
                            add(HubSettingRow.BackdropBlur)
                        }
                    )
                )
            }
            PocketHubSettingsSection.LIBRARY -> listOf(
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_folders,
                    rows = listOf(
                        HubSettingRow.RomsFolder,
                        HubSettingRow.DataFolder,
                        HubSettingRow.EsDeFolder
                    )
                ),
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_maintenance,
                    rows = buildList {
                        add(HubSettingRow.ScanNow)
                        if (hiddenGameIds.isNotEmpty()) add(HubSettingRow.UnhideAll)
                        if (prefs.gameHubHiddenSystems.isNotEmpty()) add(HubSettingRow.UnhideAllSystems)
                    }
                )
            )
            PocketHubSettingsSection.COLLECTIONS -> listOf(
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_collections,
                    rows = buildList {
                        add(HubSettingRow.CreateCollection)
                        customCollections.forEach { add(HubSettingRow.CustomCol(it)) }
                    }
                )
            )
            PocketHubSettingsSection.EMULATORS -> if (detectedSystems.isEmpty()) emptyList() else listOf(
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_emulators,
                    rows = detectedSystems.map { HubSettingRow.SystemEmu(it) }
                )
            )
            PocketHubSettingsSection.SCRAPER -> buildList {
                add(
                    HubSettingsGroup(
                        titleRes = R.string.pocket_hub_group_scraper_account,
                        rows = listOf(
                            HubSettingRow.ScraperProvider,
                            HubSettingRow.TgdbApiKey,
                            HubSettingRow.ScreenScraperCreds,
                            HubSettingRow.ScraperRegion,
                            HubSettingRow.ScrapeMediaOptions
                        )
                    )
                )
                val actionRows = buildList {
                    if (detectedSystems.isNotEmpty()) {
                        add(HubSettingRow.ScrapeMissing)
                        add(HubSettingRow.ScrapeAll)
                        add(HubSettingRow.ScrapeAllLibrary)
                    }
                    if (scrapeProgress?.active == true) add(HubSettingRow.CancelScrape)
                    add(HubSettingRow.CleanOrphanedData)
                    add(HubSettingRow.DeleteAllVideos)
                }
                if (actionRows.isNotEmpty()) {
                    add(HubSettingsGroup(titleRes = R.string.pocket_hub_group_scraper_actions, rows = actionRows))
                }
            }
            PocketHubSettingsSection.RETROACHIEVEMENTS -> listOf(
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_ra_account,
                    rows = listOf(
                        HubSettingRow.RaCreds,
                        HubSettingRow.RaGetKey
                    )
                ),
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_ra_prefs,
                    rows = buildList {
                        add(HubSettingRow.RaHardcore)
                        if (raScanProgress?.active == true) {
                            add(HubSettingRow.RaCancelScan)
                        } else {
                            add(HubSettingRow.RaScanLibrary)
                        }
                    }
                )
            )
        }
    }

    val rows: List<HubSettingRow> = remember(groups) { groups.flatMap { it.rows } }

    val safeFocus = if (rows.isEmpty()) 0 else focusedRowIndex.coerceIn(0, rows.lastIndex)
    if (safeFocus != focusedRowIndex) {
        focusedRowIndex = safeFocus
        secondaryActionSelected = false
    }

    LaunchedEffect(activeSectionIndex) {
        focusedRowIndex = 0
        secondaryActionSelected = false
        contentScrollState.scrollTo(0)
        drawerListState.animateScrollToItem((activeSectionIndex - 1).coerceAtLeast(0))
        sectionStripState.animateScrollToItem((activeSectionIndex - 1).coerceAtLeast(0))
    }

    val romsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            LauncherSettings.setGameHubRomsTreeUri(context, uri.toString())
            scope.launch { GameLibraryRepository.rescan(context) }
        }
    }
    val dataPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubDataTreeUri(context, uri.toString())
            scope.launch { GameLibraryRepository.rescan(context) }
        }
    }
    val esDePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            LauncherSettings.setGameHubMediaTreeUri(context, uri.toString())
            scope.launch { GameLibraryRepository.rescan(context) }
        }
    }

    val regions = listOf("eu", "us", "jp", "wor")
    val scraperProviders = listOf("AUTO", "TGDB", "SCREENSCRAPER")
    val densities = listOf("COMPACT", "COMFORTABLE", "LARGE")
    val cornerStyles = listOf("SOFT", "ROUNDED", "EXPRESSIVE")
    val coverFits = listOf("CROP", "FIT")
    val bgSources = listOf("SOLID", "AMOLED", "THEME", "GAME_ART", "LAUNCHER")
    fun currentBgSource(): String = when {
        prefs.gameHubUseLauncherWallpaper -> "LAUNCHER"
        prefs.gameHubUseGameArtBackdrop -> "GAME_ART"
        prefs.gameHubThemeUseBackgrounds && !prefs.gameHubEsDeThemeName.isNullOrBlank() -> "THEME"
        prefs.gameHubAmoledSurface -> "AMOLED"
        else -> "SOLID"
    }
    fun applyBgSource(source: String) {
        when (source) {
            "AMOLED" -> {
                LauncherSettings.setGameHubAmoledSurface(context, true)
                LauncherSettings.setGameHubThemeUseBackgrounds(context, false)
                LauncherSettings.setGameHubUseLauncherWallpaper(context, false)
                LauncherSettings.setGameHubUseGameArtBackdrop(context, false)
                LauncherSettings.setGameHubBackgroundStyle(context, "TONAL")
            }
            "THEME" -> {
                LauncherSettings.setGameHubAmoledSurface(context, false)
                LauncherSettings.setGameHubThemeUseBackgrounds(context, true)
                LauncherSettings.setGameHubUseLauncherWallpaper(context, false)
                LauncherSettings.setGameHubUseGameArtBackdrop(context, false)
                LauncherSettings.setGameHubBackgroundStyle(context, "THEME_BG")
            }
            "GAME_ART" -> {
                LauncherSettings.setGameHubAmoledSurface(context, false)
                LauncherSettings.setGameHubThemeUseBackgrounds(context, false)
                LauncherSettings.setGameHubUseLauncherWallpaper(context, false)
                LauncherSettings.setGameHubUseGameArtBackdrop(context, true)
                LauncherSettings.setGameHubBackgroundStyle(context, "TONAL")
            }
            "LAUNCHER" -> {
                LauncherSettings.setGameHubAmoledSurface(context, false)
                LauncherSettings.setGameHubThemeUseBackgrounds(context, false)
                LauncherSettings.setGameHubUseLauncherWallpaper(context, true)
                LauncherSettings.setGameHubUseGameArtBackdrop(context, false)
                LauncherSettings.setGameHubBackgroundStyle(context, "TONAL")
            }
            else -> {
                LauncherSettings.setGameHubAmoledSurface(context, false)
                LauncherSettings.setGameHubThemeUseBackgrounds(context, false)
                LauncherSettings.setGameHubUseLauncherWallpaper(context, false)
                LauncherSettings.setGameHubUseGameArtBackdrop(context, false)
                LauncherSettings.setGameHubBackgroundStyle(context, "TONAL")
            }
        }
    }
    val blurSteps = listOf(0, 8, 16, 24)
    val dimSteps = listOf(0.20f, 0.40f, 0.55f, 0.70f, 0.85f)
    val slideshowSteps = listOf(3, 5, 8, 12)
    val themeColorOrder = remember {
        listOf(-1) + com.pocketlauncher.ui.theme.themeColorDisplayOrder.filter {
            it in com.pocketlauncher.ui.theme.themeColorChoices.indices
        }
    }

    fun cycleThemeColor(delta: Int) {
        val idx = themeColorOrder.indexOf(prefs.gameHubThemeColor).let { if (it >= 0) it else 0 }
        val next = (idx + delta + themeColorOrder.size) % themeColorOrder.size
        LauncherSettings.setGameHubThemeColor(context, themeColorOrder[next])
    }

    fun adjustBlur(deltaDp: Int) {
        LauncherSettings.setGameHubBackdropBlurDp(context, (prefs.gameHubBackdropBlurDp + deltaDp).coerceIn(0, 24))
    }

    fun cycleList(values: List<String>, current: String, delta: Int): String {
        val idx = values.indexOfFirst { it.equals(current, ignoreCase = true) }.coerceAtLeast(0)
        return values[(idx + delta + values.size) % values.size]
    }

    fun adjustDim(delta: Float) {
        LauncherSettings.setGameHubBackdropDim(context, (prefs.gameHubBackdropDim + delta).coerceIn(0f, 0.95f))
    }

    fun adjustCompanionDim(delta: Float) {
        LauncherSettings.setGameHubCompanionDim(context, (prefs.gameHubCompanionDim + delta).coerceIn(0f, 0.95f))
    }

    fun adjustCompanionBlur(deltaDp: Int) {
        LauncherSettings.setGameHubCompanionBlurDp(context, (prefs.gameHubCompanionBlurDp + deltaDp).coerceIn(0, 24))
    }

    fun cycleSlideshowSpeed(delta: Int) {
        val idx = slideshowSteps.indexOf(prefs.gameHubSlideshowIntervalSec).let { if (it >= 0) it else 1 }
        val next = (idx + delta + slideshowSteps.size) % slideshowSteps.size
        LauncherSettings.setGameHubSlideshowIntervalSec(context, slideshowSteps[next])
    }

    fun cycleRegion(delta: Int) {
        LauncherSettings.setGameHubScraperRegion(context, cycleList(regions, prefs.gameHubScraperRegion, delta))
    }

    fun cycleViewMode(delta: Int) {
        val modes = GameHubViewMode.entries
        val cur = GameHubViewMode.fromName(prefs.gameHubSystemViewMode).ordinal
        val next = (cur + delta + modes.size) % modes.size
        LauncherSettings.setGameHubSystemViewMode(context, modes[next].name)
    }

    fun cycleGamesViewMode(delta: Int) {
        val modes = GameHubViewMode.entries
        val cur = GameHubViewMode.fromName(prefs.gameHubGamesViewMode).ordinal
        val next = (cur + delta + modes.size) % modes.size
        LauncherSettings.setGameHubGamesViewMode(context, modes[next].name)
    }

    fun activateRow(row: HubSettingRow, useSecondary: Boolean) {
        when (row) {
            HubSettingRow.ImportEsDeThemeZip -> if (!isImportingTheme) {
                themeZipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
            }
            HubSettingRow.EsDeTheme -> showThemePickerDialog = true
            HubSettingRow.BackgroundSource -> showBgSourcePickerDialog = true
            HubSettingRow.ThemeBgVariant -> showBgVariantPickerDialog = true
            HubSettingRow.ThemeColor -> cycleThemeColor(1)
            HubSettingRow.ViewMode -> cycleViewMode(1)
            HubSettingRow.GamesViewMode -> cycleGamesViewMode(1)
            HubSettingRow.Density -> LauncherSettings.setGameHubDensity(context, cycleList(densities, prefs.gameHubDensity, 1))
            HubSettingRow.CornerRadius -> LauncherSettings.setGameHubCornerRadius(context, cycleList(cornerStyles, prefs.gameHubCornerRadius, 1))
            HubSettingRow.CoverFit -> LauncherSettings.setGameHubCoverFit(context, cycleList(coverFits, prefs.gameHubCoverFit, 1))
            HubSettingRow.SystemCardGameArt -> LauncherSettings.setGameHubSystemCardGameArt(context, !prefs.gameHubSystemCardGameArt)
            HubSettingRow.ShowPhysicalArt -> LauncherSettings.setGameHubShowPhysicalArt(context, !prefs.gameHubShowPhysicalArt)
            HubSettingRow.ShowMarquee -> LauncherSettings.setGameHubShowMarquee(context, !prefs.gameHubShowMarquee)
            HubSettingRow.ShowSingleScreenHero -> LauncherSettings.setGameHubShowSingleScreenHero(context, !prefs.gameHubShowSingleScreenHero)
            HubSettingRow.VideoSound -> LauncherSettings.setGameHubVideoSoundEnabled(context, !prefs.gameHubVideoSoundEnabled)
            HubSettingRow.DisplayMode -> LauncherSettings.setGameHubDisplayMode(context, cycleList(listOf("BOTTOM", "BOTH", "TOP"), prefs.gameHubDisplayMode, 1))
            HubSettingRow.PreferredHostScreen -> {
                val next = if (prefs.gameHubPreferredHostScreen == "secondary") "primary" else "secondary"
                LauncherSettings.setGameHubPreferredHostScreen(context, next)
            }
            HubSettingRow.AutoDimBottomOnLaunch -> LauncherSettings.setGameHubAutoDimBottomOnLaunch(context, !prefs.gameHubAutoDimBottomOnLaunch)
            HubSettingRow.AutoSyncCompanion -> LauncherSettings.setGameHubAutoSyncCompanion(context, !prefs.gameHubAutoSyncCompanion)
            HubSettingRow.ShowSystemBadges -> LauncherSettings.setGameHubShowSystemBadges(context, !prefs.gameHubShowSystemBadges)
            HubSettingRow.ShowSystemNames -> LauncherSettings.setGameHubShowSystemNames(context, !prefs.gameHubShowSystemNames)
            HubSettingRow.ShowPlaytimeInList -> LauncherSettings.setGameHubShowPlaytimeInList(context, !prefs.gameHubShowPlaytimeInList)
            HubSettingRow.BackdropBlur -> adjustBlur(2)
            HubSettingRow.BackdropDim -> adjustDim(0.05f)
            HubSettingRow.CompanionDim -> adjustCompanionDim(0.05f)
            HubSettingRow.CompanionBlur -> adjustCompanionBlur(2)
            HubSettingRow.FavoritesFirst -> LauncherSettings.setGameHubFavoritesFirst(context, !prefs.gameHubFavoritesFirst)
            HubSettingRow.Slideshow -> LauncherSettings.setGameHubSlideshowEnabled(context, !prefs.gameHubSlideshowEnabled)
            HubSettingRow.SlideshowSpeed -> cycleSlideshowSpeed(1)
            HubSettingRow.ShowAndroid -> LauncherSettings.setGameHubShowAndroidGames(context, !prefs.gameHubShowAndroidGames)
            HubSettingRow.ShowEmpty -> LauncherSettings.setGameHubShowEmptySystems(context, !prefs.gameHubShowEmptySystems)
            HubSettingRow.LaunchTour -> onLaunchTour()
            HubSettingRow.RomsFolder -> {
                if (useSecondary && prefs.gameHubRomsTreeUri != null) {
                    LauncherSettings.setGameHubRomsTreeUri(context, null)
                    scope.launch { GameLibraryRepository.rescan(context) }
                } else romsPicker.launch(null)
            }
            HubSettingRow.DataFolder -> {
                if (useSecondary && prefs.gameHubDataTreeUri != null) {
                    LauncherSettings.setGameHubDataTreeUri(context, null)
                    scope.launch { GameLibraryRepository.rescan(context) }
                } else dataPicker.launch(null)
            }
            HubSettingRow.EsDeFolder -> {
                if (useSecondary && prefs.gameHubMediaTreeUri != null) {
                    LauncherSettings.setGameHubMediaTreeUri(context, null)
                    scope.launch { GameLibraryRepository.rescan(context) }
                } else esDePicker.launch(null)
            }
            HubSettingRow.ScanNow -> if (!libraryState.isScanning) scope.launch { GameLibraryRepository.rescan(context) }
            HubSettingRow.UnhideAll -> showHiddenGamesDialog = true
            HubSettingRow.UnhideAllSystems -> showHiddenSystemsDialog = true
            HubSettingRow.CreateCollection -> newCollectionDialog = true
            is HubSettingRow.CustomCol -> {
                if (useSecondary) GameLibraryRepository.deleteCollection(context, row.col.id)
                else renameCollectionTarget = row.col
            }
            is HubSettingRow.SystemEmu -> emuPickerSystem = row.system
            HubSettingRow.ScraperProvider -> LauncherSettings.setGameHubScraperProvider(context, cycleList(scraperProviders, prefs.gameHubScraperProvider, 1))
            HubSettingRow.TgdbApiKey -> showTgdbKeyDialog = true
            HubSettingRow.ScreenScraperCreds -> showSsCredsDialog = true
            HubSettingRow.ScraperRegion -> cycleRegion(1)
            HubSettingRow.ScrapeMediaOptions -> showScrapeMediaDialog = true
            HubSettingRow.ScrapeMissing -> if (scrapeProgress?.active != true) scrapePickerOnlyMissing = true
            HubSettingRow.ScrapeAll -> if (scrapeProgress?.active != true) scrapePickerOnlyMissing = false
            HubSettingRow.ScrapeAllLibrary -> if (scrapeProgress?.active != true && detectedSystems.isNotEmpty()) {
                val allIds = detectedSystems.map { it.id }
                GameScraper.launchSystemsScrape(
                    context = context,
                    systemIds = allIds,
                    onlyMissing = false,
                    label = context.getString(R.string.game_hub_collection_all)
                )
            }
            HubSettingRow.CancelScrape -> GameScraper.cancelActiveScrape()
            HubSettingRow.CleanOrphanedData -> if (!isCleaningOrphans && maintenanceProgress?.active != true && scrapeProgress?.active != true) {
                scope.launch {
                    isCleaningOrphans = true
                    val cleaned = GameLibraryRepository.cleanOrphanedData(context)
                    isCleaningOrphans = false
                    val msg = if (cleaned > 0) {
                        context.getString(R.string.pocket_hub_clean_orphans_done, cleaned)
                    } else {
                        context.getString(R.string.pocket_hub_clean_orphans_none)
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
            HubSettingRow.DeleteAllVideos -> showDeleteVideosDialog = true
            HubSettingRow.RaCreds -> showRaCredsDialog = true
            HubSettingRow.RaGetKey -> {
                GameLibraryRepository.markAwaitingExternalReturn()
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(RetroAchievementsService.CONTROL_PANEL_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            HubSettingRow.RaHardcore -> LauncherSettings.setGameHubRaPreferHardcore(context, !prefs.gameHubRaPreferHardcore)
            HubSettingRow.RaScanLibrary -> {
                if (prefs.gameHubRaUsername.isNullOrBlank() || prefs.gameHubRaApiKey.isNullOrBlank()) {
                    showRaCredsDialog = true
                } else if (raScanProgress?.active != true) {
                    RetroAchievementsService.launchLibraryScan(context)
                }
            }
            HubSettingRow.RaCancelScan -> RetroAchievementsService.cancelLibraryScan()
        }
    }

    val latestHandler by rememberUpdatedState<(GamepadAction) -> Boolean> { action ->
        if (anyDialogOpen) return@rememberUpdatedState false
        when (action) {
            GamepadAction.BACK -> {
                onBack()
                true
            }
            GamepadAction.PREV_PAGE -> {
                activeSectionIndex = GameHubNavigation.nextTabIndex(activeSectionIndex, sections.size, -1)
                true
            }
            GamepadAction.NEXT_PAGE -> {
                activeSectionIndex = GameHubNavigation.nextTabIndex(activeSectionIndex, sections.size, 1)
                true
            }
            GamepadAction.FIRST_PAGE -> {
                if (focusInDrawer) activeSectionIndex = 0
                else if (rows.isNotEmpty()) {
                    focusedRowIndex = 0
                    secondaryActionSelected = false
                    scope.launch { if (prefs.animationsEnabled) contentScrollState.animateScrollTo(0) else contentScrollState.scrollTo(0) }
                }
                true
            }
            GamepadAction.LAST_PAGE -> {
                if (focusInDrawer) activeSectionIndex = sections.lastIndex.coerceAtLeast(0)
                else if (rows.isNotEmpty()) {
                    focusedRowIndex = rows.lastIndex
                    secondaryActionSelected = false
                    scope.launch { if (prefs.animationsEnabled) contentScrollState.animateScrollTo(contentScrollState.maxValue) else contentScrollState.scrollTo(contentScrollState.maxValue) }
                }
                true
            }
            GamepadAction.DPAD_UP -> {
                if (focusInDrawer) {
                    activeSectionIndex = GameHubNavigation.nextTabIndex(activeSectionIndex, sections.size, -1)
                } else if (rows.isNotEmpty()) {
                    focusedRowIndex = (focusedRowIndex - 1).coerceAtLeast(0)
                    secondaryActionSelected = false
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (focusInDrawer) {
                    activeSectionIndex = GameHubNavigation.nextTabIndex(activeSectionIndex, sections.size, 1)
                } else if (rows.isNotEmpty()) {
                    focusedRowIndex = (focusedRowIndex + 1).coerceAtMost(rows.lastIndex)
                    secondaryActionSelected = false
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (focusInDrawer) {
                    if (rows.isNotEmpty()) focusInDrawer = false
                } else {
                    when (rows.getOrNull(safeFocus)) {
                        HubSettingRow.ThemeBgVariant -> {
                            val list = activeThemeAssets.backgroundVariants
                            if (list.isNotEmpty()) {
                                val cur = list.indexOfFirst { it.id.equals(prefs.gameHubThemeBgVariant, ignoreCase = true) }.coerceAtLeast(0)
                                LauncherSettings.setGameHubThemeBgVariant(context, list[(cur + 1) % list.size].id)
                            }
                        }
                        HubSettingRow.BackgroundSource -> applyBgSource(cycleList(bgSources, currentBgSource(), 1))
                        HubSettingRow.ThemeColor -> cycleThemeColor(1)
                        HubSettingRow.ViewMode -> cycleViewMode(1)
                        HubSettingRow.GamesViewMode -> cycleGamesViewMode(1)
                        HubSettingRow.Density -> LauncherSettings.setGameHubDensity(context, cycleList(densities, prefs.gameHubDensity, 1))
                        HubSettingRow.CornerRadius -> LauncherSettings.setGameHubCornerRadius(context, cycleList(cornerStyles, prefs.gameHubCornerRadius, 1))
                        HubSettingRow.CoverFit -> LauncherSettings.setGameHubCoverFit(context, cycleList(coverFits, prefs.gameHubCoverFit, 1))
                        HubSettingRow.BackdropBlur -> adjustBlur(2)
                        HubSettingRow.BackdropDim -> adjustDim(0.05f)
                        HubSettingRow.CompanionDim -> adjustCompanionDim(0.05f)
                        HubSettingRow.CompanionBlur -> adjustCompanionBlur(2)
                        HubSettingRow.SlideshowSpeed -> cycleSlideshowSpeed(1)
                        HubSettingRow.ScraperProvider -> LauncherSettings.setGameHubScraperProvider(context, cycleList(scraperProviders, prefs.gameHubScraperProvider, 1))
                        HubSettingRow.ScraperRegion -> cycleRegion(1)
                        HubSettingRow.ShowPhysicalArt -> LauncherSettings.setGameHubShowPhysicalArt(context, !prefs.gameHubShowPhysicalArt)
                        HubSettingRow.SystemCardGameArt -> LauncherSettings.setGameHubSystemCardGameArt(context, !prefs.gameHubSystemCardGameArt)
                        HubSettingRow.ShowMarquee -> LauncherSettings.setGameHubShowMarquee(context, !prefs.gameHubShowMarquee)
                        HubSettingRow.ShowSingleScreenHero -> LauncherSettings.setGameHubShowSingleScreenHero(context, !prefs.gameHubShowSingleScreenHero)
                        HubSettingRow.VideoSound -> LauncherSettings.setGameHubVideoSoundEnabled(context, !prefs.gameHubVideoSoundEnabled)
                        HubSettingRow.DisplayMode -> LauncherSettings.setGameHubDisplayMode(context, cycleList(listOf("BOTTOM", "BOTH", "TOP"), prefs.gameHubDisplayMode, 1))
                        HubSettingRow.PreferredHostScreen -> {
                            val next = if (prefs.gameHubPreferredHostScreen == "secondary") "primary" else "secondary"
                            LauncherSettings.setGameHubPreferredHostScreen(context, next)
                        }
                        HubSettingRow.AutoDimBottomOnLaunch -> LauncherSettings.setGameHubAutoDimBottomOnLaunch(context, !prefs.gameHubAutoDimBottomOnLaunch)
                        HubSettingRow.AutoSyncCompanion -> LauncherSettings.setGameHubAutoSyncCompanion(context, !prefs.gameHubAutoSyncCompanion)
                        HubSettingRow.ShowSystemBadges -> LauncherSettings.setGameHubShowSystemBadges(context, !prefs.gameHubShowSystemBadges)
                        HubSettingRow.ShowSystemNames -> LauncherSettings.setGameHubShowSystemNames(context, !prefs.gameHubShowSystemNames)
                        HubSettingRow.ShowPlaytimeInList -> LauncherSettings.setGameHubShowPlaytimeInList(context, !prefs.gameHubShowPlaytimeInList)
                        HubSettingRow.FavoritesFirst -> LauncherSettings.setGameHubFavoritesFirst(context, !prefs.gameHubFavoritesFirst)
                        HubSettingRow.Slideshow -> LauncherSettings.setGameHubSlideshowEnabled(context, !prefs.gameHubSlideshowEnabled)
                        HubSettingRow.ShowAndroid -> LauncherSettings.setGameHubShowAndroidGames(context, !prefs.gameHubShowAndroidGames)
                        HubSettingRow.ShowEmpty -> LauncherSettings.setGameHubShowEmptySystems(context, !prefs.gameHubShowEmptySystems)
                        HubSettingRow.RaHardcore -> LauncherSettings.setGameHubRaPreferHardcore(context, !prefs.gameHubRaPreferHardcore)
                        HubSettingRow.RomsFolder -> if (prefs.gameHubRomsTreeUri != null) secondaryActionSelected = true
                        HubSettingRow.DataFolder -> if (prefs.gameHubDataTreeUri != null) secondaryActionSelected = true
                        HubSettingRow.EsDeFolder -> if (prefs.gameHubMediaTreeUri != null) secondaryActionSelected = true
                        is HubSettingRow.CustomCol -> secondaryActionSelected = true
                        else -> Unit
                    }
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (!focusInDrawer) {
                    when (rows.getOrNull(safeFocus)) {
                        HubSettingRow.ThemeBgVariant -> {
                            val list = activeThemeAssets.backgroundVariants
                            if (list.isNotEmpty()) {
                                val cur = list.indexOfFirst { it.id.equals(prefs.gameHubThemeBgVariant, ignoreCase = true) }.coerceAtLeast(0)
                                LauncherSettings.setGameHubThemeBgVariant(context, list[(cur - 1 + list.size) % list.size].id)
                            }
                        }
                        HubSettingRow.BackgroundSource -> applyBgSource(cycleList(bgSources, currentBgSource(), -1))
                        HubSettingRow.ThemeColor -> cycleThemeColor(-1)
                        HubSettingRow.ViewMode -> cycleViewMode(-1)
                        HubSettingRow.GamesViewMode -> cycleGamesViewMode(-1)
                        HubSettingRow.Density -> LauncherSettings.setGameHubDensity(context, cycleList(densities, prefs.gameHubDensity, -1))
                        HubSettingRow.CornerRadius -> LauncherSettings.setGameHubCornerRadius(context, cycleList(cornerStyles, prefs.gameHubCornerRadius, -1))
                        HubSettingRow.CoverFit -> LauncherSettings.setGameHubCoverFit(context, cycleList(coverFits, prefs.gameHubCoverFit, -1))
                        HubSettingRow.BackdropBlur -> adjustBlur(-2)
                        HubSettingRow.BackdropDim -> adjustDim(-0.05f)
                        HubSettingRow.CompanionDim -> adjustCompanionDim(-0.05f)
                        HubSettingRow.CompanionBlur -> adjustCompanionBlur(-2)
                        HubSettingRow.SlideshowSpeed -> cycleSlideshowSpeed(-1)
                        HubSettingRow.ScraperProvider -> LauncherSettings.setGameHubScraperProvider(context, cycleList(scraperProviders, prefs.gameHubScraperProvider, -1))
                        HubSettingRow.DisplayMode -> LauncherSettings.setGameHubDisplayMode(context, cycleList(listOf("BOTTOM", "BOTH", "TOP"), prefs.gameHubDisplayMode, -1))
                        HubSettingRow.ScraperRegion -> cycleRegion(-1)
                        HubSettingRow.RomsFolder,
                        HubSettingRow.DataFolder,
                        HubSettingRow.EsDeFolder,
                        is HubSettingRow.CustomCol -> {
                            if (secondaryActionSelected) secondaryActionSelected = false
                            else focusInDrawer = true
                        }
                        else -> focusInDrawer = true
                    }
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (focusInDrawer) {
                    if (rows.isNotEmpty()) focusInDrawer = false
                } else {
                    rows.getOrNull(safeFocus)?.let { activateRow(it, secondaryActionSelected) }
                }
                true
            }
            else -> false
        }
    }

    DisposableEffect(Unit) {
        onRegisterActionHandler { action -> latestHandler(action) }
        onDispose { onRegisterActionHandler(null) }
    }

    BackHandler(enabled = true) { onBack() }

    var isPulling by remember { mutableStateOf(false) }
    var rawPullPx by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val settledPullPx by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPulling) rawPullPx else 0f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "hubSettingsPull"
    )
    val effectivePullPx = if (isPulling) rawPullPx else settledPullPx
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 120.dp.toPx() } }
    val maxBlurFadePx = remember(density) { with(density) { 260.dp.toPx() } }
    LaunchedEffect(effectivePullPx, maxBlurFadePx) {
        onPullFractionChange((effectivePullPx / maxBlurFadePx).coerceIn(0f, 1f))
    }
    DisposableEffect(Unit) {
        onDispose { onPullFractionChange(0f) }
    }
    val sheetShape = com.pocketlauncher.ui.components.drawerShape
    val sheetTint = com.pocketlauncher.ui.components.drawerSurfaceColor(
        if (prefs.gameHubAmoledSurface) 0.04f else 0.12f
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBack
            )
            .padding(top = 6.dp)
    ) {
        Surface(
            shape = sheetShape,
            color = sheetTint,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = effectivePullPx.coerceAtLeast(0f) }
                .border(1.dp, colors.onSurface.copy(alpha = 0.08f), sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(modifier = Modifier.fillMaxSize().then(com.pocketlauncher.ui.components.etchedGlass())) {
                // Drag handle pill + top bar (pull down anywhere here dismisses)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    isPulling = true
                                    rawPullPx = 0f
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    rawPullPx = (rawPullPx + dragAmount).coerceAtLeast(0f)
                                },
                                onDragEnd = {
                                    if (rawPullPx > dismissThresholdPx) {
                                        onBack()
                                    } else {
                                        isPulling = false
                                        rawPullPx = 0f
                                    }
                                },
                                onDragCancel = {
                                    isPulling = false
                                    rawPullPx = 0f
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(colors.onSurface.copy(alpha = 0.42f))
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.game_hub_settings_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(activeSection.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                        }
                    }
                }

            val togglePref: (HubSettingRow, Boolean) -> Unit = { row, value ->
                when (row) {
                    HubSettingRow.SystemCardGameArt -> LauncherSettings.setGameHubSystemCardGameArt(context, value)
                    HubSettingRow.ShowPhysicalArt -> LauncherSettings.setGameHubShowPhysicalArt(context, value)
                    HubSettingRow.ShowMarquee -> LauncherSettings.setGameHubShowMarquee(context, value)
                    HubSettingRow.ShowSingleScreenHero -> LauncherSettings.setGameHubShowSingleScreenHero(context, value)
                    HubSettingRow.VideoSound -> LauncherSettings.setGameHubVideoSoundEnabled(context, value)
                    HubSettingRow.AutoDimBottomOnLaunch -> LauncherSettings.setGameHubAutoDimBottomOnLaunch(context, value)
                    HubSettingRow.AutoSyncCompanion -> LauncherSettings.setGameHubAutoSyncCompanion(context, value)
                    HubSettingRow.ShowSystemBadges -> LauncherSettings.setGameHubShowSystemBadges(context, value)
                    HubSettingRow.ShowSystemNames -> LauncherSettings.setGameHubShowSystemNames(context, value)
                    HubSettingRow.ShowPlaytimeInList -> LauncherSettings.setGameHubShowPlaytimeInList(context, value)
                    HubSettingRow.FavoritesFirst -> LauncherSettings.setGameHubFavoritesFirst(context, value)
                    HubSettingRow.Slideshow -> LauncherSettings.setGameHubSlideshowEnabled(context, value)
                    HubSettingRow.ShowAndroid -> LauncherSettings.setGameHubShowAndroidGames(context, value)
                    HubSettingRow.ShowEmpty -> LauncherSettings.setGameHubShowEmptySystems(context, value)
                    HubSettingRow.RaHardcore -> LauncherSettings.setGameHubRaPreferHardcore(context, value)
                    else -> Unit
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth >= 520.dp
                if (wide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 12.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left Drawer rail (SettingsScreen style)
                        val drawerRailShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                        Surface(
                            shape = drawerRailShape,
                            color = colors.surfaceContainerLow,
                            modifier = Modifier
                                .width(204.dp)
                                .fillMaxHeight()
                        ) {
                            LazyColumn(
                                state = drawerListState,
                                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp + gamepadHintBottomInset),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(com.pocketlauncher.ui.components.etchedGlass())
                                    .verticalFade(drawerListState)
                            ) {
                                itemsIndexed(sections) { idx, sec ->
                                    val selected = idx == activeSectionIndex
                                    val drawerFocused = usingGamepad && focusInDrawer && selected
                                    val shape = RoundedCornerShape(16.dp)
                                    Surface(
                                        shape = shape,
                                        color = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                                        border = if (drawerFocused) BorderStroke(2.dp, colors.primary) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .clickable {
                                                activeSectionIndex = idx
                                                focusInDrawer = false
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
                                        ) {
                                            val iconTint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                                            if (sec == PocketHubSettingsSection.BOTTOM_SCREEN) {
                                                DualScreenMiniIcon(tint = iconTint, size = 20.dp)
                                            } else {
                                                Icon(
                                                    imageVector = sec.icon,
                                                    contentDescription = null,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Text(
                                                text = stringResource(sec.labelRes),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) colors.onSecondaryContainer else colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right content pane
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SettingsRowsList(
                                groups = groups,
                                bottomContentPadding = gamepadHintBottomInset,
                                scrollState = contentScrollState,
                                safeFocus = safeFocus,
                                showFocus = usingGamepad && !focusInDrawer,
                                secondaryActionSelected = secondaryActionSelected,
                                prefs = prefs,
                                libraryState = libraryState,
                                hiddenCount = hiddenGameIds.size,
                                scrapeProgress = scrapeProgress,
                                maintenanceProgress = maintenanceProgress,
                                isImportingTheme = isImportingTheme,
                                themeImportProgress = themeImportProgress,
                                defaultDataPath = defaultDataPath,
                                onFocusRow = { idx ->
                                    focusInDrawer = false
                                    focusedRowIndex = idx
                                },
                                onActivate = ::activateRow,
                                onSelectViewMode = { mode -> LauncherSettings.setGameHubSystemViewMode(context, mode.name) },
                                onSelectRegion = { code -> LauncherSettings.setGameHubScraperRegion(context, code) },
                                onTogglePref = togglePref
                            )
                        }
                    }
                } else {
                    // Narrow portrait layout: horizontal section strip + list
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyRow(
                            state = sectionStripState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            itemsIndexed(sections) { idx, sec ->
                                val selected = idx == activeSectionIndex
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
                                    border = if (selected) BorderStroke(1.5.dp, colors.primary) else null,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { activeSectionIndex = idx }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        if (sec == PocketHubSettingsSection.BOTTOM_SCREEN) {
                                            DualScreenMiniIcon(
                                                tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                                size = 16.dp
                                            )
                                        } else {
                                            Icon(sec.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Text(stringResource(sec.labelRes), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
                            SettingsRowsList(
                                groups = groups,
                                bottomContentPadding = gamepadHintBottomInset,
                                scrollState = contentScrollState,
                                safeFocus = safeFocus,
                                showFocus = usingGamepad && !focusInDrawer,
                                secondaryActionSelected = secondaryActionSelected,
                                prefs = prefs,
                                libraryState = libraryState,
                                hiddenCount = hiddenGameIds.size,
                                scrapeProgress = scrapeProgress,
                                maintenanceProgress = maintenanceProgress,
                                isImportingTheme = isImportingTheme,
                                themeImportProgress = themeImportProgress,
                                defaultDataPath = defaultDataPath,
                                onFocusRow = { idx -> focusedRowIndex = idx },
                                onActivate = ::activateRow,
                                onSelectViewMode = { mode -> LauncherSettings.setGameHubSystemViewMode(context, mode.name) },
                                onSelectRegion = { code -> LauncherSettings.setGameHubScraperRegion(context, code) },
                                onTogglePref = togglePref
                            )
                        }
                    }
                }
            }
        }
        }
    }

    GameHubSettingsDialogsHost(
        context = context,
        scope = scope,
        clipboard = clipboard,
        prefs = prefs,
        activeThemeAssets = activeThemeAssets,
        availableThemes = availableThemes,
        importedThemes = importedThemes,
        onDeleteTheme = { themeName ->
            scope.launch {
                com.pocketlauncher.data.games.EsDeThemeLoader.deleteImportedTheme(context, themeName)
                val wasActive = prefs.gameHubEsDeThemeName.equals(themeName, ignoreCase = true)
                if (wasActive) {
                    LauncherSettings.setGameHubEsDeThemeName(context, null)
                }
                com.pocketlauncher.data.games.EsDeThemeLoader.refreshThemes(
                    context,
                    prefs.gameHubMediaTreeUri,
                    if (wasActive) null else prefs.gameHubEsDeThemeName,
                    force = true
                )
            }
        },
        detectedSystems = detectedSystems,
        currentBgSource = ::currentBgSource,
        applyBgSource = ::applyBgSource,
        showBgSourcePickerDialog = showBgSourcePickerDialog,
        onDismissBgSourcePicker = { showBgSourcePickerDialog = false },
        showBgVariantPickerDialog = showBgVariantPickerDialog,
        onDismissBgVariantPicker = { showBgVariantPickerDialog = false },
        showThemePickerDialog = showThemePickerDialog,
        onDismissThemePicker = { showThemePickerDialog = false },
        emuPickerSystem = emuPickerSystem,
        onDismissEmuPicker = { emuPickerSystem = null },
        scrapePickerOnlyMissing = scrapePickerOnlyMissing,
        onDismissScrapePicker = { scrapePickerOnlyMissing = null },
        showTgdbKeyDialog = showTgdbKeyDialog,
        onDismissTgdbKeyDialog = { showTgdbKeyDialog = false },
        showSsCredsDialog = showSsCredsDialog,
        onDismissSsCredsDialog = { showSsCredsDialog = false },
        showRaCredsDialog = showRaCredsDialog,
        onDismissRaCredsDialog = { showRaCredsDialog = false },
        newCollectionDialog = newCollectionDialog,
        onDismissNewCollectionDialog = { newCollectionDialog = false },
        renameCollectionTarget = renameCollectionTarget,
        onDismissRenameCollection = { renameCollectionTarget = null },
        showScrapeMediaDialog = showScrapeMediaDialog,
        onDismissScrapeMediaDialog = { showScrapeMediaDialog = false },
        showDeleteVideosDialog = showDeleteVideosDialog,
        onDismissDeleteVideosDialog = { showDeleteVideosDialog = false },
        showHiddenGamesDialog = showHiddenGamesDialog,
        onDismissHiddenGamesDialog = { showHiddenGamesDialog = false },
        showHiddenSystemsDialog = showHiddenSystemsDialog,
        onDismissHiddenSystemsDialog = { showHiddenSystemsDialog = false }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun SettingsRowsList(
    groups: List<HubSettingsGroup>,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    scrollState: ScrollState,
    safeFocus: Int,
    showFocus: Boolean,
    secondaryActionSelected: Boolean,
    prefs: LauncherPrefs,
    libraryState: com.pocketlauncher.data.games.GameLibraryState,
    hiddenCount: Int,
    scrapeProgress: com.pocketlauncher.data.games.ScrapeProgress?,
    maintenanceProgress: GameLibraryRepository.HubMaintenanceProgress? = null,
    isImportingTheme: Boolean = false,
    themeImportProgress: com.pocketlauncher.data.games.ThemeImportProgress? = null,
    defaultDataPath: String,
    onFocusRow: (Int) -> Unit,
    onActivate: (HubSettingRow, Boolean) -> Unit,
    onSelectViewMode: (GameHubViewMode) -> Unit,
    onSelectRegion: (String) -> Unit,
    onTogglePref: (HubSettingRow, Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val regions = listOf("eu", "us", "jp", "wor")
    val scraperProviders = listOf("AUTO", "TGDB", "SCREENSCRAPER")
    val totalRows = remember(groups) { groups.sumOf { it.rows.size } }

    if (totalRows == 0) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.game_hub_empty_library_body), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        return
    }

    val groupStartOffsets = remember(groups) {
        var acc = 0
        groups.map { g ->
            val start = acc
            acc += g.rows.size
            start
        }
    }

    val marginPx = with(LocalDensity.current) { 36.dp.toPx() }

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
            val groupCardShape = RoundedCornerShape(26.dp)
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
                            if (com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current) {
                                it.animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
                            } else it
                        }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(group.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    group.rows.forEachIndexed { localIdx, row ->
                        if (localIdx > 0) {
                            HorizontalDivider(
                                color = colors.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        val idx = baseOffset + localIdx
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
                HubSettingRow.SystemCardGameArt -> HubSwitchCard(stringResource(R.string.pocket_hub_sys_card_game_art), stringResource(R.string.pocket_hub_sys_card_game_art_sub), prefs.gameHubSystemCardGameArt, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.ShowPhysicalArt -> HubSwitchCard(stringResource(R.string.pocket_hub_show_physical_art), stringResource(R.string.pocket_hub_show_physical_art_sub), prefs.gameHubShowPhysicalArt, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.ShowMarquee -> HubSwitchCard(stringResource(R.string.pocket_hub_show_marquee), stringResource(R.string.pocket_hub_show_marquee_sub), prefs.gameHubShowMarquee, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.ShowSingleScreenHero -> HubSwitchCard(stringResource(R.string.pocket_hub_show_hero_section), stringResource(R.string.pocket_hub_show_hero_section_sub), prefs.gameHubShowSingleScreenHero, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.ShowSystemBadges -> HubSwitchCard(stringResource(R.string.pocket_hub_show_sys_badges), stringResource(R.string.pocket_hub_show_sys_badges_sub), prefs.gameHubShowSystemBadges, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.ShowSystemNames -> HubSwitchCard(stringResource(R.string.pocket_hub_show_sys_names), stringResource(R.string.pocket_hub_show_sys_names_sub), prefs.gameHubShowSystemNames, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.ShowPlaytimeInList -> HubSwitchCard(stringResource(R.string.pocket_hub_show_playtime_list), stringResource(R.string.pocket_hub_show_playtime_list_sub), prefs.gameHubShowPlaytimeInList, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.BackdropBlur -> {
                    HubSliderCard(
                        title = stringResource(R.string.pocket_hub_blur_title),
                        valueLabel = "${prefs.gameHubBackdropBlurDp} dp",
                        value = prefs.gameHubBackdropBlurDp.toFloat(),
                        valueRange = 0f..24f,
                        focused = focused,
                        onValueChange = { v ->
                            onFocusRow(idx)
                            LauncherSettings.setGameHubBackdropBlurDp(context, kotlin.math.round(v).toInt())
                        }
                    )
                }
                HubSettingRow.BackdropDim -> {
                    val pct = (prefs.gameHubBackdropDim * 100f).toInt()
                    HubSliderCard(
                        title = stringResource(R.string.pocket_hub_dim_title),
                        valueLabel = "$pct%",
                        value = prefs.gameHubBackdropDim,
                        valueRange = 0f..0.95f,
                        focused = focused,
                        onValueChange = { v ->
                            onFocusRow(idx)
                            LauncherSettings.setGameHubBackdropDim(context, v)
                        }
                    )
                }
                HubSettingRow.CompanionDim -> {
                    val pct = (prefs.gameHubCompanionDim * 100f).toInt()
                    HubSliderCard(
                        title = stringResource(R.string.pocket_hub_companion_dim_title),
                        valueLabel = "$pct%",
                        value = prefs.gameHubCompanionDim,
                        valueRange = 0f..0.95f,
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
                        valueLabel = "${prefs.gameHubCompanionBlurDp} dp",
                        value = prefs.gameHubCompanionBlurDp.toFloat(),
                        valueRange = 0f..24f,
                        focused = focused,
                        onValueChange = { v ->
                            onFocusRow(idx)
                            LauncherSettings.setGameHubCompanionBlurDp(context, kotlin.math.round(v).toInt())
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
                HubSettingRow.ShowEmpty -> HubSwitchCard(stringResource(R.string.game_hub_settings_show_empty_systems), stringResource(R.string.game_hub_settings_show_empty_systems_sub), prefs.gameHubShowEmptySystems, focused) { onFocusRow(idx); onTogglePref(row, it) }
                HubSettingRow.LaunchTour -> HubActionItemCard(Icons.Rounded.AutoAwesome, stringResource(R.string.game_hub_tour_relaunch), stringResource(R.string.game_hub_tour_relaunch_sub), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })

                HubSettingRow.RomsFolder -> HubActionItemCard(Icons.Rounded.FolderOpen, stringResource(R.string.settings_game_hub_roms_folder), prefs.gameHubRomsTreeUri?.let { GameHubStorage.formatDisplayPath("", it) } ?: stringResource(R.string.settings_game_hub_roms_folder_sub), focused, if (prefs.gameHubRomsTreeUri != null) Icons.Rounded.Close else null, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
                HubSettingRow.DataFolder -> HubActionItemCard(Icons.Rounded.FolderOpen, stringResource(R.string.settings_game_hub_data_folder), if (prefs.gameHubDataTreeUri == null) stringResource(R.string.settings_game_hub_data_folder_default, defaultDataPath) else GameHubStorage.formatDisplayPath(defaultDataPath, prefs.gameHubDataTreeUri), focused, if (prefs.gameHubDataTreeUri != null) Icons.Rounded.Restore else null, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
                HubSettingRow.EsDeFolder -> HubActionItemCard(Icons.Rounded.FolderOpen, stringResource(R.string.settings_game_hub_media_folder), prefs.gameHubMediaTreeUri?.let { GameHubStorage.formatDisplayPath("", it) } ?: stringResource(R.string.settings_game_hub_media_folder_sub), focused, if (prefs.gameHubMediaTreeUri != null) Icons.Rounded.Close else null, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })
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
                is HubSettingRow.CustomCol -> HubActionItemCard(Icons.Rounded.Edit, row.col.name, stringResource(R.string.game_hub_system_game_count, row.col.gameIds.size), focused, Icons.Rounded.Delete, secFocused, { onFocusRow(idx); onActivate(row, false) }, { onFocusRow(idx); onActivate(row, true) })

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
                    val providers = listOf("AUTO", "TGDB", "SCREENSCRAPER")
                    val pIdx = providers.indexOfFirst { it.equals(prefs.gameHubScraperProvider, ignoreCase = true) }.coerceAtLeast(0)
                    HubSegmentedCard(
                        title = stringResource(R.string.pocket_hub_scraper_provider_title),
                        options = listOf(
                            stringResource(R.string.pocket_hub_scraper_provider_auto),
                            stringResource(R.string.pocket_hub_scraper_provider_tgdb),
                            stringResource(R.string.pocket_hub_scraper_provider_ss)
                        ),
                        selectedIdx = pIdx,
                        focused = focused
                    ) { i -> onFocusRow(idx); LauncherSettings.setGameHubScraperProvider(context, providers[i]) }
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
                HubSettingRow.ScreenScraperCreds -> HubActionItemCard(Icons.Rounded.Key, stringResource(R.string.settings_game_hub_scraper_section), prefs.gameHubScreenScraperUser?.let { stringResource(R.string.game_hub_account_linked, it) } ?: stringResource(R.string.game_hub_account_not_linked), focused, onPrimaryClick = { onFocusRow(idx); onActivate(row, false) })
                HubSettingRow.ScraperRegion -> {
                    val rIdx = regions.indexOfFirst { it.equals(prefs.gameHubScraperRegion, ignoreCase = true) }.coerceAtLeast(0)
                    HubSegmentedCard(stringResource(R.string.game_hub_scraper_region_label), listOf("EU", "US", "JP", "WOR"), rIdx, focused) { i -> onFocusRow(idx); onSelectRegion(regions[i]) }
                }
                HubSettingRow.ScrapeMediaOptions -> {
                    val enabledLabels = buildList {
                        if (prefs.gameHubScrapeMetadata) add(stringResource(R.string.pocket_hub_scrape_opt_metadata))
                        if (prefs.gameHubScrapeCovers) add(stringResource(R.string.pocket_hub_scrape_opt_covers))
                        if (prefs.gameHubScrapeScreenshots) add(stringResource(R.string.pocket_hub_scrape_opt_screenshots))
                        if (prefs.gameHubScrapeFanart) add(stringResource(R.string.pocket_hub_scrape_opt_fanart))
                        if (prefs.gameHubScrapeMarquees) add(stringResource(R.string.pocket_hub_scrape_opt_marquees))
                        if (prefs.gameHubScrapePhysicalMedia) add(stringResource(R.string.pocket_hub_scrape_opt_physical))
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
