package com.skyglass.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.skyGlassDataStore by preferencesDataStore(name = "sky_glass_prefs")

class SkyGlassDataStore(private val context: Context) {
    companion object {
        val KEY_GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val KEY_GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val KEY_IS_HINDI = booleanPreferencesKey("is_hindi")
        val KEY_USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val KEY_USE_MPH = booleanPreferencesKey("use_mph")
        val KEY_OLED_BLACK = booleanPreferencesKey("oled_black")
        val KEY_USE_24H_TIME = booleanPreferencesKey("use_24h_time")
        val KEY_REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val KEY_UV_ALERT_LIMIT = intPreferencesKey("uv_alert_limit")
        val KEY_AQI_ALERT_LIMIT = intPreferencesKey("aqi_alert_limit")
        val KEY_OFFLINE_CACHE = stringPreferencesKey("offline_json_cache")
        val KEY_LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val KEY_STREAK_DAYS = intPreferencesKey("sky_explorer_streak")
    }

    val glassOpacity: Flow<Float> = context.skyGlassDataStore.data.map { it[KEY_GLASS_OPACITY] ?: 0.20f }
    val glowIntensity: Flow<Float> = context.skyGlassDataStore.data.map { it[KEY_GLOW_INTENSITY] ?: 0.65f }
    val useFahrenheit: Flow<Boolean> = context.skyGlassDataStore.data.map { it[KEY_USE_FAHRENHEIT] ?: false }
    val useMph: Flow<Boolean> = context.skyGlassDataStore.data.map { it[KEY_USE_MPH] ?: false }
    val use24hTime: Flow<Boolean> = context.skyGlassDataStore.data.map { it[KEY_USE_24H_TIME] ?: false }
    val reduceAnimations: Flow<Boolean> = context.skyGlassDataStore.data.map { it[KEY_REDUCE_ANIMATIONS] ?: false }
    val uvAlertLimit: Flow<Int> = context.skyGlassDataStore.data.map { it[KEY_UV_ALERT_LIMIT] ?: 8 }
    val aqiAlertLimit: Flow<Int> = context.skyGlassDataStore.data.map { it[KEY_AQI_ALERT_LIMIT] ?: 150 }
    val offlineCache: Flow<String?> = context.skyGlassDataStore.data.map { it[KEY_OFFLINE_CACHE] }
    val streakDays: Flow<Int> = context.skyGlassDataStore.data.map { it[KEY_STREAK_DAYS] ?: 1 }

    suspend fun saveGlassSliders(opacity: Float, glow: Float) {
        context.skyGlassDataStore.edit {
            it[KEY_GLASS_OPACITY] = opacity.coerceIn(0.10f, 0.45f)
            it[KEY_GLOW_INTENSITY] = glow.coerceIn(0f, 1f)
        }
    }

    suspend fun setUseFahrenheit(enabled: Boolean) {
        context.skyGlassDataStore.edit { it[KEY_USE_FAHRENHEIT] = enabled }
    }

    suspend fun setUseMph(enabled: Boolean) {
        context.skyGlassDataStore.edit { it[KEY_USE_MPH] = enabled }
    }

    suspend fun setUse24hTime(enabled: Boolean) {
        context.skyGlassDataStore.edit { it[KEY_USE_24H_TIME] = enabled }
    }

    suspend fun setReduceAnimations(enabled: Boolean) {
        context.skyGlassDataStore.edit { it[KEY_REDUCE_ANIMATIONS] = enabled }
    }

    suspend fun setUvAlertLimit(limit: Int) {
        context.skyGlassDataStore.edit { it[KEY_UV_ALERT_LIMIT] = limit.coerceIn(1, 15) }
    }

    suspend fun setAqiAlertLimit(limit: Int) {
        context.skyGlassDataStore.edit { it[KEY_AQI_ALERT_LIMIT] = limit.coerceIn(25, 500) }
    }

    suspend fun saveOfflineCache(json: String) {
        context.skyGlassDataStore.edit {
            it[KEY_OFFLINE_CACHE] = json
            it[KEY_LAST_SYNC_MS] = System.currentTimeMillis()
        }
    }

    suspend fun incrementStreak() {
        context.skyGlassDataStore.edit {
            it[KEY_STREAK_DAYS] = (it[KEY_STREAK_DAYS] ?: 0) + 1
        }
    }
}
