package com.pocketlauncher.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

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
}
