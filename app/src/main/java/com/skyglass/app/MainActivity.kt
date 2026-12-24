package com.skyglass.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.skyglass.app.audio.ProceduralAudioEngine
import com.skyglass.app.data.remote.OpenMeteoWeatherService
import com.skyglass.app.domain.model.WeatherScreenState
import com.skyglass.app.ui.components.GlassSettingsSheet
import com.skyglass.app.ui.components.SkyGlassSettings
import com.skyglass.app.ui.screens.SkyGlassDashboardScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

class MainActivity : ComponentActivity() {

    private val audioEngine = ProceduralAudioEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var settings by remember { mutableStateOf(SkyGlassSettings()) }
            var showSettings by remember { mutableStateOf(false) }

            var weatherState by remember {
                mutableStateOf<WeatherScreenState>(WeatherScreenState.Loading)
            }
            var permissionHandled by remember {
                mutableStateOf(hasLocationPermission(context))
            }
            var refreshTrigger by remember { mutableIntStateOf(0) }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                permissionHandled = true
                refreshTrigger++
            }

            LaunchedEffect(Unit) {
                if (!hasLocationPermission(context)) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }

            LaunchedEffect(permissionHandled, refreshTrigger) {
                if (!permissionHandled) return@LaunchedEffect
                weatherState = WeatherScreenState.Loading
                weatherState = try {
                    val (lat, lon) = resolveCoordinates(context)
                    val data = OpenMeteoWeatherService.fetchWeather(
                        context = context,
                        latitude = lat,
                        longitude = lon
                    )
                    WeatherScreenState.Success(data)
                } catch (e: Exception) {
                    WeatherScreenState.Error(
                        message = e.message ?: "Unable to fetch live weather data.",
                        isOffline = e is IOException
                    )
                }
            }

            LaunchedEffect(settings.ambientAudioOn, settings.sleepTimerMin) {
                if (settings.ambientAudioOn) {
                    audioEngine.start(scope)
                    if (settings.sleepTimerMin > 0) {
                        delay(settings.sleepTimerMin * 60_000L)
                        audioEngine.stop()
                        settings = settings.copy(ambientAudioOn = false)
                    }
                } else {
                    audioEngine.stop()
                }
            }

            MaterialTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    SkyGlassDashboardScreen(
                        state = weatherState,
                        onRetry = { refreshTrigger++ },
                        onOpenSettings = { showSettings = true }
                    )

                    if (showSettings) {
                        GlassSettingsSheet(
                            settings = settings,
                            onUpdate = { settings = it },
                            onDismiss = { showSettings = false }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioEngine.stop()
    }

    private fun hasLocationPermission(context: Context): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    private fun resolveCoordinates(context: Context): Pair<Double, Double> {
        if (!hasLocationPermission(context)) {
            return OpenMeteoWeatherService.DEFAULT_LATITUDE to OpenMeteoWeatherService.DEFAULT_LONGITUDE
        }
        return try {
            val locationManager =
                context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            var bestLocation: Location? = null
            if (locationManager != null) {
                for (provider in providers) {
                    val loc = runCatching {
                        locationManager.getLastKnownLocation(provider)
                    }.getOrNull()
                    if (loc != null && (bestLocation == null || loc.time > bestLocation.time)) {
                        bestLocation = loc
                    }
                }
            }
            if (bestLocation != null) {
                bestLocation.latitude to bestLocation.longitude
            } else {
                OpenMeteoWeatherService.DEFAULT_LATITUDE to OpenMeteoWeatherService.DEFAULT_LONGITUDE
            }
        } catch (_: SecurityException) {
            OpenMeteoWeatherService.DEFAULT_LATITUDE to OpenMeteoWeatherService.DEFAULT_LONGITUDE
        }
    }
}
