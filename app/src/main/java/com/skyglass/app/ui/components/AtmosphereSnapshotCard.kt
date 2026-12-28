package com.skyglass.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.model.UserPreferences
import com.skyglass.app.domain.model.WeatherBundle
import com.skyglass.app.ui.screens.GlassContainer
import com.skyglass.app.utils.SkyGlassFormatters

/**
 * Compact live summary that surfaces useful outdoor and daylight context
 * without requiring another network request.
 */
@Composable
fun AtmosphereSnapshotCard(
    bundle: WeatherBundle,
    prefs: UserPreferences,
    modifier: Modifier = Modifier
) {
    val current = bundle.current
    val today = bundle.daily.firstOrNull()
    val rainChance = today?.precipProbMax ?: 0
    val outdoor = SkyGlassFormatters.getOutdoorScore(
        tempC = current.tempC,
        precipProb = rainChance,
        cpcbAqi = bundle.airQuality.cpcbAqi,
        windKmh = current.windSpeedKmh
    )
    val sunrise = today?.sunriseIso?.toLongOrNull() ?: 0L
    val sunset = today?.sunsetIso?.toLongOrNull() ?: 0L
    val now = System.currentTimeMillis() / 1000L
    val daylightProgress = if (sunset > sunrise) {
        ((now - sunrise).toFloat() / (sunset - sunrise).toFloat()).coerceIn(0f, 1f)
    } else 0f
    val daylightLabel = when {
        sunrise <= 0L || sunset <= 0L -> "Daylight data unavailable"
        now < sunrise -> "Sunrise ahead"
        now >= sunset -> "Daylight ended"
        else -> "Daylight in progress"
    }

    GlassContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ATMOSPHERE",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Today at a glance",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF22C55E).copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "${outdoor.first}/100",
                    color = Color(0xFF86EFAC),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    text = "Outdoor score",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 9.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AtmosphereMetric(
                icon = "🌡",
                label = "FEELS LIKE",
                value = SkyGlassFormatters.formatTemp(current.feelsLikeC, prefs.tempUnit, true),
                modifier = Modifier.weight(1f)
            )
            AtmosphereMetric(
                icon = "☀",
                label = "UV INDEX",
                value = "${current.uvIndex.toInt()} · ${uvLabel(current.uvIndex)}",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AtmosphereMetric(
                icon = "💨",
                label = "WIND",
                value = "${SkyGlassFormatters.formatWind(current.windSpeedKmh, prefs.windUnit)} · ${SkyGlassFormatters.getWindDirectionLabel(current.windDirectionDeg)}",
                modifier = Modifier.weight(1f)
            )
            AtmosphereMetric(
                icon = "◉",
                label = "VISIBILITY",
                value = "${current.visibilityKm.toInt()} km",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(daylightLabel, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text(
                text = if (sunrise > 0L && sunset > 0L) {
                    "${SkyGlassFormatters.formatEpochTime(sunrise, prefs.use24Hour)} – ${SkyGlassFormatters.formatEpochTime(sunset, prefs.use24Hour)}"
                } else "—",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(daylightProgress)
                    .height(7.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(Color(0xFF38BDF8), Color(0xFFFDE68A))
                        )
                    )
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${rainChance}% chance of rain today  •  ${SkyGlassFormatters.formatPressure(current.pressureHpa, prefs.pressureUnit)}",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun AtmosphereMetric(
    icon: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Text(text = "$icon  $label", color = Color.White.copy(alpha = 0.65f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(text = value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun uvLabel(value: Double): String = when {
    value < 3.0 -> "Low"
    value < 6.0 -> "Moderate"
    value < 8.0 -> "High"
    value < 11.0 -> "Very high"
    else -> "Extreme"
}
