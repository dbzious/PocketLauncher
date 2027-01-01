package com.pocketlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.pocketlauncher.ui.components.FadingLazyColumn as LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.IconButton
import com.pocketlauncher.data.HomeItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.AppCategory
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.IconPackManager

@Composable
fun ChangeCategoryDialog(
    appLabel: String,
    currentCategory: AppCategory,
    hasCustomCategory: Boolean,
    onSelectCategory: (AppCategory?) -> Unit,
    onDismiss: () -> Unit
) {
    val editableCategories = remember {
        AppCategory.entries.filter { it != AppCategory.ALL && it != AppCategory.FAVORITES }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 380.dp,
        maxHeight = 480.dp,
        title = {
            Column {
                Text(
                    text = stringResource(R.string.menu_change_category),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = appLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        content = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item {
                    CategoryPickRow(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.category_automatic),
                        selected = !hasCustomCategory,
                        onClick = {
                            onSelectCategory(null)
                            onDismiss()
                        }
                    )
                }
                items(editableCategories, key = { it.name }) { cat ->
                    CategoryPickRow(
                        icon = cat.icon,
                        label = stringResource(cat.labelRes),
                        selected = hasCustomCategory && currentCategory == cat,
                        onClick = {
                            onSelectCategory(cat)
                            onDismiss()
                        }
                    )
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun CategoryPickRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else androidx.compose.ui.graphics.Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun PreferredScreenDialog(
    appLabel: String,
    currentScreenKey: String?,
    onSelectScreen: (String?) -> Unit,
    onDismiss: () -> Unit,
    inlineOverlay: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val options = listOf(
        Triple(null, stringResource(R.string.preferred_screen_auto), stringResource(R.string.preferred_screen_auto_sub)),
        Triple("primary", stringResource(R.string.settings_top_screen), stringResource(R.string.preferred_screen_top_sub)),
        Triple("secondary", stringResource(R.string.settings_bottom_screen), stringResource(R.string.preferred_screen_bottom_sub))
    )
    var focusedIdx by remember(currentScreenKey) {
        mutableIntStateOf(options.indexOfFirst { it.first == currentScreenKey }.coerceAtLeast(0))
    }
    val focusReq = remember { androidx.compose.ui.focus.FocusRequester() }

    fun confirmFocused() {
        val (key, _, _) = options.getOrNull(focusedIdx) ?: return
        onSelectScreen(key)
        onDismiss()
    }

    if (inlineOverlay) {
        com.pocketlauncher.ui.games.RegisterHubModalGamepad(
            hints = remember {
                listOf(
                    com.pocketlauncher.input.GamepadHint(com.pocketlauncher.input.GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                    com.pocketlauncher.input.GamepadHint(com.pocketlauncher.input.GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                    com.pocketlauncher.input.GamepadHint(com.pocketlauncher.input.GamepadAction.BACK, R.string.gamepad_hint_close)
                )
            }
        ) { action ->
            when (action) {
                com.pocketlauncher.input.GamepadAction.DPAD_UP -> {
                    if (focusedIdx > 0) focusedIdx--
                    true
                }
                com.pocketlauncher.input.GamepadAction.DPAD_DOWN -> {
                    if (focusedIdx < options.lastIndex) focusedIdx++
                    true
                }
                com.pocketlauncher.input.GamepadAction.ACTIVATE_PRIMARY -> {
                    confirmFocused()
                    true
                }
                com.pocketlauncher.input.GamepadAction.BACK -> {
                    onDismiss()
                    true
                }
                else -> true
            }
        }
    } else {
        LaunchedEffect(Unit) { runCatching { focusReq.requestFocus() } }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = inlineOverlay,
        maxWidth = 380.dp,
        dimBehind = inlineOverlay,
        maxHeight = 400.dp,
        modifier = if (inlineOverlay) {
            Modifier
        } else {
            Modifier
                .focusRequester(focusReq)
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    val isDown = native.action == android.view.KeyEvent.ACTION_DOWN
                    val isUp = native.action == android.view.KeyEvent.ACTION_UP
                    when (native.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                            if (isDown && focusedIdx > 0) focusedIdx--
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (isDown && focusedIdx < options.lastIndex) focusedIdx++
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_A,
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER -> {
                            if (isUp) confirmFocused()
                            true
                        }
                        android.view.KeyEvent.KEYCODE_BUTTON_B,
                        android.view.KeyEvent.KEYCODE_BACK -> {
                            if (isUp) onDismiss()
                            true
                        }
                        else -> false
                    }
                }
                .focusable()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        DualScreenOptionGlyph(
                            mode = currentScreenKey,
                            activeColor = colors.onPrimaryContainer,
                            inactiveColor = colors.onPrimaryContainer.copy(alpha = 0.28f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.preferred_screen_dialog_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEachIndexed { idx, (key, label, subtitle) ->
                    val selected = currentScreenKey == key
                    val focused = idx == focusedIdx
                    val shape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = shape,
                        color = when {
                            focused -> colors.secondaryContainer
                            selected -> colors.primaryContainer.copy(alpha = 0.42f)
                            else -> colors.surfaceContainerHigh.copy(alpha = 0.65f)
                        },
                        border = when {
                            focused -> androidx.compose.foundation.BorderStroke(2.dp, colors.primary)
                            selected -> androidx.compose.foundation.BorderStroke(1.25.dp, colors.primary.copy(alpha = 0.5f))
                            else -> androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable {
                                focusedIdx = idx
                                onSelectScreen(key)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    focused || selected -> colors.primary.copy(alpha = 0.16f)
                                    else -> colors.surfaceContainerHighest.copy(alpha = 0.85f)
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    DualScreenOptionGlyph(
                                        mode = key,
                                        activeColor = if (focused || selected) colors.primary else colors.onSurfaceVariant,
                                        inactiveColor = (if (focused || selected) colors.primary else colors.onSurfaceVariant).copy(alpha = 0.24f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected || focused) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Medium,
                                    color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Surface(
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = colors.primary,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        footer = {
            androidx.compose.material3.FilledTonalButton(
                onClick = onDismiss,
                shape = androidx.compose.foundation.shape.CircleShape
            ) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun DualScreenOptionGlyph(
    mode: String?,
    activeColor: androidx.compose.ui.graphics.Color,
    inactiveColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val gap = size.height * 0.14f
        val screenH = (size.height - gap) / 2f
        val topW = size.width
        val bottomW = size.width * 0.78f
        val bottomLeft = (size.width - bottomW) / 2f
        val corner = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.18f)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = size.minDimension * 0.09f)

        val topActive = mode == "primary" || mode == null
        val bottomActive = mode == "secondary" || mode == null

        if (mode == null) {
            // Auto: both screens cleanly outlined with soft fill
            drawRoundRect(
                color = activeColor.copy(alpha = 0.22f),
                topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(topW, screenH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = activeColor,
                topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(topW, screenH),
                cornerRadius = corner,
                style = stroke
            )
            drawRoundRect(
                color = activeColor.copy(alpha = 0.22f),
                topLeft = androidx.compose.ui.geometry.Offset(bottomLeft, screenH + gap),
                size = androidx.compose.ui.geometry.Size(bottomW, screenH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = activeColor,
                topLeft = androidx.compose.ui.geometry.Offset(bottomLeft, screenH + gap),
                size = androidx.compose.ui.geometry.Size(bottomW, screenH),
                cornerRadius = corner,
                style = stroke
            )
        } else {
            drawRoundRect(
                color = if (topActive) activeColor else inactiveColor,
                topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(topW, screenH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = if (bottomActive) activeColor else inactiveColor,
                topLeft = androidx.compose.ui.geometry.Offset(bottomLeft, screenH + gap),
                size = androidx.compose.ui.geometry.Size(bottomW, screenH),
                cornerRadius = corner
            )
        }
    }
}

@Composable
fun CreateAppPairDialog(
    apps: List<AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    initialPair: HomeItem.AppPair? = null,
    onConfirm: (topApp: AppInfo, bottomApp: AppInfo, label: String) -> Unit,
    onDismiss: () -> Unit
) {
    var topKey by remember(initialPair?.id) { mutableStateOf(initialPair?.topComponentKey) }
    var bottomKey by remember(initialPair?.id) { mutableStateOf(initialPair?.bottomComponentKey) }
    val topApp = apps.firstOrNull { it.componentKey == topKey }
    val bottomApp = apps.firstOrNull { it.componentKey == bottomKey }
    var pickingSlot by remember(initialPair?.id) { mutableIntStateOf(if (topKey != null && topApp != null) 1 else 0) }
    var pairName by remember(initialPair?.id) { mutableStateOf(initialPair?.label.orEmpty()) }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        com.pocketlauncher.data.AppRepository.loadAppsIfNeeded(context, forceRefresh = true)
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        dimBehind = initialPair == null,
        maxWidth = 440.dp,
        maxHeight = 560.dp,
        title = {
            Text(
                text = stringResource(if (initialPair == null) R.string.app_pair_create_title else R.string.app_pair_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = pairName,
                    onValueChange = { pairName = it },
                    label = { Text(stringResource(R.string.edit_shortcut_name_label)) },
                    placeholder = {
                        Text(
                            if (topApp != null && bottomApp != null) "${topApp!!.label} + ${bottomApp!!.label}"
                            else stringResource(R.string.app_pair_name_hint)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppPairSlotChip(
                        title = stringResource(R.string.settings_top_screen),
                        app = topApp,
                        selected = pickingSlot == 0,
                        missing = topKey != null && topApp == null,
                        iconPackPackage = iconPackPackage,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        onClick = { pickingSlot = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { val previous = topKey; topKey = bottomKey; bottomKey = previous; pickingSlot = 1 - pickingSlot }) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = stringResource(R.string.app_pair_swap))
                    }
                    AppPairSlotChip(
                        title = stringResource(R.string.settings_bottom_screen),
                        app = bottomApp,
                        selected = pickingSlot == 1,
                        missing = bottomKey != null && bottomApp == null,
                        iconPackPackage = iconPackPackage,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        onClick = { pickingSlot = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(apps, key = { it.componentKey }) { app ->
                        val bmp = remember(app.componentKey, iconPackPackage, packVersion, materialBgColor) {
                            IconPackManager.resolveIcon(app, iconPackPackage, materialBgColor)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (pickingSlot == 0) {
                                        topKey = app.componentKey
                                        if (bottomApp == null) pickingSlot = 1
                                    } else {
                                        bottomKey = app.componentKey
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.width(10.dp))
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
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
            CompactDialogButton(
                enabled = topApp != null && bottomApp != null,
                onClick = {
                    val t = topApp ?: return@CompactDialogButton
                    val b = bottomApp ?: return@CompactDialogButton
                    onConfirm(t, b, pairName.trim())
                    onDismiss()
                }
            ) {
                Text(stringResource(if (initialPair == null) R.string.action_add else R.string.action_save))
            }
        }
    )
}

@Composable
private fun AppPairSlotChip(
    title: String,
    app: AppInfo?,
    selected: Boolean,
    missing: Boolean = false,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val bmp = remember(app?.componentKey, iconPackPackage, packVersion, materialBgColor) {
                app?.let { IconPackManager.resolveIcon(it, iconPackPackage, materialBgColor) }
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = app?.label,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = app?.label ?: stringResource(if (missing) R.string.app_pair_missing_app else R.string.app_pair_pick_app),
                    color = if (missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
