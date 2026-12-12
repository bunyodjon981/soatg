package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CityLocation
import com.example.data.ClockPreferencesRepository
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.ClockThemePreset
import com.example.data.PRESET_UZ_CITIES
import com.example.data.ScreenOrientationMode
import com.example.data.WeatherCodeMapper
import com.example.data.WeatherRepository
import com.example.data.WeatherSnapshot
import com.example.data.WeatherUiState
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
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
    private val repository: ClockPreferencesRepository,
    private val weatherRepository: WeatherRepository = WeatherRepository()
) : ViewModel() {

    val settings: StateFlow<ClockSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ClockSettings()
    )

    private val _timeSnapshot = MutableStateFlow(buildSnapshot(is24Hour = true))
    val timeSnapshot: StateFlow<ClockTimeSnapshot> = _timeSnapshot.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _controlsVisible = MutableStateFlow(false)
    val controlsVisible: StateFlow<Boolean> = _controlsVisible.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _showCityDialog = MutableStateFlow(false)
    val showCityDialog: StateFlow<Boolean> = _showCityDialog.asStateFlow()

    private val _cityResults = MutableStateFlow<List<CityLocation>>(PRESET_UZ_CITIES)
    val cityResults: StateFlow<List<CityLocation>> = _cityResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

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
        viewModelScope.launch {
            settings
                .distinctUntilChangedBy { Triple(it.cityName, it.latitude, it.longitude) }
                .collect { s ->
                    fetchWeatherFor(s)
                }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(15 * 60_000L)
                fetchWeatherFor(settings.value)
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            fetchWeatherFor(settings.value)
        }
    }

    private suspend fun fetchWeatherFor(currentSettings: ClockSettings) {
        val existingSuccess = (_weatherState.value as? WeatherUiState.Success)?.weather
        val cachedSnapshot = existingSuccess ?: currentSettings.cachedTempC?.let { temp ->
            val code = currentSettings.cachedWeatherCode ?: 0
            val (label, cat) = WeatherCodeMapper.describe(code)
            WeatherSnapshot(
                cityName = currentSettings.cityName,
                temperatureC = temp,
                apparentTempC = temp,
                humidityPercent = 0,
                windSpeedKmh = 0,
                weatherCode = code,
                isDay = currentSettings.cachedIsDay,
                conditionLabel = label,
                category = cat,
                updatedAtMillis = 0L
            )
        }

        if (cachedSnapshot == null) {
            _weatherState.value = WeatherUiState.Loading
        }

        val result = weatherRepository.fetchCurrentWeather(
            cityName = currentSettings.cityName,
            latitude = currentSettings.latitude,
            longitude = currentSettings.longitude
        )

        result.onSuccess { weather ->
            _weatherState.value = WeatherUiState.Success(weather)
            repository.saveCachedWeather(
                tempC = weather.temperatureC,
                weatherCode = weather.weatherCode,
                isDay = weather.isDay
            )
        }.onFailure {
            _weatherState.value = WeatherUiState.Error(cached = cachedSnapshot)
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

    fun openCityDialog() {
        _cityResults.value = PRESET_UZ_CITIES
        _showCityDialog.value = true
    }

    fun closeCityDialog() {
        _showCityDialog.value = false
    }

    fun searchCities(query: String) {
        if (query.isBlank()) {
            _cityResults.value = PRESET_UZ_CITIES
            return
        }
        viewModelScope.launch {
            _isSearchingCity.value = true
            weatherRepository.searchCities(query)
                .onSuccess { results ->
                    _cityResults.value = results.ifEmpty {
                        PRESET_UZ_CITIES.filter {
                            it.name.contains(query.trim(), ignoreCase = true)
                        }
                    }
                }
                .onFailure {
                    _cityResults.value = PRESET_UZ_CITIES.filter {
                        it.name.contains(query.trim(), ignoreCase = true)
                    }
                }
            _isSearchingCity.value = false
        }
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            repository.setCity(city.name, city.latitude, city.longitude)
            _showCityDialog.value = false
        }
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

    fun setShowWeather(show: Boolean) {
        viewModelScope.launch { repository.setShowWeather(show) }
    }

    fun setPipOnLeave(enabled: Boolean) {
        viewModelScope.launch { repository.setPipOnLeave(enabled) }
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

        fun factory(
            repository: ClockPreferencesRepository,
            weatherRepository: WeatherRepository = WeatherRepository()
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ClockViewModel(repository, weatherRepository) as T
                }
            }
    }
}
