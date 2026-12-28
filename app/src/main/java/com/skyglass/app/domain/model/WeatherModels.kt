package com.skyglass.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SavedCity(
    val id: String,
    val name: String,
    val admin1: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double,
    val alias: String = "",
    val isCurrentGps: Boolean = false
)

@Serializable
enum class TempUnit(val symbol: String) { CELSIUS("°C"), FAHRENHEIT("°F") }

@Serializable
enum class WindUnit(val symbol: String) { KMH("km/h"), MPH("mph"), MS("m/s") }

@Serializable
enum class PressureUnit(val symbol: String) { HPA("hPa"), INHG("inHg"), MMHG("mmHg") }

@Serializable
enum class AqiStandard { CPCB, US }

@Serializable
enum class AppThemeMode { GLASS_AUTO, LIGHT, DARK, AMOLED }

@Serializable
enum class AppLanguage(val code: String) { ENGLISH("en"), HINDI("hi") }

@Serializable
enum class UiStyle(val label: String) {
    CLASSIC("Classic"), NIGHT_SKY("Night Sky"), SKYCAST("Skycast"), FOREST("Forest Glass"),
    AMOLED_MINIMAL("Minimal Black"), ORANGE("Orange"), TORONTO("Indigo Pills"), COZY_HOUSE("Cozy House"),
    PASTEL("Pastel"), BOLD_GRID("Bold Grid"), THUNDER_3D("Thunder"), SUNSET("Sunset"),
    DARK_CARDS("Dark Cards"), ROYAL_BLUE("Royal Blue"), ATMOSPHERIC("Atmospheric Glass"), BENTO("Midnight Bento"),
    FROSTED("Liquid Frosted"), EDITORIAL("Editorial HUD"), AURORA("Aurora Depth"), DAY_SHEET("Day Sheet"), TILE_DECK("Tile Deck"), LIGHT_CARDS("Light Cards"), GRAPH_HOME("Graph Home"), CITY_CARDS("City Cards"),
    NEON_PULSE("Neon Pulse"), OCEAN_DEPTH("Ocean Depth"), SOLAR_GLOW("Solar Glow"), MONOCHROME("Monochrome"), CYBER_GRID("Cyber Grid"),
    PAPER_FORECAST("Paper Forecast"), MINT_FRESH("Mint Fresh"), LAVENDER_DREAM("Lavender Dream"), DESERT_DUSK("Desert Dusk"), CRYSTAL_GLASS("Crystal Glass"),
    ORBITAL("Orbital"), RADAR_SWEEP("Radar Sweep"), HORIZON_FLOW("Horizon Flow"),
    MOSAIC_X("Mosaic X"), TERMINAL("Terminal"), AERO_BOARD("Aero Board"),
    NORDIC_AIR("Nordic Air"), SUNROOM("Sunroom"), TIDAL_WAVE("Tidal Wave")
}

@Serializable
data class UserPreferences(
    val uiStyle: UiStyle = UiStyle.CLASSIC,
    val onboardingDone: Boolean = false,
    val followSystemTime: Boolean = false,
    val showQuickButtons: Boolean = true,
    val syncHours: Int = 2,
    val quakeEnabled: Boolean = false,
    val quakeMinMag: Double = 4.0,
    val quakeRadiusKm: Int = 500,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH,
    val pressureUnit: PressureUnit = PressureUnit.HPA,
    val use24Hour: Boolean = true,
    val aqiStandard: AqiStandard = AqiStandard.CPCB,
    val themeMode: AppThemeMode = AppThemeMode.GLASS_AUTO,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val useGps: Boolean = true,
    val dataSaver: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val windAlertThresholdKmh: Int = 35,
    val dailyBriefingHour: Int = 7,
    val dailyBriefingMinute: Int = 30
)

@Serializable
data class WeatherBundle(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double = 0.0,
    val lastUpdatedEpochMillis: Long,
    val isOfflineCache: Boolean = false,
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
    val airQuality: AirQualityData,
    val alerts: List<WeatherAlertItem> = emptyList()
)

@Serializable
data class CurrentWeather(
    val tempC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val windGustsKmh: Double,
    val windDirectionDeg: Int,
    val pressureHpa: Double,
    val surfacePressureHpa: Double,
    val pressureTrend3h: Double, // +ve rising, -ve falling
    val uvIndex: Double,
    val visibilityKm: Double,
    val dewPointC: Double,
    val cloudCoverPercent: Int,
    val precipMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val yesterdayTempC: Double? = null
)

@Serializable
data class HourlyPoint(
    val timeIso: String,
    val epochSeconds: Long,
    val tempC: Double,
    val feelsLikeC: Double,
    val precipProbPercent: Int,
    val precipMm: Double,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val uvIndex: Double,
    val cloudCoverPercent: Int,
    val isDay: Boolean
)

@Serializable
data class DailyPoint(
    val dateIso: String,
    val minTempC: Double,
    val maxTempC: Double,
    val weatherCode: Int,
    val precipProbMax: Int,
    val precipSumMm: Double,
    val windSpeedMaxKmh: Double,
    val uvIndexMax: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val daylightSeconds: Double
)

@Serializable
data class AirQualityData(
    val usAqi: Int,
    val cpcbAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val o3: Double,
    val no2: Double,
    val so2: Double,
    val co: Double,
    val dustUgM3: Double,
    val grassPollen: Double? = null,
    val birchPollen: Double? = null,
    val ragweedPollen: Double? = null,
    val hourlyAqi: List<Int> = emptyList()
)

@Serializable
data class WeatherAlertItem(
    val id: String,
    val title: String,
    val description: String,
    val severity: AlertSeverity,
    val timestampMillis: Long
)

@Serializable
enum class AlertSeverity { INFO, WARNING, SEVERE }
