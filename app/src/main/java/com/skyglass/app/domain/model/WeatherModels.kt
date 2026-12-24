package com.skyglass.app.domain.model

data class HourlyForecastItem(
    val timeLabel: String,
    val temperatureC: Int,
    val condition: String,
    val rainProbabilityPercent: Int
)

data class DailyForecastItem(
    val dayLabel: String,
    val condition: String,
    val lowTempC: Int,
    val highTempC: Int,
    val rainProbabilityPercent: Int
)

data class WeatherMetrics(
    val humidityPercent: Int,
    val windSpeedKmh: Int,
    val windDirection: String,
    val pressureHpa: Int,
    val uvIndex: Int,
    val uvLabel: String,
    val visibilityKm: Double,
    val aqiValue: Int,
    val aqiCategory: String
)

data class SunCycle(
    val sunriseTime: String,
    val sunsetTime: String,
    val dayProgress: Float
)

data class WeatherUiData(
    val cityName: String,
    val regionName: String,
    val currentTempC: Int,
    val feelsLikeC: Int,
    val conditionLabel: String,
    val highTempC: Int,
    val lowTempC: Int,
    val isOffline: Boolean,
    val lastUpdatedLabel: String,
    val hourlyForecast: List<HourlyForecastItem>,
    val dailyForecast: List<DailyForecastItem>,
    val metrics: WeatherMetrics,
    val sunCycle: SunCycle
)

sealed interface WeatherScreenState {
    data object Loading : WeatherScreenState
    data class Error(
        val message: String,
        val isOffline: Boolean = false
    ) : WeatherScreenState
    data class Success(val data: WeatherUiData) : WeatherScreenState
}
