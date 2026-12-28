package com.pocketlauncher.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.pocketlauncher.R
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.games.GameHubWelcomeTour
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsGameHubPage(
    context: Context,
    prefs: LauncherPrefs
) {
    val scope = rememberCoroutineScope()
    val libraryState by GameLibraryRepository.state.collectAsState()
    val scrapeProgress by GameScraper.progress.collectAsState()
    val installedApps by AppRepository.apps.collectAsState()
    var appPickerSystem by remember { mutableStateOf<GameSystem?>(null) }
    var showTourDialog by remember { mutableStateOf(false) }

    var raUser by remember(prefs.gameHubRaUsername) { mutableStateOf(prefs.gameHubRaUsername ?: "") }
    var raKey by remember(prefs.gameHubRaApiKey) { mutableStateOf(prefs.gameHubRaApiKey ?: "") }
    var ssUser by remember(prefs.gameHubScreenScraperUser) { mutableStateOf(prefs.gameHubScreenScraperUser ?: "") }
    var ssPass by remember(prefs.gameHubScreenScraperPassword) { mutableStateOf(prefs.gameHubScreenScraperPassword ?: "") }

    LaunchedEffect(Unit) {
        GameLibraryRepository.loadCacheIfNeeded(context)
    }

    val romsPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubRomsTreeUri(context, uri.toString())
            scope.launch { GameLibraryRepository.rescan(context) }
        }
    }

    val dataPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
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

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            LauncherSettings.setGameHubMediaTreeUri(context, uri.toString())
            scope.launch { GameLibraryRepository.rescan(context) }
        }
    }

    val defaultDataPath = remember { GameHubStorage.defaultDisplayPath(context) }
    val currentDataPath = remember(prefs.gameHubDataTreeUri, defaultDataPath) {
        GameHubStorage.formatDisplayPath(defaultDataPath, prefs.gameHubDataTreeUri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Master toggle card
        SettingsCard {
            SwitchRow(
                title = stringResource(R.string.settings_pocket_hub_enable),
                subtitle = stringResource(R.string.settings_pocket_hub_enable_sub),
                checked = prefs.gameHubEnabled,
                onCheckedChange = { LauncherSettings.setGameHubEnabled(context, it) }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (prefs.gameHubEnabled) 1f else 0.40f)
                .then(
                    if (!prefs.gameHubEnabled) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    } else Modifier
                )
        ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Folders & Storage card
        SettingsCard {
            Text(
                text = stringResource(R.string.settings_game_hub_folders_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            GameHubFolderRow(
                title = stringResource(R.string.settings_game_hub_roms_folder),
                subtitle = prefs.gameHubRomsTreeUri?.let { GameHubStorage.formatDisplayPath("", it) }
                    ?: stringResource(R.string.settings_game_hub_roms_folder_sub),
                hasSelection = prefs.gameHubRomsTreeUri != null,
                onPick = { romsPickerLauncher.launch(null) },
                onClear = {
                    LauncherSettings.setGameHubRomsTreeUri(context, null)
                    scope.launch { GameLibraryRepository.rescan(context) }
                }
            )
            SectionDivider()
            GameHubFolderRow(
                title = stringResource(R.string.settings_game_hub_data_folder),
                subtitle = if (prefs.gameHubDataTreeUri == null) {
                    stringResource(R.string.settings_game_hub_data_folder_default, defaultDataPath)
                } else {
                    currentDataPath
                },
                hasSelection = prefs.gameHubDataTreeUri != null,
                clearIcon = Icons.Rounded.Restore,
                onPick = { dataPickerLauncher.launch(null) },
                onClear = {
                    LauncherSettings.setGameHubDataTreeUri(context, null)
                    scope.launch { GameLibraryRepository.rescan(context) }
                }
            )
            SectionDivider()
            GameHubFolderRow(
                title = stringResource(R.string.settings_game_hub_media_folder),
                subtitle = prefs.gameHubMediaTreeUri?.let { GameHubStorage.formatDisplayPath("", it) }
                    ?: stringResource(R.string.settings_game_hub_media_folder_sub),
                hasSelection = prefs.gameHubMediaTreeUri != null,
                onPick = { mediaPickerLauncher.launch(null) },
                onClear = {
                    LauncherSettings.setGameHubMediaTreeUri(context, null)
                    scope.launch { GameLibraryRepository.rescan(context) }
                }
            )
        }

        val detectedSystems = remember(libraryState.games) {
            libraryState.games
                .map { it.systemId }
                .distinct()
                .mapNotNull { GameSystem.fromId(it) }
                .filter { it != GameSystem.ANDROID }
        }

        // Library scan & Setup Tour card
        SettingsCard {
            val triggerScan = {
                if (!libraryState.isScanning) {
                    scope.launch { GameLibraryRepository.rescan(context) }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .settingsFocusable(onActivate = triggerScan)
                    .clickable(enabled = !libraryState.isScanning, onClick = triggerScan)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_game_hub_library_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val systemCount = libraryState.games.map { it.systemId }.distinct().size
                    Text(
                        text = stringResource(
                            R.string.settings_game_hub_library_summary,
                            libraryState.games.size,
                            systemCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = triggerScan,
                    enabled = !libraryState.isScanning
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        stringResource(
                            if (libraryState.isScanning) R.string.settings_game_hub_scanning
                            else R.string.settings_game_hub_scan_now
                        )
                    )
                }
            }
            if (libraryState.isScanning) {
                Spacer(Modifier.height(6.dp))
                val currentSys = libraryState.scanCurrentSystem
                if (!currentSys.isNullOrBlank()) {
                    Text(
                        text = stringResource(
                            R.string.game_hub_scanning_system,
                            currentSys,
                            libraryState.scannedGamesCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                }
                if (libraryState.totalSystemFolders > 0) {
                    LinearWavyProgressIndicator(
                        progress = {
                            (libraryState.scannedSystems.size.toFloat() / libraryState.totalSystemFolders.toFloat())
                                .coerceIn(0.05f, 1f)
                        },
                        wavelength = 36.dp,
                        amplitude = { 0.55f },
                        waveSpeed = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearWavyProgressIndicator(
                        wavelength = 36.dp,
                        amplitude = 0.55f,
                        waveSpeed = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            SectionDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .settingsFocusable(onActivate = { showTourDialog = true })
                    .clickable { showTourDialog = true }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.game_hub_tour_relaunch),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.game_hub_tour_relaunch_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { showTourDialog = true }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.game_hub_tour_start_setup))
                }
            }
        }

        // Scraper & ScreenScraper card
        SettingsCard {
            Text(
                text = stringResource(R.string.settings_game_hub_scraper_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Text(
                text = stringResource(R.string.settings_game_hub_scraper_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = ssUser,
                    onValueChange = { ssUser = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_game_hub_ss_user)) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ssPass,
                    onValueChange = { ssPass = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_game_hub_ss_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = {
                        LauncherSettings.setGameHubScreenScraperCredentials(context, ssUser, ssPass)
                        Toast.makeText(context, context.getString(R.string.settings_game_hub_credentials_saved), Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
                if (detectedSystems.isNotEmpty()) {
                    var scrapeMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Button(
                            enabled = scrapeProgress?.active != true,
                            onClick = { scrapeMenuExpanded = true }
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_game_hub_scrape_system))
                        }
                        DropdownMenu(
                            expanded = scrapeMenuExpanded,
                            onDismissRequest = { scrapeMenuExpanded = false }
                        ) {
                            detectedSystems.forEach { sys ->
                                DropdownMenuItem(
                                    text = { Text(sys.displayName) },
                                    onClick = {
                                        scrapeMenuExpanded = false
                                        scope.launch {
                                            val count = GameScraper.scrapeSystem(context, sys.id)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.settings_game_hub_scrape_system_done, count, sys.displayName),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
            val activeScrape = scrapeProgress
            if (activeScrape != null && activeScrape.active) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.settings_game_hub_scraping_progress,
                            activeScrape.completed + 1,
                            activeScrape.total.coerceAtLeast(1),
                            activeScrape.currentTitle
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { GameScraper.cancelActiveScrape() }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
                LinearWavyProgressIndicator(
                    progress = {
                        if (activeScrape.total > 0) activeScrape.completed.toFloat() / activeScrape.total.toFloat()
                        else 0f
                    },
                    wavelength = 36.dp,
                    amplitude = { 0.55f },
                    waveSpeed = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // RetroAchievements card
        SettingsCard {
            Text(
                text = stringResource(R.string.game_hub_ra_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
            Text(
                text = stringResource(R.string.settings_game_hub_ra_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = raUser,
                    onValueChange = { raUser = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_game_hub_ra_user)) },
                    modifier = Modifier.weight(1f)
                )
                val clipboard = LocalClipboardManager.current
                OutlinedTextField(
                    value = raKey,
                    onValueChange = { raKey = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_game_hub_ra_key)) },
                    visualTransformation = PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = {
                            clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let {
                                raKey = it
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.game_hub_paste_key),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        LauncherSettings.setGameHubRetroAchievementsCredentials(context, raUser, raKey)
                        Toast.makeText(context, context.getString(R.string.settings_game_hub_credentials_saved), Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
                TextButton(
                    onClick = {
                        GameLibraryRepository.markAwaitingExternalReturn()
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(RetroAchievementsService.CONTROL_PANEL_URL))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_game_hub_ra_get_key))
                }
            }
        }

        // Emulators per system card
        if (detectedSystems.isNotEmpty()) {
            SettingsCard {
                Text(
                    text = stringResource(R.string.settings_game_hub_emulators_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
                detectedSystems.forEachIndexed { idx, system ->
                    if (idx > 0) SectionDivider()
                    val installed = remember(system.id) {
                        EmulatorCatalog.getInstalledEmulatorsForSystem(context, system.id)
                    }
                    val cores = remember(system.id) { EmulatorCatalog.retroArchCoresForSystem(system.id) }
                    val selectedPkg = prefs.gameHubSystemEmulators[system.id]
                    val resolvedPkg = selectedPkg ?: installed.firstOrNull()?.packageName
                    val selectedCore = prefs.gameHubRetroArchCores[system.id]
                    val customAppLabel = remember(selectedPkg, installedApps) {
                        if (selectedPkg == null) null
                        else installedApps.firstOrNull { it.packageName == selectedPkg }?.label
                            ?: runCatching {
                                val ai = context.packageManager.getApplicationInfo(selectedPkg, 0)
                                context.packageManager.getApplicationLabel(ai).toString()
                            }.getOrNull()
                    }
                    val coreSuffix = if (resolvedPkg?.startsWith("com.retroarch") == true && selectedCore != null) {
                        cores.firstOrNull { it.fileName == selectedCore }?.label?.let { " · $it" } ?: ""
                    } else ""
                    val selectedLabel = (
                        installed.firstOrNull { it.packageName == selectedPkg }?.definition?.displayName?.plus(coreSuffix)
                            ?: customAppLabel?.plus(coreSuffix)
                            ?: installed.firstOrNull()?.let {
                                stringResource(R.string.settings_game_hub_emulator_auto, it.definition.displayName)
                            }
                            ?: stringResource(R.string.settings_game_hub_emulator_none)
                        )
                    var menuExpanded by remember { mutableStateOf(false) }

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .settingsFocusable(onActivate = { menuExpanded = true })
                                .clickable { menuExpanded = true }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GameSystemBadge(system = system, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = system.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = selectedLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            if (installed.isNotEmpty()) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                                    },
                                    text = { Text(stringResource(R.string.settings_game_hub_emulator_auto_label)) },
                                    onClick = {
                                        LauncherSettings.setGameHubSystemEmulator(context, system.id, null)
                                        LauncherSettings.setGameHubRetroArchCore(context, system.id, null)
                                        menuExpanded = false
                                    }
                                )
                                installed.forEach { emu ->
                                    if (emu.packageName.startsWith("com.retroarch") && cores.isNotEmpty()) {
                                        cores.forEach { core ->
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    AppPackageIcon(packageName = emu.packageName, size = 22.dp)
                                                },
                                                text = { Text("${emu.definition.displayName} · ${core.label}") },
                                                onClick = {
                                                    LauncherSettings.setGameHubSystemEmulator(context, system.id, emu.packageName)
                                                    LauncherSettings.setGameHubRetroArchCore(context, system.id, core.fileName)
                                                    menuExpanded = false
                                                }
                                            )
                                        }
                                    } else {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                AppPackageIcon(packageName = emu.packageName, size = 22.dp)
                                            },
                                            text = { Text(emu.definition.displayName) },
                                            onClick = {
                                                LauncherSettings.setGameHubSystemEmulator(context, system.id, emu.packageName)
                                                LauncherSettings.setGameHubRetroArchCore(context, system.id, null)
                                                menuExpanded = false
                                            }
                                        )
                                    }
                                }
                                HorizontalDivider()
                            }
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(20.dp))
                                },
                                text = { Text(stringResource(R.string.settings_game_hub_choose_app)) },
                                onClick = {
                                    menuExpanded = false
                                    appPickerSystem = system
                                }
                            )
                        }
                    }
                }
            }

            var showDeleteAllDialog by remember { mutableStateOf(false) }
            var isDeletingAll by remember { mutableStateOf(false) }
            SettingsCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_game_hub_maintenance_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(R.string.settings_game_hub_delete_all_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showDeleteAllDialog = true },
                        enabled = !isDeletingAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsFocusable(onActivate = { if (!isDeletingAll) showDeleteAllDialog = true })
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_game_hub_delete_all_title),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (showDeleteAllDialog) {
                val dialogFocus = remember { FocusRequester() }
                var confirmFocused by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    runCatching { dialogFocus.requestFocus() }
                }
                CompactDialog(
                    onDismissRequest = { if (!isDeletingAll) showDeleteAllDialog = false },
                    modifier = Modifier
                        .focusRequester(dialogFocus)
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
                                    if (!isDeletingAll) {
                                        if (confirmFocused) {
                                            scope.launch {
                                                isDeletingAll = true
                                                GameLibraryRepository.deleteAllPocketHubData(context)
                                                isDeletingAll = false
                                                showDeleteAllDialog = false
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.settings_game_hub_delete_all_done),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        } else {
                                            showDeleteAllDialog = false
                                        }
                                    }
                                    true
                                }
                                android.view.KeyEvent.KEYCODE_BUTTON_B,
                                android.view.KeyEvent.KEYCODE_BACK -> {
                                    if (!isDeletingAll) showDeleteAllDialog = false
                                    true
                                }
                                else -> false
                            }
                        }
                        .focusable(),
                    title = {
                        Text(
                            text = stringResource(R.string.settings_game_hub_delete_all_confirm_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    content = {
                        Text(
                            text = stringResource(R.string.settings_game_hub_delete_all_confirm_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    footer = {
                        CompactDialogButton(
                            onClick = { if (!isDeletingAll) showDeleteAllDialog = false },
                            modifier = if (!confirmFocused) {
                                Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(999.dp)
                                )
                            } else Modifier
                        ) {
                            Text(stringResource(android.R.string.cancel))
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (!isDeletingAll) {
                                    scope.launch {
                                        isDeletingAll = true
                                        GameLibraryRepository.deleteAllPocketHubData(context)
                                        isDeletingAll = false
                                        showDeleteAllDialog = false
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.settings_game_hub_delete_all_done),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            enabled = !isDeletingAll,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            border = if (confirmFocused) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                            } else null
                        ) {
                            Text(stringResource(R.string.settings_game_hub_delete_all_confirm_btn))
                        }
                    }
                )
            }
        }
        }
        }
    }

    if (showTourDialog) {
        GameHubWelcomeTour(
            prefs = prefs,
            isDualScreenActive = prefs.isDualScreenActive(),
            onFinish = {
                showTourDialog = false
                LauncherSettings.setGameHubTourCompleted(context, true)
            }
        )
    }

    appPickerSystem?.let { targetSystem ->
        val distinctApps = remember(installedApps) {
            installedApps.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
        }
        val listState = rememberLazyListState()
        val dialogFocus = remember { FocusRequester() }
        var selectedIdx by remember(targetSystem.id, distinctApps) {
            val existing = prefs.gameHubSystemEmulators[targetSystem.id]
            mutableIntStateOf(distinctApps.indexOfFirst { it.packageName == existing }.coerceAtLeast(0))
        }
        LaunchedEffect(targetSystem.id) {
            runCatching { dialogFocus.requestFocus() }
            if (selectedIdx > 0) listState.scrollToItem(selectedIdx)
        }
        CompactDialog(
            onDismissRequest = { appPickerSystem = null },
            modifier = Modifier
                .focusRequester(dialogFocus)
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (native.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    when (native.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                            if (distinctApps.isNotEmpty() && selectedIdx > 0) {
                                selectedIdx--
                                scope.launch { listState.animateScrollToItem(selectedIdx) }
                            }
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (distinctApps.isNotEmpty() && selectedIdx < distinctApps.lastIndex) {
                                selectedIdx++
                                scope.launch { listState.animateScrollToItem(selectedIdx) }
                            }
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_A,
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER -> {
                            distinctApps.getOrNull(selectedIdx)?.let { app ->
                                LauncherSettings.setGameHubSystemEmulator(context, targetSystem.id, app.packageName)
                                LauncherSettings.setGameHubRetroArchCore(context, targetSystem.id, null)
                                appPickerSystem = null
                            }
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_B,
                        android.view.KeyEvent.KEYCODE_BACK -> {
                            appPickerSystem = null
                            true
                        }
                        else -> false
                    }
                }
                .focusable(),
            title = {
                Text(
                    text = stringResource(R.string.settings_game_hub_pick_app_title, targetSystem.displayName),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)
                ) {
                    itemsIndexed(distinctApps, key = { _, it -> it.packageName }) { idx, app ->
                        val focused = idx == selectedIdx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (focused) {
                                        Modifier
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                    } else Modifier
                                )
                                .clickable {
                                    LauncherSettings.setGameHubSystemEmulator(context, targetSystem.id, app.packageName)
                                    LauncherSettings.setGameHubRetroArchCore(context, targetSystem.id, null)
                                    appPickerSystem = null
                                }
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppPackageIcon(packageName = app.packageName, size = 28.dp)
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (focused) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            footer = {
                CompactDialogButton(onClick = { appPickerSystem = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun GameSystemBadge(system: GameSystem, size: Dp) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.secondaryContainer,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = system.shortCode,
                fontSize = if (system.shortCode.length >= 4) 9.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AppPackageIcon(packageName: String, size: Dp) {
    val context = LocalContext.current
    val cacheKey = "pkg_icon:$packageName"
    var bitmap by remember(packageName) {
        mutableStateOf(com.pocketlauncher.ui.games.GameArtCache.get(cacheKey))
    }
    LaunchedEffect(packageName) {
        if (bitmap == null) {
            val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
                }.getOrNull()
            }
            if (loaded != null) {
                com.pocketlauncher.ui.games.GameArtCache.put(cacheKey, loaded)
                bitmap = loaded
            }
        }
    }
    val img = bitmap
    if (img != null) {
        Image(
            bitmap = img,
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(7.dp))
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size)
        )
    }
}

@Composable
private fun GameHubFolderRow(
    title: String,
    subtitle: String,
    hasSelection: Boolean,
    clearIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Close,
    onPick: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .settingsFocusable(onActivate = onPick)
            .clickable(onClick = onPick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (hasSelection) {
                IconButton(onClick = onClear, modifier = Modifier.size(34.dp)) {
                    Icon(clearIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            OutlinedButton(onClick = onPick) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.settings_game_hub_choose))
            }
        }
    }
}
