package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ClockPreferencesRepository
import com.example.data.ScreenOrientationMode
import com.example.data.WeatherUiState
import com.example.ui.ClockViewModel
import com.example.ui.ScreensaverScreen
import com.example.ui.theme.KattaSoatTheme
import com.example.widget.ClockWeatherWidgetProvider

class MainActivity : ComponentActivity() {

    private lateinit var preferencesRepository: ClockPreferencesRepository
    private var isInPipMode by mutableStateOf(false)
    private var pipOnLeaveEnabled by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferencesRepository = ClockPreferencesRepository(applicationContext)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            val clockViewModel: ClockViewModel = viewModel(
                factory = ClockViewModel.factory(preferencesRepository)
            )
            val settings by clockViewModel.settings.collectAsStateWithLifecycle()
            val controlsVisible by clockViewModel.controlsVisible.collectAsStateWithLifecycle()
            val weatherState by clockViewModel.weatherState.collectAsStateWithLifecycle()

            LaunchedEffect(settings.pipOnLeave) {
                pipOnLeaveEnabled = settings.pipOnLeave
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsPip()) {
                    setPictureInPictureParams(
                        PictureInPictureParams.Builder()
                            .setAspectRatio(Rational(16, 9))
                            .setAutoEnterEnabled(settings.pipOnLeave)
                            .build()
                    )
                }
            }

            LaunchedEffect(weatherState) {
                if (weatherState is WeatherUiState.Success) {
                    ClockWeatherWidgetProvider.requestUpdate(applicationContext)
                }
            }

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(settings.orientationMode, isInPipMode) {
                if (!isInPipMode) {
                    requestedOrientation = when (settings.orientationMode) {
                        ScreenOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                }
            }

            LaunchedEffect(controlsVisible, isInPipMode) {
                if (controlsVisible && !isInPipMode) {
                    insetsController.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    insetsController.hide(WindowInsetsCompat.Type.systemBars())
                }
            }

            KattaSoatTheme {
                ScreensaverScreen(
                    viewModel = clockViewModel,
                    isInPipMode = isInPipMode,
                    onEnterPipMode = { enterFloatingPipMode() },
                    onOpenSystemScreensaver = { openSystemDreamSettings() }
                )
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (pipOnLeaveEnabled && !isInPipMode && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            enterFloatingPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    private fun supportsPip(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    private fun enterFloatingPipMode(): Boolean {
        if (!supportsPip()) return false
        return runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }.getOrDefault(false)
    }

    private fun openSystemDreamSettings(): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_DREAM_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
