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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class HourlyWeather(
    val time: String,
    val temp: String,
    val type: WeatherType,
    val rainChance: String
)

enum class WeatherType { MOON_CLOUD, CLOUD, RAIN, SUN }

@Composable
fun SkyGlassDashboardScreen(
    onSettingsClick: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Hourly, 1 = Weekly

    val hourlyList = listOf(
        HourlyWeather("12 AM", "19°", WeatherType.MOON_CLOUD, "20%"),
        HourlyWeather("Now", "19°", WeatherType.CLOUD, "40%"),
        HourlyWeather("2 AM", "18°", WeatherType.RAIN, "60%"),
        HourlyWeather("3 AM", "18°", WeatherType.CLOUD, "30%"),
        HourlyWeather("4 AM", "19°", WeatherType.MOON_CLOUD, "20%"),
        HourlyWeather("5 AM", "19°", WeatherType.SUN, "10%")
    )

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

            // Stars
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
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = 2.2f,
                    center = pos
                )
            }

            // Cyan glow center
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

            // Decorative soft clouds
            drawCloud(
                center = Offset(w * 0.28f, h * 0.20f),
                scale = 0.75f,
                color = Color(0xFF94A3B8).copy(alpha = 0.35f)
            )
            drawCloud(
                center = Offset(w * 0.76f, h * 0.27f),
                scale = 0.85f,
                color = Color(0xFFCBD5E1).copy(alpha = 0.40f)
            )
            drawCloud(
                center = Offset(w * 0.24f, h * 0.36f),
                scale = 1.0f,
                color = Color(0xFFE2E8F0).copy(alpha = 0.50f)
            )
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
                    text = "Montreal",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                GlassCircleButton(onClick = onSettingsClick) {
                    Text("⚙", color = Color.White, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Hero Temperature
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "19°",
                    color = Color.White,
                    fontSize = 88.sp,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = "Mostly Clear",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "H:24°  L:18°",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Forecast Glass Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Tabs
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
                                .background(
                                    if (selectedTab == 0) Color.White.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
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
                                .background(
                                    if (selectedTab == 1) Color.White.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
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

                    // Hourly Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        hourlyList.forEachIndexed { index, item ->
                            val isNow = index == 1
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
                                Text(
                                    text = item.time,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                MiniWeatherIcon(type = item.type, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.rainChance,
                                    color = Color(0xFF93C5FD),
                                    fontSize = 9.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.temp,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Air Quality Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "AIR QUALITY",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "3-Low Health Risk",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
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
                                .fillMaxWidth(0.35f)
                                .height(5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFA855F7), Color(0xFFEC4899))
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "See more",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "›",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // UV Index + Sunrise Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "☀ UV INDEX",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "4",
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Moderate",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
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
                                    .fillMaxWidth(0.45f)
                                    .height(4.dp)
                                    .background(Color(0xFFF59E0B))
                            )
                        }
                    }
                }

                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "SUNRISE",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "5:28 AM",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        ) {
                            val path = Path().apply {
                                moveTo(0f, size.height)
                                quadraticBezierTo(
                                    size.width / 2f,
                                    -size.height * 0.4f,
                                    size.width,
                                    size.height * 0.8f
                                )
                            }
                            drawPath(
                                path = path,
                                color = Color.White.copy(alpha = 0.45f),
                                style = Stroke(width = 3f, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "Sunset: 7:29 PM",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Wind + Rainfall Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "WIND",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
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
                                Text(
                                    text = "9.7",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "km/h",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                GlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "RAINFALL",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "1.8 mm",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "in last hour",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Pill Navigation
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp
            ) {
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
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = shape
            )
    ) {
        content()
    }
}

@Composable
private fun GlassCircleButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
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
private fun MiniWeatherIcon(
    type: WeatherType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (type) {
            WeatherType.SUN -> {
                drawCircle(color = Color(0xFFFBBF24), radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.5f))
            }
            WeatherType.MOON_CLOUD -> {
                drawCircle(color = Color(0xFFE0E7FF), radius = w * 0.22f, center = Offset(w * 0.65f, h * 0.35f))
                drawCloud(Offset(w * 0.42f, h * 0.62f), 0.45f, Color.White.copy(alpha = 0.9f))
            }
            WeatherType.CLOUD -> {
                drawCloud(Offset(w * 0.5f, h * 0.55f), 0.55f, Color.White.copy(alpha = 0.92f))
            }
            WeatherType.RAIN -> {
                drawCloud(Offset(w * 0.5f, h * 0.48f), 0.52f, Color.White.copy(alpha = 0.92f))
                drawCircle(color = Color(0xFF38BDF8), radius = w * 0.06f, center = Offset(w * 0.4f, h * 0.82f))
                drawCircle(color = Color(0xFF38BDF8), radius = w * 0.06f, center = Offset(w * 0.6f, h * 0.85f))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloud(
    center: Offset,
    scale: Float,
    color: Color
) {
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
