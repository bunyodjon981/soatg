package com.example.data

import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class WeatherRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchCurrentWeather(
        cityName: String,
        latitude: Double,
        longitude: Double
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code,is_day&timezone=auto",
                latitude,
                longitude
            )
            val request = Request.Builder().url(url).get().build()
            val bodyStr = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                response.body?.string() ?: error("Empty response")
            }

            parseForecastJson(cityName, bodyStr)
        }
    }

    suspend fun searchCities(query: String): Result<List<CityLocation>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@runCatching emptyList()
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=ru&format=json"
            val request = Request.Builder().url(url).get().build()
            val bodyStr = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                response.body?.string() ?: error("Empty response")
            }
            parseGeocodingJson(bodyStr)
        }
    }

    companion object {
        fun parseForecastJson(
            cityName: String,
            jsonString: String,
            nowMillis: Long = System.currentTimeMillis()
        ): WeatherSnapshot {
            val root = JSONObject(jsonString)
            val current = root.getJSONObject("current")
            val tempC = current.getDouble("temperature_2m").roundToInt()
            val apparentC = current.optDouble("apparent_temperature", tempC.toDouble()).roundToInt()
            val humidity = current.optInt("relative_humidity_2m", 0)
            val windKmh = current.optDouble("wind_speed_10m", 0.0).roundToInt()
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1
            val (label, category) = WeatherCodeMapper.describe(code)

            return WeatherSnapshot(
                cityName = cityName,
                temperatureC = tempC,
                apparentTempC = apparentC,
                humidityPercent = humidity,
                windSpeedKmh = windKmh,
                weatherCode = code,
                isDay = isDay,
                conditionLabel = label,
                category = category,
                updatedAtMillis = nowMillis
            )
        }

        fun parseGeocodingJson(jsonString: String): List<CityLocation> {
            val root = JSONObject(jsonString)
            val results = root.optJSONArray("results") ?: return emptyList()
            val list = mutableListOf<CityLocation>()
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                val name = item.optString("name")
                val country = item.optString("country", "")
                val lat = item.optDouble("latitude", Double.NaN)
                val lon = item.optDouble("longitude", Double.NaN)
                if (name.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                    list.add(CityLocation(name = name, country = country, latitude = lat, longitude = lon))
                }
            }
            return list
        }
    }
}
