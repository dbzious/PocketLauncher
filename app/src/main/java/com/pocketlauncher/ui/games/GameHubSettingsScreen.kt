package com.pocketlauncher.ui.games

import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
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
import androidx.compose.ui.platform.LocalView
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
import com.pocketlauncher.ui.components.drawerBottomBleed
import com.pocketlauncher.ui.components.drawerOpenBottomBorder
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.settings.nextPercentage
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
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val libraryState by GameLibraryRepository.state.collectAsState()
    val customCollections by GameLibraryRepository.customCollections.collectAsState()
    val smartCollections by GameLibraryRepository.smartCollections.collectAsState()
    val hiddenGameIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val scrapeProgress by GameScraper.progress.collectAsState()
    val failedScrapeIds by GameScraper.lastFailedGameIds.collectAsState()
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
    var showSmartCollectionEditor by remember { mutableStateOf(false) }
    var editingSmartCollection by remember { mutableStateOf<com.pocketlauncher.data.games.SmartGameCollection?>(null) }
    var emuPickerSystem by remember { mutableStateOf<GameSystem?>(null) }
    var showScrapeLibraryDialog by remember { mutableStateOf(false) }
    var showSsCredsDialog by remember { mutableStateOf(false) }
    var showTgdbKeyDialog by remember { mutableStateOf(false) }
    var showSgdbKeyDialog by remember { mutableStateOf(false) }
    var showRaCredsDialog by remember { mutableStateOf(false) }
    var showThemePickerDialog by remember { mutableStateOf(false) }
    var showBgSourcePickerDialog by remember { mutableStateOf(false) }
    var showBgVariantPickerDialog by remember { mutableStateOf(false) }
    var showScrapeMediaDialog by remember { mutableStateOf(false) }
    var pendingVideoPlan by remember { mutableStateOf<GameHubStorage.VideoCleanupPlan?>(null) }
    var isScanningVideos by remember { mutableStateOf(false) }
    var pendingFolderReset by remember { mutableStateOf<HubFolderResetTarget?>(null) }
    var showHiddenItemsDialog by remember { mutableStateOf(false) }
    var isCleaningOrphans by remember { mutableStateOf(false) }
    var pendingOrphanPlan by remember { mutableStateOf<GameHubStorage.OrphanCleanupPlan?>(null) }

    val anyDialogOpen = newCollectionDialog || renameCollectionTarget != null ||
        emuPickerSystem != null || showScrapeLibraryDialog ||
        showSsCredsDialog || showTgdbKeyDialog || showSgdbKeyDialog || showRaCredsDialog ||
        showThemePickerDialog || showBgSourcePickerDialog || showBgVariantPickerDialog ||
        showScrapeMediaDialog || pendingVideoPlan != null || pendingOrphanPlan != null ||
        pendingFolderReset != null || showHiddenItemsDialog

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
    val scrapeableSystems = remember(libraryState.games, prefs.gameHubShowAndroidGames) {
        libraryState.games.map { it.systemId }
            .distinct()
            .mapNotNull { GameSystem.fromId(it) }
            .filter { it != GameSystem.ANDROID || prefs.gameHubShowAndroidGames }
            .sortedWith(GameSystem.FAMILY_ALPHA_COMPARATOR)
    }

    val groups: List<HubSettingsGroup> = remember(
        activeSection,
        isDualScreenActive,
        prefs.gameHubDisplayMode,
        prefs.gameHubShowSingleScreenHero,
        prefs.gameHubEsDeThemeName,
        prefs.gameHubThemeUseBackgrounds,
        prefs.gameHubSlideshowEnabled,
        activeThemeAssets.backgroundVariants.size,
        hiddenGameIds.size,
        prefs.gameHubHiddenSystems.size,
        customCollections,
        smartCollections,
        detectedSystems,
        scrapeableSystems,
        scrapeProgress?.active,
        failedScrapeIds.size,
        raScanProgress?.active
    ) {
        buildPocketHubSettingsGroups(
            activeSection = activeSection,
            prefs = prefs,
            isDualScreenActive = isDualScreenActive,
            activeThemeAssets = activeThemeAssets,
            hiddenGamesCount = hiddenGameIds.size,
            customCollections = customCollections,
            smartCollections = smartCollections,
            detectedSystems = detectedSystems,
            scrapeableSystems = scrapeableSystems,
            scrapeActive = scrapeProgress?.active == true,
            failedScrapeCount = failedScrapeIds.size,
            raScanActive = raScanProgress?.active == true
        )
    }

    val collapsibleGroups = groups.size > 1
    var expandedGroups by remember(activeSection) {
        mutableStateOf<Set<Int>>(
            if (activeSection == PocketHubSettingsSection.APPEARANCE) emptySet()
            else groups.mapTo(mutableSetOf()) { it.titleRes }
        )
    }
    fun toggleGroup(titleRes: Int) {
        expandedGroups = if (titleRes in expandedGroups) expandedGroups - titleRes else expandedGroups + titleRes
    }
    val rows: List<HubSettingRow> = remember(groups, collapsibleGroups, expandedGroups) {
        buildList {
            groups.forEach { group ->
                if (collapsibleGroups) add(HubSettingRow.GroupHeader(group.titleRes))
                if (!collapsibleGroups || group.titleRes in expandedGroups) {
                    addAll(group.rows)
                }
            }
        }
    }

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

    val folderPickers = rememberPocketHubFolderPickers(
        context = context,
        prefs = prefs,
        triggerRescan = true,
        clearArtCacheOnFolderChange = true
    )

    val regions = listOf("eu", "us", "jp", "wor")
    val scraperProviders = if (!prefs.gameHubSteamGridDbApiKey.isNullOrBlank()) {
        listOf("AUTO", "TGDB", "SCREENSCRAPER", "STEAMGRIDDB")
    } else {
        listOf("AUTO", "TGDB", "SCREENSCRAPER")
    }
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

    fun stepSliderPref(current: Float, increase: Boolean, setter: (Float) -> Unit) {
        val next = nextPercentage(current, increase)
        if (next != current) {
            setter(next)
            if (prefs.hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun adjustBlur(increase: Boolean) =
        stepSliderPref(prefs.gameHubBackdropBlur, increase) { LauncherSettings.setGameHubBackdropBlur(context, it) }

    fun cycleList(values: List<String>, current: String, delta: Int): String {
        val idx = values.indexOfFirst { it.equals(current, ignoreCase = true) }.coerceAtLeast(0)
        return values[(idx + delta + values.size) % values.size]
    }

    fun adjustDim(increase: Boolean) =
        stepSliderPref(prefs.gameHubBackdropDim, increase) { LauncherSettings.setGameHubBackdropDim(context, it) }

    fun adjustSystemCardBlur(increase: Boolean) =
        stepSliderPref(prefs.gameHubSystemCardBlur, increase) { LauncherSettings.setGameHubSystemCardBlur(context, it) }

    fun adjustSystemCardDim(increase: Boolean) =
        stepSliderPref(prefs.gameHubSystemCardDim, increase) { LauncherSettings.setGameHubSystemCardDim(context, it) }

    fun adjustHeroDim(increase: Boolean) =
        stepSliderPref(prefs.gameHubHeroDim, increase) { LauncherSettings.setGameHubHeroDim(context, it) }

    fun adjustHeroBlur(increase: Boolean) =
        stepSliderPref(prefs.gameHubHeroBlur, increase) { LauncherSettings.setGameHubHeroBlur(context, it) }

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
            HubSettingRow.GamesDensity -> if (!prefs.gameHubGamesViewMode.equals("LIST", ignoreCase = true)) {
                LauncherSettings.setGameHubGamesDensity(context, cycleList(densities, prefs.gameHubGamesDensity, 1))
            }
            HubSettingRow.CornerRadius -> LauncherSettings.setGameHubCornerRadius(context, cycleList(cornerStyles, prefs.gameHubCornerRadius, 1))
            is HubSettingRow.GroupHeader -> toggleGroup(row.titleRes)
            HubSettingRow.CoverFit -> LauncherSettings.setGameHubCoverFit(context, cycleList(coverFits, prefs.gameHubCoverFit, 1))
            HubSettingRow.ArtStyle -> LauncherSettings.setGameHubArtStyle(context, cycleList(listOf("AUTO", "COVERS", "3DBOXES", "MIXIMAGES"), prefs.gameHubArtStyle, 1))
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
            HubSettingRow.UsageStatsPlaytime -> {
                runCatching {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            HubSettingRow.BackdropBlur -> adjustBlur(true)
            HubSettingRow.BackdropDim -> adjustDim(true)
            HubSettingRow.SystemCardBlur -> adjustSystemCardBlur(true)
            HubSettingRow.SystemCardDim -> adjustSystemCardDim(true)
            HubSettingRow.HeroDim -> adjustHeroDim(true)
            HubSettingRow.HeroBlur -> adjustHeroBlur(true)
            HubSettingRow.FavoritesFirst -> LauncherSettings.setGameHubFavoritesFirst(context, !prefs.gameHubFavoritesFirst)
            HubSettingRow.PreferMetadataTitles -> LauncherSettings.setGameHubPreferMetadataTitles(context, !prefs.gameHubPreferMetadataTitles)
            HubSettingRow.Slideshow -> LauncherSettings.setGameHubSlideshowEnabled(context, !prefs.gameHubSlideshowEnabled)
            HubSettingRow.SlideshowSpeed -> cycleSlideshowSpeed(1)
            HubSettingRow.ShowAndroid -> LauncherSettings.setGameHubShowAndroidGames(context, !prefs.gameHubShowAndroidGames)
            HubSettingRow.ShowEmpty -> LauncherSettings.setGameHubShowEmptySystems(context, !prefs.gameHubShowEmptySystems)
            HubSettingRow.ShowAllGames -> LauncherSettings.setGameHubShowAllGames(context, !prefs.gameHubShowAllGames)
            HubSettingRow.ShowFavorites -> LauncherSettings.setGameHubShowFavorites(context, !prefs.gameHubShowFavorites)
            HubSettingRow.ShowRecents -> LauncherSettings.setGameHubShowRecents(context, !prefs.gameHubShowRecents)
            HubSettingRow.ShowActivityLog -> LauncherSettings.setGameHubShowActivityLog(context, !prefs.gameHubShowActivityLog)
            HubSettingRow.ShowSurpriseMe -> LauncherSettings.setGameHubShowSurpriseMe(context, !prefs.gameHubShowSurpriseMe)
            HubSettingRow.LaunchTour -> onLaunchTour()
            HubSettingRow.RomsFolder -> {
                if (useSecondary && prefs.gameHubRomsTreeUri != null) {
                    pendingFolderReset = HubFolderResetTarget.ROMS
                } else folderPickers.launchRoms()
            }
            HubSettingRow.DataFolder -> {
                if (useSecondary && prefs.gameHubDataTreeUri != null) {
                    pendingFolderReset = HubFolderResetTarget.DATA
                } else folderPickers.launchData()
            }
            HubSettingRow.EsDeFolder -> {
                if (useSecondary && prefs.gameHubMediaTreeUri != null) {
                    pendingFolderReset = HubFolderResetTarget.ESDE
                } else folderPickers.launchMedia()
            }
            HubSettingRow.ScanNow -> if (!libraryState.isScanning) GameLibraryRepository.launchRescan(context)
            HubSettingRow.HiddenItems -> showHiddenItemsDialog = true
            HubSettingRow.CreateCollection -> newCollectionDialog = true
            HubSettingRow.CreateSmartCollection -> {
                editingSmartCollection = null
                showSmartCollectionEditor = true
            }
            is HubSettingRow.CustomCol -> {
                if (useSecondary) GameLibraryRepository.deleteCollection(context, row.col.id)
                else renameCollectionTarget = row.col
            }
            is HubSettingRow.SmartCol -> {
                if (useSecondary) GameLibraryRepository.deleteSmartCollection(context, row.col.id)
                else {
                    editingSmartCollection = row.col
                    showSmartCollectionEditor = true
                }
            }
            is HubSettingRow.SystemEmu -> emuPickerSystem = row.system
            HubSettingRow.ScraperProvider -> LauncherSettings.setGameHubScraperProvider(context, cycleList(scraperProviders, prefs.gameHubScraperProvider, 1))
            HubSettingRow.TgdbApiKey -> showTgdbKeyDialog = true
            HubSettingRow.SteamGridDbApiKey -> showSgdbKeyDialog = true
            HubSettingRow.ScreenScraperCreds -> showSsCredsDialog = true
            HubSettingRow.ScraperRegion -> cycleRegion(1)
            HubSettingRow.ScrapeMediaOptions -> showScrapeMediaDialog = true
            HubSettingRow.ScrapeLibrary -> if (scrapeProgress?.active != true && scrapeableSystems.isNotEmpty()) {
                showScrapeLibraryDialog = true
            }
            HubSettingRow.ScrapeRetryFailed -> if (scrapeProgress?.active != true) GameScraper.launchRetryFailedScrape(context)
            HubSettingRow.CancelScrape -> GameScraper.cancelActiveScrape()
            HubSettingRow.CleanOrphanedData -> if (!isCleaningOrphans && maintenanceProgress?.active != true && scrapeProgress?.active != true) {
                scope.launch {
                    isCleaningOrphans = true
                    val plan = GameLibraryRepository.scanOrphanedData(context)
                    isCleaningOrphans = false
                    if (plan.isEmpty) {
                        Toast.makeText(context, context.getString(R.string.pocket_hub_clean_orphans_none), Toast.LENGTH_SHORT).show()
                    } else {
                        pendingOrphanPlan = plan
                    }
                }
            }
            HubSettingRow.DeleteAllVideos -> if (!isScanningVideos && maintenanceProgress?.active != true && scrapeProgress?.active != true) {
                scope.launch {
                    isScanningVideos = true
                    val plan = GameLibraryRepository.scanDownloadedVideos(context)
                    isScanningVideos = false
                    if (plan.isEmpty) {
                        Toast.makeText(context, context.getString(R.string.pocket_hub_delete_videos_none), Toast.LENGTH_SHORT).show()
                    } else {
                        pendingVideoPlan = plan
                    }
                }
            }
            HubSettingRow.RaCreds -> showRaCredsDialog = true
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
                        HubSettingRow.GamesDensity -> if (!prefs.gameHubGamesViewMode.equals("LIST", ignoreCase = true)) {
                            LauncherSettings.setGameHubGamesDensity(context, cycleList(densities, prefs.gameHubGamesDensity, 1))
                        }
                        HubSettingRow.CornerRadius -> LauncherSettings.setGameHubCornerRadius(context, cycleList(cornerStyles, prefs.gameHubCornerRadius, 1))
                        HubSettingRow.CoverFit -> LauncherSettings.setGameHubCoverFit(context, cycleList(coverFits, prefs.gameHubCoverFit, 1))
                        HubSettingRow.ArtStyle -> LauncherSettings.setGameHubArtStyle(context, cycleList(listOf("AUTO", "COVERS", "3DBOXES", "MIXIMAGES"), prefs.gameHubArtStyle, 1))
                        HubSettingRow.BackdropBlur -> adjustBlur(true)
                        HubSettingRow.BackdropDim -> adjustDim(true)
                        HubSettingRow.SystemCardBlur -> adjustSystemCardBlur(true)
                        HubSettingRow.SystemCardDim -> adjustSystemCardDim(true)
                        HubSettingRow.HeroDim -> adjustHeroDim(true)
                        HubSettingRow.HeroBlur -> adjustHeroBlur(true)
                        HubSettingRow.SlideshowSpeed -> cycleSlideshowSpeed(1)
                        HubSettingRow.ScraperProvider -> LauncherSettings.setGameHubScraperProvider(context, cycleList(scraperProviders, prefs.gameHubScraperProvider, 1))
                        HubSettingRow.ScraperRegion -> cycleRegion(1)
                        is HubSettingRow.GroupHeader -> {
                            val header = rows.getOrNull(safeFocus) as HubSettingRow.GroupHeader
                            if (header.titleRes !in expandedGroups) toggleGroup(header.titleRes)
                        }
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
                        HubSettingRow.PreferMetadataTitles -> LauncherSettings.setGameHubPreferMetadataTitles(context, !prefs.gameHubPreferMetadataTitles)
                        HubSettingRow.Slideshow -> LauncherSettings.setGameHubSlideshowEnabled(context, !prefs.gameHubSlideshowEnabled)
                        HubSettingRow.ShowAndroid -> LauncherSettings.setGameHubShowAndroidGames(context, !prefs.gameHubShowAndroidGames)
                        HubSettingRow.ShowEmpty -> LauncherSettings.setGameHubShowEmptySystems(context, !prefs.gameHubShowEmptySystems)
                        HubSettingRow.ShowAllGames -> LauncherSettings.setGameHubShowAllGames(context, !prefs.gameHubShowAllGames)
                        HubSettingRow.ShowFavorites -> LauncherSettings.setGameHubShowFavorites(context, !prefs.gameHubShowFavorites)
                        HubSettingRow.ShowRecents -> LauncherSettings.setGameHubShowRecents(context, !prefs.gameHubShowRecents)
                        HubSettingRow.ShowActivityLog -> LauncherSettings.setGameHubShowActivityLog(context, !prefs.gameHubShowActivityLog)
                        HubSettingRow.ShowSurpriseMe -> LauncherSettings.setGameHubShowSurpriseMe(context, !prefs.gameHubShowSurpriseMe)
                        HubSettingRow.RaHardcore -> LauncherSettings.setGameHubRaPreferHardcore(context, !prefs.gameHubRaPreferHardcore)
                        HubSettingRow.RomsFolder -> if (prefs.gameHubRomsTreeUri != null) secondaryActionSelected = true
                        HubSettingRow.DataFolder -> if (prefs.gameHubDataTreeUri != null) secondaryActionSelected = true
                        HubSettingRow.EsDeFolder -> if (prefs.gameHubMediaTreeUri != null) secondaryActionSelected = true
                        is HubSettingRow.CustomCol,
                        is HubSettingRow.SmartCol -> secondaryActionSelected = true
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
                        HubSettingRow.GamesDensity -> if (!prefs.gameHubGamesViewMode.equals("LIST", ignoreCase = true)) {
                            LauncherSettings.setGameHubGamesDensity(context, cycleList(densities, prefs.gameHubGamesDensity, -1))
                        }
                        HubSettingRow.CornerRadius -> LauncherSettings.setGameHubCornerRadius(context, cycleList(cornerStyles, prefs.gameHubCornerRadius, -1))
                        HubSettingRow.CoverFit -> LauncherSettings.setGameHubCoverFit(context, cycleList(coverFits, prefs.gameHubCoverFit, -1))
                        HubSettingRow.ArtStyle -> LauncherSettings.setGameHubArtStyle(context, cycleList(listOf("AUTO", "COVERS", "3DBOXES", "MIXIMAGES"), prefs.gameHubArtStyle, -1))
                        HubSettingRow.BackdropBlur -> adjustBlur(false)
                        HubSettingRow.BackdropDim -> adjustDim(false)
                        HubSettingRow.SystemCardBlur -> adjustSystemCardBlur(false)
                        HubSettingRow.SystemCardDim -> adjustSystemCardDim(false)
                        HubSettingRow.HeroDim -> adjustHeroDim(false)
                        HubSettingRow.HeroBlur -> adjustHeroBlur(false)
                        HubSettingRow.SlideshowSpeed -> cycleSlideshowSpeed(-1)
                        HubSettingRow.ScraperProvider -> LauncherSettings.setGameHubScraperProvider(context, cycleList(scraperProviders, prefs.gameHubScraperProvider, -1))
                        HubSettingRow.DisplayMode -> LauncherSettings.setGameHubDisplayMode(context, cycleList(listOf("BOTTOM", "BOTH", "TOP"), prefs.gameHubDisplayMode, -1))
                        HubSettingRow.ScraperRegion -> cycleRegion(-1)
                        is HubSettingRow.GroupHeader -> {
                            val header = rows.getOrNull(safeFocus) as HubSettingRow.GroupHeader
                            if (header.titleRes in expandedGroups) toggleGroup(header.titleRes)
                            else focusInDrawer = true
                        }
                        HubSettingRow.RomsFolder,
                        HubSettingRow.DataFolder,
                        HubSettingRow.EsDeFolder,
                        is HubSettingRow.CustomCol,
                        is HubSettingRow.SmartCol -> {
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
                .drawerBottomBleed(sheetTint)
                .drawerOpenBottomBorder(colors.onSurface.copy(alpha = 0.08f))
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
                    HubSettingRow.ShowMarquee -> LauncherSettings.setGameHubShowMarquee(context, value)
                    HubSettingRow.ShowSingleScreenHero -> LauncherSettings.setGameHubShowSingleScreenHero(context, value)
                    HubSettingRow.VideoSound -> LauncherSettings.setGameHubVideoSoundEnabled(context, value)
                    HubSettingRow.AutoDimBottomOnLaunch -> LauncherSettings.setGameHubAutoDimBottomOnLaunch(context, value)
                    HubSettingRow.AutoSyncCompanion -> LauncherSettings.setGameHubAutoSyncCompanion(context, value)
                    HubSettingRow.ShowSystemBadges -> LauncherSettings.setGameHubShowSystemBadges(context, value)
                    HubSettingRow.ShowSystemNames -> LauncherSettings.setGameHubShowSystemNames(context, value)
                    HubSettingRow.ShowPlaytimeInList -> LauncherSettings.setGameHubShowPlaytimeInList(context, value)
                    HubSettingRow.FavoritesFirst -> LauncherSettings.setGameHubFavoritesFirst(context, value)
                    HubSettingRow.PreferMetadataTitles -> LauncherSettings.setGameHubPreferMetadataTitles(context, value)
                    HubSettingRow.Slideshow -> LauncherSettings.setGameHubSlideshowEnabled(context, value)
                    HubSettingRow.ShowAndroid -> LauncherSettings.setGameHubShowAndroidGames(context, value)
                    HubSettingRow.ShowEmpty -> LauncherSettings.setGameHubShowEmptySystems(context, value)
                    HubSettingRow.ShowAllGames -> LauncherSettings.setGameHubShowAllGames(context, value)
                    HubSettingRow.ShowFavorites -> LauncherSettings.setGameHubShowFavorites(context, value)
                    HubSettingRow.ShowRecents -> LauncherSettings.setGameHubShowRecents(context, value)
                    HubSettingRow.ShowActivityLog -> LauncherSettings.setGameHubShowActivityLog(context, value)
                    HubSettingRow.ShowSurpriseMe -> LauncherSettings.setGameHubShowSurpriseMe(context, value)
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
                        val drawerRailShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        Surface(
                            shape = drawerRailShape,
                            color = colors.surfaceContainerLow,
                            modifier = Modifier
                                .width(204.dp)
                                .fillMaxHeight()
                        ) {
                            GameHubSettingsNavRail(
                                sections = sections,
                                activeSectionIndex = activeSectionIndex,
                                usingGamepad = usingGamepad,
                                focusInDrawer = focusInDrawer,
                                drawerListState = drawerListState,
                                gamepadHintBottomInset = gamepadHintBottomInset,
                                onSelectSection = { idx ->
                                    activeSectionIndex = idx
                                    focusInDrawer = false
                                }
                            )
                        }

                        // Right content pane
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SettingsRowsList(
                                groups = groups,
                                collapsible = collapsibleGroups,
                                expandedGroups = expandedGroups,
                                bottomContentPadding = gamepadHintBottomInset,
                                scrollState = contentScrollState,
                                safeFocus = safeFocus,
                                showFocus = usingGamepad && !focusInDrawer,
                                secondaryActionSelected = secondaryActionSelected,
                                prefs = prefs,
                                libraryState = libraryState,
                                hiddenCount = hiddenGameIds.size,
                                scrapeProgress = scrapeProgress,
                                failedScrapeCount = failedScrapeIds.size,
                                maintenanceProgress = maintenanceProgress,
                                isImportingTheme = isImportingTheme,
                                themeImportProgress = themeImportProgress,
                                defaultDataPath = defaultDataPath,
                                onFocusRow = { idx ->
                                    focusInDrawer = false
                                    focusedRowIndex = idx
                                },
                                onToggleGroup = ::toggleGroup,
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
                        GameHubSettingsNavStrip(
                            sections = sections,
                            activeSectionIndex = activeSectionIndex,
                            sectionStripState = sectionStripState,
                            onSelectSection = { activeSectionIndex = it }
                        )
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
                                failedScrapeCount = failedScrapeIds.size,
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
        detectedSystems = scrapeableSystems,
        gamesCountBySystem = remember(libraryState.games, hiddenGameIds) {
            libraryState.games.asSequence()
                .filterNot { it.id in hiddenGameIds }
                .groupingBy { it.systemId }
                .eachCount()
        },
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
        showScrapeLibraryDialog = showScrapeLibraryDialog,
        onDismissScrapeLibrary = { showScrapeLibraryDialog = false },
        showTgdbKeyDialog = showTgdbKeyDialog,
        onDismissTgdbKeyDialog = { showTgdbKeyDialog = false },
        showSgdbKeyDialog = showSgdbKeyDialog,
        onDismissSgdbKeyDialog = { showSgdbKeyDialog = false },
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
        pendingVideoPlan = pendingVideoPlan,
        onDismissPendingVideoPlan = { pendingVideoPlan = null },
        onConfirmDeleteVideos = { plan ->
            pendingVideoPlan = null
            scope.launch {
                val deleted = GameLibraryRepository.executeDeleteDownloadedVideos(context, plan)
                val msg = if (deleted > 0) {
                    context.getString(R.string.pocket_hub_delete_videos_done, deleted)
                } else {
                    context.getString(R.string.pocket_hub_delete_videos_none)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        },
        pendingOrphanPlan = pendingOrphanPlan,
        onDismissPendingOrphanPlan = { pendingOrphanPlan = null },
        onConfirmOrphanCleanup = { plan, backupToDeleted ->
            pendingOrphanPlan = null
            scope.launch {
                isCleaningOrphans = true
                val result = GameLibraryRepository.executeOrphanedDataCleanup(context, plan, backupToDeleted)
                isCleaningOrphans = false
                val msg = when {
                    result.totalCleaned <= 0 -> context.getString(R.string.pocket_hub_clean_orphans_none)
                    result.movedToBackup -> context.getString(R.string.pocket_hub_clean_orphans_backed_up_done, result.cleanedFiles, result.prunedDirs)
                    else -> context.getString(R.string.pocket_hub_clean_orphans_done_detailed, result.cleanedFiles, result.prunedDirs)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        },
        pendingFolderReset = pendingFolderReset,
        onDismissPendingFolderReset = { pendingFolderReset = null },
        onConfirmFolderReset = { target ->
            pendingFolderReset = null
            when (target) {
                HubFolderResetTarget.ROMS -> LauncherSettings.setGameHubRomsTreeUri(context, null)
                HubFolderResetTarget.DATA -> LauncherSettings.setGameHubDataTreeUri(context, null)
                HubFolderResetTarget.ESDE -> LauncherSettings.setGameHubMediaTreeUri(context, null)
            }
            GameLibraryRepository.launchRescan(context)
        },
        showHiddenItemsDialog = showHiddenItemsDialog,
        onDismissHiddenItemsDialog = { showHiddenItemsDialog = false }
    )

    if (showSmartCollectionEditor) {
        SmartCollectionEditorDialog(
            existing = editingSmartCollection,
            allGames = libraryState.games.filterNot { it.id in hiddenGameIds },
            onSaved = {},
            onDismiss = {
                showSmartCollectionEditor = false
                editingSmartCollection = null
            }
        )
    }
}
