package com.pocketlauncher.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.pocketlauncher.data.AppInfo
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.HomeItem

internal class HomeAuxiliaryState {
    var shortcutMenuTargetId by mutableStateOf<String?>(null)
    var folderMenuTargetId by mutableStateOf<String?>(null)
    var widgetMenuTargetId by mutableStateOf<String?>(null)
    var appPairMenuTargetId by mutableStateOf<String?>(null)
    var dockPickerSlot by mutableStateOf<Int?>(null)
    var dockMenuSlot by mutableStateOf<Int?>(null)
    var preferredDockSlot by mutableStateOf<Int?>(null)
    var emptyCellMenuTarget by mutableStateOf<Triple<Int, Int, Int>?>(null)
    var confirmDeletePage by mutableStateOf<Int?>(null)
    var folderItemMenuKey by mutableStateOf<String?>(null)
    var confirmDeleteFocused by mutableIntStateOf(-1)

    var openFolderId by mutableStateOf<String?>(null)
    var folderClosingId by mutableStateOf<String?>(null)
    var folderDragOut by mutableStateOf<FolderDragOutState?>(null)
    var folderInternalDragApp by mutableStateOf<AppInfo?>(null)
    var folderDragFingerRoot by mutableStateOf<Offset?>(null)
    var folderDragCurrentIndex by mutableIntStateOf(-1)
    var draggingHomeItem by mutableStateOf<HomeItem?>(null)
    var hoveredCell by mutableStateOf<Pair<Int, Int>?>(null)
    var isEditingUi by mutableStateOf(false)
    var selectedItemIds by mutableStateOf<Set<String>>(emptySet())
    var editBarFocus by mutableIntStateOf(-1)
    var lastDroppedItemId by mutableStateOf<String?>(null)
    var pendingDropPosition by mutableStateOf<Triple<String, Int, Pair<Int, Int>>?>(null)
    var focusedCell by mutableStateOf<Pair<Int, Int>?>(null)
    var focusHintVisible by mutableStateOf(false)
    var folderGamepadFocus by mutableStateOf(false)
    var focusedFolderIndex by mutableIntStateOf(0)
    var resizingWidgetId by mutableStateOf<String?>(null)
    var resizeHandleDragging by mutableStateOf(false)
    var confirmDeleteFolder by mutableStateOf<HomeItem.Folder?>(null)
    var editingShortcutTarget by mutableStateOf<HomeItem.Shortcut?>(null)
    var editingFolderShortcut by mutableStateOf<Pair<String, FolderItemRef>?>(null)
    var openGameSystemFolderId by mutableStateOf<String?>(null)
    var gameShortcutMenuTargetId by mutableStateOf<String?>(null)
    var gameSystemFolderMenuTargetId by mutableStateOf<String?>(null)
    var hubWidgetMenuTargetId by mutableStateOf<String?>(null)
    var folderGameMenuEntry by mutableStateOf<com.pocketlauncher.data.games.GameEntry?>(null)
    var gameInfoDialogEntry by mutableStateOf<com.pocketlauncher.data.games.GameEntry?>(null)
    var gameEmulatorDialogEntry by mutableStateOf<com.pocketlauncher.data.games.GameEntry?>(null)
    var gameAchievementsDialogEntry by mutableStateOf<com.pocketlauncher.data.games.GameEntry?>(null)
    var gamePreferredScreenDialogEntry by mutableStateOf<com.pocketlauncher.data.games.GameEntry?>(null)
}
