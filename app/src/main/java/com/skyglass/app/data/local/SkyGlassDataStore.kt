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
        val KEY_OFFLINE_CACHE = stringPreferencesKey("offline_json_cache")
        val KEY_LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val KEY_STREAK_DAYS = intPreferencesKey("sky_explorer_streak")
    }

    val glassOpacity: Flow<Float> = context.skyGlassDataStore.data.map { it[KEY_GLASS_OPACITY] ?: 0.20f }
    val glowIntensity: Flow<Float> = context.skyGlassDataStore.data.map { it[KEY_GLOW_INTENSITY] ?: 0.65f }
    val offlineCache: Flow<String?> = context.skyGlassDataStore.data.map { it[KEY_OFFLINE_CACHE] }
    val streakDays: Flow<Int> = context.skyGlassDataStore.data.map { it[KEY_STREAK_DAYS] ?: 1 }

    suspend fun saveGlassSliders(opacity: Float, glow: Float) {
        context.skyGlassDataStore.edit {
            it[KEY_GLASS_OPACITY] = opacity.coerceIn(0.10f, 0.45f)
            it[KEY_GLOW_INTENSITY] = glow.coerceIn(0f, 1f)
        }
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
