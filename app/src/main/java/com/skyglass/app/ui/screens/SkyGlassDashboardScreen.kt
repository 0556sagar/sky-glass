package com.skyglass.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.skyglass.app.domain.model.DailyForecastItem
import com.skyglass.app.domain.model.HourlyForecastItem
import com.skyglass.app.domain.model.SunCycle
import com.skyglass.app.domain.model.WeatherMetrics
import com.skyglass.app.domain.model.WeatherScreenState
import com.skyglass.app.domain.model.WeatherUiData
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkyGlassDashboardScreen(
    state: WeatherScreenState,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0B132B),
            Color(0xFF1C2541),
            Color(0xFF283B66)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        when (state) {
            is WeatherScreenState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Loading weather forecast...",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is WeatherScreenState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (state.isOffline) {
                        OfflineBanner(message = "You are offline. Cached forecast unavailable.")
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Text(
                        text = "Unable to load weather",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onRetry) {
                        Text("Retry")
                    }
                }
            }

            is WeatherScreenState.Success -> {
                DashboardContent(
                    data = state.data,
                    onOpenSettings = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    data: WeatherUiData,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (data.isOffline) {
            item {
                OfflineBanner(message = "Offline mode • Showing last updated data (${data.lastUpdatedLabel})")
            }
        }

        item {
            CurrentWeatherHeader(data = data, onOpenSettings = onOpenSettings)
        }

        item {
            RainProbabilityCard(hourly = data.hourlyForecast)
        }

        item {
            HourlyForecastCard(hourly = data.hourlyForecast)
        }

        item {
            DailyForecastCard(daily = data.dailyForecast)
        }

        item {
            MetricsGridCard(metrics = data.metrics)
        }

        item {
            SunCycleCard(sunCycle = data.sunCycle)
        }
    }
}

@Composable
private fun OfflineBanner(message: String) {
    Surface(
        color = Color(0xFFF59E0B).copy(alpha = 0.22f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = Color(0xFFFDE68A),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun CurrentWeatherHeader(
    data: WeatherUiData,
    onOpenSettings: () -> Unit
) {
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = data.cityName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = data.regionName,
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            OutlinedButton(onClick = onOpenSettings) {
                Text(text = "Settings", color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "${data.currentTempC}°",
                color = Color.White,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Light
            )
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    text = data.conditionLabel,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "H:${data.highTempC}°  L:${data.lowTempC}°  •  Feels like ${data.feelsLikeC}°",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Updated ${data.lastUpdatedLabel}",
                    color = Color.White.copy(alpha = 0.58f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun RainProbabilityCard(hourly: List<HourlyForecastItem>) {
    GlassCard {
        Text(
            text = "24H RAIN PROBABILITY",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            hourly.take(8).forEach { item ->
                val fraction = (item.rainProbabilityPercent.coerceIn(0, 100) / 100f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "${item.rainProbabilityPercent}%",
                        color = Color(0xFF93C5FD),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height((56 * fraction.coerceAtLeast(0.08f)).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF60A5FA))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.timeLabel,
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastCard(hourly: List<HourlyForecastItem>) {
    GlassCard {
        Text(
            text = "HOURLY FORECAST",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(hourly) { item ->
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.timeLabel,
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${item.temperatureC}°",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.condition,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "${item.rainProbabilityPercent}% rain",
                            color = Color(0xFF93C5FD),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(daily: List<DailyForecastItem>) {
    val minLow = daily.minOfOrNull { it.lowTempC } ?: 0
    val maxHigh = daily.maxOfOrNull { it.highTempC } ?: 40
    val span = (maxHigh - minLow).coerceAtLeast(1).toFloat()

    GlassCard {
        Text(
            text = "7-DAY FORECAST",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            daily.forEach { day ->
                val startFraction = (day.lowTempC - minLow) / span
                val widthFraction = ((day.highTempC - day.lowTempC) / span).coerceAtLeast(0.1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = day.dayLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(64.dp)
                    )
                    Text(
                        text = "${day.lowTempC}°",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.width(36.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(startFraction + widthFraction)
                                .padding(start = (startFraction * 120).dp.coerceAtMost(80.dp))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF60A5FA), Color(0xFFF59E0B))
                                    )
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${day.highTempC}°",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(36.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricsGridCard(metrics: WeatherMetrics) {
    GlassCard {
        Text(
            text = "WEATHER METRICS",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Humidity", "${metrics.humidityPercent}%", Modifier.weight(1f))
                MetricTile("Wind", "${metrics.windSpeedKmh} km/h ${metrics.windDirection}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Pressure", "${metrics.pressureHpa} hPa", Modifier.weight(1f))
                MetricTile("UV Index", "${metrics.uvIndex} (${metrics.uvLabel})", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Visibility", "${metrics.visibilityKm} km", Modifier.weight(1f))
                MetricTile("Air Quality (AQI)", "${metrics.aqiValue} • ${metrics.aqiCategory}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.68f),
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SunCycleCard(sunCycle: SunCycle) {
    val progress = sunCycle.dayProgress.coerceIn(0f, 1f)
    GlassCard {
        Text(
            text = "SUNRISE & SUNSET",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
        ) {
            val arcDiameter = size.width * 0.72f
            val topLeft = Offset((size.width - arcDiameter) / 2f, size.height - arcDiameter / 2f)
            drawArc(
                color = Color.White.copy(alpha = 0.2f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFFBBF24),
                startAngle = 180f,
                sweepAngle = 180f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            val angleRad = PI * (1.0 - progress)
            val radius = arcDiameter / 2f
            val centerX = size.width / 2f
            val centerY = size.height
            val sunX = centerX + (radius * cos(angleRad)).toFloat()
            val sunY = centerY - (radius * sin(angleRad)).toFloat()
            drawCircle(
                color = Color(0xFFFDE047),
                radius = 10f,
                center = Offset(sunX, sunY)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Sunrise: ${sunCycle.sunriseTime}",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Sunset: ${sunCycle.sunsetTime}",
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.10f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}
