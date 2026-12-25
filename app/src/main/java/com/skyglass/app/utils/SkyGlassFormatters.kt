package com.skyglass.app.utils

import androidx.compose.ui.graphics.Color
import com.skyglass.app.domain.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class AqiVisualInfo(
    val value: Int,
    val standardLabel: String,
    val category: String,
    val categoryHi: String,
    val color: Color,
    val advice: String,
    val maskAdvice: String
)

object SkyGlassFormatters {

    fun formatTemp(tempC: Double, unit: TempUnit, includeSymbol: Boolean = false): String {
        val converted = if (unit == TempUnit.FAHRENHEIT) (tempC * 9.0 / 5.0) + 32.0 else tempC
        val rounded = converted.roundToInt()
        return if (includeSymbol) "$rounded${unit.symbol}" else "$rounded°"
    }

    fun formatWind(speedKmh: Double, unit: WindUnit): String {
        return when (unit) {
            WindUnit.KMH -> "${speedKmh.roundToInt()} km/h"
            WindUnit.MPH -> "${(speedKmh * 0.621371).roundToInt()} mph"
            WindUnit.MS -> String.format(Locale.US, "%.1f m/s", speedKmh / 3.6)
        }
    }

    fun formatPressure(hpa: Double, unit: PressureUnit): String {
        return when (unit) {
            PressureUnit.HPA -> "${hpa.roundToInt()} hPa"
            PressureUnit.INHG -> String.format(Locale.US, "%.2f inHg", hpa * 0.02953)
            PressureUnit.MMHG -> "${(hpa * 0.750062).roundToInt()} mmHg"
        }
    }

    fun getWindDirectionLabel(deg: Int): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg % 360) + 360) % 360 / 45.0).roundToInt() % 8
        return dirs[idx]
    }

    fun getBeaufortScale(speedKmh: Double): Pair<Int, String> {
        return when {
            speedKmh < 1 -> 0 to "Calm"
            speedKmh < 6 -> 1 to "Light Air"
            speedKmh < 12 -> 2 to "Light Breeze"
            speedKmh < 20 -> 3 to "Gentle Breeze"
            speedKmh < 29 -> 4 to "Moderate Breeze"
            speedKmh < 39 -> 5 to "Fresh Breeze"
            speedKmh < 50 -> 6 to "Strong Breeze"
            speedKmh < 62 -> 7 to "Near Gale"
            speedKmh < 75 -> 8 to "Gale"
            else -> 9 to "Severe Gale"
        }
    }

    fun getFeelsLikeReason(tempC: Double, feelsLikeC: Double, humidity: Int, windKmh: Double): String {
        val diff = feelsLikeC - tempC
        return when {
            diff >= 2.0 && humidity >= 60 -> "Humidity ($humidity%) makes it feel warmer."
            diff <= -2.0 && windKmh >= 15 -> "Wind chill makes it feel cooler."
            else -> "Similar to the actual air temperature."
        }
    }

    fun getClothingAdvice(tempC: Double, precipProb: Int, windKmh: Double): String {
        return when {
            precipProb >= 50 -> "Carry an umbrella or rain jacket today."
            tempC >= 35.0 -> "Wear light cotton clothes, sunglasses, and stay hydrated."
            tempC >= 24.0 -> "Light breathable clothing is ideal."
            tempC in 16.0..23.9 -> "Comfortable weather; carry a light layer for evening."
            tempC in 10.0..15.9 -> "Wear a light jacket or sweater."
            else -> "Bundle up with a warm coat or thermal layers."
        }
    }

    fun getOutdoorScore(tempC: Double, precipProb: Int, cpcbAqi: Int, windKmh: Double): Pair<Int, String> {
        var score = 100
        if (tempC > 38.0 || tempC < 8.0) score -= 25
        if (precipProb > 40) score -= (precipProb / 2)
        if (cpcbAqi > 150) score -= 25
        if (windKmh > 30) score -= 15
        val finalScore = score.coerceIn(10, 98)
        val label = when {
            finalScore >= 80 -> "Great for Outdoors"
            finalScore >= 55 -> "Good with Precautions"
            else -> "Limit Outdoor Activity"
        }
        return finalScore to label
    }

    fun getWmoCondition(code: Int, lang: AppLanguage): String {
        val isHi = lang == AppLanguage.HINDI
        return when (code) {
            0 -> if (isHi) "साफ़ आसमान" else "Clear Sky"
            1 -> if (isHi) "मुख्यतः साफ़" else "Mainly Clear"
            2 -> if (isHi) "आंशिक बादल" else "Partly Cloudy"
            3 -> if (isHi) "घने बादल" else "Overcast"
            45, 48 -> if (isHi) "कोहरा" else "Foggy"
            51, 53, 55 -> if (isHi) "हल्की फुहार" else "Drizzle"
            61, 63, 65 -> if (isHi) "बारिश" else "Rain"
            71, 73, 75 -> if (isHi) "बर्फ़बारी" else "Snowfall"
            80, 81, 82 -> if (isHi) "तेज़ बौछारें" else "Rain Showers"
            95, 96, 99 -> if (isHi) "आंधी और बिजली" else "Thunderstorm"
            else -> if (isHi) "साफ़ मौसम" else "Clear"
        }
    }

    fun getWmoEmoji(code: Int, isDay: Boolean): String {
        return when (code) {
            0 -> if (isDay) "☀️" else "🌙"
            1, 2 -> if (isDay) "⛅" else "☁️"
            3 -> "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
            71, 73, 75 -> "❄️"
            95, 96, 99 -> "⛈️"
            else -> if (isDay) "☀️" else "🌙"
        }
    }

    /**
     * Bug #2 Fix: Single clean "Updated HH:mm" or relative time
     */
    fun formatUpdatedLabel(epochMillis: Long, use24Hour: Boolean, lang: AppLanguage): String {
        if (epochMillis <= 0L) return if (lang == AppLanguage.HINDI) "अपडेट हो रहा है..." else "Updating..."
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMillis))
        return if (lang == AppLanguage.HINDI) "अपडेट: $timeStr" else "Updated $timeStr"
    }

    fun formatEpochTime(epochSeconds: Long, use24Hour: Boolean): String {
        val pattern = if (use24Hour) "HH:mm" else "h a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochSeconds * 1000L))
    }

    fun formatDayName(epochSeconds: Long, index: Int, lang: AppLanguage): String {
        if (index == 0) return if (lang == AppLanguage.HINDI) "आज" else "Today"
        val locale = if (lang == AppLanguage.HINDI) Locale("hi", "IN") else Locale.getDefault()
        return SimpleDateFormat("EEE", locale).format(Date(epochSeconds * 1000L))
    }

    /**
     * Bug #6 Fix: Accurate CPCB & US AQI Categorization
     */
    fun getAqiVisualInfo(aqiData: AirQualityData, standard: AqiStandard): AqiVisualInfo {
        if (standard == AqiStandard.CPCB) {
            val v = aqiData.cpcbAqi
            return when (v) {
                in 0..50 -> AqiVisualInfo(
                    v, "CPCB", "Good", "अच्छा", Color(0xFF22C55E),
                    "Minimal impact. Fresh air for outdoor exercise.",
                    "No mask needed"
                )
                in 51..100 -> AqiVisualInfo(
                    v, "CPCB", "Satisfactory", "संतोषजनक", Color(0xFF84CC16),
                    "Minor breathing discomfort to sensitive people.",
                    "Optional for sensitive groups"
                )
                in 101..200 -> AqiVisualInfo(
                    v, "CPCB", "Moderate", "मध्यम", Color(0xFFEAB308),
                    "Breathing discomfort to people with asthma or heart issues.",
                    "Consider mask near heavy traffic"
                )
                in 201..300 -> AqiVisualInfo(
                    v, "CPCB", "Poor", "खराब", Color(0xFFF97316),
                    "Breathing discomfort to most people on prolonged exposure.",
                    "Wear N95 mask outdoors"
                )
                in 301..400 -> AqiVisualInfo(
                    v, "CPCB", "Very Poor", "बहुत खराब", Color(0xFFEF4444),
                    "Respiratory illness on prolonged exposure. Run air purifier.",
                    "N95 mask & indoor air purifier advised"
                )
                else -> AqiVisualInfo(
                    v, "CPCB", "Severe", "गंभीर", Color(0xFF991B1B),
                    "Serious health impacts even on healthy people. Avoid outdoors.",
                    "Strict N95 + stay indoors"
                )
            }
        } else {
            val v = aqiData.usAqi
            return when (v) {
                in 0..50 -> AqiVisualInfo(v, "US EPA", "Good", "अच्छा", Color(0xFF22C55E), "Air quality is satisfactory.", "No mask needed")
                in 51..100 -> AqiVisualInfo(v, "US EPA", "Moderate", "मध्यम", Color(0xFFEAB308), "Acceptable air quality.", "Optional")
                in 101..150 -> AqiVisualInfo(v, "US EPA", "Unhealthy (Sensitive)", "संवेदनशील हेतु अस्वस्थ", Color(0xFFF97316), "Sensitive groups may feel effects.", "Mask for sensitive groups")
                in 151..200 -> AqiVisualInfo(v, "US EPA", "Unhealthy", "अस्वस्थ", Color(0xFFEF4444), "Everyone may experience health effects.", "Wear N95 mask")
                else -> AqiVisualInfo(v, "US EPA", "Very Unhealthy", "अत्यंत अस्वस्थ", Color(0xFF7E22CE), "Health alert for everyone.", "Stay indoors")
            }
        }
    }
}
