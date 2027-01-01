package com.pocketlauncher.ui.components

import com.pocketlauncher.ui.components.verticalFade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pocketlauncher.R
import com.pocketlauncher.data.AppShortcutsManager
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.data.IconPackManager
import com.pocketlauncher.data.IconSuggestion
import com.pocketlauncher.data.StockIconEntry
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EditShortcutDialog(
    shortcut: HomeItem.Shortcut,
    onSave: (customLabel: String?, customIconPack: String?, customIconDrawable: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val packs by IconPackManager.installedPacks.collectAsState()
    val stockPackLabel = stringResource(R.string.edit_shortcut_stock_icons)

    var labelText by remember(shortcut.id) { mutableStateOf(shortcut.displayLabel) }
    var selectedPack by remember(shortcut.id) { mutableStateOf(shortcut.customIconPack) }
    var selectedDrawable by remember(shortcut.id) { mutableStateOf(shortcut.customIconDrawable) }
    var iconQuery by remember { mutableStateOf("") }
    var packDrawables by remember { mutableStateOf<List<String>>(emptyList()) }
    var stockEntries by remember { mutableStateOf<List<StockIconEntry>>(emptyList()) }
    var suggestions by remember(shortcut.id) { mutableStateOf<List<IconSuggestion>>(emptyList()) }
    var packDropdownExpanded by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val dismissOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 88.dp.toPx() }

    val packIcons = remember(packs) {
        val pm = context.packageManager
        packs.associate { pack ->
            val bmp = runCatching {
                AppShortcutsManager.drawableToImageBitmap(pm.getApplicationIcon(pack.packageName))
            }.getOrNull()
            pack.packageName to bmp
        }
    }

    LaunchedEffect(Unit) {
        if (packs.isEmpty()) {
            IconPackManager.discoverIconPacks(context)
        }
    }

    val isExpanded = selectedPack != null
    LaunchedEffect(isExpanded) {
        if (isExpanded) gridState.scrollToItem(0)
    }
    val isStockSelected = selectedPack == IconPackManager.STOCK_PACK_SENTINEL
    val selectedPackObj = packs.firstOrNull { it.packageName == selectedPack }

    // Load suggestions only once user opts to change the icon
    LaunchedEffect(shortcut.id, packs, isExpanded) {
        if (isExpanded && suggestions.isEmpty()) {
            suggestions = IconPackManager.findSuggestionsAcrossPacks(
                context = context,
                appLabel = shortcut.label,
                packageName = shortcut.packageName,
                stockPackLabel = stockPackLabel,
                maxPerPack = 2
            )
        }
    }

    LaunchedEffect(selectedPack) {
        val pkg = selectedPack
        when {
            pkg.isNullOrBlank() -> {
                packDrawables = emptyList()
            }
            pkg == IconPackManager.STOCK_PACK_SENTINEL -> {
                packDrawables = emptyList()
                if (stockEntries.isEmpty()) {
                    stockEntries = IconPackManager.listStockIcons(context)
                }
            }
            else -> {
                packDrawables = IconPackManager.listPackDrawables(context, pkg)
            }
        }
    }

    val filteredDrawables = remember(packDrawables, iconQuery) {
        val q = iconQuery.trim()
        val list = if (q.isEmpty()) {
            packDrawables
        } else {
            packDrawables.filter { it.contains(q, ignoreCase = true) }
        }
        list.take(400)
    }

    val filteredStockEntries = remember(stockEntries, iconQuery) {
        val q = iconQuery.trim()
        if (q.isEmpty()) {
            stockEntries
        } else {
            stockEntries.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    // Reduce expanded width by 10% on each side (80% total width)
    val dialogMaxWidth = if (isExpanded) {
        (configuration.screenWidthDp * 0.80f).coerceAtLeast(340f).dp
    } else {
        minOf(460f, configuration.screenWidthDp * 0.65f).coerceAtLeast(320f).dp
    }
    val dialogMaxHeight = if (isExpanded) {
        (configuration.screenHeightDp - 28).coerceAtLeast(340).dp
    } else {
        minOf(440, configuration.screenHeightDp - 32).coerceAtLeast(280).dp
    }

    // Nested scroll connection so pulling down from top of the icon grid dismisses the dialog
    val nestedScrollConnection = remember(gridState, dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && dismissOffsetY.value > 0f) {
                    val next = (dismissOffsetY.value + available.y).coerceAtLeast(0f)
                    val consumed = next - dismissOffsetY.value
                    scope.launch { dismissOffsetY.snapTo(next) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 &&
                    gridState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && available.y > 0f && atTop) {
                    val next = (dismissOffsetY.value + available.y * 0.85f).coerceAtLeast(0f)
                    scope.launch { dismissOffsetY.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dismissOffsetY.value > 0f) {
                    if (dismissOffsetY.value >= dismissThresholdPx || available.y > 900f) {
                        onDismiss()
                    } else {
                        dismissOffsetY.animateTo(
                            0f,
                            spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        NoDialogDim()
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset(0, dismissOffsetY.value.roundToInt()) }
                .widthIn(max = dialogMaxWidth)
                .fillMaxWidth(if (isExpanded) 0.80f else 0.60f)
                .heightIn(max = dialogMaxHeight)
                .nestedScroll(nestedScrollConnection)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Draggable header with pull-down pill (same gesture feel as App Drawer)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(dismissThresholdPx) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (dismissOffsetY.value >= dismissThresholdPx) {
                                            onDismiss()
                                        } else {
                                            dismissOffsetY.animateTo(
                                                0f,
                                                spring(stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dismissOffsetY.animateTo(
                                            0f,
                                            spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (dragAmount > 0f || dismissOffsetY.value > 0f) {
                                        change.consume()
                                        val next = (dismissOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        scope.launch { dismissOffsetY.snapTo(next) }
                                    }
                                }
                            )
                        }
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.edit_shortcut_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isExpanded) {
                        OutlinedTextField(
                            value = labelText,
                            onValueChange = { labelText = it },
                            label = { Text(stringResource(R.string.edit_shortcut_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isExpanded) {
                            OutlinedTextField(
                                value = labelText,
                                onValueChange = { labelText = it },
                                label = { Text(stringResource(R.string.edit_shortcut_name_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(0.85f)
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { packDropdownExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val selIcon = selectedPack?.let { packIcons[it] }
                                    when {
                                        isStockSelected -> {
                                            Icon(
                                                imageVector = Icons.Rounded.Apps,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        selIcon != null -> {
                                            Image(
                                                bitmap = selIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                imageVector = Icons.Rounded.Palette,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            isStockSelected -> stockPackLabel
                                            selectedPackObj != null -> selectedPackObj.label
                                            else -> stringResource(R.string.settings_icon_pack_default)
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = packDropdownExpanded,
                                onDismissRequest = { packDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    text = { Text(stringResource(R.string.settings_icon_pack_default)) },
                                    onClick = {
                                        selectedPack = null
                                        selectedDrawable = null
                                        iconQuery = ""
                                        packDropdownExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    },
                                    text = { Text(stockPackLabel) },
                                    onClick = {
                                        if (selectedPack != IconPackManager.STOCK_PACK_SENTINEL) {
                                            selectedPack = IconPackManager.STOCK_PACK_SENTINEL
                                            selectedDrawable = shortcut.packageName
                                            iconQuery = ""
                                        }
                                        packDropdownExpanded = false
                                    }
                                )
                                packs.forEach { pack ->
                                    val bmp = packIcons[pack.packageName]
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = pack.label,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Palette,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        },
                                        text = {
                                            Text(
                                                text = pack.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = {
                                            if (selectedPack != pack.packageName) {
                                                selectedPack = pack.packageName
                                                selectedDrawable = null
                                                iconQuery = ""
                                            }
                                            packDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (isExpanded) {
                            OutlinedTextField(
                                value = iconQuery,
                                onValueChange = { iconQuery = it },
                                placeholder = { Text(stringResource(R.string.edit_shortcut_search_icons)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (isExpanded) {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Adaptive(minSize = 62.dp),
                            contentPadding = PaddingValues(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .verticalFade(gridState)
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            // Suggestions sit below the controls and scroll vertically with the icon list
                            if (iconQuery.isBlank()) {
                                item(
                                    key = "__suggestions_section__",
                                    span = { GridItemSpan(maxLineSpan) }
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = suggestions.isNotEmpty(),
                                        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                                        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically()
                                    ) {
                                    Column(
                                        modifier = Modifier
                                            .animateItem()
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.edit_shortcut_suggestions),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(
                                                items = suggestions,
                                                key = { "${it.packPackage}/${it.drawableName}" }
                                            ) { suggestion ->
                                                val isSelected = selectedPack == suggestion.packPackage &&
                                                    selectedDrawable == suggestion.drawableName
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(66.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                                        )
                                                        .then(
                                                            if (isSelected) {
                                                                Modifier.border(
                                                                    2.dp,
                                                                    MaterialTheme.colorScheme.primary,
                                                                    RoundedCornerShape(12.dp)
                                                                )
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .clickable {
                                                            selectedPack = suggestion.packPackage
                                                            selectedDrawable = suggestion.drawableName
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                                ) {
                                                    Image(
                                                        bitmap = suggestion.icon,
                                                        contentDescription = suggestion.drawableName,
                                                        modifier = Modifier.size(38.dp)
                                                    )
                                                    Spacer(Modifier.height(3.dp))
                                                    Text(
                                                        text = suggestion.packLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    }
                                }
                            }

                            if (isStockSelected) {
                                items(filteredStockEntries, key = { it.packageName }) { entry ->
                                    val pkg = IconPackManager.STOCK_PACK_SENTINEL
                                    var bmp by remember(pkg, entry.packageName) {
                                        mutableStateOf(IconPackManager.getCachedCustomIcon(pkg, entry.packageName))
                                    }
                                    LaunchedEffect(pkg, entry.packageName) {
                                        if (bmp == null) {
                                            bmp = IconPackManager.loadCustomIcon(context, pkg, entry.packageName)
                                        }
                                    }
                                    val isSelected = selectedDrawable == entry.packageName
                                    IconGridCell(
                                        bitmap = bmp,
                                        contentDescription = entry.label,
                                        isSelected = isSelected,
                                        onClick = { selectedDrawable = entry.packageName }
                                    )
                                }
                            } else {
                                val pkg = selectedPack!!
                                items(filteredDrawables, key = { it }) { drawableName ->
                                    var bmp by remember(pkg, drawableName) {
                                        mutableStateOf(IconPackManager.getCachedCustomIcon(pkg, drawableName))
                                    }
                                    LaunchedEffect(pkg, drawableName) {
                                        if (bmp == null) {
                                            bmp = IconPackManager.loadCustomIcon(context, pkg, drawableName)
                                        }
                                    }
                                    val isSelected = selectedDrawable == drawableName
                                    IconGridCell(
                                        bitmap = bmp,
                                        contentDescription = drawableName,
                                        isSelected = isSelected,
                                        onClick = { selectedDrawable = drawableName }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    CompactDialogButton(
                        onClick = {
                            onSave(null, null, null)
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.action_reset))
                    }
                    Spacer(Modifier.weight(1f))
                    CompactDialogButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    CompactDialogButton(
                        onClick = {
                            val trimmed = labelText.trim()
                            val finalLabel = if (trimmed.isEmpty() || trimmed == shortcut.label) null else trimmed
                            val finalPack = if (selectedPack != null && selectedDrawable != null) selectedPack else null
                            val finalDrawable = if (finalPack != null) selectedDrawable else null
                            onSave(finalLabel, finalPack, finalDrawable)
                            onDismiss()
                        }
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun IconGridCell(
    bitmap: ImageBitmap?,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else Color.Transparent
            )
            .then(
                if (isSelected) {
                    Modifier.border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let { img ->
            Image(
                bitmap = img,
                contentDescription = contentDescription,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}
