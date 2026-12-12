package com.pocketlauncher.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.pocketlauncher.display.DualDisplayManager
import com.pocketlauncher.display.ScreenSwapHelper

class SwapScreensTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val dual = DualDisplayManager(applicationContext)
        com.pocketlauncher.data.LauncherSettings.load(applicationContext)
        val hasDual = com.pocketlauncher.data.LauncherSettings.prefs.value.isDualScreenActive(dual.displayState.value.hasSecondaryDisplay)
        qsTile?.let { tile ->
            tile.state = if (hasDual) Tile.STATE_INACTIVE else Tile.STATE_UNAVAILABLE
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        ScreenSwapHelper.swapScreens(applicationContext)
    }
}
