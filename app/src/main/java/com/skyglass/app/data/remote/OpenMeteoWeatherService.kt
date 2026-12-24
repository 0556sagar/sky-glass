package com.skyglass.app.data.remote

import android.content.Context
import android.location.Geocoder
import com.skyglass.app.domain.model.DailyForecastItem
import com.skyglass.app.domain.model.HourlyForecastItem
import com.skyglass.app.domain.model.SunCycle
import com.skyglass.app.domain.model.WeatherMetrics
import com.skyglass.app.domain.model.WeatherUiData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object OpenMeteoWeatherService {

    const val DEFAULT_LATITUDE = 24.00
    const val DEFAULT_LONGITUDE = 73.59
    private const val DEFAULT_CITY = "Kherwada"
    private const val DEFAULT_REGION = "Rajasthan"

    suspend fun fetchWeather(
        context: Context,
        latitude: Double = DEFAULT_LATITUDE,
        longitude: Double = DEFAULT_LONGITUDE
    ): WeatherUiData = withContext(Dispatchers.IO) {
        val forecastUrl =
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m," +
                "wind_speed_10m,wind_direction_10m,surface_pressure,weather_code" +
                "&hourly=temperature_2m,precipitation_probability,weather_code,uv_index,visibility" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min," +
                "precipitation_probability_max,sunrise,sunset" +
                "&timezone=auto&forecast_days=7"

        val forecastJson: JSONObject
        try {
            forecastJson = JSONObject(httpGet(forecastUrl))
        } catch (e: Exception) {
            throw IllegalStateException("Failed to parse weather forecast", e)
        }

        val (aqiValue, aqiCategory) = fetchAirQuality(latitude, longitude)
        val (cityName, regionName) = resolveLocationName(context, latitude, longitude)

        val current = forecastJson.optJSONObject("current")
        val currentTempC = current?.optDouble("temperature_2m")?.coerceAtLeast(0.0)?.toInt() ?: 0
        val feelsLikeC = current?.optDouble("apparent_temperature")?.coerceAtLeast(0.0)?.toInt() ?: currentTempC
        val humidityPercent = current?.optInt("relative_humidity_2m") ?: 50
        val windSpeedKmh = current?.optDouble("wind_speed_10m")?.coerceAtLeast(0.0)?.toInt() ?: 0
        val windDirDeg = current?.optDouble("wind_direction_10m") ?: 0.0
        val pressureHpa = current?.optDouble("surface_pressure")?.coerceAtLeast(1013.0)?.toInt() ?: 1013
        val currentWeatherCode = current?.optInt("weather_code") ?: 0
        val currentTimeIso = current?.optString("time") ?: ""

        val hourly = forecastJson.getJSONObject("hourly")
        val hourlyTimes = hourly.optJSONArray("time") ?: JSONArray()
        val hourlyTemps = hourly.optJSONArray("temperature_2m") ?: JSONArray()
        val hourlyPrecip = hourly.optJSONArray("precipitation_probability") ?: JSONArray()
        val hourlyCodes = hourly.optJSONArray("weather_code") ?: JSONArray()
        val hourlyUv = hourly.optJSONArray("uv_index")
        val hourlyVis = hourly.optJSONArray("visibility")

        val startHourIndex = findCurrentHourIndex(hourlyTimes, currentTimeIso)
        val hourlyForecast = mutableListOf<HourlyForecastItem>()
        val endHourIndex = minOf(startHourIndex + 24, hourlyTimes.length())
        for (i in startHourIndex until endHourIndex) {
            val timeStr = hourlyTimes.optString(i, "")
            val tempC = hourlyTemps.optDouble(i, currentTempC.toDouble()).roundToInt()
            val precip = hourlyPrecip.optInt(i, 0)
            val code = hourlyCodes.optInt(i, currentWeatherCode)
            hourlyForecast.add(
                HourlyForecastItem(
                    timeLabel = if (i == startHourIndex) "Now" else extractTimeHHmm(timeStr, timeStr),
                    temperatureC = tempC,
                    condition = weatherCodeToCondition(code),
                    rainProbabilityPercent = precip
                )
            )
        }

        val uvIndex = (hourlyUv?.optDouble(startHourIndex, 0.0) ?: 0.0).roundToInt()
        val rawVisMeters = hourlyVis?.optDouble(startHourIndex, 10000.0) ?: 10000.0
        val visibilityKm = ((rawVisMeters / 1000.0) * 10.0).roundToInt() / 10.0

        val daily = forecastJson.getJSONObject("daily")
        val dailyDates = daily.optJSONArray("time") ?: JSONArray()
        val dailyCodes = daily.optJSONArray("weather_code") ?: JSONArray()
        val dailyMax = daily.optJSONArray("temperature_2m_max") ?: JSONArray()
        val dailyMin = daily.optJSONArray("temperature_2m_min") ?: JSONArray()
        val dailyPrecip = daily.optJSONArray("precipitation_probability_max") ?: JSONArray()
        val dailySunrise = daily.optJSONArray("sunrise") ?: JSONArray()
        val dailySunset = daily.optJSONArray("sunset") ?: JSONArray()

        val dailyForecast = mutableListOf<DailyForecastItem>()
        val dayCount = minOf(7, dailyDates.length())
        for (i in 0 until dayCount) {
            val dateStr = dailyDates.optString(i, "")
            val code = dailyCodes.optInt(i, currentWeatherCode)
            val highC = dailyMax.optDouble(i, currentTempC.toDouble()).roundToInt()
            val lowC = dailyMin.optDouble(i, currentTempC.toDouble()).roundToInt()
            val precip = dailyPrecip.optInt(i, 0)
            dailyForecast.add(
                DailyForecastItem(
                    dayLabel = if (i == 0) "Today" else formatDayLabel(dateStr),
                    condition = weatherCodeToCondition(code),
                    lowTempC = lowC,
                    highTempC = highC,
                    rainProbabilityPercent = precip
                )
            )
        }

        val todayHighC = if (dailyForecast.isNotEmpty()) dailyForecast[0].highTempC else currentTempC
        val todayLowC = if (dailyForecast.isNotEmpty()) dailyForecast[0].lowTempC else currentTempC

        val sunriseIso = dailySunrise.optString(0, "")
        val sunsetIso = dailySunset.optString(0, "")
        val sunCycle = SunCycle(
            sunriseTime = extractTimeHHmm(sunriseIso, "06:15"),
            sunsetTime = extractTimeHHmm(sunsetIso, "18:45"),
            dayProgress = computeDayProgress(sunriseIso, sunsetIso, currentTimeIso)
        )

        val metrics = WeatherMetrics(
            humidityPercent = humidityPercent,
            windSpeedKmh = windSpeedKmh,
            windDirection = windDirectionLabel(windDirDeg),
            pressureHpa = pressureHpa,
            uvIndex = uvIndex,
            uvLabel = uvToLabel(uvIndex),
            visibilityKm = visibilityKm,
            aqiValue = aqiValue,
            aqiCategory = aqiCategory
        )

        val updatedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        WeatherUiData(
            cityName = cityName,
            regionName = regionName,
            currentTempC = currentTempC,
            feelsLikeC = feelsLikeC,
            conditionLabel = weatherCodeToCondition(currentWeatherCode),
            highTempC = todayHighC,
            lowTempC = todayLowC,
            isOffline = false,
            lastUpdatedLabel = "Updated $updatedTime",
            hourlyForecast = hourlyForecast,
            dailyForecast = dailyForecast,
            metrics = metrics,
            sunCycle = sunCycle
        )
    }

    private fun fetchAirQuality(latitude: Double, longitude: Double): Pair<Int, String> {
        return try {
            val aqUrl =
                "https://air-quality-api.open-meteo.com/v1/air-quality" +
                    "?latitude=$latitude&longitude=$longitude" +
                    "&current=european_aqi,us_aqi&timezone=auto"
            val aqJson = JSONObject(httpGet(aqUrl))
            val current = aqJson.optJSONObject("current")
            val euroAqi = current?.optDouble("european_aqi")
            val usAqi = current?.optDouble("us_aqi")
            val value = when {
                euroAqi != null && !euroAqi.isNaN() -> euroAqi.roundToInt()
                usAqi != null && !usAqi.isNaN() -> usAqi.roundToInt()
                else -> 35
            }
            // CPCB India mapping: 0-50 Good, 51-100 Satisfactory, 101-200 Moderate, 201-300 Poor, 301-400 Very Poor, 401+ Severe
            val pcValue = when {
                value <= 50 -> value
                value <= 100 -> value
                value <= 200 -> value
                value <= 300 -> value
                value <= 400 -> value
                else -> value
            }
            pcValue to aqiToCategory(pcValue)
        } catch (_: Exception) {
            35 to "Good"
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveLocationName(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Pair<String, String> {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            val addr = addresses?.firstOrNull()
            if (addr != null) {
                val city = addr.locality
                    ?: addr.subAdminArea
                    ?: addr.featureName
                    ?: DEFAULT_CITY
                val region = addr.adminArea
                    ?: addr.countryName
                    ?: DEFAULT_REGION
                city to region
            } else {
                DEFAULT_CITY to DEFAULT_REGION
            }
        } catch (_: Exception) {
            DEFAULT_CITY to DEFAULT_REGION
        }
    }

    private fun httpGet(urlString: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from Open-Meteo")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun findCurrentHourIndex(hourlyTimes: JSONArray, currentTimeIso: String): Int {
        if (currentTimeIso.isBlank() || currentTimeIso.length < 13) return 0
        val currentHourPrefix = currentTimeIso.substring(0, 13)
        for (i in 0 until hourlyTimes.length()) {
            val entry = hourlyTimes.optString(i, "")
            if (entry.startsWith(currentHourPrefix)) {
                return i
            }
        }
        return 0
    }

    private fun extractTimeHHmm(isoDateTime: String, fallback: String): String {
        val tIndex = isoDateTime.indexOf('T')
        return if (tIndex != -1 && isoDateTime.length >= tIndex + 6) {
            isoDateTime.substring(tIndex + 1, tIndex + 6)
        } else {
            fallback
        }
    }

    private fun formatDayLabel(dateStr: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("EEE", Locale.getDefault())
            val date = parser.parse(dateStr)
            if (date != null) formatter.format(date) else dateStr
        } catch (_: Exception) {
            dateStr
        }
    }

    private fun computeDayProgress(
        sunriseIso: String,
        sunsetIso: String,
        currentIso: String
    ): Float {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            val sunrise = fmt.parse(sunriseIso)?.time ?: return 0.5f
            val sunset = fmt.parse(sunsetIso)?.time ?: return 0.5f
            val current = fmt.parse(currentIso)?.time ?: return 0.5f
            if (sunset <= sunrise) return 0.5f
            ((current - sunrise).toFloat() / (sunset - sunrise).toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0.5f
        }
    }

    private fun windDirectionLabel(degrees: Double): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((degrees % 360.0) + 360.0) % 360.0 / 45.0).roundToInt() % 8
        return dirs[index]
    }

    private fun uvToLabel(uv: Int): String = when {
        uv <= 2 -> "Low"
        uv <= 5 -> "Moderate"
        uv <= 7 -> "High"
        uv <= 10 -> "Very High"
        else -> "Extreme"
    }

    private fun aqiToCategory(aqi: Int): String = when {
        aqi <= 20 -> "Good"
        aqi <= 40 -> "Fair"
        aqi <= 60 -> "Moderate"
        aqi <= 80 -> "Poor"
        else -> "Very Poor"
    }

    private fun weatherCodeToCondition(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mainly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Clear Sky"
    }
}
