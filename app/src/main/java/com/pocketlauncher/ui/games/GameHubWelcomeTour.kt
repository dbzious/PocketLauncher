package com.pocketlauncher.ui.games

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pocketlauncher.R
import com.pocketlauncher.data.DeviceType
import com.pocketlauncher.data.LauncherPrefs
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadInputHandler
import com.pocketlauncher.ui.onboarding.TourAction
import com.pocketlauncher.ui.onboarding.TourDisplayState
import com.pocketlauncher.ui.onboarding.TourFrame
import com.pocketlauncher.ui.onboarding.TourKeyBadge
import com.pocketlauncher.ui.theme.LocalAnimationsEnabled
import kotlinx.coroutines.launch

/**
 * PocketHub onboarding tour sharing the exact same [TourFrame], blur, translucent surface,
 * controller navigation, and [TourKeyBadge] hints as the main launcher [WelcomeTour].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun GameHubWelcomeTour(
    prefs: LauncherPrefs,
    screenKey: String = "primary",
    isDualScreenActive: Boolean,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val isPhone = prefs.deviceType == DeviceType.PHONE
    val screenSettings = if (screenKey == "secondary") prefs.secondary else prefs.primary
    val libraryState by GameLibraryRepository.state.collectAsState()

    var page by remember { mutableIntStateOf(0) }
    val lastPage = 4

    var raUser by remember { mutableStateOf(prefs.gameHubRaUsername ?: "") }
    var raKey by remember { mutableStateOf(prefs.gameHubRaApiKey ?: "") }
    var ssUser by remember { mutableStateOf(prefs.gameHubScreenScraperUser ?: "") }
    var ssPass by remember { mutableStateOf(prefs.gameHubScreenScraperPassword ?: "") }
    var hasAutoScanned by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val inputHandler = remember { GamepadInputHandler() }
    var injectingKey by remember { mutableStateOf(false) }

    LaunchedEffect(page) {
        if (page != 3) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
        if (page == lastPage && !hasAutoScanned) {
            hasAutoScanned = true
            GameLibraryRepository.rescan(context)
        }
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && page != 3) {
                scope.launch {
                    withFrameNanos { }
                    runCatching { focusRequester.requestFocus() }
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    fun persistCredentialsIfNeeded() {
        if (page == 3) {
            LauncherSettings.setGameHubRetroAchievementsCredentials(context, raUser, raKey)
            LauncherSettings.setGameHubScreenScraperCredentials(context, ssUser, ssPass)
        }
    }

    fun goNextOrFinish() {
        persistCredentialsIfNeeded()
        if (page < lastPage) page++ else onFinish()
    }

    fun goBack() {
        persistCredentialsIfNeeded()
        if (page > 0) page--
    }

    fun skipAndFinish() {
        persistCredentialsIfNeeded()
        onFinish()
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
            if (!prefs.gameHubRomsTreeUri.isNullOrBlank()) {
                GameLibraryRepository.launchRescan(context)
            }
        }
    }

    val openRaControlPanel: () -> Unit = {
        GameLibraryRepository.markAwaitingExternalReturn()
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(RetroAchievementsService.CONTROL_PANEL_URL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val pasteRaKey: () -> Unit = {
        clipboard.getText()?.text?.trim()?.takeIf { it.isNotBlank() }?.let { raKey = it }
    }

    val controllerHandler by rememberUpdatedState<(android.view.KeyEvent) -> Boolean> { event ->
        val keyCode = event.keyCode
        val handledKey = keyCode == android.view.KeyEvent.KEYCODE_BUTTON_A ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_B ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_X ||
            keyCode == android.view.KeyEvent.KEYCODE_BUTTON_Y ||
            (keyCode == android.view.KeyEvent.KEYCODE_BUTTON_R1 && (page == 2 || page == 3))
        if (handledKey) {
            if (event.action == android.view.KeyEvent.ACTION_UP) {
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_BUTTON_A -> goNextOrFinish()
                    android.view.KeyEvent.KEYCODE_BUTTON_B -> goBack()
                    android.view.KeyEvent.KEYCODE_BUTTON_X -> skipAndFinish()
                    android.view.KeyEvent.KEYCODE_BUTTON_Y -> when (page) {
                        1 -> romsPicker.launch(null)
                        2 -> dataPicker.launch(null)
                        3 -> openRaControlPanel()
                        4 -> if (!libraryState.isScanning) {
                            scope.launch { GameLibraryRepository.rescan(context) }
                        }
                    }
                    android.view.KeyEvent.KEYCODE_BUTTON_R1 -> when (page) {
                        2 -> esDePicker.launch(null)
                        3 -> pasteRaKey()
                    }
                }
            }
            true
        } else {
            false
        }
    }

    DisposableEffect(Unit) {
        val handler: (android.view.KeyEvent) -> Boolean = { controllerHandler(it) }
        TourDisplayState.onControllerKey = handler
        onDispose { if (TourDisplayState.onControllerKey === handler) TourDisplayState.onControllerKey = null }
    }

    TourFrame(
        page = page,
        lastPage = lastPage,
        isDualPage = false,
        transparency = screenSettings.drawerTransparency,
        blurRadius = screenSettings.maxBlurRadius.toInt(),
        wallpaperDim = 0f,
        onDismissRequest = {
            persistCredentialsIfNeeded()
            if (page > 0) page-- else onFinish()
        },
        illustration = { mod ->
            GameHubTourIllustration(page = page, modifier = mod)
        },
        modifier = Modifier.composed {
            val focusManager = LocalFocusManager.current
            val view = LocalView.current
            Modifier
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (injectingKey) return@onPreviewKeyEvent false
                    if (controllerHandler(event.nativeKeyEvent)) return@onPreviewKeyEvent true
                    inputHandler.handleKeyEvent(event.nativeKeyEvent) { action ->
                        when (action) {
                            GamepadAction.DPAD_UP -> focusManager.moveFocus(FocusDirection.Up)
                            GamepadAction.DPAD_DOWN -> focusManager.moveFocus(FocusDirection.Down)
                            GamepadAction.DPAD_LEFT -> focusManager.moveFocus(FocusDirection.Left)
                            GamepadAction.DPAD_RIGHT -> focusManager.moveFocus(FocusDirection.Right)
                            GamepadAction.BACK -> {
                                if (page > 0) goBack() else skipAndFinish()
                                true
                            }
                            GamepadAction.ACTIVATE_PRIMARY -> {
                                injectingKey = true
                                try {
                                    view.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
                                    view.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER))
                                } finally {
                                    injectingKey = false
                                }
                                true
                            }
                            else -> true
                        }
                    }
                }
                .focusable()
        },
        title = { slide ->
            val titleRes = when (slide) {
                0 -> R.string.game_hub_tour_step1_title
                1 -> R.string.game_hub_tour_step2_title
                2 -> R.string.game_hub_tour_step3_title
                3 -> R.string.game_hub_tour_step4_title
                else -> R.string.game_hub_tour_step5_title
            }
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface
            )
        },
        content = { slide ->
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                when (slide) {
                    0 -> {
                        Text(
                            text = stringResource(
                                if (isDualScreenActive) R.string.game_hub_tour_step1_body_dual
                                else R.string.game_hub_tour_step1_body_single
                            ),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp),
                            color = colors.onSurfaceVariant
                        )
                    }
                    1 -> {
                        Text(
                            text = stringResource(R.string.game_hub_tour_step2_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        TourFolderCard(
                            label = stringResource(R.string.settings_game_hub_roms_folder),
                            path = prefs.gameHubRomsTreeUri?.let { GameHubStorage.formatDisplayPath("", it, context) }
                                ?: stringResource(R.string.settings_game_hub_roms_folder_sub),
                            actionLabel = stringResource(R.string.settings_game_hub_choose),
                            actionKeyBadge = if (!isPhone) stringResource(R.string.gamepad_btn_y) else null,
                            onAction = { romsPicker.launch(null) }
                        )
                    }
                    2 -> {
                        Text(
                            text = stringResource(R.string.game_hub_tour_step3_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        val defaultPath = remember { GameHubStorage.defaultDisplayPath(context) }
                        val currentDataPath = remember(prefs.gameHubDataTreeUri, defaultPath) {
                            GameHubStorage.formatDisplayPath(defaultPath, prefs.gameHubDataTreeUri, context)
                        }
                        val hasRestore = prefs.gameHubDataTreeUri != null
                        TourFolderCard(
                            label = stringResource(R.string.settings_game_hub_data_folder),
                            path = currentDataPath,
                            actionLabel = stringResource(R.string.settings_game_hub_choose),
                            actionKeyBadge = if (!isPhone) stringResource(R.string.gamepad_btn_y) else null,
                            secondaryActionLabel = if (hasRestore) {
                                stringResource(R.string.settings_game_hub_restore_default)
                            } else null,
                            onAction = { dataPicker.launch(null) },
                            onSecondaryAction = { LauncherSettings.setGameHubDataTreeUri(context, null) }
                        )
                        TourFolderCard(
                            label = stringResource(R.string.settings_game_hub_media_folder),
                            path = prefs.gameHubMediaTreeUri?.let { GameHubStorage.formatDisplayPath("", it, context) }
                                ?: stringResource(R.string.settings_game_hub_media_folder_sub),
                            actionLabel = stringResource(R.string.settings_game_hub_choose),
                            actionKeyBadge = if (!isPhone) stringResource(R.string.gamepad_btn_r1) else null,
                            onAction = { esDePicker.launch(null) }
                        )
                    }
                    3 -> {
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
                                    IconButton(onClick = pasteRaKey) {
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
                                onClick = openRaControlPanel,
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                if (!isPhone) {
                                    TourKeyBadge(stringResource(R.string.gamepad_btn_y))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.settings_game_hub_ra_get_key), maxLines = 1)
                            }
                            TextButton(
                                onClick = pasteRaKey,
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                if (!isPhone) {
                                    TourKeyBadge(stringResource(R.string.gamepad_btn_r1))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.game_hub_paste_key), maxLines = 1)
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
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                if (!isPhone) {
                                    TourKeyBadge(stringResource(R.string.gamepad_btn_y))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.settings_game_hub_scan_now))
                            }
                        }
                    }
                }
            }
        },
        footer = {
            TourAction(
                key = stringResource(R.string.gamepad_btn_x),
                label = stringResource(R.string.tour_skip),
                showBadge = !isPhone,
                onClick = ::skipAndFinish
            )
            if (page > 0) {
                TourAction(
                    key = stringResource(R.string.gamepad_btn_b),
                    label = stringResource(R.string.tour_back),
                    showBadge = !isPhone,
                    onClick = ::goBack
                )
            }
            TourAction(
                key = stringResource(R.string.gamepad_btn_a),
                label = stringResource(if (page == lastPage) R.string.tour_finish else R.string.tour_next),
                primary = true,
                showBadge = !isPhone,
                onClick = ::goNextOrFinish
            )
        }
    )
}

@Composable
private fun GameHubTourIllustration(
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
            modifier = Modifier.size(112.dp),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                if (anims) {
                    (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.94f)) togetherWith
                        (fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 0.96f))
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
    actionKeyBadge: String? = null,
    secondaryActionLabel: String? = null,
    onAction: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerHigh.copy(alpha = 0.72f),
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
                    modifier = Modifier.focusProperties { canFocus = false }
                ) {
                    if (actionKeyBadge != null) {
                        TourKeyBadge(actionKeyBadge)
                        Spacer(Modifier.width(6.dp))
                    }
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(onClick = onSecondaryAction) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}
