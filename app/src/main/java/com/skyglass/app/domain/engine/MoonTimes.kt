package com.skyglass.app.domain.engine

import kotlin.math.*

/** Low-precision moon position (accurate to a few minutes), scanned minute by minute. */
object MoonTimes {
    private fun rad(d: Double) = d * PI / 180

    private fun altitude(epochSec: Long, lat: Double, lon: Double): Double {
        val d = epochSec / 86400.0 - 10957.5 // days since J2000
        val l = rad(218.316 + 13.176396 * d)
        val m = rad(134.963 + 13.064993 * d)
        val f = rad(93.272 + 13.229350 * d)
        val elong = rad(297.850 + 12.190749 * d)
        val sunM = rad(357.529 + 0.98560028 * d)
        val lam = l + rad(6.289 * sin(m) + 1.274 * sin(2 * elong - m) + 0.658 * sin(2 * elong) - 0.186 * sin(sunM))
        val beta = rad(5.128 * sin(f))
        val e = rad(23.439)
        val ra = atan2(sin(lam) * cos(e) - tan(beta) * sin(e), cos(lam))
        val dec = asin(sin(beta) * cos(e) + cos(beta) * sin(e) * sin(lam))
        val h = rad(280.46061837 + 360.98564736629 * d + lon) - ra
        return asin(sin(rad(lat)) * sin(dec) + cos(rad(lat)) * cos(dec) * cos(h))
    }

    /** (moonrise, moonset) in the 24 h after dayStart; null if it does not happen that day. */
    fun riseSet(dayStart: Long, lat: Double, lon: Double): Pair<Long?, Long?> {
        val horizon = rad(0.125)
        var rise: Long? = null
        var set: Long? = null
        var above = altitude(dayStart, lat, lon) > horizon
        for (i in 1..1440) {
            val t = dayStart + i * 60L
            val now = altitude(t, lat, lon) > horizon
            if (now && !above) rise = t
            if (!now && above) set = t
            above = now
        }
        return rise to set
    }
}
