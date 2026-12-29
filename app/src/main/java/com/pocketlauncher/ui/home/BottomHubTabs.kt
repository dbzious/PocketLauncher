package com.pocketlauncher.ui.home

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.service.BottomHubMediaListenerService
import com.pocketlauncher.service.SecondaryHomeAccessibilityService
import kotlinx.coroutines.delay
import java.util.Locale

internal fun formatStopwatchMs(elapsedMs: Long): String {
    val safe = elapsedMs.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.ROOT, "%02d:%02d.%d", minutes, seconds, tenths)
}

internal fun formatMediaTimeMs(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}

internal fun formatCountdownMs(remainingMs: Long): String {
    val safe = remainingMs.coerceAtLeast(0L)
    val totalSeconds = if (safe == 0L) 0L else (safe + 999L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}

internal object BottomHubSessionState {
    var running by mutableStateOf(false)
    var accumulatedMs by mutableLongStateOf(0L)
    var startedAtMs by mutableLongStateOf(0L)
    val laps = mutableStateListOf<Long>()
    var counter by mutableIntStateOf(0)
    var counterLabelIndex by mutableIntStateOf(0)
    var bottomWindowBrightness by mutableStateOf<Float?>(null)

    var timerMode by mutableStateOf(false)
    var timerDurationMs by mutableLongStateOf(5 * 60_000L)
    var timerRemainingMs by mutableLongStateOf(5 * 60_000L)
    var timerRunning by mutableStateOf(false)
    var timerStartedAtMs by mutableLongStateOf(0L)
    var timerFinished by mutableStateOf(false)

    fun currentTimerRemainingMs(nowMs: Long = SystemClock.elapsedRealtime()): Long =
        if (timerRunning) (timerRemainingMs - (nowMs - timerStartedAtMs).coerceAtLeast(0L)).coerceAtLeast(0L)
        else timerRemainingMs

    fun toggleTimer() {
        val now = SystemClock.elapsedRealtime()
        if (timerRunning) {
            timerRemainingMs = currentTimerRemainingMs(now)
            timerRunning = false
        } else {
            if (timerRemainingMs <= 0L) timerRemainingMs = timerDurationMs
            timerStartedAtMs = now
            timerFinished = false
            timerRunning = true
        }
    }

    fun resetTimer() {
        timerRunning = false
        timerFinished = false
        timerRemainingMs = timerDurationMs
    }

    fun setTimerDuration(durationMs: Long) {
        val clamped = durationMs.coerceIn(10_000L, 99 * 60_000L)
        timerRunning = false
        timerFinished = false
        timerDurationMs = clamped
        timerRemainingMs = clamped
    }

    fun adjustTimerDuration(deltaMs: Long) {
        setTimerDuration(timerDurationMs + deltaMs)
    }

    fun currentElapsedMs(nowMs: Long = SystemClock.elapsedRealtime()): Long =
        if (running) accumulatedMs + (nowMs - startedAtMs).coerceAtLeast(0L) else accumulatedMs

    fun toggle() {
        val now = SystemClock.elapsedRealtime()
        if (running) {
            accumulatedMs += (now - startedAtMs).coerceAtLeast(0L)
            running = false
        } else {
            startedAtMs = now
            running = true
        }
    }

    fun lap() {
        val cur = currentElapsedMs()
        if (cur > 0L) laps.add(0, cur)
    }

    fun resetStopwatch() {
        running = false
        accumulatedMs = 0L
        startedAtMs = 0L
        laps.clear()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun BottomHubMediaTab(
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val mediaInfo by BottomHubMediaListenerService.mediaInfo.collectAsState()
    var hasNotificationAccess by remember { mutableStateOf(BottomHubMediaListenerService.isNotificationAccessEnabled(context)) }
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    val cookieShape = remember {
        com.pocketlauncher.ui.components.composeMaterialPolygonShape(MaterialShapes.Cookie9Sided)
    }

    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember { mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var lastNonZeroVolume by remember {
        mutableIntStateOf(volume.takeIf { it > 0 } ?: (maxVolume * 0.4f).toInt().coerceAtLeast(1))
    }
    var showVolumePopup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            val nowEnabled = BottomHubMediaListenerService.isNotificationAccessEnabled(context)
            if (nowEnabled != hasNotificationAccess) {
                hasNotificationAccess = nowEnabled
                if (nowEnabled) BottomHubMediaListenerService.refresh(context)
            }
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            volume = currentVol
            if (currentVol > 0) lastNonZeroVolume = currentVol
            delay(1000L)
        }
    }

    var playbackProgress by remember { mutableFloatStateOf(0f) }
    val durationMs = mediaInfo?.durationMs ?: 0L
    LaunchedEffect(
        mediaInfo?.isPlaying,
        mediaInfo?.positionMs,
        durationMs,
        mediaInfo?.playbackSpeed,
        mediaInfo?.positionUpdateElapsedMs
    ) {
        val info = mediaInfo
        if (info == null || info.durationMs <= 0L) {
            playbackProgress = 0f
        } else if (!info.isPlaying) {
            playbackProgress = (info.positionMs.toFloat() / info.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            while (true) {
                val elapsed = (SystemClock.elapsedRealtime() - info.positionUpdateElapsedMs).coerceAtLeast(0L)
                val currentPos = (info.positionMs + (elapsed * info.playbackSpeed).toLong()).coerceIn(0L, info.durationMs)
                playbackProgress = (currentPos.toFloat() / info.durationMs.toFloat()).coerceIn(0f, 1f)
                delay(250L)
            }
        }
    }

    fun sendMediaKey(keyCode: Int) {
        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    fun setStreamVolumeFraction(fraction: Float) {
        val target = (fraction.coerceIn(0f, 1f) * maxVolume).toInt().coerceIn(0, maxVolume)
        if (target != volume) {
            volume = target
            if (target > 0) lastNonZeroVolume = target
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            val title = mediaInfo?.title?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.tools_media_nothing_playing)
            val artist = mediaInfo?.artist?.takeIf { it.isNotBlank() }
                ?: if (!hasNotificationAccess) stringResource(R.string.tools_media_metadata_hint) else ""
            val art = mediaInfo?.artwork

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(cookieShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (art != null) {
                        Image(
                            bitmap = art,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (artist.isNotBlank()) {
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

                if (durationMs > 0L) {
                    var seekingFraction by remember { mutableStateOf<Float?>(null) }
                    val displayedProgress = seekingFraction ?: playbackProgress
                    val displayedTimeMs = (displayedProgress * durationMs).toLong().coerceIn(0L, durationMs)
                    Column(
                        modifier = Modifier.fillMaxWidth(0.78f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .pointerInput(durationMs) {
                                    detectTapGestures { offset ->
                                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val targetMs = (frac * durationMs).toLong().coerceIn(0L, durationMs)
                                        playbackProgress = frac
                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        BottomHubMediaListenerService.seekTo(targetMs)
                                    }
                                }
                                .pointerInput(durationMs) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            seekingFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            seekingFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        },
                                        onDragEnd = {
                                            val frac = seekingFraction ?: return@detectHorizontalDragGestures
                                            seekingFraction = null
                                            val targetMs = (frac * durationMs).toLong().coerceIn(0L, durationMs)
                                            playbackProgress = frac
                                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            BottomHubMediaListenerService.seekTo(targetMs)
                                        },
                                        onDragCancel = {
                                            seekingFraction = null
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            LinearWavyProgressIndicator(
                                progress = { displayedProgress },
                                amplitude = { if (mediaInfo?.isPlaying == true && seekingFraction == null) 1f else 0f },
                                waveSpeed = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatMediaTimeMs(displayedTimeMs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (seekingFraction != null) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (seekingFraction != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMediaTimeMs(durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!hasNotificationAccess) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                ) {
                    Text(stringResource(R.string.tools_media_enable_access))
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (!BottomHubMediaListenerService.skipToPrevious()) {
                            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                        }
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.tools_media_prev))
                }
                Button(
                    onClick = {
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (!BottomHubMediaListenerService.playPause()) {
                            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if (mediaInfo?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.tools_media_play_pause),
                        modifier = Modifier.size(30.dp)
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (!BottomHubMediaListenerService.skipToNext()) {
                            sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                        }
                    },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.tools_media_next))
                }
            }
        }

            if (showVolumePopup) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showVolumePopup = false }
                )
            }

            AnimatedVisibility(
                visible = showVolumePopup,
                enter = if (animationsEnabled) {
                    fadeIn(tween(160)) + scaleIn(
                        animationSpec = tween(180),
                        initialScale = 0.82f,
                        transformOrigin = TransformOrigin(1f, 1f)
                    )
                } else fadeIn(tween(0)),
                exit = if (animationsEnabled) {
                    fadeOut(tween(130)) + scaleOut(
                        animationSpec = tween(130),
                        targetScale = 0.82f,
                        transformOrigin = TransformOrigin(1f, 1f)
                    )
                } else fadeOut(tween(0)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 64.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .height(168.dp)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pct = ((volume.toFloat() / maxVolume.toFloat()) * 100).toInt()
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .width(18.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .pointerInput(maxVolume) {
                                    detectTapGestures { offset ->
                                        val frac = 1f - (offset.y / size.height.toFloat())
                                        setStreamVolumeFraction(frac)
                                    }
                                }
                                .pointerInput(maxVolume) {
                                    detectVerticalDragGestures { change, _ ->
                                        change.consume()
                                        val frac = 1f - (change.position.y / size.height.toFloat())
                                        setStreamVolumeFraction(frac)
                                    }
                                },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val fillFraction = (volume.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fillFraction)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 12.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showVolumePopup = !showVolumePopup
                        },
                        onLongClick = {
                            if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            if (volume > 0) {
                                lastNonZeroVolume = volume
                                volume = 0
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                            } else {
                                val restore = lastNonZeroVolume.coerceIn(1, maxVolume)
                                volume = restore
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, restore, 0)
                            }
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            volume == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                            volume <= maxVolume / 2 -> Icons.AutoMirrored.Rounded.VolumeDown
                            else -> Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = stringResource(R.string.tools_system_volume)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BottomHubNotesTab(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var notesList by remember { mutableStateOf(LauncherSettings.getBottomHubNotesList(context)) }
    var selectedNoteId by remember { mutableStateOf(notesList.first().id) }
    var showNotesList by remember { mutableStateOf(false) }
    var lastClearedNotes by remember { mutableStateOf<Pair<String, String>?>(null) }
    val copiedMsg = stringResource(R.string.tools_notes_copied)

    val activeIndex = notesList.indexOfFirst { it.id == selectedNoteId }.let { if (it >= 0) it else 0 }
    val activeNote = notesList[activeIndex]
    val notes = activeNote.content
    val nonEmptyNotes = remember(notesList) { notesList.filter { it.content.isNotBlank() } }
    val canCreateNewNote = notes.isNotBlank() && notesList.none { it.content.isBlank() }
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current

    fun updateActiveNoteContent(newContent: String) {
        val updated = notesList.toMutableList()
        updated[activeIndex] = activeNote.copy(content = newContent)
        notesList = updated
        LauncherSettings.saveBottomHubNotesList(context, updated)
    }

    fun appendSnippet(snippet: String) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val prefix = if (notes.isNotEmpty() && !notes.endsWith('\n')) "\n" else ""
        lastClearedNotes = null
        updateActiveNoteContent(notes + prefix + snippet)
    }

    fun createNewNote() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val newId = "note_${System.currentTimeMillis()}"
        val updated = notesList + LauncherSettings.BottomHubNote(id = newId, content = "")
        notesList = updated
        selectedNoteId = newId
        showNotesList = false
        LauncherSettings.saveBottomHubNotesList(context, updated)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (showNotesList) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showNotesList = !showNotesList
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = if (showNotesList) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.tools_tab_notes)} (${nonEmptyNotes.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showNotesList) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = { createNewNote() },
                        enabled = canCreateNewNote,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.tools_notes_new),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !showNotesList,
                    enter = if (animationsEnabled) fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.92f) else fadeIn(tween(0)),
                    exit = if (animationsEnabled) fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f) else fadeOut(tween(0))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                val cal = java.util.Calendar.getInstance()
                                val stamp = String.format(
                                    Locale.ROOT,
                                    "[%02d:%02d] ",
                                    cal.get(java.util.Calendar.HOUR_OF_DAY),
                                    cal.get(java.util.Calendar.MINUTE)
                                )
                                appendSnippet(stamp)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = stringResource(R.string.tools_notes_timestamp),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { appendSnippet("• ") },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = stringResource(R.string.tools_notes_bullet),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("PocketNotes", notes))
                                Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                            },
                            enabled = notes.isNotBlank(),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.tools_notes_copy),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (lastClearedNotes?.first == activeNote.id && notes.isEmpty()) {
                            FilledTonalIconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val restored = lastClearedNotes?.second ?: ""
                                    lastClearedNotes = null
                                    updateActiveNoteContent(restored)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = stringResource(R.string.tools_notes_undo),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            FilledTonalIconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    lastClearedNotes = activeNote.id to notes
                                    updateActiveNoteContent("")
                                },
                                enabled = notes.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.tools_notes_clear),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = showNotesList,
                transitionSpec = {
                    if (animationsEnabled) {
                        if (targetState) {
                            (slideInVertically(tween(220)) { -it / 6 } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(140)))
                        } else {
                            (slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(180)) { -it / 6 } + fadeOut(tween(140)))
                        }
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "notesViewMode"
            ) { showingList ->
            if (showingList) {
                if (nonEmptyNotes.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.tools_notes_empty_list),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(nonEmptyNotes, key = { _, item -> item.id }) { idx, note ->
                            val isSelected = note.id == activeNote.id
                            val titleLine = note.content.lineSequence()
                                .firstOrNull { it.isNotBlank() }
                                ?.trim()
                                ?: stringResource(R.string.tools_notes_tab_prefix, idx + 1)
                            val bodyPreview = note.content.lineSequence()
                                .drop(1)
                                .firstOrNull { it.isNotBlank() }
                                ?.trim()
                                ?: ""
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        selectedNoteId = note.id
                                        showNotesList = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = titleLine,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (bodyPreview.isNotBlank()) {
                                            Text(
                                                text = bodyPreview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            val realIdx = notesList.indexOfFirst { it.id == note.id }
                                            if (realIdx >= 0) {
                                                if (notesList.size > 1) {
                                                    val updated = notesList.toMutableList().apply { removeAt(realIdx) }
                                                    notesList = updated
                                                    if (selectedNoteId == note.id) {
                                                        selectedNoteId = updated[(realIdx - 1).coerceAtLeast(0)].id
                                                    }
                                                    if (updated.none { it.content.isNotBlank() }) {
                                                        showNotesList = false
                                                    }
                                                    LauncherSettings.saveBottomHubNotesList(context, updated)
                                                } else {
                                                    val freshId = "note_${System.currentTimeMillis()}"
                                                    val updated = listOf(LauncherSettings.BottomHubNote(id = freshId, content = ""))
                                                    notesList = updated
                                                    selectedNoteId = freshId
                                                    lastClearedNotes = null
                                                    showNotesList = false
                                                    LauncherSettings.saveBottomHubNotesList(context, updated)
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.tools_notes_clear),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val focusRequester = remember { FocusRequester() }
                val keyboardController = LocalSoftwareKeyboardController.current
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
                ) {
                    val noteScroll = rememberScrollState()
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            }
                    ) {
                        val minEditorHeight = (maxHeight - 28.dp).coerceAtLeast(80.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(noteScroll)
                                .padding(14.dp)
                        ) {
                            if (notes.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.tools_notes_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                            BasicTextField(
                                value = notes,
                                onValueChange = {
                                    if (it.isNotEmpty()) lastClearedNotes = null
                                    updateActiveNoteContent(it)
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = minEditorHeight)
                                    .focusRequester(focusRequester)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BottomHubStopwatchTab(
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var displayMs by remember { mutableLongStateOf(BottomHubSessionState.currentElapsedMs()) }
    var timerDisplayMs by remember { mutableLongStateOf(BottomHubSessionState.currentTimerRemainingMs()) }
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current

    LaunchedEffect(BottomHubSessionState.running) {
        while (BottomHubSessionState.running) {
            displayMs = BottomHubSessionState.currentElapsedMs()
            delay(50L)
        }
        displayMs = BottomHubSessionState.currentElapsedMs()
    }

    fun tick(type: Int = HapticFeedbackConstants.KEYBOARD_TAP) {
        if (hapticEnabled) view.performHapticFeedback(type)
    }

    LaunchedEffect(BottomHubSessionState.timerRunning) {
        while (BottomHubSessionState.timerRunning) {
            val rem = BottomHubSessionState.currentTimerRemainingMs()
            timerDisplayMs = rem
            if (rem <= 0L) {
                BottomHubSessionState.timerRunning = false
                BottomHubSessionState.timerRemainingMs = 0L
                BottomHubSessionState.timerFinished = true
                tick(HapticFeedbackConstants.LONG_PRESS)
                break
            }
            delay(100L)
        }
        timerDisplayMs = BottomHubSessionState.currentTimerRemainingMs()
    }

    val counterLabels = listOf(
        R.string.tools_counter_label_session,
        R.string.tools_counter_label_attempts,
        R.string.tools_counter_label_catches,
        R.string.tools_counter_label_rounds
    )

    val isTimerActive = BottomHubSessionState.timerMode
    val isRunningAny = if (isTimerActive) BottomHubSessionState.timerRunning else BottomHubSessionState.running
    val stopwatchBg by animateColorAsState(
        targetValue = when {
            isTimerActive && BottomHubSessionState.timerFinished -> MaterialTheme.colorScheme.errorContainer
            isRunningAny -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
        },
        animationSpec = tween(220),
        label = "stopwatchCardBg"
    )
    val stopwatchFg = when {
        isTimerActive && BottomHubSessionState.timerFinished -> MaterialTheme.colorScheme.onErrorContainer
        isRunningAny -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val wide = maxWidth >= 420.dp

            val stopwatchCard: @Composable (Modifier) -> Unit = { cardMod ->
                Surface(
                    modifier = cardMod,
                    shape = RoundedCornerShape(22.dp),
                    color = stopwatchBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Compact animated mode selector: Stopwatch vs Countdown Timer
                        val modeIdx = if (BottomHubSessionState.timerMode) 1 else 0
                        val animModeIdx by animateFloatAsState(
                            targetValue = modeIdx.toFloat(),
                            animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
                            label = "stopwatchModePill"
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .height(30.dp)
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            ) {
                                val slotW = maxWidth / 2
                                Box(
                                    modifier = Modifier
                                        .offset(x = slotW * animModeIdx)
                                        .width(slotW)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(false to R.string.tools_mode_stopwatch, true to R.string.tools_mode_timer).forEach { (isTimer, resId) ->
                                        val selected = BottomHubSessionState.timerMode == isTimer
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .clickable {
                                                    tick()
                                                    BottomHubSessionState.timerMode = isTimer
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(resId),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!BottomHubSessionState.timerMode) {
                            Spacer(Modifier.weight(0.18f))
                            Text(
                                text = formatStopwatchMs(displayMs),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = stopwatchFg,
                                maxLines = 1
                            )

                            // Expandable vertical laps list above buttons using all remaining space
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (BottomHubSessionState.laps.isNotEmpty()) {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        itemsIndexed(BottomHubSessionState.laps) { idx, lapMs ->
                                            val lapNum = BottomHubSessionState.laps.size - idx
                                            val prevLapMs = BottomHubSessionState.laps.getOrNull(idx + 1) ?: 0L
                                            val deltaMs = (lapMs - prevLapMs).coerceAtLeast(0L)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = "#$lapNum ${formatStopwatchMs(lapMs)} (+${formatStopwatchMs(deltaMs)})",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        tick()
                                        BottomHubSessionState.lap()
                                    },
                                    enabled = displayMs > 0L,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Flag,
                                        contentDescription = stringResource(R.string.tools_stopwatch_lap),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Button(
                                    onClick = {
                                        tick()
                                        BottomHubSessionState.toggle()
                                        displayMs = BottomHubSessionState.currentElapsedMs()
                                    },
                                    shape = if (BottomHubSessionState.running) RoundedCornerShape(18.dp) else CircleShape,
                                    modifier = Modifier.height(50.dp).weight(1f, fill = false)
                                ) {
                                    Icon(
                                        if (BottomHubSessionState.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (BottomHubSessionState.running) R.string.tools_stopwatch_pause
                                            else R.string.tools_stopwatch_start
                                        )
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        tick()
                                        BottomHubSessionState.resetStopwatch()
                                        displayMs = 0L
                                    },
                                    enabled = displayMs > 0L || BottomHubSessionState.laps.isNotEmpty(),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.tools_stopwatch_reset),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(0.15f))
                            Text(
                                text = formatCountdownMs(timerDisplayMs),
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = stopwatchFg,
                                maxLines = 1
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (BottomHubSessionState.timerFinished) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.error
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tools_timer_done),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                } else if (!BottomHubSessionState.timerRunning) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(1, 3, 5, 10, 15, 30).forEach { mins ->
                                                val presetMs = mins * 60_000L
                                                val selected = BottomHubSessionState.timerDurationMs == presetMs
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            tick()
                                                            BottomHubSessionState.setTimerDuration(presetMs)
                                                            timerDisplayMs = BottomHubSessionState.currentTimerRemainingMs()
                                                        }
                                                ) {
                                                    Text(
                                                        text = "${mins}m",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf("-1m" to -60_000L, "-10s" to -10_000L, "+10s" to 10_000L, "+1m" to 60_000L).forEach { (lbl, delta) ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            tick()
                                                            BottomHubSessionState.adjustTimerDuration(delta)
                                                            timerDisplayMs = BottomHubSessionState.currentTimerRemainingMs()
                                                        }
                                                ) {
                                                    Text(
                                                        text = lbl,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        tick()
                                        BottomHubSessionState.toggleTimer()
                                        timerDisplayMs = BottomHubSessionState.currentTimerRemainingMs()
                                    },
                                    shape = if (BottomHubSessionState.timerRunning) RoundedCornerShape(18.dp) else CircleShape,
                                    modifier = Modifier.height(50.dp).weight(1f, fill = false)
                                ) {
                                    Icon(
                                        if (BottomHubSessionState.timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (BottomHubSessionState.timerRunning) R.string.tools_stopwatch_pause
                                            else R.string.tools_stopwatch_start
                                        )
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        tick()
                                        BottomHubSessionState.resetTimer()
                                        timerDisplayMs = BottomHubSessionState.currentTimerRemainingMs()
                                    },
                                    enabled = BottomHubSessionState.timerRunning ||
                                        BottomHubSessionState.timerFinished ||
                                        timerDisplayMs != BottomHubSessionState.timerDurationMs,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.tools_stopwatch_reset),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val counterCard: @Composable (Modifier) -> Unit = { cardMod ->
                Surface(
                    modifier = cardMod,
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        tick()
                                        BottomHubSessionState.counterLabelIndex =
                                            (BottomHubSessionState.counterLabelIndex + 1) % counterLabels.size
                                    }
                            ) {
                                Text(
                                    text = stringResource(
                                        counterLabels[BottomHubSessionState.counterLabelIndex % counterLabels.size]
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    tick()
                                    BottomHubSessionState.counter = 0
                                },
                                enabled = BottomHubSessionState.counter > 0,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.tools_stopwatch_reset),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = BottomHubSessionState.counter.toString(),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = {
                                            tick()
                                            BottomHubSessionState.counter = (BottomHubSessionState.counter - 1).coerceAtLeast(0)
                                        },
                                        onLongClick = {
                                            tick(HapticFeedbackConstants.LONG_PRESS)
                                            BottomHubSessionState.counter = (BottomHubSessionState.counter - 5).coerceAtLeast(0)
                                        }
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = null)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = {
                                            tick()
                                            BottomHubSessionState.counter++
                                        },
                                        onLongClick = {
                                            tick(HapticFeedbackConstants.LONG_PRESS)
                                            BottomHubSessionState.counter += 5
                                        }
                                    )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    stopwatchCard(Modifier.weight(1.25f).fillMaxHeight())
                    counterCard(Modifier.weight(0.95f).fillMaxHeight())
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    stopwatchCard(Modifier.weight(1.1f).fillMaxWidth())
                    counterCard(Modifier.weight(0.9f).fillMaxWidth())
                }
            }
        }
    }
}

private enum class SystemScreenTarget { TOP, BOTH, BOTTOM }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BottomHubSystemTab(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var target by remember { mutableStateOf(SystemScreenTarget.BOTH) }
    var canWriteSettings by remember { mutableStateOf(Settings.System.canWrite(context)) }

    fun readTopVolume(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVolume)

    fun readTopBrightness(): Int = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    }.getOrDefault(128).coerceIn(1, 255)

    var volume by remember { mutableIntStateOf(readTopVolume()) }
    var topBrightness by remember { mutableIntStateOf(readTopBrightness()) }
    var bottomBrightnessPct by remember {
        mutableIntStateOf(
            ((BottomHubSessionState.bottomWindowBrightness ?: (readTopBrightness() / 255f)) * 100f)
                .toInt().coerceIn(2, 100)
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500L)
            volume = readTopVolume()
            topBrightness = readTopBrightness()
            canWriteSettings = Settings.System.canWrite(context)
        }
    }

    val displayedVolume = volume
    val displayedBrightnessPct = when (target) {
        SystemScreenTarget.TOP, SystemScreenTarget.BOTH -> ((topBrightness * 100f) / 255f).toInt().coerceIn(1, 100)
        SystemScreenTarget.BOTTOM -> bottomBrightnessPct
    }

    fun applyVolume(v: Int) {
        val clamped = v.coerceIn(0, maxVolume)
        volume = clamped
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
    }

    fun applyBrightnessFraction(frac: Float) {
        val clampedFrac = frac.coerceIn(0.02f, 1f)
        val pct = (clampedFrac * 100f).toInt().coerceIn(2, 100)
        val raw255 = (clampedFrac * 255f).toInt().coerceIn(1, 255)
        if (target == SystemScreenTarget.TOP || target == SystemScreenTarget.BOTH) {
            topBrightness = raw255
            runCatching {
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw255)
            }
        }
        if (target == SystemScreenTarget.BOTTOM || target == SystemScreenTarget.BOTH) {
            bottomBrightnessPct = pct
            BottomHubSessionState.bottomWindowBrightness = clampedFrac
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Top group: Animated screen picker + Brightness slider
            val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
            val screenOptions = remember {
                listOf(
                    Triple(SystemScreenTarget.TOP, Icons.Rounded.ArrowUpward, R.string.tools_system_screen_top),
                    Triple(SystemScreenTarget.BOTH, Icons.Rounded.Layers, R.string.tools_system_screen_both),
                    Triple(SystemScreenTarget.BOTTOM, Icons.Rounded.ArrowDownward, R.string.tools_system_screen_bottom)
                )
            }
            val selectedIdx = screenOptions.indexOfFirst { it.first == target }.coerceAtLeast(0)
            val animatedIdx by animateFloatAsState(
                targetValue = selectedIdx.toFloat(),
                animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
                label = "systemScreenTargetIndicator"
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                ) {
                    val slotWidth = maxWidth / screenOptions.size
                    Box(
                        modifier = Modifier
                            .offset(x = slotWidth * animatedIdx)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        screenOptions.forEach { (itemTarget, icon, labelRes) ->
                            val selected = target == itemTarget
                            val contentColor by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = if (animationsEnabled) tween(160) else tween(0),
                                label = "systemScreenTargetColor"
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        target = itemTarget
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = contentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (canWriteSettings) {
                ExpressiveThickBar(
                    fraction = (displayedBrightnessPct.toFloat() / 100f).coerceIn(0.01f, 1f),
                    icon = Icons.Rounded.Brightness6,
                    label = stringResource(R.string.tools_system_brightness),
                    valueText = "$displayedBrightnessPct%",
                    onFractionChange = { frac ->
                        applyBrightnessFraction(frac)
                    }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Brightness6,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.tools_system_brightness_perm),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                                            .setData(Uri.parse("package:${context.packageName}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        ) {
                            Text(stringResource(R.string.tools_system_brightness_grant))
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 1.dp
            )

            ExpressiveThickBar(
                fraction = (displayedVolume.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f),
                icon = when {
                    displayedVolume == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                    displayedVolume <= maxVolume / 2 -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                },
                label = stringResource(R.string.tools_system_volume),
                valueText = "${((displayedVolume * 100f) / maxVolume).toInt()}%",
                onFractionChange = { frac ->
                    val v = (frac * maxVolume).toInt().coerceIn(0, maxVolume)
                    if (v != displayedVolume) {
                        applyVolume(v)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            )

            // Squircle system action buttons: Notifications, Quick Settings, Screenshot, System Settings
            val serviceAvailable = SecondaryHomeAccessibilityService.isAvailable()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                data class SysActionItem(
                    val icon: androidx.compose.ui.graphics.vector.ImageVector,
                    val labelRes: Int,
                    val enabled: Boolean,
                    val action: () -> Unit
                )
                listOf(
                    SysActionItem(Icons.Rounded.Notifications, R.string.tools_action_notifications, serviceAvailable) {
                        SecondaryHomeAccessibilityService.openSystemPanel(quickSettings = false)
                    },
                    SysActionItem(Icons.Rounded.Tune, R.string.tools_action_quick_settings, serviceAvailable) {
                        SecondaryHomeAccessibilityService.openSystemPanel(quickSettings = true)
                    },
                    SysActionItem(Icons.Rounded.CameraAlt, R.string.tools_action_screenshot, serviceAvailable) {
                        SecondaryHomeAccessibilityService.performTopGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                    },
                    SysActionItem(Icons.Rounded.Settings, R.string.tools_system_open_settings, true) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                ).forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (item.enabled) 0.92f else 0.40f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = item.enabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                item.action()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveThickBar(
    fraction: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    onFractionChange: (Float) -> Unit
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onFractionChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onFractionChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                if (clamped > 0.02f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .width(4.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
