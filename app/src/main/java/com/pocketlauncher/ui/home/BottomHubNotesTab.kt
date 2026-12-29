package com.pocketlauncher.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketlauncher.R
import com.pocketlauncher.data.LauncherSettings
import java.util.Locale

@Composable
internal fun BottomHubNotesTab(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var notesList by remember { mutableStateOf(LauncherSettings.getBottomHubNotesList(context)) }
    var selectedNoteId by remember { mutableStateOf(notesList.first().id) }
    var showNotesList by remember { mutableStateOf(false) }
    var lastClearedNotes by remember { mutableStateOf<Pair<String, String>?>(null) }
    val copiedMsg = stringResource(R.string.tools_notes_copied)

    val activeIndex = notesList.indexOfFirst { it.id == selectedNoteId }.let { if (it >= 0) it else 0 }
    val activeNote = notesList[activeIndex]
    val notes = activeNote.content
    val nonEmptyNotes = remember(notesList) { notesList.filter { it.content.isNotBlank() } }
    val canCreateNewNote = notes.isNotBlank() && notesList.none { it.content.isBlank() }
    val animationsEnabled = com.pocketlauncher.ui.theme.LocalAnimationsEnabled.current

    fun updateActiveNoteContent(newContent: String) {
        val updated = notesList.toMutableList()
        updated[activeIndex] = activeNote.copy(content = newContent)
        notesList = updated
        LauncherSettings.saveBottomHubNotesList(context, updated)
    }

    fun appendSnippet(snippet: String) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val prefix = if (notes.isNotEmpty() && !notes.endsWith('\n')) "\n" else ""
        lastClearedNotes = null
        updateActiveNoteContent(notes + prefix + snippet)
    }

    fun createNewNote() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val newId = "note_${System.currentTimeMillis()}"
        val updated = notesList + LauncherSettings.BottomHubNote(id = newId, content = "")
        notesList = updated
        selectedNoteId = newId
        showNotesList = false
        LauncherSettings.saveBottomHubNotesList(context, updated)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (showNotesList) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                showNotesList = !showNotesList
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = if (showNotesList) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.tools_tab_notes)} (${nonEmptyNotes.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showNotesList) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = { createNewNote() },
                        enabled = canCreateNewNote,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.tools_notes_new),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !showNotesList,
                    enter = if (animationsEnabled) fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.92f) else fadeIn(tween(0)),
                    exit = if (animationsEnabled) fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f) else fadeOut(tween(0))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                val cal = java.util.Calendar.getInstance()
                                val stamp = String.format(
                                    Locale.ROOT,
                                    "[%02d:%02d] ",
                                    cal.get(java.util.Calendar.HOUR_OF_DAY),
                                    cal.get(java.util.Calendar.MINUTE)
                                )
                                appendSnippet(stamp)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = stringResource(R.string.tools_notes_timestamp),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { appendSnippet("• ") },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = stringResource(R.string.tools_notes_bullet),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("PocketNotes", notes))
                                Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                            },
                            enabled = notes.isNotBlank(),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.tools_notes_copy),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (lastClearedNotes?.first == activeNote.id && notes.isEmpty()) {
                            FilledTonalIconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    val restored = lastClearedNotes?.second ?: ""
                                    lastClearedNotes = null
                                    updateActiveNoteContent(restored)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = stringResource(R.string.tools_notes_undo),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            FilledTonalIconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    lastClearedNotes = activeNote.id to notes
                                    updateActiveNoteContent("")
                                },
                                enabled = notes.isNotEmpty(),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.tools_notes_clear),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = showNotesList,
                transitionSpec = {
                    if (animationsEnabled) {
                        if (targetState) {
                            (slideInVertically(tween(220)) { -it / 6 } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(140)))
                        } else {
                            (slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(180)) { -it / 6 } + fadeOut(tween(140)))
                        }
                    } else {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "notesViewMode"
            ) { showingList ->
                if (showingList) {
                    if (nonEmptyNotes.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.tools_notes_empty_list),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(nonEmptyNotes, key = { _, item -> item.id }) { idx, note ->
                                val isSelected = note.id == activeNote.id
                                val titleLine = note.content.lineSequence()
                                    .firstOrNull { it.isNotBlank() }
                                    ?.trim()
                                    ?: stringResource(R.string.tools_notes_tab_prefix, idx + 1)
                                val bodyPreview = note.content.lineSequence()
                                    .drop(1)
                                    .firstOrNull { it.isNotBlank() }
                                    ?.trim()
                                    ?: ""
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            selectedNoteId = note.id
                                            showNotesList = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(
                                                text = titleLine,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (bodyPreview.isNotBlank()) {
                                                Text(
                                                    text = bodyPreview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                val realIdx = notesList.indexOfFirst { it.id == note.id }
                                                if (realIdx >= 0) {
                                                    if (notesList.size > 1) {
                                                        val updated = notesList.toMutableList().apply { removeAt(realIdx) }
                                                        notesList = updated
                                                        if (selectedNoteId == note.id) {
                                                            selectedNoteId = updated[(realIdx - 1).coerceAtLeast(0)].id
                                                        }
                                                        if (updated.none { it.content.isNotBlank() }) {
                                                            showNotesList = false
                                                        }
                                                        LauncherSettings.saveBottomHubNotesList(context, updated)
                                                    } else {
                                                        val freshId = "note_${System.currentTimeMillis()}"
                                                        val updated = listOf(LauncherSettings.BottomHubNote(id = freshId, content = ""))
                                                        notesList = updated
                                                        selectedNoteId = freshId
                                                        lastClearedNotes = null
                                                        showNotesList = false
                                                        LauncherSettings.saveBottomHubNotesList(context, updated)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.tools_notes_clear),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val focusRequester = remember { FocusRequester() }
                    val keyboardController = LocalSoftwareKeyboardController.current
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
                    ) {
                        val noteScroll = rememberScrollState()
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    focusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                        ) {
                            val minEditorHeight = (maxHeight - 28.dp).coerceAtLeast(80.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(noteScroll)
                                    .padding(14.dp)
                            ) {
                                if (notes.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.tools_notes_placeholder),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                                BasicTextField(
                                    value = notes,
                                    onValueChange = {
                                        if (it.isNotEmpty()) lastClearedNotes = null
                                        updateActiveNoteContent(it)
                                    },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = minEditorHeight)
                                        .focusRequester(focusRequester)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
