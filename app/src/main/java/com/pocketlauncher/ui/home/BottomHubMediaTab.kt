package com.pocketlauncher.ui.home

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.service.BottomHubMediaListenerService
import kotlinx.coroutines.delay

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

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
    }

    var playbackProgress by remember { mutableFloatStateOf(0f) }
    val durationMs = mediaInfo?.durationMs ?: 0L
    LaunchedEffect(
        lifecycleOwner,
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
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    val elapsed = (SystemClock.elapsedRealtime() - info.positionUpdateElapsedMs).coerceAtLeast(0L)
                    val currentPos = (info.positionMs + (elapsed * info.playbackSpeed).toLong()).coerceIn(0L, info.durationMs)
                    playbackProgress = (currentPos.toFloat() / info.durationMs.toFloat()).coerceIn(0f, 1f)
                    delay(250L)
                }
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
