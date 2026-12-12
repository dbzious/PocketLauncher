package com.pocketlauncher.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

internal class HomeGeometryState {
    var gridHeightPx by mutableStateOf(1f)
    var rootHeightPx by mutableStateOf(1f)
    var gridWidthDpState by mutableStateOf(360.dp)
    var gridHeightDpState by mutableStateOf(360.dp)
    var cellWidthDpState by mutableStateOf(60.dp)
    var cellHeightDpState by mutableStateOf(60.dp)
    var gridWidthPx by mutableStateOf(1f)
    var cellWidthPx by mutableStateOf(1f)
    var cellHeightPx by mutableStateOf(1f)
    var rootOriginX by mutableStateOf(0f)
    var rootOriginY by mutableStateOf(0f)
    var rootWidthPx by mutableStateOf(1f)
}
