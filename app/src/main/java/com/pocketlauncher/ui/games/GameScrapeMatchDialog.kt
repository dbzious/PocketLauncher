package com.pocketlauncher.ui.games

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameScraper
import com.pocketlauncher.data.games.ScrapeMatchCandidate
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.launch

@Composable
internal fun GameScrapeMatchDialog(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var query by remember(game.id) { mutableStateOf(game.cleanTitle) }
    var searching by remember { mutableStateOf(true) }
    var applying by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<ScrapeMatchCandidate>>(emptyList()) }
    var focusedIdx by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    fun runSearch(q: String) {
        searching = true
        candidates = emptyList()
        focusedIdx = 0
        scope.launch {
            val found = GameScraper.searchMatchCandidates(context, game, q)
            candidates = found
            searching = false
        }
    }

    LaunchedEffect(game.id) {
        runSearch(query)
    }

    val safeFocus = focusedIdx.coerceIn(0, candidates.lastIndex.coerceAtLeast(0))
    LaunchedEffect(safeFocus, candidates.size) {
        if (candidates.isNotEmpty()) listState.animateScrollToItem(safeFocus)
    }

    fun applyCandidate(candidate: ScrapeMatchCandidate) {
        if (applying) return
        applying = true
        scope.launch {
            val ok = GameScraper.applyMatchCandidate(context, game, candidate)
            val loc = LauncherSettings.localizedContext(context)
            Toast.makeText(
                loc,
                loc.getString(if (ok) R.string.game_hub_scrape_done else R.string.game_hub_scrape_failed),
                Toast.LENGTH_SHORT
            ).show()
            applying = false
            onDismiss()
        }
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                if (safeFocus > 0) focusedIdx = safeFocus - 1
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeFocus < candidates.lastIndex) focusedIdx = safeFocus + 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (!searching && !applying) {
                    candidates.getOrNull(safeFocus)?.let(::applyCandidate)
                }
                true
            }
            GamepadAction.BACK -> {
                if (!applying) onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = { if (!applying) onDismiss() },
        inlineOverlay = true,
        maxWidth = 360.dp,
        title = {
            Text(
                text = stringResource(R.string.pocket_hub_scrape_pick_match_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.pocket_hub_scrape_search_hint)) },
                    trailingIcon = {
                        IconButton(onClick = { runSearch(query) }, enabled = !searching && !applying) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.pocket_hub_scrape_search_hint))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        searching || applying -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = stringResource(
                                        if (applying) R.string.pocket_hub_scraping_single_status
                                        else R.string.pocket_hub_scrape_searching,
                                        game.cleanTitle
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        candidates.isEmpty() -> {
                            Text(
                                text = stringResource(R.string.pocket_hub_scrape_no_matches),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        else -> {
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalFade(listState)
                            ) {
                                itemsIndexed(candidates, key = { _, c -> c.id }) { idx, item ->
                                    val focused = idx == safeFocus
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (focused) colors.secondaryContainer else Color.Transparent)
                                            .clickable {
                                                focusedIdx = idx
                                                applyCandidate(item)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val subtitle = listOfNotNull(
                                                item.releaseYear?.takeIf { it.isNotBlank() },
                                                item.provider
                                            ).joinToString(" · ")
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.78f) else colors.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss, enabled = !applying) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
