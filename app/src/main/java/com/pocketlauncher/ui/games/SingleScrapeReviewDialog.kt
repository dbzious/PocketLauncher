package com.pocketlauncher.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.PendingSingleScrapeReview
import com.pocketlauncher.data.games.StagedScrapeMedia
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.drawerSurfaceColor
import com.pocketlauncher.ui.components.etchedGlass
import java.util.Locale

private data class ReviewMetaField(
    val key: String,
    val labelRes: Int,
    val value: String,
    val multiline: Boolean = false
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SingleScrapeReviewDialog(
    review: PendingSingleScrapeReview,
    bottomInset: Dp = 0.dp,
    onConfirm: (keptMediaTypes: Set<String>, keptMetadataFields: Set<String>) -> Unit,
    onCancelAll: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val mediaOrder = remember {
        listOf(
            GameHubStorage.MEDIA_COVERS to R.string.scrape_review_media_cover,
            GameHubStorage.MEDIA_BACKCOVERS to R.string.pocket_hub_scrape_opt_backcovers,
            GameHubStorage.MEDIA_3DBOXES to R.string.pocket_hub_scrape_opt_3dboxes,
            GameHubStorage.MEDIA_MIXIMAGES to R.string.pocket_hub_scrape_opt_miximages,
            GameHubStorage.MEDIA_FANART to R.string.scrape_review_media_fanart,
            GameHubStorage.MEDIA_SCREENSHOTS to R.string.scrape_review_media_screenshot,
            GameHubStorage.MEDIA_TITLESCREENS to R.string.pocket_hub_scrape_opt_titlescreens,
            GameHubStorage.MEDIA_MARQUEES to R.string.scrape_review_media_marquee,
            GameHubStorage.MEDIA_PHYSICAL to R.string.scrape_review_media_physical,
            GameHubStorage.MEDIA_VIDEOS to R.string.scrape_review_media_video,
            GameHubStorage.MEDIA_MANUALS to R.string.pocket_hub_scrape_opt_manuals
        )
    }
    val stagedItems = remember(review) {
        mediaOrder.mapNotNull { (type, labelRes) ->
            review.stagedMedia[type]?.let { it to labelRes }
        }
    }
    val metaFields = remember(review) {
        val d = review.data
        buildList {
            d.title?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("title", R.string.scrape_review_field_title, it)) }
            d.releaseYear?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("releaseYear", R.string.scrape_review_field_year, it)) }
            d.genre?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("genre", R.string.scrape_review_field_genre, it)) }
            d.developer?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("developer", R.string.scrape_review_field_developer, it)) }
            d.publisher?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("publisher", R.string.scrape_review_field_publisher, it)) }
            d.players?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("players", R.string.scrape_review_field_players, it)) }
            d.rating?.let { add(ReviewMetaField("rating", R.string.scrape_review_field_rating, String.format(Locale.US, "%.1f / 5.0", it * 5f))) }
            d.description?.takeIf { it.isNotBlank() }?.let { add(ReviewMetaField("description", R.string.scrape_review_field_description, it, multiline = true)) }
        }
    }

    var keptMedia by remember(review) { mutableStateOf(stagedItems.map { it.first.mediaType }.toSet()) }
    var keptMeta by remember(review) { mutableStateOf(metaFields.map { it.key }.toSet()) }

    val anythingSelected = keptMedia.isNotEmpty() || keptMeta.isNotEmpty()

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.scrape_review_confirm_save),
                GamepadHint(GamepadAction.BACK, R.string.scrape_review_cancel_all)
            )
        },
        dimAndBlurBackdrop = true
    ) { action ->
        when (action) {
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (anythingSelected) onConfirm(keptMedia, keptMeta)
                true
            }
            GamepadAction.BACK -> {
                onCancelAll()
                true
            }
            else -> true
        }
    }

    BackHandler(enabled = true) { onCancelAll() }

    val sheetTint = drawerSurfaceColor(0.12f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(56f)
            .background(Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp + bottomInset)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = sheetTint,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.14f)),
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .then(etchedGlass())
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Compact header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.scrape_review_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${review.game.cleanTitle} · ${review.system.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onCancelAll,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.scrape_review_cancel_all),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Body: 2-column wide layout on landscape/wide screens, stacked on narrow screens
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 560.dp
                    if (isWide) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            ReviewMediaPane(
                                stagedItems = stagedItems,
                                keptMedia = keptMedia,
                                onToggleMedia = { type ->
                                    keptMedia = if (type in keptMedia) keptMedia - type else keptMedia + type
                                },
                                modifier = Modifier.weight(0.54f).fillMaxHeight()
                            )
                            ReviewMetadataPane(
                                fields = metaFields,
                                keptMeta = keptMeta,
                                onToggleField = { key ->
                                    keptMeta = if (key in keptMeta) keptMeta - key else keptMeta + key
                                },
                                modifier = Modifier.weight(0.46f).fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            ReviewMediaPane(
                                stagedItems = stagedItems,
                                keptMedia = keptMedia,
                                onToggleMedia = { type ->
                                    keptMedia = if (type in keptMedia) keptMedia - type else keptMedia + type
                                },
                                scrollable = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ReviewMetadataPane(
                                fields = metaFields,
                                keptMeta = keptMeta,
                                onToggleField = { key ->
                                    keptMeta = if (key in keptMeta) keptMeta - key else keptMeta + key
                                },
                                scrollable = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Compact footer actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.scrape_review_summary_fmt, keptMedia.size, keptMeta.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onCancelAll,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(stringResource(R.string.scrape_review_cancel_all), style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onConfirm(keptMedia, keptMeta) },
                        enabled = anythingSelected,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.scrape_review_confirm_save), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewMediaPane(
    stagedItems: List<Pair<StagedScrapeMedia, Int>>,
    keptMedia: Set<String>,
    onToggleMedia: (String) -> Unit,
    scrollable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.primary, modifier = Modifier.size(17.dp))
            Text(
                text = stringResource(R.string.scrape_review_media_section),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        if (stagedItems.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerLow.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.scrape_review_empty_media),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            val content: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stagedItems.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { (staged, labelRes) ->
                                val kept = staged.mediaType in keptMedia
                                ReviewMediaCard(
                                    staged = staged,
                                    label = stringResource(labelRes),
                                    kept = kept,
                                    onToggle = { onToggleMedia(staged.mediaType) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            if (scrollable) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) { content() }
            } else {
                content()
            }
        }
    }
}

@Composable
private fun ReviewMediaCard(
    staged: StagedScrapeMedia,
    label: String,
    kept: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val isVideo = staged.mediaType == GameHubStorage.MEDIA_VIDEOS
    val isManual = staged.mediaType == GameHubStorage.MEDIA_MANUALS
    val isCover = staged.mediaType == GameHubStorage.MEDIA_COVERS ||
        staged.mediaType == GameHubStorage.MEDIA_BACKCOVERS ||
        staged.mediaType == GameHubStorage.MEDIA_3DBOXES

    Surface(
        shape = shape,
        color = colors.surfaceContainerLow.copy(alpha = if (kept) 0.85f else 0.42f),
        border = BorderStroke(
            width = if (kept) 1.25.dp else 1.dp,
            color = if (kept) colors.primary.copy(alpha = 0.40f) else colors.error.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onToggle)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isCover) 0.82f else 1.48f)
                    .background(colors.surfaceContainerHighest.copy(alpha = 0.65f))
            ) {
                if (isVideo || isManual) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isManual) Icons.Rounded.MenuBook else Icons.Rounded.Movie,
                            contentDescription = label,
                            tint = colors.primary,
                            modifier = Modifier.size(38.dp).alpha(if (kept) 1f else 0.35f)
                        )
                        if (isManual) {
                            Text(
                                text = "PDF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    RemoteOrLocalImage(
                        uriString = staged.previewUri,
                        contentDescription = label,
                        maxDimension = 420,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .alpha(if (kept) 1f else 0.28f)
                    )
                }
                if (!kept) {
                    Surface(
                        shape = CircleShape,
                        color = colors.errorContainer.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = stringResource(R.string.scrape_review_removed_tag),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (kept) colors.onSurface else colors.onSurfaceVariant,
                    textDecoration = if (kept) TextDecoration.None else TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (kept) Icons.Rounded.DeleteOutline else Icons.Rounded.Restore,
                        contentDescription = stringResource(
                            if (kept) R.string.scrape_review_remove_item else R.string.scrape_review_restore_item
                        ),
                        tint = if (kept) colors.error else colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewMetadataPane(
    fields: List<ReviewMetaField>,
    keptMeta: Set<String>,
    onToggleField: (String) -> Unit,
    scrollable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.TextFields, contentDescription = null, tint = colors.primary, modifier = Modifier.size(17.dp))
            Text(
                text = stringResource(R.string.scrape_review_metadata_section),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        if (fields.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerLow.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.scrape_review_empty_metadata),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else if (scrollable) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 6.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(fields, key = { it.key }) { field ->
                    ReviewMetadataRow(
                        field = field,
                        kept = field.key in keptMeta,
                        onToggle = { onToggleField(field.key) }
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fields.forEach { field ->
                    ReviewMetadataRow(
                        field = field,
                        kept = field.key in keptMeta,
                        onToggle = { onToggleField(field.key) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewMetadataRow(
    field: ReviewMetaField,
    kept: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = colors.surfaceContainerLow.copy(alpha = if (kept) 0.85f else 0.42f),
        border = BorderStroke(
            1.dp,
            if (kept) colors.outlineVariant.copy(alpha = 0.35f) else colors.error.copy(alpha = 0.30f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onToggle)
    ) {
        Row(
            verticalAlignment = if (field.multiline) Alignment.Top else Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f).alpha(if (kept) 1f else 0.48f)
            ) {
                Text(
                    text = stringResource(field.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
                Text(
                    text = field.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface,
                    textDecoration = if (kept) TextDecoration.None else TextDecoration.LineThrough,
                    maxLines = if (field.multiline) 6 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggle, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (kept) Icons.Rounded.DeleteOutline else Icons.Rounded.Restore,
                    contentDescription = stringResource(
                        if (kept) R.string.scrape_review_remove_item else R.string.scrape_review_restore_item
                    ),
                    tint = if (kept) colors.error else colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun SingleScrapeOverlaysHost(
    bottomInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val pendingReview by com.pocketlauncher.data.games.GameScraper.pendingReview.collectAsState()
    val pendingChoices by com.pocketlauncher.data.games.GameScraper.pendingChoices.collectAsState()
    val pendingRetry by com.pocketlauncher.data.games.GameScraper.pendingRetry.collectAsState()

    pendingReview?.let { review ->
        SingleScrapeReviewDialog(
            review = review,
            bottomInset = bottomInset,
            onConfirm = { keptMedia, keptMeta ->
                com.pocketlauncher.data.games.GameScraper.commitPendingReview(context, keptMedia, keptMeta)
            },
            onCancelAll = {
                com.pocketlauncher.data.games.GameScraper.cancelPendingReview()
            }
        )
    }

    pendingChoices?.let { choices ->
        SingleScrapeChoicesDialog(
            choices = choices,
            onPick = { candidate ->
                com.pocketlauncher.data.games.GameScraper.selectPendingChoice(context, candidate)
            },
            onEditQuery = {
                com.pocketlauncher.data.games.GameScraper.editQueryFromPendingChoices()
            },
            onDismiss = {
                com.pocketlauncher.data.games.GameScraper.dismissPendingChoices()
            }
        )
    }

    pendingRetry?.let { retry ->
        SingleScrapeRetryDialog(
            retry = retry,
            onDismiss = { com.pocketlauncher.data.games.GameScraper.dismissPendingRetry() },
            onRetry = { editedQuery ->
                com.pocketlauncher.data.games.GameScraper.launchSingleGameScrape(
                    context = context,
                    game = retry.game,
                    providerOverride = retry.providerOverride,
                    customQuery = editedQuery
                )
            }
        )
    }
}

@Composable
internal fun SingleScrapeChoicesDialog(
    choices: com.pocketlauncher.data.games.PendingSingleScrapeChoices,
    onPick: (com.pocketlauncher.data.games.ScrapeMatchCandidate) -> Unit,
    onEditQuery: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var focusedIndex by remember(choices.query, choices.candidates.size) { mutableIntStateOf(0) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    androidx.compose.runtime.LaunchedEffect(focusedIndex) {
        if (focusedIndex in choices.candidates.indices) {
            runCatching { listState.animateScrollToItem(focusedIndex) }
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
                if (focusedIndex > 0) focusedIndex--
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (focusedIndex < choices.candidates.lastIndex) focusedIndex++
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                choices.candidates.getOrNull(focusedIndex)?.let(onPick)
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    com.pocketlauncher.ui.components.CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 460.dp,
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
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.scrape_choices_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = stringResource(R.string.scrape_choices_subtitle, choices.candidates.size, choices.query),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                items(choices.candidates.size, key = { choices.candidates[it].id }) { idx ->
                    val item = choices.candidates[idx]
                    val focused = idx == focusedIndex
                    Surface(
                        onClick = {
                            focusedIndex = idx
                            onPick(item)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (focused) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerHigh,
                        border = if (focused) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceContainerHighest)
                            ) {
                                if (!item.previewCoverUrl.isNullOrBlank()) {
                                    RemoteOrLocalImage(
                                        uriString = item.previewCoverUrl,
                                        contentDescription = item.title,
                                        maxDimension = 128,
                                        contentScale = ContentScale.Crop,
                                        showPlaceholder = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(item.releaseYear?.takeIf { it.isNotBlank() }, item.provider).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        footer = {
            OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onEditQuery, shape = CircleShape) {
                Text(stringResource(R.string.scrape_choices_edit_query_btn))
            }
        }
    )
}

@Composable
internal fun SingleScrapeRetryDialog(
    retry: com.pocketlauncher.data.games.PendingSingleScrapeRetry,
    onDismiss: () -> Unit,
    onRetry: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var queryText by remember(retry.game.id, retry.lastQuery) { mutableStateOf(retry.lastQuery) }
    // focusZone: 0 = text field, 1 = cancel, 2 = retry
    var focusZone by remember { mutableIntStateOf(2) }
    val inputFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    fun submitRetry() {
        val clean = queryText.trim()
        if (clean.length < 2) return
        keyboardController?.hide()
        onRetry(clean)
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
                focusZone = 0
                runCatching { inputFocusRequester.requestFocus() }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (focusZone == 0) {
                    keyboardController?.hide()
                    focusZone = 2
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (focusZone == 2) focusZone = 1 else if (focusZone == 1) focusZone = 2
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (focusZone == 1) focusZone = 2 else if (focusZone == 2) focusZone = 1
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                when (focusZone) {
                    0 -> {
                        runCatching { inputFocusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                    1 -> {
                        keyboardController?.hide()
                        onDismiss()
                    }
                    2 -> submitRetry()
                }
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

    com.pocketlauncher.ui.components.CompactDialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        inlineOverlay = true,
        maxWidth = 420.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.secondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.scrape_retry_no_match_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface
                )
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.scrape_retry_no_match_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.scrape_retry_query_label)) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { submitRetry() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                )
            }
        },
        footer = {
            OutlinedButton(
                onClick = {
                    keyboardController?.hide()
                    onDismiss()
                },
                shape = CircleShape,
                border = if (focusZone == 1) {
                    BorderStroke(2.dp, colors.primary)
                } else {
                    BorderStroke(1.dp, colors.outlineVariant)
                }
            ) {
                Text(stringResource(android.R.string.cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { submitRetry() },
                enabled = queryText.trim().length >= 2,
                shape = CircleShape,
                border = if (focusZone == 2) BorderStroke(2.dp, colors.onSurface) else null
            ) {
                Text(stringResource(R.string.scrape_retry_confirm_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
