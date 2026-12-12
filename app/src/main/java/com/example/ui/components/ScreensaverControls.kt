package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ScreenLockRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.ClockThemePreset
import com.example.data.ScreenOrientationMode
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import kotlin.math.roundToInt

@Composable
fun ScreensaverControlsDock(
    visible: Boolean,
    settings: ClockSettings,
    onSelectStyle: (ClockStyle) -> Unit,
    onSelectTheme: (ClockThemePreset) -> Unit,
    onOpenCityPicker: () -> Unit,
    onEnterPipMode: () -> Unit,
    onToggleLandscape: () -> Unit,
    onOpenSettings: () -> Unit,
    onHideControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianSurface.copy(alpha = 0.94f),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Style selector row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClockStyleChip(
                            label = stringResource(R.string.style_flip),
                            icon = Icons.Outlined.Flip,
                            selected = settings.style == ClockStyle.FLIP,
                            onClick = { onSelectStyle(ClockStyle.FLIP) },
                            tag = "style_chip_flip"
                        )
                        ClockStyleChip(
                            label = stringResource(R.string.style_minimal),
                            icon = Icons.Outlined.Schedule,
                            selected = settings.style == ClockStyle.MINIMAL,
                            onClick = { onSelectStyle(ClockStyle.MINIMAL) },
                            tag = "style_chip_minimal"
                        )
                        ClockStyleChip(
                            label = stringResource(R.string.style_neon),
                            icon = Icons.Outlined.AutoAwesome,
                            selected = settings.style == ClockStyle.NEON,
                            onClick = { onSelectStyle(ClockStyle.NEON) },
                            tag = "style_chip_neon"
                        )
                        ClockStyleChip(
                            label = stringResource(R.string.style_analog),
                            icon = Icons.Outlined.WatchLater,
                            selected = settings.style == ClockStyle.ANALOG,
                            onClick = { onSelectStyle(ClockStyle.ANALOG) },
                            tag = "style_chip_analog"
                        )
                    }

                    // Theme swatches + quick actions row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClockThemePreset.entries.forEach { preset ->
                                val palette = preset.toPalette()
                                val selected = settings.themePreset == preset
                                val labelRes = when (preset) {
                                    ClockThemePreset.OBSIDIAN -> R.string.theme_obsidian
                                    ClockThemePreset.CYAN -> R.string.theme_cyan
                                    ClockThemePreset.AMBER -> R.string.theme_amber
                                    ClockThemePreset.EMERALD -> R.string.theme_emerald
                                    ClockThemePreset.AURORA -> R.string.theme_aurora
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.swatchColor.copy(alpha = if (selected) 1f else 0.72f))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else ObsidianBorder,
                                            shape = CircleShape
                                        )
                                        .clickable(
                                            role = Role.RadioButton,
                                            onClickLabel = stringResource(labelRes),
                                            onClick = { onSelectTheme(preset) }
                                        )
                                        .testTag("theme_swatch_${preset.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = stringResource(labelRes),
                                            tint = Color.Black,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onOpenCityPicker,
                                modifier = Modifier.testTag("quick_city_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = stringResource(R.string.action_weather_city),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onEnterPipMode,
                                modifier = Modifier.testTag("quick_pip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.action_pip_mode),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onToggleLandscape,
                                modifier = Modifier.testTag("quick_landscape_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LaptopMac,
                                    contentDescription = stringResource(R.string.orientation_landscape),
                                    tint = if (settings.orientationMode == ScreenOrientationMode.LANDSCAPE) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("open_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.action_settings),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onHideControls,
                                modifier = Modifier.testTag("hide_controls_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = stringResource(R.string.action_fullscreen_hide),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockStyleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ObsidianCard,
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: ClockSettings,
    onDismiss: () -> Unit,
    onSet24Hour: (Boolean) -> Unit,
    onSetShowSeconds: (Boolean) -> Unit,
    onSetShowDate: (Boolean) -> Unit,
    onSetShowWeather: (Boolean) -> Unit,
    onSetPipOnLeave: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetPixelShift: (Boolean) -> Unit,
    onSetOrientation: (ScreenOrientationMode) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onOpenCityPicker: () -> Unit,
    onRefreshWeather: () -> Unit,
    onEnterPipMode: () -> Unit,
    onOpenSystemScreensaver: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            HorizontalDivider(color = ObsidianBorder)

            SettingSwitchRow(
                title = stringResource(R.string.setting_weather),
                icon = Icons.Outlined.Cloud,
                checked = settings.showWeather,
                onCheckedChange = onSetShowWeather,
                tag = "switch_weather"
            )
            SettingSwitchRow(
                title = stringResource(R.string.setting_pip_on_leave),
                icon = Icons.Outlined.PictureInPictureAlt,
                checked = settings.pipOnLeave,
                onCheckedChange = onSetPipOnLeave,
                tag = "switch_pip_on_leave"
            )
            SettingSwitchRow(
                title = stringResource(R.string.setting_24h),
                icon = Icons.Outlined.Schedule,
                checked = settings.is24Hour,
                onCheckedChange = onSet24Hour,
                tag = "switch_24h"
            )
            SettingSwitchRow(
                title = stringResource(R.string.setting_seconds),
                icon = Icons.Outlined.Timer,
                checked = settings.showSeconds,
                onCheckedChange = onSetShowSeconds,
                tag = "switch_seconds"
            )
            SettingSwitchRow(
                title = stringResource(R.string.setting_date),
                icon = Icons.Outlined.CalendarToday,
                checked = settings.showDate,
                onCheckedChange = onSetShowDate,
                tag = "switch_date"
            )
            SettingSwitchRow(
                title = stringResource(R.string.setting_keep_screen_on),
                icon = Icons.Outlined.WbSunny,
                checked = settings.keepScreenOn,
                onCheckedChange = onSetKeepScreenOn,
                tag = "switch_keep_screen_on"
            )
            SettingSwitchRow(
                title = stringResource(R.string.setting_pixel_shift),
                icon = Icons.Outlined.ScreenLockRotation,
                checked = settings.pixelShiftEnabled,
                onCheckedChange = onSetPixelShift,
                tag = "switch_pixel_shift"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCityPicker,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_city_button")
                ) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = settings.cityName, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRefreshWeather,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_refresh_weather_button")
                ) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.action_refresh_weather),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = ObsidianBorder)

            // Orientation Selector
            Text(
                text = stringResource(R.string.setting_orientation),
                style = MaterialTheme.typography.titleMedium
            )
            val modes = listOf(
                ScreenOrientationMode.AUTO to stringResource(R.string.orientation_auto),
                ScreenOrientationMode.LANDSCAPE to stringResource(R.string.orientation_landscape),
                ScreenOrientationMode.PORTRAIT to stringResource(R.string.orientation_portrait)
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                modes.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        selected = settings.orientationMode == mode,
                        onClick = { onSetOrientation(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        modifier = Modifier.testTag("orientation_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Brightness slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Brightness6,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.setting_brightness),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Text(
                    text = "${(settings.brightnessLevel * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = settings.brightnessLevel,
                onValueChange = onSetBrightness,
                valueRange = 0.25f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brightness_slider")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onEnterPipMode,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("settings_pip_button")
                ) {
                    Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_pip_mode),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FilledTonalButton(
                    onClick = onOpenSystemScreensaver,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("system_screensaver_button")
                ) {
                    Icon(Icons.Outlined.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_system_screensaver),
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
