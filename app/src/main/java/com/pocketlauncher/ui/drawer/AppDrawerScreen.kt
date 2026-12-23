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
import android.widget.FrameLayout
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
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
    drawerTransparency: Float,
    isPhone: Boolean,
    favoriteComponents: Set<String> = emptySet(),
    recentComponents: List<String> = emptyList(),
    isDualScreenActive: Boolean = false,
    isDraggingAppOut: Boolean = false,
    isClosing: Boolean = false,
    openedWithGamepad: Boolean = false,
    menuAppComponent: String? = null,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit = {},
    onAppLongClick: (AppInfo, IntRect) -> Unit,
    onDragAppOutStart: (AppInfo, Offset) -> Unit = { _, _ -> },
    onDragAppOutMove: (Offset) -> Unit = {},
    onDragAppOutEnd: () -> Unit = {},
    onHideCategory: (AppCategory) -> Unit = {},
    onReorderCategories: (List<AppCategory>) -> Unit = {},
    onOpenDrawerSettings: () -> Unit = {},
    onOpenGameHub: () -> Unit = {},
    gamepadDispatcher: GamepadDispatcher? = null,
    gamepadHintBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    onPullFractionChange: (Float) -> Unit = {},
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    val packVersion by IconPackManager.packVersion.collectAsState()

    val density = LocalDensity.current
    val menuBlur by animateDpAsState(if (menuAppComponent != null) 10.dp else 0.dp, animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(tween(180)), label = "drawerMenuBlur")
    val dismissThresholdPx = with(density) { 160.dp.toPx() }
    val maxBlurFadePx = with(density) { 260.dp.toPx() }
    val coroutineScope = rememberCoroutineScope()
    val pullAnim = remember { Animatable(0f) }
    var sheetTouchActive by remember { mutableStateOf(false) }

    LaunchedEffect(sheetTouchActive, isClosing) {
        if (!sheetTouchActive && !isClosing) {
            kotlinx.coroutines.delay(80)
            if (pullAnim.value > 0f) pullAnim.animateTo(0f)
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { pullAnim.value }.collect { offset ->
            onPullFractionChange((offset / maxBlurFadePx).coerceIn(0f, 1f))
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val view = LocalView.current
    val gridColumns = screenSettings.drawerColumns
    var focusedIndex by remember { mutableStateOf(-1) }
    var focusHintVisible by remember { mutableStateOf(false) }
    var scrollRequestTick by remember { mutableStateOf(0) }
    var lastGamepadFocusTick by remember { mutableStateOf(0) }
    var recyclerViewRef by remember { mutableStateOf<RecyclerView?>(null) }

    LaunchedEffect(isClosing) {
        if (!isClosing) {
            focusedIndex = if (openedWithGamepad) 0 else -1
            focusHintVisible = openedWithGamepad
            if (openedWithGamepad) lastGamepadFocusTick++
        } else {
            focusHintVisible = false
            focusedIndex = -1
        }
    }

    LaunchedEffect(focusedIndex, focusHintVisible, lastGamepadFocusTick) {
        if (focusHintVisible && focusedIndex >= 0) {
            kotlinx.coroutines.delay(3000L)
            focusHintVisible = false
        }
    }

    val fullCategoryOrder = remember(screenSettings.categoryOrder) {
        (screenSettings.categoryOrder + AppCategory.entries).distinct()
    }

    val visibleCategories = remember(
        apps,
        screenSettings.hiddenPackages,
        fullCategoryOrder,
        screenSettings.hiddenCategories,
        favoriteComponents,
        recentComponents
    ) {
        val visible = apps.filterNot { it.packageName in screenSettings.hiddenPackages }
        val nonEmpty = visible.map { it.category }.toMutableSet()
        if (visible.any { it.componentKey in favoriteComponents || it.componentKey in recentComponents }) {
            nonEmpty.add(AppCategory.FAVORITES)
        }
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
        visibleCategories,
        favoriteComponents,
        recentComponents
    ) {
        val visible = apps.filterNot { it.packageName in screenSettings.hiddenPackages }
        if (searchQuery.isNotBlank()) {
            visible.filter { it.label.contains(searchQuery, ignoreCase = true) }
        } else if (!screenSettings.showCategories || selectedCategory == AppCategory.ALL || visibleCategories.isEmpty()) {
            visible
        } else if (selectedCategory == AppCategory.FAVORITES) {
            val visibleByKey = visible.associateBy { it.componentKey }
            val favs = visible.filter { it.componentKey in favoriteComponents }.sortedBy { it.label.lowercase() }
            val recs = recentComponents.mapNotNull { visibleByKey[it] }.filterNot { it.componentKey in favoriteComponents }
            favs + recs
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
                    if (pullAnim.value > dismissThresholdPx) {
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

    androidx.compose.runtime.SideEffect {
        gamepadDispatcher?.hints = buildList {
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate))
            if (filteredApps.isNotEmpty()) {
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_open))
                add(com.pocketlauncher.input.GamepadHint(GamepadAction.CONTEXT_MENU, R.string.gamepad_hint_menu))
                if (isDualScreenActive) add(com.pocketlauncher.input.GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.gamepad_hint_opposite))
                if (focusedIndex > 0) add(com.pocketlauncher.input.GamepadHint(GamepadAction.FIRST_PAGE, R.string.gamepad_hint_first_item))
                if (focusedIndex < filteredApps.lastIndex) add(com.pocketlauncher.input.GamepadHint(GamepadAction.LAST_PAGE, R.string.gamepad_hint_last_item))
            }
            if (screenSettings.showCategories && visibleCategories.isNotEmpty()) {
                val categoryIndex = visibleCategories.indexOf(selectedCategory).coerceAtLeast(0)
                if (categoryIndex > 0) add(com.pocketlauncher.input.GamepadHint(GamepadAction.PREV_PAGE, R.string.gamepad_hint_previous_category))
                if (categoryIndex < visibleCategories.lastIndex) add(com.pocketlauncher.input.GamepadHint(GamepadAction.NEXT_PAGE, R.string.gamepad_hint_next_category))
            }
            add(com.pocketlauncher.input.GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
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
                    focusHintVisible = true
                    com.pocketlauncher.audio.SoundEffectManager.playNavTick()
                    scrollRequestTick++
                    lastGamepadFocusTick++
                    true
                }
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                val target = focusedIndex.takeIf { it in filteredApps.indices }
                    ?: if (filteredApps.isNotEmpty()) 0 else -1
                if (target in filteredApps.indices) {
                    onLaunchApp(filteredApps[target])
                }
                true
            }
            GamepadAction.ACTIVATE_OPPOSITE -> {
                if (isDualScreenActive) {
                    val target = focusedIndex.takeIf { it in filteredApps.indices }
                        ?: if (filteredApps.isNotEmpty()) 0 else -1
                    if (target in filteredApps.indices) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onLaunchOppositeScreen(filteredApps[target])
                    }
                }
                true
            }
            GamepadAction.BACK -> {
                onBackToHome()
                true
            }
            GamepadAction.PREV_PAGE -> {
                if (screenSettings.showCategories && visibleCategories.isNotEmpty()) {
                    val curIdx = visibleCategories.indexOf(selectedCategory).coerceAtLeast(0)
                    val prevIdx = (curIdx - 1).coerceAtLeast(0)
                    selectedCategory = visibleCategories[prevIdx]
                    focusedIndex = 0
                    focusHintVisible = true
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.NEXT_PAGE -> {
                if (screenSettings.showCategories && visibleCategories.isNotEmpty()) {
                    val curIdx = visibleCategories.indexOf(selectedCategory).coerceAtLeast(0)
                    val nextIdx = (curIdx + 1).coerceAtMost(visibleCategories.lastIndex)
                    selectedCategory = visibleCategories[nextIdx]
                    focusedIndex = 0
                    focusHintVisible = true
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.FIRST_PAGE -> {
                if (filteredApps.isNotEmpty()) {
                    focusedIndex = 0
                    focusHintVisible = true
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.LAST_PAGE -> {
                if (filteredApps.isNotEmpty()) {
                    focusedIndex = filteredApps.lastIndex
                    focusHintVisible = true
                    scrollRequestTick++
                    lastGamepadFocusTick++
                }
                true
            }
            GamepadAction.TOGGLE_DRAWER -> {
                onBackToHome()
                true
            }
            GamepadAction.CONTEXT_MENU -> {
                val target = focusedIndex.takeIf { it in filteredApps.indices }
                    ?: if (filteredApps.isNotEmpty()) 0 else -1
                if (target in filteredApps.indices) {
                    val itemView = (recyclerViewRef?.findViewHolderForAdapterPosition(target) as? AppGridAdapter.AppViewHolder)?.iconView
                    if (itemView != null) {
                        val loc = IntArray(2)
                        itemView.getLocationInWindow(loc)
                        val rect = IntRect(loc[0], loc[1], loc[0] + itemView.width, loc[1] + itemView.height)
                        onAppLongClick(filteredApps[target], rect)
                    }
                }
                true
            }
            GamepadAction.TOGGLE_EDIT_MODE -> true
            GamepadAction.TOGGLE_SETTINGS -> false
            else -> false
        }
    }

    val sheetTintColor = com.pocketlauncher.ui.components.drawerSurfaceColor(drawerTransparency)
    val sheetShape = com.pocketlauncher.ui.components.drawerShape

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        val pressed = event.changes.any { it.pressed }
                        sheetTouchActive = pressed
                        if (pressed) {
                            focusHintVisible = false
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
            .padding(top = 6.dp)
    ) {
        Surface(
            shape = sheetShape,
            color = sheetTintColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullNestedScroll)
                .graphicsLayer {
                    translationY = pullAnim.value
                }
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    shape = sheetShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(com.pocketlauncher.ui.components.etchedGlass())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                val drawerSearchBar: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .blur(menuBlur)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                            .padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_apps_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenGameHub,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = stringResource(R.string.game_hub_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenDrawerSettings,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                // Pixel Launcher drag handle + sleek borderless search bar (pull down anywhere here dismisses)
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
                            .blur(menuBlur)
                            .padding(top = 6.dp, bottom = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(32.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                        )
                        if (screenSettings.drawerSearchPosition == com.pocketlauncher.data.SearchBarPosition.HIDDEN) {
                            Row(
                                modifier = Modifier.align(Alignment.CenterEnd),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onOpenGameHub)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.game_hub_title),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onOpenDrawerSettings,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (screenSettings.drawerSearchPosition == com.pocketlauncher.data.SearchBarPosition.TOP) drawerSearchBar()

                }

                Spacer(modifier = Modifier.height(8.dp))

                var categoryMenuTarget by remember { mutableStateOf<AppCategory?>(null) }

                val horizontalCategories: @Composable () -> Unit = {
                    if (screenSettings.showCategories) {
                        if (isPhone) Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().blur(menuBlur),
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

                        Spacer(modifier = Modifier.height(if (isPhone) 16.dp else 8.dp))
                    }
                }

                val activeCategoryPos = if (!screenSettings.showCategories) CategoryBarPosition.HIDDEN else screenSettings.categoryBarPosition
                val showCategoriesBar = activeCategoryPos != CategoryBarPosition.HIDDEN
                val useSideRail = showCategoriesBar && isLandscape && (activeCategoryPos == CategoryBarPosition.LEFT || activeCategoryPos == CategoryBarPosition.RIGHT)
                val showCategoriesTop = showCategoriesBar && (activeCategoryPos == CategoryBarPosition.TOP || (!isLandscape && (activeCategoryPos == CategoryBarPosition.LEFT || activeCategoryPos == CategoryBarPosition.RIGHT)))
                val showCategoriesBottom = showCategoriesBar && activeCategoryPos == CategoryBarPosition.BOTTOM

                if (useSideRail) {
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
                                .blur(menuBlur)
                                .background(
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                    RoundedCornerShape(20.dp)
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
                            menuAppComponent = menuAppComponent,
                            menuBlurDp = menuBlur.value,
                            bottomInset = if (showCategoriesBottom || screenSettings.drawerSearchPosition == com.pocketlauncher.data.SearchBarPosition.BOTTOM) 0.dp else gamepadHintBottomInset,
                            apps = filteredApps,
                            columns = screenSettings.drawerColumns,
                            edgeScrollbar = isPhone,
                            iconSizeDp = if (screenSettings.drawerIconSizeMatchesHome) screenSettings.iconSizeDp else com.pocketlauncher.data.IconSizePreset.fromStep(screenSettings.drawerIconSizeStep).dp,
                            iconPackPackage = screenSettings.iconPackPackage,
                            iconShape = screenSettings.iconShape,
                            packVersion = packVersion,
                            focusedIndex = if (focusHintVisible) focusedIndex else -1,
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
                    if (showCategoriesTop) horizontalCategories()

                    NativeAppGrid(
                        menuAppComponent = menuAppComponent,
                        menuBlurDp = menuBlur.value,
                        bottomInset = if (showCategoriesBottom || screenSettings.drawerSearchPosition == com.pocketlauncher.data.SearchBarPosition.BOTTOM) 0.dp else gamepadHintBottomInset,
                        apps = filteredApps,
                        columns = screenSettings.drawerColumns,
                        edgeScrollbar = isPhone,
                        iconSizeDp = if (screenSettings.drawerIconSizeMatchesHome) screenSettings.iconSizeDp else com.pocketlauncher.data.IconSizePreset.fromStep(screenSettings.drawerIconSizeStep).dp,
                        iconPackPackage = screenSettings.iconPackPackage,
                        iconShape = screenSettings.iconShape,
                        packVersion = packVersion,
                        focusedIndex = if (focusHintVisible) focusedIndex else -1,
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
                if (showCategoriesBottom || screenSettings.drawerSearchPosition == com.pocketlauncher.data.SearchBarPosition.BOTTOM) {
                    Spacer(modifier = Modifier.height(6.dp))
                    if (showCategoriesBottom) horizontalCategories()
                    if (screenSettings.drawerSearchPosition == com.pocketlauncher.data.SearchBarPosition.BOTTOM) drawerSearchBar()
                    Spacer(modifier = Modifier.height(if (gamepadHintBottomInset > 0.dp) (gamepadHintBottomInset - 6.dp).coerceAtLeast(0.dp) else if (isLandscape) 6.dp else 16.dp))
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CategoryItem(
    category: AppCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "catBg_${category.name}"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "catContent_${category.name}"
    )
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = stringResource(category.labelRes),
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = stringResource(category.labelRes),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            color = contentColor
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NativeAppGrid(
    apps: List<AppInfo>,
    menuAppComponent: String?,
    menuBlurDp: Float,
    bottomInset: androidx.compose.ui.unit.Dp,
    columns: Int,
    iconSizeDp: Int,
    edgeScrollbar: Boolean,
    iconPackPackage: String?,
    iconShape: com.pocketlauncher.data.IconShape,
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
    val labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f).toArgb()
    val launcherPrefs by com.pocketlauncher.data.LauncherSettings.prefs.collectAsState()
    val preferredScreens = if (launcherPrefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) launcherPrefs.preferredScreenByPackage else emptyMap()
    val hapticEnabled = launcherPrefs.hapticEnabled
    val materialBgColor = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val focusColor = MaterialTheme.colorScheme.primary.toArgb()
    var lastHandledScrollTick by remember { mutableStateOf(0) }
    var scrollFraction by remember { mutableFloatStateOf(0f) }
    var isScrollable by remember { mutableStateOf(false) }
    val bottomInsetDecoration = remember { DrawerBottomInsetDecoration() }
    val alphabetSections = remember(apps) { buildAlphabetSections(apps.map { it.label }) }
    val currentSections by rememberUpdatedState(alphabetSections)
    var localRecyclerView by remember { mutableStateOf<RecyclerView?>(null) }
    var isDraggingIndex by remember { mutableStateOf(false) }
    var draggedLetter by remember { mutableStateOf<String?>(null) }
    var dragYFraction by remember { mutableFloatStateOf(0f) }
    var activeVisibleLetter by remember { mutableStateOf<String?>(alphabetSections.firstOrNull()?.letter) }
    val currentIsDragging by rememberUpdatedState(isDraggingIndex)
    val view = LocalView.current
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current

    LaunchedEffect(alphabetSections) {
        if (!isDraggingIndex) {
            val firstPos = (localRecyclerView?.layoutManager as? GridLayoutManager)?.findFirstVisibleItemPosition() ?: 0
            activeVisibleLetter = activeLetterForPosition(firstPos, alphabetSections)
        }
    }

    BoxWithConstraints(
        modifier = modifier
    ) {
        val density = LocalDensity.current
        val trackHeightPx = with(density) { maxHeight.toPx() }
        val thumbHeightDp = 46.dp
        val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
        val showAlphabetBar = isScrollable && alphabetSections.size > 1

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
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val insetPx = bottomInset.toPx()
                        if (insetPx > 0f && isScrollable && scrollFraction < .999f) {
                            val fadeEnd = (size.height - insetPx + 8.dp.toPx()).coerceIn(0f, size.height)
                            val fadeStart = (fadeEnd - 24.dp.toPx()).coerceAtLeast(0f)
                            drawRect(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to androidx.compose.ui.graphics.Color.Black,
                                    (fadeStart / size.height) to androidx.compose.ui.graphics.Color.Black,
                                    (fadeEnd / size.height) to androidx.compose.ui.graphics.Color.Transparent,
                                    1f to androidx.compose.ui.graphics.Color.Transparent
                                ),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                            )
                        }
                    },
                factory = { context ->
                    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
                    val viewDensity = context.resources.displayMetrics.density
                    RecyclerView(context).apply {
                        layoutManager = GridLayoutManager(context, columns)
                        setHasFixedSize(true)
                        setItemViewCacheSize(36)
                        itemAnimator = null
                        addItemDecoration(bottomInsetDecoration)
                        overScrollMode = RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS
                        isVerticalFadingEdgeEnabled = true
                        setFadingEdgeLength((24 * viewDensity).toInt())
                        clipToPadding = false
                        setPadding(
                            0,
                            0,
                            (10 * viewDensity).toInt(),
                            0
                        )
                        ViewCompat.setNestedScrollingEnabled(this, false)
                        addOnScrollListener(object : RecyclerView.OnScrollListener() {
                            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                                val range = rv.computeVerticalScrollRange()
                                val extent = rv.computeVerticalScrollExtent()
                                val maxScroll = (range - extent).coerceAtLeast(0)
                                isScrollable = maxScroll > 0
                                scrollFraction = if (maxScroll > 0) {
                                    (rv.computeVerticalScrollOffset().toFloat() / maxScroll).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                if (!currentIsDragging) {
                                    val firstPos = (rv.layoutManager as? GridLayoutManager)?.findFirstVisibleItemPosition()
                                        ?: RecyclerView.NO_POSITION
                                    if (firstPos != RecyclerView.NO_POSITION) {
                                        val nextLetter = activeLetterForPosition(firstPos, currentSections)
                                        if (nextLetter != null && nextLetter != activeVisibleLetter) {
                                            if (dy != 0 && rv.scrollState != RecyclerView.SCROLL_STATE_IDLE && hapticEnabled) {
                                                rv.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            activeVisibleLetter = nextLetter
                                        }
                                    }
                                }
                            }
                        })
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
                            iconSizeDp = iconSizeDp,
                            materialBgColor = materialBgColor,
                            iconPackPackage = iconPackPackage,
                            iconShape = iconShape,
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
                    localRecyclerView = recyclerView
                    onRecyclerViewReady(recyclerView)
                    val desiredRightPadding = with(density) { (if (showAlphabetBar) 24.dp else 10.dp).roundToPx() }
                    if (recyclerView.paddingRight != desiredRightPadding) {
                        recyclerView.setPadding(0, 0, desiredRightPadding, 0)
                    }
                    val lm = recyclerView.layoutManager as? GridLayoutManager
                    if (lm != null && lm.spanCount != columns) {
                        lm.spanCount = columns
                    }
                    val bottomPadding = with(density) { bottomInset.roundToPx() }
                    if (bottomInsetDecoration.inset != bottomPadding) {
                        bottomInsetDecoration.inset = bottomPadding
                        recyclerView.invalidateItemDecorations()
                    }
                    (recyclerView.adapter as? AppGridAdapter)?.submitList(
                        apps,
                        labelColor,
                        iconSizeDp,
                        materialBgColor,
                        iconPackPackage,
                        iconShape,
                        packVersion,
                        focusedIndex,
                        focusColor,
                        preferredScreens
                    )
                    (recyclerView.adapter as? AppGridAdapter)?.updatePopupBlur(recyclerView, menuAppComponent, menuBlurDp * density.density)
                    if (scrollRequestTick != lastHandledScrollTick && focusedIndex in apps.indices) {
                        lastHandledScrollTick = scrollRequestTick
                        val target = lm?.findViewByPosition(focusedIndex)
                        recyclerView.stopScroll()
                        if (target == null) {
                            recyclerView.smoothScrollToPosition(focusedIndex)
                        } else {
                            val fadeMargin = with(density) { 24.dp.roundToPx() }
                            val top = recyclerView.paddingTop + if (recyclerView.canScrollVertically(-1)) fadeMargin else 0
                            val bottom = recyclerView.height - bottomPadding - if (recyclerView.canScrollVertically(1)) fadeMargin else 0
                            val delta = when {
                                target.top < top -> target.top - top
                                target.bottom > bottom -> target.bottom - bottom
                                else -> 0
                            }
                            if (delta != 0) recyclerView.smoothScrollBy(0, delta, null, 140)
                        }
                    }
                    recyclerView.post {
                        val range = recyclerView.computeVerticalScrollRange()
                        val extent = recyclerView.computeVerticalScrollExtent()
                        val maxScroll = (range - extent).coerceAtLeast(0)
                        isScrollable = maxScroll > 0
                        scrollFraction = if (maxScroll > 0) {
                            (recyclerView.computeVerticalScrollOffset().toFloat() / maxScroll).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    }
                }
            )

            if (showAlphabetBar) {
                val activeLetter = draggedLetter ?: activeVisibleLetter
                var sidebarHeightPx by remember { mutableIntStateOf(1) }

                fun jumpToY(yPx: Float) {
                    val h = sidebarHeightPx.coerceAtLeast(1)
                    val clampedFraction = (yPx / h).coerceIn(0f, 1f)
                    dragYFraction = clampedFraction
                    val idx = (clampedFraction * alphabetSections.size).toInt().coerceIn(0, alphabetSections.lastIndex)
                    val section = alphabetSections[idx]
                    if (section.letter != draggedLetter) {
                        draggedLetter = section.letter
                        activeVisibleLetter = section.letter
                        if (hapticEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        localRecyclerView?.let { rv ->
                            rv.stopScroll()
                            (rv.layoutManager as? GridLayoutManager)?.scrollToPositionWithOffset(section.firstIndex, 0)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = 6.dp, bottom = bottomInset + 6.dp, end = if (edgeScrollbar) 0.dp else 2.dp)
                        .width(22.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (isDraggingIndex) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                            else Color.Transparent
                        )
                        .onSizeChanged { sidebarHeightPx = it.height }
                        .pointerInput(alphabetSections, hapticEnabled) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                isDraggingIndex = true
                                jumpToY(down.position.y)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) {
                                        change?.consume()
                                        break
                                    }
                                    change.consume()
                                    jumpToY(change.position.y)
                                }
                                isDraggingIndex = false
                                draggedLetter = null
                            }
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    alphabetSections.forEach { section ->
                        val isSelected = section.letter == activeLetter
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = section.letter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    lineHeight = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp)
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }

                val bubbleSize = 56.dp
                val bubbleSizePx = with(density) { bubbleSize.toPx() }
                val bottomInsetPx = with(density) { bottomInset.toPx() }
                val availableBubbleTravel = (trackHeightPx - bubbleSizePx - bottomInsetPx - with(density) { 12.dp.toPx() }).coerceAtLeast(0f)
                val bubbleOffsetY = (with(density) { 6.dp.toPx() } + availableBubbleTravel * dragYFraction).roundToInt()
                val bubbleShape = remember {
                    com.pocketlauncher.ui.components.composeMaterialPolygonShape(MaterialShapes.Cookie9Sided)
                }

                AnimatedVisibility(
                    visible = isDraggingIndex && draggedLetter != null,
                    enter = if (animationsEnabled) fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.8f) else fadeIn(tween(0)),
                    exit = if (animationsEnabled) fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.8f) else fadeOut(tween(0)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 34.dp)
                        .offset { IntOffset(0, bubbleOffsetY) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(bubbleSize)
                            .clip(bubbleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = draggedLetter.orEmpty(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }
            } else if (isScrollable && trackHeightPx > thumbHeightPx) {
                val verticalPadPx = with(density) { 10.dp.toPx() }
                val travelPx = (trackHeightPx - thumbHeightPx - verticalPadPx * 2f).coerceAtLeast(0f)
                val thumbOffsetY = (verticalPadPx + travelPx * scrollFraction).roundToInt()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                        .offset { IntOffset(if (edgeScrollbar) 14.dp.roundToPx() else 0, thumbOffsetY) }
                        .width(4.dp)
                        .height(thumbHeightDp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

private class DrawerBottomInsetDecoration : RecyclerView.ItemDecoration() {
    var inset: Int = 0

    override fun getItemOffsets(outRect: android.graphics.Rect, view: android.view.View, parent: RecyclerView, state: RecyclerView.State) {
        val count = state.itemCount
        val columns = (parent.layoutManager as? GridLayoutManager)?.spanCount ?: 1
        val position = parent.getChildAdapterPosition(view)
        if (count > 0 && position != RecyclerView.NO_POSITION && position >= ((count - 1) / columns) * columns) {
            outRect.bottom = inset
        }
    }
}

private class AppGridAdapter(
    private var labelColor: Int,
    private var iconSizeDp: Int,
    private var materialBgColor: Int,
    private var iconPackPackage: String?,
    private var iconShape: com.pocketlauncher.data.IconShape,
    private var packVersion: Int,
    private val onClick: (AppInfo) -> Unit,
    private val onLongClick: (AppInfo, IntRect) -> Unit
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {
    private val focusPayload = Any()

    private var items: List<AppInfo> = emptyList()
    private var focusedIndex: Int = -1
    private var focusColor: Int = AndroidColor.WHITE
    private var selectableBgResId: Int = 0
    private var popupComponent: String? = null
    private var popupBlurEffect: android.graphics.RenderEffect? = null
    private var preferredScreens: Map<String, String> = emptyMap()

    fun updatePopupBlur(recyclerView: RecyclerView, focusedComponent: String?, radiusPx: Float) {
        popupComponent = focusedComponent
        popupBlurEffect = if (radiusPx > 0.1f) android.graphics.RenderEffect.createBlurEffect(radiusPx, radiusPx, android.graphics.Shader.TileMode.CLAMP) else null
        for (index in 0 until recyclerView.childCount) {
            val holder = recyclerView.getChildViewHolder(recyclerView.getChildAt(index)) as? AppViewHolder ?: continue
            applyPopupBlur(holder, holder.bindingAdapterPosition)
        }
    }

    private fun applyPopupBlur(holder: AppViewHolder, position: Int) {
        val isTarget = position in items.indices && items[position].componentKey == popupComponent
        holder.itemView.setRenderEffect(if (isTarget) null else popupBlurEffect)
    }

    init {
        setHasStableIds(true)
    }

    @SuppressLint("NotifyDataSetChanged")
    fun submitList(
        newItems: List<AppInfo>,
        newLabelColor: Int,
        newIconSizeDp: Int,
        newMaterialBgColor: Int,
        newIconPack: String?,
        newIconShape: com.pocketlauncher.data.IconShape,
        newPackVersion: Int,
        newFocusedIndex: Int,
        newFocusColor: Int,
        newPreferredScreens: Map<String, String>
    ) {
        val dataUnchanged = items === newItems &&
            labelColor == newLabelColor &&
            iconSizeDp == newIconSizeDp &&
            materialBgColor == newMaterialBgColor &&
            iconPackPackage == newIconPack &&
            iconShape == newIconShape &&
            packVersion == newPackVersion &&
            focusColor == newFocusColor && preferredScreens == newPreferredScreens

        if (dataUnchanged) {
            if (focusedIndex == newFocusedIndex) return
            val oldFocused = focusedIndex
            focusedIndex = newFocusedIndex
            if (oldFocused in items.indices) notifyItemChanged(oldFocused, focusPayload)
            if (newFocusedIndex in items.indices) notifyItemChanged(newFocusedIndex, focusPayload)
            return
        }

        items = newItems
        labelColor = newLabelColor
        iconSizeDp = newIconSizeDp
        materialBgColor = newMaterialBgColor
        iconPackPackage = newIconPack
        iconShape = newIconShape
        packVersion = newPackVersion
        focusedIndex = newFocusedIndex
        focusColor = newFocusColor
        preferredScreens = newPreferredScreens
        notifyDataSetChanged()
    }

    override fun getItemId(position: Int): Long = items[position].componentKey.hashCode().toLong()

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val context = parent.context
        val density = context.resources.displayMetrics.density
        val iconPx = (iconSizeDp * density).toInt()
        val padH = (6 * density).toInt()
        val padV = (10 * density).toInt()

        if (selectableBgResId == 0) {
            val rippleAttr = TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, rippleAttr, true)
            selectableBgResId = rippleAttr.resourceId
        }
        val iconView = ImageView(context).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val badge = ImageView(context).apply {
            layoutParams = FrameLayout.LayoutParams((14 * density).toInt(), (14 * density).toInt(), Gravity.BOTTOM or Gravity.END)
        }
        val iconClipFrame = IconShapeClipFrame(context).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addView(iconView)
        }
        val iconFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
            addView(iconClipFrame)
            addView(badge)
        }

        val container = object : LinearLayout(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val availableWidth = (MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight).coerceAtLeast(1)
                val requestedSize = (iconSizeDp * resources.displayMetrics.density).toInt()
                val fittedSize = minOf(requestedSize, availableWidth)
                if (iconFrame.layoutParams.width != fittedSize || iconFrame.layoutParams.height != fittedSize) {
                    iconFrame.layoutParams.width = fittedSize
                    iconFrame.layoutParams.height = fittedSize
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(padH, padV, padH, padV)
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundResource(selectableBgResId)
        }

        val labelView = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (7 * density).toInt()
            }
            gravity = Gravity.CENTER_HORIZONTAL
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(AndroidColor.WHITE)
        }

        container.addView(iconFrame)
        container.addView(labelView)
        return AppViewHolder(container, iconView, iconClipFrame, badge, labelView)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.all { it === focusPayload }) {
            bindFocus(holder, position)
            applyPopupBlur(holder, position)
        } else {
            onBindViewHolder(holder, position)
        }
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = items[position]
        val preferred = preferredScreens[app.packageName]
        holder.badge.visibility = if (preferred == "primary" || preferred == "secondary") View.VISIBLE else View.GONE
        if (holder.badge.visibility == View.VISIBLE) {
            holder.badge.setImageResource(if (preferred == "primary") R.drawable.ic_preferred_up else R.drawable.ic_preferred_down)
            holder.badge.setColorFilter(focusColor)
            holder.badge.contentDescription = holder.itemView.context.getString(if (preferred == "primary") R.string.preferred_screen_primary else R.string.preferred_screen_secondary)
        }
        holder.itemView.requestLayout()
        holder.labelView.text = app.label
        holder.labelView.setTextColor(labelColor)
        val bitmap = IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)?.asAndroidBitmap()
        if (bitmap != null) {
            holder.iconView.setImageBitmap(bitmap)
        } else {
            holder.iconView.setImageResource(android.R.drawable.sym_def_app_icon)
        }
        applyIconShapeOutline(holder.iconClipFrame, holder.iconView, iconShape)
        bindFocus(holder, position)
        applyPopupBlur(holder, position)
        holder.itemView.setOnClickListener { onClick(app) }
        holder.itemView.setOnLongClickListener {
            val loc = IntArray(2)
            holder.iconView.getLocationInWindow(loc)
            val rect = IntRect(loc[0], loc[1], loc[0] + holder.iconView.width, loc[1] + holder.iconView.height)
            onLongClick(app, rect)
            true
        }
    }

    private fun applyIconShapeOutline(
        clipFrame: IconShapeClipFrame,
        iconView: ImageView,
        shape: com.pocketlauncher.data.IconShape
    ) {
        if (shape == com.pocketlauncher.data.IconShape.DEFAULT) {
            iconView.scaleX = 1f
            iconView.scaleY = 1f
        } else {
            iconView.scaleX = 1.18f
            iconView.scaleY = 1.18f
        }
        clipFrame.updateShape(shape)
    }

    private fun bindFocus(holder: AppViewHolder, position: Int) {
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
    }

    class IconShapeClipFrame(context: android.content.Context) : FrameLayout(context) {
        private var currentShape = com.pocketlauncher.data.IconShape.DEFAULT
        private var cachedPath: android.graphics.Path? = null
        private var cachedW = 0
        private var cachedH = 0

        fun updateShape(shape: com.pocketlauncher.data.IconShape) {
            if (currentShape == shape) return
            currentShape = shape
            cachedPath = null
            invalidate()
        }

        override fun dispatchDraw(canvas: android.graphics.Canvas) {
            if (currentShape == com.pocketlauncher.data.IconShape.DEFAULT) {
                super.dispatchDraw(canvas)
                return
            }
            if (cachedPath == null || cachedW != width || cachedH != height) {
                cachedW = width
                cachedH = height
                cachedPath = com.pocketlauncher.ui.home.buildAndroidIconShapePath(currentShape, width.toFloat(), height.toFloat())
            }
            val path = cachedPath
            if (path != null) {
                val save = canvas.save()
                canvas.clipPath(path)
                super.dispatchDraw(canvas)
                canvas.restoreToCount(save)
            } else {
                super.dispatchDraw(canvas)
            }
        }
    }

    class AppViewHolder(
        itemView: ViewGroup,
        val iconView: ImageView,
        val iconClipFrame: IconShapeClipFrame,
        val badge: ImageView,
        val labelView: TextView
    ) : RecyclerView.ViewHolder(itemView)
}
