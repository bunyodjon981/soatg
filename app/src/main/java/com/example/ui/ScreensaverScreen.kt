package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ScreenOrientationMode
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.ClockScreensaverStage
import com.example.ui.components.ScreensaverControlsDock
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScreensaverScreen(
    viewModel: ClockViewModel,
    isInPipMode: Boolean,
    onEnterPipMode: () -> Boolean,
    onOpenSystemScreensaver: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snapshot by viewModel.timeSnapshot.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val controlsVisible by viewModel.controlsVisible.collectAsStateWithLifecycle()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showCityDialog by viewModel.showCityDialog.collectAsStateWithLifecycle()
    val cityResults by viewModel.cityResults.collectAsStateWithLifecycle()
    val isSearchingCity by viewModel.isSearchingCity.collectAsStateWithLifecycle()
    val showTapHint by viewModel.showTapHint.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val unavailableMessage = stringResource(R.string.screensaver_unavailable)
    val pipUnavailableMessage = stringResource(R.string.pip_unavailable)

    // Auto-hide floating control dock after inactivity when sheets/dialogs are closed
    LaunchedEffect(controlsVisible, showSettingsSheet, showCityDialog, settings) {
        if (controlsVisible && !showSettingsSheet && !showCityDialog) {
            delay(5_500L)
            viewModel.hideControls()
        }
    }

    BackHandler(enabled = !isInPipMode && (showCityDialog || showSettingsSheet || controlsVisible)) {
        when {
            showCityDialog -> viewModel.closeCityDialog()
            showSettingsSheet -> viewModel.closeSettingsSheet()
            else -> viewModel.hideControls()
        }
    }

    val tapInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                enabled = !isInPipMode,
                interactionSource = tapInteraction,
                indication = null,
                onClick = { viewModel.toggleControls() }
            )
            .testTag("screensaver_stage")
    ) {
        ClockScreensaverStage(
            snapshot = snapshot,
            settings = settings,
            weatherState = weatherState,
            isInPipMode = isInPipMode,
            onWeatherClick = if (isInPipMode) null else viewModel::openCityDialog,
            modifier = Modifier.fillMaxSize()
        )

        if (!isInPipMode) {
            // Subtle initial tap hint pill
            AnimatedVisibility(
                visible = showTapHint && !controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 28.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianSurface.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(50))
                ) {
                    Text(
                        text = stringResource(R.string.tap_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }

            ScreensaverControlsDock(
                visible = controlsVisible,
                settings = settings,
                onSelectStyle = viewModel::selectStyle,
                onSelectTheme = viewModel::selectTheme,
                onOpenCityPicker = viewModel::openCityDialog,
                onEnterPipMode = {
                    viewModel.hideControls()
                    if (!onEnterPipMode()) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(pipUnavailableMessage)
                        }
                    }
                },
                onToggleLandscape = {
                    val nextMode = if (settings.orientationMode == ScreenOrientationMode.LANDSCAPE) {
                        ScreenOrientationMode.AUTO
                    } else {
                        ScreenOrientationMode.LANDSCAPE
                    }
                    viewModel.setOrientationMode(nextMode)
                },
                onOpenSettings = viewModel::openSettingsSheet,
                onHideControls = viewModel::hideControls,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp, start = 16.dp, end = 16.dp)
            )

            if (showSettingsSheet) {
                SettingsBottomSheet(
                    settings = settings,
                    onDismiss = viewModel::closeSettingsSheet,
                    onSet24Hour = viewModel::setIs24Hour,
                    onSetShowSeconds = viewModel::setShowSeconds,
                    onSetShowDate = viewModel::setShowDate,
                    onSetShowWeather = viewModel::setShowWeather,
                    onSetPipOnLeave = viewModel::setPipOnLeave,
                    onSetKeepScreenOn = viewModel::setKeepScreenOn,
                    onSetPixelShift = viewModel::setPixelShiftEnabled,
                    onSetOrientation = viewModel::setOrientationMode,
                    onSetBrightness = viewModel::setBrightnessLevel,
                    onOpenCityPicker = {
                        viewModel.closeSettingsSheet()
                        viewModel.openCityDialog()
                    },
                    onRefreshWeather = viewModel::refreshWeather,
                    onEnterPipMode = {
                        viewModel.closeSettingsSheet()
                        viewModel.hideControls()
                        if (!onEnterPipMode()) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(pipUnavailableMessage)
                            }
                        }
                    },
                    onOpenSystemScreensaver = {
                        val launched = onOpenSystemScreensaver()
                        if (!launched) {
                            viewModel.closeSettingsSheet()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(unavailableMessage)
                            }
                        }
                    }
                )
            }

            if (showCityDialog) {
                CityPickerDialog(
                    currentCity = settings.cityName,
                    cities = cityResults,
                    isSearching = isSearchingCity,
                    onSearch = viewModel::searchCities,
                    onSelectCity = viewModel::selectCity,
                    onDismiss = viewModel::closeCityDialog
                )
            }
        }
    }
}
