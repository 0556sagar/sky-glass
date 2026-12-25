package com.skyglass.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.skyglass.app.domain.model.SavedCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

sealed class LocationResolveResult {
    data class Success(val city: SavedCity, val accuracyMeters: Float?) : LocationResolveResult()
    data class PermissionRequired(val fallbackCity: SavedCity) : LocationResolveResult()
    data class GpsDisabled(val fallbackCity: SavedCity) : LocationResolveResult()
    data class FallbackUsed(val city: SavedCity, val reason: String) : LocationResolveResult()
}

class SkyGlassLocationManager(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun hasAnyLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isGpsEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        return lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveDeviceLocation(savedFallback: SavedCity?): LocationResolveResult {
        val defaultCity = savedFallback ?: SavedCity(
            id = "kherwara_default",
            name = "Kherwara",
            admin1 = "Rajasthan",
            country = "India",
            latitude = 23.9833,
            longitude = 73.6000
        )

        if (!hasAnyLocationPermission()) {
            return LocationResolveResult.PermissionRequired(defaultCity)
        }

        val location = fetchCurrentLocation() ?: fetchLastKnownLocation()
        if (location == null) {
            return if (!isGpsEnabled()) {
                LocationResolveResult.GpsDisabled(defaultCity)
            } else {
                LocationResolveResult.FallbackUsed(
                    city = defaultCity,
                    reason = "Unable to acquire GPS fix; showing saved location."
                )
            }
        }

        val resolvedName = reverseGeocode(location.latitude, location.longitude)
        val gpsCity = SavedCity(
            id = "gps_current",
            name = resolvedName,
            latitude = location.latitude,
            longitude = location.longitude,
            isCurrentGps = true
        )
        return LocationResolveResult.Success(gpsCity, location.accuracy)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
            cont.invokeOnCancellation { cts.cancel() }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchLastKnownLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        }

    private suspend fun reverseGeocode(lat: Double, lon: Double): String =
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) {
                    return@withContext String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
                }
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine<List<android.location.Address>> { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { res -> cont.resume(res) }
                    }
                } else {
                    geocoder.getFromLocation(lat, lon, 1)
                }

                val addr = list?.firstOrNull()
                val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
                val state = addr?.adminArea
                when {
                    !city.isNullOrBlank() && !state.isNullOrBlank() && city != state -> "$city, $state"
                    !city.isNullOrBlank() -> city
                    else -> String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
                }
            } catch (_: Exception) {
                String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
            }
        }
}
