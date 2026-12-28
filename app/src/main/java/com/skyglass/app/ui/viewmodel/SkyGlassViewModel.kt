package com.skyglass.app.ui.viewmodel

import com.skyglass.app.domain.engine.alertsFor

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.skyglass.app.data.local.SkyGlassPreferencesStore
import com.skyglass.app.data.location.LocationResolveResult
import com.skyglass.app.data.location.SkyGlassLocationManager
import com.skyglass.app.data.remote.OpenMeteoClient
import com.skyglass.app.domain.engine.AstronomyEngine
import com.skyglass.app.domain.engine.SkyIntelligenceReport
import com.skyglass.app.domain.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SkyGlassUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val weather: WeatherBundle? = null,
    val skyReport: SkyIntelligenceReport? = null,
    val preferences: UserPreferences = UserPreferences(),
    val savedCities: List<SavedCity> = emptyList(),
    val searchResults: List<SavedCity> = emptyList(),
    val isSearchingCity: Boolean = false,
    val errorMessage: String? = null,
    val locationBannerMessage: String? = null,
    val needsLocationPermission: Boolean = false,
    val needsGpsEnable: Boolean = false,
    val gpsAccuracyMeters: Float? = null,
    val alertLog: List<WeatherAlertItem> = emptyList()
)

class SkyGlassViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SkyGlassPreferencesStore(application)
    private val client = OpenMeteoClient()
    private val locationManager = SkyGlassLocationManager(application)

    private val _uiState = MutableStateFlow(SkyGlassUiState())
    val uiState: StateFlow<SkyGlassUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var refreshJob: Job? = null

    private fun sameLocation(a: WeatherBundle?, city: SavedCity): Boolean =
        a != null && kotlin.math.abs(a.latitude - city.latitude) < 0.05 &&
            kotlin.math.abs(a.longitude - city.longitude) < 0.05

    init {
        viewModelScope.launch {
            store.alertLogFlow.collect { log -> _uiState.update { it.copy(alertLog = log) } }
        }
        viewModelScope.launch {
            combine(
                store.preferencesFlow,
                store.savedCitiesFlow,
                store.cachedWeatherFlow
            ) { prefs, cities, cached ->
                Triple(prefs, cities, cached)
            }.collect { (prefs, cities, cached) ->
                _uiState.update { state ->
                    val currentWeather = when {
                        state.weather == null -> cached?.copy(isOfflineCache = true)
                        cached != null &&
                            kotlin.math.abs(cached.latitude - state.weather.latitude) < 0.05 &&
                            kotlin.math.abs(cached.longitude - state.weather.longitude) < 0.05 &&
                            cached.lastUpdatedEpochMillis > state.weather.lastUpdatedEpochMillis ->
                            cached.copy(isOfflineCache = true)
                        else -> state.weather
                    }
                    val report = currentWeather?.let { buildSkyReport(it, prefs) }
                    state.copy(
                        preferences = prefs,
                        savedCities = cities,
                        weather = currentWeather,
                        skyReport = report,
                        isLoading = state.isLoading && currentWeather == null
                    )
                }
            }
        }
        refreshWeather(isManualRefresh = false)
    }

    fun refreshWeather(isManualRefresh: Boolean = true) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.weather == null,
                    isRefreshing = isManualRefresh,
                    errorMessage = null
                )
            }

            val prefs = store.preferencesFlow.first()
            val activeSaved = store.activeCityFlow.first() ?: store.savedCitiesFlow.first().firstOrNull()

            val targetCity: SavedCity = if (prefs.useGps) {
                when (val locRes = locationManager.resolveDeviceLocation(activeSaved)) {
                    is LocationResolveResult.Success -> {
                        _uiState.update {
                            it.copy(
                                needsLocationPermission = false,
                                needsGpsEnable = false,
                                locationBannerMessage = null,
                                gpsAccuracyMeters = locRes.accuracyMeters
                            )
                        }
                        locRes.city
                    }
                    is LocationResolveResult.PermissionRequired -> {
                        _uiState.update {
                            it.copy(
                                needsLocationPermission = true,
                                needsGpsEnable = false,
                                locationBannerMessage = "Location permission needed for live GPS weather."
                            )
                        }
                        locRes.fallbackCity
                    }
                    is LocationResolveResult.GpsDisabled -> {
                        _uiState.update {
                            it.copy(
                                needsLocationPermission = false,
                                needsGpsEnable = true,
                                locationBannerMessage = "GPS is turned off. Tap to enable or pick a city."
                            )
                        }
                        locRes.fallbackCity
                    }
                    is LocationResolveResult.FallbackUsed -> {
                        _uiState.update {
                            it.copy(
                                needsLocationPermission = false,
                                needsGpsEnable = false,
                                locationBannerMessage = locRes.reason
                            )
                        }
                        locRes.city
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        needsLocationPermission = false,
                        needsGpsEnable = false,
                        locationBannerMessage = null
                    )
                }
                activeSaved ?: SavedCity(
                    id = "kherwara_default",
                    name = "Kherwara",
                    admin1 = "Rajasthan",
                    country = "India",
                    latitude = 23.9833,
                    longitude = 73.6000
                )
            }

            // Never keep showing another city's weather while this location is loading.
            val matchingCache = store.cachedWeatherFlow.first()?.takeIf { sameLocation(it, targetCity) }
            _uiState.update { state ->
                val visibleWeather = when {
                    state.weather != null && sameLocation(state.weather, targetCity) -> state.weather
                    else -> matchingCache?.copy(isOfflineCache = true)
                }
                state.copy(
                    weather = visibleWeather,
                    skyReport = visibleWeather?.let { buildSkyReport(it, state.preferences) },
                    isLoading = visibleWeather == null,
                    isRefreshing = isManualRefresh,
                    errorMessage = null
                )
            }
            fetchWithBackoff(targetCity)
        }
    }

    private suspend fun fetchWithBackoff(city: SavedCity) {
        val displayTitle = listOf(city.alias.ifBlank { city.name }, city.admin1)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")

        var attempt = 0
        var lastError: Throwable? = null
        while (attempt < 2) {
            val result = client.fetchCompleteWeather(city.latitude, city.longitude, displayTitle)
            if (result.isSuccess) {
                val bundle = result.getOrThrow()
                store.saveWeatherCache(bundle)
                store.logAlerts(bundle.alertsFor(store.preferencesFlow.first()))
                val prefs = _uiState.value.preferences
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        weather = bundle,
                        skyReport = buildSkyReport(bundle, prefs),
                        errorMessage = null
                    )
                }
                return
            } else {
                lastError = result.exceptionOrNull()
                attempt++
                if (attempt < 2) delay(900L)
            }
        }

        // Network failed -> keep cached data with offline banner, or surface explicit error
        _uiState.update { state ->
            val cached = state.weather?.takeIf { sameLocation(it, city) }?.copy(isOfflineCache = true)
            state.copy(
                isLoading = false,
                isRefreshing = false,
                weather = cached,
                errorMessage = if (cached == null) {
                    "Network error: ${lastError?.localizedMessage ?: "Check internet connection"}"
                } else {
                    "Offline mode: showing cached forecast."
                }
            )
        }
    }

    fun onPermissionResult() {
        refreshWeather(isManualRefresh = true)
    }

    fun searchCities(query: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearchingCity = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350L)
            _uiState.update { it.copy(isSearchingCity = true) }
            val res = client.searchCities(query)
            _uiState.update {
                it.copy(
                    isSearchingCity = false,
                    searchResults = res.getOrDefault(emptyList())
                )
            }
        }
    }

    fun selectManualCity(city: SavedCity) {
        viewModelScope.launch {
            store.addSavedCity(city)
            store.setActiveCity(city)
            store.updatePreferences { it.copy(useGps = false) }
            _uiState.update { it.copy(searchResults = emptyList(), weather = null, skyReport = null, isLoading = true) }
            refreshWeather(isManualRefresh = true)
        }
    }

    fun enableGpsMode() {
        viewModelScope.launch {
            store.updatePreferences { it.copy(useGps = true) }
            refreshWeather(isManualRefresh = true)
        }
    }

    fun removeSavedCity(cityId: String) {
        viewModelScope.launch {
            store.removeSavedCity(cityId)
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            store.updatePreferences(transform)
        }
    }

    fun setUiStyle(style: UiStyle) {
        viewModelScope.launch {
            store.setUiStyle(style)
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            store.clearWeatherCache()
        }
    }

    private fun buildSkyReport(bundle: WeatherBundle, prefs: UserPreferences): SkyIntelligenceReport {
        val today = bundle.daily.firstOrNull()
        val nowSec = System.currentTimeMillis() / 1000L
        val sunriseSec = today?.sunriseIso?.toLongOrNull() ?: (nowSec - 14400L)
        val sunsetSec = today?.sunsetIso?.toLongOrNull() ?: (nowSec + 28800L)
        return AstronomyEngine.computeSkyReport(
            nowEpochSec = nowSec,
            sunriseEpochSec = sunriseSec,
            sunsetEpochSec = sunsetSec,
            cloudCoverPercent = bundle.current.cloudCoverPercent,
            visibilityKm = bundle.current.visibilityKm,
            use24Hour = prefs.use24Hour
        )
    }
}
