package com.skyglass.app.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.skyglass.app.data.local.SkyGlassPreferencesStore
import com.skyglass.app.utils.SkyGlassFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SkyGlassQuickTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        scope.launch {
            val store = SkyGlassPreferencesStore(applicationContext)
            val cached = store.cachedWeatherFlow.first()
            val prefs = store.preferencesFlow.first()

            if (cached != null) {
                val temp = SkyGlassFormatters.formatTemp(cached.current.tempC, prefs.tempUnit)
                val cond = SkyGlassFormatters.getWmoCondition(cached.current.weatherCode, prefs.language)
                tile.state = Tile.STATE_ACTIVE
                tile.label = "$temp • ${cached.locationName}"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "$cond • AQI ${cached.airQuality.cpcbAqi}"
                }
            } else {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Sky Glass"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Tap to sync"
                }
            }
            tile.updateTile()
        }
    }
}

