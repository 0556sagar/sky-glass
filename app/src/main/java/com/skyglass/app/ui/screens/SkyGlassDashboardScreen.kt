package com.skyglass.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.skyglass.app.domain.model.AppLanguage
import com.skyglass.app.ui.components.LocalHindi
import com.skyglass.app.ui.viewmodel.SkyGlassViewModel
import com.skyglass.app.utils.SkyGlassFormatters

data class HourlyWeather(
    val time: String,
    val temp: String,
    val type: WeatherType,
    val rainChance: String
)

enum class WeatherType { MOON_CLOUD, CLOUD, RAIN, SUN, THUNDER, SNOW }

@Composable
fun SkyGlassDashboardScreen(
    viewModel: SkyGlassViewModel = viewModel(),
    onSettingsClick: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val weather = state.weather
    val isHindi = LocalHindi.current || prefs.language == AppLanguage.HINDI

    var selectedTab by remember { mutableStateOf(0) } // 0 = Hourly, 1 = Weekly

    // ---------- SAFE TEMP FORMATTER ----------
    val fmtTemp: (Double) -> String = { tempC ->
        runCatching {
            cleanTempLabel(SkyGlassFormatters.formatTemp(tempC, prefs.tempUnit))
        }.getOrElse { "${tempC.toInt()}°" }
    }

    // ---------- LIVE DATA MAPPING ----------
    val cityName = weather?.locationName ?: "Montreal"
    val currentCode = readInt(weather?.current, "weatherCode", 1)
    val currentTempC = readDouble(weather?.current, "tempC", 19.0)
    val currentTempStr = fmtTemp(currentTempC)

    val conditionText = runCatching {
        SkyGlassFormatters.getWmoCondition(currentCode, prefs.language)
    }.getOrDefault("Mostly Clear")

    val dailyList = readList(weather, "daily")
    val todayDaily = dailyList.firstOrNull()

    val maxTempC = readDouble(todayDaily, "tempMaxC", currentTempC + 4.0)
    val minTempC = readDouble(todayDaily, "tempMinC", currentTempC - 2.0)
    val highStr = fmtTemp(maxTempC)
    val lowStr = fmtTemp(minTempC)

    val heroType = wmoToWeatherType(currentCode)

    // ---------- HOURLY LIST ----------
    val rawHourly = readList(weather, "hourly")
    val hourlyList: List<HourlyWeather> = if (rawHourly.isNotEmpty()) {
        rawHourly.take(8).mapIndexed { idx, h ->
            val code = readInt(h, "weatherCode", currentCode)
            val tempC = readDouble(h, "tempC", currentTempC)
            val rain = readDouble(h, "precipProb", 0.0).toInt()
            val rawTime = readString(h, "time", "") ?: ""
            HourlyWeather(
                time = if (idx == 0) (if (isHindi) "अभी" else "Now")
                else shortHourLabel(rawTime, idx),
                temp = fmtTemp(tempC),
                type = wmoToWeatherType(code),
                rainChance = "$rain%"
            )
        }
    } else {
        listOf(
            HourlyWeather(if (isHindi) "अभी" else "Now", currentTempStr, heroType, "20%"),
            HourlyWeather("2 AM", fmtTemp(currentTempC - 1), WeatherType.CLOUD, "30%"),
            HourlyWeather("3 AM", fmtTemp(currentTempC - 1), WeatherType.RAIN, "60%"),
            HourlyWeather("4 AM", fmtTemp(currentTempC), WeatherType.CLOUD, "25%"),
            HourlyWeather("5 AM", fmtTemp(currentTempC), WeatherType.MOON_CLOUD, "15%"),
            HourlyWeather("6 AM", fmtTemp(currentTempC + 1), WeatherType.SUN, "10%")
        )
    }

    // ---------- SECONDARY METRICS ----------
    val uvVal = readFirstDouble(
        listOf(todayDaily, weather?.current),
        listOf("uvIndexMax", "uvIndex"),
        4.0
    )
    val uvLabel = when {
        uvVal >= 8 -> "Very High"
        uvVal >= 6 -> "High"
        uvVal >= 3 -> "Moderate"
        else -> "Low"
    }

    val sunrise = readFirstString(
        listOf(todayDaily, weather?.current),
        listOf("sunrise", "sunriseTime"),
        "5:28 AM"
    )
    val sunset = readFirstString(
        listOf(todayDaily, weather?.current),
        listOf("sunset", "sunsetTime"),
        "7:29 PM"
    )

    val windKmh = readFirstDouble(
        listOf(weather?.current),
        listOf("windSpeedKmh", "windKph", "windSpeed", "windKmh"),
        9.7
    )
    val windStr = String.format("%.1f", windKmh)

    val rainMm = readFirstDouble(
        listOf(weather?.current, todayDaily),
        listOf("precipMm", "precipitationMm", "precipSumMm", "rainMm"),
        1.8
    )
    val rainStr = String.format("%.1f mm", rainMm)

    val aqi = readFirstDouble(
        listOf(
            readObj(weather, "airQuality"),
            weather,
            weather?.current
        ),
        listOf("usAqi", "aqi", "index"),
        3.0
    ).toInt()
    val aqLabel = when {
        aqi <= 3 -> "3-Low Health Risk"
        aqi <= 6 -> "$aqi-Moderate Risk"
        else -> "$aqi-High Risk"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1E2E),
                        Color(0xFF102A43),
                        Color(0xFF1B1035),
                        Color(0xFF0A0618)
                    )
                )
            )
    ) {
        // Background Stars & Glowing Clouds
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val stars = listOf(
                Offset(w * 0.15f, h * 0.08f),
                Offset(w * 0.32f, h * 0.05f),
                Offset(w * 0.78f, h * 0.07f),
                Offset(w * 0.88f, h * 0.14f),
                Offset(w * 0.22f, h * 0.18f),
                Offset(w * 0.68f, h * 0.16f),
                Offset(w * 0.90f, h * 0.25f),
                Offset(w * 0.10f, h * 0.30f)
            )
            stars.forEach { pos ->
                drawCircle(color = Color.White.copy(alpha = 0.55f), radius = 2.2f, center = pos)
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22D3EE).copy(alpha = 0.28f),
                        Color(0xFF0EA5E9).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.26f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.5f, h * 0.26f)
            )

            drawCloud(Offset(w * 0.28f, h * 0.20f), 0.75f, Color(0xFF94A3B8).copy(alpha = 0.35f))
            drawCloud(Offset(w * 0.76f, h * 0.27f), 0.85f, Color(0xFFCBD5E1).copy(alpha = 0.40f))
            drawCloud(Offset(w * 0.24f, h * 0.36f), 1.0f, Color(0xFFE2E8F0).copy(alpha = 0.50f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCircleButton(onClick = {}) {
                    Text("☰", color = Color.White, fontSize = 16.sp)
                }
                Text(
                    text = cityName,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                GlassCircleButton(onClick = onSettingsClick) {
                    Text("⚙", color = Color.White, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Weather Icon + Temperature
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(74.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HeroWeatherIcon(type = heroType)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentTempStr,
                    color = Color.White,
                    fontSize = 84.sp,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = conditionText,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "H:$highStr  L:$lowStr",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Forecast Glass Card (Hourly / Weekly)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedTab == 0) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { selectedTab = 0 }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hourly Forecast",
                                color = if (selectedTab == 0) Color.White else Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedTab == 1) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { selectedTab = 1 }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Weekly Forecast",
                                color = if (selectedTab == 1) Color.White else Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (selectedTab == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            hourlyList.forEachIndexed { index, item ->
                                val isNow = index == 0
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(62.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            if (isNow) Color(0xFF6D28D9).copy(alpha = 0.75f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isNow) Color(0xFFA78BFA).copy(alpha = 0.8f)
                                            else Color.White.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Text(item.time, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    MiniWeatherIcon(type = item.type, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.rainChance, color = Color(0xFF93C5FD), fontSize = 9.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(item.temp, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // Weekly Forecast
                        if (dailyList.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                dailyList.take(7).forEachIndexed { i, d ->
                                    val code = readInt(d, "weatherCode", currentCode)
                                    val mx = readDouble(d, "tempMaxC", currentTempC + 2)
                                    val mn = readDouble(d, "tempMinC", currentTempC - 3)
                                    val rain = readDouble(d, "precipProbMax", 0.0).toInt()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (i == 0) (if (isHindi) "आज" else "Today")
                                            else (if (isHindi) "दिन ${i + 1}" else "Day ${i + 1}"),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.width(72.dp)
                                        )
                                        MiniWeatherIcon(type = wmoToWeatherType(code), modifier = Modifier.size(24.dp))
                                        Text("$rain%", color = Color(0xFF93C5FD), fontSize = 11.sp)
                                        Text(
                                            text = "${fmtTemp(mx)} / ${fmtTemp(mn)}",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = if (isHindi) "Weekly forecast उपलब्ध नहीं है" else "Weekly forecast not available",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Air Quality Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("AIR QUALITY", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, letterSpacing = 1.2.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(aqLabel, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((aqi.coerceIn(1, 10) / 10f))
                                .height(5.dp)
                                .background(Brush.horizontalGradient(colors = listOf(Color(0xFFA855F7), Color(0xFFEC4899))))
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("See more", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                        Text("›", color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // UV Index + Sunrise Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("☀ UV INDEX", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${uvVal.toInt()}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text(uvLabel, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((uvVal / 11.0).toFloat().coerceIn(0.1f, 1f))
                                    .height(4.dp)
                                    .background(Color(0xFFF59E0B))
                            )
                        }
                    }
                }

                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("SUNRISE", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(sunrise, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                            val path = Path().apply {
                                moveTo(0f, size.height)
                                quadraticBezierTo(size.width / 2f, -size.height * 0.4f, size.width, size.height * 0.8f)
                            }
                            drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(width = 3f, cap = StrokeCap.Round))
                        }
                        Text("Sunset: $sunset", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Wind + Rainfall Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("WIND", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.2f),
                                        startAngle = 135f,
                                        sweepAngle = 270f,
                                        useCenter = false,
                                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = Color(0xFF38BDF8),
                                        startAngle = 180f,
                                        sweepAngle = 90f,
                                        useCenter = false,
                                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                                    )
                                }
                                Text("↗", color = Color.White, fontSize = 14.sp)
                            }
                            Column {
                                Text(windStr, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("km/h", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                            }
                        }
                    }
                }

                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("RAINFALL", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(rainStr, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("in last hour", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Pill Navigation
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⌂", color = Color.White, fontSize = 20.sp)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF8B5CF6).copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    }
                    Text("☰", color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ==================== HELPERS ====================

private fun cleanTempLabel(formatted: String): String {
    val numeric = formatted.replace(Regex("[^0-9\\-]"), "")
    return if (numeric.isEmpty()) formatted else "$numeric°"
}

private fun wmoToWeatherType(code: Int): WeatherType = when (code) {
    0, 1 -> WeatherType.SUN
    2, 3 -> WeatherType.MOON_CLOUD
    45, 48 -> WeatherType.CLOUD
    in 51..67, in 80..82 -> WeatherType.RAIN
    in 71..77, 85, 86 -> WeatherType.SNOW
    in 95..99 -> WeatherType.THUNDER
    else -> WeatherType.CLOUD
}

private fun shortHourLabel(raw: String, fallbackIdx: Int): String {
    if (raw.isBlank()) return "${fallbackIdx * 2} AM"
    val t = raw.substringAfter("T", raw)
    return if (t.length >= 5) t.substring(0, 5) else raw
}

private fun readObj(target: Any?, name: String): Any? {
    if (target == null) return null
    return runCatching {
        val getterName = "get${name.replaceFirstChar { it.uppercase() }}"
        val method = target.javaClass.methods.firstOrNull { it.name == getterName }
        method?.invoke(target)
    }.getOrNull()
}

private fun readString(target: Any?, name: String, default: String? = null): String? {
    val v = readObj(target, name)
    return when (v) {
        is String -> v
        null -> default
        else -> v.toString()
    }
}

private fun readDouble(target: Any?, name: String, default: Double): Double {
    val v = readObj(target, name)
    return when (v) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: default
        else -> default
    }
}

private fun readInt(target: Any?, name: String, default: Int): Int =
    readDouble(target, name, default.toDouble()).toInt()

private fun readList(target: Any?, name: String): List<Any> {
    val v = readObj(target, name)
    return if (v is List<*>) v.filterNotNull() else emptyList()
}

private fun readFirstDouble(targets: List<Any?>, names: List<String>, default: Double): Double {
    for (t in targets) {
        for (n in names) {
            val v = readObj(t, n)
            when (v) {
                is Number -> return v.toDouble()
                is String -> v.toDoubleOrNull()?.let { return it }
            }
        }
    }
    return default
}

private fun readFirstString(targets: List<Any?>, names: List<String>, default: String): String {
    for (t in targets) {
        for (n in names) {
            val v = readObj(t, n)
            if (v is String && v.isNotBlank()) return v
        }
    }
    return default
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 22,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color(0xFF1E1B4B).copy(alpha = 0.45f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
    ) {
        content()
    }
}

@Composable
private fun GlassCircleButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun HeroWeatherIcon(type: WeatherType) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (type) {
            WeatherType.SUN -> {
                drawCircle(Color(0xFFFBBF24), radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(Color(0xFFFDE68A).copy(alpha = 0.4f), radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.5f))
            }
            WeatherType.MOON_CLOUD -> {
                drawCircle(Color(0xFFE0E7FF), radius = w * 0.24f, center = Offset(w * 0.68f, h * 0.35f))
                drawCloud(Offset(w * 0.45f, h * 0.62f), 0.95f, Color.White.copy(alpha = 0.92f))
            }
            WeatherType.CLOUD -> {
                drawCloud(Offset(w * 0.5f, h * 0.55f), 1.15f, Color.White.copy(alpha = 0.95f))
            }
            WeatherType.RAIN -> {
                drawCloud(Offset(w * 0.5f, h * 0.45f), 1.1f, Color.White.copy(alpha = 0.95f))
                drawCircle(Color(0xFF38BDF8), w * 0.07f, Offset(w * 0.38f, h * 0.78f))
                drawCircle(Color(0xFF38BDF8), w * 0.07f, Offset(w * 0.55f, h * 0.84f))
                drawCircle(Color(0xFF38BDF8), w * 0.07f, Offset(w * 0.68f, h * 0.75f))
            }
            WeatherType.THUNDER -> {
                drawCloud(Offset(w * 0.5f, h * 0.45f), 1.1f, Color(0xFF94A3B8))
                drawPath(
                    Path().apply {
                        moveTo(w * 0.52f, h * 0.62f)
                        lineTo(w * 0.42f, h * 0.80f)
                        lineTo(w * 0.55f, h * 0.80f)
                        lineTo(w * 0.46f, h * 0.95f)
                    },
                    Color(0xFFFBBF24),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
            WeatherType.SNOW -> {
                drawCloud(Offset(w * 0.5f, h * 0.45f), 1.1f, Color.White)
                drawCircle(Color.White, w * 0.06f, Offset(w * 0.4f, h * 0.78f))
                drawCircle(Color.White, w * 0.06f, Offset(w * 0.6f, h * 0.82f))
            }
        }
    }
}

@Composable
private fun MiniWeatherIcon(type: WeatherType, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (type) {
            WeatherType.SUN -> drawCircle(Color(0xFFFBBF24), w * 0.30f, Offset(w * 0.5f, h * 0.5f))
            WeatherType.MOON_CLOUD -> {
                drawCircle(Color(0xFFE0E7FF), w * 0.22f, Offset(w * 0.65f, h * 0.35f))
                drawCloud(Offset(w * 0.42f, h * 0.62f), 0.45f, Color.White.copy(alpha = 0.9f))
            }
            WeatherType.CLOUD -> drawCloud(Offset(w * 0.5f, h * 0.55f), 0.55f, Color.White.copy(alpha = 0.92f))
            WeatherType.RAIN -> {
                drawCloud(Offset(w * 0.5f, h * 0.48f), 0.52f, Color.White.copy(alpha = 0.92f))
                drawCircle(Color(0xFF38BDF8), w * 0.06f, Offset(w * 0.4f, h * 0.82f))
                drawCircle(Color(0xFF38BDF8), w * 0.06f, Offset(w * 0.6f, h * 0.85f))
            }
            WeatherType.THUNDER -> {
                drawCloud(Offset(w * 0.5f, h * 0.45f), 0.55f, Color(0xFF94A3B8))
                drawCircle(Color(0xFFFBBF24), w * 0.08f, Offset(w * 0.5f, h * 0.82f))
            }
            WeatherType.SNOW -> {
                drawCloud(Offset(w * 0.5f, h * 0.45f), 0.55f, Color.White)
                drawCircle(Color.White, w * 0.06f, Offset(w * 0.4f, h * 0.82f))
                drawCircle(Color.White, w * 0.06f, Offset(w * 0.6f, h * 0.82f))
            }
        }
    }
}

private fun DrawScope.drawCloud(center: Offset, scale: Float, color: Color) {
    val r = 28f * scale
    drawCircle(color = color, radius = r * 0.75f, center = Offset(center.x - r * 0.65f, center.y))
    drawCircle(color = color, radius = r, center = Offset(center.x, center.y - r * 0.25f))
    drawCircle(color = color, radius = r * 0.7f, center = Offset(center.x + r * 0.65f, center.y))
    drawRect(
        color = color,
        topLeft = Offset(center.x - r * 1.1f, center.y),
        size = Size(r * 2.2f, r * 0.65f)
    )
}
