package com.skyglass.app.data.local

import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object SettingsBackupHelper {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun shareSettingsBackup(context: Context, store: SkyGlassPreferencesStore) {
        val backupJson = store.exportBackupJson()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "Sky Glass Settings Backup")
            putExtra(Intent.EXTRA_TEXT, backupJson)
        }
        context.startActivity(Intent.createChooser(intent, "Export Sky Glass Backup JSON"))
    }

    suspend fun importSettingsBackup(
        store: SkyGlassPreferencesStore,
        rawJson: String
    ): Boolean {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val prefsStr = root["preferences"]?.jsonPrimitive?.content ?: return false
            val citiesStr = root["savedCities"]?.jsonPrimitive?.content ?: "[]"

            // Validate JSON before saving
            json.decodeFromString<com.skyglass.app.domain.model.UserPreferences>(prefsStr)
            json.decodeFromString<List<com.skyglass.app.domain.model.SavedCity>>(citiesStr)

            // Re-apply via store
            val parsedPrefs = json.decodeFromString<com.skyglass.app.domain.model.UserPreferences>(prefsStr)
            val parsedCities = json.decodeFromString<List<com.skyglass.app.domain.model.SavedCity>>(citiesStr)
            store.updatePreferences { parsedPrefs }
            parsedCities.forEach { store.addSavedCity(it) }
            true
        }.getOrDefault(false)
    }
}
