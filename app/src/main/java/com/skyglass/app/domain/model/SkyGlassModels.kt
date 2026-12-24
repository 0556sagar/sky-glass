package com.skyglass.app.domain.model

data class WeatherSnapshot(
    val locationName: String = "Bhanda, Udaipur",
    val latitude: Double = 24.5854,
    val longitude: Double = 73.7125,
    val tempC: Double = 24.0,
    val feelsLikeC: Double = 25.0,
    val highC: Double = 28.0,
    val lowC: Double = 16.0,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val windSpeedKmh: Float = 12f,
    val windDirectionDeg: Float = 210f,
    val humidityPct: Int = 48,
    val pressureHpa: Double = 1014.0,
    val visibilityMeters: Int = 10000,
    val uvIndex: Float = 4.5f,
    val aqi: Int = 62,
    val dustLevel: Float = 22f,
    val kpIndex: Float = 3.0f,
    val updatedTimestampMs: Long = System.currentTimeMillis()
)

data class HourlyPoint(
    val hourLabel: String,
    val tempC: Double,
    val rainProbPct: Float,
    val rainMm: Float,
    val weatherCode: Int
)

data class DailyPoint(
    val dayLabel: String,
    val minC: Double,
    val maxC: Double,
    val weatherCode: Int,
    val rainSumMm: Float,
    val uvMax: Float
)

data class PanchangInfo(
    val tithi: String,
    val paksha: String,
    val nakshatra: String,
    val moonPhaseLabel: String,
    val moonIlluminationPct: Int
)
