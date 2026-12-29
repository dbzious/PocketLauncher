package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.games.ActivityLogRepository
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.data.games.SmartCollectionEvaluator
import com.pocketlauncher.data.games.SmartCollectionPreset
import com.pocketlauncher.data.games.SmartCollectionRule
import com.pocketlauncher.data.games.SmartGameCollection
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SmartCollectionEditorDialog(
    existing: SmartGameCollection? = null,
    allGames: List<GameEntry>,
    onSaved: (SmartGameCollection) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val backlogMap by ActivityLogRepository.backlogStatusByGameId.collectAsState()
    val firstSeenMap by ActivityLogRepository.firstSeenMsByGameId.collectAsState()

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var rule by remember(existing?.id) { mutableStateOf(existing?.rule ?: SmartCollectionRule()) }
    var presetKey by remember(existing?.id) { mutableStateOf(existing?.presetKey) }

    val availableGenres = remember(allGames) { GameHubNavigation.availableGenres(allGames) }
    val detectedSystems = remember(allGames) {
        allGames.map { it.systemId }.distinct().mapNotNull { GameSystem.fromId(it) }
            .sortedWith(GameSystem.FAMILY_ALPHA_COMPARATOR)
    }

    val liveMatches = remember(allGames, rule, raSummaries, backlogMap, firstSeenMap) {
        SmartCollectionEvaluator.evaluate(
            games = allGames,
            rule = rule,
            raSummaries = raSummaries,
            backlogMap = backlogMap,
            firstSeenMap = firstSeenMap
        )
    }

    val canSave = name.trim().isNotEmpty() && !rule.isEmpty

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> false
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(
                        if (existing == null) R.string.smart_col_create_title
                        else R.string.smart_col_edit_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Quick Presets (when creating)
                if (existing == null) {
                    Text(
                        text = stringResource(R.string.smart_col_presets_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SmartCollectionPreset.entries.forEach { preset ->
                            val presetLabel = stringResource(preset.labelRes)
                            val isSelected = presetKey == preset.key
                            SmartRuleChip(
                                label = presetLabel,
                                selected = isSelected,
                                onClick = {
                                    presetKey = preset.key
                                    name = presetLabel
                                    rule = preset.rule
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                }

                // Collection name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.smart_col_name_label)) },
                    placeholder = { Text(stringResource(R.string.smart_col_name_placeholder)) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Title keywords (accent-insensitive)
                OutlinedTextField(
                    value = rule.titleKeywords.orEmpty(),
                    onValueChange = { raw ->
                        presetKey = null
                        rule = rule.copy(titleKeywords = raw.takeIf { it.isNotBlank() })
                    },
                    singleLine = true,
                    label = { Text(stringResource(R.string.smart_col_keywords_label)) },
                    placeholder = { Text(stringResource(R.string.smart_col_keywords_placeholder)) },
                    supportingText = { Text(stringResource(R.string.smart_col_keywords_helper)) },
                    modifier = Modifier.fillMaxWidth()
                )

                // Status & Metadata rules
                Text(
                    text = stringResource(R.string.smart_col_rules_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmartRuleChip(
                        label = stringResource(R.string.smart_col_preset_playing_now),
                        selected = rule.playingNow,
                        onClick = { presetKey = null; rule = rule.copy(playingNow = !rule.playingNow) }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.smart_col_preset_unplayed),
                        selected = rule.unplayedOnly,
                        onClick = { presetKey = null; rule = rule.copy(unplayedOnly = !rule.unplayedOnly) }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.surprise_me_filter_unbeaten),
                        selected = rule.unbeatenOnly,
                        onClick = {
                            presetKey = null
                            val next = !rule.unbeatenOnly
                            rule = rule.copy(unbeatenOnly = next, completedOnly = if (next) false else rule.completedOnly)
                        }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.backlog_status_completed),
                        selected = rule.completedOnly,
                        onClick = {
                            presetKey = null
                            val next = !rule.completedOnly
                            rule = rule.copy(completedOnly = next, unbeatenOnly = if (next) false else rule.unbeatenOnly)
                        }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.game_hub_collection_favorites),
                        selected = rule.favoritesOnly,
                        onClick = { presetKey = null; rule = rule.copy(favoritesOnly = !rule.favoritesOnly) }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.smart_col_preset_multiplayer),
                        selected = rule.multiplayerOnly,
                        onClick = { presetKey = null; rule = rule.copy(multiplayerOnly = !rule.multiplayerOnly) }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.smart_col_preset_with_ra),
                        selected = rule.withRetroAchievementsOnly,
                        onClick = { presetKey = null; rule = rule.copy(withRetroAchievementsOnly = !rule.withRetroAchievementsOnly) }
                    )
                    SmartRuleChip(
                        label = stringResource(R.string.smart_col_preset_recently_added),
                        selected = rule.recentlyAddedDays != null,
                        onClick = {
                            presetKey = null
                            rule = rule.copy(recentlyAddedDays = if (rule.recentlyAddedDays == null) 14 else null)
                        }
                    )
                    if (availableGenres.isNotEmpty()) {
                        SmartRuleChip(
                            label = rule.genreFilter ?: stringResource(R.string.surprise_me_filter_genre_any),
                            selected = !rule.genreFilter.isNullOrBlank(),
                            onClick = {
                                presetKey = null
                                val idx = availableGenres.indexOf(rule.genreFilter)
                                val next = when {
                                    idx < 0 -> availableGenres.first()
                                    idx >= availableGenres.lastIndex -> null
                                    else -> availableGenres[idx + 1]
                                }
                                rule = rule.copy(genreFilter = next)
                            }
                        )
                    }
                    SmartRuleChip(
                        label = when (rule.minRating) {
                            0.6f -> stringResource(R.string.smart_col_rating_3)
                            0.8f -> stringResource(R.string.smart_col_rating_4)
                            else -> stringResource(R.string.smart_col_rating_any)
                        },
                        selected = rule.minRating != null,
                        onClick = {
                            presetKey = null
                            val next = when (rule.minRating) {
                                null -> 0.6f
                                0.6f -> 0.8f
                                else -> null
                            }
                            rule = rule.copy(minRating = next)
                        }
                    )
                }

                // Optional systems filter
                if (detectedSystems.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.smart_col_systems_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        detectedSystems.forEach { sys ->
                            val selected = sys.id in rule.systemIds
                            SmartRuleChip(
                                label = sys.shortCode,
                                selected = selected,
                                onClick = {
                                    presetKey = null
                                    val next = if (selected) rule.systemIds - sys.id else rule.systemIds + sys.id
                                    rule = rule.copy(systemIds = next)
                                }
                            )
                        }
                    }
                }

                // Live preview count pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.smart_col_live_preview_count, liveMatches.size),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        },
        footer = {
            CompactDialogButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
            CompactDialogButton(
                onClick = {
                    if (canSave) {
                        val saved = GameLibraryRepository.upsertSmartCollection(
                            context = context,
                            collection = SmartGameCollection(
                                id = existing?.id.orEmpty(),
                                name = name.trim(),
                                rule = rule,
                                presetKey = presetKey
                            )
                        )
                        onSaved(saved)
                        onDismiss()
                    }
                },
                enabled = canSave
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    )
}

@Composable
private fun SmartRuleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest.copy(alpha = 0.65f),
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        border = if (selected) BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f)) else null,
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
