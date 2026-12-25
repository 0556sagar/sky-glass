package com.skyglass.app.domain.engine

import com.skyglass.app.domain.model.*

fun WeatherBundle.alertsFor(prefs: UserPreferences): List<WeatherAlertItem> {
    if (current.windSpeedKmh < prefs.windAlertThresholdKmh) return alerts
    return alerts + WeatherAlertItem(
        "wind_limit", "Wind above your limit",
        "Wind is over ${prefs.windAlertThresholdKmh} km/h.", AlertSeverity.WARNING, lastUpdatedEpochMillis
    )
}
