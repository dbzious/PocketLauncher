package com.pocketlauncher.ui.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.CustomEmulatorConfig
import com.pocketlauncher.ui.components.ExpressiveSegmentedControl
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.pocketlauncher.R
import com.pocketlauncher.data.AppRepository
import com.pocketlauncher.data.games.EmulatorCatalog
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed class EmulatorPickerItem(val key: String) {
    data class AutoOption(val label: String, val subtitle: String?, val selected: Boolean) : EmulatorPickerItem("auto")
    data class EmuOption(
        val packageName: String,
        val coreFileName: String?,
        val label: String,
        val selected: Boolean,
        val customConfig: CustomEmulatorConfig? = null
    ) : EmulatorPickerItem("emu_${packageName}_${coreFileName ?: "default"}")
    data class CustomRetroArchCore(val retroArchPackage: String) : EmulatorPickerItem("custom_ra_core")
    data object ConfigureCustomEmulator : EmulatorPickerItem("configure_custom_emu")
    data object ChooseInstalledApp : EmulatorPickerItem("choose_installed_app")
}

@Composable
internal fun EmulatorPickerDialog(
    title: String,
    system: GameSystem?,
    selectedPackage: String?,
    selectedCoreFileName: String? = null,
    includeRetroArchCores: Boolean = true,
    defaultOptionLabel: String = stringResource(R.string.settings_game_hub_emulator_auto_label),
    onSelect: (packageName: String?, coreFileName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val systemId = system?.id.orEmpty()
    val installed = remember(systemId, prefs.gameHubCustomEmulators) {
        if (systemId.isNotBlank()) EmulatorCatalog.getInstalledEmulatorsForSystem(context, systemId) else emptyList()
    }
    val cores = remember(systemId, includeRetroArchCores) {
        if (includeRetroArchCores && systemId.isNotBlank()) EmulatorCatalog.retroArchCoresForSystem(systemId) else emptyList()
    }
    val retroArchInstalledPkg = remember(installed) {
        installed.firstOrNull { it.packageName.startsWith("com.retroarch") }?.packageName
    }
    val autoResolvedSubtitle = remember(systemId, installed) {
        if (systemId.isNotBlank()) EmulatorCatalog.resolveAutoEmulatorLabel(context, systemId) else null
    }

    var pickingInstalledApp by remember { mutableStateOf(false) }
    var editingCustomCorePkg by remember { mutableStateOf<String?>(null) }
    var editingCustomEmulator by remember { mutableStateOf<CustomEmulatorConfig?>(null) }
    var creatingCustomEmulator by remember { mutableStateOf(false) }

    if (pickingInstalledApp) {
        InstalledAppPickerInlineDialog(
            title = title,
            selectedPackage = selectedPackage,
            onSelect = { pkg ->
                onSelect(pkg, null)
                pickingInstalledApp = false
            },
            onBack = { pickingInstalledApp = false }
        )
        return
    }

    editingCustomCorePkg?.let { raPkg ->
        CustomRetroArchCoreInlineDialog(
            initialCore = selectedCoreFileName.orEmpty(),
            onSave = { core ->
                editingCustomCorePkg = null
                onSelect(raPkg, core)
            },
            onBack = { editingCustomCorePkg = null }
        )
        return
    }

    if (creatingCustomEmulator || editingCustomEmulator != null) {
        CustomEmulatorEditorDialog(
            systemId = systemId,
            existing = editingCustomEmulator,
            onSave = { cfg ->
                LauncherSettings.upsertGameHubCustomEmulator(context, cfg)
                creatingCustomEmulator = false
                editingCustomEmulator = null
                onSelect(cfg.packageName, null)
            },
            onDelete = editingCustomEmulator?.let { existing ->
                {
                    LauncherSettings.removeGameHubCustomEmulator(context, existing.id)
                    editingCustomEmulator = null
                }
            },
            onBack = {
                creatingCustomEmulator = false
                editingCustomEmulator = null
            }
        )
        return
    }

    val customBadge = stringResource(R.string.pocket_hub_custom_emu_badge)
    val items = remember(
        installed,
        cores,
        selectedPackage,
        selectedCoreFileName,
        defaultOptionLabel,
        autoResolvedSubtitle,
        retroArchInstalledPkg,
        customBadge
    ) {
        buildList<EmulatorPickerItem> {
            add(
                EmulatorPickerItem.AutoOption(
                    label = defaultOptionLabel,
                    subtitle = autoResolvedSubtitle,
                    selected = selectedPackage == null
                )
            )
            installed.forEach { emu ->
                if (includeRetroArchCores && emu.packageName.startsWith("com.retroarch") && cores.isNotEmpty()) {
                    cores.forEach { core ->
                        add(
                            EmulatorPickerItem.EmuOption(
                                packageName = emu.packageName,
                                coreFileName = core.fileName,
                                label = EmulatorCatalog.formatRetroArchCoreLabel(core.label),
                                selected = selectedPackage == emu.packageName && selectedCoreFileName == core.fileName
                            )
                        )
                    }
                    // If user configured a custom RetroArch core not in the preset list, display it too
                    if (selectedPackage == emu.packageName &&
                        !selectedCoreFileName.isNullOrBlank() &&
                        cores.none { it.fileName == selectedCoreFileName }
                    ) {
                        add(
                            EmulatorPickerItem.EmuOption(
                                packageName = emu.packageName,
                                coreFileName = selectedCoreFileName,
                                label = EmulatorCatalog.formatRetroArchCoreLabel(
                                    selectedCoreFileName.removeSuffix("_libretro_android.so")
                                ),
                                selected = true
                            )
                        )
                    }
                } else {
                    val label = if (emu.customConfig != null) {
                        "${emu.definition.displayName} ($customBadge)"
                    } else {
                        emu.definition.displayName
                    }
                    add(
                        EmulatorPickerItem.EmuOption(
                            packageName = emu.packageName,
                            coreFileName = null,
                            label = label,
                            selected = selectedPackage == emu.packageName && selectedCoreFileName == null,
                            customConfig = emu.customConfig
                        )
                    )
                }
            }
            // If user previously chose a custom installed app not in EmulatorCatalog, show it too
            if (!selectedPackage.isNullOrBlank() && installed.none { it.packageName == selectedPackage }) {
                val appLabel = runCatching {
                    val ai = context.packageManager.getApplicationInfo(selectedPackage, 0)
                    context.packageManager.getApplicationLabel(ai).toString()
                }.getOrDefault(selectedPackage.substringAfterLast('.'))
                add(
                    EmulatorPickerItem.EmuOption(
                        packageName = selectedPackage,
                        coreFileName = null,
                        label = appLabel,
                        selected = true
                    )
                )
            }
            if (includeRetroArchCores && retroArchInstalledPkg != null) {
                add(EmulatorPickerItem.CustomRetroArchCore(retroArchInstalledPkg))
            }
            add(EmulatorPickerItem.ConfigureCustomEmulator)
            add(EmulatorPickerItem.ChooseInstalledApp)
        }
    }

    var focusedIdx by remember(items) {
        val selIdx = items.indexOfFirst {
            (it is EmulatorPickerItem.AutoOption && it.selected) ||
                (it is EmulatorPickerItem.EmuOption && it.selected)
        }.coerceAtLeast(0)
        mutableIntStateOf(selIdx)
    }
    val safeFocus = focusedIdx.coerceIn(0, (items.lastIndex).coerceAtLeast(0))
    val listState = rememberLazyListState()
    LaunchedEffect(safeFocus) {
        if (items.isNotEmpty()) listState.animateScrollToItem(safeFocus)
    }

    fun activate(item: EmulatorPickerItem) {
        when (item) {
            is EmulatorPickerItem.AutoOption -> onSelect(null, null)
            is EmulatorPickerItem.EmuOption -> onSelect(item.packageName, item.coreFileName)
            is EmulatorPickerItem.CustomRetroArchCore -> editingCustomCorePkg = item.retroArchPackage
            EmulatorPickerItem.ConfigureCustomEmulator -> creatingCustomEmulator = true
            EmulatorPickerItem.ChooseInstalledApp -> pickingInstalledApp = true
        }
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
                if (safeFocus > 0) focusedIdx = safeFocus - 1
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeFocus < items.lastIndex) focusedIdx = safeFocus + 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                items.getOrNull(safeFocus)?.let(::activate)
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(items, key = { _, it -> it.key }) { idx, item ->
                    val isFocused = idx == safeFocus
                    val bg = if (isFocused) colors.secondaryContainer else Color.Transparent
                    val fg = if (isFocused) colors.onSecondaryContainer else colors.onSurface
                    val subFg = if (isFocused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant

                    if (item is EmulatorPickerItem.CustomRetroArchCore ||
                        (item is EmulatorPickerItem.ConfigureCustomEmulator && items.none { it is EmulatorPickerItem.CustomRetroArchCore })
                    ) {
                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .clickable {
                                focusedIdx = idx
                                activate(item)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        when (item) {
                            is EmulatorPickerItem.AutoOption -> {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!item.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                RadioButton(selected = item.selected, onClick = { activate(item) })
                            }
                            is EmulatorPickerItem.EmuOption -> {
                                HubAppPackageIcon(packageName = item.packageName, size = 26.dp)
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.customConfig != null) {
                                    IconButton(
                                        onClick = { editingCustomEmulator = item.customConfig },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(R.string.pocket_hub_custom_emu_title),
                                            tint = subFg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                RadioButton(selected = item.selected, onClick = { activate(item) })
                            }
                            is EmulatorPickerItem.CustomRetroArchCore -> {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.pocket_hub_custom_core_option),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = subFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            EmulatorPickerItem.ConfigureCustomEmulator -> {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.pocket_hub_custom_emu_option),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = subFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            EmulatorPickerItem.ChooseInstalledApp -> {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_game_hub_choose_app),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = subFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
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
private fun InstalledAppPickerInlineDialog(
    title: String,
    selectedPackage: String?,
    onSelect: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val installedApps by AppRepository.apps.collectAsState()
    LaunchedEffect(Unit) {
        AppRepository.loadAppsIfNeeded(context)
    }
    val distinctApps = remember(installedApps) {
        installedApps.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }
    var focusedIdx by remember(distinctApps, selectedPackage) {
        mutableIntStateOf(distinctApps.indexOfFirst { it.packageName == selectedPackage }.coerceAtLeast(0))
    }
    val safeFocus = focusedIdx.coerceIn(0, (distinctApps.lastIndex).coerceAtLeast(0))
    val listState = rememberLazyListState()
    LaunchedEffect(safeFocus, distinctApps.size) {
        if (distinctApps.isNotEmpty()) listState.animateScrollToItem(safeFocus)
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                if (safeFocus > 0) focusedIdx = safeFocus - 1
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeFocus < distinctApps.lastIndex) focusedIdx = safeFocus + 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                distinctApps.getOrNull(safeFocus)?.let { onSelect(it.packageName) }
                true
            }
            GamepadAction.BACK -> {
                onBack()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onBack,
        inlineOverlay = true,
        maxWidth = 340.dp,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(distinctApps, key = { _, a -> a.packageName }) { idx, app ->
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
                                onSelect(app.packageName)
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        HubAppPackageIcon(packageName = app.packageName, size = 26.dp)
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onBack) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
internal fun HubAppPackageIcon(packageName: String, size: Dp) {
    val context = LocalContext.current
    val cacheKey = "pkg_icon:$packageName"
    var bitmap by remember(packageName) {
        mutableStateOf(GameArtCache.get(cacheKey))
    }
    LaunchedEffect(packageName) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
                }.getOrNull()
            }
            if (loaded != null) {
                GameArtCache.put(cacheKey, loaded)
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
private fun CustomRetroArchCoreInlineDialog(
    initialCore: String,
    onSave: (String) -> Unit,
    onBack: () -> Unit
) {
    var coreText by remember { mutableStateOf(initialCore) }
    val trimmed = coreText.trim()
    val valid = trimmed.isNotBlank() && !trimmed.contains('/') && !trimmed.contains('\\') && !trimmed.contains("..")

    RegisterHubModalGamepad(
        hints = remember { listOf(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)) }
    ) { action ->
        if (action == GamepadAction.BACK) {
            onBack()
            true
        } else false
    }

    CompactDialog(
        onDismissRequest = onBack,
        inlineOverlay = true,
        maxWidth = 340.dp,
        title = {
            Text(
                text = stringResource(R.string.pocket_hub_custom_core_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        content = {
            OutlinedTextField(
                value = coreText,
                onValueChange = { coreText = it },
                singleLine = true,
                label = { Text(stringResource(R.string.pocket_hub_custom_core_hint)) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        footer = {
            CompactDialogButton(onClick = onBack) {
                Text(stringResource(android.R.string.cancel))
            }
            CompactDialogButton(
                onClick = { if (valid) onSave(trimmed) },
                enabled = valid
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    )
}

@Composable
private fun CustomEmulatorEditorDialog(
    systemId: String,
    existing: CustomEmulatorConfig?,
    onSave: (CustomEmulatorConfig) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var displayName by remember { mutableStateOf(existing?.displayName.orEmpty()) }
    var packageName by remember { mutableStateOf(existing?.packageName.orEmpty()) }
    var activityName by remember { mutableStateOf(existing?.activityName.orEmpty()) }
    var action by remember { mutableStateOf(existing?.action ?: "ACTION_VIEW") }
    var extraKey by remember { mutableStateOf(existing?.extraKey.orEmpty()) }
    var useFilePath by remember { mutableStateOf(existing?.useFilePath ?: true) }
    var pickingApp by remember { mutableStateOf(false) }

    if (pickingApp) {
        InstalledAppPickerInlineDialog(
            title = stringResource(R.string.pocket_hub_custom_emu_pick_app),
            selectedPackage = packageName.takeIf { it.isNotBlank() },
            onSelect = { pkg ->
                packageName = pkg
                if (displayName.isBlank()) {
                    displayName = runCatching {
                        val ai = context.packageManager.getApplicationInfo(pkg, 0)
                        context.packageManager.getApplicationLabel(ai).toString()
                    }.getOrDefault(pkg.substringAfterLast('.'))
                }
                pickingApp = false
            },
            onBack = { pickingApp = false }
        )
        return
    }

    val canSave = packageName.trim().isNotBlank()

    RegisterHubModalGamepad(
        hints = remember { listOf(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back)) }
    ) { act ->
        if (act == GamepadAction.BACK) {
            onBack()
            true
        } else false
    }

    CompactDialog(
        onDismissRequest = onBack,
        inlineOverlay = true,
        maxWidth = 360.dp,
        title = {
            Text(
                text = stringResource(R.string.pocket_hub_custom_emu_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedButton(
                    onClick = { pickingApp = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.pocket_hub_custom_emu_pick_app))
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.pocket_hub_custom_emu_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.pocket_hub_custom_emu_package)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = activityName,
                    onValueChange = { activityName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.pocket_hub_custom_emu_activity)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.pocket_hub_custom_emu_action),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExpressiveSegmentedControl(
                    options = listOf("ACTION_VIEW" to "ACTION_VIEW", "ACTION_MAIN" to "ACTION_MAIN"),
                    selected = action,
                    onSelect = { action = it }
                )
                OutlinedTextField(
                    value = extraKey,
                    onValueChange = { extraKey = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.pocket_hub_custom_emu_extra_key)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.pocket_hub_custom_emu_pass_path),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = useFilePath, onCheckedChange = { useFilePath = it })
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        footer = {
            if (onDelete != null) {
                CompactDialogButton(onClick = onDelete) {
                    Text(
                        text = stringResource(R.string.pocket_hub_custom_emu_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            CompactDialogButton(onClick = onBack) {
                Text(stringResource(android.R.string.cancel))
            }
            CompactDialogButton(
                onClick = {
                    val pkg = packageName.trim()
                    val name = displayName.trim().ifBlank { pkg.substringAfterLast('.') }
                    val systems = existing?.supportedSystemIds
                        ?: if (systemId.isNotBlank()) setOf(systemId) else emptySet()
                    onSave(
                        CustomEmulatorConfig(
                            id = existing?.id ?: "emu_${System.currentTimeMillis()}",
                            displayName = name,
                            packageName = pkg,
                            activityName = activityName.trim().takeIf { it.isNotBlank() },
                            action = action,
                            extraKey = extraKey.trim().takeIf { it.isNotBlank() },
                            useFilePath = useFilePath,
                            supportedSystemIds = systems
                        )
                    )
                },
                enabled = canSave
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    )
}
