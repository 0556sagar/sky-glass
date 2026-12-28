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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.model.*
import com.skyglass.app.utils.SkyGlassFormatters as F
import kotlin.math.roundToInt

val UiStyle.hasOwnLayout: Boolean get() = this in listOf(
    UiStyle.DAY_SHEET, UiStyle.TILE_DECK, UiStyle.LIGHT_CARDS, UiStyle.GRAPH_HOME, UiStyle.CITY_CARDS,
    UiStyle.ORBITAL, UiStyle.RADAR_SWEEP, UiStyle.HORIZON_FLOW, UiStyle.MOSAIC_X, UiStyle.TERMINAL,
    UiStyle.AERO_BOARD, UiStyle.NORDIC_AIR, UiStyle.SUNROOM, UiStyle.TIDAL_WAVE
)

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

@Composable
private fun MetricTile(label: String, value: String, note: String, modifier: Modifier = Modifier,
                       color: Color = Color(0x33FFFFFF), radius: Int = 16) {
    val shape = RoundedCornerShape(radius.dp)
    Column(modifier.clip(shape).background(color).border(1.dp, Color.White.copy(alpha = 0.14f), shape).padding(10.dp)) {
        S(label.uppercase(), 9, Color.White.copy(alpha = 0.7f), true)
        S(value, 21, Color.White, true)
        if (note.isNotBlank()) S(note, 10, Color.White.copy(alpha = 0.7f))
    }
}

@Composable
private fun HeroNumber(b: WeatherBundle, p: UserPreferences, size: Int = 68, bold: Boolean = true) {
    S(F.formatTemp(b.current.tempC, p.tempUnit, true), size, Color.White, bold)
    S(F.getWmoCondition(b.current.weatherCode, p.language), 14)
}

@Composable
fun LayoutTop(b: WeatherBundle, p: UserPreferences, style: UiStyle, cities: List<SavedCity>, onCity: (SavedCity) -> Unit) {
    when (style) {
        UiStyle.LIGHT_CARDS -> return LightTop(b, p)
        UiStyle.GRAPH_HOME -> return GraphTop(b, p)
        UiStyle.CITY_CARDS -> return CityTop(b, p, cities, onCity)
        else -> Unit
    }
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

    when (style) {
        UiStyle.CLASSIC -> Unit
        UiStyle.NIGHT_SKY -> Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            S("TONIGHT'S SKY", 10, Color(0xFFB8C7FF), true); WeatherIcon(w.weatherCode, w.isDay, 126.dp)
            HeroNumber(b, p, 82); S("H $high  •  L $low", 12, Color(0xFFB8C7FF))
            Row(horizontalArrangement = gap) {
                MetricTile("Humidity", humidity, "", Modifier.weight(1f), Color(0x55202D62), 24)
                MetricTile("Wind", wind, "", Modifier.weight(1f), Color(0x55202D62), 24)
                MetricTile("UV", uv, "", Modifier.weight(1f), Color(0x55202D62), 24)
            }
        }
        UiStyle.SKYCAST -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S("LIVE CONDITIONS", 10, Color(0xFFB8E9FF), true); HeroNumber(b, p, 62) }
                WeatherIcon(w.weatherCode, w.isDay, 112.dp)
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x22FFFFFF)).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween) { S("HIGH $high"); S("LOW $low"); S("WIND $wind") }
        }
        UiStyle.FOREST -> Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WeatherIcon(w.weatherCode, w.isDay, 116.dp); Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { S("FOREST WEATHER", 10, Color(0xFFB7E4A8), true); HeroNumber(b, p, 56)
                S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 12); S("Humidity $humidity  •  Wind $wind", 11) }
        }
        UiStyle.AMOLED_MINIMAL -> Column(Modifier.fillMaxWidth().padding(20.dp)) {
            S("NOW / ${b.locationName.uppercase()}", 10, Color.LightGray, true); Spacer(Modifier.height(16.dp))
            S(temp, 104, Color.White, false); S(condition.uppercase(), 12, Color.LightGray)
            Spacer(Modifier.height(20.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                S("H $high"); S("L $low"); S("UV $uv")
            }
            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(1.dp).background(Color.DarkGray))
            S("WIND $wind     HUMIDITY $humidity", 11, Color.LightGray)
        }
        UiStyle.ORANGE -> Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Color(0x33FFFFFF)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { S("SUNNY SIDE", 10, Color(0xFFFFE2B7), true); HeroNumber(b, p, 66); S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 12) }
            WeatherIcon(w.weatherCode, w.isDay, 112.dp)
        }
        UiStyle.TORONTO -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50.dp)).background(Color(0x553F3B77)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { HeroNumber(b, p, 58); S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11) }
                WeatherIcon(w.weatherCode, w.isDay, 84.dp)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("High", high, "Today", Modifier.weight(1f), Color(0x663B347A), 40)
                MetricTile("Low", low, "Today", Modifier.weight(1f), Color(0x663B347A), 40)
                MetricTile("Wind", wind, "Now", Modifier.weight(1f), Color(0x663B347A), 40)
            }
        }
        UiStyle.COZY_HOUSE -> Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            S("A LITTLE WEATHER UPDATE", 10, Color(0xFFE4D5FF), true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIcon(w.weatherCode, w.isDay, 92.dp); Column(Modifier.weight(1f)) { HeroNumber(b, p, 62); S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 12) }
            }
            MetricTile("Today's comfort", condition, "High $high  •  Low $low", Modifier.fillMaxWidth(), Color(0x663D2E70), 22)
        }
        UiStyle.PASTEL -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            S("a soft forecast", 13, Color(0xFFFFE6F0))
            Box(Modifier.padding(10.dp).clip(RoundedCornerShape(32.dp)).background(Color(0x33FFFFFF)).padding(10.dp)) { WeatherIcon(w.weatherCode, w.isDay, 104.dp) }
            HeroNumber(b, p, 74, false)
            Row(horizontalArrangement = gap) {
                MetricTile("Wind", wind, "", Modifier.weight(1f), Color(0x44FFFFFF), 30)
                MetricTile("Humidity", humidity, "", Modifier.weight(1f), Color(0x44FFFFFF), 30)
                MetricTile("UV", uv, "", Modifier.weight(1f), Color(0x44FFFFFF), 30)
            }
        }
        UiStyle.BOLD_GRID -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S("WEATHER / 001", 10, Color(0xFFE0ECFF), true); HeroNumber(b, p, 72) }
                WeatherIcon(w.weatherCode, w.isDay, 90.dp)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("UV", uv, "INDEX", Modifier.weight(1f), Color(0x443B82F6), 4)
                MetricTile("WIND", wind, "SPEED", Modifier.weight(1f), Color(0x443B82F6), 4)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HIGH", high, "MAX", Modifier.weight(1f), Color(0x443B82F6), 4)
                MetricTile("LOW", low, "MIN", Modifier.weight(1f), Color(0x443B82F6), 4)
            }
        }
        UiStyle.THUNDER_3D -> Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            S("STORM WATCH", 11, Color(0xFFB8C8FF), true); WeatherIcon(w.weatherCode, w.isDay, 158.dp)
            HeroNumber(b, p, 76); S("WIND GUSTS ${F.formatWind(w.windGustsKmh, p.windUnit)}", 12)
            S("PRESSURE ${F.formatPressure(w.pressureHpa, p.pressureUnit)}", 11)
        }
        UiStyle.SUNSET -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            S("GOLDEN HOUR", 10, Color(0xFFFFD6B0), true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { HeroNumber(b, p, 72); S("H $high / L $low", 12) }
                WeatherIcon(w.weatherCode, w.isDay, 104.dp)
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0x33FFFFFF)).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                S("SUNRISE " + (d?.let { epochText(it.sunriseIso, if (p.use24Hour) "HH:mm" else "h:mm a") } ?: "--"), 10)
                S("SUNSET " + (d?.let { epochText(it.sunsetIso, if (p.use24Hour) "HH:mm" else "h:mm a") } ?: "--"), 10)
            }
        }
        UiStyle.DARK_CARDS -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF222226)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { HeroNumber(b, p, 58); S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11, Color.LightGray) }
                WeatherIcon(w.weatherCode, w.isDay, 80.dp)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HUMIDITY", humidity, "", Modifier.weight(1f), Color(0xFF222226), 14)
                MetricTile("WIND", wind, "", Modifier.weight(1f), Color(0xFF222226), 14)
                MetricTile("UV", uv, "", Modifier.weight(1f), Color(0xFF222226), 14)
            }
        }
        UiStyle.ROYAL_BLUE -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.clip(RoundedCornerShape(100.dp)).background(Color(0x332F62D0)).padding(14.dp)) { WeatherIcon(w.weatherCode, w.isDay, 100.dp) }
            HeroNumber(b, p, 72)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) { S("↑ $high"); S("↓ $low"); S("◉ $uv UV") }
        }
        UiStyle.ATMOSPHERIC -> Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(32.dp))
            .background(Color(0x22FFFFFF)).border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(32.dp)).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { S("ATMOSPHERE", 10, Color(0xFFDCEEFF), true); HeroNumber(b, p, 58); S("Wind $wind", 12) }
            WeatherIcon(w.weatherCode, w.isDay, 100.dp)
        }
        UiStyle.BENTO -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1.3f).clip(RoundedCornerShape(18.dp)).background(Color(0xFF161D33)).padding(14.dp)) {
                    S("CURRENT", 9, Color(0xFF9DBBFF), true); HeroNumber(b, p, 58)
                }
                Column(Modifier.weight(0.7f).clip(RoundedCornerShape(18.dp)).background(Color(0xFF26304B)).padding(12.dp)) {
                    WeatherIcon(w.weatherCode, w.isDay, 62.dp); S(condition, 10)
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("UV", uv, "", Modifier.weight(1f), Color(0xFF1B2C4B), 18)
                MetricTile("WIND", wind, "", Modifier.weight(1f), Color(0xFF1B2C4B), 18)
                MetricTile("HUMIDITY", humidity, "", Modifier.weight(1f), Color(0xFF1B2C4B), 18)
            }
        }
        UiStyle.FROSTED -> Column(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(34.dp))
            .background(Color(0x33FFFFFF)).border(1.dp, Color(0x77FFFFFF), RoundedCornerShape(34.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { S("LIVE", 10); S("FROSTED GLASS", 10) }
            WeatherIcon(w.weatherCode, w.isDay, 112.dp); HeroNumber(b, p, 72, false)
            S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}  •  Humidity $humidity", 12)
        }
        UiStyle.EDITORIAL -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            S("THE DAILY WEATHER REPORT", 10, Color(0xFFE8C468), true)
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) { S("01 / NOW", 10, Color(0xFFE8C468)); S(temp, 86, Color.White, false) }
                WeatherIcon(w.weatherCode, w.isDay, 76.dp)
            }
            S(condition, 18); Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE8C468)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { S("HIGH $high"); S("LOW $low"); S("WIND $wind") }
        }
        UiStyle.AURORA -> Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            S("AURORA / SKY CONDITIONS", 10, Color(0xFF9CFBE4), true); WeatherIcon(w.weatherCode, w.isDay, 118.dp)
            HeroNumber(b, p, 74)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0x2238FFD1)).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround) { S("H $high"); S("L $low"); S("UV $uv") }
        }
        UiStyle.DAY_SHEET -> Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { HeroNumber(b, p, 86); S("H $high  •  L $low", 12) }
                WeatherIcon(w.weatherCode, w.isDay, 110.dp)
            }
            Spacer(Modifier.height(96.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                .background(Color.White).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                S("Weather today", 16, ink, true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    b.hourly.take(24).forEach { h -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        S(F.formatEpochTime(h.epochSeconds, p.use24Hour), 11, ink); WeatherIcon(h.weatherCode, h.isDay, 32.dp)
                        S(F.formatTemp(h.tempC, p.tempUnit), 20, ink)
                    } }
                }
            }
        }
        UiStyle.TILE_DECK -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S("TILE DECK", 10, Color(0xFFC4B5FD), true); HeroNumber(b, p, 68) }
                WeatherIcon(w.weatherCode, w.isDay, 104.dp)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("UV", uv, "Index", Modifier.weight(1f), Color(0x59201A55), 16)
                MetricTile("WIND", wind, "Speed", Modifier.weight(1f), Color(0x59201A55), 16)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HIGH", high, "Today", Modifier.weight(1f), Color(0x59201A55), 16)
                MetricTile("LOW", low, "Today", Modifier.weight(1f), Color(0x59201A55), 16)
            }
        }
        UiStyle.NEON_PULSE -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S("SYSTEM ONLINE", 10, Color(0xFF22D3EE), true); HeroNumber(b, p, 66) }
                WeatherIcon(w.weatherCode, w.isDay, 94.dp)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("UV / 11", uv, "RADIATION", Modifier.weight(1f), Color(0x4422D3EE), 8)
                MetricTile("WIND", wind, "VECTOR", Modifier.weight(1f), Color(0x4422D3EE), 8)
                MetricTile("HUMIDITY", humidity, "LEVEL", Modifier.weight(1f), Color(0x4422D3EE), 8)
            }
        }
        UiStyle.OCEAN_DEPTH -> Column(Modifier.padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            S("OCEAN CONDITIONS", 10, Color(0xFF99F6E4), true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIcon(w.weatherCode, w.isDay, 100.dp); Column { HeroNumber(b, p, 64); S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11) }
            }
            Box(Modifier.fillMaxWidth().height(22.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, size.height * 0.5f)
                        cubicTo(size.width * 0.25f, 0f, size.width * 0.5f, size.height, size.width * 0.75f, size.height * 0.5f)
                        lineTo(size.width, size.height * 0.5f)
                    }
                    drawPath(path, Color(0xFF5EEAD4), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                }
            }
            S("WIND $wind   •   HUMIDITY $humidity", 12)
        }
        UiStyle.SOLAR_GLOW -> Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { S("SOLAR ENERGY", 10, Color(0xFFFDE68A), true); HeroNumber(b, p, 76); S("UV $uv  •  Humidity $humidity", 11) }
            WeatherIcon(w.weatherCode, w.isDay, 112.dp)
        }
        UiStyle.MONOCHROME -> Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            S("WEATHER / MONO", 10, Color.LightGray, true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                S(temp, 82, Color.White, false); Spacer(Modifier.weight(1f)); WeatherIcon(w.weatherCode, w.isDay, 84.dp)
            }
            S(condition.uppercase(), 12, Color.LightGray)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { S("H $high"); S("L $low"); S("WIND $wind") }
        }
        UiStyle.CYBER_GRID -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0x6622D3EE)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S("NODE / CURRENT", 10, Color(0xFF67E8F9), true); HeroNumber(b, p, 62) }
                WeatherIcon(w.weatherCode, w.isDay, 82.dp)
            }
            Row(horizontalArrangement = gap) {
                MetricTile("TEMP MAX", high, "NODE 01", Modifier.weight(1f), Color(0x5522D3EE), 5)
                MetricTile("TEMP MIN", low, "NODE 02", Modifier.weight(1f), Color(0x5522D3EE), 5)
                MetricTile("UV", uv, "NODE 03", Modifier.weight(1f), Color(0x5522D3EE), 5)
            }
        }
        UiStyle.PAPER_FORECAST -> Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            S("THE WEATHER JOURNAL", 10, Color(0xFFE8C468), true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { S(temp, 78, Color.White, false); S(condition, 14) }
                WeatherIcon(w.weatherCode, w.isDay, 78.dp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFBFA27A)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { S("MAX $high"); S("MIN $low"); S("WIND $wind") }
        }
        UiStyle.MINT_FRESH -> Column(Modifier.padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            S("fresh air, fresh day", 12, Color(0xFF9FF3D0)); WeatherIcon(w.weatherCode, w.isDay, 106.dp); HeroNumber(b, p, 72)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Color(0x5534D399)).padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround) { S("HUM $humidity"); S("UV $uv"); S("WIND $wind") }
        }
        UiStyle.LAVENDER_DREAM -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(Color(0x555E3A9E)).padding(14.dp)) {
                    S("CURRENT", 10, Color(0xFFE9D5FF), true); HeroNumber(b, p, 58)
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(28.dp)).background(Color(0x664C1D95)).padding(12.dp)) {
                    WeatherIcon(w.weatherCode, w.isDay, 64.dp); S(condition, 11)
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HUMIDITY", humidity, "Air", Modifier.weight(1f), Color(0x555E3A9E), 28)
                MetricTile("WIND", wind, "Breeze", Modifier.weight(1f), Color(0x555E3A9E), 28)
            }
        }
        UiStyle.DESERT_DUSK -> Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Color(0x557C2D12)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { S("DESERT / DUSK", 10, Color(0xFFFDE68A), true); HeroNumber(b, p, 66); S("H $high • L $low", 12) }
            WeatherIcon(w.weatherCode, w.isDay, 96.dp)
        }
        UiStyle.CRYSTAL_GLASS -> Column(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(34.dp))
            .background(Color(0x33FFFFFF)).border(1.5.dp, Color(0x99E0F2FE), RoundedCornerShape(34.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { S("CRYSTAL", 10); S("LIVE WEATHER", 10) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIcon(w.weatherCode, w.isDay, 100.dp); Column(Modifier.weight(1f)) { HeroNumber(b, p, 64, false); S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11) }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HIGH", high, "", Modifier.weight(1f), Color(0x33FFFFFF), 28)
                MetricTile("LOW", low, "", Modifier.weight(1f), Color(0x33FFFFFF), 28)
                MetricTile("UV", uv, "", Modifier.weight(1f), Color(0x33FFFFFF), 28)
            }
        }
        UiStyle.ORBITAL -> OrbitalLayout(b, p)
        UiStyle.RADAR_SWEEP -> RadarSweepLayout(b, p)
        UiStyle.HORIZON_FLOW -> HorizonFlowLayout(b, p)
        UiStyle.MOSAIC_X -> MosaicXLayout(b, p)
        UiStyle.TERMINAL -> TerminalLayout(b, p)
        UiStyle.AERO_BOARD -> AeroBoardLayout(b, p)
        UiStyle.NORDIC_AIR -> NordicAirLayout(b, p)
        UiStyle.SUNROOM -> SunroomLayout(b, p)
        UiStyle.TIDAL_WAVE -> TidalWaveLayout(b, p)
        else -> Column(Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WeatherIcon(w.weatherCode, w.isDay, 120.dp); HeroNumber(b, p)
        }
    }
}

@Composable
private fun OrbitalLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().height(228.dp).clip(RoundedCornerShape(28.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF244D7A), Color(0xFF102743), Color(0xFF071326)))),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = minOf(size.width, size.height) * 0.39f
                    drawCircle(Color(0x667DD3FC), r, c, style = Stroke(1.5.dp.toPx()))
                    drawCircle(Color(0x337DD3FC), r * 0.68f, c, style = Stroke(1.dp.toPx()))
                    drawCircle(Color(0x997DD3FC), 4.dp.toPx(), Offset(c.x + r * 0.88f, c.y - r * 0.46f))
                    drawLine(Color(0x557DD3FC), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.dp.toPx())
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    S("ORBITAL / LIVE", 9, Color(0xFF9CCBFF), true)
                    WeatherIcon(w.weatherCode, w.isDay, 72.dp)
                    S(temp, 48, Color.White, true)
                    S(condition, 12, Color(0xFFD8E9FF))
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HIGH", high, "TODAY", Modifier.weight(1f), Color(0x442D5B9A), 20)
                MetricTile("LOW", low, "TODAY", Modifier.weight(1f), Color(0x442D5B9A), 20)
                MetricTile("WIND", wind, "LIVE", Modifier.weight(1f), Color(0x442D5B9A), 20)
            }
        }
}

@Composable
private fun RadarSweepLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    S("RADAR / ACTIVE", 10, Color(0xFF65F0B9), true)
                    HeroNumber(b, p, 58, true)
                    S("Wind vector ${w.windDirectionDeg}°", 11, Color(0xFFB8EBD8))
                }
                Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val c = center
                        val r = size.minDimension * 0.45f
                        drawCircle(Color(0x665EEAD4), r, c, style = Stroke(1.2.dp.toPx()))
                        drawCircle(Color(0x445EEAD4), r * 0.66f, c, style = Stroke(1.dp.toPx()))
                        drawCircle(Color(0x335EEAD4), r * 0.32f, c, style = Stroke(1.dp.toPx()))
                        drawLine(Color(0xAA5EEAD4), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.dp.toPx())
                        drawLine(Color(0xAA5EEAD4), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.dp.toPx())
                        drawLine(Color(0xCC4ADE80), c, Offset(c.x + r * 0.72f, c.y - r * 0.5f), 2.dp.toPx())
                        drawCircle(Color(0xFF86EFAC), 4.dp.toPx(), Offset(c.x + r * 0.36f, c.y - r * 0.24f))
                    }
                    WeatherIcon(w.weatherCode, w.isDay, 44.dp)
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("HUMIDITY", humidity, "AIR", Modifier.weight(1f), Color(0x4434D399), 8)
                MetricTile("UV INDEX", uv, "RISK", Modifier.weight(1f), Color(0x4434D399), 8)
                MetricTile("PRESSURE", F.formatPressure(w.pressureHpa, p.pressureUnit), "HPA", Modifier.weight(1f), Color(0x4434D399), 8)
            }
        }
}

@Composable
private fun HorizonFlowLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF35577C), Color(0xFF263E62), Color(0xFF5C465D))))
                .padding(18.dp)) {
                S("HORIZON / RIGHT NOW", 10, Color(0xFFD8E7FF), true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        S(temp, 72, Color.White, false)
                        S(condition, 14)
                        S("Feels like ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11, Color(0xFFCFDDF0))
                    }
                    WeatherIcon(w.weatherCode, w.isDay, 104.dp)
                }
                Canvas(Modifier.fillMaxWidth().height(26.dp)) {
                    val path = Path().apply {
                        moveTo(0f, size.height * 0.68f)
                        cubicTo(size.width * 0.24f, size.height * 0.1f, size.width * 0.54f, size.height, size.width, size.height * 0.24f)
                    }
                    drawPath(path, Brush.horizontalGradient(listOf(Color(0xFF60A5FA), Color(0xFFFBBF24), Color(0xFFFCA5A5))),
                        style = Stroke(3.dp.toPx()))
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("SUNRISE", d?.let { epochText(it.sunriseIso, if (p.use24Hour) "HH:mm" else "h:mm a") } ?: "--",
                    "GOLDEN", Modifier.weight(1f), Color(0x3349B8E8), 22)
                MetricTile("SUNSET", d?.let { epochText(it.sunsetIso, if (p.use24Hour) "HH:mm" else "h:mm a") } ?: "--",
                    "GOLDEN", Modifier.weight(1f), Color(0x3349B8E8), 22)
                MetricTile("UV", uv, "INDEX", Modifier.weight(1f), Color(0x3349B8E8), 22)
            }
        }
}

@Composable
private fun MosaicXLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(horizontalArrangement = gap) {
                Column(Modifier.weight(1.25f).height(158.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF5B3A9A), Color(0xFF263B73)))).padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween) {
                    S("MOSAIC / NOW", 9, Color(0xFFE8DDFF), true)
                    Column {
                        WeatherIcon(w.weatherCode, w.isDay, 44.dp)
                        S(temp, 52, Color.White, true)
                        S(condition, 11, Color(0xFFE4D8FF))
                    }
                }
                Column(Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("HIGH", high, "MAX TODAY", Modifier.weight(1f).fillMaxWidth(), Color(0x554C3280), 16)
                    MetricTile("LOW", low, "MIN TODAY", Modifier.weight(1f).fillMaxWidth(), Color(0x554C3280), 16)
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("WIND", wind, "DIRECTION ${w.windDirectionDeg}°", Modifier.weight(1f), Color(0x554C3280), 16)
                MetricTile("HUMIDITY", humidity, "AIR", Modifier.weight(1f), Color(0x554C3280), 16)
                MetricTile("UV", uv, "INDEX", Modifier.weight(1f), Color(0x554C3280), 16)
            }
        }
}

@Composable
private fun TerminalLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF04130E)).border(1.dp, Color(0xFF26785C), RoundedCornerShape(8.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                S("> WEATHER_NODE", 10, Color(0xFF4ADE80), true)
                S("● CONNECTED", 9, Color(0xFF86EFAC), true)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF26785C)))
            S("LOCATION: ${b.locationName.uppercase()}", 10, Color(0xFF9CCDB5))
            S("CURRENT_TEMPERATURE", 9, Color(0xFF6BA98A))
            S(temp, 68, Color(0xFF6EE7A0), true)
            S("STATUS: ${condition.uppercase()}", 11, Color(0xFFD1FAE5))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF194B39)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                S("HUM ${humidity}", 10, Color(0xFF86EFAC))
                S("WIND ${wind}", 10, Color(0xFF86EFAC))
                S("UV ${uv}", 10, Color(0xFF86EFAC))
            }
            S("SYS.PRESSURE = ${F.formatPressure(w.pressureHpa, p.pressureUnit)}", 10, Color(0xFF9CCDB5))
        }
}

@Composable
private fun AeroBoardLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF14283F)).border(1.dp, Color(0xFF4D789A), RoundedCornerShape(10.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                S("SKY / DEPARTURES", 10, Color(0xFF9FC7E8), true)
                S("LIVE BOARD", 9, Color(0xFF7DD3FC), true)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    S(temp, 60, Color.White, true)
                    S(condition, 13, Color(0xFFD6E6F5))
                    S("FEELS ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 10, Color(0xFF9FC7E8))
                }
                WeatherIcon(w.weatherCode, w.isDay, 86.dp)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF4D789A)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                S("HIGH  $high", 10, Color(0xFFE0F2FE), true)
                S("LOW  $low", 10, Color(0xFFE0F2FE), true)
                S("WIND  $wind", 10, Color(0xFFE0F2FE), true)
            }
            b.daily.take(2).forEachIndexed { index, day ->
                Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    S(if (index == 0) "TODAY" else "NEXT", 9, Color(0xFF9FC7E8), true)
                    S(F.getWmoCondition(day.weatherCode, p.language).uppercase(), 9)
                    S("${F.formatTemp(day.maxTempC, p.tempUnit)} / ${F.formatTemp(day.minTempC, p.tempUnit)}", 10)
                }
            }
        }
}

@Composable
private fun NordicAirLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1D5569), Color(0xFF0B2F43))))
            .border(1.dp, Color(0x558CD9E8), RoundedCornerShape(34.dp)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            S("NORDIC / WEATHER", 10, Color(0xFFB9EAF3), true)
            Box(Modifier.size(126.dp).clip(RoundedCornerShape(100.dp))
                .background(Color(0x338CD9E8)).border(1.dp, Color(0x668CD9E8), RoundedCornerShape(100.dp)),
                contentAlignment = Alignment.Center) {
                WeatherIcon(w.weatherCode, w.isDay, 92.dp)
            }
            S(temp, 68, Color.White, false)
            S(condition, 15, Color(0xFFD6F3F7))
            S("FEELS ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 10, Color(0xFFB9EAF3))
            Row(horizontalArrangement = gap) {
                MetricTile("WIND", wind, "", Modifier.weight(1f), Color(0x554C829A), 28)
                MetricTile("HUMIDITY", humidity, "", Modifier.weight(1f), Color(0x554C829A), 28)
                MetricTile("UV", uv, "", Modifier.weight(1f), Color(0x554C829A), 28)
            }
        }
}

@Composable
private fun SunroomLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    S("SUNROOM / TODAY", 10, Color(0xFFFFD6A5), true)
                    S(temp, 72, Color(0xFFFFF1DA), false)
                    S(condition, 14, Color(0xFFFFE2C2))
                    S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11, Color(0xFFF8CDAF))
                }
                Box(Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE5A5), Color(0xFFFFA94D), Color(0x00FF8A45))),
                            size.minDimension * 0.47f, center)
                    }
                    WeatherIcon(w.weatherCode, w.isDay, 86.dp)
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("SUNRISE", d?.let { epochText(it.sunriseIso, if (p.use24Hour) "HH:mm" else "h:mm a") } ?: "--",
                    "LOCAL", Modifier.weight(1f), Color(0x553E2535), 18)
                MetricTile("SUNSET", d?.let { epochText(it.sunsetIso, if (p.use24Hour) "HH:mm" else "h:mm a") } ?: "--",
                    "LOCAL", Modifier.weight(1f), Color(0x553E2535), 18)
            }
            MetricTile("UV / SUN EXPOSURE", uv, "INDEX", Modifier.fillMaxWidth(), Color(0x553E2535), 18)
        }
}

@Composable
private fun TidalWaveLayout(b: WeatherBundle, p: UserPreferences) {
    val w = b.current
    val d = b.daily.firstOrNull()
    val high = d?.let { F.formatTemp(it.maxTempC, p.tempUnit) } ?: "--"
    val low = d?.let { F.formatTemp(it.minTempC, p.tempUnit) } ?: "--"
    val wind = F.formatWind(w.windSpeedKmh, p.windUnit)
    val humidity = "${w.humidityPercent}%"
    val uv = w.uvIndex.roundToInt().toString()
    val gap = Arrangement.spacedBy(8.dp)
    val temp = F.formatTemp(w.tempC, p.tempUnit, true)
    val condition = F.getWmoCondition(w.weatherCode, p.language)

Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    S("TIDAL / LIVE CONDITIONS", 10, Color(0xFF9BE7F2), true)
                    S(temp, 70, Color.White, false)
                    S(condition, 14)
                    S("Feels ${F.formatTemp(w.feelsLikeC, p.tempUnit)}", 11, Color(0xFFBAE6FD))
                }
                WeatherIcon(w.weatherCode, w.isDay, 92.dp)
            }
            Canvas(Modifier.fillMaxWidth().height(42.dp)) {
                repeat(3) { index ->
                    val path = Path().apply {
                        val y = size.height * (0.25f + index * 0.24f)
                        moveTo(0f, y)
                        cubicTo(size.width * 0.24f, y - 15f, size.width * 0.48f, y + 15f,
                            size.width * 0.72f, y)
                        cubicTo(size.width * 0.84f, y - 9f, size.width * 0.92f, y + 8f, size.width, y)
                    }
                    drawPath(path, Color(0x887BE3F2).copy(alpha = 0.75f - index * 0.18f),
                        style = Stroke((3 - index * 0.6f).dp.toPx()))
                }
            }
            Row(horizontalArrangement = gap) {
                MetricTile("WIND", wind, "FLOW", Modifier.weight(1f), Color(0x4438BDF8), 22)
                MetricTile("HUMIDITY", humidity, "MOISTURE", Modifier.weight(1f), Color(0x4438BDF8), 22)
                MetricTile("PRESSURE", F.formatPressure(w.pressureHpa, p.pressureUnit), "SEA LEVEL", Modifier.weight(1f), Color(0x4438BDF8), 22)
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
