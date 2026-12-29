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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    hasPocketHubPage: Boolean = false,
    pocketHubLiveOnOtherScreen: Boolean = false,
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
            val isHubDot = hasPocketHubPage && index == pageCount - 1
            val dotColor by androidx.compose.animation.animateColorAsState(
                targetValue = when {
                    selected -> MaterialTheme.colorScheme.primary
                    isHubDot && pocketHubLiveOnOtherScreen -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    else -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.4f)
                },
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
            } else if (hasPocketHubPage && index == pageCount - 1) {
                MiniGamepadIndicatorIcon(
                    color = dotColor,
                    selected = selected,
                    contentDescription = stringResource(R.string.game_hub_title),
                    modifier = Modifier.clickable { onSelectPage(index) }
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

@Composable
private fun MiniGamepadIndicatorIcon(
    color: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val w = if (selected) 16.dp else 14.dp
    val h = if (selected) 10.dp else 9.dp
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .size(width = w, height = h)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val sw = size.width
        val sh = size.height
        val corner = sh * 0.48f
        // Main pill body (clean, bold silhouette readable even at 9dp height)
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
            size = androidx.compose.ui.geometry.Size(sw, sh),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
        )
        // Subtle dark cutouts for D-pad (left) and 2 face buttons (right)
        val cutout = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)
        val dpadCx = sw * 0.30f
        val dpadCy = sh * 0.50f
        val armLen = sh * 0.44f
        val armThick = sh * 0.16f
        drawRect(
            color = cutout,
            topLeft = androidx.compose.ui.geometry.Offset(dpadCx - armLen / 2f, dpadCy - armThick / 2f),
            size = androidx.compose.ui.geometry.Size(armLen, armThick)
        )
        drawRect(
            color = cutout,
            topLeft = androidx.compose.ui.geometry.Offset(dpadCx - armThick / 2f, dpadCy - armLen / 2f),
            size = androidx.compose.ui.geometry.Size(armThick, armLen)
        )
        val btnR = sh * 0.12f
        drawCircle(
            color = cutout,
            radius = btnR,
            center = androidx.compose.ui.geometry.Offset(sw * 0.66f, sh * 0.58f)
        )
        drawCircle(
            color = cutout,
            radius = btnR,
            center = androidx.compose.ui.geometry.Offset(sw * 0.77f, sh * 0.40f)
        )
    }
}

internal enum class ResizeCorner { TOP_START, TOP_END, BOTTOM_START, BOTTOM_END }

private enum class BottomHubTab { TRACKPAD, MEDIA, NOTES, STOPWATCH, SYSTEM }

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
    val prefs by com.pocketlauncher.data.LauncherSettings.prefs.collectAsState()
    var serviceAvailable by remember { mutableStateOf(SecondaryHomeAccessibilityService.isAvailable()) }
    var activeTab by remember {
        mutableStateOf(
            runCatching { BottomHubTab.valueOf(prefs.bottomHubDefaultTab) }
                .getOrDefault(BottomHubTab.TRACKPAD)
        )
    }
    var tabMenuExpanded by remember { mutableStateOf(false) }
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current

    val allTabItemsByKey = remember {
        mapOf(
            "TRACKPAD" to Triple(BottomHubTab.TRACKPAD, Icons.Rounded.Mouse, R.string.tools_tab_trackpad),
            "MEDIA" to Triple(BottomHubTab.MEDIA, Icons.Rounded.MusicNote, R.string.tools_tab_media),
            "NOTES" to Triple(BottomHubTab.NOTES, Icons.Rounded.EditNote, R.string.tools_tab_notes),
            "STOPWATCH" to Triple(BottomHubTab.STOPWATCH, Icons.Rounded.Timer, R.string.tools_tab_stopwatch),
            "SYSTEM" to Triple(BottomHubTab.SYSTEM, Icons.Rounded.Tune, R.string.tools_tab_system)
        )
    }
    val tabItems = remember(prefs.bottomHubTabOrder, prefs.enabledBottomHubTabs) {
        com.pocketlauncher.data.LauncherSettings
            .resolveOrderedEnabledTabs(prefs.bottomHubTabOrder, prefs.enabledBottomHubTabs)
            .mapNotNull { allTabItemsByKey[it] }
            .ifEmpty { allTabItemsByKey.values.toList() }
    }
    LaunchedEffect(tabItems) {
        if (tabItems.none { it.first == activeTab }) {
            val fallback = runCatching { BottomHubTab.valueOf(prefs.bottomHubDefaultTab) }.getOrNull()
            activeTab = if (fallback != null && tabItems.any { it.first == fallback }) fallback else tabItems.first().first
        }
    }

    val activeGameHubHost by com.pocketlauncher.data.games.GameLibraryRepository.activeHostScreen.collectAsState()
    val gameHubActive = activeGameHubHost != null

    LaunchedEffect(isPageActive, activeTab, gameHubActive) {
        serviceAvailable = SecondaryHomeAccessibilityService.isAvailable()
        val showCursor = isPageActive && serviceAvailable && activeTab == BottomHubTab.TRACKPAD && !gameHubActive
        SecondaryHomeAccessibilityService.setCursorVisible(showCursor)
        if (isPageActive && !serviceAvailable && !gameHubActive) {
            while (true) {
                delay(1000)
                val nowAvailable = SecondaryHomeAccessibilityService.isAvailable()
                if (nowAvailable != serviceAvailable) {
                    serviceAvailable = nowAvailable
                    SecondaryHomeAccessibilityService.setCursorVisible(nowAvailable && activeTab == BottomHubTab.TRACKPAD && !gameHubActive)
                    if (nowAvailable) break
                }
            }
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isPageActive, activeTab, gameHubActive) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    SecondaryHomeAccessibilityService.setCursorVisible(false)
                }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    serviceAvailable = SecondaryHomeAccessibilityService.isAvailable()
                    SecondaryHomeAccessibilityService.setCursorVisible(
                        isPageActive && serviceAvailable && activeTab == BottomHubTab.TRACKPAD && !gameHubActive
                    )
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SecondaryHomeAccessibilityService.setCursorVisible(false)
        }
    }

    fun triggerHaptic(type: Int = HapticFeedbackConstants.KEYBOARD_TAP) {
        if (hapticEnabled) view.performHapticFeedback(type)
    }

    fun triggerTrackpadClickHaptic(type: Int) {
        if (hapticEnabled && prefs.trackpadHapticEnabled) {
            view.performHapticFeedback(type)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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

                // Panel mode dropdown button
                val currentTabItem = tabItems.firstOrNull { it.first == activeTab } ?: tabItems.first()
                val arrowRotation by animateFloatAsState(
                    targetValue = if (tabMenuExpanded) 180f else 0f,
                    animationSpec = if (animationsEnabled) tween(200) else tween(0),
                    label = "hubTabArrow"
                )
                Box {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                triggerHaptic()
                                tabMenuExpanded = true
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = currentTabItem.second,
                                    contentDescription = stringResource(currentTabItem.third),
                                    modifier = Modifier.size(20.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { rotationZ = arrowRotation }
                                )
                            }
                            Text(
                                text = stringResource(currentTabItem.third),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = tabMenuExpanded,
                        onDismissRequest = { tabMenuExpanded = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        tabItems.forEach { (tab, icon, labelRes) ->
                            val selected = activeTab == tab
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(labelRes),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    triggerHaptic()
                                    activeTab = tab
                                    tabMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        val currentIdx = tabItems.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)
        val canGoPrev = currentIdx > 0
        val canGoNext = currentIdx < tabItems.lastIndex
        val arrowShape = RoundedCornerShape(14.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (tabItems.size > 1) {
                Surface(
                    shape = arrowShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(width = 36.dp, height = 56.dp)
                        .alpha(if (canGoPrev) 1f else 0.30f)
                        .clip(arrowShape)
                        .clickable(enabled = canGoPrev) {
                            triggerHaptic()
                            activeTab = tabItems[currentIdx - 1].first
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.tools_panel_prev),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    val initialIdx = tabItems.indexOfFirst { it.first == initialState }.coerceAtLeast(0)
                    val targetIdx = tabItems.indexOfFirst { it.first == targetState }.coerceAtLeast(0)
                    val forward = targetIdx >= initialIdx
                    if (animationsEnabled) {
                        (slideInHorizontally(tween(240)) { if (forward) it else -it } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200)) { if (forward) -it else it } + fadeOut(tween(140)))
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                label = "bottomHubTabHorizontalTransition"
            ) { tab ->
                val contentModifier = Modifier.fillMaxSize()
                when (tab) {
                    BottomHubTab.MEDIA -> BottomHubMediaTab(hapticEnabled = hapticEnabled, modifier = contentModifier)
                    BottomHubTab.NOTES -> BottomHubNotesTab(modifier = contentModifier)
                    BottomHubTab.STOPWATCH -> BottomHubStopwatchTab(hapticEnabled = hapticEnabled, modifier = contentModifier)
                    BottomHubTab.SYSTEM -> BottomHubSystemTab(modifier = contentModifier)
                    BottomHubTab.TRACKPAD -> {
                if (!serviceAvailable) {
                    Surface(
                        modifier = contentModifier,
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
                    var lastTapUpTimeMs by remember { mutableStateOf(0L) }

                    val scrollMultiplier = prefs.trackpadScrollSensitivity * if (prefs.trackpadInvertScroll) -1f else 1f
                    Surface(
                        modifier = contentModifier,
                        shape = RoundedCornerShape(28.dp),
                        color = if (touchingTrackpad) {
                            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (touchingTrackpad) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
                            }
                        )
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Main trackpad surface + sibling quick keyboard button so gestures never collide
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(hapticEnabled, touchSlop, trackpadSensitivity, scrollMultiplier) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            down.consume()
                                            touchingTrackpad = true
                                            val downTime = down.uptimeMillis
                                            val isDoubleTapDragCandidate = (downTime - lastTapUpTimeMs) <= 280L
                                            var dragHoldStarted = false
                                            var lastPos = down.position
                                            var totalDist = 0f
                                            var longPressed = false
                                            var twoFingerMode = false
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
                                                    if (dragHoldStarted) {
                                                        dragHoldStarted = false
                                                        SecondaryHomeAccessibilityService.setDragHold(false)
                                                    }
                                                    twoFingerMode = true
                                                    val avgY = (pressed[0].position.y + pressed[1].position.y) * 0.5f
                                                    val prevY = lastTwoFingerY
                                                    if (prevY != null) {
                                                        val dy = (avgY - prevY) * 2.8f * scrollMultiplier
                                                        if (abs(dy) >= 2f) {
                                                            SecondaryHomeAccessibilityService.scrollAtCursor(dy)
                                                        }
                                                    }
                                                    lastTwoFingerY = avgY
                                                } else {
                                                    if (lastTwoFingerY != null) {
                                                        SecondaryHomeAccessibilityService.endCursorScroll()
                                                        lastTwoFingerY = null
                                                    }
                                                    val change = pressed.first()
                                                    if (!twoFingerMode) {
                                                        val dx = change.position.x - lastPos.x
                                                        val dy = change.position.y - lastPos.y
                                                        totalDist += hypot(dx, dy)
                                                        if (isDoubleTapDragCandidate && !dragHoldStarted && totalDist >= touchSlop * 0.5f) {
                                                            dragHoldStarted = true
                                                            triggerTrackpadClickHaptic(HapticFeedbackConstants.KEYBOARD_TAP)
                                                            SecondaryHomeAccessibilityService.setDragHold(true)
                                                        }
                                                        if (dx != 0f || dy != 0f) {
                                                            SecondaryHomeAccessibilityService.moveCursorBy(dx * trackpadSensitivity, dy * trackpadSensitivity)
                                                        }
                                                        if (!isDoubleTapDragCandidate && !longPressed && totalDist < touchSlop && (change.uptimeMillis - downTime) >= 460L) {
                                                            longPressed = true
                                                            triggerTrackpadClickHaptic(HapticFeedbackConstants.LONG_PRESS)
                                                            SecondaryHomeAccessibilityService.longPressAtCursor()
                                                        }
                                                    }
                                                    lastPos = change.position
                                                }
                                            }

                                            if (twoFingerMode) {
                                                SecondaryHomeAccessibilityService.endCursorScroll()
                                            }
                                            if (dragHoldStarted) {
                                                SecondaryHomeAccessibilityService.setDragHold(false)
                                                lastTapUpTimeMs = 0L
                                            } else if (!twoFingerMode && !longPressed && totalDist < touchSlop) {
                                                val now = android.os.SystemClock.uptimeMillis()
                                                if (isDoubleTapDragCandidate) {
                                                    lastTapUpTimeMs = 0L
                                                    triggerTrackpadClickHaptic(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    SecondaryHomeAccessibilityService.doubleTapAtCursor()
                                                } else {
                                                    lastTapUpTimeMs = now
                                                    triggerTrackpadClickHaptic(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    SecondaryHomeAccessibilityService.tapAtCursor()
                                                }
                                            } else {
                                                lastTapUpTimeMs = 0L
                                            }
                                            touchingTrackpad = false
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mouse,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (touchingTrackpad) 0.9f else 0.55f),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tools_trackpad_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Quick keyboard button in bottom-left corner (sibling to trackpad pointerInput)
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .clickable {
                                        triggerHaptic()
                                        SecondaryHomeAccessibilityService.showKeyboard(view)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Keyboard,
                                        contentDescription = stringResource(R.string.tools_trackpad_keyboard),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            }

                            // Lateral fine-scroll wheel strip
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                                    .pointerInput(scrollMultiplier) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            down.consume()
                                            var lastY = down.position.y
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                                if (change == null || !change.pressed) {
                                                    change?.consume()
                                                    break
                                                }
                                                change.consume()
                                                val dy = (change.position.y - lastY) * 3.0f * scrollMultiplier
                                                lastY = change.position.y
                                                if (abs(dy) >= 2f) {
                                                    SecondaryHomeAccessibilityService.scrollAtCursor(dy)
                                                }
                                            }
                                            SecondaryHomeAccessibilityService.endCursorScroll()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UnfoldMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            }
            }

            if (tabItems.size > 1) {
                Surface(
                    shape = arrowShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(width = 36.dp, height = 56.dp)
                        .alpha(if (canGoNext) 1f else 0.30f)
                        .clip(arrowShape)
                        .clickable(enabled = canGoNext) {
                            triggerHaptic()
                            activeTab = tabItems[currentIdx + 1].first
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.tools_panel_next),
                            modifier = Modifier.size(22.dp)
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
