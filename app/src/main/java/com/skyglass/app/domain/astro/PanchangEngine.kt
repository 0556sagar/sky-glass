package com.skyglass.app.domain.astro

import com.skyglass.app.domain.model.PanchangInfo
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

object PanchangEngine {
    private val tithis = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima/Amavasya"
    )
    private val nakshatras = listOf(
        "Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra",
        "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni",
        "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha",
        "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta",
        "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"
    )

    fun compute(date: LocalDate = LocalDate.now()): PanchangInfo {
        val refNewMoon = LocalDate.of(2024, 1, 11)
        val daysSince = ChronoUnit.DAYS.between(refNewMoon, date).toDouble()
        val synodicMonth = 29.53058867
        val age = ((daysSince % synodicMonth) + synodicMonth) % synodicMonth
        val paksha = if (age < 14.765) "Shukla Paksha" else "Krishna Paksha"
        val tithiIndex = ((age / synodicMonth) * 30.0).toInt() % 15
        val nakIndex = ((daysSince % 27.32166) + 27.32166).toInt() % nakshatras.size
        val illum = ((1.0 - cos((age / synodicMonth) * 2.0 * Math.PI)) * 50.0).roundToInt().coerceIn(0, 100)
        val phaseLabel = when {
            age < 1.5 || age > 28.0 -> "New Moon"
            abs(age - 14.765) < 1.5 -> "Full Moon"
            age < 14.765 -> "Waxing"
            else -> "Waning"
        }
        return PanchangInfo(
            tithi = tithis[tithiIndex],
            paksha = paksha,
            nakshatra = nakshatras[nakIndex],
            moonPhaseLabel = phaseLabel,
            moonIlluminationPct = illum
        )
    }

    fun stargazingScore(cloudCoverPct: Int, aqi: Int, moonIllumPct: Int): Int {
        val cloudPenalty = (cloudCoverPct * 0.55).toInt()
        val aqiPenalty = (aqi / 10).coerceAtMost(25)
        val moonPenalty = (moonIllumPct / 6).coerceAtMost(15)
        return (100 - cloudPenalty - aqiPenalty - moonPenalty).coerceIn(0, 100)
    }

    fun safeSunMinutes(uvIndex: Float): Int {
        if (uvIndex <= 1f) return 120
        return (180f / uvIndex).roundToInt().coerceIn(10, 120)
    }
}
