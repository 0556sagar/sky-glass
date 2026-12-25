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
            val urlStr = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=10&language=en&format=json"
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

    /** Minutes until rain in the coming hour, or null. */
    suspend fun minutesUntilRain(lat: Double, lon: Double): Int? = withContext(Dispatchers.IO) {
        runCatching {
            val m = org.json.JSONObject(
                httpGet("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&minutely_15=precipitation&forecast_minutely_15=4&timeformat=unixtime")
            ).getJSONObject("minutely_15")
            val times = m.getJSONArray("time")
            val rain = m.getJSONArray("precipitation")
            val now = System.currentTimeMillis() / 1000L
            (0 until times.length())
                .firstOrNull { rain.optDouble(it, 0.0) >= 0.1 }
                ?.let { ((times.getLong(it) - now) / 60).toInt().coerceAtLeast(0) }
        }.getOrNull()
    }

    private fun fetchForecastJson(lat: Double, lon: Double): String {
        val url = "https://api.open-meteo.com/v1/forecast?" +
                "latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,visibility,dew_point_2m" +
                "&hourly=temperature_2m,apparent_temperature,precipitation_probability,precipitation,weather_code,cloud_cover,wind_speed_10m,uv_index,is_day,pressure_msl" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,daylight_duration,uv_index_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max" +
                "&past_days=1&forecast_days=14&timezone=auto&timeformat=unixtime"
        return httpGet(url)
    }

    private fun fetchAirQualityJson(lat: Double, lon: Double): String {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality?" +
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
                        precipProbMax = dPrecipProb.optInt(i, 0),
                        precipSumMm = dPrecipSum.optDouble(i, 0.0),
                        windSpeedMaxKmh = dWindMax.optDouble(i, 0.0),
                        uvIndexMax = dUv.optDouble(i, 0.0),
                        sunriseIso = dSunrise.optLong(i).toString(),
                        sunsetIso = dSunset.optLong(i).toString(),
                        daylightSeconds = dDaylight.optDouble(i, 0.0)
                    )
                )
            }
        }

        val air = parseAirQuality(aqiRoot)
        return WeatherBundle(
            locationName = locationName,
            latitude = lat,
            longitude = lon,
            elevationMeters = elevation,
            lastUpdatedEpochMillis = System.currentTimeMillis(),
            current = currentWeather,
            hourly = futureHourly,
            daily = dailyList,
            airQuality = air,
            alerts = buildAlerts(currentWeather, air)
        )
    }

    private fun parseAirQuality(root: JSONObject?): AirQualityData {
        val c = root?.optJSONObject("current")
        fun v(key: String): Double? = c?.optDouble(key, Double.NaN)?.takeIf { !it.isNaN() }
        val pm25 = v("pm2_5") ?: 0.0
        val pm10 = v("pm10") ?: 0.0
        val o3 = v("ozone") ?: 0.0
        val no2 = v("nitrogen_dioxide") ?: 0.0
        val so2 = v("sulphur_dioxide") ?: 0.0
        val co = v("carbon_monoxide") ?: 0.0
        val hourly = root?.optJSONObject("hourly")?.optJSONArray("us_aqi")
        // CPCB estimate from current values (official CPCB uses 24h/8h averages)
        val cpcb = listOf(
            subIndex(pm25, 30.0, 60.0, 90.0, 120.0, 250.0, 380.0),
            subIndex(pm10, 50.0, 100.0, 250.0, 350.0, 430.0, 510.0),
            subIndex(no2, 40.0, 80.0, 180.0, 280.0, 400.0, 520.0),
            subIndex(so2, 40.0, 80.0, 380.0, 800.0, 1600.0, 2400.0),
            subIndex(co / 1000.0, 1.0, 2.0, 10.0, 17.0, 34.0, 51.0),
            subIndex(o3, 50.0, 100.0, 168.0, 208.0, 748.0, 1000.0)
        ).maxOrNull() ?: 0
        return AirQualityData(
            usAqi = v("us_aqi")?.roundToInt() ?: 0,
            cpcbAqi = cpcb,
            pm25 = pm25, pm10 = pm10, o3 = o3, no2 = no2, so2 = so2, co = co,
            dustUgM3 = v("dust") ?: 0.0,
            grassPollen = v("grass_pollen"),
            birchPollen = v("birch_pollen"),
            ragweedPollen = v("ragweed_pollen"),
            hourlyAqi = hourly?.let { a -> List(a.length()) { a.optInt(it, 0) } } ?: emptyList()
        )
    }

    private fun subIndex(value: Double, vararg limits: Double): Int {
        val index = intArrayOf(0, 50, 100, 200, 300, 400, 500)
        var low = 0.0
        for (i in limits.indices) {
            if (value <= limits[i]) {
                val span = max(limits[i] - low, 0.001)
                return (index[i] + (value - low) / span * (index[i + 1] - index[i])).roundToInt()
            }
            low = limits[i]
        }
        return 500
    }

    private fun buildAlerts(now: CurrentWeather, air: AirQualityData): List<WeatherAlertItem> {
        val time = System.currentTimeMillis()
        return buildList {
            if (now.weatherCode >= 95) add(WeatherAlertItem("storm", "Thunderstorm", "Thunderstorm in the area. Stay indoors.", AlertSeverity.SEVERE, time))
            if (now.tempC >= 42.0) add(WeatherAlertItem("heat", "Extreme Heat", "Avoid the afternoon sun and stay hydrated.", AlertSeverity.SEVERE, time))
            if (now.windGustsKmh >= 60.0) add(WeatherAlertItem("wind", "Strong Gusts", "Secure loose objects outdoors.", AlertSeverity.WARNING, time))
            if (air.dustUgM3 > 150) add(WeatherAlertItem("dust", "Dust Advisory", "High airborne dust. Cover your nose and keep windows shut.", AlertSeverity.WARNING, time))
            if (air.cpcbAqi > 300) add(WeatherAlertItem("aqi", "Very Poor Air", "Limit outdoor activity and wear a mask.", AlertSeverity.WARNING, time))
        }
    }
}
