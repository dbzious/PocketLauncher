package com.pocketlauncher.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.pocketlauncher.ui.components.verticalFade

private enum class SmartEditorSection {
    PRESETS,
    NAME,
    EMBLEM,
    KEYWORDS,
    RULES,
    SYSTEMS,
    ACTIONS
}

private sealed class SmartRuleItem(val key: String) {
    data object PlayingNow : SmartRuleItem("playing_now")
    data object Unplayed : SmartRuleItem("unplayed")
    data object Unbeaten : SmartRuleItem("unbeaten")
    data object Completed : SmartRuleItem("completed")
    data object Favorites : SmartRuleItem("favorites")
    data object Multiplayer : SmartRuleItem("multiplayer")
    data object WithRa : SmartRuleItem("with_ra")
    data object RaInProgress : SmartRuleItem("ra_in_progress")
    data object RaAlmostMastered : SmartRuleItem("ra_almost_mastered")
    data object SortByRaCompletion : SmartRuleItem("sort_ra_pct")
    data object RecentlyAdded : SmartRuleItem("recently_added")
    data object Genre : SmartRuleItem("genre")
    data object MinRating : SmartRuleItem("min_rating")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun SmartCollectionEditorDialog(
    existing: SmartGameCollection? = null,
    allGames: List<GameEntry>,
    onSaved: (SmartGameCollection) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val backlogMap by ActivityLogRepository.backlogStatusByGameId.collectAsState()
    val firstSeenMap by ActivityLogRepository.firstSeenMsByGameId.collectAsState()

    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var rule by remember(existing?.id) { mutableStateOf(existing?.rule ?: SmartCollectionRule()) }
    var presetKey by remember(existing?.id) { mutableStateOf(existing?.presetKey) }
    var iconKey by remember(existing?.id) { mutableStateOf(existing?.iconKey) }

    val previewCollection = remember(name, rule, presetKey, iconKey) {
        SmartGameCollection(
            id = existing?.id.orEmpty(),
            name = name.ifBlank { "Smart" },
            rule = rule,
            presetKey = presetKey,
            iconKey = iconKey
        )
    }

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

    val ruleItems = remember(availableGenres.isNotEmpty()) {
        buildList {
            add(SmartRuleItem.PlayingNow)
            add(SmartRuleItem.Unplayed)
            add(SmartRuleItem.Unbeaten)
            add(SmartRuleItem.Completed)
            add(SmartRuleItem.Favorites)
            add(SmartRuleItem.Multiplayer)
            add(SmartRuleItem.WithRa)
            add(SmartRuleItem.RaInProgress)
            add(SmartRuleItem.RaAlmostMastered)
            add(SmartRuleItem.SortByRaCompletion)
            add(SmartRuleItem.RecentlyAdded)
            if (availableGenres.isNotEmpty()) add(SmartRuleItem.Genre)
            add(SmartRuleItem.MinRating)
        }
    }

    val emblemOptions = remember { listOf<String?>(null) + SmartCollectionVisualKind.userPickable.map { it.key } }

    val sections = remember(existing == null, detectedSystems.isNotEmpty()) {
        buildList {
            if (existing == null) add(SmartEditorSection.PRESETS)
            add(SmartEditorSection.NAME)
            add(SmartEditorSection.EMBLEM)
            add(SmartEditorSection.KEYWORDS)
            add(SmartEditorSection.RULES)
            if (detectedSystems.isNotEmpty()) add(SmartEditorSection.SYSTEMS)
            add(SmartEditorSection.ACTIONS)
        }
    }

    var focusedSectionIdx by remember(existing?.id) { mutableIntStateOf(0) }
    var focusedPresetIdx by remember(existing?.id) { mutableIntStateOf(0) }
    var focusedEmblemIdx by remember(existing?.id) {
        mutableIntStateOf(emblemOptions.indexOf(existing?.iconKey).coerceAtLeast(0))
    }
    var focusedRuleIdx by remember(existing?.id) { mutableIntStateOf(0) }
    var focusedSystemIdx by remember(existing?.id) { mutableIntStateOf(0) }
    var focusedActionIdx by remember(existing?.id) { mutableIntStateOf(1) } // 0 = Cancel, 1 = Save

    val safeSectionIdx = focusedSectionIdx.coerceIn(0, (sections.lastIndex).coerceAtLeast(0))
    val activeSection = sections.getOrElse(safeSectionIdx) { SmartEditorSection.NAME }
    val safePresetIdx = focusedPresetIdx.coerceIn(0, (SmartCollectionPreset.entries.lastIndex).coerceAtLeast(0))
    val safeEmblemIdx = focusedEmblemIdx.coerceIn(0, (emblemOptions.lastIndex).coerceAtLeast(0))
    val safeRuleIdx = focusedRuleIdx.coerceIn(0, (ruleItems.lastIndex).coerceAtLeast(0))
    val safeSystemIdx = focusedSystemIdx.coerceIn(0, (detectedSystems.lastIndex).coerceAtLeast(0))
    val safeActionIdx = focusedActionIdx.coerceIn(0, 1)

    val nameFocusRequester = remember { FocusRequester() }
    val keywordsFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val emblemScrollState = rememberScrollState()

    val presetsBringIntoView = remember { BringIntoViewRequester() }
    val nameBringIntoView = remember { BringIntoViewRequester() }
    val emblemBringIntoView = remember { BringIntoViewRequester() }
    val keywordsBringIntoView = remember { BringIntoViewRequester() }
    val rulesBringIntoView = remember { BringIntoViewRequester() }
    val systemsBringIntoView = remember { BringIntoViewRequester() }
    val emblemItemRequesters = remember(emblemOptions.size) { List(emblemOptions.size) { BringIntoViewRequester() } }

    LaunchedEffect(activeSection) {
        if (activeSection != SmartEditorSection.NAME && activeSection != SmartEditorSection.KEYWORDS) {
            keyboardController?.hide()
        }
        when (activeSection) {
            SmartEditorSection.PRESETS -> presetsBringIntoView.bringIntoView()
            SmartEditorSection.NAME -> nameBringIntoView.bringIntoView()
            SmartEditorSection.EMBLEM -> emblemBringIntoView.bringIntoView()
            SmartEditorSection.KEYWORDS -> keywordsBringIntoView.bringIntoView()
            SmartEditorSection.RULES -> rulesBringIntoView.bringIntoView()
            SmartEditorSection.SYSTEMS -> systemsBringIntoView.bringIntoView()
            SmartEditorSection.ACTIONS -> scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    LaunchedEffect(activeSection, safeEmblemIdx) {
        if (activeSection == SmartEditorSection.EMBLEM) {
            emblemItemRequesters.getOrNull(safeEmblemIdx)?.bringIntoView()
        }
    }

    fun applyRuleItem(item: SmartRuleItem) {
        presetKey = null
        when (item) {
            SmartRuleItem.PlayingNow -> rule = rule.copy(playingNow = !rule.playingNow)
            SmartRuleItem.Unplayed -> rule = rule.copy(unplayedOnly = !rule.unplayedOnly)
            SmartRuleItem.Unbeaten -> {
                val next = !rule.unbeatenOnly
                rule = rule.copy(unbeatenOnly = next, completedOnly = if (next) false else rule.completedOnly)
            }
            SmartRuleItem.Completed -> {
                val next = !rule.completedOnly
                rule = rule.copy(completedOnly = next, unbeatenOnly = if (next) false else rule.unbeatenOnly)
            }
            SmartRuleItem.Favorites -> rule = rule.copy(favoritesOnly = !rule.favoritesOnly)
            SmartRuleItem.Multiplayer -> rule = rule.copy(multiplayerOnly = !rule.multiplayerOnly)
            SmartRuleItem.WithRa -> rule = rule.copy(withRetroAchievementsOnly = !rule.withRetroAchievementsOnly)
            SmartRuleItem.RaInProgress -> {
                val next = !rule.raInProgressOnly
                rule = rule.copy(
                    raInProgressOnly = next,
                    raAlmostMasteredOnly = if (next) false else rule.raAlmostMasteredOnly
                )
            }
            SmartRuleItem.RaAlmostMastered -> {
                val next = !rule.raAlmostMasteredOnly
                rule = rule.copy(
                    raAlmostMasteredOnly = next,
                    raInProgressOnly = if (next) false else rule.raInProgressOnly
                )
            }
            SmartRuleItem.SortByRaCompletion -> rule = rule.copy(sortByRaCompletion = !rule.sortByRaCompletion)
            SmartRuleItem.RecentlyAdded -> rule = rule.copy(recentlyAddedDays = if (rule.recentlyAddedDays == null) 14 else null)
            SmartRuleItem.Genre -> {
                if (availableGenres.isNotEmpty()) {
                    val idx = availableGenres.indexOf(rule.genreFilter)
                    val next = when {
                        idx < 0 -> availableGenres.first()
                        idx >= availableGenres.lastIndex -> null
                        else -> availableGenres[idx + 1]
                    }
                    rule = rule.copy(genreFilter = next)
                }
            }
            SmartRuleItem.MinRating -> {
                val next = when (rule.minRating) {
                    null -> 0.6f
                    0.6f -> 0.8f
                    else -> null
                }
                rule = rule.copy(minRating = next)
            }
        }
    }

    fun saveAndDismiss() {
        if (!canSave) return
        keyboardController?.hide()
        val saved = GameLibraryRepository.upsertSmartCollection(
            context = context,
            collection = SmartGameCollection(
                id = existing?.id.orEmpty(),
                name = name.trim(),
                rule = rule,
                presetKey = presetKey,
                iconKey = iconKey
            )
        )
        onSaved(saved)
        onDismiss()
    }

    fun activateFocusedItem() {
        when (activeSection) {
            SmartEditorSection.PRESETS -> {
                val preset = SmartCollectionPreset.entries.getOrNull(safePresetIdx) ?: return
                val presetLabel = context.getString(preset.labelRes)
                presetKey = preset.key
                name = presetLabel
                rule = preset.rule
            }
            SmartEditorSection.NAME -> {
                runCatching { nameFocusRequester.requestFocus() }
                keyboardController?.show()
            }
            SmartEditorSection.EMBLEM -> {
                iconKey = emblemOptions.getOrNull(safeEmblemIdx)
            }
            SmartEditorSection.KEYWORDS -> {
                runCatching { keywordsFocusRequester.requestFocus() }
                keyboardController?.show()
            }
            SmartEditorSection.RULES -> {
                ruleItems.getOrNull(safeRuleIdx)?.let(::applyRuleItem)
            }
            SmartEditorSection.SYSTEMS -> {
                val sys = detectedSystems.getOrNull(safeSystemIdx) ?: return
                presetKey = null
                val next = if (sys.id in rule.systemIds) rule.systemIds - sys.id else rule.systemIds + sys.id
                rule = rule.copy(systemIds = next)
            }
            SmartEditorSection.ACTIONS -> {
                if (safeActionIdx == 0) {
                    keyboardController?.hide()
                    onDismiss()
                } else {
                    saveAndDismiss()
                }
            }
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
                if (safeSectionIdx > 0) focusedSectionIdx = safeSectionIdx - 1
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeSectionIdx < sections.lastIndex) focusedSectionIdx = safeSectionIdx + 1
                true
            }
            GamepadAction.DPAD_LEFT -> {
                when (activeSection) {
                    SmartEditorSection.PRESETS -> if (safePresetIdx > 0) focusedPresetIdx = safePresetIdx - 1
                    SmartEditorSection.EMBLEM -> {
                        if (safeEmblemIdx > 0) {
                            focusedEmblemIdx = safeEmblemIdx - 1
                            iconKey = emblemOptions[focusedEmblemIdx]
                        }
                    }
                    SmartEditorSection.RULES -> if (safeRuleIdx > 0) focusedRuleIdx = safeRuleIdx - 1
                    SmartEditorSection.SYSTEMS -> if (safeSystemIdx > 0) focusedSystemIdx = safeSystemIdx - 1
                    SmartEditorSection.ACTIONS -> focusedActionIdx = 0
                    else -> Unit
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                when (activeSection) {
                    SmartEditorSection.PRESETS -> if (safePresetIdx < SmartCollectionPreset.entries.lastIndex) focusedPresetIdx = safePresetIdx + 1
                    SmartEditorSection.EMBLEM -> {
                        if (safeEmblemIdx < emblemOptions.lastIndex) {
                            focusedEmblemIdx = safeEmblemIdx + 1
                            iconKey = emblemOptions[focusedEmblemIdx]
                        }
                    }
                    SmartEditorSection.RULES -> if (safeRuleIdx < ruleItems.lastIndex) focusedRuleIdx = safeRuleIdx + 1
                    SmartEditorSection.SYSTEMS -> if (safeSystemIdx < detectedSystems.lastIndex) focusedSystemIdx = safeSystemIdx + 1
                    SmartEditorSection.ACTIONS -> focusedActionIdx = 1
                    else -> Unit
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                activateFocusedItem()
                true
            }
            GamepadAction.BACK -> {
                keyboardController?.hide()
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        inlineOverlay = true,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmartCollectionEmblem(
                    collection = previewCollection,
                    isFocused = true,
                    size = 36.dp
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
                    .verticalFade(scrollState)
                    .verticalScroll(scrollState)
            ) {
                // Quick Presets (when creating)
                if (existing == null) {
                    val sectionFocused = activeSection == SmartEditorSection.PRESETS
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(presetsBringIntoView)
                    ) {
                        Text(
                            text = stringResource(R.string.smart_col_presets_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sectionFocused) colors.primary else colors.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SmartCollectionPreset.entries.forEachIndexed { idx, preset ->
                                val presetLabel = stringResource(preset.labelRes)
                                val isSelected = presetKey == preset.key
                                SmartRuleChip(
                                    label = presetLabel,
                                    selected = isSelected,
                                    focused = sectionFocused && safePresetIdx == idx,
                                    onClick = {
                                        focusedSectionIdx = sections.indexOf(SmartEditorSection.PRESETS).coerceAtLeast(0)
                                        focusedPresetIdx = idx
                                        presetKey = preset.key
                                        name = presetLabel
                                        rule = preset.rule
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                }

                // Collection name
                val nameFocused = activeSection == SmartEditorSection.NAME
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(nameBringIntoView)
                        .clip(RoundedCornerShape(14.dp))
                        .then(if (nameFocused) Modifier.background(colors.secondaryContainer.copy(alpha = 0.30f)) else Modifier)
                        .padding(if (nameFocused) 4.dp else 0.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.smart_col_name_label)) },
                        placeholder = { Text(stringResource(R.string.smart_col_name_placeholder)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(nameFocusRequester)
                    )
                }

                // Icon / Emblem picker (Auto detects saga/genre/rule, or pick any custom emblem)
                val emblemSectionFocused = activeSection == SmartEditorSection.EMBLEM
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(emblemBringIntoView)
                ) {
                    Text(
                        text = stringResource(R.string.smart_col_icon_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (emblemSectionFocused) colors.primary else colors.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(emblemScrollState)
                            .padding(vertical = 2.dp)
                    ) {
                        Box(modifier = Modifier.bringIntoViewRequester(emblemItemRequesters[0])) {
                            SmartRuleChip(
                                label = stringResource(R.string.smart_col_icon_auto),
                                selected = iconKey == null,
                                focused = emblemSectionFocused && safeEmblemIdx == 0,
                                onClick = {
                                    focusedSectionIdx = sections.indexOf(SmartEditorSection.EMBLEM).coerceAtLeast(0)
                                    focusedEmblemIdx = 0
                                    iconKey = null
                                }
                            )
                        }
                        SmartCollectionVisualKind.userPickable.forEachIndexed { pickIdx, kind ->
                            val optIdx = pickIdx + 1
                            val isSel = iconKey == kind.key
                            val isItemFocused = emblemSectionFocused && safeEmblemIdx == optIdx
                            val sampleVisual = remember(kind, name) {
                                resolveSmartCollectionVisual(
                                    SmartGameCollection("p", name.ifBlank { "SC" }, rule, iconKey = kind.key)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .bringIntoViewRequester(emblemItemRequesters[optIdx])
                                    .clip(CircleShape)
                                    .then(
                                        when {
                                            isItemFocused -> Modifier.border(2.5.dp, colors.primary, CircleShape)
                                            isSel -> Modifier.border(1.8.dp, colors.primary.copy(alpha = 0.7f), CircleShape)
                                            else -> Modifier
                                        }
                                    )
                                    .clickable {
                                        focusedSectionIdx = sections.indexOf(SmartEditorSection.EMBLEM).coerceAtLeast(0)
                                        focusedEmblemIdx = optIdx
                                        iconKey = kind.key
                                    }
                                    .padding(3.dp)
                            ) {
                                SmartCollectionVisualBadge(
                                    visual = sampleVisual,
                                    isFocused = isSel || isItemFocused,
                                    size = 34.dp
                                )
                            }
                        }
                    }
                }

                // Title keywords (accent-insensitive)
                val kwFocused = activeSection == SmartEditorSection.KEYWORDS
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(keywordsBringIntoView)
                        .clip(RoundedCornerShape(14.dp))
                        .then(if (kwFocused) Modifier.background(colors.secondaryContainer.copy(alpha = 0.30f)) else Modifier)
                        .padding(if (kwFocused) 4.dp else 0.dp)
                ) {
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(keywordsFocusRequester)
                    )
                }

                // Status & Metadata rules
                val rulesFocused = activeSection == SmartEditorSection.RULES
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(rulesBringIntoView)
                ) {
                    Text(
                        text = stringResource(R.string.smart_col_rules_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (rulesFocused) colors.primary else colors.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ruleItems.forEachIndexed { idx, item ->
                            val (label, selected) = when (item) {
                                SmartRuleItem.PlayingNow -> stringResource(R.string.smart_col_preset_playing_now) to rule.playingNow
                                SmartRuleItem.Unplayed -> stringResource(R.string.smart_col_preset_unplayed) to rule.unplayedOnly
                                SmartRuleItem.Unbeaten -> stringResource(R.string.surprise_me_filter_unbeaten) to rule.unbeatenOnly
                                SmartRuleItem.Completed -> stringResource(R.string.backlog_status_completed) to rule.completedOnly
                                SmartRuleItem.Favorites -> stringResource(R.string.game_hub_collection_favorites) to rule.favoritesOnly
                                SmartRuleItem.Multiplayer -> stringResource(R.string.smart_col_preset_multiplayer) to rule.multiplayerOnly
                                SmartRuleItem.WithRa -> stringResource(R.string.smart_col_preset_with_ra) to rule.withRetroAchievementsOnly
                                SmartRuleItem.RaInProgress -> stringResource(R.string.smart_col_rule_ra_in_progress) to rule.raInProgressOnly
                                SmartRuleItem.RaAlmostMastered -> stringResource(R.string.smart_col_rule_ra_almost_mastered) to rule.raAlmostMasteredOnly
                                SmartRuleItem.SortByRaCompletion -> stringResource(R.string.smart_col_rule_sort_ra_pct) to rule.sortByRaCompletion
                                SmartRuleItem.RecentlyAdded -> stringResource(R.string.smart_col_preset_recently_added) to (rule.recentlyAddedDays != null)
                                SmartRuleItem.Genre -> (rule.genreFilter ?: stringResource(R.string.surprise_me_filter_genre_any)) to !rule.genreFilter.isNullOrBlank()
                                SmartRuleItem.MinRating -> {
                                    val ratingLabel = when (rule.minRating) {
                                        0.6f -> stringResource(R.string.smart_col_rating_3)
                                        0.8f -> stringResource(R.string.smart_col_rating_4)
                                        else -> stringResource(R.string.smart_col_rating_any)
                                    }
                                    ratingLabel to (rule.minRating != null)
                                }
                            }
                            SmartRuleChip(
                                label = label,
                                selected = selected,
                                focused = rulesFocused && safeRuleIdx == idx,
                                onClick = {
                                    focusedSectionIdx = sections.indexOf(SmartEditorSection.RULES).coerceAtLeast(0)
                                    focusedRuleIdx = idx
                                    applyRuleItem(item)
                                }
                            )
                        }
                    }
                }

                // Optional systems filter
                if (detectedSystems.isNotEmpty()) {
                    val systemsFocused = activeSection == SmartEditorSection.SYSTEMS
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(systemsBringIntoView)
                    ) {
                        Text(
                            text = stringResource(R.string.smart_col_systems_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (systemsFocused) colors.primary else colors.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            detectedSystems.forEachIndexed { idx, sys ->
                                val selected = sys.id in rule.systemIds
                                SmartRuleChip(
                                    label = sys.shortCode,
                                    selected = selected,
                                    focused = systemsFocused && safeSystemIdx == idx,
                                    onClick = {
                                        focusedSectionIdx = sections.indexOf(SmartEditorSection.SYSTEMS).coerceAtLeast(0)
                                        focusedSystemIdx = idx
                                        presetKey = null
                                        val next = if (selected) rule.systemIds - sys.id else rule.systemIds + sys.id
                                        rule = rule.copy(systemIds = next)
                                    }
                                )
                            }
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
            val actionsFocused = activeSection == SmartEditorSection.ACTIONS
            val cancelFocused = actionsFocused && safeActionIdx == 0
            val saveFocused = actionsFocused && safeActionIdx == 1
            CompactDialogButton(
                onClick = {
                    keyboardController?.hide()
                    onDismiss()
                },
                modifier = if (cancelFocused) Modifier.border(2.dp, colors.primary, RoundedCornerShape(20.dp)) else Modifier
            ) {
                Text(stringResource(R.string.action_cancel))
            }
            CompactDialogButton(
                onClick = { saveAndDismiss() },
                enabled = canSave,
                modifier = if (saveFocused) Modifier.border(2.dp, colors.primary, RoundedCornerShape(20.dp)) else Modifier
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
    focused: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = when {
            focused && selected -> colors.primaryContainer
            focused -> colors.secondaryContainer
            selected -> colors.primaryContainer
            else -> colors.surfaceContainerHighest.copy(alpha = 0.65f)
        },
        contentColor = when {
            selected -> colors.onPrimaryContainer
            focused -> colors.onSecondaryContainer
            else -> colors.onSurfaceVariant
        },
        border = when {
            focused -> BorderStroke(2.dp, colors.primary)
            selected -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f))
            else -> null
        },
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
