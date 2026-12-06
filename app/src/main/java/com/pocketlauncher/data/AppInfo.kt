package com.pocketlauncher.data

import androidx.compose.ui.graphics.ImageBitmap

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val category: AppCategory,
    val icon: ImageBitmap?
) {
    val componentKey: String get() = "$packageName/$activityName"
}
