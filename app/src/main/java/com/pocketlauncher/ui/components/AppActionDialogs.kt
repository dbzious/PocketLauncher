package com.pocketlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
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
    onDismiss: () -> Unit
) {
    val options = listOf(
        null to stringResource(R.string.preferred_screen_auto),
        "primary" to stringResource(R.string.settings_top_screen),
        "secondary" to stringResource(R.string.settings_bottom_screen)
    )

    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 360.dp,
        maxHeight = 360.dp,
        title = {
            Column {
                Text(
                    text = stringResource(R.string.preferred_screen_dialog_title),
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { (key, label) ->
                    val selected = currentScreenKey == key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable {
                                onSelectScreen(key)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
fun CreateAppPairDialog(
    apps: List<AppInfo>,
    iconPackPackage: String?,
    materialBgColor: Int,
    packVersion: Int,
    onConfirm: (topApp: AppInfo, bottomApp: AppInfo, label: String) -> Unit,
    onDismiss: () -> Unit
) {
    var topApp by remember { mutableStateOf<AppInfo?>(null) }
    var bottomApp by remember { mutableStateOf<AppInfo?>(null) }
    var pickingSlot by remember { mutableIntStateOf(0) } // 0=top, 1=bottom, -1=none
    var pairName by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        com.pocketlauncher.data.AppRepository.loadAppsIfNeeded(context, forceRefresh = true)
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 440.dp,
        maxHeight = 560.dp,
        title = {
            Text(
                text = stringResource(R.string.app_pair_create_title),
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
                        iconPackPackage = iconPackPackage,
                        materialBgColor = materialBgColor,
                        packVersion = packVersion,
                        onClick = { pickingSlot = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    AppPairSlotChip(
                        title = stringResource(R.string.settings_bottom_screen),
                        app = bottomApp,
                        selected = pickingSlot == 1,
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
                                        topApp = app
                                        if (bottomApp == null) pickingSlot = 1
                                    } else {
                                        bottomApp = app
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
                Text(stringResource(R.string.action_add))
            }
        }
    )
}

@Composable
private fun AppPairSlotChip(
    title: String,
    app: AppInfo?,
    selected: Boolean,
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
                    text = app?.label ?: stringResource(R.string.app_pair_pick_app),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
