package com.skyglass.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.skyglass.app.domain.model.DailyForecastItem
import com.skyglass.app.domain.model.HourlyForecastItem
import com.skyglass.app.domain.model.SunCycle
import com.skyglass.app.domain.model.WeatherMetrics
import com.skyglass.app.domain.model.WeatherScreenState
import com.skyglass.app.domain.model.WeatherUiData
import com.skyglass.app.ui.screens.GlassSettingsSheet
import com.skyglass.app.ui.screens.SkyGlassDashboardScreen
import com.skyglass.app.ui.screens.SkyGlassSettings
import com.skyglass.app.utils.ProceduralAudioEngine

class MainActivity : ComponentActivity() {
    private val audioEngine = ProceduralAudioEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            var settings by remember { mutableStateOf(SkyGlassSettings()) }
            var showSettings by remember { mutableStateOf(false) }

            LaunchedEffect(settings.ambientAudioOn, settings.sleepTimerMin) {
                if (settings.ambientAudioOn) {
                    audioEngine.start(scope, settings.sleepTimerMin)
                } else {
                    audioEngine.stop()
                }
            }

            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    SkyGlassDashboardScreen(
                        state = WeatherScreenState.Success(sampleUdaipurWeather()),
                        onOpenSettings = { showSettings = true }
                    )

                    if (showSettings) {
                        GlassSettingsSheet(
                            settings = settings,
                            onUpdate = { settings = it },
                            onDismiss = { showSettings = false }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        audioEngine.stop()
        super.onDestroy()
    }
}

private fun sampleUdaipurWeather(): WeatherUiData {
    return WeatherUiData(
        cityName = "Udaipur",
        regionName = "Rajasthan, India",
        currentTempC = 29,
        feelsLikeC = 31,
        conditionLabel = "Mostly Clear",
        highTempC = 33,
        lowTempC = 19,
        isOffline = false,
        lastUpdatedLabel = "Just now",
        hourlyForecast = listOf(
            HourlyForecastItem("Now", 29, "Clear", 5),
            HourlyForecastItem("14:00", 31, "Sunny", 5),
            HourlyForecastItem("16:00", 33, "Sunny", 10),
            HourlyForecastItem("18:00", 28, "Clear", 10),
            HourlyForecastItem("20:00", 25, "Clear", 5),
            HourlyForecastItem("22:00", 22, "Clear", 5),
            HourlyForecastItem("00:00", 20, "Clear", 0),
            HourlyForecastItem("02:00", 19, "Clear", 0)
        ),
        dailyForecast = listOf(
            DailyForecastItem("Today", "Mostly Clear", 19, 33, 10),
            DailyForecastItem("Tue", "Sunny", 20, 34, 5),
            DailyForecastItem("Wed", "Partly Cloudy", 21, 32, 15),
            DailyForecastItem("Thu", "Sunny", 19, 33, 5),
            DailyForecastItem("Fri", "Breezy", 18, 31, 10),
            DailyForecastItem("Sat", "Clear", 19, 32, 5),
            DailyForecastItem("Sun", "Sunny", 20, 34, 5)
        ),
        metrics = WeatherMetrics(
            humidityPercent = 34,
            windSpeedKmh = 12,
            windDirection = "NW",
            pressureHpa = 1014,
            uvIndex = 7,
            uvLabel = "High",
            visibilityKm = 10.0,
            aqiValue = 58,
            aqiCategory = "Moderate"
        ),
        sunCycle = SunCycle(
            sunriseTime = "06:28 AM",
            sunsetTime = "06:41 PM",
            dayProgress = 0.62f
        )
    )
}
