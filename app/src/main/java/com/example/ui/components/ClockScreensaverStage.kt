package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.WeatherUiState
import com.example.ui.ClockTimeSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val PIXEL_SHIFT_PATTERN = listOf(
    0 to 0,
    6 to -4,
    10 to 4,
    4 to 8,
    -6 to 6,
    -10 to -2,
    -4 to -8
)

@Composable
fun ClockScreensaverStage(
    snapshot: ClockTimeSnapshot,
    settings: ClockSettings,
    weatherState: WeatherUiState,
    isInPipMode: Boolean = false,
    onWeatherClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = settings.themePreset.toPalette()

    if (isInPipMode) {
        PiPClockWeatherCard(
            snapshot = snapshot,
            settings = settings,
            weatherState = weatherState,
            palette = palette,
            modifier = modifier
        )
        return
    }

    var shiftIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings.pixelShiftEnabled) {
        if (!settings.pixelShiftEnabled) {
            shiftIndex = 0
        } else {
            while (isActive) {
                delay(45_000L)
                shiftIndex = (shiftIndex + 1) % PIXEL_SHIFT_PATTERN.size
            }
        }
    }

    val targetOffset = if (settings.pixelShiftEnabled) PIXEL_SHIFT_PATTERN[shiftIndex] else (0 to 0)
    val offsetX by animateDpAsState(
        targetValue = targetOffset.first.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "pixel_shift_x"
    )
    val offsetY by animateDpAsState(
        targetValue = targetOffset.second.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "pixel_shift_y"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.secondaryBackground, palette.background)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (palette.useAuroraImage) {
            Image(
                painter = painterResource(id = R.drawable.img_ambient_bg_1797093323918),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.72f
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .offset(x = offsetX, y = offsetY)
        ) {
            val isWide = maxWidth > maxHeight

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = settings.style,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(200))
                        },
                        label = "clock_style_switch"
                    ) { style ->
                        when (style) {
                            ClockStyle.FLIP -> FlipClockDisplay(snapshot = snapshot, settings = settings, palette = palette)
                            ClockStyle.MINIMAL -> MinimalDigitalDisplay(snapshot = snapshot, settings = settings, palette = palette)
                            ClockStyle.NEON -> NeonGlowDisplay(snapshot = snapshot, settings = settings, palette = palette)
                            ClockStyle.ANALOG -> AnalogDigitalDisplay(snapshot = snapshot, settings = settings, palette = palette)
                        }
                    }
                }

                if (settings.showWeather) {
                    val stripModifier = Modifier
                        .padding(bottom = if (isWide) 18.dp else 22.dp, start = 16.dp, end = 16.dp)
                        .let { base ->
                            if (onWeatherClick != null) {
                                base.clickable { onWeatherClick() }
                            } else {
                                base
                            }
                        }
                    WeatherBadgeStrip(
                        weatherState = weatherState,
                        palette = palette,
                        isWide = isWide,
                        modifier = stripModifier
                    )
                }
            }
        }

        // Software brightness dimmer overlay
        val dimAlpha = ((1f - settings.brightnessLevel) * 0.78f).coerceIn(0f, 0.78f)
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }
    }
}
