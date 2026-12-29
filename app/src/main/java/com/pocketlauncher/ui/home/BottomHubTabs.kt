package com.pocketlauncher.ui.home

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

@Composable
internal fun ExpressiveThickBar(
    fraction: Float,
    icon: ImageVector,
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
