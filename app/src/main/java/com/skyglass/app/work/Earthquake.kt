package com.skyglass.app.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.skyglass.app.R
import com.skyglass.app.data.local.SkyGlassPreferencesStore
import com.skyglass.app.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

data class Quake(val id: String, val magnitude: Double, val place: String)

object EarthquakeRepository {
    /** Newest USGS quake in range during the last 2 hours that was not reported before. */
    suspend fun newQuake(context: Context, p: UserPreferences, lat: Double, lon: Double): Quake? = withContext(Dispatchers.IO) {
        runCatching {
            val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val url = "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&orderby=time&limit=1" +
                "&latitude=$lat&longitude=$lon&maxradiuskm=${p.quakeRadiusKm}&minmagnitude=${p.quakeMinMag}" +
                "&starttime=${iso.format(Date(System.currentTimeMillis() - 7_200_000L))}"
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 10000
            c.readTimeout = 10000
            val features = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONArray("features")
            if (features.length() == 0) return@runCatching null
            val f = features.getJSONObject(0)
            val id = f.getString("id")
            val seen = context.getSharedPreferences("quake", Context.MODE_PRIVATE)
            if (seen.getString("last", null) == id) return@runCatching null
            seen.edit().putString("last", id).apply()
            val props = f.getJSONObject("properties")
            Quake(id, props.getDouble("mag"), props.getString("place"))
        }.getOrNull()
    }
}

object EarthquakeAlert {
    private var player: MediaPlayer? = null

    fun vibrate(context: Context) {
        @Suppress("DEPRECATION")
        val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        val pattern = longArrayOf(0, 600, 300, 600, 300, 600)
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createWaveform(pattern, -1))
        else @Suppress("DEPRECATION") v.vibrate(pattern, -1)
    }

    fun play(context: Context) {
        stop()
        player = MediaPlayer.create(context.applicationContext, R.raw.earthquake_alert)?.apply { start() }
        vibrate(context)
    }

    fun stop() {
        player?.release()
        player = null
    }

    fun notify(context: Context, q: Quake) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val sound = Uri.parse("android.resource://${context.packageName}/${R.raw.earthquake_alert}")
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("quake", "Earthquake alerts", NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(sound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            channel.enableVibration(true)
            manager.createNotificationChannel(channel)
        }
        @Suppress("DEPRECATION")
        val n = NotificationCompat.Builder(context, "quake")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Earthquake M${q.magnitude} reported")
            .setContentText(q.place)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(sound)
            .build()
        manager.notify(q.id.hashCode(), n)
    }
}

class EarthquakeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val store = SkyGlassPreferencesStore(applicationContext)
        val p = store.preferencesFlow.first()
        if (!p.quakeEnabled) return Result.success()
        val last = applicationContext.getSharedPreferences("quake", Context.MODE_PRIVATE)
        val city = store.activeCityFlow.first() ?: store.savedCitiesFlow.first().firstOrNull()
        val lat = last.getString("lat", null)?.toDoubleOrNull() ?: city?.latitude ?: return Result.success()
        val lon = last.getString("lon", null)?.toDoubleOrNull() ?: city?.longitude ?: return Result.success()
        EarthquakeRepository.newQuake(applicationContext, p, lat, lon)?.let { EarthquakeAlert.notify(applicationContext, it) }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<EarthquakeWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("quake_check", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
