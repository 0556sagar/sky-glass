package com.skyglass.app.data.remote

import com.skyglass.app.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max
import kotlin.math.roundToInt

class OpenMeteoClient {

    suspend fun fetchCompleteWeather(
        lat: Double,
        lon: Double,
        locationName: String
    ): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val weatherDeferred = async { fetchForecastJson(lat, lon) }
                val aqiDeferred = async { fetchAirQualityJson(lat, lon) }

                val weatherJson = JSONObject(weatherDeferred.await())
                val aqiJson = runCatching { JSONObject(aqiDeferred.await()) }.getOrNull()

                parseWeatherBundle(weatherJson, aqiJson, lat, lon, locationName)
            }
        }
    }

    suspend fun searchCities(query: String): Result<List<SavedCity>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@runCatching emptyList()
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val urlStr = "https://open-meteo.com"
            val response = httpGet(urlStr)
            val root = JSONObject(response)
            val results = root.optJSONArray("results") ?: return@runCatching emptyList()

            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val id = obj.optLong("id", i.toLong()).toString()
                    val name = obj.optString("name", "")
                    val admin1 = obj.optString("admin1", "")
                    val country = obj.optString("country", "")
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    if (name.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                        add(
                            SavedCity(
                                id = id,
                                name = name,
                                admin1 = admin1,
                                country = country,
                                latitude = lat,
                                longitude = lon
                            )
                        )
                    }
                }
            }
        }
    }

    private fun fetchForecastJson(lat: Double, lon: Double): String {
        val url = "https://open-meteo.com?" +
                "latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,visibility,dew_point_2m" +
                "&hourly=temperature_2m,apparent_temperature,precipitation_probability,precipitation,weather_code,cloud_cover,wind_speed_10m,uv_index,is_day,pressure_msl" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,daylight_duration,uv_index_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max" +
                "&past_days=1&forecast_days=14&timezone=auto&timeformat=unixtime"
        return httpGet(url)
    }

    private fun fetchAirQualityJson(lat: Double, lon: Double): String {
        val url = "https://open-meteo.com?" +
                "latitude=$lat&longitude=$lon" +
                "&current=us_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,dust,grass_pollen,birch_pollen,ragweed_pollen" +
                "&hourly=us_aqi&forecast_days=2&timezone=auto"
        return httpGet(url)
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from $urlString")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseWeatherBundle(
        weatherRoot: JSONObject,
        aqiRoot: JSONObject?,
        lat: Double,
        lon: Double,
        locationName: String
    ): WeatherBundle {
        val elevation = weatherRoot.optDouble("elevation", 0.0)
        val currObj = weatherRoot.getJSONObject("current")
        val nowEpoch = currObj.optLong("time", System.currentTimeMillis() / 1000L)

        // Parse Hourly (includes past_days=1, so filter from current hour forward up to 72h)
        val hourlyObj = weatherRoot.getJSONObject("hourly")
        val hTimes = hourlyObj.getJSONArray("time")
        val hTemps = hourlyObj.getJSONArray("temperature_2m")
        val hFeels = hourlyObj.getJSONArray("apparent_temperature")
        val hProb = hourlyObj.getJSONArray("precipitation_probability")
        val hPrecip = hourlyObj.getJSONArray("precipitation")
        val hCodes = hourlyObj.getJSONArray("weather_code")
        val hClouds = hourlyObj.getJSONArray("cloud_cover")
        val hWinds = hourlyObj.getJSONArray("wind_speed_10m")
        val hUvs = hourlyObj.getJSONArray("uv_index")
        val hIsDay = hourlyObj.getJSONArray("is_day")
        val hPress = hourlyObj.optJSONArray("pressure_msl")

        var yesterdayTemp: Double? = null
        var pressure3hAgo: Double? = null
        val futureHourly = mutableListOf<HourlyPoint>()

        for (i in 0 until hTimes.length()) {
            val t = hTimes.getLong(i)
            val tempVal = hTemps.optDouble(i, 0.0)
            // Approx 24h ago comparison
            if (t in (nowEpoch - 90_000L)..(nowEpoch - 82_800L)) {
                yesterdayTemp = tempVal
            }
            // Approx 3h ago pressure trend
            if (hPress != null && t in (nowEpoch - 12_600L)..(nowEpoch - 9_000L)) {
                pressure3hAgo = hPress.optDouble(i, Double.NaN).takeIf { !it.isNaN() }
            }
            if (t >= nowEpoch - 3600L && futureHourly.size < 72) {
                futureHourly.add(
                    HourlyPoint(
                        timeIso = t.toString(),
                        epochSeconds = t,
                        tempC = tempVal,
                        feelsLikeC = hFeels.optDouble(i, tempVal),
                        precipProbPercent = hProb.optInt(i, 0),
                        precipMm = hPrecip.optDouble(i, 0.0),
                        weatherCode = hCodes.optInt(i, 0),
                        windSpeedKmh = hWinds.optDouble(i, 0.0),
                        uvIndex = hUvs.optDouble(i, 0.0),
                        cloudCoverPercent = hClouds.optInt(i, 0),
                        isDay = hIsDay.optInt(i, 1) == 1
                    )
                )
            }
        }

        val currPressure = currObj.optDouble("pressure_msl", 1013.0)
        val pressureTrend = pressure3hAgo?.let { currPressure - it } ?: 0.0

        val currentWeather = CurrentWeather(
            tempC = currObj.optDouble("temperature_2m", 0.0),
            feelsLikeC = currObj.optDouble("apparent_temperature", 0.0),
            humidityPercent = currObj.optInt("relative_humidity_2m", 0),
            windSpeedKmh = currObj.optDouble("wind_speed_10m", 0.0),
            windGustsKmh = currObj.optDouble("wind_gusts_10m", 0.0),
            windDirectionDeg = currObj.optInt("wind_direction_10m", 0),
            pressureHpa = currPressure,
            surfacePressureHpa = currObj.optDouble("surface_pressure", currPressure),
            pressureTrend3h = pressureTrend,
            uvIndex = currObj.optDouble("uv_index", 0.0),
            visibilityKm = currObj.optDouble("visibility", 10_000.0) / 1000.0,
            dewPointC = currObj.optDouble("dew_point_2m", 0.0),
            cloudCoverPercent = currObj.optInt("cloud_cover", 0),
            precipMm = currObj.optDouble("precipitation", 0.0),
            weatherCode = currObj.optInt("weather_code", 0),
            isDay = currObj.optInt("is_day", 1) == 1,
            yesterdayTempC = yesterdayTemp
        )

        // Parse Daily (skip yesterday index 0 if past_days=1 returned 15 entries)
        val dailyObj = weatherRoot.getJSONObject("daily")
        val dTimes = dailyObj.getJSONArray("time")
        val dCodes = dailyObj.getJSONArray("weather_code")
        val dMax = dailyObj.getJSONArray("temperature_2m_max")
        val dMin = dailyObj.getJSONArray("temperature_2m_min")
        val dSunrise = dailyObj.getJSONArray("sunrise")
        val dSunset = dailyObj.getJSONArray("sunset")
        val dDaylight = dailyObj.getJSONArray("daylight_duration")
        val dUv = dailyObj.getJSONArray("uv_index_max")
        val dPrecipSum = dailyObj.getJSONArray("precipitation_sum")
        val dPrecipProb = dailyObj.getJSONArray("precipitation_probability_max")
        val dWindMax = dailyObj.getJSONArray("wind_speed_10m_max")

        val startIdx = if (dTimes.length() > 14) 1 else 0
        val dailyList = buildList {
            for (i in startIdx until dTimes.length()) {
                add(
                    DailyPoint(
                        dateIso = dTimes.getLong(i).toString(),
                        minTempC = dMin.optDouble(i, 0.0),
                        maxTempC = dMax.optDouble(i, 0.0),
                        weatherCode = dCodes.optInt(i, 0),
