package com.pocketlauncher.ui.widgets

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.pocketlauncher.R
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.widget.AppWidgetGroup
import com.pocketlauncher.ui.components.drawerBottomBleed
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

@Composable
fun WidgetPickerSheet(
    widgetHostManager: WidgetHostManager,
    gridConfig: GridConfig,
    hapticEnabled: Boolean,
    drawerTransparency: Float,
    isPhone: Boolean,
    isDraggingWidgetOut: Boolean,
    gameHubEnabled: Boolean = false,
    onSelectHubWidget: ((com.pocketlauncher.data.HubWidgetType) -> Unit)? = null,
    onSelectWidgetAuto: (WidgetOption) -> Unit,
    onDragWidgetOutStart: (WidgetOption, fingerRootPos: Offset) -> Unit,
    onDragWidgetOutMove: (delta: Offset) -> Unit,
    onDragWidgetOutEnd: () -> Unit,
    onPullFractionChange: (Float) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { 160.dp.toPx() }
    val maxBlurFadePx = with(density) { 260.dp.toPx() }
    val pullAnim = remember { Animatable(0f) }

    var groups by remember { mutableStateOf<List<AppWidgetGroup>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    val initialCardFocus = remember { FocusRequester() }
    var initialFocusRequested by remember { mutableStateOf(false) }

    BackHandler(enabled = !isDraggingWidgetOut) { onDismiss() }

    LaunchedEffect(gridConfig) {
        groups = widgetHostManager.loadGroupedWidgets(gridConfig)
    }

    LaunchedEffect(groups.isNotEmpty(), onSelectHubWidget != null) {
        if (!initialFocusRequested && (onSelectHubWidget != null || groups.isNotEmpty())) {
            initialFocusRequested = true
            runCatching { initialCardFocus.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { pullAnim.value }.collect { offset ->
            onPullFractionChange((offset / maxBlurFadePx).coerceIn(0f, 1f))
        }
    }

    val filteredGroups = remember(groups, searchQuery) {
        if (searchQuery.isBlank()) {
            groups
        } else {
            groups.mapNotNull { group ->
                if (group.appLabel.contains(searchQuery, ignoreCase = true)) {
                    group
                } else {
                    val matchingWidgets = group.widgets.filter {
                        it.label.contains(searchQuery, ignoreCase = true)
                    }
                    if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
                }
            }
        }
    }

    val pullNestedScroll = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    coroutineScope.launch {
                        pullAnim.snapTo((pullAnim.value + available.y).coerceAtLeast(0f))
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && pullAnim.value > 0f) {
                    val consumedY = available.y.coerceAtLeast(-pullAnim.value)
                    coroutineScope.launch {
                        pullAnim.snapTo((pullAnim.value + consumedY).coerceAtLeast(0f))
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pullAnim.value > 0f) {
                    if (pullAnim.value > dismissThresholdPx) {
                        onDismiss()
                    } else {
                        pullAnim.animateTo(0f)
                    }
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(if (isDraggingWidgetOut) 0f else 1f)
            .background(Color.Transparent)
            .clickable(
                enabled = !isDraggingWidgetOut,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = if (isPhone) Alignment.BottomCenter else Alignment.Center
    ) {
        val pickerShape = com.pocketlauncher.ui.components.drawerShape
        val pickerColor = com.pocketlauncher.ui.components.drawerSurfaceColor(drawerTransparency)
        Surface(
            shape = pickerShape,
            color = pickerColor,
            tonalElevation = 0.dp,
            modifier = (if (isPhone) Modifier.fillMaxWidth().fillMaxHeight(0.75f) else Modifier.fillMaxWidth(0.75f).fillMaxHeight())
                .nestedScroll(pullNestedScroll)
                .graphicsLayer {
                    translationY = pullAnim.value
                }
                .drawerBottomBleed(pickerColor)
                .onPreviewKeyEvent { ev ->
                    val native = ev.nativeKeyEvent
                    if (native.action == KeyEvent.ACTION_DOWN &&
                        (native.keyCode == KeyEvent.KEYCODE_BUTTON_B || native.keyCode == KeyEvent.KEYCODE_BACK)
                    ) {
                        onDismiss()
                        true
                    } else false
                }
                .clickable(
                    enabled = !isDraggingWidgetOut,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(com.pocketlauncher.ui.components.etchedGlass())
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    coroutineScope.launch { pullAnim.snapTo(0f) }
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    coroutineScope.launch {
                                        pullAnim.snapTo((pullAnim.value + dragAmount).coerceAtLeast(0f))
                                    }
                                },
                                onDragEnd = {
                                    if (pullAnim.value > dismissThresholdPx) {
                                        onDismiss()
                                    } else {
                                        coroutineScope.launch { pullAnim.animateTo(0f) }
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch { pullAnim.animateTo(0f) }
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                        )
                    }

                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.search_widgets_placeholder)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (onSelectHubWidget != null) {
                        val hubEntries = buildList {
                            add(Triple(com.pocketlauncher.data.HubWidgetType.SEARCH_BAR, R.string.pocket_hub_widget_search_bar_title, Icons.Rounded.Search))
                            if (gameHubEnabled) {
                                add(Triple(com.pocketlauncher.data.HubWidgetType.LAST_PLAYED, R.string.pocket_hub_widget_last_played_title, Icons.Rounded.PlayArrow))
                                add(Triple(com.pocketlauncher.data.HubWidgetType.RECENTS, R.string.pocket_hub_widget_recents_title, Icons.Rounded.History))
                                add(Triple(com.pocketlauncher.data.HubWidgetType.ACHIEVEMENTS, R.string.pocket_hub_widget_achievements_title, Icons.Rounded.EmojiEvents))
                                add(Triple(com.pocketlauncher.data.HubWidgetType.FAVORITES, R.string.pocket_hub_widget_favorites_title, Icons.Rounded.Star))
                                add(Triple(com.pocketlauncher.data.HubWidgetType.ACTIVITY_LOG, R.string.pocket_hub_widget_activity_log_title, Icons.Rounded.BarChart))
                                add(Triple(com.pocketlauncher.data.HubWidgetType.SURPRISE_ME, R.string.pocket_hub_widget_surprise_me_title, Icons.Rounded.Casino))
                            }
                        }
                        val q = searchQuery.trim()
                        val matchesHub = q.isBlank() || "pockethub".contains(q, ignoreCase = true) || "pocketlauncher".contains(q, ignoreCase = true)
                        item(key = "__pockethub_widgets__") {
                            val colors = MaterialTheme.colorScheme
                            val visibleHub = hubEntries.filter { (_, titleRes, _) ->
                                matchesHub || stringResource(titleRes).contains(q, ignoreCase = true)
                            }
                            if (visibleHub.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = colors.primaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.SportsEsports,
                                                    contentDescription = null,
                                                    tint = colors.onPrimaryContainer,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "PocketHub",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface
                                        )
                                    }
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(visibleHub, key = { it.first.name }) { (type, titleRes, icon) ->
                                            var hubCardFocused by remember { mutableStateOf(false) }
                                            val isFirstHubCard = visibleHub.firstOrNull()?.first == type
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = if (hubCardFocused) {
                                                    colors.primaryContainer.copy(alpha = 0.35f)
                                                } else {
                                                    colors.surfaceContainerHigh.copy(alpha = 0.92f)
                                                },
                                                border = if (hubCardFocused) {
                                                    BorderStroke(2.5.dp, colors.primary)
                                                } else null,
                                                modifier = Modifier
                                                    .width(142.dp)
                                                    .height(102.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .then(if (isFirstHubCard) Modifier.focusRequester(initialCardFocus) else Modifier)
                                                    .onFocusChanged { hubCardFocused = it.isFocused }
                                                    .onPreviewKeyEvent { ev ->
                                                        val native = ev.nativeKeyEvent
                                                        if (native.action == KeyEvent.ACTION_DOWN &&
                                                            (native.keyCode == KeyEvent.KEYCODE_BUTTON_A || native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == KeyEvent.KEYCODE_ENTER)
                                                        ) {
                                                            onSelectHubWidget(type)
                                                            true
                                                        } else false
                                                    }
                                                    .focusable()
                                                    .clickable { onSelectHubWidget(type) }
                                            ) {
                                                Column(
                                                    verticalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(12.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = colors.primaryContainer,
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = icon,
                                                                    contentDescription = null,
                                                                    tint = colors.onPrimaryContainer,
                                                                    modifier = Modifier.size(17.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "${type.defaultColSpan}×${type.defaultRowSpan}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurfaceVariant
                                                        )
                                                    }
                                                    Text(
                                                        text = stringResource(titleRes),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(filteredGroups, key = { it.packageName }) { group ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                if (group.appIcon != null) {
                                    Image(
                                        bitmap = group.appIcon,
                                        contentDescription = group.appLabel,
                                        modifier = Modifier.size(26.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Widgets,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = group.appLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                items(
                                    items = group.widgets,
                                    key = { it.providerInfo.provider.flattenToShortString() }
                                ) { widget ->
                                    var cardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                                    var widgetCardFocused by remember { mutableStateOf(false) }
                                    val isFirstSystemWidget = onSelectHubWidget == null &&
                                        filteredGroups.firstOrNull()?.packageName == group.packageName &&
                                        group.widgets.firstOrNull()?.providerInfo?.provider == widget.providerInfo.provider
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        tonalElevation = if (widgetCardFocused) 6.dp else 2.dp,
                                        border = if (widgetCardFocused) {
                                            BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                                        } else {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                        },
                                        modifier = Modifier
                                            .width(152.dp)
                                            .then(if (isFirstSystemWidget) Modifier.focusRequester(initialCardFocus) else Modifier)
                                            .onFocusChanged { widgetCardFocused = it.isFocused }
                                            .onPreviewKeyEvent { ev ->
                                                val native = ev.nativeKeyEvent
                                                if (native.action == KeyEvent.ACTION_DOWN &&
                                                    (native.keyCode == KeyEvent.KEYCODE_BUTTON_A || native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || native.keyCode == KeyEvent.KEYCODE_ENTER)
                                                ) {
                                                    onSelectWidgetAuto(widget)
                                                    true
                                                } else false
                                            }
                                            .focusable()
                                            .onGloballyPositioned { coords ->
                                                cardOriginInRoot = coords.positionInRoot()
                                            }
                                            .pointerInput(widget.providerInfo.provider) {
                                                awaitEachGesture {
                                                    var startedDragOut = false
                                                    try {
                                                        val down = awaitFirstDown(requireUnconsumed = false)
                                                        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                                        val touchSlop = viewConfiguration.touchSlop
                                                        val downTime = android.os.SystemClock.uptimeMillis()
                                                        var longPressTriggered = false
                                                        var preDrag = Offset.Zero

                                                        while (true) {
                                                            val event = if (!longPressTriggered) {
                                                                val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                                                    .coerceAtLeast(1L)
                                                                val timed = withTimeoutOrNull(rem) {
                                                                    awaitPointerEvent(PointerEventPass.Main)
                                                                }
                                                                if (timed == null) {
                                                                    longPressTriggered = true
                                                                    if (hapticEnabled) {
                                                                        view.performHapticFeedback(
                                                                            HapticFeedbackConstants.LONG_PRESS
                                                                        )
                                                                    }
                                                                    startedDragOut = true
                                                                    onDragWidgetOutStart(
                                                                        widget,
                                                                        cardOriginInRoot + down.position
                                                                    )
                                                                    continue
                                                                }
                                                                timed
                                                            } else {
                                                                awaitPointerEvent(PointerEventPass.Main)
                                                            }

                                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                            if (change == null || !change.pressed) {
                                                                if (!longPressTriggered &&
                                                                    hypot(preDrag.x, preDrag.y) <= touchSlop
                                                                ) {
                                                                    onSelectWidgetAuto(widget)
                                                                } else if (startedDragOut) {
                                                                    startedDragOut = false
                                                                    onDragWidgetOutEnd()
                                                                }
                                                                break
                                                            }

                                                            val delta = change.positionChange()
                                                            if (!longPressTriggered) {
                                                                preDrag += delta
                                                                if (hypot(preDrag.x, preDrag.y) > touchSlop) {
                                                                    break
                                                                }
                                                            } else if (delta != Offset.Zero) {
                                                                change.consume()
                                                                onDragWidgetOutMove(delta)
                                                            }
                                                        }
                                                    } finally {
                                                        if (startedDragOut) {
                                                            onDragWidgetOutEnd()
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = widget.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "${widget.colSpan}×${widget.rowSpan}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(
                                                            horizontal = 6.dp,
                                                            vertical = 2.dp
                                                        )
                                                    )
                                                }
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(78.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val previewLayoutId = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                                    widget.providerInfo.previewLayout
                                                } else {
                                                    0
                                                }
                                                if (previewLayoutId != 0 && widget.providerInfo.previewImage == 0) {
                                                    val pkg = widget.providerInfo.provider.packageName
                                                    androidx.compose.ui.viewinterop.AndroidView(
                                                        factory = { ctx ->
                                                            android.widget.FrameLayout(ctx).apply {
                                                                val previewView = runCatching {
                                                                    android.widget.RemoteViews(pkg, previewLayoutId).apply(ctx, this)
                                                                }.getOrNull()
                                                                if (previewView != null) {
                                                                    addView(
                                                                        previewView,
                                                                        android.widget.FrameLayout.LayoutParams(
                                                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(6.dp)
                                                    )
                                                } else if (widget.preview != null) {
                                                    Image(
                                                        bitmap = widget.preview,
                                                        contentDescription = widget.label,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(6.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Widgets,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
