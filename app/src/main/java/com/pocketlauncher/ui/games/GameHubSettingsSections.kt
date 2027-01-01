package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.games.EsDeThemeAssets
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.SmartGameCollection
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.ui.components.verticalFade

internal fun buildPocketHubSettingsGroups(
    activeSection: PocketHubSettingsSection,
    prefs: LauncherPrefs,
    isDualScreenActive: Boolean,
    activeThemeAssets: EsDeThemeAssets,
    hiddenGamesCount: Int,
    customCollections: List<GameCollection>,
    smartCollections: List<SmartGameCollection>,
    detectedSystems: List<GameSystem>,
    scrapeableSystems: List<GameSystem>,
    scrapeActive: Boolean,
    failedScrapeCount: Int,
    raScanActive: Boolean
): List<HubSettingsGroup> = when (activeSection) {
    PocketHubSettingsSection.GENERAL -> listOf(
        HubSettingsGroup(
            titleRes = R.string.pocket_hub_group_lists,
            rows = listOf(
                HubSettingRow.FavoritesFirst,
                HubSettingRow.PreferMetadataTitles,
                HubSettingRow.ShowAndroid,
                HubSettingRow.ShowEmpty,
                HubSettingRow.ShowActivityLog,
                HubSettingRow.ShowSurpriseMe
            )
        ),
        HubSettingsGroup(
            titleRes = R.string.pocket_hub_group_assistant,
            rows = listOf(HubSettingRow.LaunchTour)
        )
    )
    PocketHubSettingsSection.BOTTOM_SCREEN -> buildList {
        add(
            HubSettingsGroup(
                titleRes = R.string.pocket_hub_group_display_mode,
                rows = listOf(HubSettingRow.DisplayMode)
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
                        add(HubSettingRow.HeroDim)
                        add(HubSettingRow.HeroBlur)
                        add(HubSettingRow.AutoSyncCompanion)
                        add(HubSettingRow.AutoDimBottomOnLaunch)
                    }
                )
            )
        } else {
            add(
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_hero,
                    rows = buildList {
                        add(HubSettingRow.ShowSingleScreenHero)
                        if (prefs.gameHubShowSingleScreenHero) {
                            add(HubSettingRow.HeroDim)
                            add(HubSettingRow.HeroBlur)
                        }
                    }
                )
            )
        }
    }
    PocketHubSettingsSection.APPEARANCE -> buildList {
        add(
            HubSettingsGroup(
                titleRes = R.string.pocket_hub_group_theme_color,
                rows = buildList {
                    add(HubSettingRow.EsDeTheme)
                    add(HubSettingRow.ImportEsDeThemeZip)
                    add(HubSettingRow.ThemeColor)
                    add(HubSettingRow.BackgroundSource)
                    if (!prefs.gameHubEsDeThemeName.isNullOrBlank()) {
                        if (prefs.gameHubThemeUseBackgrounds && activeThemeAssets.backgroundVariants.isNotEmpty()) {
                            add(HubSettingRow.ThemeBgVariant)
                        }
                    }
                    add(HubSettingRow.BackdropBlur)
                    add(HubSettingRow.BackdropDim)
                }
            )
        )
        add(
            HubSettingsGroup(
                titleRes = R.string.pocket_hub_group_system_cards,
                rows = listOf(
                    HubSettingRow.ViewMode,
                    HubSettingRow.Density,
                    HubSettingRow.CornerRadius,
                    HubSettingRow.SystemCardGameArt,
                    HubSettingRow.ShowSystemNames,
                    HubSettingRow.SystemCardBlur,
                    HubSettingRow.SystemCardDim
                )
            )
        )
        if (!isDualScreenActive) {
            add(
                HubSettingsGroup(
                    titleRes = R.string.pocket_hub_group_hero,
                    rows = buildList {
                        add(HubSettingRow.ShowSingleScreenHero)
                        if (prefs.gameHubShowSingleScreenHero) {
                            add(HubSettingRow.HeroBlur)
                            add(HubSettingRow.HeroDim)
                        }
                    }
                )
            )
        }
        add(
            HubSettingsGroup(
                titleRes = R.string.pocket_hub_group_games_art,
                rows = listOf(
                    HubSettingRow.GamesViewMode,
                    HubSettingRow.GamesDensity,
                    HubSettingRow.ArtStyle,
                    HubSettingRow.CoverFit
                )
            )
        )
        add(
            HubSettingsGroup(
                titleRes = R.string.pocket_hub_group_list_details,
                rows = listOf(
                    HubSettingRow.ShowSystemBadges,
                    HubSettingRow.ShowPlaytimeInList,
                    HubSettingRow.UsageStatsPlaytime
                )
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
                if (hiddenGamesCount > 0 || prefs.gameHubHiddenSystems.isNotEmpty()) {
                    add(HubSettingRow.HiddenItems)
                }
            }
        )
    )
    PocketHubSettingsSection.COLLECTIONS -> listOf(
        HubSettingsGroup(
            titleRes = R.string.pocket_hub_group_builtin_collections,
            rows = listOf(
                HubSettingRow.ShowAllGames,
                HubSettingRow.ShowFavorites,
                HubSettingRow.ShowRecents
            )
        ),
        HubSettingsGroup(
            titleRes = R.string.pocket_hub_group_collections,
            rows = buildList {
                add(HubSettingRow.CreateSmartCollection)
                smartCollections.forEach { add(HubSettingRow.SmartCol(it)) }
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
                    HubSettingRow.SteamGridDbApiKey,
                    HubSettingRow.ScreenScraperCreds,
                    HubSettingRow.ScraperRegion,
                    HubSettingRow.ScrapeMediaOptions
                )
            )
        )
        val actionRows = buildList {
            if (scrapeableSystems.isNotEmpty()) {
                add(HubSettingRow.ScrapeLibrary)
            }
            if (!scrapeActive && failedScrapeCount > 0) {
                add(HubSettingRow.ScrapeRetryFailed)
            }
            if (scrapeActive) add(HubSettingRow.CancelScrape)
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
                HubSettingRow.RaCreds
            )
        ),
        HubSettingsGroup(
            titleRes = R.string.pocket_hub_group_ra_prefs,
            rows = buildList {
                add(HubSettingRow.RaHardcore)
                if (raScanActive) {
                    add(HubSettingRow.RaCancelScan)
                } else {
                    add(HubSettingRow.RaScanLibrary)
                }
            }
        )
    )
}

@Composable
internal fun GameHubSettingsNavRail(
    sections: List<PocketHubSettingsSection>,
    activeSectionIndex: Int,
    usingGamepad: Boolean,
    focusInDrawer: Boolean,
    drawerListState: LazyListState,
    gamepadHintBottomInset: Dp,
    onSelectSection: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        state = drawerListState,
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp + gamepadHintBottomInset),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxSize()
            .then(etchedGlass())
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
                    .clickable { onSelectSection(idx) }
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

@Composable
internal fun GameHubSettingsNavStrip(
    sections: List<PocketHubSettingsSection>,
    activeSectionIndex: Int,
    sectionStripState: LazyListState,
    onSelectSection: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        state = sectionStripState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        itemsIndexed(sections) { idx, sec ->
            val selected = idx == activeSectionIndex
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
                border = if (selected) BorderStroke(1.5.dp, colors.primary) else null,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectSection(idx) }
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
}
