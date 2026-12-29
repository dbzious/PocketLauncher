package com.pocketlauncher.ui.games

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun GameHubWelcomeTour(
    prefs: LauncherPrefs,
    isDualScreenActive: Boolean,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val anims = LocalAnimationsEnabled.current
    val libraryState by GameLibraryRepository.state.collectAsState()

    var page by remember { mutableIntStateOf(0) }
    val lastPage = 4
    // -1 = footer Next/Finish focused, 0..N = step action button focused
    var focusedActionIdx by remember(page) { mutableIntStateOf(-1) }

    var raUser by remember { mutableStateOf(prefs.gameHubRaUsername ?: "") }
    var raKey by remember { mutableStateOf(prefs.gameHubRaApiKey ?: "") }
    var ssUser by remember { mutableStateOf(prefs.gameHubScreenScraperUser ?: "") }
    var ssPass by remember { mutableStateOf(prefs.gameHubScreenScraperPassword ?: "") }
    var hasAutoScanned by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(page) {
        if (page != 3) {
            runCatching { focusRequester.requestFocus() }
        }
        if (page == lastPage && !hasAutoScanned) {
            hasAutoScanned = true
            GameLibraryRepository.rescan(context)
        }
    }

    fun persistCredentialsIfNeeded() {
        if (page == 3) {
            LauncherSettings.setGameHubRetroAchievementsCredentials(context, raUser, raKey)
            LauncherSettings.setGameHubScreenScraperCredentials(context, ssUser, ssPass)
        }
    }

    fun goNextOrFinish() {
        persistCredentialsIfNeeded()
        if (page < lastPage) {
            page++
        } else {
            onFinish()
        }
    }

    fun goBackOrSkip() {
        persistCredentialsIfNeeded()
        if (page > 0) {
            page--
        } else {
            onFinish()
        }
    }

    val romsPicker = rememberLauncherForActivityResult(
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
        }
    }

    val dataPicker = rememberLauncherForActivityResult(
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
        }
    }

    val esDePicker = rememberLauncherForActivityResult(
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
        }
    }

    val stepActionCount = when (page) {
        1 -> 1 // ROMs folder
        2 -> if (prefs.gameHubDataTreeUri != null) 3 else 2 // Data folder, (Restore), ES-DE folder
        3 -> 2 // Get RA Key, Paste RA Key
        4 -> if (!libraryState.isScanning) 1 else 0 // Scan now
        else -> 0
    }

    fun executeFocusedStepAction(): Boolean {
        if (focusedActionIdx < 0) return false
        return when (page) {
            1 -> {
                if (focusedActionIdx == 0) { romsPicker.launch(null); true } else false
            }
            2 -> {
                val hasRestore = prefs.gameHubDataTreeUri != null
                when (focusedActionIdx) {
                    0 -> { dataPicker.launch(null); true }
                    1 -> if (hasRestore) { LauncherSettings.setGameHubDataTreeUri(context, null); true } else { esDePicker.launch(null); true }
                    2 -> if (hasRestore) { esDePicker.launch(null); true } else false
                    else -> false
                }
            }
            3 -> {
                when (focusedActionIdx) {
                    0 -> {
                        GameLibraryRepository.markAwaitingExternalReturn()
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(RetroAchievementsService.CONTROL_PANEL_URL))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        true
                    }
                    1 -> {
                        clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { raKey = it }
                        true
                    }
                    else -> false
                }
            }
            4 -> {
                if (focusedActionIdx == 0 && !libraryState.isScanning) {
                    scope.launch { GameLibraryRepository.rescan(context) }
                    true
                } else false
            }
            else -> false
        }
    }

    Dialog(
        onDismissRequest = {
            persistCredentialsIfNeeded()
            onFinish()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim.copy(alpha = 0.55f))
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    when (native.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                            if (native.action == android.view.KeyEvent.ACTION_DOWN && stepActionCount > 0) {
                                focusedActionIdx = if (focusedActionIdx < 0) stepActionCount - 1 else (focusedActionIdx - 1).coerceAtLeast(-1)
                            }
                            stepActionCount > 0
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (native.action == android.view.KeyEvent.ACTION_DOWN && stepActionCount > 0) {
                                focusedActionIdx = if (focusedActionIdx >= stepActionCount - 1) -1 else focusedActionIdx + 1
                            }
                            stepActionCount > 0
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_R1 -> {
                            if (native.action == android.view.KeyEvent.ACTION_UP) goNextOrFinish()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_L1 -> {
                            if (native.action == android.view.KeyEvent.ACTION_UP) goBackOrSkip()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_A -> {
                            if (native.action == android.view.KeyEvent.ACTION_UP) {
                                if (!executeFocusedStepAction()) goNextOrFinish()
                            }
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_B -> {
                            if (native.action == android.view.KeyEvent.ACTION_UP) {
                                goBackOrSkip()
                            }
                            true
                        }
                        else -> false
                    }
                }
                .focusable(),
            contentAlignment = Alignment.Center
        ) {
            val wide = maxWidth > 540.dp
            val frameHeight = maxHeight.coerceAtMost(if (wide) 420.dp else 540.dp)

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (wide) 760.dp else 460.dp)
                    .height(frameHeight)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (wide) {
                            TourSideHero(
                                page = page,
                                modifier = Modifier
                                    .weight(0.36f)
                                    .fillMaxHeight()
                                    .padding(14.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = if (wide) 8.dp else 20.dp, end = 20.dp, top = 18.dp)
                        ) {
                            if (!wide) {
                                TourSideHero(
                                    page = page,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                            }

                            // Step progress indicators
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(lastPage + 1) { index ->
                                    val selected = index == page
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (selected) 22.dp else 6.dp,
                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        label = "ghTourDotW_$index"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (selected) colors.primary else colors.outlineVariant,
                                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "ghTourDotC_$index"
                                    )
                                    Box(
                                        Modifier
                                            .size(width = dotWidth, height = 6.dp)
                                            .background(dotColor, CircleShape)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = stringResource(R.string.tour_progress, page + 1, lastPage + 1),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            AnimatedContent(
                                targetState = page,
                                modifier = Modifier.weight(1f),
                                transitionSpec = {
                                    if (anims) fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                    else EnterTransition.None togetherWith ExitTransition.None
                                },
                                label = "ghTourContent"
                            ) { slide ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    when (slide) {
                                        0 -> {
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step1_title),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = stringResource(
                                                    if (isDualScreenActive) R.string.game_hub_tour_step1_body_dual
                                                    else R.string.game_hub_tour_step1_body_single
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                        1 -> {
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step2_title),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step2_body),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
                                            TourFolderCard(
                                                label = stringResource(R.string.settings_game_hub_roms_folder),
                                                path = prefs.gameHubRomsTreeUri?.let { GameHubStorage.formatDisplayPath("", it) }
                                                    ?: stringResource(R.string.settings_game_hub_roms_folder_sub),
                                                actionLabel = stringResource(R.string.settings_game_hub_choose),
                                                primaryFocused = focusedActionIdx == 0,
                                                onAction = { romsPicker.launch(null) }
                                            )
                                        }
                                        2 -> {
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step3_title),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step3_body),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
                                            val defaultPath = remember { GameHubStorage.defaultDisplayPath(context) }
                                            val currentDataPath = remember(prefs.gameHubDataTreeUri, defaultPath) {
                                                GameHubStorage.formatDisplayPath(defaultPath, prefs.gameHubDataTreeUri)
                                            }
                                            val hasRestore = prefs.gameHubDataTreeUri != null
                                            TourFolderCard(
                                                label = stringResource(R.string.settings_game_hub_data_folder),
                                                path = currentDataPath,
                                                actionLabel = stringResource(R.string.settings_game_hub_choose),
                                                secondaryActionLabel = if (hasRestore) {
                                                    stringResource(R.string.settings_game_hub_restore_default)
                                                } else null,
                                                primaryFocused = focusedActionIdx == 0,
                                                secondaryFocused = hasRestore && focusedActionIdx == 1,
                                                onAction = { dataPicker.launch(null) },
                                                onSecondaryAction = { LauncherSettings.setGameHubDataTreeUri(context, null) }
                                            )
                                            TourFolderCard(
                                                label = stringResource(R.string.settings_game_hub_media_folder),
                                                path = prefs.gameHubMediaTreeUri?.let { GameHubStorage.formatDisplayPath("", it) }
                                                    ?: stringResource(R.string.settings_game_hub_media_folder_sub),
                                                actionLabel = stringResource(R.string.settings_game_hub_choose),
                                                primaryFocused = focusedActionIdx == (if (hasRestore) 2 else 1),
                                                onAction = { esDePicker.launch(null) }
                                            )
                                        }
                                        3 -> {
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step4_title),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step4_body),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant
                                            )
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
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        GameLibraryRepository.markAwaitingExternalReturn()
                                                        runCatching {
                                                            context.startActivity(
                                                                Intent(Intent.ACTION_VIEW, Uri.parse(RetroAchievementsService.CONTROL_PANEL_URL))
                                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            )
                                                        }
                                                    },
                                                    modifier = if (focusedActionIdx == 0) Modifier.border(2.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(stringResource(R.string.settings_game_hub_ra_get_key))
                                                }
                                                TextButton(
                                                    onClick = {
                                                        clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { raKey = it }
                                                    },
                                                    modifier = if (focusedActionIdx == 1) Modifier.border(2.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier
                                                ) {
                                                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(stringResource(R.string.game_hub_paste_key))
                                                }
                                            }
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
                                        }
                                        else -> {
                                            Text(
                                                text = stringResource(R.string.game_hub_tour_step5_title),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface
                                            )
                                            if (libraryState.isScanning) {
                                                val currentSys = libraryState.scanCurrentSystem
                                                Text(
                                                    text = if (!currentSys.isNullOrBlank()) {
                                                        stringResource(
                                                            R.string.game_hub_scanning_system,
                                                            currentSys,
                                                            libraryState.scannedGamesCount
                                                        )
                                                    } else {
                                                        stringResource(R.string.settings_game_hub_scanning)
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.onSurface
                                                )
                                                if (libraryState.totalSystemFolders > 0) {
                                                    val fraction = (libraryState.scannedSystems.size.toFloat() / libraryState.totalSystemFolders.toFloat())
                                                        .coerceIn(0.05f, 1f)
                                                    LinearWavyProgressIndicator(
                                                        progress = { fraction },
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
                                                if (libraryState.scannedSystems.isNotEmpty()) {
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        libraryState.scannedSystems.forEach { (sysName, count) ->
                                                            Surface(
                                                                shape = RoundedCornerShape(10.dp),
                                                                color = colors.secondaryContainer
                                                            ) {
                                                                Text(
                                                                    text = "$sysName · $count",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = colors.onSecondaryContainer,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                val systemCount = libraryState.games.map { it.systemId }.distinct().size
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = colors.primaryContainer.copy(alpha = 0.65f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.padding(14.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(
                                                                R.string.settings_game_hub_library_summary,
                                                                libraryState.games.size,
                                                                systemCount
                                                            ),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.onPrimaryContainer
                                                        )
                                                        val systemsList = libraryState.games
                                                            .map { it.systemId }
                                                            .distinct()
                                                            .mapNotNull { GameSystem.fromId(it)?.displayName }
                                                            .take(8)
                                                            .joinToString(" · ")
                                                        if (systemsList.isNotBlank()) {
                                                            Text(
                                                                text = systemsList,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                                                            )
                                                        }
                                                    }
                                                }
                                                FilledTonalButton(
                                                    onClick = { scope.launch { GameLibraryRepository.rescan(context) } },
                                                    modifier = if (focusedActionIdx == 0) Modifier.border(2.dp, colors.primary, RoundedCornerShape(16.dp)) else Modifier
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(stringResource(R.string.settings_game_hub_scan_now))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Footer navigation bar with direct A / B labels
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val backText = if (page == 0) {
                            stringResource(R.string.game_hub_tour_skip)
                        } else {
                            stringResource(R.string.tour_back)
                        }
                        TextButton(onClick = ::goBackOrSkip) {
                            Text(stringResource(R.string.tour_button_with_key, "B", backText))
                        }
                        Spacer(Modifier.weight(1f))
                        val nextText = if (page < lastPage) {
                            stringResource(R.string.tour_next)
                        } else {
                            stringResource(R.string.tour_finish)
                        }
                        Button(onClick = ::goNextOrFinish) {
                            Text(stringResource(R.string.tour_button_with_key, "A", nextText))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TourSideHero(
    page: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val anims = LocalAnimationsEnabled.current
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(
                    colors.primaryContainer,
                    colors.secondaryContainer,
                    colors.tertiaryContainer
                )
            ),
            RoundedCornerShape(22.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        // Expressive floating circles matching TourFrame's TourIllustration
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = colors.primary.copy(alpha = 0.09f),
                radius = size.minDimension * 0.52f,
                center = Offset(size.width * 0.78f, size.height * 0.18f)
            )
            drawCircle(
                color = colors.tertiary.copy(alpha = 0.12f),
                radius = size.minDimension * 0.24f,
                center = Offset(size.width * 0.12f, size.height * 0.88f)
            )
        }
        AnimatedContent(
            targetState = page,
            contentAlignment = Alignment.Center,
            transitionSpec = {
                if (anims) {
                    (fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.95f))
                } else {
                    EnterTransition.None togetherWith ExitTransition.None
                }
            },
            label = "ghTourHeroIcon"
        ) { slide ->
            val icon = when (slide) {
                0 -> Icons.Rounded.SportsEsports
                1 -> Icons.Rounded.FolderOpen
                2 -> Icons.Rounded.Storage
                3 -> Icons.Rounded.EmojiEvents
                else -> Icons.Rounded.CheckCircle
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.primary.copy(alpha = 0.18f),
                contentColor = colors.onPrimaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(18.dp)
                        .size(46.dp)
                )
            }
        }
    }
}

@Composable
private fun TourFolderCard(
    label: String,
    path: String,
    actionLabel: String,
    secondaryActionLabel: String? = null,
    primaryFocused: Boolean = false,
    secondaryFocused: Boolean = false,
    onAction: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerHigh,
        border = if (primaryFocused || secondaryFocused) BorderStroke(1.5.dp, colors.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface
            )
            Text(
                text = path,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onAction,
                    border = if (primaryFocused) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outline)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(
                        onClick = onSecondaryAction,
                        modifier = if (secondaryFocused) Modifier.border(2.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}
