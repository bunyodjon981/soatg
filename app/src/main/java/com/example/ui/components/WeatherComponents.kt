package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CityLocation
import com.example.data.ClockSettings
import com.example.data.WeatherCategory
import com.example.data.WeatherSnapshot
import com.example.data.WeatherUiState
import com.example.ui.ClockTimeSnapshot
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MontserratFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface

@Composable
fun WeatherVectorIcon(
    category: WeatherCategory,
    isDay: Boolean,
    palette: ClockVisualPalette,
    size: Dp = 26.dp
) {
    val icon: ImageVector = when (category) {
        WeatherCategory.CLEAR -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode
        WeatherCategory.PARTLY_CLOUDY -> Icons.Outlined.WbCloudy
        WeatherCategory.CLOUDY -> Icons.Outlined.Cloud
        WeatherCategory.FOG -> Icons.Outlined.Air
        WeatherCategory.RAIN -> Icons.Outlined.Grain
        WeatherCategory.SNOW -> Icons.Outlined.AcUnit
        WeatherCategory.STORM -> Icons.Outlined.Thunderstorm
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = palette.accentColor,
        modifier = Modifier.size(size)
    )
}

@Composable
fun WeatherBadgeStrip(
    weatherState: WeatherUiState,
    palette: ClockVisualPalette,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val snapshot = when (weatherState) {
        is WeatherUiState.Success -> weatherState.weather
        is WeatherUiState.Error -> weatherState.cached
        WeatherUiState.Loading -> null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(palette.cardBottomColor.copy(alpha = 0.80f))
            .border(1.dp, palette.cardBorderColor.copy(alpha = 0.78f), RoundedCornerShape(22.dp))
            .padding(horizontal = if (isWide) 22.dp else 16.dp, vertical = 10.dp)
            .testTag("weather_badge_strip")
    ) {
        when {
            snapshot != null -> {
                val sign = if (snapshot.temperatureC > 0) "+" else ""
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 10.dp)
                ) {
                    WeatherVectorIcon(
                        category = snapshot.category,
                        isDay = snapshot.isDay,
                        palette = palette,
                        size = if (isWide) 28.dp else 24.dp
                    )
                    Text(
                        text = "$sign${snapshot.temperatureC}°C",
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isWide) 24.sp else 20.sp,
                            fontFeatureSettings = "tnum",
                            color = palette.digitColor
                        )
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = snapshot.conditionLabel,
                                style = TextStyle(
                                    fontFamily = MontserratFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (isWide) 15.sp else 13.sp,
                                    color = palette.accentColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "• ${snapshot.cityName}",
                                style = TextStyle(
                                    fontFamily = MontserratFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (isWide) 15.sp else 13.sp,
                                    color = palette.mutedColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isWide && snapshot.humidityPercent > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WaterDrop,
                                        contentDescription = null,
                                        tint = palette.mutedColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${snapshot.humidityPercent}%",
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            color = palette.mutedColor
                                        )
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Air,
                                        contentDescription = null,
                                        tint = palette.mutedColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${snapshot.windSpeedKmh} км/с",
                                        style = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp,
                                            color = palette.mutedColor
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            weatherState is WeatherUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = palette.accentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.weather_loading),
                        style = TextStyle(
                            fontFamily = MontserratFamily,
                            fontSize = 14.sp,
                            color = palette.mutedColor
                        )
                    )
                }
            }
            else -> {
                Text(
                    text = stringResource(R.string.weather_error),
                    style = TextStyle(
                        fontFamily = MontserratFamily,
                        fontSize = 13.sp,
                        color = palette.mutedColor
                    )
                )
            }
        }
    }
}

@Composable
fun PiPClockWeatherCard(
    snapshot: ClockTimeSnapshot,
    settings: ClockSettings,
    weatherState: WeatherUiState,
    palette: ClockVisualPalette,
    modifier: Modifier = Modifier
) {
    val weather = when (weatherState) {
        is WeatherUiState.Success -> weatherState.weather
        is WeatherUiState.Error -> weatherState.cached
        WeatherUiState.Loading -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.secondaryBackground, palette.background)
                )
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${snapshot.hourDisplay}:${snapshot.minuteDisplay}",
                    maxLines = 1,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        fontFeatureSettings = "tnum",
                        color = palette.digitColor
                    )
                )
                if (settings.showSeconds) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = snapshot.secondDisplay,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum",
                            color = palette.accentColor
                        ),
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }

            if (settings.showWeather && weather != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val sign = if (weather.temperatureC > 0) "+" else ""
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeatherVectorIcon(
                        category = weather.category,
                        isDay = weather.isDay,
                        palette = palette,
                        size = 18.dp
                    )
                    Text(
                        text = "$sign${weather.temperatureC}°C • ${weather.cityName}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = MontserratFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.mutedColor
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun CityPickerDialog(
    currentCity: String,
    cities: List<CityLocation>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = stringResource(R.string.city_dialog_title),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.city_search_hint)) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = { onSearch(query) },
                            modifier = Modifier.testTag("city_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.city_search_button)
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input")
                )

                if (isSearching) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.city_searching),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else if (cities.isEmpty()) {
                    Text(
                        text = stringResource(R.string.city_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(cities) { city ->
                        val selected = city.name.equals(currentCity, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            } else {
                                ObsidianCard
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else ObsidianBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectCity(city) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = city.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (city.country.isNotBlank()) {
                                        Text(
                                            text = city.country,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
