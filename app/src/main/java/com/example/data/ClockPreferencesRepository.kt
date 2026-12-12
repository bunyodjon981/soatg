package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.clockDataStore: DataStore<Preferences> by preferencesDataStore(name = "clock_settings")

class ClockPreferencesRepository(private val context: Context) {

    private object Keys {
        val STYLE = stringPreferencesKey("clock_style")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val IS_24_HOUR = booleanPreferencesKey("is_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather")
        val PIP_ON_LEAVE = booleanPreferencesKey("pip_on_leave")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val PIXEL_SHIFT = booleanPreferencesKey("pixel_shift")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val BRIGHTNESS_LEVEL = floatPreferencesKey("brightness_level")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LATITUDE = doublePreferencesKey("city_lat")
        val LONGITUDE = doublePreferencesKey("city_lon")
        val CACHED_TEMP = intPreferencesKey("cached_temp")
        val CACHED_WEATHER_CODE = intPreferencesKey("cached_weather_code")
        val CACHED_IS_DAY = booleanPreferencesKey("cached_is_day")
    }

    val settingsFlow: Flow<ClockSettings> = context.clockDataStore.data.map { prefs ->
        val style = prefs[Keys.STYLE]?.let { runCatching { ClockStyle.valueOf(it) }.getOrNull() }
            ?: ClockStyle.FLIP
        val theme = prefs[Keys.THEME_PRESET]?.let { runCatching { ClockThemePreset.valueOf(it) }.getOrNull() }
            ?: ClockThemePreset.OBSIDIAN
        val orientation = prefs[Keys.ORIENTATION_MODE]?.let {
            runCatching { ScreenOrientationMode.valueOf(it) }.getOrNull()
        } ?: ScreenOrientationMode.AUTO

        ClockSettings(
            style = style,
            themePreset = theme,
            is24Hour = prefs[Keys.IS_24_HOUR] ?: true,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
            showDate = prefs[Keys.SHOW_DATE] ?: true,
            showWeather = prefs[Keys.SHOW_WEATHER] ?: true,
            pipOnLeave = prefs[Keys.PIP_ON_LEAVE] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            pixelShiftEnabled = prefs[Keys.PIXEL_SHIFT] ?: true,
            orientationMode = orientation,
            brightnessLevel = (prefs[Keys.BRIGHTNESS_LEVEL] ?: 1.0f).coerceIn(0.25f, 1.0f),
            cityName = prefs[Keys.CITY_NAME] ?: "Тошкент",
            latitude = prefs[Keys.LATITUDE] ?: 41.2995,
            longitude = prefs[Keys.LONGITUDE] ?: 69.2401,
            cachedTempC = prefs[Keys.CACHED_TEMP],
            cachedWeatherCode = prefs[Keys.CACHED_WEATHER_CODE],
            cachedIsDay = prefs[Keys.CACHED_IS_DAY] ?: true
        )
    }

    suspend fun setStyle(style: ClockStyle) {
        context.clockDataStore.edit { it[Keys.STYLE] = style.name }
    }

    suspend fun setThemePreset(preset: ClockThemePreset) {
        context.clockDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setIs24Hour(is24Hour: Boolean) {
        context.clockDataStore.edit { it[Keys.IS_24_HOUR] = is24Hour }
    }

    suspend fun setShowSeconds(show: Boolean) {
        context.clockDataStore.edit { it[Keys.SHOW_SECONDS] = show }
    }

    suspend fun setShowDate(show: Boolean) {
        context.clockDataStore.edit { it[Keys.SHOW_DATE] = show }
    }

    suspend fun setShowWeather(show: Boolean) {
        context.clockDataStore.edit { it[Keys.SHOW_WEATHER] = show }
    }

    suspend fun setPipOnLeave(enabled: Boolean) {
        context.clockDataStore.edit { it[Keys.PIP_ON_LEAVE] = enabled }
    }

    suspend fun setKeepScreenOn(keepOn: Boolean) {
        context.clockDataStore.edit { it[Keys.KEEP_SCREEN_ON] = keepOn }
    }

    suspend fun setPixelShiftEnabled(enabled: Boolean) {
        context.clockDataStore.edit { it[Keys.PIXEL_SHIFT] = enabled }
    }

    suspend fun setOrientationMode(mode: ScreenOrientationMode) {
        context.clockDataStore.edit { it[Keys.ORIENTATION_MODE] = mode.name }
    }

    suspend fun setBrightnessLevel(level: Float) {
        context.clockDataStore.edit { it[Keys.BRIGHTNESS_LEVEL] = level.coerceIn(0.25f, 1.0f) }
    }

    suspend fun setCity(name: String, latitude: Double, longitude: Double) {
        context.clockDataStore.edit {
            it[Keys.CITY_NAME] = name
            it[Keys.LATITUDE] = latitude
            it[Keys.LONGITUDE] = longitude
        }
    }

    suspend fun saveCachedWeather(tempC: Int, weatherCode: Int, isDay: Boolean) {
        context.clockDataStore.edit {
            it[Keys.CACHED_TEMP] = tempC
            it[Keys.CACHED_WEATHER_CODE] = weatherCode
            it[Keys.CACHED_IS_DAY] = isDay
        }
    }
}
