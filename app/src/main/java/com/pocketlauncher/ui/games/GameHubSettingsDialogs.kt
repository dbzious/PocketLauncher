package com.pocketlauncher.ui.games

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.pocketlauncher.data.games.EsDeThemeLoader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.EsDeThemeAssets
import com.pocketlauncher.data.games.GameCollection
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadButton
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun GameHubSettingsDialogsHost(
    context: Context,
    scope: CoroutineScope,
    clipboard: ClipboardManager,
    prefs: LauncherPrefs,
    activeThemeAssets: EsDeThemeAssets,
    availableThemes: List<String>,
    importedThemes: Set<String>,
    onDeleteTheme: (String) -> Unit,
    detectedSystems: List<GameSystem>,
    gamesCountBySystem: Map<String, Int> = emptyMap(),
    currentBgSource: () -> String,
    applyBgSource: (String) -> Unit,
    showBgSourcePickerDialog: Boolean,
    onDismissBgSourcePicker: () -> Unit,
    showBgVariantPickerDialog: Boolean,
    onDismissBgVariantPicker: () -> Unit,
    showThemePickerDialog: Boolean,
    onDismissThemePicker: () -> Unit,
    emuPickerSystem: GameSystem?,
    onDismissEmuPicker: () -> Unit,
    showScrapeLibraryDialog: Boolean,
    onDismissScrapeLibrary: () -> Unit,
    showTgdbKeyDialog: Boolean,
    onDismissTgdbKeyDialog: () -> Unit,
    showSgdbKeyDialog: Boolean = false,
    onDismissSgdbKeyDialog: () -> Unit = {},
    showSsCredsDialog: Boolean,
    onDismissSsCredsDialog: () -> Unit,
    showRaCredsDialog: Boolean,
    onDismissRaCredsDialog: () -> Unit,
    newCollectionDialog: Boolean,
    onDismissNewCollectionDialog: () -> Unit,
    renameCollectionTarget: GameCollection?,
    onDismissRenameCollection: () -> Unit,
    showScrapeMediaDialog: Boolean,
    onDismissScrapeMediaDialog: () -> Unit,
    pendingVideoPlan: GameHubStorage.VideoCleanupPlan? = null,
    onDismissPendingVideoPlan: () -> Unit = {},
    onConfirmDeleteVideos: (GameHubStorage.VideoCleanupPlan) -> Unit = {},
    pendingOrphanPlan: GameHubStorage.OrphanCleanupPlan? = null,
    onDismissPendingOrphanPlan: () -> Unit = {},
    onConfirmOrphanCleanup: (GameHubStorage.OrphanCleanupPlan, Boolean) -> Unit = { _, _ -> },
    pendingFolderReset: HubFolderResetTarget? = null,
    onDismissPendingFolderReset: () -> Unit = {},
    onConfirmFolderReset: (HubFolderResetTarget) -> Unit = {},
    showHiddenItemsDialog: Boolean,
    onDismissHiddenItemsDialog: () -> Unit
) {
    if (showBgSourcePickerDialog) {
        val cur = currentBgSource()
        val options = remember(cur) {
            listOf(
                ControllerPickerOption("SOLID", context.getString(R.string.pocket_hub_bg_source_solid), cur == "SOLID", icon = Icons.Rounded.Palette),
                ControllerPickerOption("AMOLED", context.getString(R.string.pocket_hub_bg_source_amoled), cur == "AMOLED", icon = Icons.Rounded.DarkMode),
                ControllerPickerOption("THEME", context.getString(R.string.pocket_hub_bg_source_theme), cur == "THEME", icon = Icons.Rounded.AutoAwesome),
                ControllerPickerOption("GAME_ART", context.getString(R.string.pocket_hub_bg_source_game_art), cur == "GAME_ART", icon = Icons.Rounded.Image),
                ControllerPickerOption("LAUNCHER", context.getString(R.string.pocket_hub_bg_source_launcher), cur == "LAUNCHER", icon = Icons.Rounded.Wallpaper)
            )
        }
        ControllerPickerDialog(
            title = stringResource(R.string.pocket_hub_bg_source_title),
            headerIcon = Icons.Rounded.Wallpaper,
            options = options,
            onSelect = { source ->
                applyBgSource(source)
                onDismissBgSourcePicker()
            },
            onDismiss = onDismissBgSourcePicker
        )
    }

    if (showBgVariantPickerDialog) {
        val variants = activeThemeAssets.backgroundVariants
        val options = remember(variants, prefs.gameHubThemeBgVariant) {
            variants.mapIndexed { i, v ->
                val sel = if (prefs.gameHubThemeBgVariant.isNullOrBlank()) i == 0
                else v.id.equals(prefs.gameHubThemeBgVariant, ignoreCase = true)
                ControllerPickerOption(value = v.id, label = v.displayName, selected = sel, icon = Icons.Rounded.Image)
            }
        }
        ControllerPickerDialog(
            title = stringResource(R.string.pocket_hub_theme_bg_variant),
            headerIcon = Icons.Rounded.AutoAwesome,
            options = options,
            onSelect = { id ->
                LauncherSettings.setGameHubThemeBgVariant(context, id)
                onDismissBgVariantPicker()
            },
            onDismiss = onDismissBgVariantPicker
        )
    }

    if (showThemePickerDialog) {
        ThemePickerDialog(
            availableThemes = availableThemes,
            importedThemes = importedThemes,
            selectedTheme = prefs.gameHubEsDeThemeName,
            onSelect = { themeName ->
                LauncherSettings.setGameHubEsDeThemeName(context, themeName)
                onDismissThemePicker()
            },
            onDeleteTheme = onDeleteTheme,
            onDismiss = onDismissThemePicker
        )
    }

    emuPickerSystem?.let { system ->
        EmulatorPickerDialog(
            title = stringResource(R.string.settings_game_hub_pick_app_title, system.displayName),
            system = system,
            selectedPackage = prefs.gameHubSystemEmulators[system.id],
            selectedCoreFileName = prefs.gameHubRetroArchCores[system.id],
            includeRetroArchCores = true,
            onSelect = { pkg, core ->
                LauncherSettings.setGameHubSystemEmulator(context, system.id, pkg)
                LauncherSettings.setGameHubRetroArchCore(context, system.id, core)
                onDismissEmuPicker()
            },
            onDismiss = onDismissEmuPicker
        )
    }

    if (showScrapeLibraryDialog) {
        ScrapeLibraryDialog(
            context = context,
            detectedSystems = detectedSystems,
            gamesCountBySystem = gamesCountBySystem,
            onDismiss = onDismissScrapeLibrary
        )
    }

    if (showTgdbKeyDialog) {
        var keyInput by remember { mutableStateOf(prefs.gameHubTgdbApiKey ?: "") }
        HubFormDialog(
            title = stringResource(R.string.pocket_hub_tgdb_key_title),
            headerIcon = Icons.Rounded.Key,
            onDismiss = onDismissTgdbKeyDialog,
            onConfirm = {
                LauncherSettings.setGameHubTgdbApiKey(context, keyInput)
                Toast.makeText(context, context.getString(R.string.settings_game_hub_credentials_saved), Toast.LENGTH_SHORT).show()
                onDismissTgdbKeyDialog()
            }
        ) {
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(stringResource(R.string.pocket_hub_tgdb_key_hint)) },
                trailingIcon = {
                    IconButton(onClick = { clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { keyInput = it } }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.game_hub_paste_key), modifier = Modifier.size(18.dp))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showSgdbKeyDialog) {
        var keyInput by remember { mutableStateOf(prefs.gameHubSteamGridDbApiKey ?: "") }
        HubFormDialog(
            title = stringResource(R.string.pocket_hub_sgdb_api_key_title),
            headerIcon = Icons.Rounded.Key,
            onDismiss = onDismissSgdbKeyDialog,
            onConfirm = {
                LauncherSettings.setGameHubSteamGridDbApiKey(context, keyInput)
                Toast.makeText(context, context.getString(R.string.settings_game_hub_credentials_saved), Toast.LENGTH_SHORT).show()
                onDismissSgdbKeyDialog()
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.pocket_hub_sgdb_api_key_hint)) },
                    trailingIcon = {
                        IconButton(onClick = { clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { keyInput = it } }) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.game_hub_paste_key), modifier = Modifier.size(18.dp))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.steamgriddb.com/profile/preferences/api")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.pocket_hub_sgdb_get_key))
                }
            }
        }
    }

    if (showSsCredsDialog) {
        var user by remember { mutableStateOf(prefs.gameHubScreenScraperUser ?: "") }
        var pass by remember { mutableStateOf(prefs.gameHubScreenScraperPassword ?: "") }
        HubFormDialog(
            title = stringResource(R.string.settings_game_hub_scraper_section),
            headerIcon = Icons.Rounded.CloudDownload,
            onDismiss = onDismissSsCredsDialog,
            onConfirm = {
                LauncherSettings.setGameHubScreenScraperCredentials(context, user, pass)
                Toast.makeText(context, context.getString(R.string.settings_game_hub_credentials_saved), Toast.LENGTH_SHORT).show()
                onDismissSsCredsDialog()
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.settings_game_hub_ss_user)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.settings_game_hub_ss_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showRaCredsDialog) {
        var user by remember { mutableStateOf(prefs.gameHubRaUsername ?: "") }
        var key by remember { mutableStateOf(prefs.gameHubRaApiKey ?: "") }
        HubFormDialog(
            title = stringResource(R.string.game_hub_ra_title),
            headerIcon = Icons.Rounded.EmojiEvents,
            onDismiss = onDismissRaCredsDialog,
            onConfirm = {
                LauncherSettings.setGameHubRetroAchievementsCredentials(context, user, key)
                Toast.makeText(context, context.getString(R.string.settings_game_hub_credentials_saved), Toast.LENGTH_SHORT).show()
                onDismissRaCredsDialog()
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.settings_game_hub_ra_user)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.settings_game_hub_ra_key)) },
                    visualTransformation = PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { key = it } }) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.game_hub_paste_key), modifier = Modifier.size(18.dp))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        GameLibraryRepository.markAwaitingExternalReturn()
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(com.pocketlauncher.data.games.RetroAchievementsService.CONTROL_PANEL_URL)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_game_hub_ra_get_key))
                }
            }
        }
    }

    if (newCollectionDialog) {
        var nameInput by remember { mutableStateOf("") }
        HubFormDialog(
            title = stringResource(R.string.game_hub_collection_create),
            confirmEnabled = nameInput.isNotBlank(),
            onDismiss = onDismissNewCollectionDialog,
            onConfirm = {
                GameLibraryRepository.createCollection(context, nameInput)
                onDismissNewCollectionDialog()
            }
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(stringResource(R.string.game_hub_collection_name_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    renameCollectionTarget?.let { target ->
        var nameInput by remember(target.id) { mutableStateOf(target.name) }
        HubFormDialog(
            title = stringResource(R.string.game_hub_collection_rename),
            confirmEnabled = nameInput.isNotBlank(),
            onDismiss = onDismissRenameCollection,
            onConfirm = {
                GameLibraryRepository.renameCollection(context, target.id, nameInput)
                onDismissRenameCollection()
            }
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(stringResource(R.string.game_hub_collection_name_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showScrapeMediaDialog) {
        ScrapeMediaOptionsDialog(
            prefs = prefs,
            context = context,
            onDismiss = onDismissScrapeMediaDialog
        )
    }

    pendingVideoPlan?.let { plan ->
        ConfirmDeleteVideosDialog(
            context = context,
            plan = plan,
            onDismiss = onDismissPendingVideoPlan,
            onConfirm = { onConfirmDeleteVideos(plan) }
        )
    }

    pendingOrphanPlan?.let { plan ->
        ConfirmCleanOrphansDialog(
            context = context,
            plan = plan,
            onDismiss = onDismissPendingOrphanPlan,
            onConfirm = { backupToDeleted -> onConfirmOrphanCleanup(plan, backupToDeleted) }
        )
    }

    pendingFolderReset?.let { target ->
        ConfirmResetFolderDialog(
            target = target,
            inlineOverlay = true,
            onDismiss = onDismissPendingFolderReset,
            onConfirm = { onConfirmFolderReset(target) }
        )
    }

    if (showHiddenItemsDialog) {
        HiddenItemsDialog(
            context = context,
            hiddenSystemKeys = prefs.gameHubHiddenSystems,
            onDismiss = onDismissHiddenItemsDialog
        )
    }
}

@Composable
private fun ScrapeLibraryDialog(
    context: Context,
    detectedSystems: List<GameSystem>,
    gamesCountBySystem: Map<String, Int>,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var selectedIds by remember(detectedSystems) { mutableStateOf(detectedSystems.map { it.id }.toSet()) }
    var onlyMissing by remember { mutableStateOf(true) }
    // focusZone: -2 = All chip, -1 = Only missing switch, 0..lastIndex = system rows, lastIndex+1 = cancel, lastIndex+2 = confirm
    var focusIndex by remember(detectedSystems) { mutableIntStateOf(if (detectedSystems.isNotEmpty()) -1 else 0) }
    val pickerListState = rememberLazyListState()
    val focusReq = remember { FocusRequester() }
    val allSelected = detectedSystems.isNotEmpty() && selectedIds.size == detectedSystems.size
    val selectedGamesCount = remember(selectedIds, gamesCountBySystem) {
        selectedIds.sumOf { gamesCountBySystem[it] ?: 0 }
    }
    val cancelIdx = detectedSystems.size
    val confirmIdx = detectedSystems.size + 1

    fun toggleAll() {
        selectedIds = if (allSelected) emptySet() else detectedSystems.map { it.id }.toSet()
    }

    fun launchSelectedScrape() {
        val ids = detectedSystems.map { it.id }.filter { it in selectedIds }
        onDismiss()
        if (ids.isEmpty()) return
        val label = if (ids.size == 1) {
            detectedSystems.first { it.id == ids[0] }.displayName
        } else {
            context.getString(R.string.game_hub_collection_all)
        }
        GameScraper.launchSystemsScrape(
            context = context,
            systemIds = ids,
            onlyMissing = onlyMissing,
            label = label
        )
    }

    fun activateFocused() {
        when {
            focusIndex == -2 -> toggleAll()
            focusIndex == -1 -> onlyMissing = !onlyMissing
            focusIndex in detectedSystems.indices -> {
                val sys = detectedSystems[focusIndex]
                selectedIds = if (sys.id in selectedIds) selectedIds - sys.id else selectedIds + sys.id
            }
            focusIndex == cancelIdx -> onDismiss()
            focusIndex == confirmIdx -> if (selectedIds.isNotEmpty()) launchSelectedScrape()
        }
    }

    RegisterHubModalGamepad(
        hints = remember(allSelected) {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_toggle),
                GamepadHint(
                    GamepadAction.ACTIVATE_OPPOSITE,
                    if (allSelected) R.string.pocket_hub_select_none else R.string.pocket_hub_select_all,
                    buttonOverride = GamepadButton.X
                ),
                GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.gamepad_hint_confirm, buttonOverride = GamepadButton.START),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                focusIndex = when {
                    focusIndex == cancelIdx || focusIndex == confirmIdx -> (detectedSystems.lastIndex).coerceAtLeast(-1)
                    focusIndex > -2 -> focusIndex - 1
                    else -> -2
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                focusIndex = when {
                    focusIndex < detectedSystems.lastIndex -> focusIndex + 1
                    focusIndex == detectedSystems.lastIndex -> if (selectedIds.isNotEmpty()) confirmIdx else cancelIdx
                    else -> focusIndex
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (focusIndex == confirmIdx) focusIndex = cancelIdx
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (focusIndex == cancelIdx && selectedIds.isNotEmpty()) focusIndex = confirmIdx
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                activateFocused()
                true
            }
            GamepadAction.ACTIVATE_OPPOSITE -> {
                toggleAll()
                true
            }
            GamepadAction.TOGGLE_SETTINGS,
            GamepadAction.CONTEXT_MENU -> {
                if (selectedIds.isNotEmpty()) launchSelectedScrape()
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    LaunchedEffect(Unit) { runCatching { focusReq.requestFocus() } }
    LaunchedEffect(focusIndex) {
        if (focusIndex in detectedSystems.indices) {
            pickerListState.animateScrollToItem((focusIndex - 1).coerceAtLeast(0))
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 440.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pocket_hub_scrape_library),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.pocket_hub_scrape_games_systems_summary,
                            selectedGamesCount,
                            selectedIds.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                val allChipFocused = focusIndex == -2
                Surface(
                    shape = CircleShape,
                    color = when {
                        allChipFocused -> colors.secondaryContainer
                        allSelected -> colors.primaryContainer
                        else -> colors.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = if (allChipFocused) 2.dp else 1.dp,
                        color = if (allChipFocused || allSelected) colors.primary else colors.outlineVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            focusIndex = -2
                            toggleAll()
                        }
                ) {
                    Text(
                        text = stringResource(R.string.game_hub_collection_all),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allSelected || allChipFocused) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusReq)
                    .focusable()
            ) {
                val toggleFocused = focusIndex == -1
                val toggleShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = toggleShape,
                    color = if (toggleFocused) colors.secondaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.7f),
                    border = BorderStroke(
                        width = if (toggleFocused) 2.dp else 1.dp,
                        color = if (toggleFocused) colors.primary else colors.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(toggleShape)
                        .clickable {
                            focusIndex = -1
                            onlyMissing = !onlyMissing
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.pocket_hub_scrape_only_missing_label),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (toggleFocused) colors.onSecondaryContainer else colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.pocket_hub_scrape_only_missing_sub),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (toggleFocused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = onlyMissing,
                            onCheckedChange = {
                                focusIndex = -1
                                onlyMissing = it
                            }
                        )
                    }
                }

                LazyColumn(
                    state = pickerListState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalFade(pickerListState)
                ) {
                    itemsIndexed(detectedSystems, key = { _, s -> s.id }) { idx, sys ->
                        val checked = sys.id in selectedIds
                        val focused = idx == focusIndex
                        val count = gamesCountBySystem[sys.id] ?: 0
                        val rowShape = RoundedCornerShape(14.dp)
                        Surface(
                            shape = rowShape,
                            color = when {
                                focused -> colors.secondaryContainer
                                checked -> colors.primaryContainer.copy(alpha = 0.40f)
                                else -> colors.surfaceContainerHigh.copy(alpha = 0.55f)
                            },
                            border = when {
                                focused -> BorderStroke(2.dp, colors.primary)
                                checked -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
                                else -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .clickable {
                                    focusIndex = idx
                                    selectedIds = if (checked) selectedIds - sys.id else selectedIds + sys.id
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                GameSystemBadgeMini(system = sys, size = 30.dp, highlighted = checked || focused)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sys.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (checked || focused) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (count > 0) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        focusIndex = idx
                                        selectedIds = if (it) selectedIds + sys.id else selectedIds - sys.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                border = if (focusIndex == cancelIdx) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Button(
                enabled = selectedIds.isNotEmpty(),
                onClick = { launchSelectedScrape() },
                shape = CircleShape,
                border = if (focusIndex == confirmIdx) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.pocket_hub_scrape_start_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/**
 * Theme picker dialog matching PocketLauncher's IconPackPickerDialog aesthetic,
 * with inline delete action for imported themes and full gamepad navigation.
 */
@Composable
private fun ThemePickerDialog(
    availableThemes: List<String>,
    importedThemes: Set<String>,
    selectedTheme: String?,
    onSelect: (String?) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val focusReq = remember { FocusRequester() }

    // Built-in undeletable themes followed by user-imported / ES-DE themes
    val entries = remember(availableThemes) {
        listOf<String?>(
            null,
            EsDeThemeLoader.BUILTIN_THEME_MONOCHROME,
            EsDeThemeLoader.BUILTIN_THEME_COLOR
        ) + availableThemes
    }
    val effectiveSelected = remember(selectedTheme) {
        if (selectedTheme.equals("builtin:simple", ignoreCase = true)) EsDeThemeLoader.BUILTIN_THEME_COLOR
        else selectedTheme
    }
    var focusedIdx by remember(entries, effectiveSelected) {
        val idx = if (effectiveSelected.isNullOrBlank()) 0
        else entries.indexOfFirst { it.equals(effectiveSelected, ignoreCase = true) }.coerceAtLeast(0)
        mutableIntStateOf(idx)
    }
    val safeFocus = focusedIdx.coerceIn(0, (entries.lastIndex).coerceAtLeast(0))
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    val focusedTheme = entries.getOrNull(safeFocus)
    val canDeleteFocused = !EsDeThemeLoader.isBuiltInTheme(focusedTheme) && focusedTheme in importedThemes

    RegisterHubModalGamepad(
        hints = remember(canDeleteFocused) {
            buildList {
                add(GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate))
                add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select))
                if (canDeleteFocused) {
                    add(GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.gamepad_hint_delete, buttonOverride = GamepadButton.X))
                }
                add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close))
            }
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                focusedIdx = (focusedIdx - 1).coerceAtLeast(0)
                true
            }
            GamepadAction.DPAD_DOWN -> {
                focusedIdx = (focusedIdx + 1).coerceAtMost((entries.lastIndex).coerceAtLeast(0))
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                onSelect(entries.getOrNull(safeFocus))
                true
            }
            GamepadAction.ACTIVATE_OPPOSITE -> {
                if (canDeleteFocused && focusedTheme != null) {
                    onDeleteTheme(focusedTheme)
                }
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusReq.requestFocus() }
        if (safeFocus > 0) listState.scrollToItem((safeFocus - 1).coerceAtLeast(0))
    }
    LaunchedEffect(safeFocus) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem((safeFocus - 1).coerceAtLeast(0))
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 330.dp,
        modifier = Modifier
            .focusRequester(focusReq)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == android.view.KeyEvent.ACTION_DOWN) focusedIdx = (focusedIdx - 1).coerceAtLeast(0)
                        true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == android.view.KeyEvent.ACTION_DOWN) focusedIdx = (focusedIdx + 1).coerceAtMost((entries.lastIndex).coerceAtLeast(0))
                        true
                    }
                    android.view.KeyEvent.KEYCODE_BUTTON_A,
                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                    android.view.KeyEvent.KEYCODE_ENTER -> {
                        if (native.action == android.view.KeyEvent.ACTION_UP) onSelect(entries.getOrNull(safeFocus))
                        true
                    }
                    android.view.KeyEvent.KEYCODE_BUTTON_X -> {
                        if (native.action == android.view.KeyEvent.ACTION_UP && canDeleteFocused && focusedTheme != null) {
                            onDeleteTheme(focusedTheme)
                        }
                        true
                    }
                    android.view.KeyEvent.KEYCODE_BUTTON_B,
                    android.view.KeyEvent.KEYCODE_BACK -> {
                        if (native.action == android.view.KeyEvent.ACTION_UP) onDismiss()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
        title = {
            Text(
                text = stringResource(R.string.pocket_hub_esde_theme_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface
            )
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(entries, key = { _, name -> name ?: "__native__" }) { idx, themeName ->
                    val isBuiltIn = EsDeThemeLoader.isBuiltInTheme(themeName)
                    val isSelected = if (themeName == null) effectiveSelected.isNullOrBlank()
                    else effectiveSelected.equals(themeName, ignoreCase = true)
                    val isFocused = idx == safeFocus
                    val isDeletable = !isBuiltIn && themeName != null && themeName in importedThemes
                    val rowShape = RoundedCornerShape(12.dp)
                    val displayName = EsDeThemeLoader.displayNameForTheme(context, themeName)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (isFocused) colors.secondaryContainer else Color.Transparent)
                            .clickable { onSelect(themeName) }
                            .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) colors.primaryContainer
                                    else colors.surfaceContainerHighest
                                )
                        ) {
                            Icon(
                                imageVector = if (isBuiltIn) Icons.Rounded.AutoAwesome else Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isDeletable) {
                            IconButton(
                                onClick = { onDeleteTheme(themeName!!) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.gamepad_hint_delete),
                                    tint = colors.error.copy(alpha = 0.85f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(themeName) }
                        )
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
internal fun ScrapeMediaOptionsDialog(
    prefs: LauncherPrefs,
    context: Context,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    data class ScrapeToggleItem(
        val titleRes: Int,
        val subtitleRes: Int,
        val checked: Boolean,
        val onToggle: (Boolean) -> Unit
    )
    val items = listOf(
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_metadata,
            R.string.pocket_hub_scrape_opt_metadata_sub,
            prefs.gameHubScrapeMetadata
        ) { LauncherSettings.setGameHubScrapeMetadata(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_covers,
            R.string.pocket_hub_scrape_opt_covers_sub,
            prefs.gameHubScrapeCovers
        ) { LauncherSettings.setGameHubScrapeCovers(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_backcovers,
            R.string.pocket_hub_scrape_opt_backcovers_sub,
            prefs.gameHubScrapeBackcovers
        ) { LauncherSettings.setGameHubScrapeBackcovers(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_3dboxes,
            R.string.pocket_hub_scrape_opt_3dboxes_sub,
            prefs.gameHubScrape3dBoxes
        ) { LauncherSettings.setGameHubScrape3dBoxes(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_miximages,
            R.string.pocket_hub_scrape_opt_miximages_sub,
            prefs.gameHubScrapeMiximages
        ) { LauncherSettings.setGameHubScrapeMiximages(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_screenshots,
            R.string.pocket_hub_scrape_opt_screenshots_sub,
            prefs.gameHubScrapeScreenshots
        ) { LauncherSettings.setGameHubScrapeScreenshots(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_titlescreens,
            R.string.pocket_hub_scrape_opt_titlescreens_sub,
            prefs.gameHubScrapeTitlescreens
        ) { LauncherSettings.setGameHubScrapeTitlescreens(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_fanart,
            R.string.pocket_hub_scrape_opt_fanart_sub,
            prefs.gameHubScrapeFanart
        ) { LauncherSettings.setGameHubScrapeFanart(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_marquees,
            R.string.pocket_hub_scrape_opt_marquees_sub,
            prefs.gameHubScrapeMarquees
        ) { LauncherSettings.setGameHubScrapeMarquees(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_physical,
            R.string.pocket_hub_scrape_opt_physical_sub,
            prefs.gameHubScrapePhysicalMedia
        ) { LauncherSettings.setGameHubScrapePhysicalMedia(context, it) },
        ScrapeToggleItem(
            R.string.pocket_hub_scrape_opt_manuals,
            R.string.pocket_hub_scrape_opt_manuals_sub,
            prefs.gameHubScrapeManuals
        ) { LauncherSettings.setGameHubScrapeManuals(context, it) }
    ) + if (prefs.isDualScreenActive()) {
        listOf(
            ScrapeToggleItem(
                R.string.pocket_hub_scrape_opt_videos,
                R.string.pocket_hub_scrape_opt_videos_sub,
                prefs.gameHubScrapeVideos
            ) { LauncherSettings.setGameHubScrapeVideos(context, it) }
        )
    } else emptyList()

    var focusedIdx by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    LaunchedEffect(focusedIdx) {
        if (items.isNotEmpty()) listState.animateScrollToItem(focusedIdx.coerceIn(0, items.lastIndex))
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_toggle),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                if (focusedIdx > 0) focusedIdx--
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (focusedIdx < items.lastIndex) focusedIdx++
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                val item = items.getOrNull(focusedIdx)
                if (item != null) item.onToggle(!item.checked)
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    val enabledCount = items.count { it.checked }
    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.pocket_hub_scrape_media_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = colors.primaryContainer
                ) {
                    Text(
                        text = "$enabledCount/${items.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 330.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(items) { idx, item ->
                    val isFocused = idx == focusedIdx
                    val cardShape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = cardShape,
                        color = when {
                            isFocused -> colors.secondaryContainer
                            item.checked -> colors.surfaceContainerHigh
                            else -> colors.surfaceContainerLow
                        },
                        border = when {
                            isFocused -> BorderStroke(2.dp, colors.primary)
                            item.checked -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                            else -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.3f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable {
                                focusedIdx = idx
                                item.onToggle(!item.checked)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(item.titleRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
                                val useMarquee = isFocused && animationsEnabled
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (useMarquee) {
                                                Modifier.basicMarquee(
                                                    iterations = Int.MAX_VALUE,
                                                    initialDelayMillis = 700,
                                                    repeatDelayMillis = 1200,
                                                    velocity = 32.dp
                                                )
                                            } else Modifier
                                        )
                                ) {
                                    Text(
                                        text = stringResource(item.subtitleRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFocused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = if (useMarquee) TextOverflow.Clip else TextOverflow.Ellipsis,
                                        modifier = if (useMarquee) {
                                            Modifier.graphicsLayer {
                                                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                                            }
                                        } else {
                                            Modifier.fillMaxWidth()
                                        }
                                    )
                                }
                            }
                            Switch(
                                checked = item.checked,
                                onCheckedChange = {
                                    focusedIdx = idx
                                    item.onToggle(it)
                                }
                            )
                        }
                    }
                }
            }
        },
        footer = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = CircleShape
            ) {
                Text(stringResource(R.string.action_close), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

