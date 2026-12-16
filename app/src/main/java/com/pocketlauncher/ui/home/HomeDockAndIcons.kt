package com.pocketlauncher.ui.home

import android.content.Intent
import androidx.activity.compose.BackHandler
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import kotlin.math.abs
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.roundToInt
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.DockPosition
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.FolderShape
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.display.DisplayState
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.FolderPopupMenu
import com.pocketlauncher.ui.components.ShortcutPopupMenu
import com.pocketlauncher.ui.components.WidgetPopupMenu
import com.pocketlauncher.widget.WidgetHostManager
import com.pocketlauncher.widget.WidgetOption
import com.pocketlauncher.widget.WidgetTouchContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

private const val EDGE_PAGE_SWITCH_DELAY_MS = 1000L


@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PixelDock(
    dockItems: Map<Int, FolderItemRef>,
    baseDockItems: Map<Int, FolderItemRef>,
    appsByComponent: Map<String, AppInfo>,
    slotCount: Int,
    dockIconSizeDp: Int = 42,
    dockBackgroundAlpha: Float,
    isVertical: Boolean,
    phoneStyle: Boolean,
    iconPackPackage: String?,
    iconShape: com.pocketlauncher.data.IconShape = com.pocketlauncher.data.IconShape.DEFAULT,
    materialBgColor: Int,
    packVersion: Int,
    isSecondaryScreen: Boolean,
    hasSecondaryDisplay: Boolean,
    iconSwipeGesturesEnabled: Boolean = true,
    hapticEnabled: Boolean = true,
    dockMenuSlot: Int?,
    dockDragSourceSlot: Int?,
    dockDragEscaped: Boolean,
    dockDropTargetSlot: Int?,
    homeShortcutDragActive: Boolean,
    dockDraggedApp: AppInfo?,
    dockDraggedRootPosition: Offset,
    focusedDockSlot: Int?,
    lockLayout: Boolean = false,
    preferredScreenByPackage: Map<String, String> = emptyMap(),
    onChangePreferredScreen: (AppInfo, Int) -> Unit = { _, _ -> },
    blurExemptSlot: Int? = null,
    onSlotTap: (slot: Int, app: AppInfo?) -> Unit,
    onSlotLongPress: (slot: Int, app: AppInfo?) -> Unit,
    onDockSlotBounds: (Int, androidx.compose.ui.geometry.Rect) -> Unit,
    onDockBounds: (androidx.compose.ui.geometry.Rect) -> Unit,
    onDockDragStart: (Int, AppInfo?, Offset) -> Unit,
    onDockDragMove: (Offset) -> Unit,
    onDockDragEnd: () -> Unit,
    onDismissDockMenu: () -> Unit,
    onOpenOpposite: (AppInfo) -> Unit,
    onLaunchNativeShortcut: (packageName: String, shortcutId: String) -> Unit = { _, _ -> },
    onUninstallApp: (AppInfo) -> Unit,
    onRemoveDockSlot: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val dockScope = rememberCoroutineScope()
    val maxSwipeTravelPx = with(density) { 16.dp.toPx() }
    val swipeTriggerPx = with(density) { 24.dp.toPx() }
    val dockReorderMotionSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var dockRootOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = (if (isVertical) {
            Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        }).onGloballyPositioned { coords ->
            dockRootOrigin = coords.positionInRoot()
            onDockBounds(androidx.compose.ui.geometry.Rect(coords.positionInRoot(), androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat())))
        },
        contentAlignment = Alignment.Center
    ) {
        val availableLength = if (isVertical) maxHeight else maxWidth
        val resolvedDockIconSizeDp = fitDockIconSize(dockIconSizeDp, availableLength.value, slotCount, isVertical, phoneStyle)
        Surface(
            shape = RoundedCornerShape(if (phoneStyle) 32.dp else 26.dp),
            modifier = if (phoneStyle) Modifier.fillMaxWidth() else Modifier,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = dockBackgroundAlpha),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            val slotsContent: @Composable () -> Unit = {
                for (slot in 0 until slotCount) {
                    val ref = dockItems[slot]
                    val app = ref?.let { appsByComponent[it.componentKey] }
                    val baseApp = baseDockItems[slot]?.let { appsByComponent[it.componentKey] }
                    val visualSourceSlot = app?.let { displayed ->
                        baseDockItems.entries.firstOrNull { it.value.componentKey == displayed.componentKey }?.key
                    }
                    val slotMovement = remember(slot) { Animatable(0f) }
                    val slotPitchPx = with(density) {
                        (resolvedDockIconSizeDp + if (isVertical) 14 else 16).dp.toPx()
                    }
                    val slotStartOffset = visualSourceSlot?.let { source ->
                        (source - slot) * slotPitchPx
                    } ?: 0f
                    LaunchedEffect(app?.componentKey, visualSourceSlot, dockDragSourceSlot, dockDropTargetSlot) {
                        if (visualSourceSlot != null && visualSourceSlot != slot && dockDragSourceSlot != null) {
                            slotMovement.snapTo(slotStartOffset)
                            slotMovement.animateTo(
                                0f,
                                animationSpec = dockReorderMotionSpec
                            )
                        } else {
                            slotMovement.snapTo(0f)
                        }
                    }
                    val bmp = if (app != null) {
                        remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                        }
                    } else if (ref != null) {
                        remember(ref.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveCachedIcon(ref.componentKey, iconPackPackage, materialBgColor)
                        }
                    } else {
                        null
                    }

                    val dockSwipeOffsetY = remember(slot) { Animatable(0f) }
                    var slotOriginInRoot by remember(slot) { mutableStateOf(Offset.Zero) }

                    val dockFocusAlpha by animateFloatAsState(
                        targetValue = if (focusedDockSlot == slot) 1f else 0f,
                        animationSpec = com.pocketlauncher.ui.theme.animSpecOrSnap(androidx.compose.animation.core.tween(if (focusedDockSlot == slot) 140 else 380)),
                        label = "dockFocusAlpha_$slot"
                    )

                    Box(
                        modifier = Modifier
                            .size((resolvedDockIconSizeDp + 6).dp)
                            .blur(if (blurExemptSlot != null && blurExemptSlot != slot) 10.dp else 0.dp)
                            .graphicsLayer {
                                translationY = dockSwipeOffsetY.value
                                if (dockDragSourceSlot == slot && app?.componentKey == dockDraggedApp?.componentKey) alpha = 0f
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .onGloballyPositioned { coords ->
                                slotOriginInRoot = coords.positionInRoot()
                                onDockSlotBounds(slot, androidx.compose.ui.geometry.Rect(coords.positionInRoot(), androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat())))
                            }
                            .then(
                                if (dockFocusAlpha > 0.01f) {
                                    Modifier
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f * dockFocusAlpha),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .border(
                                            2.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = dockFocusAlpha),
                                            RoundedCornerShape(14.dp)
                                        )
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (dockDropTargetSlot == slot && ((dockDragSourceSlot != null && dockDragSourceSlot != slot) || homeShortcutDragActive)) {
                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                } else Modifier
                            )
                            .then(
                                if (baseApp != null && hasSecondaryDisplay && iconSwipeGesturesEnabled) {
                                    Modifier.pointerInput(
                                        slot,
                                        baseApp.componentKey,
                                        isSecondaryScreen,
                                        hapticEnabled
                                    ) {
                                        val expectedDirSign = if (isSecondaryScreen) -1f else 1f
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val touchSlop = viewConfiguration.touchSlop
                                            var dragTotal = Offset.Zero
                                            var activeSwipe = false
                                            var hapticFired = false
                                            var effectiveDist = 0f

                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    if (activeSwipe) {
                                                        val launch = effectiveDist >= swipeTriggerPx
                                                        dockScope.launch {
                                                            dockSwipeOffsetY.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            )
                                                        }
                                                        if (launch) onOpenOpposite(baseApp)
                                                    }
                                                    break
                                                }
                                                val delta = change.positionChange()
                                                dragTotal += delta
                                                if (!activeSwipe && hypot(dragTotal.x, dragTotal.y) > touchSlop) {
                                                    val inValidDir = (dragTotal.y * expectedDirSign) > 0f
                                                    val isVert = abs(dragTotal.y) > abs(dragTotal.x) * 1.25f
                                                    if (inValidDir && isVert) {
                                                        activeSwipe = true
                                                    } else {
                                                        break
                                                    }
                                                }
                                                if (activeSwipe) {
                                                    change.consume()
                                                    effectiveDist = (dragTotal.y * expectedDirSign).coerceAtLeast(0f)
                                                    val damped = expectedDirSign * (maxSwipeTravelPx * (1f - kotlin.math.exp(-effectiveDist / (maxSwipeTravelPx * 1.8f))))
                                                    dockScope.launch { dockSwipeOffsetY.snapTo(damped) }
                                                    if (!hapticFired && effectiveDist >= swipeTriggerPx) {
                                                        hapticFired = true
                                                        if (hapticEnabled) {
                                                            view.performHapticFeedback(
                                                                HapticFeedbackConstants.LONG_PRESS,
                                                                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(slot, baseApp?.componentKey, lockLayout) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    if (phoneStyle && baseApp == null) return@awaitEachGesture
                                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                    val touchSlop = viewConfiguration.touchSlop
                                    val downTime = android.os.SystemClock.uptimeMillis()
                                    var longPressed = false
                                    var dragged = false
                                    var movedBeforeLongPress = false
                                    var totalAfterLongPress = Offset.Zero

                                    while (true) {
                                        val waitingForLongPress = !longPressed && !movedBeforeLongPress
                                        val timed = if (waitingForLongPress) {
                                            val remaining = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime)).coerceAtLeast(1L)
                                            withTimeoutOrNull(remaining) {
                                                awaitPointerEvent(PointerEventPass.Main)
                                            }
                                        } else {
                                            null
                                        }
                                        if (waitingForLongPress && timed == null) {
                                            longPressed = true
                                            onSlotLongPress(slot, baseApp)
                                            continue
                                        }
                                        val event = timed ?: awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            if (!longPressed && !movedBeforeLongPress) onSlotTap(slot, baseApp)
                                            if (dragged) onDockDragEnd()
                                            break
                                        }
                                        val delta = change.positionChange()
                                        if (!longPressed) {
                                            if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > touchSlop) {
                                                movedBeforeLongPress = true
                                                break
                                            }
                                        } else if (delta != Offset.Zero && !lockLayout && baseApp != null) {
                                            totalAfterLongPress += delta
                                            if (!dragged && hypot(totalAfterLongPress.x, totalAfterLongPress.y) > touchSlop) {
                                                dragged = true
                                                onDockDragStart(slot, baseApp, slotOriginInRoot + change.position)
                                            }
                                            if (dragged) {
                                                change.consume()
                                                onDockDragMove(slotOriginInRoot + change.position)
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Box(
                                modifier = Modifier
                                    .size(resolvedDockIconSizeDp.dp)
                                    .graphicsLayer {
                                        if (dockDragSourceSlot != null && visualSourceSlot != null && visualSourceSlot != slot) {
                                            if (isVertical) translationY = slotMovement.value else translationX = slotMovement.value
                                        }
                                    }
                                    .clipIconShape(iconShape)
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app?.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .scaleForIconShape(iconShape)
                                )
                            }
                        } else if (!phoneStyle) {
                            Box(
                                modifier = Modifier
                                    .size((resolvedDockIconSizeDp - 8).coerceAtLeast(1).dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_add_to_dock),
                                    tint = Color.White.copy(alpha = 0.32f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (app != null && hasSecondaryDisplay) {
                            com.pocketlauncher.ui.components.PreferredScreenBadge(preferredScreenByPackage[app.packageName], Modifier.align(Alignment.BottomEnd))
                        }
                        if (dockMenuSlot == slot && app != null) {
                            var nativeShortcuts by remember(app.packageName) {
                                mutableStateOf<List<com.pocketlauncher.data.NativeAppShortcut>?>(null)
                            }
                            LaunchedEffect(app.packageName) {
                                nativeShortcuts = com.pocketlauncher.data.AppShortcutsManager
                                    .loadShortcutsForPackage(context, app.packageName)
                            }
                            if (nativeShortcuts != null) ShortcutPopupMenu(
                                appLabel = app.label,
                                isSecondaryScreen = isSecondaryScreen,
                                hasSecondaryDisplay = hasSecondaryDisplay,
                                lockLayout = lockLayout,
                                preferredScreen = preferredScreenByPackage[app.packageName],
                                nativeShortcuts = nativeShortcuts.orEmpty(),
                                onLaunchShortcut = { sc ->
                                    onLaunchNativeShortcut(sc.packageName, sc.id)
                                },
                                onChangePreferredScreen = {
                                    onChangePreferredScreen(app, slot)
                                },
                                onOpenAppInfo = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                    ).apply {
                                        data = Uri.fromParts("package", app.packageName, null)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                onOpenOppositeScreen = { onOpenOpposite(app) },
                                onRemoveShortcut = { onRemoveDockSlot(slot) },
                                onUninstallApp = { onUninstallApp(app) },
                                onDismiss = onDismissDockMenu
                            )
                        }
                    }
                }
            }

            if (isVertical) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    slotsContent()
                }
            } else {
                Row(
                    modifier = (if (phoneStyle) Modifier.fillMaxWidth() else Modifier).padding(horizontal = 12.dp, vertical = if (phoneStyle) 16.dp else 8.dp),
                    horizontalArrangement = if (phoneStyle) Arrangement.SpaceEvenly else Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slotsContent()
                }
            }
        }
        if (dockDragSourceSlot != null && !dockDragEscaped) {
            val localFinger = dockDraggedRootPosition - dockRootOrigin
            val iconSizePx = with(density) { resolvedDockIconSizeDp.dp.toPx() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(50f)
                    .offset(
                        x = with(density) { (localFinger.x - iconSizePx / 2f).toDp() },
                        y = with(density) { (localFinger.y - iconSizePx / 2f).toDp() }
                    )
                    .size(resolvedDockIconSizeDp.dp),
                contentAlignment = Alignment.Center
            ) {
                dockDraggedApp?.let { dragged ->
                    ShortcutGridIcon(
                        app = dragged,
                        iconPackPackage = iconPackPackage,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        iconSize = resolvedDockIconSizeDp.dp,
                        showLabel = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun DockAppPickerDialog(
    apps: List<AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    onSelectApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.dock_add_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(apps, key = { it.componentKey }) { app ->
                        val bmp = remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 12.dp,
                            vertical = 4.dp
                        )
                    ) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberFolderCustomIcon(ref: FolderItemRef): androidx.compose.ui.graphics.ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current
    var icon by remember(ref.customIconPack, ref.customIconDrawable) {
        mutableStateOf(if (ref.customIconPack != null && ref.customIconDrawable != null)
            IconPackManager.getCachedCustomIcon(ref.customIconPack, ref.customIconDrawable) else null)
    }
    LaunchedEffect(ref.customIconPack, ref.customIconDrawable) {
        icon = if (ref.customIconPack != null && ref.customIconDrawable != null)
            IconPackManager.loadCustomIcon(context, ref.customIconPack, ref.customIconDrawable) else null
    }
    return icon
}

internal fun buildAndroidIconShapePath(
    iconShape: com.pocketlauncher.data.IconShape,
    width: Float,
    height: Float
): android.graphics.Path? {
    if (iconShape == com.pocketlauncher.data.IconShape.DEFAULT || width <= 0f || height <= 0f) return null
    val path = android.graphics.Path()
    val rect = android.graphics.RectF(0f, 0f, width, height)
    val minSide = minOf(width, height)
    when (iconShape) {
        com.pocketlauncher.data.IconShape.DEFAULT -> return null
        com.pocketlauncher.data.IconShape.CIRCLE -> path.addOval(rect, android.graphics.Path.Direction.CW)
        com.pocketlauncher.data.IconShape.SQUIRCLE -> path.addRoundRect(rect, minSide * 0.36f, minSide * 0.36f, android.graphics.Path.Direction.CW)
        com.pocketlauncher.data.IconShape.PIXEL -> path.addRoundRect(rect, minSide * 0.26f, minSide * 0.26f, android.graphics.Path.Direction.CW)
        com.pocketlauncher.data.IconShape.ROUNDED -> path.addRoundRect(rect, minSide * 0.14f, minSide * 0.14f, android.graphics.Path.Direction.CW)
        com.pocketlauncher.data.IconShape.TEARDROP -> {
            val big = minSide * 0.50f
            val small = minSide * 0.10f
            path.addRoundRect(
                rect,
                floatArrayOf(big, big, big, big, small, small, big, big),
                android.graphics.Path.Direction.CW
            )
        }
        com.pocketlauncher.data.IconShape.LEAF -> {
            val big = minSide * 0.50f
            val small = minSide * 0.14f
            path.addRoundRect(
                rect,
                floatArrayOf(big, big, small, small, big, big, small, small),
                android.graphics.Path.Direction.CW
            )
        }
        com.pocketlauncher.data.IconShape.CLOVER,
        com.pocketlauncher.data.IconShape.FLOWER,
        com.pocketlauncher.data.IconShape.BURST -> {
            val (petals, base, amp) = when (iconShape) {
                com.pocketlauncher.data.IconShape.CLOVER -> Triple(4, 0.86f, 0.14f)
                com.pocketlauncher.data.IconShape.FLOWER -> Triple(8, 0.89f, 0.11f)
                else -> Triple(12, 0.91f, 0.09f)
            }
            val cx = width / 2f
            val cy = height / 2f
            val maxR = minSide / 2f
            val steps = petals * 18
            for (i in 0..steps) {
                val theta = (2.0 * kotlin.math.PI * i / steps) - kotlin.math.PI / 2.0
                val r = maxR * (base + amp * kotlin.math.cos(petals * theta).toFloat())
                val x = cx + r * kotlin.math.cos(theta).toFloat()
                val y = cy + r * kotlin.math.sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
    }
    return path
}

internal fun composeIconShape(iconShape: com.pocketlauncher.data.IconShape): androidx.compose.ui.graphics.Shape? =
    when (iconShape) {
        com.pocketlauncher.data.IconShape.DEFAULT -> null
        com.pocketlauncher.data.IconShape.CIRCLE -> CircleShape
        com.pocketlauncher.data.IconShape.SQUIRCLE -> RoundedCornerShape(36)
        com.pocketlauncher.data.IconShape.PIXEL -> RoundedCornerShape(26)
        com.pocketlauncher.data.IconShape.ROUNDED -> RoundedCornerShape(14)
        com.pocketlauncher.data.IconShape.TEARDROP -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 10, bottomStartPercent = 50)
        com.pocketlauncher.data.IconShape.LEAF -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 14, bottomEndPercent = 50, bottomStartPercent = 14)
        com.pocketlauncher.data.IconShape.CLOVER,
        com.pocketlauncher.data.IconShape.FLOWER,
        com.pocketlauncher.data.IconShape.BURST -> androidx.compose.foundation.shape.GenericShape { size, _ ->
            buildAndroidIconShapePath(iconShape, size.width, size.height)?.let { androidPath ->
                addPath(androidPath.asComposePath())
            }
        }
    }

internal fun Modifier.clipIconShape(iconShape: com.pocketlauncher.data.IconShape): Modifier {
    val shape = composeIconShape(iconShape) ?: return this
    return clip(shape)
}

internal fun Modifier.scaleForIconShape(iconShape: com.pocketlauncher.data.IconShape): Modifier =
    if (iconShape == com.pocketlauncher.data.IconShape.DEFAULT) this
    else graphicsLayer {
        scaleX = 1.18f
        scaleY = 1.18f
    }

@Composable
internal fun ShortcutGridIcon(
    app: AppInfo?,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    iconSize: Dp,
    showLabel: Boolean,
    labelColor: Color = Color.White,
    labelOverride: String? = null,
    iconOverride: androidx.compose.ui.graphics.ImageBitmap? = null,
    fallbackComponentKey: String? = null,
    iconShape: com.pocketlauncher.data.IconShape = com.pocketlauncher.data.IconShape.DEFAULT
) {
    val resolvedLabel = labelOverride ?: app?.label.orEmpty()
    val cacheLookupKey = app?.componentKey ?: fallbackComponentKey
    val iconBitmap = iconOverride ?: remember(cacheLookupKey, iconPackPackage, packVersion, materialBgColor) {
        when {
            app != null -> IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
            fallbackComponentKey != null -> IconPackManager.resolveCachedIcon(fallbackComponentKey, iconPackPackage, materialBgColor)
            else -> null
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        Box {
        if (iconBitmap != null) {
            Box(modifier = Modifier.size(iconSize).clipIconShape(iconShape)) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = resolvedLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().scaleForIconShape(iconShape)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = resolvedLabel,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        val badgePrefs by LauncherSettings.prefs.collectAsState()
        if (app != null && badgePrefs.deviceType == com.pocketlauncher.data.DeviceType.DUAL_SCREEN_CONSOLE) {
            com.pocketlauncher.ui.components.PreferredScreenBadge(badgePrefs.preferredScreenByPackage[app.packageName], Modifier.align(Alignment.BottomEnd))
        }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = resolvedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal object FolderPageUi {
    private val pages = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    fun get(id: String): Int = pages[id] ?: 0
    fun set(id: String, page: Int) { pages[id] = page }
}

internal object SmartFolderUi {
    private val targets = androidx.compose.runtime.mutableStateMapOf<String, Triple<Int, Int, Int>>()
    fun get(key: String) = targets[key]
    fun open(key: String, target: Triple<Int, Int, Int>) { targets[key] = target }
    fun close(key: String) { targets.remove(key) }
}

@Composable
internal fun SmartFolderPickerHost(screenKey: String, config: GridConfig) {
    val target = SmartFolderUi.get(screenKey) ?: return
    val context = LocalContext.current
    com.pocketlauncher.ui.components.CompactDialog(
        onDismissRequest = { SmartFolderUi.close(screenKey) },
        title = { Text(stringResource(R.string.smart_folder_choose_category), style = MaterialTheme.typography.titleLarge) },
        content = {
            Column {
                com.pocketlauncher.data.AppCategory.entries.filter { it != com.pocketlauncher.data.AppCategory.ALL && it != com.pocketlauncher.data.AppCategory.FAVORITES }.forEach { category ->
                    Row(Modifier.fillMaxWidth().clickable {
                        val added = HomeGridRepository.addSmartFolder(context, screenKey, category, target.first, target.second, target.third, config)
                        if (!added) Toast.makeText(context, context.getString(R.string.error_no_space_here), Toast.LENGTH_SHORT).show()
                        SmartFolderUi.close(screenKey)
                    }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(category.icon, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp)); Text(stringResource(category.labelRes))
                    }
                }
            }
        },
        footer = { com.pocketlauncher.ui.components.CompactDialogButton(onClick = { SmartFolderUi.close(screenKey) }) { Text(stringResource(R.string.action_cancel)) } }
    )
}

internal object AppPairEditState {
    private val byScreen = androidx.compose.runtime.mutableStateMapOf<String, String>()
    fun get(screenKey: String): String? = byScreen[screenKey]
    fun set(screenKey: String, id: String) { byScreen[screenKey] = id }
    fun clear(screenKey: String) { byScreen.remove(screenKey) }
}

@Composable
internal fun AppPairEditDialogHost(
    pairId: String?, homeItems: List<HomeItem>, isDualScreenActive: Boolean,
    apps: List<AppInfo>, iconPackPackage: String?, materialBgColor: Int, packVersion: Int,
    screenKey: String, onDismiss: () -> Unit
) {
    if (!isDualScreenActive || pairId == null) return
    val pair = homeItems.filterIsInstance<HomeItem.AppPair>().firstOrNull { it.id == pairId } ?: return
    val context = LocalContext.current
    com.pocketlauncher.ui.components.CreateAppPairDialog(
        apps = apps, iconPackPackage = iconPackPackage, materialBgColor = materialBgColor,
        packVersion = packVersion, initialPair = pair,
        onConfirm = { top, bottom, label -> HomeGridRepository.updateAppPair(context, screenKey, pair.id, top, bottom, label) },
        onDismiss = onDismiss
    )
}

@Composable
internal fun AppPairGridIcon(
    folderShape: FolderShape,
    pair: HomeItem.AppPair,
    appsByComponent: Map<String, AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    iconSize: Dp,
    showLabel: Boolean,
    iconShape: com.pocketlauncher.data.IconShape = com.pocketlauncher.data.IconShape.DEFAULT
) {
    val topApp = appsByComponent[pair.topComponentKey]
    val bottomApp = appsByComponent[pair.bottomComponentKey]
    val topBmp = remember(topApp?.componentKey ?: pair.topComponentKey, iconPackPackage, packVersion, materialBgColor) {
        topApp?.let { IconPackManager.resolveIcon(it, iconPackPackage, materialBgColor) }
            ?: IconPackManager.resolveCachedIcon(pair.topComponentKey, iconPackPackage, materialBgColor)
    }
    val bottomBmp = remember(bottomApp?.componentKey ?: pair.bottomComponentKey, iconPackPackage, packVersion, materialBgColor) {
        bottomApp?.let { IconPackManager.resolveIcon(it, iconPackPackage, materialBgColor) }
            ?: IconPackManager.resolveCachedIcon(pair.bottomComponentKey, iconPackPackage, materialBgColor)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(when (folderShape) {
                    FolderShape.CIRCLE -> CircleShape
                    FolderShape.SQUIRCLE -> RoundedCornerShape(36)
                    FolderShape.PIXEL -> RoundedCornerShape(26)
                    FolderShape.ROUNDED -> RoundedCornerShape(16)
                })
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                .padding(4.dp)
        ) {
            topBmp?.let { img ->
                Box(
                    modifier = Modifier
                        .size(iconSize * 0.54f)
                        .align(Alignment.TopStart)
                        .clipIconShape(iconShape)
                ) {
                    Image(
                        bitmap = img,
                        contentDescription = topApp?.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().scaleForIconShape(iconShape)
                    )
                }
            }
            bottomBmp?.let { img ->
                Box(
                    modifier = Modifier
                        .size(iconSize * 0.54f)
                        .align(Alignment.BottomEnd)
                        .clipIconShape(iconShape)
                ) {
                    Image(
                        bitmap = img,
                        contentDescription = bottomApp?.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().scaleForIconShape(iconShape)
                    )
                }
            }
            if (topApp == null || bottomApp == null) {
                Icon(Icons.Rounded.Warning, contentDescription = stringResource(R.string.app_pair_missing_app), tint = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
            }
            // Big screen (5:3) at top-right next to top app, nudged toward center
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 7.dp)
                    .size(width = 15.dp, height = 9.dp)
                    .border(
                        width = 1.5.dp,
                        color = Color.White,
                        shape = RoundedCornerShape(2.5.dp)
                    )
            )
            // Small screen (4:3) at bottom-left next to bottom app, nudged toward center
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 4.dp, y = (-7).dp)
                    .size(width = 12.dp, height = 9.dp)
                    .border(
                        width = 1.5.dp,
                        color = Color.White,
                        shape = RoundedCornerShape(2.5.dp)
                    )
            )
        }
        if (showLabel) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = pair.label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun FolderGridIcon(
    folder: HomeItem.Folder,
    appsByComponent: Map<String, AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    iconSize: Dp,
    folderShape: FolderShape,
    showLabel: Boolean,
    iconShape: com.pocketlauncher.data.IconShape = com.pocketlauncher.data.IconShape.DEFAULT
) {
    val previewRefs = folder.items.take(4)
    val miniSize = (iconSize - 12.dp).coerceAtLeast(0.dp) / 2f
    val containerShape = when (folderShape) {
        FolderShape.CIRCLE -> CircleShape
        FolderShape.SQUIRCLE -> RoundedCornerShape(36)
        FolderShape.PIXEL -> RoundedCornerShape(26)
        FolderShape.ROUNDED -> RoundedCornerShape(16)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize + 4.dp)
                .clip(containerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (r in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (c in 0..1) {
                            val idx = r * 2 + c
                            val ref: FolderItemRef? = previewRefs.getOrNull(idx)
                            val app = ref?.let { appsByComponent[it.componentKey] }
                            val customIcon = ref?.let { rememberFolderCustomIcon(it) }
                            val bmp = customIcon ?: if (app != null) {
                                remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                    IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                                }
                            } else if (ref != null) {
                                remember(ref.componentKey, iconPackPackage, packVersion, materialBgColor) {
                                    IconPackManager.resolveCachedIcon(ref.componentKey, iconPackPackage, materialBgColor)
                                }
                            } else null
                            if (bmp != null) {
                                Box(modifier = Modifier.size(miniSize).clipIconShape(iconShape)) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().scaleForIconShape(iconShape)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(miniSize))
                            }
                        }
                    }
                }
            }
            if (folder.smartCategory != null) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = stringResource(R.string.smart_folder_add), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.BottomEnd).size(14.dp))
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = folder.title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun snapWidgetTargetCell(
    items: List<HomeItem>,
    movingWidgetId: String,
    page: Int,
    rawColFloat: Float,
    rawRowFloat: Float,
    colSpan: Int,
    rowSpan: Int,
    config: GridConfig
): Pair<Int, Int> {
    val maxCol = (config.columns - colSpan).coerceAtLeast(0)
    val maxRow = (config.rows - rowSpan).coerceAtLeast(0)
    val idealCol = rawColFloat.roundToInt().coerceIn(0, maxCol)
    val idealRow = rawRowFloat.roundToInt().coerceIn(0, maxRow)

    if (HomeGridRepository.computeTemporaryDisplacement(
            items = items,
            movingWidgetId = movingWidgetId,
            page = page,
            targetCol = idealCol,
            targetRow = idealRow,
            colSpan = colSpan,
            rowSpan = rowSpan,
            config = config
        ) != null
    ) {
        return idealCol to idealRow
    }

    var best: Pair<Int, Int>? = null
    var bestDist = Float.MAX_VALUE
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dc == 0 && dr == 0) continue
            val tc = idealCol + dc
            val tr = idealRow + dr
            if (tc in 0..maxCol && tr in 0..maxRow) {
                if (HomeGridRepository.computeTemporaryDisplacement(
                        items = items,
                        movingWidgetId = movingWidgetId,
                        page = page,
                        targetCol = tc,
                        targetRow = tr,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        config = config
                    ) != null
                ) {
                    val d = (tc - rawColFloat) * (tc - rawColFloat) + (tr - rawRowFloat) * (tr - rawRowFloat)
                    if (d < bestDist) {
                        bestDist = d
                        best = tc to tr
                    }
                }
            }
        }
    }
    return best ?: (idealCol to idealRow)
}

@Composable
internal fun androidx.compose.foundation.layout.BoxScope.UiEditSelectionOverlay(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                else Color.Transparent
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
