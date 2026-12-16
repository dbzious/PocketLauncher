package com.pocketlauncher.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.pocketlauncher.display.DualDisplayManager

class SwapScreensTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val dual = DualDisplayManager(applicationContext)
        com.pocketlauncher.data.LauncherSettings.load(applicationContext)
        val prefs = com.pocketlauncher.data.LauncherSettings.prefs.value
        val available = prefs.isDualScreenActive(dual.displayState.value.hasSecondaryDisplay) &&
            prefs.screenSwapEnabled && SecondaryHomeAccessibilityService.isEnabled(applicationContext)
        qsTile?.let { tile ->
            tile.state = if (available) Tile.STATE_INACTIVE else Tile.STATE_UNAVAILABLE
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        SecondaryHomeAccessibilityService.swapFromService()
    }
}
