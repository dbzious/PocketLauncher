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
    scrapePickerOnlyMissing: Boolean?,
    onDismissScrapePicker: () -> Unit,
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
    showHiddenGamesDialog: Boolean,
    onDismissHiddenGamesDialog: () -> Unit,
    showHiddenSystemsDialog: Boolean,
    onDismissHiddenSystemsDialog: () -> Unit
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

    scrapePickerOnlyMissing?.let { onlyMissing ->
        ScrapeSystemsPickerDialog(
            context = context,
            scope = scope,
            detectedSystems = detectedSystems,
            onlyMissing = onlyMissing,
            onDismiss = onDismissScrapePicker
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

    if (showHiddenGamesDialog) {
        HiddenGamesDialog(
            context = context,
            onDismiss = onDismissHiddenGamesDialog
        )
    }

    if (showHiddenSystemsDialog) {
        HiddenSystemsDialog(
            context = context,
            hiddenSystemKeys = prefs.gameHubHiddenSystems,
            onDismiss = onDismissHiddenSystemsDialog
        )
    }
}

@Composable
private fun ScrapeSystemsPickerDialog(
    context: Context,
    scope: CoroutineScope,
    detectedSystems: List<GameSystem>,
    onlyMissing: Boolean,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var selectedIds by remember(detectedSystems) { mutableStateOf(detectedSystems.map { it.id }.toSet()) }
    var focusedSysIdx by remember(detectedSystems) { mutableIntStateOf(0) }
    val pickerListState = rememberLazyListState()
    val focusReq = remember { FocusRequester() }
    val allSelected = selectedIds.size == detectedSystems.size

    fun toggleFocused() {
        detectedSystems.getOrNull(focusedSysIdx)?.let { sys ->
            selectedIds = if (sys.id in selectedIds) selectedIds - sys.id else selectedIds + sys.id
        }
    }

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
                focusedSysIdx = (focusedSysIdx - 1).coerceAtLeast(0)
                true
            }
            GamepadAction.DPAD_DOWN -> {
                focusedSysIdx = (focusedSysIdx + 1).coerceAtMost((detectedSystems.lastIndex).coerceAtLeast(0))
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                toggleFocused()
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
    LaunchedEffect(focusedSysIdx) {
        if (detectedSystems.isNotEmpty()) {
            pickerListState.animateScrollToItem((focusedSysIdx - 1).coerceAtLeast(0))
        }
    }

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
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (onlyMissing) R.string.game_hub_scrape_missing
                            else R.string.pocket_hub_scrape_select_systems
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.pocket_hub_scrape_selected_count, selectedIds.size, detectedSystems.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { toggleAll() }
                ) {
                    Text(
                        text = stringResource(if (allSelected) R.string.pocket_hub_select_none else R.string.pocket_hub_select_all),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        },
        content = {
            LazyColumn(
                state = pickerListState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 290.dp)
                    .verticalFade(pickerListState)
                    .focusRequester(focusReq)
                    .onPreviewKeyEvent { keyEvent ->
                        val native = keyEvent.nativeKeyEvent
                        val isDown = native.action == android.view.KeyEvent.ACTION_DOWN
                        val isUp = native.action == android.view.KeyEvent.ACTION_UP
                        when (native.keyCode) {
                            android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                                if (isDown) focusedSysIdx = (focusedSysIdx - 1).coerceAtLeast(0)
                                true
                            }
                            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                                if (isDown) focusedSysIdx = (focusedSysIdx + 1).coerceAtMost((detectedSystems.lastIndex).coerceAtLeast(0))
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BUTTON_A,
                            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                            android.view.KeyEvent.KEYCODE_ENTER -> {
                                if (isUp) toggleFocused()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BUTTON_X -> {
                                if (isUp) toggleAll()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BUTTON_START -> {
                                if (isUp && selectedIds.isNotEmpty()) launchSelectedScrape()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BUTTON_B,
                            android.view.KeyEvent.KEYCODE_BACK -> {
                                if (isUp) onDismiss()
                                true
                            }
                            else -> false
                        }
                    }
                    .focusable()
            ) {
                itemsIndexed(detectedSystems, key = { _, s -> s.id }) { idx, sys ->
                    val checked = sys.id in selectedIds
                    val focused = idx == focusedSysIdx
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
                                focusedSysIdx = idx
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
                            Text(
                                text = sys.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (checked || focused) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    focusedSysIdx = idx
                                    selectedIds = if (it) selectedIds + sys.id else selectedIds - sys.id
                                }
                            )
                        }
                    }
                }
            }
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Button(
                enabled = selectedIds.isNotEmpty(),
                onClick = { launchSelectedScrape() },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.pocket_hub_start_scrape, selectedIds.size), fontWeight = FontWeight.SemiBold)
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

@Composable
internal fun ConfirmDeleteVideosDialog(
    context: Context,
    plan: GameHubStorage.VideoCleanupPlan,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var confirmFocused by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val formattedSize = remember(plan.totalBytes) {
        android.text.format.Formatter.formatShortFileSize(context, plan.totalBytes)
    }

    fun executeDelete() {
        if (isDeleting) return
        isDeleting = true
        onConfirm()
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_LEFT,
            GamepadAction.DPAD_RIGHT -> {
                confirmFocused = !confirmFocused
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (confirmFocused) executeDelete() else onDismiss()
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 380.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.pocket_hub_delete_videos_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.pocket_hub_delete_videos_confirm_summary,
                        plan.totalFiles,
                        formattedSize
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.pocket_hub_delete_videos_confirm_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        },
        footer = {
            OutlinedButton(
                onClick = { if (!isDeleting) onDismiss() },
                shape = CircleShape,
                border = if (!confirmFocused) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { executeDelete() },
                enabled = !isDeleting,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                ),
                border = if (confirmFocused) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(stringResource(R.string.pocket_hub_delete_videos_confirm_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun ConfirmCleanOrphansDialog(
    context: Context,
    plan: GameHubStorage.OrphanCleanupPlan,
    onDismiss: () -> Unit,
    onConfirm: (backupToDeleted: Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var backupToDeleted by remember { mutableStateOf(true) }
    // focusZone: 0 = backup toggle, 1 = cancel button, 2 = confirm button
    var focusZone by remember { mutableIntStateOf(2) }
    var isExecuting by remember { mutableStateOf(false) }
    val formattedSize = remember(plan.totalBytes) {
        android.text.format.Formatter.formatShortFileSize(context, plan.totalBytes)
    }

    fun triggerConfirm() {
        if (isExecuting) return
        isExecuting = true
        onConfirm(backupToDeleted)
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                focusZone = 0
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (focusZone == 0) focusZone = 2
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (focusZone == 2) focusZone = 1
                else if (focusZone == 1) focusZone = 2
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (focusZone == 1) focusZone = 2
                else if (focusZone == 2) focusZone = 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                when (focusZone) {
                    0 -> backupToDeleted = !backupToDeleted
                    1 -> onDismiss()
                    2 -> triggerConfirm()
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

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (backupToDeleted) colors.secondaryContainer else colors.errorContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = if (backupToDeleted) colors.onSecondaryContainer else colors.onErrorContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.pocket_hub_clean_orphans_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.pocket_hub_clean_orphans_confirm_summary,
                        plan.totalFiles,
                        formattedSize
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
                if (plan.totalEmptyDirs > 0 || plan.totalMetadataEntries > 0) {
                    val extras = buildList {
                        if (plan.totalEmptyDirs > 0) {
                            add(stringResource(R.string.pocket_hub_clean_orphans_empty_dirs_count, plan.totalEmptyDirs))
                        }
                        if (plan.totalMetadataEntries > 0) {
                            add(stringResource(R.string.pocket_hub_clean_orphans_metadata_count, plan.totalMetadataEntries))
                        }
                    }.joinToString(" · ")
                    Text(
                        text = extras,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = {
                        focusZone = 0
                        backupToDeleted = !backupToDeleted
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (focusZone == 0) colors.primaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerHigh,
                    border = if (focusZone == 0) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.pocket_hub_clean_orphans_backup_toggle_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.pocket_hub_clean_orphans_backup_toggle_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = backupToDeleted,
                            onCheckedChange = {
                                focusZone = 0
                                backupToDeleted = it
                            }
                        )
                    }
                }
            }
        },
        footer = {
            OutlinedButton(
                onClick = { if (!isExecuting) onDismiss() },
                shape = CircleShape,
                border = if (focusZone == 1) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { triggerConfirm() },
                enabled = !isExecuting,
                shape = CircleShape,
                colors = if (backupToDeleted) {
                    ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    )
                },
                border = if (focusZone == 2) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(
                    text = stringResource(
                        if (backupToDeleted) R.string.pocket_hub_clean_orphans_confirm_backup_btn
                        else R.string.pocket_hub_clean_orphans_confirm_delete_btn
                    ),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

internal enum class HubFolderResetTarget { ROMS, DATA, ESDE }

@Composable
internal fun ConfirmResetFolderDialog(
    target: HubFolderResetTarget,
    inlineOverlay: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var confirmFocused by remember { mutableStateOf(false) }

    val titleRes = when (target) {
        HubFolderResetTarget.ROMS -> R.string.pocket_hub_reset_folder_roms_title
        HubFolderResetTarget.DATA -> R.string.pocket_hub_reset_folder_data_title
        HubFolderResetTarget.ESDE -> R.string.pocket_hub_reset_folder_esde_title
    }
    val bodyRes = when (target) {
        HubFolderResetTarget.ROMS -> R.string.pocket_hub_reset_folder_roms_body
        HubFolderResetTarget.DATA -> R.string.pocket_hub_reset_folder_data_body
        HubFolderResetTarget.ESDE -> R.string.pocket_hub_reset_folder_esde_body
    }

    if (inlineOverlay) {
        RegisterHubModalGamepad(
            hints = remember {
                listOf(
                    GamepadHint(GamepadAction.DPAD_LEFT, R.string.gamepad_hint_navigate),
                    GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
                )
            }
        ) { action ->
            when (action) {
                GamepadAction.DPAD_LEFT,
                GamepadAction.DPAD_RIGHT -> {
                    confirmFocused = !confirmFocused
                    true
                }
                GamepadAction.ACTIVATE_PRIMARY -> {
                    if (confirmFocused) onConfirm() else onDismiss()
                    true
                }
                GamepadAction.BACK -> {
                    onDismiss()
                    true
                }
                else -> true
            }
        }
    }

    val dialogFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    if (!inlineOverlay) {
        LaunchedEffect(Unit) {
            runCatching { dialogFocus.requestFocus() }
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = inlineOverlay,
        maxWidth = 380.dp,
        modifier = if (!inlineOverlay) {
            Modifier
                .focusRequester(dialogFocus)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    when (native.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            confirmFocused = !confirmFocused
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_A,
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER -> {
                            if (confirmFocused) onConfirm() else onDismiss()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_B,
                        android.view.KeyEvent.KEYCODE_BACK -> {
                            onDismiss()
                            true
                        }
                        else -> false
                    }
                }
        } else Modifier,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Text(
                text = stringResource(bodyRes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                border = if (!confirmFocused) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                ),
                border = if (confirmFocused) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(stringResource(R.string.pocket_hub_reset_folder_confirm_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
internal fun HiddenGamesDialog(
    context: Context,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val libraryState by GameLibraryRepository.state.collectAsState()
    val hiddenIds by GameLibraryRepository.hiddenGameIds.collectAsState()
    val hiddenGames = remember(libraryState.games, hiddenIds) {
        libraryState.games
            .filter { it.id in hiddenIds }
            .sortedBy { it.cleanTitle.lowercase() }
    }
    LaunchedEffect(hiddenIds.isEmpty()) {
        if (hiddenIds.isEmpty()) onDismiss()
    }
    if (hiddenGames.isEmpty()) return

    var focusedIdx by remember(hiddenGames.size) { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (hiddenGames.lastIndex).coerceAtLeast(0))
    val listState = rememberLazyListState()
    LaunchedEffect(safeFocus) {
        if (hiddenGames.isNotEmpty()) listState.animateScrollToItem(safeFocus)
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.pocket_hub_unhide_one_hint),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                if (safeFocus > 0) focusedIdx = safeFocus - 1
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeFocus < hiddenGames.lastIndex) focusedIdx = safeFocus + 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                hiddenGames.getOrNull(safeFocus)?.let { GameLibraryRepository.unhideGame(context, it.id) }
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 340.dp,
        title = {
            Text(
                text = stringResource(R.string.pocket_hub_hidden_games_title, hiddenGames.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(hiddenGames, key = { _, g -> g.id }) { idx, game ->
                    val isFocused = idx == safeFocus
                    val sys = remember(game.systemId) { GameSystem.fromId(game.systemId) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isFocused) colors.secondaryContainer else Color.Transparent)
                            .clickable {
                                focusedIdx = idx
                                GameLibraryRepository.unhideGame(context, game.id)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.cleanTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sys?.displayName ?: game.systemId,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFocused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.pocket_hub_unhide_one_hint),
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
            Spacer(Modifier.width(6.dp))
            CompactDialogButton(
                onClick = {
                    GameLibraryRepository.unhideAllGames(context)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.pocket_hub_restore_all_btn))
            }
        }
    )
}

@Composable
internal fun HiddenSystemsDialog(
    context: Context,
    hiddenSystemKeys: Set<String>,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val hiddenEntries = remember(hiddenSystemKeys) {
        hiddenSystemKeys.map { key ->
            val sysId = key.removePrefix("sys:")
            val sys = GameSystem.fromId(sysId)
            val label = when (key) {
                GameHubCollection.All.key -> context.getString(R.string.game_hub_collection_all)
                GameHubCollection.Favorites.key -> context.getString(R.string.game_hub_collection_favorites)
                GameHubCollection.Recents.key -> context.getString(R.string.game_hub_collection_recents)
                else -> sys?.displayName ?: sysId
            }
            Triple(key, sys, label)
        }.sortedBy { it.third.lowercase() }
    }
    LaunchedEffect(hiddenSystemKeys.isEmpty()) {
        if (hiddenSystemKeys.isEmpty()) onDismiss()
    }
    if (hiddenEntries.isEmpty()) return

    var focusedIdx by remember(hiddenEntries.size) { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (hiddenEntries.lastIndex).coerceAtLeast(0))
    val listState = rememberLazyListState()
    LaunchedEffect(safeFocus) {
        if (hiddenEntries.isNotEmpty()) listState.animateScrollToItem(safeFocus)
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.pocket_hub_unhide_one_hint),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                if (safeFocus > 0) focusedIdx = safeFocus - 1
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeFocus < hiddenEntries.lastIndex) focusedIdx = safeFocus + 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                hiddenEntries.getOrNull(safeFocus)?.let { (key, _, _) ->
                    LauncherSettings.setGameHubSystemHidden(context, key, false)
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

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 340.dp,
        title = {
            Text(
                text = stringResource(R.string.pocket_hub_hidden_systems_title, hiddenEntries.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(hiddenEntries, key = { _, e -> e.first }) { idx, (key, sys, label) ->
                    val isFocused = idx == safeFocus
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isFocused) colors.secondaryContainer else Color.Transparent)
                            .clickable {
                                focusedIdx = idx
                                LauncherSettings.setGameHubSystemHidden(context, key, false)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (sys != null) {
                            GameSystemBadgeMini(system = sys, size = 28.dp, highlighted = isFocused)
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.pocket_hub_unhide_one_hint),
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
            Spacer(Modifier.width(6.dp))
            CompactDialogButton(
                onClick = {
                    LauncherSettings.restoreAllHiddenSystems(context)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.pocket_hub_restore_all_btn))
            }
        }
    )
}
