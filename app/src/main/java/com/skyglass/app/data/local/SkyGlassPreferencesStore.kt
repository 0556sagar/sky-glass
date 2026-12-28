package com.skyglass.app.data.local

import com.skyglass.app.domain.model.WeatherAlertItem

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.skyglass.app.domain.model.SavedCity
import com.skyglass.app.domain.model.UserPreferences
import com.skyglass.app.domain.model.UiStyle
import com.skyglass.app.domain.model.WeatherBundle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException

private val Context.skyStore by preferencesDataStore(name = "sky_glass_store")

class SkyGlassPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.skyStore
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val prefsKey = stringPreferencesKey("preferences")
    // Separate key keeps the selected dashboard style safe across preference migrations.
    private val uiStyleKey = stringPreferencesKey("ui_style")
    private val citiesKey = stringPreferencesKey("saved_cities")
    private val activeKey = stringPreferencesKey("active_city")
    private val weatherKey = stringPreferencesKey("weather_cache")

    private val alertKey = stringPreferencesKey("alert_log")

    private val data: Flow<Preferences> = dataStore.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }

    private inline fun <reified T> decode(raw: String?): T? =
        raw?.let { runCatching { json.decodeFromString<T>(it) }.getOrNull() }

    val preferencesFlow: Flow<UserPreferences> = data.map { stored ->
        val decoded = decode<UserPreferences>(stored[prefsKey]) ?: UserPreferences()
        val separatelyStoredStyle = stored[uiStyleKey]?.let { raw ->
            runCatching { UiStyle.valueOf(raw) }.getOrNull()
        }
        decoded.copy(uiStyle = separatelyStoredStyle ?: decoded.uiStyle)
    }
    val savedCitiesFlow: Flow<List<SavedCity>> = data.map { decode<List<SavedCity>>(it[citiesKey]) ?: emptyList() }
    val activeCityFlow: Flow<SavedCity?> = data.map { decode<SavedCity>(it[activeKey]) }
    val cachedWeatherFlow: Flow<WeatherBundle?> = data.map { decode<WeatherBundle>(it[weatherKey]) }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        dataStore.edit {
            val current = decode<UserPreferences>(it[prefsKey]) ?: UserPreferences()
            val updated = transform(current)
            it[prefsKey] = json.encodeToString(updated)
            it[uiStyleKey] = updated.uiStyle.name
        }
    }

    /** Persist the dashboard design independently from unrelated settings changes. */
    suspend fun setUiStyle(style: UiStyle) {
        dataStore.edit {
            val current = decode<UserPreferences>(it[prefsKey]) ?: UserPreferences()
            val updated = current.copy(uiStyle = style)
            it[prefsKey] = json.encodeToString(updated)
            it[uiStyleKey] = style.name
        }
    }

    suspend fun addSavedCity(city: SavedCity) {
        dataStore.edit {
            val list = decode<List<SavedCity>>(it[citiesKey]) ?: emptyList()
            it[citiesKey] = json.encodeToString(list.filterNot { c -> c.id == city.id } + city)
        }
    }

    suspend fun removeSavedCity(id: String) {
        dataStore.edit {
            val list = decode<List<SavedCity>>(it[citiesKey]) ?: emptyList()
            it[citiesKey] = json.encodeToString(list.filterNot { c -> c.id == id })
            if (decode<SavedCity>(it[activeKey])?.id == id) it.remove(activeKey)
        }
    }

    suspend fun setActiveCity(city: SavedCity) {
        dataStore.edit { it[activeKey] = json.encodeToString(city) }
    }

    suspend fun saveWeatherCache(bundle: WeatherBundle) {
        dataStore.edit { it[weatherKey] = json.encodeToString(bundle) }
    }

    suspend fun clearWeatherCache() {
        dataStore.edit { it.remove(weatherKey) }
    }

    val alertLogFlow: Flow<List<WeatherAlertItem>> = data.map { decode<List<WeatherAlertItem>>(it[alertKey]) ?: emptyList() }

    suspend fun logAlerts(alerts: List<WeatherAlertItem>) {
        if (alerts.isEmpty()) return
        dataStore.edit {
            var log = decode<List<WeatherAlertItem>>(it[alertKey]) ?: emptyList()
            alerts.forEach { a ->
                val recent = log.any { old -> old.id == a.id && a.timestampMillis - old.timestampMillis < 6 * 3_600_000L }
                if (!recent) log = listOf(a) + log
            }
            it[alertKey] = json.encodeToString(log.take(30))
        }
    }

    suspend fun exportBackupJson(): String {
        val prefs = preferencesFlow.first()
        val cities = savedCitiesFlow.first()
        return buildJsonObject {
            put("preferences", json.encodeToString(prefs))
            put("savedCities", json.encodeToString(cities))
        }.toString()
    }
}
