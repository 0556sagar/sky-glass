package com.skyglass.app.ui.styles

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.model.*
import com.skyglass.app.ui.screens.GlassContainer
import com.skyglass.app.utils.SkyGlassFormatters as F

/** Own vector weather icon, driven by the WMO code. */
@Composable
fun WeatherIcon(code: Int, isDay: Boolean, size: Dp) {
    val style = LocalUiStyle.current
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val accent = when (style) {
            UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0xFF22D3EE)
            UiStyle.SOLAR_GLOW, UiStyle.DESERT_DUSK, UiStyle.SUNSET, UiStyle.ORANGE -> Color(0xFFFFB44A)
            UiStyle.MINT_FRESH, UiStyle.FOREST, UiStyle.OCEAN_DEPTH -> Color(0xFF6AEEBF)
            UiStyle.LAVENDER_DREAM, UiStyle.AURORA, UiStyle.COZY_HOUSE -> Color(0xFFC4B5FD)
            UiStyle.PAPER_FORECAST, UiStyle.EDITORIAL -> Color(0xFFE8C468)
            UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> Color(0xFFE5E5E5)
            else -> Color(0xFF7DD3FC)
        }
        when (style) {
            UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> drawCircle(accent.copy(alpha = 0.22f), w * 0.46f, Offset(w * 0.5f, w * 0.5f), style = Stroke(w * 0.035f))
            UiStyle.CRYSTAL_GLASS, UiStyle.FROSTED, UiStyle.ATMOSPHERIC -> drawCircle(Color.White.copy(alpha = 0.22f), w * 0.47f, Offset(w * 0.5f, w * 0.5f), style = Stroke(w * 0.025f))
            UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> drawCircle(accent.copy(alpha = 0.14f), w * 0.46f, Offset(w * 0.5f, w * 0.5f))
            UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> drawCircle(accent.copy(alpha = 0.16f), w * 0.45f, Offset(w * 0.5f, w * 0.5f), style = Stroke(w * 0.018f))
            else -> Unit
        }
        if (code <= 2) {
            if (isDay) drawCircle(Brush.linearGradient(listOf(accent, Color(0xFFFF8F1F))), w * 0.28f, Offset(w * 0.55f, w * 0.4f))
            else {
                val moon = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(w * 0.52f, w * 0.4f), w * 0.3f)) }
                val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(w * 0.68f, w * 0.3f), w * 0.26f)) }
                drawPath(Path.combine(PathOperation.Difference, moon, cut), Color(0xFFE8E6FF))
            }
        }
        if (code > 0) {
            val cloud = if (style == UiStyle.MONOCHROME || style == UiStyle.AMOLED_MINIMAL) Color(0xFFD4D4D4) else if (style == UiStyle.PAPER_FORECAST || style == UiStyle.EDITORIAL) Color(0xFFE7DCC8) else if (code >= 95) Color(0xFFB9C0D4) else Color(0xFFF1F5FF)
            drawCircle(cloud, w * 0.17f, Offset(w * 0.33f, w * 0.57f))
            drawCircle(cloud, w * 0.23f, Offset(w * 0.53f, w * 0.49f))
            drawCircle(cloud, w * 0.15f, Offset(w * 0.73f, w * 0.59f))
            drawRect(cloud, Offset(w * 0.33f, w * 0.57f), Size(w * 0.4f, w * 0.17f))
        }
        when {
            code >= 95 -> drawPath(Path().apply {
                moveTo(w * 0.56f, w * 0.62f); lineTo(w * 0.4f, w * 0.84f); lineTo(w * 0.52f, w * 0.83f)
                lineTo(w * 0.45f, w); lineTo(w * 0.68f, w * 0.76f); lineTo(w * 0.55f, w * 0.77f); close()
            }, Color(0xFFFFD60A))
            code in 71..77 || code in 85..86 -> listOf(0.35f, 0.53f, 0.71f).forEach { drawCircle(Color.White, w * 0.04f, Offset(w * it, w * 0.86f)) }
            code >= 51 -> listOf(0.38f, 0.55f, 0.72f).forEach {
                drawLine(Color(0xFF5CC8FF), Offset(w * it, w * 0.8f), Offset(w * (it - 0.07f), w * 0.95f), w * 0.05f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun L(s: String, size: Int = 14, alpha: Float = 1f) = Text(s, color = Color.White.copy(alpha = alpha), fontSize = size.sp)

@Composable
fun StyleForecast(b: WeatherBundle, p: UserPreferences, style: UiStyle) {
    var allDays by remember { mutableStateOf(false) }
    val hours = b.hourly.take(72)
    val grid = style in setOf(UiStyle.BOLD_GRID, UiStyle.BENTO, UiStyle.TILE_DECK, UiStyle.CYBER_GRID,
        UiStyle.PAPER_FORECAST, UiStyle.EDITORIAL, UiStyle.MONOCHROME, UiStyle.NEON_PULSE, UiStyle.DARK_CARDS,
        UiStyle.RADAR_SWEEP, UiStyle.MOSAIC_X, UiStyle.TERMINAL, UiStyle.AERO_BOARD)
    val gridColumns = when (style) {
        UiStyle.BOLD_GRID, UiStyle.TERMINAL -> 4
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST, UiStyle.MONOCHROME, UiStyle.AERO_BOARD -> 2
        else -> 3
    }
    val pillWidth = when (style) {
        UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME -> 62.dp
        UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC -> 88.dp
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> 82.dp
        UiStyle.ORBITAL, UiStyle.NORDIC_AIR -> 90.dp
        UiStyle.TERMINAL, UiStyle.AERO_BOARD -> 68.dp
        else -> 76.dp
    }
    val radius = when (style) {
        UiStyle.BOLD_GRID, UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME, UiStyle.PAPER_FORECAST, UiStyle.EDITORIAL -> 0
        UiStyle.SKYCAST, UiStyle.DARK_CARDS, UiStyle.CYBER_GRID, UiStyle.NEON_PULSE -> 8
        UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC -> 36
        UiStyle.TORONTO, UiStyle.MINT_FRESH, UiStyle.NORDIC_AIR -> 30
        UiStyle.TERMINAL, UiStyle.AERO_BOARD, UiStyle.RADAR_SWEEP -> 6
        UiStyle.MOSAIC_X -> 14
        else -> 22
    }
    val accent = when (style) {
        UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0xFF22D3EE)
        UiStyle.SOLAR_GLOW, UiStyle.DESERT_DUSK, UiStyle.SUNSET -> Color(0xFFFBBF24)
        UiStyle.MINT_FRESH, UiStyle.FOREST, UiStyle.OCEAN_DEPTH -> Color(0xFF6AEEBF)
        UiStyle.LAVENDER_DREAM, UiStyle.AURORA, UiStyle.COZY_HOUSE -> Color(0xFFC4B5FD)
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> Color(0xFFE8C468)
        UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> Color(0xFFE5E5E5)
        UiStyle.ORBITAL -> Color(0xFF7DD3FC)
        UiStyle.RADAR_SWEEP, UiStyle.TIDAL_WAVE -> Color(0xFF5EEAD4)
        UiStyle.HORIZON_FLOW, UiStyle.AERO_BOARD -> Color(0xFF93C5FD)
        UiStyle.MOSAIC_X -> Color(0xFFC4B5FD)
        UiStyle.TERMINAL -> Color(0xFF4ADE80)
        UiStyle.NORDIC_AIR -> Color(0xFFB8E5F0)
        UiStyle.SUNROOM -> Color(0xFFFFBE72)
        else -> Color(0xFF7DD3FC)
    }

    @Composable
    fun Pill(i: Int, h: HourlyPoint, modifier: Modifier) {
        Column(
            modifier.clip(RoundedCornerShape(radius.dp))
                .background(if (i == 0) accent.copy(alpha = 0.34f) else when (style) {
                    UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME -> Color(0xFF101010)
                    UiStyle.PAPER_FORECAST, UiStyle.EDITORIAL -> Color(0xFF3B332D)
                    UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0x3322D3EE)
                    UiStyle.BENTO -> Color(0xFF1B2C4B)
                    UiStyle.MINT_FRESH -> Color(0x5534D399)
                    UiStyle.LAVENDER_DREAM -> Color(0x555E3A9E)
                    UiStyle.DESERT_DUSK -> Color(0x557C2D12)
                    UiStyle.ORBITAL -> Color(0x442D5B9A)
                    UiStyle.RADAR_SWEEP -> Color(0x4434D399)
                    UiStyle.HORIZON_FLOW -> Color(0x3349B8E8)
                    UiStyle.MOSAIC_X -> Color(0x554C3280)
                    UiStyle.TERMINAL -> Color(0xFF09231C)
                    UiStyle.AERO_BOARD -> Color(0xFF1D3048)
                    UiStyle.NORDIC_AIR -> Color(0x554C829A)
                    UiStyle.SUNROOM -> Color(0x553E2535)
                    UiStyle.TIDAL_WAVE -> Color(0x4438BDF8)
                    else -> Color.White.copy(alpha = 0.1f)
                })
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            L(if (i == 0) "Now" else F.formatEpochTime(h.epochSeconds, p.use24Hour), 12)
            WeatherIcon(h.weatherCode, h.isDay, 36.dp)
            L(F.formatTemp(h.tempC, p.tempUnit), 17)
            L("${h.precipProbPercent}%", 11, 0.7f)
            L(F.formatWind(h.windSpeedKmh, p.windUnit), 10, 0.7f)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassContainer {
            L("72-hour forecast", 16)
            Spacer(Modifier.height(10.dp))
            if (grid) hours.take(12).withIndex().toList().chunked(gridColumns).forEach { row ->
                Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (i, h) -> Pill(i, h, Modifier.weight(1f)) }
                }
            } else Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(if (style == UiStyle.FROSTED || style == UiStyle.CRYSTAL_GLASS) 14.dp else 8.dp)) {
                hours.forEachIndexed { i, h -> Pill(i, h, Modifier.width(pillWidth)) }
            }
        }
        GlassContainer {
            L(if (allDays) "All days (tap for 7)" else "Next 7 days (tap for more)", 16)
            Column(Modifier.clickable { allDays = !allDays }) {
                (if (allDays) b.daily else b.daily.take(7)).forEach { d ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(minOf(radius, 16).dp))
                            .background(when (style) {
                                UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME -> Color(0xFF111111)
                                UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> Color(0xFF332D27)
                                UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0x3322D3EE)
                                UiStyle.MINT_FRESH -> Color(0x3334D399)
                                UiStyle.ORBITAL -> Color(0x332D5B9A)
                                UiStyle.RADAR_SWEEP -> Color(0x3334D399)
                                UiStyle.HORIZON_FLOW -> Color(0x3349B8E8)
                                UiStyle.MOSAIC_X -> Color(0x444C3280)
                                UiStyle.TERMINAL -> Color(0xFF071B16)
                                UiStyle.AERO_BOARD -> Color(0xFF20364F)
                                UiStyle.NORDIC_AIR -> Color(0x334C829A)
                                UiStyle.SUNROOM -> Color(0x443E2535)
                                UiStyle.TIDAL_WAVE -> Color(0x3338BDF8)
                                else -> Color.White.copy(alpha = 0.07f)
                            }).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            L(epochText(d.dateIso, "EEE d MMM"))
                            L(F.getWmoCondition(d.weatherCode, p.language), 12, 0.7f)
                        }
                        WeatherIcon(d.weatherCode, true, 36.dp)
                        Spacer(Modifier.width(16.dp))
                        L("${F.formatTemp(d.maxTempC, p.tempUnit)} / ${F.formatTemp(d.minTempC, p.tempUnit)}")
                    }
                }
            }
        }
    }
}
