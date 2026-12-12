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
    val keepScreenOn: Boolean = true,
    val pixelShiftEnabled: Boolean = true,
    val orientationMode: ScreenOrientationMode = ScreenOrientationMode.AUTO,
    val brightnessLevel: Float = 1.0f
)
