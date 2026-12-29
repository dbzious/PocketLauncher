package com.pocketlauncher.ui.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import kotlinx.coroutines.delay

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
