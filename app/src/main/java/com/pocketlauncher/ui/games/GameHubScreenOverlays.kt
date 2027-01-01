package com.pocketlauncher.ui.games

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.RaScanProgress
import com.pocketlauncher.data.games.ScrapeProgress
import com.pocketlauncher.data.games.SmartGameCollection

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BoxScope.GameHubProgressBanners(
    scrapeProgress: ScrapeProgress?,
    raScanProgress: RaScanProgress?,
    showHubSettings: Boolean,
    animationsEnabled: Boolean,
    gamepadHintBottomInset: Dp,
    onOpenSettingsSection: (PocketHubSettingsSection) -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = (scrapeProgress?.active == true || raScanProgress?.active == true) && !showHubSettings,
        enter = if (animationsEnabled) fadeIn(motionScheme.fastEffectsSpec()) else EnterTransition.None,
        exit = if (animationsEnabled) fadeOut(motionScheme.fastEffectsSpec()) else ExitTransition.None,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 20.dp, vertical = 12.dp + gamepadHintBottomInset)
    ) {
        val sp = scrapeProgress?.takeIf { it.active }
        val rp = raScanProgress?.takeIf { it.active }
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (sp != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 380.dp)
                        .clickable { onOpenSettingsSection(PocketHubSettingsSection.SCRAPER) }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (sp.total <= 1) {
                                stringResource(R.string.pocket_hub_scraping_single_status, sp.currentTitle)
                            } else {
                                stringResource(R.string.settings_game_hub_scraping_progress, sp.completed + 1, sp.total, sp.currentTitle)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (sp.total <= 1) {
                            LinearWavyProgressIndicator(
                                wavelength = 32.dp,
                                amplitude = 0.55f,
                                waveSpeed = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearWavyProgressIndicator(
                                progress = { (sp.completed.toFloat() / sp.total.toFloat()).coerceIn(0f, 1f) },
                                wavelength = 32.dp,
                                amplitude = { 0.55f },
                                waveSpeed = 8.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            if (rp != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 380.dp)
                        .clickable { onOpenSettingsSection(PocketHubSettingsSection.RETROACHIEVEMENTS) }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.pocket_hub_ra_scan_progress,
                                rp.completed,
                                rp.total.coerceAtLeast(1),
                                rp.currentTitle,
                                rp.matchedCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearWavyProgressIndicator(
                            progress = { if (rp.total > 0) (rp.completed.toFloat() / rp.total.toFloat()).coerceIn(0f, 1f) else 0f },
                            wavelength = 32.dp,
                            amplitude = { 0.55f },
                            waveSpeed = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GameHubModalDialogsHost(
    context: Context,
    prefs: LauncherPrefs,
    screenKey: String,
    isDualScreenActive: Boolean,
    hardwareDual: Boolean,
    isActivePage: Boolean,
    collections: List<GameHubCollection>,
    visibleGames: List<GameEntry>,
    availableGenres: List<String>,
    contextMenuTarget: Pair<GameHubCollection, IntRect?>?,
    editingSmartCollection: SmartGameCollection?,
    showFilterDialog: Boolean,
    gameFilter: GameHubFilterState,
    optionsGame: GameEntry?,
    discPickerTarget: Pair<GameEntry, Boolean>?,
    showTour: Boolean,
    onOpenCollection: (GameHubCollection) -> Unit,
    onEditSmartCollection: (SmartGameCollection) -> Unit,
    onDismissContextMenu: () -> Unit,
    onDismissSmartCollectionEditor: () -> Unit,
    onApplyFilter: (GameHubFilterState) -> Unit,
    onDismissFilter: () -> Unit,
    onLaunchGame: (GameEntry, Boolean) -> Unit,
    onChooseDisc: (GameEntry) -> Unit = {},
    onLaunchDiscDirect: (GameEntry, Boolean) -> Unit,
    onDismissOptions: () -> Unit,
    onDismissDiscPicker: () -> Unit,
    onFinishTour: () -> Unit
) {
    contextMenuTarget?.let { (targetCol, targetBounds) ->
        SystemContextMenuDialog(
            collection = targetCol,
            anchorBounds = targetBounds,
            hasCustomOrder = prefs.gameHubCustomSystemOrder.isNotEmpty(),
            targetScreenKey = screenKey,
            onOpen = { onOpenCollection(targetCol) },
            onEditSmartCollection = onEditSmartCollection,
            onHide = { LauncherSettings.setGameHubSystemHidden(context, targetCol.key, true) },
            onResetOrder = { LauncherSettings.setGameHubCustomSystemOrder(context, emptyList()) },
            onDismiss = onDismissContextMenu
        )
    }

    editingSmartCollection?.let { targetSmart ->
        SmartCollectionEditorDialog(
            existing = targetSmart,
            allGames = visibleGames,
            onSaved = { onDismissSmartCollectionEditor() },
            onDismiss = onDismissSmartCollectionEditor
        )
    }

    if (showFilterDialog) {
        GameHubFilterDialog(
            currentFilter = gameFilter,
            availableGenres = availableGenres,
            onApply = onApplyFilter,
            onDismiss = onDismissFilter
        )
    }

    if (optionsGame != null) {
        GameOptionsDialog(
            game = optionsGame,
            isDualScreenActive = hardwareDual,
            targetScreenKey = screenKey,
            onPlay = { onLaunchGame(optionsGame, false) },
            onPlayOpposite = { onLaunchGame(optionsGame, true) },
            onChooseDisc = if (optionsGame.isMultiDisc) {
                {
                    onDismissOptions()
                    onChooseDisc(optionsGame)
                }
            } else null,
            onDismiss = onDismissOptions
        )
    }

    discPickerTarget?.let { (multiGame, onOpp) ->
        GameDiscPickerDialog(
            game = multiGame,
            lastPlayedDiscUri = remember(multiGame.id) { GameLibraryRepository.getLastDiscUri(context, multiGame.id) },
            defaultDiscFileName = prefs.gameHubDefaultDiscs[multiGame.id],
            onSelectDisc = { disc, rememberAsDefault ->
                onDismissDiscPicker()
                LauncherSettings.setGameHubDefaultDisc(
                    context = context,
                    gameId = multiGame.id,
                    discFileName = if (rememberAsDefault) disc.fileName else null
                )
                GameLibraryRepository.setLastDiscUri(context, multiGame.id, disc.romUri)
                onLaunchDiscDirect(multiGame.copy(romUri = disc.romUri, fileName = disc.fileName), onOpp)
            },
            onDismiss = onDismissDiscPicker
        )
    }

    if (showTour && isActivePage) {
        GameHubWelcomeTour(
            prefs = prefs,
            screenKey = screenKey,
            isDualScreenActive = isDualScreenActive,
            onFinish = onFinishTour
        )
    }
}
