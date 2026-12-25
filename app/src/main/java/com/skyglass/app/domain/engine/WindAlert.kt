package com.skyglass.app.domain.engine

import com.skyglass.app.domain.model.*

fun WeatherBundle.alertsFor(prefs: UserPreferences): List<WeatherAlertItem> {
    val extra = mutableListOf<WeatherAlertItem>()
    fun add(id: String, title: String, text: String) {
        extra += WeatherAlertItem(id, title, text, AlertSeverity.WARNING, lastUpdatedEpochMillis)
    }
    if (current.windSpeedKmh >= prefs.windAlertThresholdKmh)
        add("wind_limit", "Wind above your limit", "Wind is over ${prefs.windAlertThresholdKmh} km/h.")
    if (current.feelsLikeC >= 42) add("heat", "Heat warning", "Feels like 42°C or more. Stay hydrated and avoid the sun.")
    if (current.feelsLikeC <= 5) add("cold", "Cold warning", "Feels like 5°C or less. Dress warmly.")
    return alerts + extra
}
