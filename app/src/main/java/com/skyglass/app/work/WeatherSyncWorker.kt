package com.skyglass.app.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class WeatherSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            postStatusPill(temp = 24, weatherCode = 0)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun postStatusPill(temp: Int, weatherCode: Int) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "sky_glass_live_pill"
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Sky Glass Live Temp", NotificationManager.IMPORTANCE_LOW)
        )
        val note = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("Sky Glass • $temp°C")
            .setContentText(if (weatherCode in 51..99) "Rain expected nearby" else "Clear & live synced")
            .setOngoing(true)
            .setSilent(true)
            .build()
        nm.notify(1001, note)
    }
}
