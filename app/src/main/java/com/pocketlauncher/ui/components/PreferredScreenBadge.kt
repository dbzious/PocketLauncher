package com.pocketlauncher.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.pocketlauncher.R

@Composable
fun PreferredScreenBadge(screen: String?, modifier: Modifier = Modifier) {
    if (screen != "primary" && screen != "secondary") return
    Icon(
        imageVector = if (screen == "primary") Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
        contentDescription = stringResource(if (screen == "primary") R.string.preferred_screen_primary else R.string.preferred_screen_secondary),
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(14.dp)
    )
}
