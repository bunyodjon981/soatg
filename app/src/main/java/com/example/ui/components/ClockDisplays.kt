package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClockSettings
import com.example.ui.ClockTimeSnapshot
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MontserratFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FlipClockDisplay(
    snapshot: ClockTimeSnapshot,
    settings: ClockSettings,
    palette: ClockVisualPalette,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isWide = boxMaxWidth > boxMaxHeight
        val density = LocalDensity.current

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            if (isWide) {
                val cardGap = (boxMaxWidth * 0.025f).coerceIn(12.dp, 28.dp)
                val maxAvailableHeight = (boxMaxHeight * if (settings.showDate) 0.68f else 0.80f)
                val maxAvailableWidth = boxMaxWidth - 48.dp
                val cardWidth = if (settings.showSeconds) {
                    minOf((maxAvailableWidth - cardGap * 2) / 2.65f, maxAvailableHeight * 0.92f)
                } else {
                    minOf((maxAvailableWidth - cardGap) / 2.08f, maxAvailableHeight * 0.92f)
                }
                val cardHeight = (cardWidth * 1.04f).coerceAtMost(maxAvailableHeight)
                val secSize = cardHeight * 0.56f

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(cardGap)
                ) {
                    FlipCard(
                        value = snapshot.hourDisplay,
                        badge = if (!settings.is24Hour) snapshot.amPmLabel else null,
                        width = cardWidth,
                        height = cardHeight,
                        palette = palette,
                        density = density
                    )
                    FlipCard(
                        value = snapshot.minuteDisplay,
                        badge = null,
                        width = cardWidth,
                        height = cardHeight,
                        palette = palette,
                        density = density
                    )
                    if (settings.showSeconds) {
                        FlipCard(
                            value = snapshot.secondDisplay,
                            badge = null,
                            width = secSize * 0.95f,
                            height = secSize,
                            palette = palette,
                            density = density,
                            isAccent = true,
                            modifier = Modifier.align(Alignment.Bottom)
                        )
                    }
                }
            } else {
                val cardGap = (boxMaxHeight * 0.02f).coerceIn(10.dp, 20.dp)
                val maxCardHeight = (boxMaxHeight * if (settings.showDate) 0.32f else 0.37f)
                val cardWidth = minOf(boxMaxWidth * 0.72f, maxCardHeight * 1.15f)
                val cardHeight = minOf(maxCardHeight, cardWidth * 0.92f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(cardGap)
                ) {
                    FlipCard(
                        value = snapshot.hourDisplay,
                        badge = if (!settings.is24Hour) snapshot.amPmLabel else null,
                        width = cardWidth,
                        height = cardHeight,
                        palette = palette,
                        density = density
                    )
                    FlipCard(
                        value = snapshot.minuteDisplay,
                        badge = null,
                        width = cardWidth,
                        height = cardHeight,
                        palette = palette,
                        density = density
                    )
                    if (settings.showSeconds) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.cardBottomColor)
                                .border(1.dp, palette.cardBorderColor, RoundedCornerShape(14.dp))
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = snapshot.secondDisplay,
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    fontFeatureSettings = "tnum",
                                    color = palette.accentColor
                                )
                            )
                        }
                    }
                }
            }

            if (settings.showDate) {
                Spacer(modifier = Modifier.height(if (isWide) 24.dp else 18.dp))
                DateBanner(
                    dateDisplay = snapshot.dateDisplay,
                    palette = palette,
                    isWide = isWide
                )
            }
        }
    }
}

@Composable
private fun FlipCard(
    value: String,
    badge: String?,
    width: Dp,
    height: Dp,
    palette: ClockVisualPalette,
    density: androidx.compose.ui.unit.Density,
    isAccent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cornerRadius = (height * 0.10f).coerceIn(12.dp, 28.dp)
    val fontSp = with(density) { (height * 0.62f).toSp() }
    val digitColor = if (isAccent) palette.accentColor else palette.digitColor

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.cardTopColor, palette.cardBottomColor)
                )
            )
            .border(1.5.dp, palette.cardBorderColor, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        // Subtle inner top highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .align(Alignment.TopCenter)
                .background(Color.White.copy(alpha = 0.025f))
        )

        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically(animationSpec = tween(220)) { -it / 4 } + fadeIn(tween(180)))
                    .togetherWith(
                        slideOutVertically(animationSpec = tween(220)) { it / 4 } + fadeOut(tween(160))
                    )
            },
            label = "flip_digit"
        ) { digit ->
            Text(
                text = digit,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSp,
                    fontFeatureSettings = "tnum",
                    color = digitColor,
                    textAlign = TextAlign.Center
                )
            )
        }

        // Center split-flap hinge gap
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .align(Alignment.Center)
                .background(palette.background.copy(alpha = 0.88f))
        )

        // Side mechanical hinge pins
        Box(
            modifier = Modifier
                .width(5.dp)
                .height((height * 0.09f).coerceAtLeast(10.dp))
                .align(Alignment.CenterStart)
                .background(palette.cardBorderColor)
        )
        Box(
            modifier = Modifier
                .width(5.dp)
                .height((height * 0.09f).coerceAtLeast(10.dp))
                .align(Alignment.CenterEnd)
                .background(palette.cardBorderColor)
        )

        if (badge != null) {
            Text(
                text = badge,
                style = TextStyle(
                    fontFamily = MontserratFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (height * 0.085f).value.coerceIn(11f, 22f).sp,
                    color = palette.accentColor
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = (width * 0.08f), top = (height * 0.07f))
            )
        }
    }
}

@Composable
fun MinimalDigitalDisplay(
    snapshot: ClockTimeSnapshot,
    settings: ClockSettings,
    palette: ClockVisualPalette,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth > maxHeight
        val density = LocalDensity.current
        val charCount = if (settings.showSeconds && isWide) 8 else 5
        val targetWidth = maxWidth * 0.88f
        val maxFontByWidth = with(density) { (targetWidth / (charCount * 0.64f)).toSp() }
        val maxFontByHeight = with(density) { (maxHeight * 0.44f).toSp() }
        val mainFontSp = minOf(maxFontByWidth.value, maxFontByHeight.value).sp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            if (!settings.is24Hour) {
                Text(
                    text = snapshot.amPmLabel,
                    style = TextStyle(
                        fontFamily = MontserratFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (mainFontSp.value * 0.18f).coerceIn(14f, 28f).sp,
                        letterSpacing = 4.sp,
                        color = palette.accentColor
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (isWide) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = snapshot.hourDisplay,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = mainFontSp,
                            fontFeatureSettings = "tnum",
                            color = palette.digitColor
                        )
                    )
                    Text(
                        text = ":",
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = mainFontSp,
                            color = if (snapshot.isColonVisible) palette.accentColor else palette.accentColor.copy(alpha = 0.25f)
                        )
                    )
                    Text(
                        text = snapshot.minuteDisplay,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = mainFontSp,
                            fontFeatureSettings = "tnum",
                            color = palette.digitColor
                        )
                    )
                    if (settings.showSeconds) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = snapshot.secondDisplay,
                            maxLines = 1,
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = (mainFontSp.value * 0.42f).sp,
                                fontFeatureSettings = "tnum",
                                color = palette.mutedColor
                            ),
                            modifier = Modifier.align(Alignment.Bottom).padding(bottom = 14.dp)
                        )
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${snapshot.hourDisplay}:${snapshot.minuteDisplay}",
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = mainFontSp,
                            fontFeatureSettings = "tnum",
                            color = palette.digitColor
                        )
                    )
                    if (settings.showSeconds) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${snapshot.secondDisplay} сек",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 22.sp,
                                fontFeatureSettings = "tnum",
                                color = palette.accentColor
                            )
                        )
                    }
                }
            }

            if (settings.showDate) {
                Spacer(modifier = Modifier.height(20.dp))
                DateBanner(
                    dateDisplay = snapshot.dateDisplay,
                    palette = palette,
                    isWide = isWide
                )
            }
        }
    }
}

@Composable
fun NeonGlowDisplay(
    snapshot: ClockTimeSnapshot,
    settings: ClockSettings,
    palette: ClockVisualPalette,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val isWide = boxMaxWidth > boxMaxHeight
        val density = LocalDensity.current
        val targetWidth = boxMaxWidth * 0.85f
        val maxFontByWidth = with(density) { (targetWidth / 3.4f).toSp() }
        val maxFontByHeight = with(density) { (boxMaxHeight * 0.44f).toSp() }
        val neonFontSp = minOf(maxFontByWidth.value, maxFontByHeight.value).sp
        val progress = (snapshot.secondInt + snapshot.millisInSecond / 1000f) / 60f

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.glowColor.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.55f
                        )
                    )
                }
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${snapshot.hourDisplay}:${snapshot.minuteDisplay}",
                    maxLines = 1,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = neonFontSp,
                        fontFeatureSettings = "tnum",
                        color = palette.digitColor,
                        shadow = Shadow(
                            color = palette.accentColor.copy(alpha = 0.85f),
                            offset = Offset.Zero,
                            blurRadius = 36f
                        )
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (settings.showSeconds) {
                // Sleek luminous seconds bar
                val barWidth = (boxMaxWidth * if (isWide) 0.45f else 0.72f).coerceAtMost(460.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(barWidth)
                            .height(8.dp)
                    ) {
                        drawRoundRect(
                            color = palette.cardBorderColor.copy(alpha = 0.6f),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            size = size
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(palette.accentColor.copy(alpha = 0.6f), palette.accentColor)
                            ),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            size = Size(width = (size.width * progress).coerceAtLeast(8.dp.toPx()), height = size.height)
                        )
                    }
                    Text(
                        text = snapshot.secondDisplay,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isWide) 24.sp else 18.sp,
                            fontFeatureSettings = "tnum",
                            color = palette.accentColor
                        )
                    )
                }
            }

            if (!settings.is24Hour || settings.showDate) {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!settings.is24Hour) {
                        Text(
                            text = snapshot.amPmLabel,
                            style = TextStyle(
                                fontFamily = MontserratFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.accentColor
                            )
                        )
                    }
                    if (settings.showDate) {
                        DateBanner(
                            dateDisplay = snapshot.dateDisplay,
                            palette = palette,
                            isWide = isWide
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnalogDigitalDisplay(
    snapshot: ClockTimeSnapshot,
    settings: ClockSettings,
    palette: ClockVisualPalette,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth > maxHeight
        val dialSize = if (isWide) {
            minOf(maxHeight * 0.72f, maxWidth * 0.38f)
        } else {
            minOf(maxWidth * 0.68f, maxHeight * 0.42f)
        }

        val hours = (snapshot.hour24 % 12).toFloat()
        val minutes = snapshot.minuteDisplay.toIntOrNull() ?: 0
        val secondsFloat = snapshot.secondInt + snapshot.millisInSecond / 1000f

        val hourAngle = (hours + minutes / 60f) * 30f
        val minuteAngle = (minutes + secondsFloat / 60f) * 6f
        val secondAngle = secondsFloat * 6f

        if (isWide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(36.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp, vertical = 24.dp),
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnalogWatchCanvas(
                        dialSize = dialSize,
                        hourAngle = hourAngle,
                        minuteAngle = minuteAngle,
                        secondAngle = secondAngle,
                        showSeconds = settings.showSeconds,
                        palette = palette
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (!settings.is24Hour) {
                        Text(
                            text = snapshot.amPmLabel,
                            style = TextStyle(
                                fontFamily = MontserratFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 3.sp,
                                color = palette.accentColor
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = "${snapshot.hourDisplay}:${snapshot.minuteDisplay}",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (dialSize.value * 0.28f).coerceIn(48f, 96f).sp,
                            fontFeatureSettings = "tnum",
                            color = palette.digitColor
                        )
                    )
                    if (settings.showSeconds) {
                        Text(
                            text = ":${snapshot.secondDisplay}",
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = (dialSize.value * 0.13f).coerceIn(22f, 40f).sp,
                                fontFeatureSettings = "tnum",
                                color = palette.accentColor
                            )
                        )
                    }
                    if (settings.showDate) {
                        Spacer(modifier = Modifier.height(14.dp))
                        DateBanner(
                            dateDisplay = snapshot.dateDisplay,
                            palette = palette,
                            isWide = true
                        )
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                AnalogWatchCanvas(
                    dialSize = dialSize,
                    hourAngle = hourAngle,
                    minuteAngle = minuteAngle,
                    secondAngle = secondAngle,
                    showSeconds = settings.showSeconds,
                    palette = palette
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${snapshot.hourDisplay}:${snapshot.minuteDisplay}",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 48.sp,
                            fontFeatureSettings = "tnum",
                            color = palette.digitColor
                        )
                    )
                    if (settings.showSeconds) {
                        Text(
                            text = snapshot.secondDisplay,
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 22.sp,
                                fontFeatureSettings = "tnum",
                                color = palette.accentColor
                            ),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    if (!settings.is24Hour) {
                        Text(
                            text = snapshot.amPmLabel,
                            style = TextStyle(
                                fontFamily = MontserratFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.mutedColor
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                if (settings.showDate) {
                    Spacer(modifier = Modifier.height(12.dp))
                    DateBanner(
                        dateDisplay = snapshot.dateDisplay,
                        palette = palette,
                        isWide = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalogWatchCanvas(
    dialSize: Dp,
    hourAngle: Float,
    minuteAngle: Float,
    secondAngle: Float,
    showSeconds: Boolean,
    palette: ClockVisualPalette
) {
    Canvas(
        modifier = Modifier
            .size(dialSize)
            .aspectRatio(1f)
    ) {
        val radius = size.minDimension / 2f
        val centerPoint = Offset(size.width / 2f, size.height / 2f)

        // Subtle outer dial backdrop
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.cardTopColor.copy(alpha = 0.7f), palette.background.copy(alpha = 0.9f)),
                center = centerPoint,
                radius = radius
            ),
            radius = radius,
            center = centerPoint
        )

        // Outer ring
        drawCircle(
            color = palette.cardBorderColor,
            radius = radius - 2.dp.toPx(),
            center = centerPoint,
            style = Stroke(width = 2.5.dp.toPx())
        )

        // 60 tick marks
        for (i in 0 until 60) {
            val isHourTick = i % 5 == 0
            val angleRad = (i * 6f - 90f) * (PI / 180f)
            val outerR = radius - 10.dp.toPx()
            val innerR = outerR - if (isHourTick) 14.dp.toPx() else 6.dp.toPx()

            val start = Offset(
                x = centerPoint.x + (cos(angleRad) * innerR).toFloat(),
                y = centerPoint.y + (sin(angleRad) * innerR).toFloat()
            )
            val end = Offset(
                x = centerPoint.x + (cos(angleRad) * outerR).toFloat(),
                y = centerPoint.y + (sin(angleRad) * outerR).toFloat()
            )

            drawLine(
                color = if (isHourTick) palette.digitColor else palette.mutedColor.copy(alpha = 0.45f),
                start = start,
                end = end,
                strokeWidth = if (isHourTick) 3.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        rotate(degrees = hourAngle, pivot = centerPoint) {
            drawLine(
                color = palette.digitColor,
                start = Offset(centerPoint.x, centerPoint.y + radius * 0.12f),
                end = Offset(centerPoint.x, centerPoint.y - radius * 0.52f),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Minute hand
        rotate(degrees = minuteAngle, pivot = centerPoint) {
            drawLine(
                color = palette.digitColor.copy(alpha = 0.92f),
                start = Offset(centerPoint.x, centerPoint.y + radius * 0.15f),
                end = Offset(centerPoint.x, centerPoint.y - radius * 0.74f),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Second hand
        if (showSeconds) {
            rotate(degrees = secondAngle, pivot = centerPoint) {
                drawLine(
                    color = palette.accentColor,
                    start = Offset(centerPoint.x, centerPoint.y + radius * 0.20f),
                    end = Offset(centerPoint.x, centerPoint.y - radius * 0.82f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Center cap
        drawCircle(
            color = palette.accentColor,
            radius = 5.dp.toPx(),
            center = centerPoint
        )
        drawCircle(
            color = palette.background,
            radius = 2.dp.toPx(),
            center = centerPoint
        )
    }
}

@Composable
private fun DateBanner(
    dateDisplay: String,
    palette: ClockVisualPalette,
    isWide: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.cardBottomColor.copy(alpha = 0.75f))
            .border(1.dp, palette.cardBorderColor.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = if (isWide) 24.dp else 18.dp, vertical = 10.dp)
    ) {
        Text(
            text = dateDisplay,
            maxLines = 1,
            style = TextStyle(
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isWide) 20.sp else 16.sp,
                letterSpacing = 0.8.sp,
                color = palette.mutedColor
            )
        )
    }
}
