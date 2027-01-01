package com.pocketlauncher.ui.games

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.games.GameEntry
import com.pocketlauncher.data.games.GameHubStorage
import com.pocketlauncher.data.games.GameLibraryRepository
import com.pocketlauncher.data.games.GameLibraryUtils
import com.pocketlauncher.data.games.GameSystem
import com.pocketlauncher.data.games.RetroAchievementsService
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint
import com.pocketlauncher.ui.components.LocalInlineModalScrimCounter
import com.pocketlauncher.ui.components.drawerSurfaceColor
import com.pocketlauncher.ui.components.etchedGlass
import com.pocketlauncher.ui.components.verticalFade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class EditMetaPane { MEDIA, INFO }

private data class EditMediaEntry(
    val mediaType: String,
    val labelRes: Int,
    val uri: String?,
    val isVideo: Boolean = false
)

private sealed class EditInfoRow(val key: String) {
    data object TitleMode : EditInfoRow("title_mode")
    data object Rating : EditInfoRow("rating")
    data object Favorite : EditInfoRow("favorite")
    data object Beaten : EditInfoRow("beaten")
    data class TextFieldSlot(
        val fieldKey: String,
        val labelRes: Int,
        val icon: ImageVector,
        val value: String?,
        val multiLine: Boolean = false
    ) : EditInfoRow("text_$fieldKey")
    data object DeleteAll : EditInfoRow("delete_all")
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
    val systemInfo = remember(liveGame.systemId) { GameSystem.fromId(liveGame.systemId) }

    // Register with Activity-level inset scrim so the dim covers the status bar edge-to-edge
    val scrimCounter = LocalInlineModalScrimCounter.current
    DisposableEffect(scrimCounter) {
        scrimCounter?.let { it.intValue += 1 }
        onDispose { scrimCounter?.let { it.intValue = (it.intValue - 1).coerceAtLeast(0) } }
    }

    var activePane by remember { mutableStateOf(EditMetaPane.MEDIA) }
    var mediaFocusIdx by remember { mutableIntStateOf(0) }
    var mediaSubFocus by remember { mutableIntStateOf(0) } // 0 = pick/replace, 1 = delete
    var infoFocusIdx by remember { mutableIntStateOf(0) }
    var infoSubFocus by remember { mutableIntStateOf(0) } // 0 = edit, 1 = clear
    var pendingGalleryMediaType by remember { mutableStateOf<String?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var editingTextField by remember { mutableStateOf<EditInfoRow.TextFieldSlot?>(null) }
    var textDraft by remember { mutableStateOf("") }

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
        GameLibraryRepository.persistGameMetadataEdit(context, transform(liveGame))
    }

    fun adjustRating(deltaStars: Float) {
        val curStars = liveGame.rating?.let { r -> if (r <= 1f) r * 5f else r.coerceAtMost(5f) } ?: 0f
        val snapped = (kotlin.math.round((curStars + deltaStars) * 2f) / 2f).coerceIn(0f, 5f)
        val normalized = if (snapped <= 0f) null else (snapped / 5f).coerceIn(0f, 1f)
        applyEdit { it.copy(rating = normalized) }
    }

    fun updateTextField(fieldKey: String, rawValue: String?) {
        val clean = rawValue?.trim()?.takeIf { it.isNotBlank() }
        applyEdit { g ->
            when (fieldKey) {
                "title" -> {
                    val resolved = GameLibraryUtils.resolveEffectiveTitle(
                        systemId = g.systemId,
                        rawTitle = g.title,
                        fileName = g.fileName,
                        scrapedTitle = clean,
                        useFileNameOverride = g.useFileNameAsTitle,
                        preferMetadataByDefault = preferMetadataByDefault
                    )
                    g.copy(scrapedTitle = clean, cleanTitle = resolved)
                }
                "description" -> g.copy(description = clean)
                "genre" -> g.copy(genre = clean)
                "year" -> g.copy(releaseYear = clean)
                "developer" -> g.copy(developer = clean)
                "publisher" -> g.copy(publisher = clean)
                "players" -> g.copy(players = clean)
                else -> g
            }
        }
    }

    fun deleteMediaSlot(mediaType: String, uri: String?) {
        scope.launch {
            withContext(Dispatchers.IO) { GameHubStorage.deleteMediaFile(context, uri) }
            GameArtCache.evictUri(uri)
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
                    liveGame.coverUri, liveGame.backcoverUri, liveGame.screenshotUri, liveGame.fanartUri,
                    liveGame.marqueeUri, liveGame.titlescreenUri, liveGame.physicalMediaUri, liveGame.box3dUri,
                    liveGame.miximageUri, liveGame.videoUri, liveGame.manualUri
                ).forEach { GameHubStorage.deleteMediaFile(context, it) }
            }
            GameArtCache.evictForGame(liveGame)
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
                    cleanTitle = fallbackTitle, scrapedTitle = null,
                    coverUri = null, backcoverUri = null, screenshotUri = null, fanartUri = null,
                    marqueeUri = null, titlescreenUri = null, physicalMediaUri = null,
                    box3dUri = null, miximageUri = null, videoUri = null, manualUri = null,
                    description = null, developer = null, publisher = null,
                    genre = null, releaseYear = null, players = null, rating = null
                )
            }
            confirmDeleteAll = false
            Toast.makeText(context, context.getString(R.string.pocket_hub_edit_meta_deleted_all), Toast.LENGTH_SHORT).show()
        }
    }

    val mediaItems = remember(liveGame) {
        buildList {
            add(EditMediaEntry(GameHubStorage.MEDIA_COVERS, R.string.pocket_hub_scrape_opt_covers, liveGame.coverUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_BACKCOVERS, R.string.pocket_hub_scrape_opt_backcovers, liveGame.backcoverUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_3DBOXES, R.string.pocket_hub_scrape_opt_3dboxes, liveGame.box3dUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_MIXIMAGES, R.string.pocket_hub_scrape_opt_miximages, liveGame.miximageUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_SCREENSHOTS, R.string.pocket_hub_scrape_opt_screenshots, liveGame.screenshotUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_TITLESCREENS, R.string.pocket_hub_scrape_opt_titlescreens, liveGame.titlescreenUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_FANART, R.string.pocket_hub_scrape_opt_fanart, liveGame.fanartUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_MARQUEES, R.string.pocket_hub_scrape_opt_marquees, liveGame.marqueeUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_PHYSICAL, R.string.pocket_hub_scrape_opt_physical, liveGame.physicalMediaUri))
            add(EditMediaEntry(GameHubStorage.MEDIA_MANUALS, R.string.pocket_hub_scrape_opt_manuals, liveGame.manualUri))
            if (!liveGame.videoUri.isNullOrBlank()) {
                add(EditMediaEntry(GameHubStorage.MEDIA_VIDEOS, R.string.pocket_hub_scrape_opt_videos, liveGame.videoUri, isVideo = true))
            }
        }
    }

    val infoRows = remember(liveGame) {
        listOf(
            EditInfoRow.TitleMode,
            EditInfoRow.TextFieldSlot("title", R.string.pocket_hub_edit_meta_field_title, Icons.Rounded.Title, liveGame.scrapedTitle ?: liveGame.cleanTitle),
            EditInfoRow.Rating,
            EditInfoRow.Favorite,
            EditInfoRow.Beaten,
            EditInfoRow.TextFieldSlot("description", R.string.pocket_hub_edit_meta_field_description, Icons.Rounded.Description, liveGame.description, multiLine = true),
            EditInfoRow.TextFieldSlot("genre", R.string.pocket_hub_filter_genre_label, Icons.Rounded.Category, liveGame.genre),
            EditInfoRow.TextFieldSlot("year", R.string.pocket_hub_edit_meta_field_year, Icons.Rounded.CalendarToday, liveGame.releaseYear),
            EditInfoRow.TextFieldSlot("developer", R.string.pocket_hub_edit_meta_field_developer, Icons.Rounded.Code, liveGame.developer),
            EditInfoRow.TextFieldSlot("publisher", R.string.pocket_hub_edit_meta_field_publisher, Icons.Rounded.Business, liveGame.publisher),
            EditInfoRow.TextFieldSlot("players", R.string.pocket_hub_filter_players_label, Icons.Rounded.Group, liveGame.players),
            EditInfoRow.DeleteAll
        )
    }

    val safeMediaFocus = mediaFocusIdx.coerceIn(0, (mediaItems.lastIndex).coerceAtLeast(0))
    val safeInfoFocus = infoFocusIdx.coerceIn(0, (infoRows.lastIndex).coerceAtLeast(0))
    val mediaListState = rememberLazyListState()
    val infoListState = rememberLazyListState()

    LaunchedEffect(activePane, safeMediaFocus) {
        if (activePane == EditMetaPane.MEDIA && mediaItems.isNotEmpty()) {
            val rowIdx = safeMediaFocus / 2
            scrollWithFadeClearance(mediaListState, rowIdx)
        }
    }
    LaunchedEffect(activePane, safeInfoFocus) {
        if (activePane == EditMetaPane.INFO && infoRows.isNotEmpty()) {
            scrollWithFadeClearance(infoListState, safeInfoFocus)
        }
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
        setTitleModeOverride(titleModeOrder[(curIdx + delta + titleModeOrder.size) % titleModeOrder.size])
    }
    fun pickMedia(entry: EditMediaEntry) {
        if (entry.isVideo) {
            deleteMediaSlot(entry.mediaType, entry.uri)
        } else {
            pendingGalleryMediaType = entry.mediaType
            val mime = if (entry.mediaType == GameHubStorage.MEDIA_MANUALS) arrayOf("application/pdf") else arrayOf("image/*")
            galleryPicker.launch(mime)
        }
    }
    fun openTextEditor(slot: EditInfoRow.TextFieldSlot) {
        textDraft = slot.value.orEmpty()
        editingTextField = slot
    }
    fun activateInfoRow(row: EditInfoRow, subFocus: Int = 0) {
        when (row) {
            EditInfoRow.TitleMode -> stepTitleMode(1)
            EditInfoRow.Rating -> adjustRating(0.5f)
            EditInfoRow.Favorite -> applyEdit { it.copy(isFavorite = !it.isFavorite) }
            EditInfoRow.Beaten -> applyEdit { it.copy(manualBeaten = !isBeatenNow) }
            is EditInfoRow.TextFieldSlot -> {
                if (subFocus == 1 && !row.value.isNullOrBlank()) {
                    updateTextField(row.fieldKey, null)
                    infoSubFocus = 0
                } else {
                    openTextEditor(row)
                }
            }
            EditInfoRow.DeleteAll -> if (confirmDeleteAll) deleteAllMetadata() else confirmDeleteAll = true
        }
    }

    RegisterHubModalGamepad(
        hints = remember {
            listOf(
                GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate),
                GamepadHint(GamepadAction.PREV_PAGE, R.string.pocket_hub_edit_meta_tab_media),
                GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select),
                GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_close)
            )
        }
    ) { action ->
        when (action) {
            GamepadAction.PREV_PAGE -> { activePane = EditMetaPane.MEDIA; confirmDeleteAll = false; true }
            GamepadAction.NEXT_PAGE -> { activePane = EditMetaPane.INFO; confirmDeleteAll = false; true }
            GamepadAction.DPAD_UP -> {
                if (activePane == EditMetaPane.MEDIA) {
                    if (safeMediaFocus >= 2) { mediaFocusIdx = safeMediaFocus - 2; mediaSubFocus = 0 }
                } else {
                    if (safeInfoFocus > 0) { infoFocusIdx = safeInfoFocus - 1; infoSubFocus = 0; confirmDeleteAll = false }
                }
                true
            }
            GamepadAction.DPAD_DOWN -> {
                if (activePane == EditMetaPane.MEDIA) {
                    val next = (safeMediaFocus + 2).coerceAtMost(mediaItems.lastIndex)
                    if (next != safeMediaFocus) { mediaFocusIdx = next; mediaSubFocus = 0 }
                } else {
                    if (safeInfoFocus < infoRows.lastIndex) { infoFocusIdx = safeInfoFocus + 1; infoSubFocus = 0; confirmDeleteAll = false }
                }
                true
            }
            GamepadAction.DPAD_LEFT -> {
                if (activePane == EditMetaPane.MEDIA) {
                    val cur = mediaItems.getOrNull(safeMediaFocus)
                    if (mediaSubFocus == 1 && cur != null && !cur.isVideo) {
                        mediaSubFocus = 0
                    } else if (safeMediaFocus % 2 == 1) {
                        mediaFocusIdx = safeMediaFocus - 1
                        val prev = mediaItems.getOrNull(mediaFocusIdx)
                        mediaSubFocus = if (prev != null && !prev.uri.isNullOrBlank() && !prev.isVideo) 1 else 0
                    }
                } else {
                    when (infoRows.getOrNull(safeInfoFocus)) {
                        EditInfoRow.TitleMode -> stepTitleMode(-1)
                        EditInfoRow.Rating -> adjustRating(-0.5f)
                        is EditInfoRow.TextFieldSlot -> {
                            if (infoSubFocus > 0) infoSubFocus = 0
                            else activePane = EditMetaPane.MEDIA
                        }
                        else -> activePane = EditMetaPane.MEDIA
                    }
                }
                true
            }
            GamepadAction.DPAD_RIGHT -> {
                if (activePane == EditMetaPane.MEDIA) {
                    val cur = mediaItems.getOrNull(safeMediaFocus)
                    if (mediaSubFocus == 0 && cur != null && !cur.uri.isNullOrBlank() && !cur.isVideo) {
                        mediaSubFocus = 1
                    } else if (safeMediaFocus % 2 == 0 && safeMediaFocus + 1 <= mediaItems.lastIndex) {
                        mediaFocusIdx = safeMediaFocus + 1
                        mediaSubFocus = 0
                    } else {
                        activePane = EditMetaPane.INFO
                    }
                } else {
                    when (val r = infoRows.getOrNull(safeInfoFocus)) {
                        EditInfoRow.TitleMode -> stepTitleMode(1)
                        EditInfoRow.Rating -> adjustRating(0.5f)
                        is EditInfoRow.TextFieldSlot -> if (!r.value.isNullOrBlank()) infoSubFocus = 1
                        else -> Unit
                    }
                }
                true
            }
            GamepadAction.ACTIVATE_PRIMARY -> {
                if (activePane == EditMetaPane.MEDIA) {
                    mediaItems.getOrNull(safeMediaFocus)?.let { entry ->
                        if (entry.isVideo || (mediaSubFocus == 1 && !entry.uri.isNullOrBlank())) {
                            deleteMediaSlot(entry.mediaType, entry.uri)
                            mediaSubFocus = 0
                        } else {
                            pickMedia(entry)
                        }
                    }
                } else {
                    infoRows.getOrNull(safeInfoFocus)?.let { activateInfoRow(it, infoSubFocus) }
                }
                true
            }
            GamepadAction.BACK -> { onDismiss(); true }
            else -> true
        }
    }

    BackHandler(enabled = editingTextField == null) { onDismiss() }

    val mediaCount = remember(mediaItems) { mediaItems.count { !it.uri.isNullOrBlank() } }
    val sheetTint = drawerSurfaceColor(0.12f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(60f)
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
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
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pocket_hub_edit_metadata_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${liveGame.cleanTitle} · ${systemInfo?.displayName ?: liveGame.systemId.uppercase(Locale.ROOT)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Body: 2-column wide split on landscape handhelds, tabbed on narrow screens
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
                            EditMediaGalleryPane(
                                mediaItems = mediaItems,
                                mediaCount = mediaCount,
                                isPaneActive = activePane == EditMetaPane.MEDIA,
                                focusedIdx = safeMediaFocus,
                                subFocus = mediaSubFocus,
                                listState = mediaListState,
                                onActivatePane = { activePane = EditMetaPane.MEDIA },
                                onPick = { idx, entry ->
                                    activePane = EditMetaPane.MEDIA
                                    mediaFocusIdx = idx
                                    mediaSubFocus = 0
                                    pickMedia(entry)
                                },
                                onDelete = { idx, entry ->
                                    activePane = EditMetaPane.MEDIA
                                    mediaFocusIdx = idx
                                    mediaSubFocus = 0
                                    deleteMediaSlot(entry.mediaType, entry.uri)
                                },
                                modifier = Modifier.weight(0.54f).fillMaxHeight()
                            )
                            EditMetadataInfoPane(
                                liveGame = liveGame,
                                preferMetadataByDefault = preferMetadataByDefault,
                                isBeatenNow = isBeatenNow,
                                confirmDeleteAll = confirmDeleteAll,
                                rows = infoRows,
                                isPaneActive = activePane == EditMetaPane.INFO,
                                focusedIdx = safeInfoFocus,
                                subFocus = infoSubFocus,
                                listState = infoListState,
                                onActivatePane = { activePane = EditMetaPane.INFO },
                                onSelectTitleMode = { idx, override ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; setTitleModeOverride(override)
                                },
                                onAdjustRating = { idx, delta ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; adjustRating(delta)
                                },
                                onClearRating = { idx ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; applyEdit { it.copy(rating = null) }
                                },
                                onToggleRow = { idx, row ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; activateInfoRow(row)
                                },
                                onEditText = { idx, slot ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; infoSubFocus = 0; openTextEditor(slot)
                                },
                                onClearText = { idx, slot ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; infoSubFocus = 0; updateTextField(slot.fieldKey, null)
                                },
                                onDeleteAll = { idx ->
                                    activePane = EditMetaPane.INFO; infoFocusIdx = idx; activateInfoRow(EditInfoRow.DeleteAll)
                                },
                                modifier = Modifier.weight(0.46f).fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                EditPaneSwitchPill(
                                    label = "${stringResource(R.string.pocket_hub_edit_meta_tab_media)} ($mediaCount)",
                                    icon = Icons.Rounded.Image,
                                    badge = "L1",
                                    selected = activePane == EditMetaPane.MEDIA,
                                    onClick = { activePane = EditMetaPane.MEDIA },
                                    modifier = Modifier.weight(1f)
                                )
                                EditPaneSwitchPill(
                                    label = stringResource(R.string.pocket_hub_edit_meta_tab_info),
                                    icon = Icons.Rounded.Info,
                                    badge = "R1",
                                    selected = activePane == EditMetaPane.INFO,
                                    onClick = { activePane = EditMetaPane.INFO },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (activePane == EditMetaPane.MEDIA) {
                                EditMediaGalleryPane(
                                    mediaItems = mediaItems,
                                    mediaCount = mediaCount,
                                    isPaneActive = true,
                                    focusedIdx = safeMediaFocus,
                                    subFocus = mediaSubFocus,
                                    listState = mediaListState,
                                    onActivatePane = {},
                                    onPick = { idx, entry -> mediaFocusIdx = idx; mediaSubFocus = 0; pickMedia(entry) },
                                    onDelete = { idx, entry -> mediaFocusIdx = idx; mediaSubFocus = 0; deleteMediaSlot(entry.mediaType, entry.uri) },
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                )
                            } else {
                                EditMetadataInfoPane(
                                    liveGame = liveGame,
                                    preferMetadataByDefault = preferMetadataByDefault,
                                    isBeatenNow = isBeatenNow,
                                    confirmDeleteAll = confirmDeleteAll,
                                    rows = infoRows,
                                    isPaneActive = true,
                                    focusedIdx = safeInfoFocus,
                                    subFocus = infoSubFocus,
                                    listState = infoListState,
                                    onActivatePane = {},
                                    onSelectTitleMode = { idx, override -> infoFocusIdx = idx; setTitleModeOverride(override) },
                                    onAdjustRating = { idx, delta -> infoFocusIdx = idx; adjustRating(delta) },
                                    onClearRating = { idx -> infoFocusIdx = idx; applyEdit { it.copy(rating = null) } },
                                    onToggleRow = { idx, row -> infoFocusIdx = idx; activateInfoRow(row) },
                                    onEditText = { idx, slot -> infoFocusIdx = idx; infoSubFocus = 0; openTextEditor(slot) },
                                    onClearText = { idx, slot -> infoFocusIdx = idx; infoSubFocus = 0; updateTextField(slot.fieldKey, null) },
                                    onDeleteAll = { idx -> infoFocusIdx = idx; activateInfoRow(EditInfoRow.DeleteAll) },
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Compact footer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveGame.fileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(stringResource(R.string.action_close), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    editingTextField?.let { slot ->
        val fieldLabel = stringResource(slot.labelRes)
        HubFormDialog(
            title = stringResource(R.string.pocket_hub_edit_meta_edit_field_title, fieldLabel),
            subtitle = liveGame.cleanTitle,
            headerIcon = slot.icon,
            maxWidth = 500.dp,
            onDismiss = { editingTextField = null },
            onConfirm = {
                updateTextField(slot.fieldKey, textDraft)
                editingTextField = null
            }
        ) {
            OutlinedTextField(
                value = textDraft,
                onValueChange = { textDraft = it },
                label = { Text(fieldLabel) },
                singleLine = !slot.multiLine,
                minLines = if (slot.multiLine) 3 else 1,
                maxLines = if (slot.multiLine) 6 else 1,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private suspend fun scrollWithFadeClearance(listState: LazyListState, targetIndex: Int) {
    if (targetIndex <= 0) {
        listState.animateScrollToItem(0, 0)
        return
    }
    val info = listState.layoutInfo
    val viewportH = info.viewportSize.height
    val topClearance = (viewportH * 0.22f).toInt().coerceAtLeast(64)
    val bottomClearance = (viewportH * 0.78f).toInt().coerceAtLeast(topClearance + 56)
    val visible = info.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    val needsScroll = visible == null ||
        visible.offset < topClearance ||
        (visible.offset + visible.size) > bottomClearance
    if (needsScroll) {
        listState.animateScrollToItem(targetIndex, -topClearance)
    }
}

@Composable
private fun EditPaneHeader(
    icon: ImageVector,
    title: String,
    badge: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (active) colors.primaryContainer else colors.surfaceContainerHighest
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun EditPaneSwitchPill(
    label: String,
    icon: ImageVector,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(6.dp))
            Text(badge, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.primary else colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun EditMediaGalleryPane(
    mediaItems: List<EditMediaEntry>,
    mediaCount: Int,
    isPaneActive: Boolean,
    focusedIdx: Int,
    subFocus: Int,
    listState: LazyListState,
    onActivatePane: () -> Unit,
    onPick: (Int, EditMediaEntry) -> Unit,
    onDelete: (Int, EditMediaEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(mediaItems) { mediaItems.chunked(2) }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        EditPaneHeader(
            icon = Icons.Rounded.Image,
            title = "${stringResource(R.string.pocket_hub_edit_meta_tab_media)} ($mediaCount)",
            badge = "L1",
            active = isPaneActive,
            onClick = onActivatePane
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalFade(listState)
        ) {
            itemsIndexed(rows, key = { rIdx, pair -> "media_row_${rIdx}_${pair.first().mediaType}" }) { rowIdx, pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pair.forEachIndexed { colIdx, entry ->
                        val flatIdx = rowIdx * 2 + colIdx
                        val cardFocused = isPaneActive && flatIdx == focusedIdx
                        EditMediaGalleryCard(
                            entry = entry,
                            focused = cardFocused,
                            subFocus = subFocus,
                            onPick = { onPick(flatIdx, entry) },
                            onDelete = { onDelete(flatIdx, entry) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EditMediaGalleryCard(
    entry: EditMediaEntry,
    focused: Boolean,
    subFocus: Int,
    onPick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val hasMedia = !entry.uri.isNullOrBlank()
    val isManual = entry.mediaType == GameHubStorage.MEDIA_MANUALS
    val isCover = entry.mediaType == GameHubStorage.MEDIA_COVERS ||
        entry.mediaType == GameHubStorage.MEDIA_BACKCOVERS ||
        entry.mediaType == GameHubStorage.MEDIA_3DBOXES
    val pickFocused = focused && !entry.isVideo && (!hasMedia || subFocus == 0)
    val deleteFocused = focused && (entry.isVideo || (hasMedia && subFocus == 1))

    Surface(
        shape = shape,
        color = if (focused) {
            colors.secondaryContainer.copy(alpha = 0.85f)
        } else {
            colors.surfaceContainerLow.copy(alpha = if (hasMedia) 0.88f else 0.55f)
        },
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = when {
                focused -> colors.primary
                hasMedia -> colors.primary.copy(alpha = 0.32f)
                else -> colors.outlineVariant.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = if (entry.isVideo) onDelete else onPick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isCover) 0.86f else 1.48f)
                    .background(colors.surfaceContainerHighest.copy(alpha = 0.72f))
            ) {
                when {
                    entry.isVideo || isManual -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isManual) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.Movie,
                                contentDescription = stringResource(entry.labelRes),
                                tint = if (hasMedia) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(38.dp)
                                    .alpha(if (hasMedia) 1f else 0.42f)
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
                    }
                    hasMedia -> {
                        RemoteOrLocalImage(
                            uriString = entry.uri,
                            contentDescription = stringResource(entry.labelRes),
                            maxDimension = 420,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant.copy(alpha = 0.38f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(entry.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            if (hasMedia) R.string.pocket_hub_edit_meta_status_set
                            else R.string.pocket_hub_edit_meta_status_empty
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasMedia) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
                if (!entry.isVideo) {
                    IconButton(
                        onClick = onPick,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .then(
                                if (pickFocused) {
                                    Modifier
                                        .background(colors.primary.copy(alpha = 0.24f))
                                        .border(1.5.dp, colors.primary, CircleShape)
                                } else Modifier
                            )
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    }
                }
                if (hasMedia) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .then(
                                if (deleteFocused) {
                                    Modifier
                                        .background(colors.error.copy(alpha = 0.24f))
                                        .border(1.5.dp, colors.error, CircleShape)
                                } else Modifier
                            )
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EditMetadataInfoPane(
    liveGame: GameEntry,
    preferMetadataByDefault: Boolean,
    isBeatenNow: Boolean,
    confirmDeleteAll: Boolean,
    rows: List<EditInfoRow>,
    isPaneActive: Boolean,
    focusedIdx: Int,
    subFocus: Int,
    listState: LazyListState,
    onActivatePane: () -> Unit,
    onSelectTitleMode: (Int, Boolean?) -> Unit,
    onAdjustRating: (Int, Float) -> Unit,
    onClearRating: (Int) -> Unit,
    onToggleRow: (Int, EditInfoRow) -> Unit,
    onEditText: (Int, EditInfoRow.TextFieldSlot) -> Unit,
    onClearText: (Int, EditInfoRow.TextFieldSlot) -> Unit,
    onDeleteAll: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        EditPaneHeader(
            icon = Icons.Rounded.Info,
            title = stringResource(R.string.pocket_hub_edit_meta_tab_info),
            badge = "R1",
            active = isPaneActive,
            onClick = onActivatePane
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalFade(listState)
        ) {
            itemsIndexed(rows, key = { _, r -> r.key }) { idx, row ->
                val focused = isPaneActive && idx == focusedIdx
                when (row) {
                    EditInfoRow.TitleMode -> EditMetaTitleModeCard(
                        liveGame = liveGame,
                        preferMetadataByDefault = preferMetadataByDefault,
                        focused = focused,
                        onSelectMode = { onSelectTitleMode(idx, it) }
                    )
                    EditInfoRow.Rating -> EditMetaRatingCard(
                        rating = liveGame.rating,
                        focused = focused,
                        onAdjust = { onAdjustRating(idx, it) },
                        onClear = { onClearRating(idx) }
                    )
                    EditInfoRow.Favorite -> EditMetaToggleCard(
                        icon = Icons.Rounded.Star,
                        iconTint = if (liveGame.isFavorite) colors.primary else colors.onSurfaceVariant,
                        title = stringResource(R.string.pocket_hub_filter_favorites),
                        checked = liveGame.isFavorite,
                        focused = focused,
                        onToggle = { onToggleRow(idx, row) }
                    )
                    EditInfoRow.Beaten -> EditMetaToggleCard(
                        icon = Icons.Rounded.EmojiEvents,
                        iconTint = if (isBeatenNow) colors.primary else colors.onSurfaceVariant,
                        title = stringResource(R.string.pocket_hub_filter_completed),
                        checked = isBeatenNow,
                        focused = focused,
                        onToggle = { onToggleRow(idx, row) }
                    )
                    is EditInfoRow.TextFieldSlot -> EditMetaTextFieldCard(
                        row = row,
                        focused = focused,
                        subFocus = subFocus,
                        onEdit = { onEditText(idx, row) },
                        onClear = { onClearText(idx, row) }
                    )
                    EditInfoRow.DeleteAll -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(Modifier.height(2.dp))
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                        Button(
                            onClick = { onDeleteAll(idx) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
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
}

@Composable
private fun EditMetaTitleModeCard(
    liveGame: GameEntry,
    preferMetadataByDefault: Boolean,
    focused: Boolean,
    onSelectMode: (Boolean?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val options = listOf(
        null to R.string.pocket_hub_edit_meta_title_default,
        false to R.string.pocket_hub_edit_meta_title_metadata,
        true to R.string.pocket_hub_edit_meta_title_file
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (focused) colors.secondaryContainer else colors.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Title, contentDescription = null, tint = colors.primary, modifier = Modifier.size(17.dp))
                Text(
                    text = stringResource(R.string.pocket_hub_edit_meta_title_source),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focused) colors.onSecondaryContainer else colors.onSurface
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                options.forEach { (overrideVal, labelRes) ->
                    val selected = liveGame.useFileNameAsTitle == overrideVal
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.primary else colors.surfaceContainerHighest,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectMode(overrideVal) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditMetaRatingCard(
    rating: Float?,
    focused: Boolean,
    onAdjust: (Float) -> Unit,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val stars = rating?.let { r -> if (r <= 1f) r * 5f else r.coerceAtMost(5f) } ?: 0f
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (focused) colors.secondaryContainer else colors.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.pocket_hub_edit_meta_rating),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focused) colors.onSecondaryContainer else colors.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (s in 1..5) {
                        Icon(
                            imageVector = if (stars >= s - 0.25f) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (stars >= s - 0.25f) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (stars > 0f) String.format(Locale.US, "%.1f", stars) else stringResource(R.string.pocket_hub_edit_meta_none),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (focused) colors.onSecondaryContainer.copy(alpha = 0.85f) else colors.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = { onAdjust(-0.5f) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { onAdjust(0.5f) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            if (stars > 0f) {
                IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.error, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun EditMetaToggleCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    checked: Boolean,
    focused: Boolean,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        color = if (focused) colors.secondaryContainer else colors.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (focused) colors.onSecondaryContainer else colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
private fun EditMetaTextFieldCard(
    row: EditInfoRow.TextFieldSlot,
    focused: Boolean,
    subFocus: Int,
    onEdit: () -> Unit,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val hasValue = !row.value.isNullOrBlank()
    val editFocused = focused && (!hasValue || subFocus == 0)
    val clearFocused = focused && hasValue && subFocus == 1

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        color = if (focused) colors.secondaryContainer else colors.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = row.icon,
                contentDescription = null,
                tint = if (focused) colors.onSecondaryContainer else colors.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(row.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (focused) colors.onSecondaryContainer else colors.onSurface
                )
                Text(
                    text = row.value ?: stringResource(R.string.pocket_hub_edit_meta_none),
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = if (hasValue) FontStyle.Normal else FontStyle.Italic,
                    color = if (hasValue) {
                        if (focused) colors.onSecondaryContainer.copy(alpha = 0.9f) else colors.onSurfaceVariant
                    } else {
                        colors.onSurfaceVariant.copy(alpha = 0.65f)
                    },
                    maxLines = if (row.multiLine) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .then(
                        if (editFocused) {
                            Modifier
                                .background(colors.primary.copy(alpha = 0.24f))
                                .border(1.5.dp, colors.primary, CircleShape)
                        } else Modifier
                    )
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            }
            if (hasValue) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .then(
                            if (clearFocused) {
                                Modifier
                                    .background(colors.error.copy(alpha = 0.24f))
                                    .border(1.5.dp, colors.error, CircleShape)
                            } else Modifier
                        )
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
