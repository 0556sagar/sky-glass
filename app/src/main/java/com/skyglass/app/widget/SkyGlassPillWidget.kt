package com.skyglass.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.skyglass.app.MainActivity
import com.skyglass.app.data.local.SkyGlassPreferencesStore
import com.skyglass.app.domain.model.UserPreferences
import com.skyglass.app.utils.SkyGlassFormatters
import kotlinx.coroutines.flow.first

private fun white(size: Int) = TextStyle(color = ColorProvider(Color.White), fontSize = size.sp)

private fun temp(c: Double, prefs: UserPreferences) = SkyGlassFormatters.formatTemp(c, prefs.tempUnit)

class SkyGlassPillWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = SkyGlassPreferencesStore(context)
        val bundle = store.cachedWeatherFlow.first()
        val prefs = store.preferencesFlow.first()
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize()
                    .background(Color(0xFF1E3A8A))
                    .cornerRadius(50.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (bundle == null) Text("Open Sky Glass to sync", style = white(13))
                else {
                    Text(
                        "${SkyGlassFormatters.getWmoEmoji(bundle.current.weatherCode, bundle.current.isDay)} " +
                            "${temp(bundle.current.tempC, prefs)} • ${bundle.locationName} • AQI ${bundle.airQuality.cpcbAqi}",
                        style = white(14), maxLines = 1
                    )
                }
            }
        }
    }
}

class SkyGlassPillWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SkyGlassPillWidget()
}
