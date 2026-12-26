package com.skyglass.app.work

import com.skyglass.app.domain.engine.alertsFor

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import androidx.work.*
import com.skyglass.app.MainActivity
import com.skyglass.app.data.local.SkyGlassPreferencesStore
import com.skyglass.app.data.location.LocationResolveResult
import com.skyglass.app.data.location.SkyGlassLocationManager
import com.skyglass.app.data.remote.OpenMeteoClient
import com.skyglass.app.utils.SkyGlassFormatters
import com.skyglass.app.widget.SkyGlassHourlyWidget
import com.skyglass.app.widget.SkyGlassPillWidget
import com.skyglass.app.widget.SkyGlassSmallWidget
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = SkyGlassPreferencesStore(applicationContext)
        val client = OpenMeteoClient()
        val locationManager = SkyGlassLocationManager(applicationContext)

        val prefs = store.preferencesFlow.first()
        val saved = store.activeCityFlow.first() ?: store.savedCitiesFlow.first().firstOrNull()

        val targetCity = if (prefs.useGps) {
            when (val res = locationManager.resolveDeviceLocation(saved)) {
                is LocationResolveResult.Success -> res.city
                is LocationResolveResult.PermissionRequired -> res.fallbackCity
                is LocationResolveResult.GpsDisabled -> res.fallbackCity
                is LocationResolveResult.FallbackUsed -> res.city
            }
        } else {
            saved ?: return Result.success()
        }

        val fetchRes = client.fetchCompleteWeather(
            lat = targetCity.latitude,
            lon = targetCity.longitude,
            locationName = targetCity.name
        )

        val bundle = fetchRes.getOrNull() ?: return Result.retry()
        store.saveWeatherCache(bundle)

        // Update Glance Widgets
        runCatching {
            SkyGlassSmallWidget().updateAll(applicationContext)
            SkyGlassHourlyWidget().updateAll(applicationContext)
            SkyGlassPillWidget().updateAll(applicationContext)
        }

        // Check Severe Alerts or High Rain Probability Next Hour
        val active = bundle.alertsFor(prefs)
        store.logAlerts(active)
        val severeAlert = active.firstOrNull()

        if (severeAlert != null) {
            sendWeatherNotification(
                title = "⚠️ ${severeAlert.title} (${bundle.locationName})",
                body = severeAlert.description
            )
        } else if (bundle.current.precipMm < 0.1) {
            val mins = client.minutesUntilRain(bundle.latitude, bundle.longitude)
            if (mins != null) {
            val tempStr = SkyGlassFormatters.formatTemp(bundle.current.tempC, prefs.tempUnit)
            sendWeatherNotification(
                title = "🌧️ Rain Expected Soon in ${bundle.locationName}",
                body = "Rain likely in about $mins min. Current temp: $tempStr."
            )
            }
        }

        return Result.success()
    }

    private fun sendWeatherNotification(title: String, body: String) {
        val channelId = "sky_glass_alerts"
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Weather & Rain Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(2001, notification)
    }

    companion object {
        private const val WORK_NAME = "sky_glass_periodic_sync"

        fun schedule(context: Context, dataSaver: Boolean, hours: Int = 2) {
            val intervalHours = if (dataSaver) maxOf(6L, hours.toLong()) else hours.toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(intervalHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}

