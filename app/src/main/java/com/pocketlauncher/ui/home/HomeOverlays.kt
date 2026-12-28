package com.pocketlauncher.ui.home

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.launch
import kotlin.math.hypot
import com.pocketlauncher.R
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.GridConfig
import com.pocketlauncher.data.HomeGridRepository
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.isResizableTile
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.ScreenSettings
import com.pocketlauncher.input.GamepadDispatcher
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.CreateAppPairDialog
import com.pocketlauncher.ui.components.EditShortcutDialog
import com.pocketlauncher.widget.WidgetOption
import com.pocketlauncher.widget.WidgetHostManager

/** Floating merge preview bubble and dragged-item overlay rendered above the home grid. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeDragOverlays(
    context: Context,
    appsByComponent: Map<String, AppInfo>,
    screenSettings: ScreenSettings,
    materialBgColor: Int,
    packVersion: Int,
    widgetHostManager: WidgetHostManager,
    homeGeometry: HomeGeometryState,
    homeDrag: HomeDragState,
    draggingHomeItem: HomeItem?,
    externalDraggedApp: AppInfo?,
    externalDraggedWidget: WidgetOption?,
    folderDragOut: FolderDragOutState?,
    mergeTarget: HomeItem?,
    hoveredCell: Pair<Int, Int>?,
    activeDraggedWidgetInfo: Triple<String?, Int, Int>?,
    tempDisplacements: Map<String, Pair<Int, Int>>?,
    crossScreenExitOffsetY: Float,
    gridWidthDp: Dp,
    gridHeightDp: Dp,
    cellWidthDp: Dp,
    cellHeightDp: Dp
) {
    val density = LocalDensity.current
    val draggedShortcutApp: AppInfo? = when {
        externalDraggedApp != null -> externalDraggedApp
        draggingHomeItem is HomeItem.Shortcut -> {
            appsByComponent["${draggingHomeItem.packageName}/${draggingHomeItem.activityName}"]
        }
        else -> null
    }
    if (draggedShortcutApp != null && mergeTarget != null && hoveredCell != null) {
        val (tCol, tRow) = hoveredCell
        val previewApps = buildList {
            when (mergeTarget) {
                is HomeItem.Shortcut -> {
                    appsByComponent["${mergeTarget.packageName}/${mergeTarget.activityName}"]?.let { add(it) }
                }
                is HomeItem.Folder -> {
                    mergeTarget.items.take(3).forEach { ref ->
                        appsByComponent[ref.componentKey]?.let { add(it) }
                    }
                }
                else -> {}
            }
            add(draggedShortcutApp)
        }

        var previewSize by remember { mutableStateOf(IntSize.Zero) }
        var bubbleVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { bubbleVisible = true }
        val bubbleScale by animateFloatAsState(
            targetValue = if (bubbleVisible) 1f else 0.85f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "mergeBubbleScale"
        )
        val bubbleAlpha by animateFloatAsState(
            targetValue = if (bubbleVisible) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "mergeBubbleAlpha"
        )
        val previewWidth = with(density) { previewSize.width.toDp() }
        val previewHeight = with(density) { previewSize.height.toDp() }
        val gap = 4.dp
        val previewY = if (cellHeightDp * tRow >= previewHeight + gap) {
            cellHeightDp * tRow - previewHeight - gap
        } else {
            cellHeightDp * (tRow + 1) + gap
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .zIndex(25f)
                .widthIn(max = gridWidthDp)
                .onSizeChanged { previewSize = it }
                .offset(
                    x = (cellWidthDp * tCol).coerceIn(0.dp, (gridWidthDp - previewWidth).coerceAtLeast(0.dp)),
                    y = previewY.coerceIn(0.dp, (gridHeightDp - previewHeight).coerceAtLeast(0.dp))
                )
                .graphicsLayer {
                    scaleX = bubbleScale
                    scaleY = bubbleScale
                    alpha = bubbleAlpha
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewApps.forEach { pApp ->
                    val bmp = remember(pApp.componentKey, screenSettings.iconPackPackage, packVersion, materialBgColor) {
                        IconPackManager.resolveIcon(pApp, screenSettings.iconPackPackage, materialBgColor)
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = pApp.label,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }
    }

    val floatingApp: AppInfo? = when {
        externalDraggedApp != null -> externalDraggedApp
        homeDrag.dockDragEscaped -> homeDrag.dockDraggedApp
        folderDragOut != null -> folderDragOut.app
        draggingHomeItem is HomeItem.Shortcut -> {
            appsByComponent["${draggingHomeItem.packageName}/${draggingHomeItem.activityName}"]
        }
        else -> null
    }

    if (floatingApp != null && (mergeTarget == null || homeDrag.hoverOpenedFolderId != null)) {
        Box(
            modifier = Modifier
                .zIndex(20f)
                .size(width = cellWidthDp, height = cellHeightDp)
                .graphicsLayer {
                    translationX = homeDrag.dragFingerOffsetInGrid.x - homeGeometry.cellWidthPx / 2f
                    translationY = homeDrag.dragFingerOffsetInGrid.y - homeGeometry.cellHeightPx / 2f +
                        (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY else 0f)
                    scaleX = 1.14f
                    scaleY = 1.14f
                },
            contentAlignment = Alignment.Center
        ) {
            ShortcutGridIcon(
                app = floatingApp,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                iconSize = screenSettings.iconSizeDp.dp,
                showLabel = screenSettings.showIconLabels,
                iconShape = screenSettings.iconShape
            )
        }
    } else if (draggingHomeItem is HomeItem.Folder) {
        Box(
            modifier = Modifier
                .zIndex(20f)
                .size(width = cellWidthDp, height = cellHeightDp)
                .graphicsLayer {
                    translationX = homeDrag.dragFingerOffsetInGrid.x - homeGeometry.cellWidthPx / 2f
                    translationY = homeDrag.dragFingerOffsetInGrid.y - homeGeometry.cellHeightPx / 2f +
                        (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY else 0f)
                    scaleX = 1.14f
                    scaleY = 1.14f
                },
            contentAlignment = Alignment.Center
        ) {
            FolderGridIcon(
                folder = draggingHomeItem,
                appsByComponent = appsByComponent,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                iconSize = screenSettings.iconSizeDp.dp,
                folderShape = screenSettings.folderShape,
                showLabel = screenSettings.showIconLabels,
                iconShape = screenSettings.iconShape
            )
        }
    } else if (draggingHomeItem is HomeItem.AppPair) {
        Box(
            modifier = Modifier
                .zIndex(20f)
                .size(width = cellWidthDp, height = cellHeightDp)
                .graphicsLayer {
                    translationX = homeDrag.dragFingerOffsetInGrid.x - homeGeometry.cellWidthPx / 2f
                    translationY = homeDrag.dragFingerOffsetInGrid.y - homeGeometry.cellHeightPx / 2f +
                        (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY else 0f)
                    scaleX = 1.14f
                    scaleY = 1.14f
                },
            contentAlignment = Alignment.Center
        ) {
            AppPairGridIcon(
                folderShape = screenSettings.folderShape,
                pair = draggingHomeItem,
                appsByComponent = appsByComponent,
                iconPackPackage = screenSettings.iconPackPackage,
                materialBgColor = materialBgColor,
                packVersion = packVersion,
                iconSize = screenSettings.iconSizeDp.dp,
                showLabel = screenSettings.showIconLabels,
                iconShape = screenSettings.iconShape
            )
        }
    } else if (activeDraggedWidgetInfo != null) {
        val (_, wColSpan, wRowSpan) = activeDraggedWidgetInfo
        val valid = tempDisplacements != null
        val widgetLabel = when {
            externalDraggedWidget != null -> externalDraggedWidget.label
            draggingHomeItem is HomeItem.Widget -> {
                remember(draggingHomeItem.appWidgetId, context) {
                    widgetHostManager.getWidgetInfo(draggingHomeItem.appWidgetId)?.loadLabel(context.packageManager)
                        ?: context.getString(R.string.widget_fallback_label)
                }
            }
            else -> stringResource(R.string.widget_fallback_label)
        }
        val boxW = cellWidthDp * wColSpan
        val boxH = cellHeightDp * wRowSpan
        val boxWPx = homeGeometry.cellWidthPx * wColSpan
        val boxHPx = homeGeometry.cellHeightPx * wRowSpan

        val isLiveWidget = draggingHomeItem != null && draggingHomeItem.isResizableTile
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = when {
                isLiveWidget && valid -> Color.Transparent
                isLiveWidget && !valid -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                valid -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
            },
            border = BorderStroke(
                2.dp,
                if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            ),
            shadowElevation = if (isLiveWidget) 0.dp else 12.dp,
            modifier = Modifier
                .zIndex(22f)
                .size(width = boxW, height = boxH)
                .graphicsLayer {
                    translationX = homeDrag.dragFingerOffsetInGrid.x - boxWPx / 2f
                    translationY = homeDrag.dragFingerOffsetInGrid.y - boxHPx / 2f +
                        (if (homeDrag.crossScreenTransferInProgress) crossScreenExitOffsetY else 0f)
                    scaleX = 1.03f
                    scaleY = 1.03f
                }
        ) {
            when {
                draggingHomeItem is HomeItem.Widget -> {
                    AndroidView(
                        factory = { ctx ->
                            // This is a second view of the same widget ID. Reporting its
                            // temporary drag size changes the provider options globally and
                            // can make the original switch to a smaller RemoteViews layout.
                            widgetHostManager.createHostView(draggingHomeItem.appWidgetId, ctx) ?: View(ctx)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    )
                }
                draggingHomeItem is HomeItem.GameShortcut -> {
                    com.pocketlauncher.ui.games.HomeGameShortcutTile(
                        item = draggingHomeItem,
                        showLabel = screenSettings.showIconLabels,
                        isFocused = false
                    )
                }
                draggingHomeItem is HomeItem.GameSystemFolder -> {
                    com.pocketlauncher.ui.games.HomeGameSystemFolderTile(
                        item = draggingHomeItem,
                        showLabel = screenSettings.showIconLabels,
                        isFocused = false
                    )
                }
                draggingHomeItem is HomeItem.HubWidget -> {
                    com.pocketlauncher.ui.games.PocketHubHomeWidgetCard(
                        item = draggingHomeItem,
                        screenKey = "primary",
                        isFocused = false,
                        onOpenPocketHub = {},
                        onLongClick = {}
                    )
                }
                externalDraggedWidget?.preview != null -> {
                    Image(
                        bitmap = externalDraggedWidget.preview,
                        contentDescription = widgetLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = widgetLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (valid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${wColSpan}×${wRowSpan}",
                            style = MaterialTheme.typography.labelSmall,
                            color = (if (valid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer).copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

/** Hosts modal dialogs opened from [HomeScreen]. */
@Composable
internal fun HomeDialogsHost(
    context: Context,
    homeScreenKey: String,
    gridConfig: GridConfig,
    apps: List<AppInfo>,
    homeItems: List<HomeItem>,
    screenSettings: ScreenSettings,
    isDualScreenActive: Boolean,
    materialBgColor: Int,
    packVersion: Int,
    gamepadDispatcher: GamepadDispatcher?,
    homeAux: HomeAuxiliaryState,
    editingFolderShortcut: Pair<String, FolderItemRef>?,
    onDismissEditingFolderShortcut: () -> Unit,
    editingShortcutTarget: HomeItem.Shortcut?,
    onDismissEditingShortcut: () -> Unit,
    onUpdateShortcutCustomization: (String, String?, String?, String?) -> Unit,
    confirmDeleteFolder: HomeItem.Folder?,
    onDismissDeleteFolder: () -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onRemovePage: (Int) -> Unit,
    confirmUnlockLayoutDialog: Boolean,
    onDismissUnlockLayout: () -> Unit,
    onUnlockLayout: () -> Unit,
    onEnterEditModeAfterUnlock: () -> Unit,
    appPairCreateTarget: Triple<Int, Int, Int>?,
    onDismissAppPairCreate: () -> Unit,
    onAddAppPair: (AppInfo, AppInfo, String, Int, Int, Int) -> Unit,
    onSetDockItem: (Int, AppInfo) -> Unit
) {
    editingFolderShortcut?.let { (folderId, ref) ->
        EditShortcutDialog(
            shortcut = HomeItem.Shortcut(
                packageName = ref.packageName,
                activityName = ref.activityName,
                label = ref.label,
                col = 0,
                row = 0,
                customLabel = ref.customLabel,
                customIconPack = ref.customIconPack,
                customIconDrawable = ref.customIconDrawable
            ),
            onSave = { label, pack, drawable ->
                HomeGridRepository.updateFolderShortcut(
                    context,
                    homeScreenKey,
                    folderId,
                    ref.copy(customLabel = label, customIconPack = pack, customIconDrawable = drawable)
                )
            },
            onDismiss = onDismissEditingFolderShortcut
        )
    }

    editingShortcutTarget?.let { target ->
        EditShortcutDialog(
            shortcut = target,
            onSave = { customLabel, customPack, customDrawable ->
                onUpdateShortcutCustomization(
                    target.id,
                    customLabel,
                    customPack,
                    customDrawable
                )
            },
            onDismiss = onDismissEditingShortcut
        )
    }

    confirmDeleteFolder?.let { folderToDelete ->
        CompactDialog(
            onDismissRequest = onDismissDeleteFolder,
            dimBehind = false,
            title = {
                Text(
                    text = stringResource(R.string.delete_folder_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.delete_folder_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = onDismissDeleteFolder) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        onDismissDeleteFolder()
                        onRemoveItem(folderToDelete)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }
        )
    }

    homeAux.confirmDeletePage?.let { pageToDelete ->
        CompactDialog(
            onDismissRequest = { homeAux.confirmDeletePage = null },
            inlineOverlay = true,
            title = {
                Text(
                    text = stringResource(R.string.delete_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.delete_screen_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(
                    onClick = { homeAux.confirmDeletePage = null },
                    modifier = if (gamepadDispatcher?.usingGamepad == true && homeAux.confirmDeleteFocused == 0) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    } else Modifier
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    modifier = if (gamepadDispatcher?.usingGamepad == true && homeAux.confirmDeleteFocused == 1) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    } else Modifier,
                    onClick = {
                        homeAux.confirmDeletePage = null
                        onRemovePage(pageToDelete)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }
        )
    }

    if (confirmUnlockLayoutDialog) {
        CompactDialog(
            onDismissRequest = onDismissUnlockLayout,
            title = {
                Text(
                    text = stringResource(R.string.unlock_layout_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            content = {
                Text(
                    text = stringResource(R.string.unlock_layout_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            footer = {
                CompactDialogButton(onClick = onDismissUnlockLayout) {
                    Text(stringResource(R.string.action_cancel))
                }
                CompactDialogButton(
                    onClick = {
                        onDismissUnlockLayout()
                        onUnlockLayout()
                        onEnterEditModeAfterUnlock()
                    }
                ) {
                    Text(stringResource(R.string.action_enable))
                }
            }
        )
    }

    SmartFolderPickerHost(homeScreenKey, gridConfig)

    appPairCreateTarget?.let { (page, col, row) ->
        CreateAppPairDialog(
            apps = apps,
            iconPackPackage = screenSettings.iconPackPackage,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            onConfirm = { topApp, bottomApp, label ->
                onAddAppPair(topApp, bottomApp, label, page, col, row)
            },
            onDismiss = onDismissAppPairCreate
        )
    }

    AppPairEditDialogHost(
        pairId = AppPairEditState.get(homeScreenKey),
        homeItems = homeItems,
        isDualScreenActive = isDualScreenActive,
        apps = apps,
        iconPackPackage = screenSettings.iconPackPackage,
        materialBgColor = materialBgColor,
        packVersion = packVersion,
        screenKey = homeScreenKey,
        onDismiss = { AppPairEditState.clear(homeScreenKey) }
    )

    homeAux.dockPickerSlot?.let { slot ->
        val existingPairs = remember(homeItems) { homeItems.filterIsInstance<HomeItem.AppPair>() }
        DockAppPickerDialog(
            apps = apps,
            existingPairs = existingPairs,
            iconPackPackage = screenSettings.iconPackPackage,
            materialBgColor = materialBgColor,
            packVersion = packVersion,
            onSelectApp = { app ->
                onSetDockItem(slot, app)
                homeAux.dockPickerSlot = null
            },
            onSelectSpecialRef = { ref ->
                com.pocketlauncher.data.HomeGridRepository.setDockRef(context, homeScreenKey, slot, ref)
                homeAux.dockPickerSlot = null
            },
            onDismiss = { homeAux.dockPickerSlot = null }
        )
    }
}

/** Drop zone displayed at the edge facing the opposite display during dual-screen drag transfers. */
@Composable
internal fun OppositeScreenDropZone(
    isSecondaryScreen: Boolean,
    oppositeZoneAlpha: Float,
    homeGeometry: HomeGeometryState
) {
    val dropZoneShape = if (isSecondaryScreen) {
        RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
    }
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = oppositeZoneAlpha)
    val labelRes = if (isSecondaryScreen) {
        R.string.drop_zone_move_to_top
    } else {
        R.string.drop_zone_move_to_bottom
    }
    Box(
        modifier = Modifier
            .width(homeGeometry.gridWidthDpState)
            .height(homeGeometry.cellHeightDpState / 2f)
            .drawWithContent {
                drawContent()
                val strokeWidth = 1.dp.toPx()
                val radius = 16.dp.toPx().coerceAtMost(size.height / 2f).coerceAtMost(size.width / 2f)
                val control = radius * 0.55228475f
                val borderPath = Path().apply {
                    if (isSecondaryScreen) {
                        moveTo(0f, 0f)
                        lineTo(0f, size.height - radius)
                        cubicTo(0f, size.height - radius + control, radius - control, size.height, radius, size.height)
                        lineTo(size.width - radius, size.height)
                        cubicTo(size.width - radius + control, size.height, size.width, size.height - radius + control, size.width, size.height - radius)
                        lineTo(size.width, 0f)
                    } else {
                        moveTo(0f, size.height)
                        lineTo(0f, radius)
                        cubicTo(0f, radius - control, radius - control, 0f, radius, 0f)
                        lineTo(size.width - radius, 0f)
                        cubicTo(size.width - radius + control, 0f, size.width, radius - control, size.width, radius)
                        lineTo(size.width, size.height)
                    }
                }
                drawPath(borderPath, borderColor, style = Stroke(width = strokeWidth))
            }
            .clip(dropZoneShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = oppositeZoneAlpha)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}


/** Open folder overlay anchored near the folder icon on the home grid. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HomeOpenFolderOverlay(
    context: android.content.Context,
    homeScreenKey: String,
    gridConfig: GridConfig,
    appsByComponent: Map<String, AppInfo>,
    homeItems: List<HomeItem>,
    latestHomeItems: List<HomeItem>,
    screenSettings: ScreenSettings,
    isSecondaryScreen: Boolean,
    isDualScreenActive: Boolean,
    hapticEnabled: Boolean,
    materialBgColor: Int,
    packVersion: Int,
    pagerState: PagerState,
    gamepadDispatcher: com.pocketlauncher.input.GamepadDispatcher?,
    homeGeometry: HomeGeometryState,
    homeDrag: HomeDragState,
    homeAux: HomeAuxiliaryState,
    isAnyDragging: Boolean,
    preferredScreenByPackage: Map<String, String>,
    view: android.view.View,
    density: androidx.compose.ui.unit.Density,
    clearContextPopups: () -> Unit,
    computeEdgeDirection: (Float) -> Int,
    computeOppositeDropDirection: (Float) -> Int,
    updateHoverFolderDrag: (androidx.compose.ui.geometry.Offset) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onExtractFromFolder: (String, Int, Int, Int, Int) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchOppositeScreen: (AppInfo) -> Unit,
    onLaunchPinnedShortcut: (String, String, Boolean) -> Unit,
    onChangePreferredScreen: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    latestReorderFolderItem: (String, Int, Int) -> Unit
) {
        // Open Folder Overlay (anchored near folder icon with exact measured size; smooth fade/scale in place)
        val openFolder = homeItems.firstOrNull { it.id == homeAux.openFolderId } as? HomeItem.Folder
        if (openFolder != null) {
            val isDraggingOut = homeAux.folderDragOut != null && homeDrag.hoverOpenedFolderId != openFolder.id
            var folderSize by remember(openFolder.id) { mutableStateOf(IntSize.Zero) }
            var folderPanelBounds by remember(openFolder.id) { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
            var folderGridOrigin by remember(openFolder.id) { mutableStateOf(Offset.Zero) }
            var folderReorderTargetIndex by remember(openFolder.id) { mutableStateOf<Int?>(null) }
            var categoryPickerApp by remember(openFolder.id) { mutableStateOf<AppInfo?>(null) }
            val folderMenuBlur by animateDpAsState(
                targetValue = if (homeAux.folderItemMenuKey != null && !isAnyDragging) 10.dp else 0.dp,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "folderMenuBlur"
            )
            val folderMenuDim by animateFloatAsState(
                targetValue = if (homeAux.folderItemMenuKey != null && !isAnyDragging) 0.26f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "folderMenuDim"
            )
            val isMeasured = folderSize != IntSize.Zero
            val openScale by animateFloatAsState(
                targetValue = if (isMeasured) 1f else 0.88f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "folder_open_scale"
            )
            val openAlpha by animateFloatAsState(
                targetValue = if (isMeasured && !isDraggingOut) 1f else 0f,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "folder_open_alpha"
            )

            val padPx = with(density) { 8.dp.roundToPx() }
            val maxW = homeGeometry.gridWidthPx.toInt().coerceAtLeast(1)
            val maxH = homeGeometry.gridHeightPx.toInt().coerceAtLeast(1)

            val iconLeftPx = (homeGeometry.cellWidthPx * openFolder.col).toInt()
            val iconRightPx = (homeGeometry.cellWidthPx * (openFolder.col + 1)).toInt()
            val iconTopPx = (homeGeometry.cellHeightPx * openFolder.row).toInt()
            val iconBottomPx = (homeGeometry.cellHeightPx * (openFolder.row + 1)).toInt()

            val anchorXPx = if (!isMeasured) {
                iconLeftPx
            } else if (iconLeftPx + folderSize.width <= maxW - padPx) {
                iconLeftPx.coerceAtLeast(padPx)
            } else {
                (iconRightPx - folderSize.width).coerceIn(padPx, (maxW - folderSize.width - padPx).coerceAtLeast(padPx))
            }

            val spaceBelowPx = maxH - iconBottomPx
            val anchorYPx = if (!isMeasured) {
                iconBottomPx
            } else if (spaceBelowPx >= folderSize.height + padPx || spaceBelowPx >= iconTopPx) {
                iconBottomPx.coerceIn(padPx, (maxH - folderSize.height - padPx).coerceAtLeast(padPx))
            } else {
                (iconTopPx - folderSize.height).coerceIn(padPx, (maxH - folderSize.height - padPx).coerceAtLeast(padPx))
            }

            Box(
                modifier = Modifier
                    .zIndex(30f)
                    .fillMaxSize()
                    .alpha(if (isDraggingOut) 0f else 1f)
                    .clickable(
                        enabled = !isDraggingOut,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { homeAux.openFolderId = null }
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerHigh, Color.Black, folderMenuDim).copy(alpha = 0.92f),
                    tonalElevation = 8.dp,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .offset { IntOffset(anchorXPx + (homeDrag.gridOriginInRoot.x - homeGeometry.rootOriginX).toInt(), anchorYPx + (homeDrag.gridOriginInRoot.y - homeGeometry.rootOriginY).toInt()) }
                        .onSizeChanged { folderSize = it }
                        .onGloballyPositioned { coords ->
                            folderPanelBounds = androidx.compose.ui.geometry.Rect(
                                coords.positionInRoot(),
                                androidx.compose.ui.geometry.Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                            )
                            if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderBounds = folderPanelBounds
                        }
                        .graphicsLayer {
                            scaleX = openScale
                            scaleY = openScale
                            alpha = openAlpha
                        }
                        .widthIn(min = 190.dp, max = 340.dp)
                        .clickable(
                            enabled = !isDraggingOut,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        var titleText by remember(openFolder.id, openFolder.title) {
                            mutableStateOf(openFolder.title)
                        }
                        Box(Modifier.fillMaxWidth()
                            .blur(folderMenuBlur, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)) {
                        BasicTextField(
                            value = titleText,
                            onValueChange = {
                                titleText = it
                                onRenameFolder(openFolder.id, it)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        )

                        if (openFolder.smartCategory != null) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = stringResource(R.string.smart_folder_add), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
                            com.pocketlauncher.data.AppCategory.entries.firstOrNull { it.name == openFolder.smartCategory }?.let { category ->
                                Icon(category.icon, contentDescription = stringResource(category.labelRes), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopStart).size(16.dp))
                            }
                        }
                        }

                        val previewInsert = if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderInsertIndex else null
                        val previewCount = openFolder.items.size + if (previewInsert != null) 1 else 0
                        val folderCols = if (LauncherSettings.prefs.value.deviceType == com.pocketlauncher.data.DeviceType.PHONE) 3 else 4
                        val pageCountInFolder = ((previewCount + 11) / 12).coerceAtLeast(1)
                        val folderPage = FolderPageUi.get(openFolder.id).coerceIn(0, pageCountInFolder - 1)
                        val pageItemsCount = (previewCount - folderPage * 12).coerceIn(0, 12)
                        val rowCount = ((pageItemsCount + folderCols - 1) / folderCols).coerceAtLeast(1)
                        val columnCount = pageItemsCount.coerceAtMost(folderCols).coerceAtLeast(1)
                        val cellPitchX = 78.dp
                        val cellPitchY = 86.dp
                        val targetGridWidth = 68.dp * columnCount + 10.dp * (columnCount - 1)
                        val targetGridHeight = 76.dp * rowCount + 10.dp * (rowCount - 1)
                        val folderGridWidth by animateDpAsState(
                            targetValue = targetGridWidth,
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            label = "folderGridW_${openFolder.id}"
                        )
                        val folderGridHeight by animateDpAsState(
                            targetValue = targetGridHeight,
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            label = "folderGridH_${openFolder.id}"
                        )
                        Box(Modifier.width(folderGridWidth).height(folderGridHeight).pointerInput(openFolder.id, folderPage, pageCountInFolder) {
                            var horizontal = 0f
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, amount -> horizontal += amount; change.consume() },
                                onDragEnd = {
                                    val next = when { horizontal < -with(density) { 40.dp.toPx() } -> folderPage + 1; horizontal > with(density) { 40.dp.toPx() } -> folderPage - 1; else -> folderPage }
                                    FolderPageUi.set(openFolder.id, next.coerceIn(0, pageCountInFolder - 1)); horizontal = 0f
                                }, onDragCancel = { horizontal = 0f }
                            )
                        }.onGloballyPositioned {
                            folderGridOrigin = it.positionInRoot()
                            if (homeDrag.hoverOpenedFolderId == openFolder.id) homeDrag.hoverFolderGridOrigin = it.positionInRoot()
                        }) {
                            openFolder.items.forEachIndexed { itemIndex, ref ->
                                key(ref.componentKey) {
                                val displayIndex = if (previewInsert != null && itemIndex >= previewInsert) itemIndex + 1 else itemIndex
                                if (displayIndex / 12 == folderPage) {
                                        val localIndex = displayIndex % 12
                                        val colIdx = localIndex % folderCols
                                        val rowIdx = localIndex / folderCols
                                        val targetX = cellPitchX * colIdx
                                        val targetY = cellPitchY * rowIdx
                                        val animatedX by animateDpAsState(
                                            targetValue = targetX,
                                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                            label = "folderItemX_${ref.componentKey}"
                                        )
                                        val animatedY by animateDpAsState(
                                            targetValue = targetY,
                                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                            label = "folderItemY_${ref.componentKey}"
                                        )
                                        val app = appsByComponent[ref.componentKey]
                                        if (app != null) {
                                            var itemOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                                            val isFolderItemFocused = homeAux.folderGamepadFocus && homeAux.focusedFolderIndex == itemIndex
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = animatedX, y = animatedY)
                                                    .size(width = 68.dp, height = 76.dp)
                                                    .graphicsLayer { alpha = if (homeAux.folderDragCurrentIndex == itemIndex) 0f else 1f }
                                                    .then(
                                                        if (isFolderItemFocused) {
                                                            Modifier
                                                                .background(
                                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                                    RoundedCornerShape(14.dp)
                                                                )
                                                                .border(
                                                                    2.dp,
                                                                    MaterialTheme.colorScheme.primary,
                                                                    RoundedCornerShape(14.dp)
                                                                )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .onGloballyPositioned { coords ->
                                                        itemOriginInRoot = coords.positionInRoot()
                                                    }
                                                    .then(
                                                        if ((folderReorderTargetIndex == itemIndex && itemIndex != homeAux.folderDragOut?.itemIndex) ||
                                                            (homeDrag.hoverOpenedFolderId == openFolder.id && homeDrag.hoverFolderInsertIndex == itemIndex)) {
                                                            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                                        } else Modifier
                                                    )
                                                    .pointerInput(openFolder.id, gridConfig) {
                                                        awaitEachGesture {
                                                            try {
                                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                                            val touchSlop = viewConfiguration.touchSlop
                                                            val downTime = android.os.SystemClock.uptimeMillis()

                                                            var longPressTriggered = false
                                                            var draggingOut = false
                                                            var preDrag = Offset.Zero
                                                            var postDrag = Offset.Zero
                                                            var lastSnappedCell: Pair<Int, Int>? = null
                                                            var currentFolderIndex = itemIndex

                                                            while (true) {
                                                                val event = if (!longPressTriggered) {
                                                                    val rem = (longPressTimeout - (android.os.SystemClock.uptimeMillis() - downTime))
                                                                        .coerceAtLeast(1L)
                                                                    val timed = withTimeoutOrNull(rem) {
                                                                        awaitPointerEvent(PointerEventPass.Main)
                                                                    }
                                                                    if (timed == null) {
                                                                        longPressTriggered = true
                                                                        homeAux.folderItemMenuKey = ref.componentKey
                                                                        if (hapticEnabled) {
                                                                            view.performHapticFeedback(
                                                                                HapticFeedbackConstants.LONG_PRESS
                                                                            )
                                                                        }
                                                                        continue
                                                                    }
                                                                    timed
                                                                } else {
                                                                    awaitPointerEvent(PointerEventPass.Main)
                                                                }

                                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                                if (change == null || !change.pressed) {
                                                                    if (!longPressTriggered) {
                                                                        homeAux.openFolderId = null
                                                                        onLaunchApp(app)
                                                                    } else if (draggingOut && !homeDrag.crossScreenDropCompleted) {
                                                                        val target = homeAux.hoveredCell
                                                                        val dropPage = pagerState.currentPage
                                                                        if (homeDrag.hoverOpenedFolderId == openFolder.id && homeDrag.hoverFolderBounds.contains(homeDrag.hoverFolderFinger)) {
                                                                            val insertAt = (homeDrag.hoverFolderInsertIndex ?: currentFolderIndex).coerceIn(0, openFolder.items.lastIndex)
                                                                            homeDrag.hoverOpenedFolderId = null
                                                                            homeDrag.hoverFolderInsertIndex = null
                                                                            homeAux.folderDragOut = null
                                                                            latestReorderFolderItem(openFolder.id, currentFolderIndex, insertAt)
                                                                        } else if (target != null &&
                                                                            HomeGridRepository.canPlaceItem(
                                                                                latestHomeItems,
                                                                                "",
                                                                                dropPage,
                                                                                target.first,
                                                                                target.second,
                                                                                gridConfig,
                                                                                1,
                                                                                1
                                                                            )
                                                                        ) {
                                                                            onExtractFromFolder(
                                                                                openFolder.id,
                                                                            currentFolderIndex,
                                                                                dropPage,
                                                                                target.first,
                                                                                target.second
                                                                            )
                                                                        }
                                                                        if (homeDrag.hoverOpenedFolderId != null || homeAux.folderDragOut != null) homeAux.openFolderId = null
                                                                    }
                                                                    if (draggingOut) clearContextPopups()
                                                                    if (!homeDrag.crossScreenTransferInProgress) {
                                                                        homeAux.folderDragOut = null
                                                                        homeAux.hoveredCell = null
                                                                        homeDrag.edgeDirection = 0
                                                                        homeDrag.oppositeDropDirection = 0
                                                                        homeDrag.crossScreenDropCompleted = false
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
                                                                    postDrag += delta
                                                                    if (hypot(postDrag.x, postDrag.y) > touchSlop) homeAux.folderItemMenuKey = null
                                                                    val fingerInRoot = itemOriginInRoot + change.position
                                                                    val insideFolder = folderPanelBounds.contains(fingerInRoot)
                                                                    homeAux.folderDragFingerRoot = fingerInRoot
                                                                    val targetIndex = if (insideFolder) {
                                                                        val local = fingerInRoot - folderGridOrigin
                                                                        val pitchX = with(density) { cellPitchX.toPx() }
                                                                        val pitchY = with(density) { cellPitchY.toPx() }
                                                                        val col = (local.x / pitchX).toInt()
                                                                        val row = (local.y / pitchY).toInt()
                                                                        val index = folderPage * 12 + row * folderCols + col
                                                                        index.takeIf { local.x >= 0f && local.y >= 0f && col in 0 until folderCols && row in 0..2 && it in openFolder.items.indices && it != currentFolderIndex }
                                                                    } else null
                                                                    folderReorderTargetIndex = targetIndex
                                                                    if (insideFolder && targetIndex != null && targetIndex != currentFolderIndex) {
                                                                        latestReorderFolderItem(openFolder.id, currentFolderIndex, targetIndex)
                                                                        currentFolderIndex = targetIndex
                                                                        homeAux.folderDragCurrentIndex = targetIndex
                                                                        if (hapticEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                                    }
                                                                    if (!draggingOut && insideFolder && hypot(postDrag.x, postDrag.y) > touchSlop) {
                                                                        homeAux.folderInternalDragApp = app
                                                                        homeAux.folderDragCurrentIndex = currentFolderIndex
                                                                    }
                                                                    if (!draggingOut && !insideFolder && hypot(postDrag.x, postDrag.y) > touchSlop) {
                                                                        draggingOut = true
                                                                        folderReorderTargetIndex = null
                                                                        homeAux.folderInternalDragApp = null
                                                                        homeAux.folderDragFingerRoot = null
                                                                        homeAux.folderDragCurrentIndex = -1
                                                                        homeDrag.crossScreenDropCompleted = false
                                                                        homeDrag.oppositeDropDirection = 0
                                                                        homeAux.folderDragOut = FolderDragOutState(
                                                                            folderId = openFolder.id,
                                                                            itemIndex = currentFolderIndex,
                                                                            app = app
                                                                        )
                                                                        homeDrag.dragFingerOffsetInGrid = fingerInRoot - homeDrag.gridOriginInRoot
                                                                    } else if (draggingOut) {
                                                                        homeDrag.dragFingerOffsetInGrid += delta
                                                                    }

                                                                    if (draggingOut) {
                                                                        val fx = homeDrag.dragFingerOffsetInGrid.x
                                                                        val fy = homeDrag.dragFingerOffsetInGrid.y
                                                                        if (homeDrag.hoverOpenedFolderId != null) {
                                                                            val finger = homeDrag.gridOriginInRoot + homeDrag.dragFingerOffsetInGrid
                                                                            updateHoverFolderDrag(finger)
                                                                        }

                                                                        homeDrag.edgeDirection = computeEdgeDirection(homeDrag.gridOriginInRoot.x + fx)
                                                                        homeDrag.oppositeDropDirection = computeOppositeDropDirection(homeDrag.gridOriginInRoot.y + fy)

                                                                        val targetCol = (fx / homeGeometry.cellWidthPx)
                                                                            .toInt()
                                                                            .coerceIn(0, gridConfig.columns - 1)
                                                                        val targetRow = (fy / homeGeometry.cellHeightPx)
                                                                            .toInt()
                                                                            .coerceIn(0, gridConfig.rows - 1)
                                                                        val targetCell = targetCol to targetRow
                                                                        homeAux.hoveredCell = targetCell

                                                                        if (targetCell != lastSnappedCell) {
                                                                            lastSnappedCell = targetCell
                                                                            if (hapticEnabled &&
                                                                                HomeGridRepository.canPlaceItem(
                                                                                    homeItems,
                                                                                    "",
                                                                                    pagerState.currentPage,
                                                                                    targetCol,
                                                                                    targetRow,
                                                                                    gridConfig,
                                                                                    1,
                                                                                    1
                                                                                )
                                                                            ) {
                                                                                view.performHapticFeedback(
                                                                                    HapticFeedbackConstants.CLOCK_TICK
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            } finally {
                                                                homeAux.folderDragOut = null
                                                                homeDrag.hoverOpenedFolderId = null
                                                                homeDrag.hoverFolderInsertIndex = null
                                                                folderReorderTargetIndex = null
                                                                homeAux.folderInternalDragApp = null
                                                                homeAux.folderDragFingerRoot = null
                                                                homeAux.folderDragCurrentIndex = -1
                                                                homeAux.hoveredCell = null
                                                                homeDrag.edgeDirection = 0
                                                            }
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(Modifier
                                                    .blur(if (homeAux.folderItemMenuKey != ref.componentKey) folderMenuBlur else 0.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)) {
                                                ShortcutGridIcon(
                                                    app = app,
                                                    iconPackPackage = screenSettings.iconPackPackage,
                                                    materialBgColor = materialBgColor,
                                                    packVersion = packVersion,
                                                    iconSize = 44.dp,
                                                    showLabel = true,
                                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                                    labelOverride = ref.customLabel,
                                                    iconOverride = rememberFolderCustomIcon(ref),
                                                    iconShape = screenSettings.iconShape
                                                )
                                                }
                                                if (homeAux.folderItemMenuKey == ref.componentKey) {
                                                    FolderItemPopup(
                                                        app = app, label = ref.customLabel ?: app.label,
                                                        isSecondaryScreen = isSecondaryScreen,
                                                        hasSecondaryDisplay = isDualScreenActive,
                                                        gamepadFocus = gamepadDispatcher?.usingGamepad == true,
                                                        lockLayout = screenSettings.lockLayout,
                                                        preferredScreen = preferredScreenByPackage[app.packageName],
                                                        onLaunchShortcut = { pkg, id -> onLaunchPinnedShortcut(pkg, id, false) },
                                                        onEdit = { homeAux.editingFolderShortcut = openFolder.id to ref },
                                                        onRemove = if (openFolder.smartCategory == null) ({ HomeGridRepository.removeFolderShortcut(context, homeScreenKey, openFolder.id, ref.componentKey) }) else null,
                                                        onChangeCategory = if (openFolder.smartCategory != null) ({ categoryPickerApp = app }) else null,
                                                        onChangePreferredScreen = { onChangePreferredScreen(app) },
                                                        onUninstall = onUninstallApp,
                                                        onOpenOppositeScreen = { onLaunchOppositeScreen(app) },
                                                        onDismiss = { homeAux.folderItemMenuKey = null }
                                                    )
                                                }
                                            }
                                        }
                                }
                                }
                            }
                        }
                        if (pageCountInFolder > 1) {
                            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(pageCountInFolder) { page ->
                                    val selected = page == folderPage
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (selected) 16.dp else 6.dp,
                                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        label = "fldDotW_$page"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .4f),
                                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                        label = "fldDotC_$page"
                                    )
                                    Box(Modifier.size(width = dotWidth, height = 6.dp).clip(CircleShape).background(dotColor).clickable { FolderPageUi.set(openFolder.id, page) })
                                }
                            }
                        }
                    }
                }
            }
            categoryPickerApp?.let { targetApp ->
                val customCategories = LauncherSettings.prefs.value.customCategories
                com.pocketlauncher.ui.components.ChangeCategoryDialog(
                    appLabel = targetApp.label,
                    currentCategory = targetApp.category,
                    hasCustomCategory = targetApp.packageName in customCategories,
                    onSelectCategory = { chosen ->
                        com.pocketlauncher.data.AppRepository.setAppCustomCategory(
                            context,
                            targetApp.packageName,
                            chosen
                        )
                    },
                    onDismiss = { categoryPickerApp = null }
                )
            }
        }

        if (homeAux.folderInternalDragApp != null && homeAux.folderDragFingerRoot != null && homeAux.folderDragOut == null) {
            val fingerInGrid = homeAux.folderDragFingerRoot!! - Offset(homeGeometry.rootOriginX, homeGeometry.rootOriginY)
            Box(
                modifier = Modifier
                    .zIndex(45f)
                    .size(width = 68.dp, height = 76.dp)
                    .graphicsLayer {
                        translationX = fingerInGrid.x - with(density) { 34.dp.toPx() }
                        translationY = fingerInGrid.y - with(density) { 38.dp.toPx() }
                    },
                contentAlignment = Alignment.Center
            ) {
                ShortcutGridIcon(
                    app = homeAux.folderInternalDragApp,
                    iconPackPackage = screenSettings.iconPackPackage,
                    materialBgColor = materialBgColor,
                    packVersion = packVersion,
                    iconSize = screenSettings.iconSizeDp.dp,
                    showLabel = true,
                    iconShape = screenSettings.iconShape
                )
            }
        }
        val shortcutOverFolder = homeAux.draggingHomeItem as? HomeItem.Shortcut
        if (homeDrag.hoverOpenedFolderId != null && (shortcutOverFolder != null || homeAux.folderDragOut != null)) {
            val draggedApp = shortcutOverFolder?.let { appsByComponent["${it.packageName}/${it.activityName}"] } ?: homeAux.folderDragOut?.app
            Box(
                modifier = Modifier.zIndex(46f)
                    .size(68.dp, 76.dp)
                    .graphicsLayer {
                        translationX = homeDrag.gridOriginInRoot.x - homeGeometry.rootOriginX + homeDrag.dragFingerOffsetInGrid.x - with(density) { 34.dp.toPx() }
                        translationY = homeDrag.gridOriginInRoot.y - homeGeometry.rootOriginY + homeDrag.dragFingerOffsetInGrid.y - with(density) { 38.dp.toPx() }
                    },
                contentAlignment = Alignment.Center
            ) {
                ShortcutGridIcon(draggedApp, screenSettings.iconPackPackage, materialBgColor, packVersion, 44.dp, true, iconShape = screenSettings.iconShape)
            }
        }


}
