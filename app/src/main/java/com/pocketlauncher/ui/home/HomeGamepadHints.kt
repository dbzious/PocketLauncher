package com.pocketlauncher.ui.home

import com.pocketlauncher.R
import com.pocketlauncher.data.FolderItemRef
import com.pocketlauncher.data.HomeItem
import com.pocketlauncher.input.GamepadAction
import com.pocketlauncher.input.GamepadHint

internal fun homeGamepadHints(
    items: List<HomeItem>, page: Int, focusedCell: Pair<Int, Int>?,
    dockSlot: Int?, dockItems: Map<Int, FolderItemRef>, openFolderId: String?, resizing: Boolean,
    dualScreen: Boolean, dialogOpen: Boolean
): List<GamepadHint> {
    val cell = focusedCell ?: (0 to 0)
    val item = items.firstOrNull { it.page == page && cell.first in it.col until it.col + it.colSpan && cell.second in it.row until it.row + it.rowSpan }
    val folder = items.filterIsInstance<HomeItem.Folder>().firstOrNull { it.id == openFolderId }
    return buildList {
            add(GamepadHint(GamepadAction.DPAD_UP, R.string.gamepad_hint_navigate))
            when {
                dialogOpen -> {
                    add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_select))
                    add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
                }
                folder != null -> {
                    if (folder.items.isNotEmpty()) {
                        add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, R.string.gamepad_hint_open))
                        if (dualScreen) add(GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.gamepad_hint_opposite))
                    }
                    add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
                }
                resizing -> add(GamepadHint(GamepadAction.BACK, R.string.gamepad_hint_back))
                else -> {
                    if (item !is HomeItem.Widget || dockSlot != null)
                        add(GamepadHint(GamepadAction.ACTIVATE_PRIMARY, if (item == null && dockSlot == null) R.string.gamepad_hint_edit else R.string.gamepad_hint_open))
                    add(GamepadHint(GamepadAction.CONTEXT_MENU, if (item == null && dockSlot == null) R.string.gamepad_hint_edit else R.string.gamepad_hint_menu))
                    add(GamepadHint(GamepadAction.TOGGLE_EDIT_MODE, R.string.gamepad_hint_edit))
                    add(GamepadHint(GamepadAction.TOGGLE_DRAWER, R.string.gamepad_hint_drawer))
                    add(GamepadHint(GamepadAction.TOGGLE_SETTINGS, R.string.gamepad_hint_settings))
                    if (dualScreen && (item is HomeItem.Shortcut || dockSlot?.let { dockItems[it] != null } == true))
                        add(GamepadHint(GamepadAction.ACTIVATE_OPPOSITE, R.string.gamepad_hint_opposite))
                }
            }
    }
}
