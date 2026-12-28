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
        else -> Column(Modifier.padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WeatherIcon(w.weatherCode, w.isDay, 120.dp); HeroNumber(b, p)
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
