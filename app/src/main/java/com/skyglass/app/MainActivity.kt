package com.skyglass.app

import android.Manifest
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.skyglass.app.data.local.SkyGlassDataStore
import com.skyglass.app.data.remote.OpenMeteoWeatherService
import com.skyglass.app.domain.model.WeatherScreenState
import com.skyglass.app.ui.screens.GlassSettingsSheet
import com.skyglass.app.ui.screens.SkyGlassDashboardScreen
import com.skyglass.app.ui.screens.SkyGlassSettings
import com.skyglass.app.ui.theme.SkyGlassTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyGlassTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                // Initialize settings from DataStore so preferences persist across launches
                // Read settings from DataStore with explicit defaults
                // Using fully qualified name to avoid import resolution issues in compose
                val dataStoreRepo = com.skyglass.app.data.local.SkyGlassDataStore(context)
                // Read values with explicit defaults to avoid type inference issues
                val glassOpacity: Float = dataStoreRepo.glassOpacity ?: 0.20f
                val glowIntensity: Float = dataStoreRepo.glowIntensity ?: 0.65f
                val useFahrenheit: Boolean = dataStoreRepo.useFahrenheit ?: false
                val useMph: Boolean = dataStoreRepo.useMph ?: false
                var weatherState by remember { mutableStateOf<WeatherScreenState>(WeatherScreenState.Loading) }
                var showSettings by remember { mutableStateOf(false) }
                // Derived settings state that mirrors DataStore
                var settings by remember { mutableStateOf(SkyGlassSettings(glassOpacity, glowIntensity, useFahrenheit = useFahrenheit, useMph = useMph)) }

                fun refreshWeather() {
                    scope.launch {
                        weatherState = WeatherScreenState.Loading
                        val (lat, lon) = resolveCoordinates(context)
                        weatherState = try {
                            val data = OpenMeteoWeatherService.fetchWeather(context, lat, lon)
                            WeatherScreenState.Success(data)
                        } catch (e: Exception) {
                            WeatherScreenState.Error(
                                e.localizedMessage ?: "Unable to load weather data. Please check your connection."
                            )
                        }
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    refreshWeather()
                }

                LaunchedEffect(Unit) {
                    if (hasLocationPermission(context)) {
                        refreshWeather()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }

// Edge-to-edge insets: apply padding composable so content doesn't
// overlap system bars on Android 12+. The SkyGlassTheme Surface already
// applies PrefabSizedPadding; we keep it consistent here.

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF060D1E)
                ) {
                    SkyGlassDashboardScreen(
                        state = weatherState,
                        onRetry = { refreshWeather() },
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

    private fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun resolveCoordinates(context: Context): Pair<Double, Double> {
        if (!hasLocationPermission(context)) {
            return OpenMeteoWeatherService.DEFAULT_LATITUDE to OpenMeteoWeatherService.DEFAULT_LONGITUDE
        }
        return try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = locationManager.getProviders(true)
            var bestLocation: Location? = null
            for (provider in providers) {
                val loc = runCatching {
                    locationManager.getLastKnownLocation(provider)
                }.getOrNull()
                if (loc != null && (bestLocation == null || loc.time > bestLocation.time)) {
                    bestLocation = loc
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
