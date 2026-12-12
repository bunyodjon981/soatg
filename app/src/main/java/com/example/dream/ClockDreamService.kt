package com.example.dream

import android.service.dreams.DreamService
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.ClockPreferencesRepository
import com.example.data.ClockSettings
import com.example.data.WeatherCodeMapper
import com.example.data.WeatherRepository
import com.example.data.WeatherSnapshot
import com.example.data.WeatherUiState
import com.example.ui.ClockViewModel
import com.example.ui.components.ClockScreensaverStage
import com.example.ui.theme.KattaSoatTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

class ClockDreamService : DreamService() {

    private var lifecycleOwner: DreamLifecycleOwner? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = true

        val owner = DreamLifecycleOwner()
        owner.performRestore()
        owner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleOwner = owner

        val repository = ClockPreferencesRepository(applicationContext)
        val weatherRepository = WeatherRepository()

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val settings by repository.settingsFlow.collectAsStateWithLifecycle(
                    initialValue = ClockSettings()
                )
                var snapshot by remember(settings.is24Hour) {
                    mutableStateOf(ClockViewModel.buildSnapshot(settings.is24Hour))
                }
                var weatherState by remember {
                    mutableStateOf<WeatherUiState>(WeatherUiState.Loading)
                }

                LaunchedEffect(settings.is24Hour) {
                    while (isActive) {
                        snapshot = ClockViewModel.buildSnapshot(settings.is24Hour)
                        delay(200L)
                    }
                }

                LaunchedEffect(settings.cityName, settings.latitude, settings.longitude) {
                    val cached = settings.cachedTempC?.let { temp ->
                        val code = settings.cachedWeatherCode ?: 0
                        val (label, cat) = WeatherCodeMapper.describe(code)
                        WeatherSnapshot(
                            cityName = settings.cityName,
                            temperatureC = temp,
                            apparentTempC = temp,
                            humidityPercent = 0,
                            windSpeedKmh = 0,
                            weatherCode = code,
                            isDay = settings.cachedIsDay,
                            conditionLabel = label,
                            category = cat,
                            updatedAtMillis = 0L
                        )
                    }
                    if (cached != null) {
                        weatherState = WeatherUiState.Success(cached)
                    }
                    while (isActive) {
                        weatherRepository.fetchCurrentWeather(
                            cityName = settings.cityName,
                            latitude = settings.latitude,
                            longitude = settings.longitude
                        ).onSuccess { weather ->
                            weatherState = WeatherUiState.Success(weather)
                        }.onFailure {
                            if (cached != null) {
                                weatherState = WeatherUiState.Error(cached)
                            }
                        }
                        delay(15 * 60_000L)
                    }
                }

                KattaSoatTheme {
                    ClockScreensaverStage(
                        snapshot = snapshot,
                        settings = settings,
                        weatherState = weatherState
                    )
                }
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        lifecycleOwner = null
        super.onDetachedFromWindow()
    }

    private class DreamLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun performRestore() {
            savedStateRegistryController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }
    }
}
