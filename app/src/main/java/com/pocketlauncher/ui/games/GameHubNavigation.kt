package com.pocketlauncher.ui.games

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubViewMode
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import kotlinx.coroutines.launch

internal object GameHubNavigation {

    fun nextViewMode(current: GameHubViewMode): GameHubViewMode = when (current) {
        GameHubViewMode.CAROUSEL -> GameHubViewMode.GRID
        GameHubViewMode.GRID -> GameHubViewMode.LIST
        GameHubViewMode.LIST -> GameHubViewMode.CAROUSEL
    }

    fun moveGridIndex(current: Int, total: Int, columns: Int, deltaRow: Int, deltaCol: Int): Int {
        if (total <= 0) return 0
        val cols = columns.coerceAtLeast(1)
        val clamped = current.coerceIn(0, total - 1)
        val row = clamped / cols
        val col = clamped % cols
        val targetRow = (row + deltaRow).coerceAtLeast(0)
        val targetCol = (col + deltaCol).coerceIn(0, cols - 1)
        val candidate = if (deltaCol != 0) {
            (clamped + deltaCol).coerceIn(0, total - 1)
        } else {
            (targetRow * cols + targetCol).coerceIn(0, total - 1)
        }
        return candidate
    }

    fun nextTabIndex(current: Int, totalTabs: Int, delta: Int): Int {
        if (totalTabs <= 0) return 0
        return (current + delta).coerceIn(0, totalTabs - 1)
    }

    fun nextAlphabeticalJumpIndex(
        games: List<GameEntry>,
        currentIndex: Int,
        forward: Boolean,
        fallbackStep: Int = 8
    ): Int {
        if (games.isEmpty()) return 0
        val idx = currentIndex.coerceIn(0, games.lastIndex)
        val currentBucket = letterBucket(games[idx].cleanTitle)
        if (forward) {
            for (i in (idx + 1)..games.lastIndex) {
                if (letterBucket(games[i].cleanTitle) != currentBucket) return i
            }
            return (idx + fallbackStep).coerceAtMost(games.lastIndex)
        } else {
            // Find the start of the current bucket; if already at start, jump to the start of the previous bucket
            var firstOfCurrent = idx
            while (firstOfCurrent > 0 && letterBucket(games[firstOfCurrent - 1].cleanTitle) == currentBucket) {
                firstOfCurrent--
            }
            if (firstOfCurrent < idx) return firstOfCurrent
            if (firstOfCurrent == 0) return 0
            val prevBucket = letterBucket(games[firstOfCurrent - 1].cleanTitle)
            var firstOfPrev = firstOfCurrent - 1
            while (firstOfPrev > 0 && letterBucket(games[firstOfPrev - 1].cleanTitle) == prevBucket) {
                firstOfPrev--
            }
            return if (firstOfPrev < idx) firstOfPrev else (idx - fallbackStep).coerceAtLeast(0)
        }
    }

    private fun letterBucket(title: String): Char {
        val ch = title.trim().firstOrNull()?.uppercaseChar() ?: '#'
        return if (ch in 'A'..'Z') ch else '#'
    }
}

internal data class ControllerPickerOption<T>(
    val value: T,
    val label: String,
    val selected: Boolean = false
)

@Composable
internal fun <T> ControllerPickerDialog(
    title: String,
    options: List<ControllerPickerOption<T>>,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    var focusedIdx by remember(options) {
        mutableIntStateOf(options.indexOfFirst { it.selected }.coerceAtLeast(0))
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        if (focusedIdx > 0) listState.scrollToItem((focusedIdx - 1).coerceAtLeast(0))
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        modifier = Modifier
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (native.action == KeyEvent.ACTION_DOWN && options.isNotEmpty() && focusedIdx > 0) {
                            focusedIdx--
                            scope.launch { listState.animateScrollToItem((focusedIdx - 1).coerceAtLeast(0)) }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (native.action == KeyEvent.ACTION_DOWN && options.isNotEmpty() && focusedIdx < options.lastIndex) {
                            focusedIdx++
                            scope.launch { listState.animateScrollToItem((focusedIdx - 1).coerceAtLeast(0)) }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        if (native.action == KeyEvent.ACTION_UP) options.getOrNull(focusedIdx)?.let { onSelect(it.value) }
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
            ) {
                itemsIndexed(options) { idx, opt ->
                    val isFocused = idx == focusedIdx
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .then(
                                if (isFocused) {
                                    Modifier
                                        .background(colors.secondaryContainer)
                                        .border(1.5.dp, colors.primary, shape)
                                } else Modifier
                            )
                            .clickable { onSelect(opt.value) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        RadioButton(
                            selected = opt.selected,
                            onClick = { onSelect(opt.value) }
                        )
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isFocused) colors.onSecondaryContainer else colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
