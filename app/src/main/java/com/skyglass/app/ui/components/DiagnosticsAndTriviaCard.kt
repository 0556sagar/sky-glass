package com.skyglass.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.skyglass.app.BuildConfig
import com.skyglass.app.domain.model.WeatherBundle
import com.skyglass.app.ui.screens.GlassContainer
import kotlin.math.roundToInt

@Composable
fun WeeklySummaryAndDiagnosticsCard(
    bundle: WeatherBundle,
    hasGpsPermission: Boolean,
    gpsAccuracyMeters: Float?
) {
    val weekSummary = remember(bundle.daily) {
        val maxPeak = bundle.daily.take(7).maxOfOrNull { it.maxTempC }?.roundToInt() ?: 0
        val minLow = bundle.daily.take(7).minOfOrNull { it.minTempC }?.roundToInt() ?: 0
        val rainyDays = bundle.daily.take(7).count { it.precipProbMax >= 40 }
        if (rainyDays > 0) {
            "Week Ahead: Highs near $maxPeak°C, lows around $minLow°C, with rain likely on $rainyDays day(s)."
        } else {
            "Week Ahead: Mostly dry conditions with daytime highs up to $maxPeak°C and cool nights near $minLow°C."
        }
    }

    GlassContainer {
        Text(
            text = tr("Weekly Briefing & System Status"),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = weekSummary,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
        Spacer(modifier = Modifier.height(10.dp))

        StatusRow("App Version", "v${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})")
        StatusRow("GPS Permission", if (hasGpsPermission) "Granted" else "Denied / Manual Mode")
        StatusRow(
            "Location Accuracy",
            gpsAccuracyMeters?.let { "±${it.roundToInt()} meters" } ?: "City / Fallback Coordinates"
        )
        StatusRow("Data Source", if (bundle.isOfflineCache) "Offline DataStore Cache" else "Open-Meteo Live API")
        StatusRow("Elevation", "${bundle.elevationMeters.roundToInt()} m ASL")
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
