package com.skyglass.app.ui.styles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.model.*
import com.skyglass.app.ui.screens.GlassContainer
import com.skyglass.app.utils.SkyGlassFormatters as F
import kotlin.math.roundToInt

enum class Scene { NONE, HILLS, HOUSE, STARS }

class StyleSpec(
    val bg: List<Color>?, val card: Color, val border: Color, val radius: Int,
    val scene: Scene = Scene.NONE, val leftHero: Boolean = false, val heroSize: Int = 88,
    val thin: Boolean = true
)

private fun c(v: Long) = Color(v)
private val glass = c(0x1FFFFFFF)
private val line = c(0x38FFFFFF)

val UiStyle.spec: StyleSpec get() = when (this) {
    UiStyle.CLASSIC -> StyleSpec(null, glass, line, 24)
    UiStyle.NIGHT_SKY -> StyleSpec(listOf(c(0xFF020A2E), c(0xFF4A6FB5)), c(0x55081240), line, 16, Scene.HILLS)
    UiStyle.SKYCAST -> StyleSpec(listOf(c(0xFF2F5FA8), c(0xFF1A1D2E), c(0xFF1A1D2E)), c(0x14FFFFFF), Color.Transparent, 16)
    UiStyle.FOREST -> StyleSpec(listOf(c(0xFF4B4F52), c(0xFF3C5A2E), c(0xFF1F2E1A)), glass, line, 22, Scene.HILLS)
    UiStyle.AMOLED_MINIMAL -> StyleSpec(listOf(Color.Black, Color.Black), Color.Black, Color.Transparent, 0, heroSize = 104)
    UiStyle.ORANGE -> StyleSpec(listOf(c(0xFFEF6C35), c(0xFFB9481C)), c(0x2EFFFFFF), line, 18, leftHero = true, heroSize = 112)
    UiStyle.TORONTO -> StyleSpec(listOf(c(0xFF2E335A), c(0xFF1C1B33)), c(0xFF342F66), Color.Transparent, 30, leftHero = true, thin = false)
    UiStyle.COZY_HOUSE -> StyleSpec(listOf(c(0xFF2E335A), c(0xFF5B3A8C)), c(0x66271F52), c(0x55B59CFF), 22, Scene.HOUSE)
    UiStyle.PASTEL -> StyleSpec(listOf(c(0xFF9B8CE0), c(0xFFD9809A), c(0xFFC9906F)), glass, c(0x66FFFFFF), 20)
    UiStyle.BOLD_GRID -> StyleSpec(listOf(c(0xFF4A7BD0), c(0xFF2F5BAA)), Color.Transparent, c(0x80FFFFFF), 0, leftHero = true, thin = false)
    UiStyle.THUNDER_3D -> StyleSpec(listOf(c(0xFF2B3A7A), c(0xFF0A0E2A)), c(0x221E90FF), c(0x554C8DFF), 24, Scene.STARS, heroSize = 120, thin = false)
    UiStyle.SUNSET -> StyleSpec(listOf(c(0xFF0A2A5E), c(0xFF8A4A8C), c(0xFFD9606A)), glass, line, 22, Scene.HOUSE, leftHero = true, heroSize = 112)
    UiStyle.DARK_CARDS -> StyleSpec(listOf(c(0xFF121214), c(0xFF121214)), c(0xFF222226), Color.Transparent, 18, leftHero = true, heroSize = 72)
    UiStyle.ATMOSPHERIC -> StyleSpec(listOf(c(0xFF4C6E8F), c(0xFF8FA7BC), c(0xFF53687D)), c(0x26FFFFFF), c(0x30FFFFFF), 32, Scene.HILLS)
    UiStyle.BENTO -> StyleSpec(listOf(c(0xFF05070F), c(0xFF0E1426)), c(0xFF161D33), c(0x333D8BFF), 14, Scene.STARS, leftHero = true)
    UiStyle.FROSTED -> StyleSpec(listOf(c(0xFF6D8294), c(0xFF46586A)), c(0x30FFFFFF), c(0x66FFFFFF), 40)
    UiStyle.EDITORIAL -> StyleSpec(listOf(c(0xFF1B1A17), c(0xFF1B1A17)), Color.Transparent, c(0xAAE8C468), 2, leftHero = true, heroSize = 128, thin = false)
    UiStyle.AURORA -> StyleSpec(listOf(c(0xFF07122B), c(0xFF0F5E5A), c(0xFF3B2A6B)), c(0x22FFFFFF), c(0x5570FFD0), 26, Scene.STARS)
    UiStyle.DAY_SHEET -> StyleSpec(listOf(c(0xFF5B8FE8), c(0xFFA9C8F5), c(0xFF4B5C9E)), c(0x40102050), line, 26, Scene.HILLS)
    UiStyle.TILE_DECK -> StyleSpec(listOf(c(0xFF14123A), c(0xFF3A2A78)), c(0x59201A55), c(0x55A99CFF), 18, Scene.STARS)
    UiStyle.LIGHT_CARDS -> StyleSpec(listOf(c(0xFF5FA8E8), c(0xFF86BEEA), c(0xFF4C7FB8)), c(0x33FFFFFF), c(0x80FFFFFF), 28)
    UiStyle.GRAPH_HOME -> StyleSpec(listOf(c(0xFF1565D8), c(0xFF3FA0F0), c(0xFF0D2E6E)), c(0x26FFFFFF), line, 20)
    UiStyle.CITY_CARDS -> StyleSpec(listOf(c(0xFF1B1538), c(0xFF2B1F55)), c(0x552E2470), c(0x44B7A8FF), 24, Scene.STARS)
    UiStyle.ROYAL_BLUE -> StyleSpec(listOf(c(0xFF182E91), c(0xFF182E91)), c(0x1AFFFFFF), line, 22)
    UiStyle.NEON_PULSE -> StyleSpec(listOf(c(0xFF10002B), c(0xFF240046), c(0xFF3C096C)), c(0x4422D3EE), c(0xAA22D3EE), 28, Scene.STARS, leftHero = true, heroSize = 104, thin = false)
    UiStyle.OCEAN_DEPTH -> StyleSpec(listOf(c(0xFF031B35), c(0xFF075985), c(0xFF0F766E)), c(0x5538BDF8), c(0x665EEAD4), 32, Scene.HILLS, heroSize = 100)
    UiStyle.SOLAR_GLOW -> StyleSpec(listOf(c(0xFF241044), c(0xFF7C2D12), c(0xFFD97706)), c(0x44F59E0B), c(0x88FDE68A), 26, Scene.HOUSE, leftHero = true, heroSize = 116, thin = false)
    UiStyle.MONOCHROME -> StyleSpec(listOf(c(0xFF050505), c(0xFF171717), c(0xFF262626)), c(0xFF171717), c(0xFF525252), 10, heroSize = 112, thin = false)
    UiStyle.CYBER_GRID -> StyleSpec(listOf(c(0xFF050816), c(0xFF111827), c(0xFF1E1B4B)), c(0x5522D3EE), c(0xAA8B5CF6), 12, Scene.STARS, leftHero = true, heroSize = 108, thin = false)
    UiStyle.PAPER_FORECAST -> StyleSpec(listOf(c(0xFF292524), c(0xFF44403C), c(0xFF57534E)), c(0xFF3B332D), c(0xFFBFA27A), 6, leftHero = true, heroSize = 120, thin = false)
    UiStyle.MINT_FRESH -> StyleSpec(listOf(c(0xFF022C22), c(0xFF065F46), c(0xFF0F766E)), c(0x5534D399), c(0x886AEEBF), 24, Scene.HILLS, heroSize = 92)
    UiStyle.LAVENDER_DREAM -> StyleSpec(listOf(c(0xFF1E1B4B), c(0xFF4C1D95), c(0xFF6B21A8)), c(0x555E3A9E), c(0x88C4B5FD), 30, Scene.STARS, heroSize = 108)
    UiStyle.DESERT_DUSK -> StyleSpec(listOf(c(0xFF27130B), c(0xFF78350F), c(0xFFB45309)), c(0x557C2D12), c(0x88FBBF24), 18, Scene.HOUSE, leftHero = true, heroSize = 112, thin = false)
    UiStyle.CRYSTAL_GLASS -> StyleSpec(listOf(c(0xFF243B55), c(0xFF416A8A), c(0xFF6B8EAA)), c(0x33FFFFFF), c(0x99E0F2FE), 36, Scene.HILLS, heroSize = 100)
    UiStyle.ORBITAL -> StyleSpec(listOf(c(0xFF06142D), c(0xFF17345B), c(0xFF081326)), c(0x442D5B9A), c(0x667DD3FC), 28, Scene.STARS, heroSize = 94)
    UiStyle.RADAR_SWEEP -> StyleSpec(listOf(c(0xFF031B19), c(0xFF064B3F), c(0xFF071A2C)), c(0x4434D399), c(0x8878F0C0), 10, Scene.STARS, leftHero = true, heroSize = 84, thin = false)
    UiStyle.HORIZON_FLOW -> StyleSpec(listOf(c(0xFF172B4D), c(0xFF3D587B), c(0xFF895F6C)), c(0x3349B8E8), c(0x667CC7E8), 30, Scene.HILLS, heroSize = 92)
    UiStyle.MOSAIC_X -> StyleSpec(listOf(c(0xFF1A1034), c(0xFF3D1B67), c(0xFF17264C)), c(0x554C3280), c(0x995B8CEB), 16, Scene.STARS, leftHero = true, heroSize = 92, thin = false)
    UiStyle.TERMINAL -> StyleSpec(listOf(c(0xFF020B09), c(0xFF071B16), c(0xFF020907)), c(0xFF0A2119), c(0xFF26785C), 4, Scene.NONE, leftHero = true, heroSize = 82, thin = false)
    UiStyle.AERO_BOARD -> StyleSpec(listOf(c(0xFF0C192A), c(0xFF1B3048), c(0xFF14243A)), c(0xFF20364F), c(0xFF4D789A), 8, Scene.NONE, leftHero = true, heroSize = 88, thin = false)
    UiStyle.NORDIC_AIR -> StyleSpec(listOf(c(0xFF092637), c(0xFF17465B), c(0xFF102D43)), c(0x554C829A), c(0x888CD9E8), 36, Scene.HILLS, heroSize = 100)
    UiStyle.SUNROOM -> StyleSpec(listOf(c(0xFF3B1823), c(0xFF8B3E31), c(0xFFD88A4B)), c(0x553E2535), c(0x88F6B66A), 26, Scene.HOUSE, leftHero = true, heroSize = 108, thin = false)
    UiStyle.TIDAL_WAVE -> StyleSpec(listOf(c(0xFF031C35), c(0xFF075985), c(0xFF0E7490)), c(0x4438BDF8), c(0x8867E8F9), 32, Scene.HILLS, heroSize = 96)
}

val LocalUiStyle = staticCompositionLocalOf { UiStyle.CLASSIC }

@Composable
private fun T(s: String, size: Int = 14, dim: Boolean = false, bold: Boolean = false) =
    Text(s, color = Color.White.copy(alpha = if (dim) 0.7f else 1f), fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
fun SceneLayer(scene: Scene, isDay: Boolean) {
    if (scene == Scene.NONE) return
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (!isDay || scene == Scene.STARS) repeat(70) { i ->
            drawCircle(Color.White.copy(alpha = 0.6f), 1f + i % 3, Offset((i * 137 % 101) / 101f * w, (i * 71 % 97) / 97f * h * 0.6f))
        }
        if (scene != Scene.STARS) {
            val hill = Path().apply {
                moveTo(0f, h * 0.82f)
                cubicTo(w * 0.3f, h * 0.74f, w * 0.6f, h * 0.9f, w, h * 0.79f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(hill, Color(0xFF3F6B24).copy(alpha = 0.85f))
        }
        if (scene == Scene.HOUSE) {
            val x = w * 0.3f
            val y = h * 0.74f
            val s = w * 0.4f
            drawRect(Color(0xFF26264A), Offset(x, y), Size(s, s * 0.45f))
            drawPath(Path().apply { moveTo(x - 20f, y); lineTo(x + s / 2, y - s * 0.35f); lineTo(x + s + 20f, y); close() }, Color(0xFFB98BC4))
            listOf(0.15f, 0.65f).forEach { drawRect(Color(0xFFFFD77A), Offset(x + s * it, y + s * 0.12f), Size(s * 0.18f, s * 0.2f)) }
        }
    }
}

@Composable
fun StyledHero(b: WeatherBundle, p: UserPreferences, style: UiStyle) {
    val s = style.spec
    val now = b.current
    val align = if (s.leftHero) Alignment.Start else Alignment.CenterHorizontally
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = align) {
        if (style != UiStyle.AMOLED_MINIMAL) WeatherIcon(now.weatherCode, now.isDay, if (style == UiStyle.THUNDER_3D) 180.dp else 110.dp)
        Text(F.formatTemp(now.tempC, p.tempUnit, true), color = Color.White, fontSize = s.heroSize.sp,
            fontWeight = if (s.thin) FontWeight.Light else FontWeight.Bold)
        T(F.getWmoCondition(now.weatherCode, p.language), 18)
        b.daily.firstOrNull()?.let {
            T("↑ ${F.formatTemp(it.maxTempC, p.tempUnit)}   ↓ ${F.formatTemp(it.minTempC, p.tempUnit)}", dim = true)
            if (style == UiStyle.AMOLED_MINIMAL) {
                Spacer(Modifier.height(32.dp))
                WeatherIcon(now.weatherCode, now.isDay, 140.dp)
                T("🌅 ${epochText(it.sunriseIso, if (p.use24Hour) "HH:mm" else "h:mm a")}    🌇 ${epochText(it.sunsetIso, if (p.use24Hour) "HH:mm" else "h:mm a")}", dim = true)
            }
        }
        T("Feels like ${F.formatTemp(now.feelsLikeC, p.tempUnit)}", dim = true)
    }
}

/** Extra modules taken from the reference designs. Shown for every non-classic style. */
@Composable
fun StyleExtras(b: WeatherBundle, p: UserPreferences) {
    val now = b.current
    val rain = b.hourly.take(12).maxOfOrNull { it.precipProbPercent } ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassContainer {
            T("✨ Smart summary", bold = true)
            T(F.getWmoCondition(now.weatherCode, p.language) + " right now")
            T(if (rain >= 40) "☔ Rain likely ($rain%), keep an umbrella nearby" else "🌂 Low chance of rain ($rain%)")
            T("👕 " + F.getClothingAdvice(now.tempC, rain, now.windSpeedKmh))
        }
        GlassContainer {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("💧 Humidity" to "${now.humidityPercent}%", "👁 Visibility" to "${now.visibilityKm.roundToInt()} km",
                    "🌡 Dew point" to F.formatTemp(now.dewPointC, p.tempUnit)).forEach { (k, v) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { T(v, 22, bold = true); T(k, 12, true) }
                }
            }
        }
        GlassContainer {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T("Wind", bold = true)
                    T(F.formatWind(now.windSpeedKmh, p.windUnit), 26)
                    T("Gusts ${F.formatWind(now.windGustsKmh, p.windUnit)}", dim = true)
                    T(F.getWindDirectionLabel(now.windDirectionDeg), dim = true)
                }
                Canvas(Modifier.size(96.dp)) {
                    drawCircle(Color.White.copy(alpha = 0.4f), style = Stroke(10f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 9f))))
                    // API gives the direction the wind comes from
                    rotate(now.windDirectionDeg.toFloat()) {
                        drawLine(Color.White, Offset(center.x, size.height * 0.85f), Offset(center.x, size.height * 0.15f), 6f, StrokeCap.Round)
                        drawCircle(Color(0xFFFF8A4C), 9f, Offset(center.x, size.height * 0.15f))
                    }
                }
            }
        }
        GaugeBar("☀️ UV index", "${now.uvIndex.roundToInt()}", (now.uvIndex / 11.0).toFloat(),
            when { now.uvIndex < 3 -> "Low risk"; now.uvIndex < 6 -> "Wear sunscreen"; now.uvIndex < 8 -> "High: cover up"; else -> "Avoid midday sun" })
        GaugeBar("🧭 Pressure", F.formatPressure(now.pressureHpa, p.pressureUnit), ((now.pressureHpa - 970) / 70).toFloat(),
            if (now.pressureTrend3h >= 0) "Rising or steady" else "Falling")
        GlassContainer {
            T("Temperature range", bold = true)
            val days = b.daily.take(10)
            val lo = days.minOfOrNull { it.minTempC } ?: 0.0
            val span = ((days.maxOfOrNull { it.maxTempC } ?: 1.0) - lo).coerceAtLeast(1.0)
            days.forEach { d ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(52.dp)) { T(epochText(d.dateIso, "EEE d MMM"), 12, true) }
                    Box(Modifier.width(44.dp)) { T(F.formatTemp(d.minTempC, p.tempUnit), 12) }
                    Canvas(Modifier.weight(1f).height(6.dp)) {
                        val a = ((d.minTempC - lo) / span).toFloat() * size.width
                        val z = ((d.maxTempC - lo) / span).toFloat() * size.width
                        drawLine(Color.White.copy(alpha = 0.2f), Offset(0f, center.y), Offset(size.width, center.y), size.height, StrokeCap.Round)
                        drawLine(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFFFFB020)), 0f, size.width), Offset(a, center.y), Offset(z, center.y), size.height, StrokeCap.Round)
                    }
                    Spacer(Modifier.width(8.dp))
                    T(F.formatTemp(d.maxTempC, p.tempUnit), 12)
                }
            }
        }
    }
}

@Composable
private fun GaugeBar(title: String, value: String, fraction: Float, note: String) = GlassContainer {
    T(title, bold = true)
    T(value, 28)
    Canvas(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(5.dp)) {
        drawLine(Brush.horizontalGradient(listOf(Color.Green, Color.Yellow, Color.Red, Color.Magenta)),
            Offset(0f, center.y), Offset(size.width, center.y), size.height, StrokeCap.Round)
        drawCircle(Color.White, 10f, Offset(fraction.coerceIn(0f, 1f) * size.width, center.y))
    }
    T(note, 12, true)
}
