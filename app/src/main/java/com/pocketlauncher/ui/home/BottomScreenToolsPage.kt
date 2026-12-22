package com.pocketlauncher.ui.home

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.service.SecondaryHomeAccessibilityService
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomePageIndicator(
    pageCount: Int,
    currentPage: Int,
    hasToolsPage: Boolean,
    onSelectPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val selected = currentPage == index
            val dotColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.4f),
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "homeDotC_$index"
            )
            if (hasToolsPage && index == 0) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.tools_page_title),
                    tint = dotColor,
                    modifier = Modifier
                        .size(if (selected) 14.dp else 11.dp)
                        .clickable { onSelectPage(0) }
                )
            } else {
                val dotWidth by androidx.compose.animation.core.animateDpAsState(
                    targetValue = if (selected) 16.dp else 6.dp,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "homeDotW_$index"
                )
                Box(
                    modifier = Modifier
                        .size(width = dotWidth, height = 6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(dotColor)
                        .clickable { onSelectPage(index) }
                )
            }
        }
    }
}

internal enum class ResizeCorner { TOP_START, TOP_END, BOTTOM_START, BOTTOM_END }

@Composable
internal fun DockSlotAnimatedVisibility(
    visible: Boolean,
    vertical: Boolean,
    content: @Composable () -> Unit
) {
    val animEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = when {
            !animEnabled -> androidx.compose.animation.EnterTransition.None
            vertical -> androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn()
            else -> androidx.compose.animation.expandHorizontally() + androidx.compose.animation.fadeIn()
        },
        exit = when {
            !animEnabled -> androidx.compose.animation.ExitTransition.None
            vertical -> androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
            else -> androidx.compose.animation.shrinkHorizontally() + androidx.compose.animation.fadeOut()
        }
    ) {
        content()
    }
}

@Composable
internal fun BottomScreenToolsPage(
    isPageActive: Boolean,
    hapticEnabled: Boolean,
    screenSwapEnabled: Boolean,
    trackpadSensitivity: Float = 1.65f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var serviceAvailable by remember { mutableStateOf(SecondaryHomeAccessibilityService.isAvailable()) }

    LaunchedEffect(isPageActive) {
        serviceAvailable = SecondaryHomeAccessibilityService.isAvailable()
        SecondaryHomeAccessibilityService.setCursorVisible(isPageActive && serviceAvailable)
        if (isPageActive && !serviceAvailable) {
            while (true) {
                delay(1000)
                val nowAvailable = SecondaryHomeAccessibilityService.isAvailable()
                if (nowAvailable != serviceAvailable) {
                    serviceAvailable = nowAvailable
                    SecondaryHomeAccessibilityService.setCursorVisible(nowAvailable)
                    if (nowAvailable) break
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SecondaryHomeAccessibilityService.setCursorVisible(false)
        }
    }

    fun triggerHaptic(type: Int = HapticFeedbackConstants.KEYBOARD_TAP) {
        if (hapticEnabled) view.performHapticFeedback(type)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Global Top-Screen Actions (centered horizontally & vertically)
        val actionsScrollState = rememberScrollState()
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.horizontalScroll(
                    state = actionsScrollState,
                    enabled = actionsScrollState.maxValue > 0
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
            GlobalActionChip(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = stringResource(R.string.tools_action_back),
                enabled = serviceAvailable,
                onClick = {
                    triggerHaptic()
                    SecondaryHomeAccessibilityService.performTopGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                }
            )
            GlobalActionChip(
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.tools_action_home),
                enabled = serviceAvailable,
                onClick = {
                    triggerHaptic()
                    SecondaryHomeAccessibilityService.performTopGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                }
            )
            GlobalActionChip(
                icon = Icons.Rounded.Layers,
                label = stringResource(R.string.tools_action_recents),
                enabled = serviceAvailable,
                onClick = {
                    triggerHaptic()
                    SecondaryHomeAccessibilityService.performTopGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                }
            )
            GlobalActionChip(
                icon = Icons.Rounded.Notifications,
                label = stringResource(R.string.tools_action_notifications),
                enabled = serviceAvailable,
                onClick = {
                    triggerHaptic()
                    SecondaryHomeAccessibilityService.openSystemPanel(quickSettings = false)
                }
            )
            GlobalActionChip(
                icon = Icons.Rounded.Tune,
                label = stringResource(R.string.tools_action_quick_settings),
                enabled = serviceAvailable,
                onClick = {
                    triggerHaptic()
                    SecondaryHomeAccessibilityService.openSystemPanel(quickSettings = true)
                }
            )
            GlobalActionChip(
                icon = Icons.Rounded.CameraAlt,
                label = stringResource(R.string.tools_action_screenshot),
                enabled = serviceAvailable,
                onClick = {
                    triggerHaptic()
                    SecondaryHomeAccessibilityService.performTopGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            )
            if (screenSwapEnabled) {
                GlobalActionChip(
                    icon = Icons.Rounded.SwapVert,
                    label = stringResource(R.string.tools_action_swap),
                    enabled = serviceAvailable,
                    onClick = {
                        triggerHaptic()
                        SecondaryHomeAccessibilityService.swapScreens()
                    }
                )
            }
        }
        }

        // Trackpad Surface (or Accessibility Prompt)
        if (!serviceAvailable) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp, vertical = 12.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.tools_accessibility_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tools_accessibility_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    ) {
                        Text(stringResource(R.string.tools_accessibility_open))
                    }
                }
            }
        } else {
            val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop.toFloat() }
            var touchingTrackpad by remember { mutableStateOf(false) }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp, vertical = 12.dp)
                    .pointerInput(hapticEnabled, touchSlop, trackpadSensitivity) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            touchingTrackpad = true
                            val downTime = down.uptimeMillis
                            var lastPos = down.position
                            var totalDist = 0f
                            var longPressed = false
                            var twoFingerMode = false
                            var lastScrollDispatchMs = 0L
                            var pendingScrollDy = 0f
                            var lastTwoFingerY: Float? = null

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    event.changes.forEach { it.consume() }
                                    break
                                }
                                event.changes.forEach { it.consume() }

                                if (pressed.size >= 2) {
                                    twoFingerMode = true
                                    val avgY = (pressed[0].position.y + pressed[1].position.y) * 0.5f
                                    val prevY = lastTwoFingerY
                                    if (prevY != null) {
                                        pendingScrollDy += (avgY - prevY) * 2.2f
                                        val now = pressed[0].uptimeMillis
                                        if (abs(pendingScrollDy) >= 18f && now - lastScrollDispatchMs >= 150L) {
                                            SecondaryHomeAccessibilityService.scrollAtCursor(pendingScrollDy)
                                            pendingScrollDy = 0f
                                            lastScrollDispatchMs = now
                                        }
                                    }
                                    lastTwoFingerY = avgY
                                } else {
                                    lastTwoFingerY = null
                                    val change = pressed.first()
                                    if (!twoFingerMode) {
                                        val dx = change.position.x - lastPos.x
                                        val dy = change.position.y - lastPos.y
                                        totalDist += hypot(dx, dy)
                                        if (dx != 0f || dy != 0f) {
                                            SecondaryHomeAccessibilityService.moveCursorBy(dx * trackpadSensitivity, dy * trackpadSensitivity)
                                        }
                                        if (!longPressed && totalDist < touchSlop && (change.uptimeMillis - downTime) >= 460L) {
                                            longPressed = true
                                            triggerHaptic(HapticFeedbackConstants.LONG_PRESS)
                                            SecondaryHomeAccessibilityService.longPressAtCursor()
                                        }
                                    }
                                    lastPos = change.position
                                }
                            }

                            if (!twoFingerMode && !longPressed && totalDist < touchSlop) {
                                triggerHaptic(HapticFeedbackConstants.KEYBOARD_TAP)
                                SecondaryHomeAccessibilityService.tapAtCursor()
                            } else if (twoFingerMode && abs(pendingScrollDy) >= 12f) {
                                SecondaryHomeAccessibilityService.scrollAtCursor(pendingScrollDy)
                            }
                            touchingTrackpad = false
                        }
                    },
                shape = RoundedCornerShape(28.dp),
                color = if (touchingTrackpad) {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (touchingTrackpad) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
                    }
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mouse,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (touchingTrackpad) 0.9f else 0.55f),
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = stringResource(R.string.tools_page_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                        Text(
                            text = stringResource(R.string.tools_trackpad_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalActionChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (enabled) 0.90f else 0.45f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
