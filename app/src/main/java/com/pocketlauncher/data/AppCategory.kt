package com.pocketlauncher.data

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.ui.graphics.vector.ImageVector
import com.pocketlauncher.R

enum class AppCategory(
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    ALL(R.string.cat_all, Icons.Rounded.Apps),
    FAVORITES(R.string.cat_favorites, Icons.Rounded.Star),
    EMULATORS(R.string.cat_emulators, Icons.Rounded.VideogameAsset),
    GAMES(R.string.cat_games, Icons.Rounded.SportsEsports),
    MEDIA(R.string.cat_media, Icons.Rounded.PlayCircle),
    INTERNET(R.string.cat_internet, Icons.Rounded.Public),
    TOOLS(R.string.cat_tools, Icons.Rounded.Build),
    SYSTEM(R.string.cat_system, Icons.Rounded.Settings)
}
