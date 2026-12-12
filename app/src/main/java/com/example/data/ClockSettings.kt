package com.example.data

enum class ClockStyle {
    FLIP,
    MINIMAL,
    NEON,
    ANALOG
}

enum class ClockThemePreset {
    OBSIDIAN,
    CYAN,
    AMBER,
    EMERALD,
    AURORA
}

enum class ScreenOrientationMode {
    AUTO,
    LANDSCAPE,
    PORTRAIT
}

data class ClockSettings(
    val style: ClockStyle = ClockStyle.FLIP,
    val themePreset: ClockThemePreset = ClockThemePreset.OBSIDIAN,
    val is24Hour: Boolean = true,
    val showSeconds: Boolean = true,
    val showDate: Boolean = true,
    val showWeather: Boolean = true,
    val pipOnLeave: Boolean = true,
    val keepScreenOn: Boolean = true,
    val pixelShiftEnabled: Boolean = true,
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.AUTO,
    val brightnessLevel: Float = 1.0f,
    val cityName: String = "Тошкент",
    val latitude: Double = 41.2995,
    val longitude: Double = 69.2401,
    val cachedTempC: Int? = null,
    val cachedWeatherCode: Int? = null,
    val cachedIsDay: Boolean = true
)
