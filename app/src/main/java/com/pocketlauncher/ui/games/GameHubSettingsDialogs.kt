package com.pocketlauncher.ui.games

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
    showSsCredsDialog: Boolean,
    onDismissSsCredsDialog: () -> Unit,
    showRaCredsDialog: Boolean,
    onDismissRaCredsDialog: () -> Unit,
    newCollectionDialog: Boolean,
    onDismissNewCollectionDialog: () -> Unit,
    renameCollectionTarget: GameCollection?,
    onDismissRenameCollection: () -> Unit
) {
    if (showBgSourcePickerDialog) {
        val cur = currentBgSource()
        val options = remember(cur) {
            listOf(
                ControllerPickerOption("SOLID", context.getString(R.string.pocket_hub_bg_source_solid), cur == "SOLID"),
                ControllerPickerOption("AMOLED", context.getString(R.string.pocket_hub_bg_source_amoled), cur == "AMOLED"),
                ControllerPickerOption("THEME", context.getString(R.string.pocket_hub_bg_source_theme), cur == "THEME"),
                ControllerPickerOption("GAME_ART", context.getString(R.string.pocket_hub_bg_source_game_art), cur == "GAME_ART"),
                ControllerPickerOption("LAUNCHER", context.getString(R.string.pocket_hub_bg_source_launcher), cur == "LAUNCHER")
            )
        }
        ControllerPickerDialog(
            title = stringResource(R.string.pocket_hub_bg_source_title),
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
                ControllerPickerOption(value = v.id, label = v.displayName, selected = sel)
            }
        }
        ControllerPickerDialog(
            title = stringResource(R.string.pocket_hub_theme_bg_variant),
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
        val installed = remember(system.id) { EmulatorCatalog.getInstalledEmulatorsForSystem(context, system.id) }
        val cores = remember(system.id) { EmulatorCatalog.retroArchCoresForSystem(system.id) }
        val selectedPkg = prefs.gameHubSystemEmulators[system.id]
        val selectedCore = prefs.gameHubRetroArchCores[system.id]
        val options = remember(system.id, installed, cores, selectedPkg, selectedCore) {
            buildList<ControllerPickerOption<Pair<String?, String?>>> {
                add(
                    ControllerPickerOption(
                        null to null,
                        context.getString(R.string.settings_game_hub_emulator_auto_label),
                        selectedPkg == null
                    )
                )
                installed.forEach { emu ->
                    if (emu.packageName.startsWith("com.retroarch") && cores.isNotEmpty()) {
                        cores.forEach { core ->
                            add(
                                ControllerPickerOption(
                                    emu.packageName to core.fileName,
                                    "${emu.definition.displayName} · ${core.label}",
                                    selectedPkg == emu.packageName && selectedCore == core.fileName
                                )
                            )
                        }
                    } else {
                        add(
                            ControllerPickerOption(
                                emu.packageName to null,
                                emu.definition.displayName,
                                selectedPkg == emu.packageName
                            )
                        )
                    }
                }
            }
        }
        ControllerPickerDialog(
            title = stringResource(R.string.settings_game_hub_pick_app_title, system.displayName),
            options = options,
            onSelect = { (pkg, core) ->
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

    if (showSsCredsDialog) {
        var user by remember { mutableStateOf(prefs.gameHubScreenScraperUser ?: "") }
        var pass by remember { mutableStateOf(prefs.gameHubScreenScraperPassword ?: "") }
        HubFormDialog(
            title = stringResource(R.string.settings_game_hub_scraper_section),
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
        scope.launch {
            val count = GameScraper.scrapeSystems(context, ids, onlyMissing = onlyMissing)
            Toast.makeText(
                context,
                context.getString(R.string.settings_game_hub_scrape_system_done, count, label),
                Toast.LENGTH_SHORT
            ).show()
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
        maxWidth = 330.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        if (onlyMissing) R.string.game_hub_scrape_missing
                        else R.string.pocket_hub_scrape_select_systems
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.pocket_hub_scrape_selected_count, selectedIds.size, detectedSystems.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        },
        content = {
            LazyColumn(
                state = pickerListState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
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
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (focused) colors.secondaryContainer else Color.Transparent)
                            .clickable {
                                focusedSysIdx = idx
                                selectedIds = if (checked) selectedIds - sys.id else selectedIds + sys.id
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                focusedSysIdx = idx
                                selectedIds = if (it) selectedIds + sys.id else selectedIds - sys.id
                            }
                        )
                        Text(
                            text = sys.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = { toggleAll() }) {
                Text(stringResource(if (allSelected) R.string.pocket_hub_select_none else R.string.pocket_hub_select_all))
            }
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
            CompactDialogButton(
                enabled = selectedIds.isNotEmpty(),
                onClick = { launchSelectedScrape() }
            ) {
                Text(stringResource(R.string.pocket_hub_start_scrape, selectedIds.size))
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
    val listState = rememberLazyListState()
    val focusReq = remember { FocusRequester() }
    val nativeLabel = stringResource(R.string.pocket_hub_theme_native)

    // null represents the built-in native theme
    val entries = remember(availableThemes) { listOf<String?>(null) + availableThemes }
    var focusedIdx by remember(entries, selectedTheme) {
        val idx = if (selectedTheme.isNullOrBlank()) 0
        else entries.indexOfFirst { it.equals(selectedTheme, ignoreCase = true) }.coerceAtLeast(0)
        mutableIntStateOf(idx)
    }
    val safeFocus = focusedIdx.coerceIn(0, (entries.lastIndex).coerceAtLeast(0))
    if (safeFocus != focusedIdx) focusedIdx = safeFocus

    val focusedTheme = entries.getOrNull(safeFocus)
    val canDeleteFocused = focusedTheme != null && focusedTheme in importedThemes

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
                    val isNative = themeName == null
                    val isSelected = if (isNative) selectedTheme.isNullOrBlank()
                    else selectedTheme.equals(themeName, ignoreCase = true)
                    val isFocused = idx == safeFocus
                    val isDeletable = themeName != null && themeName in importedThemes
                    val rowShape = RoundedCornerShape(12.dp)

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
                                imageVector = if (isNative) Icons.Rounded.AutoAwesome else Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = themeName ?: nativeLabel,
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
