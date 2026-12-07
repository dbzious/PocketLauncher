package com.pocketlauncher.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val category: AppCategory,
    val icon: ImageBitmap?,
    val isSystemApp: Boolean = false
) {
    val componentKey: String get() = "$packageName/$activityName"
}
