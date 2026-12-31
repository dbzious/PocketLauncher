package com.pocketlauncher.ui.home

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.service.SecondaryHomeAccessibilityService
import kotlinx.coroutines.delay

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

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                volume = readTopVolume()
                topBrightness = readTopBrightness()
                canWriteSettings = Settings.System.canWrite(context)
                delay(500L)
            }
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

            val serviceAvailable = SecondaryHomeAccessibilityService.isAvailable()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                data class SysActionItem(
                    val icon: ImageVector,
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
