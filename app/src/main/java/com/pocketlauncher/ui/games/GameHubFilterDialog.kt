package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameHubFilterDialog(
    currentFilter: GameHubFilterState,
    availableGenres: List<String>,
    onApply: (GameHubFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }
    val scrollState = rememberScrollState()

    fun updateDraft(next: GameHubFilterState) {
        draft = next
        onApply(next)
    }

    val ratingOptions = remember {
        listOf<Float?>(null, 3.0f, 4.0f, 4.5f)
    }
    val playerOptions = remember {
        listOf(PlayersFilter.ANY, PlayersFilter.SINGLE_PLAYER, PlayersFilter.MULTIPLAYER)
    }

    // Flat focusable action list for full D-Pad/A/B controller navigation:
    // 0: Completed, 1: Recent, 2: Favorites, 3: Cycle Rating, 4: Cycle Players, 5: Cycle Genre (if any),
    // last-1: Clear (if active), last: Apply
    val hasGenres = availableGenres.isNotEmpty()
    val totalFocusItems = 5 + (if (hasGenres) 1 else 0) + 2
    var focusedRow by remember { mutableIntStateOf(0) }

    val hints = remember {
        listOf(
            GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
            GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
            GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
        )
    }

    RegisterHubModalGamepad(
        hints = hints,
        dimAndBlurBackdrop = true
    ) { action ->
        when (action) {
            GamepadAction.DPAD_UP -> {
                focusedRow = (focusedRow - 1 + totalFocusItems) % totalFocusItems
                true
            }
            GamepadAction.DPAD_DOWN -> {
                focusedRow = (focusedRow + 1) % totalFocusItems
                true
            }
            GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT -> {
                val delta = if (action == GamepadAction.DPAD_RIGHT) 1 else -1
                val clearIdx = totalFocusItems - 2
                val applyIdx = totalFocusItems - 1
                when (focusedRow) {
                    0, 1, 2 -> focusedRow = (focusedRow + delta + 3) % 3
                    3 -> {
                        val idx = ratingOptions.indexOf(draft.minRatingStars).coerceAtLeast(0)
                        updateDraft(draft.copy(minRatingStars = ratingOptions[(idx + delta + ratingOptions.size) % ratingOptions.size]))
                    }
                    4 -> {
                        val idx = playerOptions.indexOf(draft.players).coerceAtLeast(0)
                        updateDraft(draft.copy(players = playerOptions[(idx + delta + playerOptions.size) % playerOptions.size]))
                    }
                    5 -> if (hasGenres) {
                        val allOpts = listOf<String?>(null) + availableGenres
                        val idx = allOpts.indexOfFirst { it.equals(draft.genre, ignoreCase = true) }.coerceAtLeast(0)
                        updateDraft(draft.copy(genre = allOpts[(idx + delta + allOpts.size) % allOpts.size]))
                    }
                    clearIdx -> focusedRow = applyIdx
                    applyIdx -> focusedRow = clearIdx
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                val clearIdx = totalFocusItems - 2
                val applyIdx = totalFocusItems - 1
                when (focusedRow) {
                    0 -> updateDraft(draft.copy(completedOnly = !draft.completedOnly))
                    1 -> updateDraft(draft.copy(recentOnly = !draft.recentOnly))
                    2 -> updateDraft(draft.copy(favoritesOnly = !draft.favoritesOnly))
                    3 -> {
                        val idx = ratingOptions.indexOf(draft.minRatingStars).coerceAtLeast(0)
                        updateDraft(draft.copy(minRatingStars = ratingOptions[(idx + 1) % ratingOptions.size]))
                    }
                    4 -> {
                        val idx = playerOptions.indexOf(draft.players).coerceAtLeast(0)
                        updateDraft(draft.copy(players = playerOptions[(idx + 1) % playerOptions.size]))
                    }
                    5 -> if (hasGenres) {
                        val allOpts = listOf<String?>(null) + availableGenres
                        val idx = allOpts.indexOfFirst { it.equals(draft.genre, ignoreCase = true) }.coerceAtLeast(0)
                        updateDraft(draft.copy(genre = allOpts[(idx + 1) % allOpts.size]))
                    }
                    clearIdx -> {
                        updateDraft(GameHubFilterState())
                        onDismiss()
                    }
                    applyIdx -> {
                        onApply(draft)
                        onDismiss()
                    }
                }
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    val clearIdx = totalFocusItems - 2
    val applyIdx = totalFocusItems - 1

    CompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 420.dp,
        widthFraction = 0.90f,
        inlineOverlay = true,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.pocket_hub_filters_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(scrollState)
            ) {
                // 1. Name filter
                FilterSectionLabel(stringResource(R.string.pocket_hub_filter_name_label))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainerHighest,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (draft.nameQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.pocket_hub_filter_name_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = draft.nameQuery,
                                onValueChange = { updateDraft(draft.copy(nameQuery = it)) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (draft.nameQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { updateDraft(draft.copy(nameQuery = "")) }
                            )
                        }
                    }
                }

                // 2. Status toggles (Completed, Recently played, Favorites)
                FilterSectionLabel(stringResource(R.string.pocket_hub_filter_status_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChoiceChip(
                        label = stringResource(R.string.pocket_hub_filter_completed),
                        icon = Icons.Rounded.EmojiEvents,
                        selected = draft.completedOnly,
                        focused = focusedRow == 0,
                        onClick = { updateDraft(draft.copy(completedOnly = !draft.completedOnly)) }
                    )
                    FilterChoiceChip(
                        label = stringResource(R.string.pocket_hub_filter_recent),
                        icon = Icons.Rounded.History,
                        selected = draft.recentOnly,
                        focused = focusedRow == 1,
                        onClick = { updateDraft(draft.copy(recentOnly = !draft.recentOnly)) }
                    )
                    FilterChoiceChip(
                        label = stringResource(R.string.pocket_hub_filter_favorites),
                        icon = Icons.Rounded.Star,
                        selected = draft.favoritesOnly,
                        focused = focusedRow == 2,
                        onClick = { updateDraft(draft.copy(favoritesOnly = !draft.favoritesOnly)) }
                    )
                }

                // 3. Minimum rating
                FilterSectionLabel(stringResource(R.string.pocket_hub_filter_rating_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ratingOptions.forEach { stars ->
                        val selected = draft.minRatingStars == stars
                        FilterChoiceChip(
                            label = if (stars == null) stringResource(R.string.pocket_hub_filter_any) else "★ ${if (stars % 1f == 0f) stars.toInt().toString() else stars.toString()}+",
                            selected = selected,
                            focused = focusedRow == 3 && selected,
                            onClick = { updateDraft(draft.copy(minRatingStars = stars)) }
                        )
                    }
                }

                // 4. Players
                FilterSectionLabel(stringResource(R.string.pocket_hub_filter_players_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    playerOptions.forEach { opt ->
                        val selected = draft.players == opt
                        val label = when (opt) {
                            PlayersFilter.ANY -> stringResource(R.string.pocket_hub_filter_any)
                            PlayersFilter.SINGLE_PLAYER -> stringResource(R.string.pocket_hub_filter_players_1p)
                            PlayersFilter.MULTIPLAYER -> stringResource(R.string.pocket_hub_filter_players_multi)
                        }
                        FilterChoiceChip(
                            label = label,
                            selected = selected,
                            focused = focusedRow == 4 && selected,
                            onClick = { updateDraft(draft.copy(players = opt)) }
                        )
                    }
                }

                // 5. Genre (dynamic from current collection metadata)
                if (hasGenres) {
                    FilterSectionLabel(stringResource(R.string.pocket_hub_filter_genre_label))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val anySelected = draft.genre.isNullOrBlank()
                        FilterChoiceChip(
                            label = stringResource(R.string.pocket_hub_filter_any),
                            selected = anySelected,
                            focused = focusedRow == 5 && anySelected,
                            onClick = { updateDraft(draft.copy(genre = null)) }
                        )
                        availableGenres.forEach { genre ->
                            val selected = draft.genre.equals(genre, ignoreCase = true)
                            FilterChoiceChip(
                                label = genre,
                                selected = selected,
                                focused = focusedRow == 5 && selected,
                                onClick = { updateDraft(draft.copy(genre = if (selected) null else genre)) }
                            )
                        }
                    }
                }
            }
        },
        footer = {
            TextButton(
                onClick = {
                    draft = GameHubFilterState()
                    onApply(draft)
                    onDismiss()
                },
                border = if (focusedRow == clearIdx) BorderStroke(1.5.dp, colors.primary) else null
            ) {
                Text(stringResource(R.string.pocket_hub_filter_clear))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    onApply(draft)
                    onDismiss()
                },
                shape = CircleShape,
                border = if (focusedRow == applyIdx) BorderStroke(2.dp, colors.onPrimary) else null,
                modifier = Modifier.height(36.dp)
            ) {
                Text(stringResource(R.string.pocket_hub_filter_apply), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun FilterSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun FilterChoiceChip(
    label: String,
    icon: ImageVector? = null,
    selected: Boolean,
    focused: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
        border = when {
            focused -> BorderStroke(2.dp, colors.primary)
            selected -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.65f))
            else -> BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f))
        },
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
