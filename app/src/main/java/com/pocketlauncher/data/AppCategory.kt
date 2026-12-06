package com.pocketlauncher.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppCategory(
    val label: String,
    val icon: ImageVector
) {
    ALL("Todas", Icons.Rounded.Apps),
    GAMES("Juegos", Icons.Rounded.SportsEsports),
    MEDIA("Media", Icons.Rounded.PlayCircle),
    INTERNET("Internet", Icons.Rounded.Public),
    TOOLS("Utilidades", Icons.Rounded.Build),
    SYSTEM("Sistema", Icons.Rounded.Settings)
}
