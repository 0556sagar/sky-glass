package com.skyglass.app.ui.styles

import com.skyglass.app.data.remote.OpenMeteoClient
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.model.*
import com.skyglass.app.utils.SkyGlassFormatters as F
import kotlin.math.roundToInt

val UiStyle.hasOwnLayout: Boolean get() = this in listOf(UiStyle.DAY_SHEET, UiStyle.TILE_DECK, UiStyle.LIGHT_CARDS, UiStyle.GRAPH_HOME, UiStyle.CITY_CARDS)

private val ink = Color(0xFF172033)

@Composable
private fun S(s: String, size: Int = 14, color: Color = Color.White, bold: Boolean = false) =
    Text(s, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
private fun Tile(title: String, value: String, note: String, modifier: Modifier) {
    Column(modifier.height(112.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x59201A55))
        .border(1.dp, Color(0x55A99CFF), RoundedCornerShape(18.dp)).padding(12.dp)) {
        S(title, 11, Color(0xB3FFFFFF)); S(value, 24, bold = true)
        Spacer(Modifier.weight(1f)); S(note, 11, Color(0xB3FFFFFF))
    }
}

/** Home screen top for the two layouts that differ from the others in structure. */
@Composable
fun LayoutTop(b: WeatherBundle, p: UserPreferences, style: UiStyle, cities: List<SavedCity>, onCity: (SavedCity) -> Unit) {
    when (style) {
        UiStyle.LIGHT_CARDS -> return LightTop(b, p)
        UiStyle.GRAPH_HOME -> return GraphTop(b, p)
        UiStyle.CITY_CARDS -> return CityTop(b, p, cities, onCity)
        else -> Unit
    }
    val now = b.current
    val today = b.daily.firstOrNull()
    val temp = F.formatTemp(now.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(now.weatherCode, p.language)
    val clock = if (p.use24Hour) "HH:mm" else "h:mm a"

    if (style == UiStyle.DAY_SHEET) {
        // Big temperature over the landscape, white sheet with the next hours.
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S(temp, 96); S("It's $condition", 18) }
                WeatherIcon(now.weatherCode, now.isDay, 110.dp)
            }
            Spacer(Modifier.height(120.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                .background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                S("Weather today", 16, ink, true)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    b.hourly.take(24).forEach { h ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            S(F.formatEpochTime(h.epochSeconds, p.use24Hour), 11, ink)
                            Box(Modifier.padding(6.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF3B6FE0)).padding(4.dp)) {
                                WeatherIcon(h.weatherCode, h.isDay, 32.dp)
                            }
                            S(F.formatTemp(h.tempC, p.tempUnit), 20, ink)
                        }
                    }
                }
            }
        }
    } else {
        // Centred hero, then a two column deck of tiles.
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                WeatherIcon(now.weatherCode, now.isDay, 150.dp)
                S(temp, 72, bold = true); S(condition, 16)
                today?.let { S("H:${F.formatTemp(it.maxTempC, p.tempUnit)}  L:${F.formatTemp(it.minTempC, p.tempUnit)}") }
            }
            val pair = Arrangement.spacedBy(10.dp)
            Row(horizontalArrangement = pair) {
                Tile("UV INDEX", "${now.uvIndex.roundToInt()}", if (now.uvIndex < 3) "Low" else if (now.uvIndex < 6) "Moderate" else "High", Modifier.weight(1f))
                Tile("SUNRISE", today?.let { epochText(it.sunriseIso, clock) } ?: "--",
                    "Sunset: " + (today?.let { epochText(it.sunsetIso, clock) } ?: "--"), Modifier.weight(1f))
            }
            Row(horizontalArrangement = pair) {
                Tile("WIND", F.formatWind(now.windSpeedKmh, p.windUnit), F.getWindDirectionLabel(now.windDirectionDeg), Modifier.weight(1f))
                Tile("RAINFALL", "%.1f mm".format(today?.precipSumMm ?: 0.0), "expected today", Modifier.weight(1f))
            }
            Row(horizontalArrangement = pair) {
                Tile("FEELS LIKE", F.formatTemp(now.feelsLikeC, p.tempUnit), "right now", Modifier.weight(1f))
                Tile("HUMIDITY", "${now.humidityPercent}%", "Dew point " + F.formatTemp(now.dewPointC, p.tempUnit), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LightTop(b: WeatherBundle, p: UserPreferences) {
    val now = b.current
    val card = Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(card.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                S(F.formatTemp(now.tempC, p.tempUnit, true), 64, ink, true)
                S(F.getWmoCondition(now.weatherCode, p.language), 16, ink)
                S("Feels like " + F.formatTemp(now.feelsLikeC, p.tempUnit), 13, ink)
            }
            WeatherIcon(now.weatherCode, now.isDay, 100.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Wind" to F.formatWind(now.windSpeedKmh, p.windUnit), "Humidity" to "${now.humidityPercent}%",
                "UV" to "${now.uvIndex.roundToInt()}").forEach { (k, v) ->
                Column(card.weight(1f).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    S(v, 18, ink, true); S(k, 12, ink)
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            b.daily.take(7).forEach { d ->
                Column(card.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    S(epochText(d.dateIso, "EEE"), 12, ink)
                    Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF4C7FB8)).padding(4.dp)) { WeatherIcon(d.weatherCode, true, 30.dp) }
                    S(F.formatTemp(d.maxTempC, p.tempUnit), 18, ink, true)
                }
            }
        }
    }
}

@Composable
private fun GraphTop(b: WeatherBundle, p: UserPreferences) {
    val now = b.current
    val hours = b.hourly.take(24)
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeatherIcon(now.weatherCode, now.isDay, 110.dp)
            Spacer(Modifier.width(12.dp))
            Column { S(F.formatTemp(now.tempC, p.tempUnit, true), 64, bold = true); S(F.getWmoCondition(now.weatherCode, p.language), 15) }
        }
        S("Today", 18, bold = true)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            val low = hours.minOfOrNull { it.tempC } ?: 0.0
            val span = ((hours.maxOfOrNull { it.tempC } ?: 1.0) - low).coerceAtLeast(1.0)
            fun level(t: Double) = (1.0 - (t - low) / span).toFloat()
            hours.forEachIndexed { i, h ->
                Column(Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    S(F.formatTemp(h.tempC, p.tempUnit), 13)
                    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                        fun y(t: Double) = 8f + level(t) * (size.height - 16f)
                        val mid = Offset(size.width / 2, y(h.tempC))
                        hours.getOrNull(i - 1)?.let { drawLine(Color.White, Offset(0f, y((it.tempC + h.tempC) / 2)), mid, 5f) }
                        hours.getOrNull(i + 1)?.let { drawLine(Color.White, mid, Offset(size.width, y((it.tempC + h.tempC) / 2)), 5f) }
                        drawCircle(Color.White, 7f, mid)
                    }
                    S("${h.precipProbPercent}%", 11)
                    S(F.formatEpochTime(h.epochSeconds, p.use24Hour), 11)
                }
            }
        }
    }
}

@Composable
private fun CityTop(b: WeatherBundle, p: UserPreferences, cities: List<SavedCity>, onCity: (SavedCity) -> Unit) {
    var others by remember { mutableStateOf(mapOf<String, WeatherBundle>()) }
    LaunchedEffect(cities) {
        val client = OpenMeteoClient()
        cities.take(6).forEach { city ->
            client.fetchCompleteWeather(city.latitude, city.longitude, city.name).getOrNull()?.let { others = others + (city.id to it) }
        }
    }
    @Composable
    fun Big(name: String, w: WeatherBundle?, modifier: Modifier) {
        Row(modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 72.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF5B3FA8), Color(0xFF2B1F55)))).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                S(w?.let { F.formatTemp(it.current.tempC, p.tempUnit) } ?: "…", 48)
                w?.daily?.firstOrNull()?.let { S("H:${F.formatTemp(it.maxTempC, p.tempUnit)}  L:${F.formatTemp(it.minTempC, p.tempUnit)}", 12) }
                S(name, 16, bold = true)
            }
            w?.let { WeatherIcon(it.current.weatherCode, it.current.isDay, 96.dp) }
        }
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Big(b.locationName, b, Modifier)
        cities.take(6).filter { it.name != b.locationName }.forEach { city ->
            Big(city.name, others[city.id], Modifier.clickable { onCity(city) })
        }
    }
}
