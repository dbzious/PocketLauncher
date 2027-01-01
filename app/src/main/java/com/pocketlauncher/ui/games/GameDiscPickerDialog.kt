package com.pocketlauncher.ui.games

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameDisc
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.launch

@Composable
internal fun GameDiscPickerDialog(
    game: GameEntry,
    lastPlayedDiscUri: String?,
    defaultDiscFileName: String? = null,
    onSelectDisc: (GameDisc, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val discs = game.discs
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    var rememberAsDefault by remember(game.id, defaultDiscFileName) {
        mutableStateOf(!defaultDiscFileName.isNullOrBlank())
    }
    // focusIdx: -1 = rememberAsDefault toggle, 0..discs.lastIndex = disc row
    var focusedIdx by remember(game.id, lastPlayedDiscUri, defaultDiscFileName) {
        val defIdx = defaultDiscFileName?.let { name ->
            discs.indexOfFirst { it.fileName.equals(name, ignoreCase = true) }
        } ?: -1
        val lastIdx = if (defIdx >= 0) defIdx else discs.indexOfFirst { it.romUri == lastPlayedDiscUri }.coerceAtLeast(0)
        mutableIntStateOf(lastIdx)
    }

    fun moveFocus(delta: Int) {
        if (discs.isEmpty()) return
        val next = (focusedIdx + delta).coerceIn(-1, discs.lastIndex)
        if (next != focusedIdx) {
            focusedIdx = next
            if (next >= 0) {
                scope.launch { listState.animateScrollToItem((next - 1).coerceAtLeast(0)) }
            }
        }
    }

    fun activateFocused() {
        if (focusedIdx == -1) {
            rememberAsDefault = !rememberAsDefault
        } else {
            discs.getOrNull(focusedIdx)?.let { onSelectDisc(it, rememberAsDefault) }
        }
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.game_hub_play),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> { moveFocus(-1); true }
            GamepadAction.DPAD_DOWN -> { moveFocus(1); true }
            GamepadAction.ACTIVATE_PRIMARY -> {
                activateFocused()
                true
            }
            GamepadAction.ACTIVATE_OPPOSITE -> {
                rememberAsDefault = !rememberAsDefault
                true
            }
            GamepadAction.BACK -> { onDismiss(); true }
            else -> true
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        if (focusedIdx > 0) listState.scrollToItem((focusedIdx - 1).coerceAtLeast(0))
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 400.dp,
        modifier = Modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == KeyEvent.ACTION_DOWN) moveFocus(-1)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == KeyEvent.ACTION_DOWN) moveFocus(1)
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        if (native.action == KeyEvent.ACTION_UP) activateFocused()
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_B,
                    KeyEvent.KEYCODE_BACK -> {
                        if (native.action == KeyEvent.ACTION_UP) onDismiss()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Album,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.cleanTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.pocket_hub_disc_picker_subtitle, discs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val toggleFocused = focusedIdx == -1
                val toggleShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = toggleShape,
                    color = if (toggleFocused) colors.secondaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (toggleFocused) 2.dp else 1.dp,
                        color = if (toggleFocused) colors.primary else colors.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(toggleShape)
                        .clickable {
                            focusedIdx = -1
                            rememberAsDefault = !rememberAsDefault
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pocket_hub_disc_remember_default),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (toggleFocused) colors.onSecondaryContainer else colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.Switch(
                            checked = rememberAsDefault,
                            onCheckedChange = {
                                focusedIdx = -1
                                rememberAsDefault = it
                            }
                        )
                    }
                }
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(discs, key = { idx, d -> "${d.romUri}#$idx" }) { idx, disc ->
                    val isFocused = idx == focusedIdx
                    val isDefault = !defaultDiscFileName.isNullOrBlank() && disc.fileName.equals(defaultDiscFileName, ignoreCase = true)
                    val isLast = lastPlayedDiscUri != null && disc.romUri == lastPlayedDiscUri
                    val shape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = shape,
                        color = when {
                            isFocused -> colors.secondaryContainer
                            isDefault || isLast -> colors.primaryContainer.copy(alpha = 0.45f)
                            else -> colors.surfaceContainerHigh.copy(alpha = 0.7f)
                        },
                        border = when {
                            isFocused -> BorderStroke(2.dp, colors.primary)
                            isDefault || isLast -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
                            else -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.35f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable { onSelectDisc(disc, rememberAsDefault) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isFocused || isLast) colors.primary.copy(alpha = 0.18f) else colors.surfaceContainerHighest,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = (idx + 1).toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFocused || isLast) colors.primary else colors.onSurfaceVariant
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = disc.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isDefault) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primary
                                        ) {
                                            Text(
                                                text = stringResource(R.string.pocket_hub_disc_default_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    } else if (isLast) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primaryContainer
                                        ) {
                                            Text(
                                                text = stringResource(R.string.pocket_hub_disc_last_played),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = disc.fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isFocused) colors.onSecondaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isFocused) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            }
        },
        footer = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = CircleShape
            ) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}
