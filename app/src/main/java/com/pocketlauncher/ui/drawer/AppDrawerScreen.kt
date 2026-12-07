package com.pocketlauncher.ui.drawer

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import kotlin.math.hypot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import kotlin.math.abs
import com.pocketlauncher.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.CategoryBarPosition
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher

@Composable
fun AppDrawerScreen(
    apps: List<AppInfo>,
    screenSettings: ScreenSettings,
    isDraggingAppOut: Boolean = false,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit = {},
    onAppLongClick: (AppInfo, IntRect) -> Unit,
    onDragAppOutStart: (AppInfo, Offset) -> Unit = { _, _ -> },
    onDragAppOutMove: (Offset) -> Unit = {},
    onDragAppOutEnd: () -> Unit = {},
    onHideCategory: (AppCategory) -> Unit = {},
    onReorderCategories: (List<AppCategory>) -> Unit = {},
    onOpenDrawerSettings: () -> Unit = {},
    gamepadDispatcher: GamepadDispatcher? = null,
    onPullFractionChange: (Float) -> Unit = {},
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    val packVersion by IconPackManager.packVersion.collectAsState()

    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 72.dp.toPx() }
    val maxBlurFadePx = with(density) { 260.dp.toPx() }
    val coroutineScope = rememberCoroutineScope()
    val pullAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        snapshotFlow { pullAnim.value }.collect { offset ->
            onPullFractionChange((offset / maxBlurFadePx).coerceIn(0f, 1f))
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val view = LocalView.current
    val gridColumns = if (isLandscape) screenSettings.drawerColumns else screenSettings.drawerColumns.coerceAtMost(5)
    var focusedIndex by remember { mutableStateOf(-1) }
    var scrollRequestTick by remember { mutableStateOf(0) }
    var lastGamepadFocusTick by remember { mutableStateOf(0) }
    var recyclerViewRef by remember { mutableStateOf<RecyclerView?>(null) }

    LaunchedEffect(focusedIndex, lastGamepadFocusTick) {
        if (focusedIndex >= 0) {
            kotlinx.coroutines.delay(3000L)
            focusedIndex = -1
        }
    }

    val fullCategoryOrder = remember(screenSettings.categoryOrder) {
        (screenSettings.categoryOrder + AppCategory.entries).distinct()
    }

    val visibleCategories = remember(
        apps,
        screenSettings.hiddenPackages,
        fullCategoryOrder,
        screenSettings.hiddenCategories
    ) {
        val visible = apps.filterNot { it.packageName in screenSettings.hiddenPackages }
        val nonEmpty = visible.map { it.category }.toSet()
        fullCategoryOrder.filter { cat ->
            cat !in screenSettings.hiddenCategories && (cat == AppCategory.ALL || cat in nonEmpty)
        }
    }

    LaunchedEffect(visibleCategories) {
        if (selectedCategory !in visibleCategories) {
            selectedCategory = visibleCategories.firstOrNull() ?: AppCategory.ALL
        }
    }

    val filteredApps = remember(
        apps,
        selectedCategory,
        searchQuery,
        screenSettings.showCategories,
        screenSettings.hiddenPackages,
        visibleCategories
    ) {
        val visible = apps.filterNot { it.packageName in screenSettings.hiddenPackages }
        if (searchQuery.isNotBlank()) {
            visible.filter { it.label.contains(searchQuery, ignoreCase = true) }
        } else if (!screenSettings.showCategories || selectedCategory == AppCategory.ALL || visibleCategories.isEmpty()) {
            visible
        } else {
            visible.filter { it.category == selectedCategory }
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
                    if (pullAnim.value > dismissThresholdPx || available.y > 1200f) {
                        onBackToHome()
                    } else {
                        pullAnim.animateTo(0f)
                    }
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(filteredApps.size) {
        if (focusedIndex >= filteredApps.size) {
            focusedIndex = if (filteredApps.isNotEmpty()) 0 else -1
        }
    }

    gamepadDispatcher?.handler = { action ->
        when (action) {
            GamepadAction.DPAD_LEFT,
            GamepadAction.DPAD_RIGHT,
            GamepadAction.DPAD_UP,
            GamepadAction.DPAD_DOWN -> {
                if (filteredApps.isEmpty()) {
                    true
                } else {
                    val cur = if (focusedIndex < 0) 0 else focusedIndex
                    val next = when (action) {
                        GamepadAction.DPAD_LEFT -> (cur - 1).coerceAtLeast(0)
                        GamepadAction.DPAD_RIGHT -> (cur + 1).coerceAtMost(filteredApps.lastIndex)
                        GamepadAction.DPAD_UP -> (cur - gridColumns).coerceAtLeast(0)
                        GamepadAction.DPAD_DOWN -> (cur + gridColumns).coerceAtMost(filteredApps.lastIndex)
                        else -> cur
                    }
                    focusedIndex = next
                    scrollRequestTick++
                    lastGamepadFocusTick++
                    true
                }
            }
            GamepadAction.BUTTON_A -> {
                val target = focusedIndex.takeIf { it in filteredApps.indices }
                    ?: if (filteredApps.isNotEmpty()) 0 else -1
                if (target in filteredApps.indices) {
                    onLaunchApp(filteredApps[target])
                }
                true
            }
            GamepadAction.BUTTON_A_LONG -> {
                val target = focusedIndex.takeIf { it in filteredApps.indices }
                    ?: if (filteredApps.isNotEmpty()) 0 else -1
                if (target in filteredApps.indices) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onLaunchOppositeScreen(filteredApps[target])
                }
                true
            }
            GamepadAction.BUTTON_B -> {
                onBackToHome()
                true
            }
            GamepadAction.BUTTON_L1 -> {
                if (screenSettings.showCategories && visibleCategories.isNotEmpty()) {
                    val curIdx = visibleCategories.indexOf(selectedCategory).coerceAtLeast(0)
                    val prevIdx = (curIdx - 1).coerceAtLeast(0)
                    selectedCategory = visibleCategories[prevIdx]
                    focusedIndex = 0
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.BUTTON_R1 -> {
                if (screenSettings.showCategories && visibleCategories.isNotEmpty()) {
                    val curIdx = visibleCategories.indexOf(selectedCategory).coerceAtLeast(0)
                    val nextIdx = (curIdx + 1).coerceAtMost(visibleCategories.lastIndex)
                    selectedCategory = visibleCategories[nextIdx]
                    focusedIndex = 0
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.BUTTON_L2 -> {
                if (filteredApps.isNotEmpty()) {
                    focusedIndex = 0
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.BUTTON_R2 -> {
                if (filteredApps.isNotEmpty()) {
                    focusedIndex = filteredApps.lastIndex
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.BUTTON_Y -> {
                onBackToHome()
                true
            }
            GamepadAction.BUTTON_START -> {
                val target = focusedIndex.takeIf { it in filteredApps.indices }
                    ?: if (filteredApps.isNotEmpty()) 0 else -1
                if (target in filteredApps.indices) {
                    val itemView = recyclerViewRef?.findViewHolderForAdapterPosition(target)?.itemView
                    val rect = if (itemView != null) {
                        val loc = IntArray(2)
                        itemView.getLocationInWindow(loc)
                        IntRect(loc[0], loc[1], loc[0] + itemView.width, loc[1] + itemView.height)
                    } else {
                        IntRect(100, 100, 200, 200)
                    }
                    onAppLongClick(filteredApps[target], rect)
                }
                true
            }
            GamepadAction.BUTTON_SELECT -> true
            GamepadAction.BUTTON_X -> false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) {
                            focusedIndex = -1
                        }
                    }
                }
            }
            .alpha(if (isDraggingAppOut) 0f else 1f)
            .background(Color.Transparent)
            .clickable(
                enabled = !isDraggingAppOut,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBackToHome
            )
            .padding(top = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.89f),
            tonalElevation = 8.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullNestedScroll)
                .graphicsLayer {
                    translationY = pullAnim.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                // Pixel Launcher drag handle + search bar (pull down anywhere here dismisses)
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
                                        onBackToHome()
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

                    // Pixel-style pill search bar + quick Settings button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(R.string.search_apps_placeholder)) },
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
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = onOpenDrawerSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                var categoryMenuTarget by remember { mutableStateOf<AppCategory?>(null) }

                if (isLandscape) {
                    val categoryRail: @Composable () -> Unit = {
                        val railListState = rememberLazyListState()
                        var localCategories by remember { mutableStateOf(visibleCategories) }
                        var draggingCategory by remember { mutableStateOf<AppCategory?>(null) }
                        var dragOffsetY by remember { mutableStateOf(0f) }
                        var hasDraggedCategory by remember { mutableStateOf(false) }
                        val dragSlopPx = with(density) { 8.dp.toPx() }
                        val defaultStepPx = with(density) { 42.dp.toPx() }

                        LaunchedEffect(visibleCategories, draggingCategory) {
                            if (draggingCategory == null) {
                                localCategories = visibleCategories
                            }
                        }

                        LazyColumn(
                            state = railListState,
                            userScrollEnabled = draggingCategory == null,
                            modifier = Modifier
                                .width(138.dp)
                                .fillMaxHeight()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainer,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(localCategories, key = { it.name }) { category ->
                                val isDraggingThis = draggingCategory == category && hasDraggedCategory
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDraggingThis) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDraggingThis) {
                                                translationY = dragOffsetY
                                                scaleX = 1.04f
                                                scaleY = 1.04f
                                            }
                                        }
                                        .pointerInput(category, visibleCategories, fullCategoryOrder) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                    draggingCategory = category
                                                    dragOffsetY = 0f
                                                    hasDraggedCategory = false
                                                    categoryMenuTarget = category
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
                                                    if (!hasDraggedCategory && abs(dragOffsetY) > dragSlopPx) {
                                                        hasDraggedCategory = true
                                                        categoryMenuTarget = null
                                                    }
                                                    if (hasDraggedCategory) {
                                                        val stepPx = railListState.layoutInfo.visibleItemsInfo
                                                            .firstOrNull { it.key == category.name }
                                                            ?.size?.toFloat()
                                                            ?: defaultStepPx
                                                        val currentIdx = localCategories.indexOf(category)
                                                        if (currentIdx >= 0) {
                                                            if (dragOffsetY > stepPx * 0.55f && currentIdx < localCategories.lastIndex) {
                                                                val mutable = localCategories.toMutableList()
                                                                val moved = mutable.removeAt(currentIdx)
                                                                mutable.add(currentIdx + 1, moved)
                                                                localCategories = mutable
                                                                dragOffsetY -= stepPx
                                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                            } else if (dragOffsetY < -stepPx * 0.55f && currentIdx > 0) {
                                                                val mutable = localCategories.toMutableList()
                                                                val moved = mutable.removeAt(currentIdx)
                                                                mutable.add(currentIdx - 1, moved)
                                                                localCategories = mutable
                                                                dragOffsetY += stepPx
                                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (hasDraggedCategory) {
                                                        val visibleSet = localCategories.toSet()
                                                        val iter = localCategories.iterator()
                                                        val newOrder = fullCategoryOrder.map { cat ->
                                                            if (cat in visibleSet && iter.hasNext()) iter.next() else cat
                                                        }
                                                        onReorderCategories(newOrder)
                                                    }
                                                    draggingCategory = null
                                                    dragOffsetY = 0f
                                                    hasDraggedCategory = false
                                                },
                                                onDragCancel = {
                                                    localCategories = visibleCategories
                                                    draggingCategory = null
                                                    dragOffsetY = 0f
                                                    hasDraggedCategory = false
                                                }
                                            )
                                        }
                                ) {
                                    CategoryItem(
                                        category = category,
                                        selected = category == selectedCategory,
                                        onClick = { selectedCategory = category },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    DropdownMenu(
                                        expanded = categoryMenuTarget == category,
                                        onDismissRequest = { categoryMenuTarget = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_hide_category)) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
                                            },
                                            onClick = {
                                                categoryMenuTarget = null
                                                onHideCategory(category)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (screenSettings.showCategories && screenSettings.categoryBarPosition == CategoryBarPosition.LEFT) {
                            categoryRail()
                        }

                        NativeAppGrid(
                            apps = filteredApps,
                            columns = screenSettings.drawerColumns,
                            iconPackPackage = screenSettings.iconPackPackage,
                            packVersion = packVersion,
                            focusedIndex = focusedIndex,
                            scrollRequestTick = scrollRequestTick,
                            onRecyclerViewReady = { recyclerViewRef = it },
                            dismissThresholdPx = dismissThresholdPx,
                            onPullOffset = { offset ->
                                coroutineScope.launch { pullAnim.snapTo(offset) }
                            },
                            onPullRelease = { shouldDismiss ->
                                if (shouldDismiss) {
                                    onBackToHome()
                                } else {
                                    coroutineScope.launch { pullAnim.animateTo(0f) }
                                }
                            },
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                            onDragAppOutStart = onDragAppOutStart,
                            onDragAppOutMove = onDragAppOutMove,
                            onDragAppOutEnd = onDragAppOutEnd,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        if (screenSettings.showCategories && screenSettings.categoryBarPosition == CategoryBarPosition.RIGHT) {
                            categoryRail()
                        }
                    }
                } else {
                    if (screenSettings.showCategories) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visibleCategories, key = { it.name }) { category ->
                                Box(
                                    modifier = Modifier.pointerInput(category) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                                categoryMenuTarget = category
                                            },
                                            onDrag = { _, _ -> },
                                            onDragEnd = {},
                                            onDragCancel = {}
                                        )
                                    }
                                ) {
                                    CategoryItem(
                                        category = category,
                                        selected = category == selectedCategory,
                                        onClick = { selectedCategory = category }
                                    )
                                    DropdownMenu(
                                        expanded = categoryMenuTarget == category,
                                        onDismissRequest = { categoryMenuTarget = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.action_hide_category)) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
                                            },
                                            onClick = {
                                                categoryMenuTarget = null
                                                onHideCategory(category)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    NativeAppGrid(
                        apps = filteredApps,
                        columns = screenSettings.drawerColumns.coerceAtMost(5),
                        iconPackPackage = screenSettings.iconPackPackage,
                        packVersion = packVersion,
                        focusedIndex = focusedIndex,
                        scrollRequestTick = scrollRequestTick,
                        onRecyclerViewReady = { recyclerViewRef = it },
                        dismissThresholdPx = dismissThresholdPx,
                        onPullOffset = { offset ->
                            coroutineScope.launch { pullAnim.snapTo(offset) }
                        },
                        onPullRelease = { shouldDismiss ->
                            if (shouldDismiss) {
                                onBackToHome()
                            } else {
                                coroutineScope.launch { pullAnim.animateTo(0f) }
                            }
                        },
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                        onDragAppOutStart = onDragAppOutStart,
                        onDragAppOutMove = onDragAppOutMove,
                        onDragAppOutEnd = onDragAppOutEnd,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryItem(
    category: AppCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else Color.Transparent
            )
            .then(
                if (selected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = stringResource(category.labelRes),
            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(category.labelRes),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NativeAppGrid(
    apps: List<AppInfo>,
    columns: Int,
    iconPackPackage: String?,
    packVersion: Int,
    focusedIndex: Int,
    scrollRequestTick: Int,
    onRecyclerViewReady: (RecyclerView) -> Unit = {},
    dismissThresholdPx: Float,
    onPullOffset: (Float) -> Unit,
    onPullRelease: (shouldDismiss: Boolean) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit = {},
    onAppLongClick: (AppInfo, IntRect) -> Unit,
    onDragAppOutStart: (AppInfo, Offset) -> Unit,
    onDragAppOutMove: (Offset) -> Unit,
    onDragAppOutEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labelColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val focusColor = MaterialTheme.colorScheme.primary.toArgb()
    var lastHandledScrollTick by remember { mutableStateOf(0) }

    Box(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp)
            )
            .clipToBounds()
    ) {
        if (apps.isEmpty()) {
            Text(
                text = stringResource(R.string.drawer_empty_category),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                factory = { context ->
                    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
                    RecyclerView(context).apply {
                        layoutManager = GridLayoutManager(context, columns)
                        setHasFixedSize(true)
                        setItemViewCacheSize(36)
                        overScrollMode = RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS
                        ViewCompat.setNestedScrollingEnabled(this, false)
                        var longPressedApp: AppInfo? = null
                        var longPressStartRawX = 0f
                        var longPressStartRawY = 0f
                        var lastRawX = 0f
                        var lastRawY = 0f
                        var isDraggingOut = false

                        fun toRootOffset(rv: RecyclerView, rawX: Float, rawY: Float): Offset {
                            val rootLoc = IntArray(2)
                            rv.rootView.getLocationOnScreen(rootLoc)
                            return Offset(rawX - rootLoc[0], rawY - rootLoc[1])
                        }

                        addOnItemTouchListener(object : RecyclerView.OnItemTouchListener {
                            private var startRawY = 0f
                            private var wasAtTopOnDown = false
                            private var pullingToDismiss = false
                            private var currentPull = 0f

                            override fun onInterceptTouchEvent(
                                rv: RecyclerView,
                                e: MotionEvent
                            ): Boolean {
                                lastRawX = e.rawX
                                lastRawY = e.rawY
                                when (e.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        startRawY = e.rawY
                                        wasAtTopOnDown = !rv.canScrollVertically(-1)
                                        pullingToDismiss = false
                                        currentPull = 0f
                                        longPressedApp = null
                                        isDraggingOut = false
                                    }
                                    MotionEvent.ACTION_MOVE -> {
                                        val activeApp = longPressedApp
                                        if (activeApp != null) {
                                            if (isDraggingOut) return true
                                            if (hypot(e.rawX - longPressStartRawX, e.rawY - longPressStartRawY) > touchSlop) {
                                                isDraggingOut = true
                                                onDragAppOutStart(activeApp, toRootOffset(rv, e.rawX, e.rawY))
                                                return true
                                            }
                                            return false
                                        }
                                        val dy = e.rawY - startRawY
                                        if (wasAtTopOnDown && !rv.canScrollVertically(-1) && dy > touchSlop) {
                                            pullingToDismiss = true
                                            currentPull = (dy - touchSlop).coerceAtLeast(0f)
                                            onPullOffset(currentPull)
                                            return true
                                        }
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        if (isDraggingOut) {
                                            onDragAppOutEnd()
                                        }
                                        longPressedApp = null
                                        isDraggingOut = false
                                    }
                                }
                                return false
                            }

                            override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
                                when (e.actionMasked) {
                                    MotionEvent.ACTION_MOVE -> {
                                        if (isDraggingOut) {
                                            onDragAppOutMove(toRootOffset(rv, e.rawX, e.rawY))
                                        } else if (pullingToDismiss) {
                                            currentPull = (e.rawY - startRawY - touchSlop).coerceAtLeast(0f)
                                            onPullOffset(currentPull)
                                        }
                                    }
                                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                        if (isDraggingOut) {
                                            onDragAppOutEnd()
                                        } else if (pullingToDismiss) {
                                            onPullRelease(currentPull > dismissThresholdPx)
                                        }
                                        longPressedApp = null
                                        isDraggingOut = false
                                        pullingToDismiss = false
                                        currentPull = 0f
                                    }
                                }
                            }

                            override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {}
                        })
                        adapter = AppGridAdapter(
                            labelColor = labelColor,
                            materialBgColor = materialBgColor,
                            iconPackPackage = iconPackPackage,
                            packVersion = packVersion,
                            onClick = onLaunchApp,
                            onLongClick = { app, rect ->
                                longPressedApp = app
                                longPressStartRawX = lastRawX
                                longPressStartRawY = lastRawY
                                isDraggingOut = false
                                parent?.requestDisallowInterceptTouchEvent(true)
                                onAppLongClick(app, rect)
                            }
                        )
                    }
                },
                update = { recyclerView ->
                    onRecyclerViewReady(recyclerView)
                    val lm = recyclerView.layoutManager as? GridLayoutManager
                    if (lm != null && lm.spanCount != columns) {
                        lm.spanCount = columns
                    }
                    (recyclerView.adapter as? AppGridAdapter)?.submitList(
                        apps,
                        labelColor,
                        materialBgColor,
                        iconPackPackage,
                        packVersion,
                        focusedIndex,
                        focusColor
                    )
                    if (scrollRequestTick != lastHandledScrollTick && focusedIndex in apps.indices) {
                        lastHandledScrollTick = scrollRequestTick
                        recyclerView.smoothScrollToPosition(focusedIndex)
                    }
                }
            )
        }
    }
}

private class AppGridAdapter(
    private var labelColor: Int,
    private var materialBgColor: Int,
    private var iconPackPackage: String?,
    private var packVersion: Int,
    private val onClick: (AppInfo) -> Unit,
    private val onLongClick: (AppInfo, IntRect) -> Unit
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {

    private var items: List<AppInfo> = emptyList()
    private var focusedIndex: Int = -1
    private var focusColor: Int = AndroidColor.WHITE
    private var selectableBgResId: Int = 0

    init {
        setHasStableIds(true)
    }

    @SuppressLint("NotifyDataSetChanged")
    fun submitList(
        newItems: List<AppInfo>,
        newLabelColor: Int,
        newMaterialBgColor: Int,
        newIconPack: String?,
        newPackVersion: Int,
        newFocusedIndex: Int,
        newFocusColor: Int
    ) {
        val dataUnchanged = items === newItems &&
            labelColor == newLabelColor &&
            materialBgColor == newMaterialBgColor &&
            iconPackPackage == newIconPack &&
            packVersion == newPackVersion &&
            focusColor == newFocusColor

        if (dataUnchanged) {
            if (focusedIndex == newFocusedIndex) return
            val oldFocused = focusedIndex
            focusedIndex = newFocusedIndex
            if (oldFocused in items.indices) notifyItemChanged(oldFocused)
            if (newFocusedIndex in items.indices) notifyItemChanged(newFocusedIndex)
            return
        }

        items = newItems
        labelColor = newLabelColor
        materialBgColor = newMaterialBgColor
        iconPackPackage = newIconPack
        packVersion = newPackVersion
        focusedIndex = newFocusedIndex
        focusColor = newFocusColor
        notifyDataSetChanged()
    }

    override fun getItemId(position: Int): Long = items[position].componentKey.hashCode().toLong()

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val context = parent.context
        val density = context.resources.displayMetrics.density
        val iconPx = (48 * density).toInt()
        val padH = (4 * density).toInt()
        val padV = (8 * density).toInt()

        if (selectableBgResId == 0) {
            val rippleAttr = TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, rippleAttr, true)
            selectableBgResId = rippleAttr.resourceId
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(padH, padV, padH, padV)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundResource(selectableBgResId)
        }

        val iconView = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        val labelView = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (6 * density).toInt()
            }
            gravity = Gravity.CENTER_HORIZONTAL
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(AndroidColor.WHITE)
        }

        container.addView(iconView)
        container.addView(labelView)
        return AppViewHolder(container, iconView, labelView)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = items[position]
        holder.labelView.text = app.label
        holder.labelView.setTextColor(labelColor)
        val bitmap = IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)?.asAndroidBitmap()
        if (bitmap != null) {
            holder.iconView.setImageBitmap(bitmap)
        } else {
            holder.iconView.setImageResource(android.R.drawable.sym_def_app_icon)
        }
        val density = holder.itemView.resources.displayMetrics.density
        if (position == focusedIndex) {
            holder.itemView.background = GradientDrawable().apply {
                cornerRadius = 14f * density
                setStroke((2f * density).toInt(), focusColor)
                setColor((focusColor and 0x00FFFFFF) or 0x26000000)
            }
        } else {
            holder.itemView.setBackgroundResource(selectableBgResId)
        }
        holder.itemView.setOnClickListener { onClick(app) }
        holder.itemView.setOnLongClickListener { v ->
            val loc = IntArray(2)
            v.getLocationInWindow(loc)
            val rect = IntRect(loc[0], loc[1], loc[0] + v.width, loc[1] + v.height)
            onLongClick(app, rect)
            true
        }
    }

    class AppViewHolder(
        itemView: ViewGroup,
        val iconView: ImageView,
        val labelView: TextView
    ) : RecyclerView.ViewHolder(itemView)
}
