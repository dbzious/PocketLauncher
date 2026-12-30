package com.pocketlauncher.ui.games

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.CompactDialog
import com.pocketlauncher.ui.components.CompactDialogButton
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private sealed class EditMetaRow(val key: String) {
    data object TitleMode : EditMetaRow("title_mode")
    data object Rating : EditMetaRow("rating")
    data object Favorite : EditMetaRow("favorite")
    data object Beaten : EditMetaRow("beaten")
    data class MediaSlot(val mediaType: String, val labelRes: Int, val uri: String?) : EditMetaRow("media_$mediaType")
    data object VideoSlot : EditMetaRow("media_video")
    data class TextFieldSlot(val fieldKey: String, val labelRes: Int, val value: String) : EditMetaRow("text_$fieldKey")
    data object DeleteAll : EditMetaRow("delete_all")
}

@Composable
internal fun GameEditMetadataDialog(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val prefs by LauncherSettings.prefs.collectAsState()
    val preferMetadataByDefault = prefs.gameHubPreferMetadataTitles
    val libraryState by GameLibraryRepository.state.collectAsState()
    val raSummaries by RetroAchievementsService.summariesByGameId.collectAsState()
    val liveGame = libraryState.games.firstOrNull { it.id == game.id } ?: game
    val isBeatenNow = liveGame.isBeaten(raSummaries[liveGame.id])

    var pendingGalleryMediaType by remember { mutableStateOf<String?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val mediaType = pendingGalleryMediaType
        pendingGalleryMediaType = null
        if (uri != null && mediaType != null) {
            scope.launch {
                val updated = GameLibraryRepository.replaceGameMediaFromUri(context, liveGame, mediaType, uri)
                Toast.makeText(
                    context,
                    context.getString(
                        if (updated != null) R.string.pocket_hub_edit_meta_image_updated
                        else R.string.pocket_hub_edit_meta_image_failed
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun applyEdit(transform: (GameEntry) -> GameEntry) {
        val next = transform(liveGame)
        GameLibraryRepository.persistGameMetadataEdit(context, next)
    }

    fun adjustRating(deltaStars: Float) {
        val curStars = liveGame.rating?.let { r -> if (r <= 1f) r * 5f else r.coerceAtMost(5f) } ?: 0f
        val snapped = (kotlin.math.round((curStars + deltaStars) * 2f) / 2f).coerceIn(0f, 5f)
        val normalized = if (snapped <= 0f) null else (snapped / 5f).coerceIn(0f, 1f)
        applyEdit { it.copy(rating = normalized) }
    }

    fun deleteMediaSlot(mediaType: String, uri: String?) {
        scope.launch {
            withContext(Dispatchers.IO) { GameHubStorage.deleteMediaFile(context, uri) }
            GameArtCache.clear()
            applyEdit { g ->
                when (mediaType) {
                    GameHubStorage.MEDIA_COVERS -> g.copy(coverUri = null)
                    GameHubStorage.MEDIA_BACKCOVERS -> g.copy(backcoverUri = null)
                    GameHubStorage.MEDIA_3DBOXES -> g.copy(box3dUri = null)
                    GameHubStorage.MEDIA_MIXIMAGES -> g.copy(miximageUri = null)
                    GameHubStorage.MEDIA_SCREENSHOTS -> g.copy(screenshotUri = null)
                    GameHubStorage.MEDIA_TITLESCREENS -> g.copy(titlescreenUri = null)
                    GameHubStorage.MEDIA_FANART -> g.copy(fanartUri = null)
                    GameHubStorage.MEDIA_MARQUEES -> g.copy(marqueeUri = null)
                    GameHubStorage.MEDIA_PHYSICAL -> g.copy(physicalMediaUri = null)
                    GameHubStorage.MEDIA_MANUALS -> g.copy(manualUri = null)
                    GameHubStorage.MEDIA_VIDEOS -> {
                        GameLibraryRepository.setCompanionVideoUri(null)
                        g.copy(videoUri = null)
                    }
                    else -> g
                }
            }
        }
    }

    fun deleteAllMetadata() {
        scope.launch {
            withContext(Dispatchers.IO) {
                listOf(
                    liveGame.coverUri,
                    liveGame.backcoverUri,
                    liveGame.screenshotUri,
                    liveGame.fanartUri,
                    liveGame.marqueeUri,
                    liveGame.titlescreenUri,
                    liveGame.physicalMediaUri,
                    liveGame.box3dUri,
                    liveGame.miximageUri,
                    liveGame.videoUri,
                    liveGame.manualUri
                ).forEach { GameHubStorage.deleteMediaFile(context, it) }
            }
            GameArtCache.clear()
            GameLibraryRepository.setCompanionVideoUri(null)
            val fallbackTitle = GameLibraryUtils.resolveEffectiveTitle(
                systemId = liveGame.systemId,
                rawTitle = liveGame.title,
                fileName = liveGame.fileName,
                scrapedTitle = null,
                useFileNameOverride = liveGame.useFileNameAsTitle,
                preferMetadataByDefault = preferMetadataByDefault
            )
            applyEdit { g ->
                g.copy(
                    cleanTitle = fallbackTitle,
                    scrapedTitle = null,
                    coverUri = null,
                    backcoverUri = null,
                    screenshotUri = null,
                    fanartUri = null,
                    marqueeUri = null,
                    titlescreenUri = null,
                    physicalMediaUri = null,
                    box3dUri = null,
                    miximageUri = null,
                    videoUri = null,
                    manualUri = null,
                    description = null,
                    developer = null,
                    publisher = null,
                    genre = null,
                    releaseYear = null,
                    players = null,
                    rating = null
                )
            }
            confirmDeleteAll = false
            Toast.makeText(
                context,
                context.getString(R.string.pocket_hub_edit_meta_deleted_all),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val rows = remember(liveGame) {
        buildList<EditMetaRow> {
            add(EditMetaRow.TitleMode)
            add(EditMetaRow.Rating)
            add(EditMetaRow.Favorite)
            add(EditMetaRow.Beaten)
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_COVERS, R.string.pocket_hub_scrape_opt_covers, liveGame.coverUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_BACKCOVERS, R.string.pocket_hub_scrape_opt_backcovers, liveGame.backcoverUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_3DBOXES, R.string.pocket_hub_scrape_opt_3dboxes, liveGame.box3dUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_MIXIMAGES, R.string.pocket_hub_scrape_opt_miximages, liveGame.miximageUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_SCREENSHOTS, R.string.pocket_hub_scrape_opt_screenshots, liveGame.screenshotUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_TITLESCREENS, R.string.pocket_hub_scrape_opt_titlescreens, liveGame.titlescreenUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_FANART, R.string.pocket_hub_scrape_opt_fanart, liveGame.fanartUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_MARQUEES, R.string.pocket_hub_scrape_opt_marquees, liveGame.marqueeUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_PHYSICAL, R.string.pocket_hub_scrape_opt_physical, liveGame.physicalMediaUri))
            add(EditMetaRow.MediaSlot(GameHubStorage.MEDIA_MANUALS, R.string.pocket_hub_scrape_opt_manuals, liveGame.manualUri))
            if (!liveGame.videoUri.isNullOrBlank()) {
                add(EditMetaRow.VideoSlot)
            }
            liveGame.description?.takeIf { it.isNotBlank() }?.let {
                add(EditMetaRow.TextFieldSlot("description", R.string.pocket_hub_edit_meta_field_description, it))
            }
            liveGame.genre?.takeIf { it.isNotBlank() }?.let {
                add(EditMetaRow.TextFieldSlot("genre", R.string.pocket_hub_filter_genre_label, it))
            }
            liveGame.releaseYear?.takeIf { it.isNotBlank() }?.let {
                add(EditMetaRow.TextFieldSlot("year", R.string.pocket_hub_edit_meta_field_year, it))
            }
            liveGame.developer?.takeIf { it.isNotBlank() }?.let {
                add(EditMetaRow.TextFieldSlot("developer", R.string.pocket_hub_edit_meta_field_developer, it))
            }
            liveGame.publisher?.takeIf { it.isNotBlank() }?.let {
                add(EditMetaRow.TextFieldSlot("publisher", R.string.pocket_hub_edit_meta_field_publisher, it))
            }
            liveGame.players?.takeIf { it.isNotBlank() }?.let {
                add(EditMetaRow.TextFieldSlot("players", R.string.pocket_hub_filter_players_label, it))
            }
            add(EditMetaRow.DeleteAll)
        }
    }

    var focusedIdx by remember { mutableIntStateOf(0) }
    val safeFocus = focusedIdx.coerceIn(0, (rows.lastIndex).coerceAtLeast(0))
    val listState = rememberLazyListState()
    LaunchedEffect(safeFocus) {
        if (rows.isNotEmpty()) listState.animateScrollToItem(safeFocus)
    }

    val titleModeOrder = remember { listOf<Boolean?>(null, false, true) }

    fun setTitleModeOverride(override: Boolean?) {
        val nextTitle = GameLibraryUtils.resolveEffectiveTitle(
            systemId = liveGame.systemId,
            rawTitle = liveGame.title,
            fileName = liveGame.fileName,
            scrapedTitle = liveGame.scrapedTitle,
            useFileNameOverride = override,
            preferMetadataByDefault = preferMetadataByDefault
        )
        applyEdit { it.copy(useFileNameAsTitle = override, cleanTitle = nextTitle) }
    }

    fun stepTitleMode(delta: Int) {
        val curIdx = titleModeOrder.indexOf(liveGame.useFileNameAsTitle).coerceAtLeast(0)
        val nextIdx = (curIdx + delta + titleModeOrder.size) % titleModeOrder.size
        setTitleModeOverride(titleModeOrder[nextIdx])
    }

    fun activateRow(row: EditMetaRow) {
        when (row) {
            EditMetaRow.TitleMode -> stepTitleMode(1)
            EditMetaRow.Rating -> adjustRating(0.5f)
            EditMetaRow.Favorite -> applyEdit { it.copy(isFavorite = !it.isFavorite) }
            EditMetaRow.Beaten -> applyEdit { it.copy(manualBeaten = !isBeatenNow) }
            is EditMetaRow.MediaSlot -> {
                pendingGalleryMediaType = row.mediaType
                val mime = if (row.mediaType == GameHubStorage.MEDIA_MANUALS) arrayOf("application/pdf") else arrayOf("image/*")
                galleryPicker.launch(mime)
            }
            EditMetaRow.VideoSlot -> deleteMediaSlot(GameHubStorage.MEDIA_VIDEOS, liveGame.videoUri)
            is EditMetaRow.TextFieldSlot -> applyEdit { g ->
                when (row.fieldKey) {
                    "description" -> g.copy(description = null)
                    "genre" -> g.copy(genre = null)
                    "year" -> g.copy(releaseYear = null)
                    "developer" -> g.copy(developer = null)
                    "publisher" -> g.copy(publisher = null)
                    "players" -> g.copy(players = null)
                    else -> g
                }
            }
            EditMetaRow.DeleteAll -> {
                if (confirmDeleteAll) deleteAllMetadata() else confirmDeleteAll = true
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
                if (safeFocus > 0) {
                    focusedIdx = safeFocus - 1
                    confirmDeleteAll = false
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (safeFocus < rows.lastIndex) {
                    focusedIdx = safeFocus + 1
                    confirmDeleteAll = false
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                when (rows.getOrNull(safeFocus)) {
                    EditMetaRow.TitleMode -> stepTitleMode(-1)
                    EditMetaRow.Rating -> adjustRating(-0.5f)
                    else -> Unit
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                when (rows.getOrNull(safeFocus)) {
                    EditMetaRow.TitleMode -> stepTitleMode(1)
                    EditMetaRow.Rating -> adjustRating(0.5f)
                    else -> Unit
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                rows.getOrNull(safeFocus)?.let(::activateRow)
                true
            }
            GamepadAction.BACK -> {
                onDismiss()
                true
            }
            else -> true
        }
    }

    CompactDialog(
        onDismissRequest = onDismiss,
        inlineOverlay = true,
        maxWidth = 360.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.pocket_hub_edit_metadata_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = liveGame.fileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        content = {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 330.dp)
                    .verticalFade(listState)
            ) {
                itemsIndexed(rows, key = { _, r -> r.key }) { idx, row ->
                    val focused = idx == safeFocus
                    val rowBg = if (focused) colors.secondaryContainer else Color.Transparent
                    val rowFg = if (focused) colors.onSecondaryContainer else colors.onSurface
                    val subFg = if (focused) colors.onSecondaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant

                    when (row) {
                        EditMetaRow.TitleMode -> {
                            val previewTitle = liveGame.resolvedCleanTitle(preferMetadataByDefault)
                            val options = listOf(
                                Triple<Boolean?, Int, String?>(
                                    null,
                                    R.string.pocket_hub_edit_meta_title_default,
                                    null
                                ),
                                Triple(false, R.string.pocket_hub_edit_meta_title_metadata, null),
                                Triple(true, R.string.pocket_hub_edit_meta_title_file, null)
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; stepTitleMode(1) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Title, contentDescription = null, tint = rowFg, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.pocket_hub_edit_meta_title_source),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = rowFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = previewTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = subFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    options.forEach { (overrideValue, labelRes, _) ->
                                        val selected = liveGame.useFileNameAsTitle == overrideValue
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                                            border = if (selected) BorderStroke(1.2.dp, colors.primary) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    focusedIdx = idx
                                                    setTitleModeOverride(overrideValue)
                                                }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(labelRes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EditMetaRow.Rating -> {
                            val stars = liveGame.rating?.let { r -> if (r <= 1f) r * 5f else r.coerceAtMost(5f) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; adjustRating(0.5f) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.pocket_hub_edit_meta_rating),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = rowFg
                                    )
                                    Text(
                                        text = stars?.let { String.format(Locale.US, "★ %.1f / 5.0", it) }
                                            ?: stringResource(R.string.pocket_hub_edit_meta_none),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subFg
                                    )
                                }
                                IconButton(onClick = { focusedIdx = idx; adjustRating(-0.5f) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = rowFg, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { focusedIdx = idx; adjustRating(0.5f) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = rowFg, modifier = Modifier.size(18.dp))
                                }
                                if (liveGame.rating != null) {
                                    IconButton(
                                        onClick = { focusedIdx = idx; applyEdit { it.copy(rating = null) } },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        EditMetaRow.Favorite -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; activateRow(row) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = rowFg, modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(R.string.pocket_hub_filter_favorites),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = rowFg,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(checked = liveGame.isFavorite, onCheckedChange = { focusedIdx = idx; activateRow(row) })
                            }
                        }

                        EditMetaRow.Beaten -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; activateRow(row) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(R.string.pocket_hub_filter_completed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = rowFg,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(checked = isBeatenNow, onCheckedChange = { focusedIdx = idx; activateRow(row) })
                            }
                        }

                        is EditMetaRow.MediaSlot -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; activateRow(row) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceContainerHigh)
                                ) {
                                    if (!row.uri.isNullOrBlank()) {
                                        RemoteOrLocalImage(
                                            uriString = row.uri,
                                            contentDescription = null,
                                            maxDimension = 128,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(row.labelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = rowFg,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stringResource(
                                            if (!row.uri.isNullOrBlank()) R.string.pocket_hub_edit_meta_tap_replace
                                            else R.string.pocket_hub_edit_meta_tap_pick
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subFg,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = { focusedIdx = idx; activateRow(row) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                }
                                if (!row.uri.isNullOrBlank()) {
                                    IconButton(
                                        onClick = { focusedIdx = idx; deleteMediaSlot(row.mediaType, row.uri) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        EditMetaRow.VideoSlot -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; activateRow(row) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.pocket_hub_scrape_opt_videos),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = rowFg
                                    )
                                    Text(
                                        text = stringResource(R.string.pocket_hub_edit_meta_remove_video),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subFg
                                    )
                                }
                                IconButton(onClick = { focusedIdx = idx; activateRow(row) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        is EditMetaRow.TextFieldSlot -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .clickable { focusedIdx = idx; activateRow(row) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(row.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = rowFg
                                    )
                                    Text(
                                        text = row.value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { focusedIdx = idx; activateRow(row) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        EditMetaRow.DeleteAll -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                Button(
                                    onClick = { focusedIdx = idx; activateRow(row) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.error,
                                        contentColor = colors.onError
                                    ),
                                    border = if (focused) BorderStroke(2.dp, colors.onSurface) else null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            if (confirmDeleteAll) R.string.pocket_hub_edit_meta_delete_all_confirm
                                            else R.string.pocket_hub_edit_meta_delete_all
                                        ),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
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
