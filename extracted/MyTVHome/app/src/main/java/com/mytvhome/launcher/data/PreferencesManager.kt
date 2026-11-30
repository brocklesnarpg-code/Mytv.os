package com.mytvhome.launcher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mytvhome_settings")

/**
 * Wraps every persisted setting from spec section 7 (Home Settings) behind a
 * single DataStore instance so SettingsActivity and MainActivity read/write
 * the same source of truth.
 */
class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_NIGHT = booleanPreferencesKey("theme_night") // true = Night, false = Classic
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
    }

    val isNightTheme: Flow<Boolean> = context.dataStore.data.map { it[Keys.THEME_NIGHT] ?: true }
    val is24Hour: Flow<Boolean> = context.dataStore.data.map { it[Keys.CLOCK_24H] ?: true }
    val cityName: Flow<String> = context.dataStore.data.map { it[Keys.CITY_NAME] ?: "" }
    val latitude: Flow<Double> = context.dataStore.data.map { it[Keys.LATITUDE] ?: Double.NaN }
    val longitude: Flow<Double> = context.dataStore.data.map { it[Keys.LONGITUDE] ?: Double.NaN }
    val wallpaperUri: Flow<String> = context.dataStore.data.map { it[Keys.WALLPAPER_URI] ?: "" }
    val activeProfileId: Flow<String> = context.dataStore.data.map { it[Keys.ACTIVE_PROFILE_ID] ?: "default" }

    suspend fun setNightTheme(value: Boolean) {
        context.dataStore.edit { it[Keys.THEME_NIGHT] = value }
    }

    suspend fun set24Hour(value: Boolean) {
        context.dataStore.edit { it[Keys.CLOCK_24H] = value }
    }

    suspend fun setCity(name: String, lat: Double, lon: Double) {
        context.dataStore.edit {
            it[Keys.CITY_NAME] = name
            it[Keys.LATITUDE] = lat
            it[Keys.LONGITUDE] = lon
        }
    }

    suspend fun setWallpaperUri(uri: String) {
        context.dataStore.edit { it[Keys.WALLPAPER_URI] = uri }
    }

    suspend fun setActiveProfileId(id: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
