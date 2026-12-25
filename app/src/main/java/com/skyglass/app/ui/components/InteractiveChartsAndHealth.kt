package com.skyglass.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.model.AirQualityData
import com.skyglass.app.domain.model.HourlyPoint
import com.skyglass.app.domain.model.UserPreferences
import com.skyglass.app.ui.screens.GlassContainer
import com.skyglass.app.utils.SkyGlassFormatters
import kotlin.math.roundToInt

/**
 * Group A (#1): Interactive 24H Temperature Line + Rain Bar Combo Chart with Touch Scrubbing
 */
@Composable
fun InteractiveTempRainComboCard(
    hourly24: List<HourlyPoint>,
    prefs: UserPreferences
) {
    if (hourly24.size < 2) return

    var selectedIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, hourly24.lastIndex)
    val selectedPoint = hourly24[safeIndex]

    val minTemp = remember(hourly24) { hourly24.minOf { it.tempC } - 1.5 }
    val maxTemp = remember(hourly24) { hourly24.maxOf { it.tempC } + 1.5 }
    val tempSpan = (maxTemp - minTemp).coerceAtLeast(1.0).toFloat()

    GlassContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = tr("24H Temp & Rain Trend"),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Touch or drag chart to inspect",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            // Live Scrubbing Tooltip Badge
            Column(horizontalAlignment = Alignment.End) {
                val timeStr = if (safeIndex == 0) "Now" else SkyGlassFormatters.formatEpochTime(
                    selectedPoint.epochSeconds,
                    prefs.use24Hour
                )
                Text(
                    text = "$timeStr • ${SkyGlassFormatters.formatTemp(selectedPoint.tempC, prefs.tempUnit)}",
                    color = Color(0xFFFDE047),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Rain: ${selectedPoint.precipProbPercent}% • Wind: ${
                        SkyGlassFormatters.formatWind(selectedPoint.windSpeedKmh, prefs.windUnit)
                    }",
                    color = Color(0xFF7DD3FC),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .pointerInput(hourly24) {
                    detectTapGestures { offset ->
                        val step = size.width.toFloat() / (hourly24.size - 1).coerceAtLeast(1)
                        selectedIndex = (offset.x / step).roundToInt().coerceIn(0, hourly24.lastIndex)
                    }
                }
                .pointerInput(hourly24) {
                    detectDragGestures { change, _ ->
                        val step = size.width.toFloat() / (hourly24.size - 1).coerceAtLeast(1)
                        selectedIndex = (change.position.x / step).roundToInt().coerceIn(0, hourly24.lastIndex)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (hourly24.size - 1).coerceAtLeast(1)

            // 1. Draw Rain Probability Bars in Background
            hourly24.forEachIndexed { i, pt ->
                val x = i * stepX
                val barHeight = (h * 0.75f * (pt.precipProbPercent / 100f)).coerceAtLeast(3.dp.toPx())
                drawRoundRect(
                    color = if (i == safeIndex) Color(0xFF38BDF8).copy(alpha = 0.65f)
                    else Color(0xFF38BDF8).copy(alpha = 0.22f),
                    topLeft = Offset(x - 4.dp.toPx(), h - barHeight),
                    size = Size(8.dp.toPx(), barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }

            // 2. Draw Smooth Temperature Line Path
            val linePath = Path()
            val points = hourly24.mapIndexed { i, pt ->
                val x = i * stepX
                val normY = ((pt.tempC - minTemp) / tempSpan).toFloat().coerceIn(0f, 1f)
                val y = h * 0.82f - (normY * h * 0.68f)
                Offset(x, y)
            }

            points.forEachIndexed { idx, offset ->
                if (idx == 0) linePath.moveTo(offset.x, offset.y)
                else linePath.lineTo(offset.x, offset.y)
            }

            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFFFACC15), Color(0xFFF97316))
                ),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // 3. Selected Indicator Line & Dot
            val activePt = points[safeIndex]
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(activePt.x, 0f),
                end = Offset(activePt.x, h),
                strokeWidth = 1.5.dp.toPx()
            )
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = 0.35f),
                radius = 10.dp.toPx(),
                center = activePt
            )
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = activePt
            )
        }
    }
}

/**
 * Group C (#30, #36): Pollen, Dust & Allergy Risk Card
 */
@Composable
fun PollenAndAllergyCard(aqi: AirQualityData) {
    val allergyRisk = remember(aqi) {
        val maxPollen = listOfNotNull(aqi.grassPollen, aqi.birchPollen, aqi.ragweedPollen).maxOrNull() ?: 0.0
        when {
            aqi.cpcbAqi > 200 || aqi.dustUgM3 > 120 || maxPollen > 50 -> "High Risk (Keep Inhaler / Mask Handy)"
            aqi.cpcbAqi > 100 || aqi.dustUgM3 > 60 || maxPollen > 20 -> "Moderate Risk for Sensitive People"
            else -> "Low Allergy & Asthma Risk"
        }
    }

    GlassContainer {
        Text(
            text = tr("Health, Pollen & Dust Risk"),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Asthma & Allergy: $allergyRisk",
            color = Color(0xFFBAE6FD),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PollenMetric("Dust", "${aqi.dustUgM3.roundToInt()} µg/m³")
            PollenMetric("Grass", aqi.grassPollen?.let { "${it.roundToInt()} gr/m³" } ?: "N/A")
            PollenMetric("Birch", aqi.birchPollen?.let { "${it.roundToInt()} gr/m³" } ?: "N/A")
            PollenMetric("Ragweed", aqi.ragweedPollen?.let { "${it.roundToInt()} gr/m³" } ?: "N/A")
        }
    }
}

@Composable
private fun PollenMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(text = label, color = Color.White.copy(alpha = 0.68f), fontSize = 11.sp)
    }
}
