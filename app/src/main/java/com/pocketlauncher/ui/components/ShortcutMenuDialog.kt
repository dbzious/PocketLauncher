package com.pocketlauncher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import com.pocketlauncher.ui.components.fadingVerticalScroll
import com.pocketlauncher.ui.components.verticalFade
import androidx.compose.foundation.focusable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import com.pocketlauncher.data.NativeAppShortcut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.pocketlauncher.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
private fun Modifier.popupEnterAnimation(): Modifier = composed {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.94f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "popupScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun ShortcutPopupMenu(
    appLabel: String,
    isSecondaryScreen: Boolean,
    hasSecondaryDisplay: Boolean,
    gamepadFocus: Boolean = true,
    lockLayout: Boolean = false,
    showRemoveShortcut: Boolean = true,
    preferredScreen: String? = null,
    nativeShortcuts: List<NativeAppShortcut> = emptyList(),
    onLaunchShortcut: (NativeAppShortcut) -> Unit = {},
    onEditShortcut: (() -> Unit)? = null,
    onChangeCategory: (() -> Unit)? = null,
    onChangePreferredScreen: (() -> Unit)? = null,
    onOpenAppInfo: () -> Unit,
    onOpenOppositeScreen: () -> Unit,
    onRemoveShortcut: () -> Unit,
    onUninstallApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider()
    val maxPopupHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 24)
        .coerceAtLeast(180).dp

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = gamepadFocus)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation()
                .width(248.dp)
                .heightIn(max = maxPopupHeight)
                .then(if (gamepadFocus) Modifier.popupInitialDirectionalFocus() else Modifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .popupStickVerticalScroll()
            ) {
                // Header: App Name + Info (i) icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onOpenAppInfo()
                            onDismiss()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.cd_app_info),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                if (nativeShortcuts.isNotEmpty()) {
                    nativeShortcuts.forEach { sc ->
                        NativeShortcutRow(
                            shortcut = sc,
                            onClick = {
                                onLaunchShortcut(sc)
                                onDismiss()
                            }
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }

                if (hasSecondaryDisplay) {
                    MenuActionRow(
                        icon = if (isSecondaryScreen) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        label = stringResource(if (isSecondaryScreen) R.string.menu_open_top_screen else R.string.menu_open_bottom_screen),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onOpenOppositeScreen()
                            onDismiss()
                        }
                    )
                    if (onChangePreferredScreen != null) {
                        val prefSuffix = when (preferredScreen) {
                            "primary" -> stringResource(R.string.settings_top_screen)
                            "secondary" -> stringResource(R.string.settings_bottom_screen)
                            else -> stringResource(R.string.preferred_screen_auto)
                        }
                        MenuActionRow(
                            icon = Icons.Rounded.SwapVert,
                            label = stringResource(R.string.menu_preferred_screen_format, prefSuffix),
                            tint = MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                onChangePreferredScreen()
                                onDismiss()
                            }
                        )
                    }
                }

                if (onEditShortcut != null && !lockLayout) {
                    MenuActionRow(
                        icon = Icons.Rounded.Edit,
                        label = stringResource(R.string.menu_edit_shortcut),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onEditShortcut()
                            onDismiss()
                        }
                    )
                }

                if (onChangeCategory != null) {
                    MenuActionRow(
                        icon = Icons.Rounded.Category,
                        label = stringResource(R.string.menu_change_category),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onChangeCategory()
                            onDismiss()
                        }
                    )
                }

                if (!lockLayout && showRemoveShortcut) {
                    MenuActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.menu_remove_icon),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onRemoveShortcut()
                            onDismiss()
                        }
                    )
                }

                MenuActionRow(
                    icon = Icons.Rounded.DeleteForever,
                    label = stringResource(R.string.menu_uninstall),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        onUninstallApp()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tint
        )
    }
}

@Composable
private fun NativeShortcutRow(
    shortcut: NativeAppShortcut,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (shortcut.icon != null) {
            Image(
                bitmap = shortcut.icon,
                contentDescription = shortcut.label,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Shortcut,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = shortcut.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DrawerAppPopupMenu(
    anchorRect: IntRect,
    appLabel: String,
    isSystemApp: Boolean,
    isSecondaryScreen: Boolean,
    hasSecondaryDisplay: Boolean,
    lockLayout: Boolean = false,
    isFavorite: Boolean = false,
    preferredScreen: String? = null,
    nativeShortcuts: List<NativeAppShortcut> = emptyList(),
    onLaunchShortcut: (NativeAppShortcut) -> Unit = {},
    onToggleFavorite: (() -> Unit)? = null,
    onChangeCategory: (() -> Unit)? = null,
    onChangePreferredScreen: (() -> Unit)? = null,
    onOpenAppInfo: () -> Unit,
    onCreateShortcut: () -> Unit,
    onOpenOppositeScreen: () -> Unit,
    onUninstallApp: () -> Unit,
    onHideApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider(anchorRect)

    val maxPopupHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 32)
        .coerceAtLeast(180).dp

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation()
                .width(248.dp)
                .heightIn(max = maxPopupHeight)
                .popupInitialDirectionalFocus()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .popupStickVerticalScroll()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onOpenAppInfo()
                            onDismiss()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.cd_app_info),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                if (nativeShortcuts.isNotEmpty()) {
                    nativeShortcuts.forEach { sc ->
                        NativeShortcutRow(
                            shortcut = sc,
                            onClick = {
                                onLaunchShortcut(sc)
                                onDismiss()
                            }
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }

                if (!lockLayout) {
                    MenuActionRow(
                        icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                        label = stringResource(R.string.menu_add_to_home),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onCreateShortcut()
                            onDismiss()
                        }
                    )
                }

                if (onToggleFavorite != null) {
                    MenuActionRow(
                        icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        label = stringResource(
                            if (isFavorite) R.string.menu_remove_favorite else R.string.menu_add_favorite
                        ),
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onToggleFavorite()
                            onDismiss()
                        }
                    )
                }

                if (onChangeCategory != null) {
                    MenuActionRow(
                        icon = Icons.Rounded.Category,
                        label = stringResource(R.string.menu_change_category),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onChangeCategory()
                            onDismiss()
                        }
                    )
                }

                if (hasSecondaryDisplay) {
                    MenuActionRow(
                        icon = if (isSecondaryScreen) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        label = stringResource(if (isSecondaryScreen) R.string.menu_open_top_screen else R.string.menu_open_bottom_screen),
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onOpenOppositeScreen()
                            onDismiss()
                        }
                    )
                    if (onChangePreferredScreen != null) {
                        val prefSuffix = when (preferredScreen) {
                            "primary" -> stringResource(R.string.settings_top_screen)
                            "secondary" -> stringResource(R.string.settings_bottom_screen)
                            else -> stringResource(R.string.preferred_screen_auto)
                        }
                        MenuActionRow(
                            icon = Icons.Rounded.SwapVert,
                            label = stringResource(R.string.menu_preferred_screen_format, prefSuffix),
                            tint = MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                onChangePreferredScreen()
                                onDismiss()
                            }
                        )
                    }
                }

                if (isSystemApp) {
                    MenuActionRow(
                        icon = Icons.Rounded.VisibilityOff,
                        label = stringResource(R.string.menu_hide_app),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onHideApp()
                            onDismiss()
                        }
                    )
                } else {
                    MenuActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        label = stringResource(R.string.menu_uninstall),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onUninstallApp()
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FolderPopupMenu(
    folderTitle: String,
    lockLayout: Boolean = false,
    gamepadFocus: Boolean = false,
    onConvertToRegular: (() -> Unit)? = null,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider()
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = gamepadFocus)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation().width(232.dp).then(if (gamepadFocus) Modifier.popupInitialDirectionalFocus() else Modifier)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = folderTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                if (!lockLayout) {
                    if (onConvertToRegular != null) {
                        MenuActionRow(
                            icon = Icons.Rounded.Folder,
                            label = stringResource(R.string.smart_folder_convert),
                            tint = MaterialTheme.colorScheme.onSurface,
                            onClick = { onConvertToRegular(); onDismiss() }
                        )
                    }
                    MenuActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.menu_delete_folder),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onDeleteFolder()
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WidgetPopupMenu(
    widgetTitle: String,
    lockLayout: Boolean = false,
    gamepadFocus: Boolean = false,
    onOpenAppInfo: () -> Unit,
    onDeleteWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider()
    val maxPopupHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 24)
        .coerceAtLeast(180).dp
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = gamepadFocus)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation()
                .width(240.dp)
                .heightIn(max = maxPopupHeight)
                .then(if (gamepadFocus) Modifier.popupInitialDirectionalFocus() else Modifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .popupStickVerticalScroll()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = widgetTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onOpenAppInfo()
                            onDismiss()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.cd_app_info),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                if (!lockLayout) {
                    MenuActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.menu_remove_widget),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onDeleteWidget()
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

data class HubTilePopupAction(
    val icon: ImageVector,
    val label: String,
    val destructive: Boolean = false,
    val accent: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun HubTilePopupMenu(
    title: String,
    actions: List<HubTilePopupAction>,
    gamepadFocus: Boolean = false,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider()
    val maxPopupHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 24)
        .coerceAtLeast(180).dp
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = gamepadFocus)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation()
                .width(240.dp)
                .heightIn(max = maxPopupHeight)
                .then(if (gamepadFocus) Modifier.popupInitialDirectionalFocus() else Modifier)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .popupStickVerticalScroll()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                actions.forEachIndexed { idx, action ->
                    if (action.destructive && idx > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                    MenuActionRow(
                        icon = action.icon,
                        label = action.label,
                        tint = when {
                            action.destructive -> MaterialTheme.colorScheme.error
                            action.accent -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        onClick = {
                            onDismiss()
                            action.onClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppPairPopupMenu(
    pairLabel: String,
    lockLayout: Boolean = false,
    onEditPair: (() -> Unit)? = null,
    onRemovePair: () -> Unit,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider()
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation().width(232.dp).popupInitialDirectionalFocus()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pairLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!lockLayout) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    if (onEditPair != null) MenuActionRow(
                        icon = Icons.Rounded.Edit, label = stringResource(R.string.app_pair_edit_title),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { onDismiss(); onEditPair() }
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.menu_remove_icon),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onRemovePair()
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyCellPopupMenu(
    screenTitle: String,
    canDeletePage: Boolean,
    showSecondaryPreviewOption: Boolean,
    isPreviewMode: Boolean,
    lockLayout: Boolean = false,
    showAppPairOption: Boolean = false,
    onAddWidget: () -> Unit,
    onAddAppPair: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onEditUi: () -> Unit,
    onDeletePage: () -> Unit,
    onTogglePreview: () -> Unit,
    onDismiss: () -> Unit
) {
    val positionProvider = rememberAnchoredPositionProvider()
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .popupEnterAnimation().width(248.dp).popupInitialDirectionalFocus()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                if (!lockLayout) {
                    MenuActionRow(
                        icon = Icons.Rounded.Widgets,
                        label = stringResource(R.string.menu_add_widget),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onAddWidget()
                            onDismiss()
                        }
                    )
                    if (showAppPairOption) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddAppPair()
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.size(19.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 14.dp, height = 8.dp)
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 11.dp, height = 8.dp)
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.menu_add_app_pair),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                MenuActionRow(
                    icon = Icons.Rounded.Settings,
                    label = stringResource(R.string.menu_app_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        onOpenSettings()
                        onDismiss()
                    }
                )
                if (!lockLayout) {
                    MenuActionRow(
                        icon = Icons.Rounded.OpenWith,
                        label = stringResource(R.string.menu_edit_ui),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onEditUi()
                            onDismiss()
                        }
                    )
                }
                if (showSecondaryPreviewOption) {
                    MenuActionRow(
                        icon = Icons.Rounded.TabletAndroid,
                        label = stringResource(if (isPreviewMode) R.string.menu_back_to_screen_1 else R.string.menu_simulate_screen_2),
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onTogglePreview()
                            onDismiss()
                        }
                    )
                }
                if (canDeletePage && !lockLayout) {
                    MenuActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        label = stringResource(R.string.menu_delete_screen),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onDeletePage()
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

private fun Modifier.popupStickVerticalScroll(): Modifier = composed {
    val state = rememberScrollState()
    val view = LocalView.current
    var stickY by remember { mutableFloatStateOf(0f) }
    DisposableEffect(view) {
        val listener = android.view.View.OnGenericMotionListener { _, event ->
            if (event.action != android.view.MotionEvent.ACTION_MOVE ||
                event.source and android.view.InputDevice.SOURCE_JOYSTICK != android.view.InputDevice.SOURCE_JOYSTICK) {
                false
            } else {
                val ry = event.getAxisValue(android.view.MotionEvent.AXIS_RY)
                val rz = event.getAxisValue(android.view.MotionEvent.AXIS_RZ)
                val axis = if (kotlin.math.abs(ry) >= kotlin.math.abs(rz)) ry else rz
                stickY = if (kotlin.math.abs(axis) > 0.22f) axis.coerceIn(-1f, 1f) else 0f
                stickY != 0f
            }
        }
        view.setOnGenericMotionListener(listener)
        onDispose { view.setOnGenericMotionListener(null) }
    }
    LaunchedEffect(stickY) {
        while (stickY != 0f) {
            state.scrollBy(stickY * 14f)
            delay(16)
        }
    }
    verticalFade(state).verticalScroll(state)
}

private fun Modifier.popupInitialDirectionalFocus(): Modifier = composed {
    val requester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var rootFocused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { requester.requestFocus() }
    focusRequester(requester)
        .onFocusChanged { rootFocused = it.isFocused }
        .onPreviewKeyEvent { event ->
            if (rootFocused && event.type == KeyEventType.KeyDown &&
                (event.key == Key.DirectionUp || event.key == Key.DirectionDown)) {
                focusManager.moveFocus(if (event.key == Key.DirectionUp) FocusDirection.Previous else FocusDirection.Next)
            } else false
        }
        .focusable()
}

@Composable
private fun rememberAnchoredPositionProvider(explicitAnchor: IntRect? = null): PopupPositionProvider {
    val edgeMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { 4.dp.roundToPx() }
    return remember(edgeMarginPx, gapPx, explicitAnchor) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                return anchoredPopupPosition(explicitAnchor ?: anchorBounds, windowSize, popupContentSize, edgeMarginPx, gapPx)
            }
        }
    }
}


internal fun anchoredPopupPosition(anchor: IntRect, windowSize: IntSize, popupContentSize: IntSize, edgeMarginPx: Int, gapPx: Int): IntOffset {
    val minX = edgeMarginPx
    val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(minX)
    val minY = edgeMarginPx
    val maxY = (windowSize.height - popupContentSize.height - edgeMarginPx).coerceAtLeast(minY)

    val spaceBelow = windowSize.height - anchor.bottom - edgeMarginPx - gapPx
    val spaceAbove = anchor.top - edgeMarginPx - gapPx
    val fitsVertically = spaceBelow >= popupContentSize.height || spaceAbove >= popupContentSize.height
    if (fitsVertically) {
        val y = if (spaceBelow >= popupContentSize.height) anchor.bottom + gapPx else anchor.top - popupContentSize.height - gapPx
        val x = if (anchor.left + popupContentSize.width + edgeMarginPx <= windowSize.width) {
            anchor.left
        } else {
            anchor.right - popupContentSize.width
        }
        return IntOffset(x.coerceIn(minX, maxX), y.coerceIn(minY, maxY))
    }

    // Keep the anchored item visible when there is no vertical slot for the menu.
    val gap = gapPx
    val rightSpace = windowSize.width - anchor.right - gap
    val leftSpace = anchor.left - gap
    val placeRight = rightSpace >= popupContentSize.width || rightSpace >= leftSpace
    val x = if (placeRight) anchor.right + gap else anchor.left - popupContentSize.width - gap
    val y = (anchor.top + (anchor.height - popupContentSize.height) / 2)
        .coerceIn(minY, maxY)
    return IntOffset(x.coerceIn(minX, maxX), y)
}
