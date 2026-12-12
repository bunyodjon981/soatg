package com.example.data

enum class WeatherCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    STORM
}

data class WeatherSnapshot(
    val cityName: String,
    val temperatureC: Int,
    val apparentTempC: Int,
    val humidityPercent: Int,
    val windSpeedKmh: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val conditionLabel: String,
    val category: WeatherCategory,
    val updatedAtMillis: Long
)

sealed class WeatherUiState {
    data object Loading : WeatherUiState()
    data class Success(val weather: WeatherSnapshot) : WeatherUiState()
    data class Error(val cached: WeatherSnapshot? = null) : WeatherUiState()
}

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

object WeatherCodeMapper {
    fun describe(code: Int): Pair<String, WeatherCategory> = when (code) {
        0 -> "Очиқ осмон" to WeatherCategory.CLEAR
        1 -> "Асосан очиқ" to WeatherCategory.CLEAR
        2 -> "Қисман булутли" to WeatherCategory.PARTLY_CLOUDY
        3 -> "Булутли" to WeatherCategory.CLOUDY
        45, 48 -> "Туман" to WeatherCategory.FOG
        51, 53, 55, 56, 57 -> "Майда ёмғир" to WeatherCategory.RAIN
        61, 63, 65, 66, 67, 80, 81, 82 -> "Ёмғир" to WeatherCategory.RAIN
        71, 73, 75, 77, 85, 86 -> "Қор" to WeatherCategory.SNOW
        95, 96, 99 -> "Момақалдироқ" to WeatherCategory.STORM
        else -> "Булутли" to WeatherCategory.CLOUDY
    }
}

val PRESET_UZ_CITIES = listOf(
    CityLocation("Тошкент", "Ўзбекистон", 41.2995, 69.2401),
    CityLocation("Самарқанд", "Ўзбекистон", 39.6542, 66.9597),
    CityLocation("Бухоро", "Ўзбекистон", 39.7747, 64.4286),
    CityLocation("Андижон", "Ўзбекистон", 40.7821, 72.3442),
    CityLocation("Наманган", "Ўзбекистон", 40.9983, 71.6726),
    CityLocation("Фарғона", "Ўзбекистон", 40.3842, 71.7843),
    CityLocation("Қарши", "Ўзбекистон", 38.8606, 65.7891),
    CityLocation("Урганч", "Ўзбекистон", 41.5500, 60.6333),
    CityLocation("Нукус", "Ўзбекистон", 42.4531, 59.6103),
    CityLocation("Навоий", "Ўзбекистон", 40.0844, 65.3792),
    CityLocation("Жиззах", "Ўзбекистон", 40.1158, 67.8422),
    CityLocation("Термиз", "Ўзбекистон", 37.2242, 67.2783)
)
