package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ClockPreferencesRepository
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.ClockThemePreset
import com.example.data.ScreenOrientationMode
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ClockTimeSnapshot(
    val hour24: Int,
    val hourDisplay: String,
    val minuteDisplay: String,
    val secondDisplay: String,
    val secondInt: Int,
    val millisInSecond: Int,
    val amPmLabel: String,
    val dateDisplay: String,
    val isColonVisible: Boolean
)

class ClockViewModel(
    private val repository: ClockPreferencesRepository
) : ViewModel() {

    val settings: StateFlow<ClockSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClockSettings()
    )

    private val _timeSnapshot = MutableStateFlow(buildSnapshot(is24Hour = true))
    val timeSnapshot: StateFlow<ClockTimeSnapshot> = _timeSnapshot.asStateFlow()

    private val _controlsVisible = MutableStateFlow(false)
    val controlsVisible: StateFlow<Boolean> = _controlsVisible.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _showTapHint = MutableStateFlow(true)
    val showTapHint: StateFlow<Boolean> = _showTapHint.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                val is24Hour = settings.value.is24Hour
                _timeSnapshot.value = buildSnapshot(is24Hour)
                delay(150L)
            }
        }
        viewModelScope.launch {
            delay(4_500L)
            _showTapHint.value = false
        }
    }

    fun toggleControls() {
        _showTapHint.value = false
        _controlsVisible.value = !_controlsVisible.value
    }

    fun hideControls() {
        _controlsVisible.value = false
    }

    fun openSettingsSheet() {
        _showSettingsSheet.value = true
        _controlsVisible.value = true
    }

    fun closeSettingsSheet() {
        _showSettingsSheet.value = false
    }

    fun selectStyle(style: ClockStyle) {
        viewModelScope.launch { repository.setStyle(style) }
    }

    fun selectTheme(preset: ClockThemePreset) {
        viewModelScope.launch { repository.setThemePreset(preset) }
    }

    fun setIs24Hour(is24Hour: Boolean) {
        viewModelScope.launch {
            repository.setIs24Hour(is24Hour)
            _timeSnapshot.value = buildSnapshot(is24Hour)
        }
    }

    fun setShowSeconds(show: Boolean) {
        viewModelScope.launch { repository.setShowSeconds(show) }
    }

    fun setShowDate(show: Boolean) {
        viewModelScope.launch { repository.setShowDate(show) }
    }

    fun setKeepScreenOn(keepOn: Boolean) {
        viewModelScope.launch { repository.setKeepScreenOn(keepOn) }
    }

    fun setPixelShiftEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setPixelShiftEnabled(enabled) }
    }

    fun setOrientationMode(mode: ScreenOrientationMode) {
        viewModelScope.launch { repository.setOrientationMode(mode) }
    }

    fun setBrightnessLevel(level: Float) {
        viewModelScope.launch { repository.setBrightnessLevel(level) }
    }

    companion object {
        private val UZ_WEEKDAYS = arrayOf(
            "Якшанба",
            "Душанба",
            "Сешанба",
            "Чоршанба",
            "Пайшанба",
            "Жума",
            "Шанба"
        )

        private val UZ_MONTHS = arrayOf(
            "Январь",
            "Февраль",
            "Март",
            "Апрель",
            "Май",
            "Июнь",
            "Июль",
            "Август",
            "Сентябрь",
            "Октябрь",
            "Ноябрь",
            "Декабрь"
        )

        fun buildSnapshot(is24Hour: Boolean, calendar: Calendar = Calendar.getInstance()): ClockTimeSnapshot {
            val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)
            val second = calendar.get(Calendar.SECOND)
            val millis = calendar.get(Calendar.MILLISECOND)

            val displayHourInt = if (is24Hour) {
                hour24
            } else {
                val h12 = calendar.get(Calendar.HOUR)
                if (h12 == 0) 12 else h12
            }

            val amPm = if (calendar.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

            val dayOfWeekIdx = (calendar.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
            val monthIdx = calendar.get(Calendar.MONTH).coerceIn(0, 11)
            val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
            val year = calendar.get(Calendar.YEAR)

            val dateText = "${UZ_WEEKDAYS[dayOfWeekIdx]}, $dayOfMonth ${UZ_MONTHS[monthIdx]} $year"

            return ClockTimeSnapshot(
                hour24 = hour24,
                hourDisplay = String.format(Locale.US, "%02d", displayHourInt),
                minuteDisplay = String.format(Locale.US, "%02d", minute),
                secondDisplay = String.format(Locale.US, "%02d", second),
                secondInt = second,
                millisInSecond = millis,
                amPmLabel = amPm,
                dateDisplay = dateText,
                isColonVisible = millis < 600
            )
        }

        fun factory(repository: ClockPreferencesRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ClockViewModel(repository) as T
                }
            }
    }
}
