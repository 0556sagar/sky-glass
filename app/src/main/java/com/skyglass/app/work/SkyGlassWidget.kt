package com.skyglass.app.work

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

class SkyGlassWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: android.content.Context, id: GlanceId) {
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().background(Color(0xCC0F172A)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Sky Glass", style = TextStyle(color = ColorProvider(Color(0xFF7DD3FC)), fontSize = 12.sp))
                Text(text = "24°C", style = TextStyle(color = ColorProvider(Color.White), fontSize = 32.sp))
                Text(text = "Live • Open-Meteo", style = TextStyle(color = ColorProvider(Color(0xCCFFFFFF)), fontSize = 11.sp))
            }
        }
    }
}
