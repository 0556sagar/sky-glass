package com.skyglass.app.domain.engine

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt

data class SkyIntelligenceReport(
    val sunProgress: Float,
    val isNight: Boolean = false,
    val morningGoldenHour: String,
    val eveningGoldenHour: String,
    val morningBlueHour: String,
    val eveningBlueHour: String,
    val moonPhaseName: String,
    val moonPhaseNameHi: String,
    val moonIlluminationPercent: Int,
    val moonAgeDays: Double,
    val nextFullMoonDate: String,
    val nextNewMoonDate: String,
    val stargazingScore: Int, // 0..100
    val stargazingLabel: String,
    val milkyWayVisible: Boolean,
    val darkSkyWindow: String,
    val solunarRating: String,
    val activeMeteorShower: String
)

object AstronomyEngine {

    fun computeSkyReport(
        nowEpochSec: Long,
        sunriseEpochSec: Long,
        sunsetEpochSec: Long,
        cloudCoverPercent: Int,
        visibilityKm: Double,
        use24Hour: Boolean
    ): SkyIntelligenceReport {
        val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
        val timeFmt = SimpleDateFormat(pattern, Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd MMM", Locale.getDefault())

        fun fmtSec(sec: Long): String = timeFmt.format(Date(sec * 1000L))

        // 1. Live Sun Progress (0.0 at sunrise -> 1.0 at sunset)
        val totalDaylight = (sunsetEpochSec - sunriseEpochSec).coerceAtLeast(1L).toFloat()
        // Day: sunrise -> sunset. Night: sunset -> next sunrise (approximated as +/- 24h).
        val isNight = nowEpochSec < sunriseEpochSec || nowEpochSec > sunsetEpochSec
        val arcStart = when {
            !isNight -> sunriseEpochSec
            nowEpochSec > sunsetEpochSec -> sunsetEpochSec
            else -> sunsetEpochSec - 86400L
        }
        val arcLength = if (isNight) (86400L - totalDaylight.toLong()).coerceAtLeast(1L).toFloat() else totalDaylight
        val sunProgress = ((nowEpochSec - arcStart).toFloat() / arcLength).coerceIn(0f, 1f)

        // 2. Golden Hour (~45 mins after sunrise / before sunset) & Blue Hour (~30 mins outside)
        val morningGolden = "${fmtSec(sunriseEpochSec)} – ${fmtSec(sunriseEpochSec + 2700L)}"
        val eveningGolden = "${fmtSec(sunsetEpochSec - 2700L)} – ${fmtSec(sunsetEpochSec)}"
        val morningBlue = "${fmtSec(sunriseEpochSec - 1800L)} – ${fmtSec(sunriseEpochSec)}"
        val eveningBlue = "${fmtSec(sunsetEpochSec)} – ${fmtSec(sunsetEpochSec + 1800L)}"

        // 3. True Dark Sky Window (Astronomical twilight ~90 mins after sunset to ~90 mins before next sunrise)
        val darkStart = fmtSec(sunsetEpochSec + 5400L)
        val darkEnd = fmtSec(sunriseEpochSec + 86400L - 5400L)
        val darkSkyWindow = "$darkStart – $darkEnd"

        // 4. Synodic Moon Phase Calculation (Known New Moon: Jan 6, 2000 18:14 UTC = 947182440L)
        val synodicMonthSec = 2551442.8
        val knownNewMoonSec = 947182440.0
        val elapsedSec = (nowEpochSec - knownNewMoonSec).coerceAtLeast(0.0)
        val cycleFraction = (elapsedSec % synodicMonthSec) / synodicMonthSec
        val moonAgeDays = cycleFraction * 29.53058867

        // Illumination: 0 at New Moon (0.0), 100% at Full Moon (0.5)
        val illumination = ((1.0 - cos(2.0 * Math.PI * cycleFraction)) / 2.0 * 100.0).roundToInt().coerceIn(0, 100)

        val (phaseEn, phaseHi) = when {
            cycleFraction < 0.03 || cycleFraction >= 0.97 -> "New Moon" to "अमावस्या"
            cycleFraction < 0.22 -> "Waxing Crescent" to "शुक्ल पक्ष द्वितीया"
            cycleFraction < 0.28 -> "First Quarter" to "शुक्ल अष्टमी"
            cycleFraction < 0.47 -> "Waxing Gibbous" to "शुक्ल एकादशी"
            cycleFraction < 0.53 -> "Full Moon" to "पूर्णिमा"
            cycleFraction < 0.72 -> "Waning Gibbous" to "कृष्ण चतुर्थी"
            cycleFraction < 0.78 -> "Last Quarter" to "कृष्ण अष्टमी"
            else -> "Waning Crescent" to "कृष्ण चतुर्दशी"
        }

        // Next New Moon & Full Moon
        val secToNewMoon = ((1.0 - cycleFraction) * synodicMonthSec).toLong()
        val fullFractionDiff = if (cycleFraction <= 0.5) (0.5 - cycleFraction) else (1.5 - cycleFraction)
        val secToFullMoon = (fullFractionDiff * synodicMonthSec).toLong()

        val nextNewMoonStr = dateFmt.format(Date((nowEpochSec + secToNewMoon) * 1000L))
        val nextFullMoonStr = dateFmt.format(Date((nowEpochSec + secToFullMoon) * 1000L))

        // 5. Stargazing Suitability Index (low cloud + low moon glare + good visibility)
        val cloudPenalty = (cloudCoverPercent * 0.65).roundToInt()
        val moonPenalty = (illumination * 0.25).roundToInt()
        val visBonus = if (visibilityKm >= 10.0) 10 else 0
        val starScore = (90 - cloudPenalty - moonPenalty + visBonus).coerceIn(5, 99)

        val starLabel = when {
            starScore >= 75 -> "Excellent"
            starScore >= 50 -> "Good"
            starScore >= 30 -> "Fair"
            else -> "Poor (Cloudy/Bright)"
        }

        val milkyWayVisible = starScore >= 70 && illumination <= 35

        // 6. Solunar Activity
        val solunarRating = when {
            cycleFraction < 0.06 || cycleFraction > 0.94 || (cycleFraction in 0.44..0.56) -> "Peak Activity (Major)"
            cycleFraction in 0.20..0.30 || cycleFraction in 0.70..0.80 -> "Moderate (Minor)"
            else -> "Normal Activity"
        }

        // 7. Meteor Shower Peak Calendar
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            timeInMillis = nowEpochSec * 1000L
        }
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val meteorShower = getActiveMeteorShower(month, day)

        return SkyIntelligenceReport(
            sunProgress = sunProgress,
            isNight = isNight,
            morningGoldenHour = morningGolden,
            eveningGoldenHour = eveningGolden,
            morningBlueHour = morningBlue,
            eveningBlueHour = eveningBlue,
            moonPhaseName = phaseEn,
            moonPhaseNameHi = phaseHi,
            moonIlluminationPercent = illumination,
            moonAgeDays = floor(moonAgeDays * 10.0) / 10.0,
            nextFullMoonDate = nextFullMoonStr,
            nextNewMoonDate = nextNewMoonStr,
            stargazingScore = starScore,
            stargazingLabel = starLabel,
            milkyWayVisible = milkyWayVisible,
            darkSkyWindow = darkSkyWindow,
            solunarRating = solunarRating,
            activeMeteorShower = meteorShower
        )
    }

    private fun getActiveMeteorShower(month: Int, day: Int): String {
        return when {
            month == 1 && day in 1..6 -> "Quadrantids (Peak Jan 3–4)"
            month == 4 && day in 18..25 -> "Lyrids (Peak Apr 22–23)"
            month == 5 && day in 3..9 -> "Eta Aquariids (Peak May 6)"
            month == 7 && day in 26..31 -> "Delta Aquariids (Peak Jul 29)"
            month == 8 && day in 9..16 -> "Perseids (Peak Aug 12–13)"
            month == 10 && day in 18..24 -> "Orionids (Peak Oct 21–22)"
            month == 11 && day in 14..20 -> "Leonids (Peak Nov 17–18)"
            month == 12 && day in 10..17 -> "Geminids (Peak Dec 13–14)"
            month == 12 && day in 20..26 -> "Ursids (Peak Dec 22–23)"
            else -> "No major peak tonight (Next: Quadrantids Jan 3)"
        }
    }
}
