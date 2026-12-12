package com.pocketlauncher.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pocketlauncher.input.GamepadAction

internal fun editFooterActions(dualScreen: Boolean, canDeletePage: Boolean): List<Int> =
    listOfNotNull(3, 4, 5.takeIf { dualScreen }, 6.takeIf { canDeletePage }, 7)

internal fun nextEditFooterFocus(current: Int, action: GamepadAction, actions: List<Int>): Int = when (action) {
    GamepadAction.DPAD_LEFT -> actions.lastOrNull { it < current } ?: actions.first()
    GamepadAction.DPAD_RIGHT -> actions.firstOrNull { it > current } ?: actions.last()
    GamepadAction.DPAD_UP, GamepadAction.BACK -> -1
    else -> current
}

@Composable
internal fun EditFooterButton(focused: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(focused) { if (focused) requester.bringIntoView() }
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.bringIntoViewRequester(requester).then(
            if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)) else Modifier
        ),
        content = content
    )
}

@Composable
internal fun rememberEditFooterScroll(stick: Float, dialogOpen: Boolean): androidx.compose.foundation.ScrollState {
    val state = androidx.compose.foundation.rememberScrollState()
    LaunchedEffect(stick, dialogOpen) {
        while (stick != 0f && !dialogOpen) {
            state.scrollTo((state.value + stick * 18f).toInt().coerceIn(0, state.maxValue))
            kotlinx.coroutines.delay(16)
        }
    }
    return state
}
