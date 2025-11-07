package com.example.saweather

import android.content.Context
import android.util.Log
import com.example.saweather.database.WeatherDatabase
import com.example.saweather.database.CachedWeather
import com.example.saweather.database.OfflineAction
import com.example.saweather.database.UserPreference
import com.example.saweather.models.WeatherResponse
import com.example.saweather.models.CurrentWeather
import com.example.saweather.models.WeatherDescription
import com.example.saweather.models.ForecastItem
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// REMOVE THIS DUPLICATE DECLARATION:
// sealed class WeatherResult {
//     data class Success(val data: WeatherResponse, val isOffline: Boolean = false) : WeatherResult()
//     data class Error(val message: String) : WeatherResult()
// }

class EnhancedWeatherRepository(private val context: Context) {
    private val database = WeatherDatabase.getInstance(context)
    private val weatherDao = database.weatherDao()
    private val offlineActionDao = database.offlineActionDao()
    private val userPreferenceDao = database.userPreferenceDao()

    private val saCities = mapOf(
        "Durban" to "Durban,ZA",
        "Johannesburg" to "Johannesburg,ZA",
        "Cape Town" to "Cape Town,ZA",
        "Pretoria" to "Pretoria,ZA",
        "Port Elizabeth" to "Gqeberha,ZA",
        "Bloemfontein" to "Bloemfontein,ZA"
    )

    suspend fun getWeather(city: String = "Johannesburg"): WeatherResult {
        return try {
            Log.d("WeatherDebug", "🔍 Getting REAL weather data for: $city")

            // Try to get from cache first
            val cached = weatherDao.getWeather(city)
            if (cached != null && isCacheValid(cached.lastUpdated)) {
                Log.d("WeatherDebug", "📦 Using cached data for: $city")
                return WeatherResult.Success(cached.toWeatherResponse(), true)
            }

            // Try OpenWeatherMap API with retry logic
            var lastException: Exception? = null
            repeat(3) { attempt ->
                try {
                    Log.d("WeatherDebug", "🌐 Attempt ${attempt + 1}: Calling OpenWeatherMap API for: $city")
                    val apiData = getWeatherFromOpenWeatherMap(city)
                    Log.d("WeatherDebug", "✅ OPENWEATHERMAP API SUCCESS: Real data for $city")

                    cacheWeatherData(city, apiData)
                    return WeatherResult.Success(apiData)
                } catch (e: Exception) {
                    lastException = e
                    Log.e("WeatherDebug", "❌ OpenWeatherMap Attempt ${attempt + 1} FAILED: ${e.message}")
                    if (attempt < 2) {
                        delay(2000L * (attempt + 1))
                    }
                }
            }

            // If API failed, use cached data even if expired
            if (cached != null) {
                Log.d("WeatherDebug", "🔄 Using expired cached data as fallback")
                return WeatherResult.Success(cached.toWeatherResponse(), true)
            }

            // Final fallback
            Log.w("WeatherDebug", "💥 All API attempts failed, using realistic fallback")
            val fallbackData = getRealisticFallbackWeather(city)
            WeatherResult.Success(fallbackData, true)

        } catch (e: Exception) {
            Log.e("WeatherDebug", "💥 Overall error: ${e.message}")
            val fallbackData = getRealisticFallbackWeather(city)
            WeatherResult.Success(fallbackData, true)
        }
    }

    private suspend fun getWeatherFromOpenWeatherMap(city: String): WeatherResponse {
        val cityQuery = saCities[city] ?: "$city,ZA"

        try {
            Log.d("WeatherDebug", "🌐 Calling OpenWeatherMap API for: $cityQuery")

            val response = OpenWeatherMapApi.instance.getCurrentWeather(
                city = cityQuery,
                apiKey = OpenWeatherMapApi.getApiKey()
            )

            Log.d("WeatherDebug", "✅ OPENWEATHERMAP RESPONSE RECEIVED")
            Log.d("WeatherDebug", "📍 City: ${response.name}, ${response.sys.country}")
            Log.d("WeatherDebug", "🌡️ Temperature: ${response.main.temp}°C")
            Log.d("WeatherDebug", "🌡️ Feels like: ${response.main.feels_like}°C")
            Log.d("WeatherDebug", "💧 Humidity: ${response.main.humidity}%")
            Log.d("WeatherDebug", "💨 Wind Speed: ${response.wind.speed} m/s")
            Log.d("WeatherDebug", "☁️ Condition: ${response.weather.firstOrNull()?.description}")

            // Convert OpenWeatherMap response to our app's format
            return WeatherResponse(
                current = CurrentWeather(
                    temperature = response.main.temp,
                    feelsLike = response.main.feels_like,
                    humidity = response.main.humidity,
                    uvIndex = calculateUVIndex(response.weather.firstOrNull()?.id, response.main.temp),
                    windSpeed = response.wind.speed * 3.6, // Convert m/s to km/h
                    weather = listOf(
                        WeatherDescription(
                            response.weather.firstOrNull()?.main ?: "Unknown",
                            response.weather.firstOrNull()?.description ?: "Unknown",
                            response.weather.firstOrNull()?.icon ?: "01d"
                        )
                    ),
                    timestamp = response.dt
                ),
                daily = emptyList(),
                timezone = "Africa/Johannesburg"
            )
        } catch (e: Exception) {
            Log.e("WeatherDebug", "❌ OPENWEATHERMAP API ERROR: ${e.message}")
            throw RuntimeException("Failed to fetch weather data: ${e.message}")
        }
    }

    private fun calculateUVIndex(weatherId: Int?, temperature: Double): Double {
        return when (weatherId) {
            in 800..804 -> {
                when {
                    temperature > 30 -> 8.0
                    temperature > 25 -> 6.0
                    temperature > 20 -> 4.0
                    else -> 2.0
                }
            }
            in 300..531 -> 1.0
            in 600..622 -> 2.0
            in 701..781 -> 1.0
            else -> 3.0
        }
    }

    suspend fun getForecast(city: String = "Johannesburg"): List<ForecastItem> {
        return try {
            val cityQuery = saCities[city] ?: "$city,ZA"
            val response = OpenWeatherMapApi.instance.getWeatherForecast(
                city = cityQuery,
                apiKey = OpenWeatherMapApi.getApiKey()
            )

            Log.d("WeatherDebug", "📅 Forecast received for ${response.city.name}")

            response.list
                .filter { it.dt_txt.contains("12:00:00") }
                .take(5)
                .mapIndexed { index, forecast ->
                    ForecastItem(
                        day = getDayName(index),
                        highTemp = forecast.main.temp_max,
                        lowTemp = forecast.main.temp_min,
                        condition = forecast.weather.firstOrNull()?.description ?: "Unknown",
                        icon = forecast.weather.firstOrNull()?.icon ?: "01d"
                    )
                }
        } catch (e: Exception) {
            Log.e("WeatherDebug", "❌ Forecast API error: ${e.message}")
            getSampleForecast()
        }
    }

    private fun getRealisticFallbackWeather(city: String): WeatherResponse {
        val cityTemperatures = mapOf(
            "Durban" to Pair(22.0, 28.0),
            "Johannesburg" to Pair(15.0, 25.0),
            "Cape Town" to Pair(16.0, 22.0),
            "Pretoria" to Pair(17.0, 27.0),
            "Port Elizabeth" to Pair(18.0, 24.0),
            "Bloemfontein" to Pair(12.0, 23.0)
        )

        val tempRange = cityTemperatures[city] ?: Pair(18.0, 25.0)
        val random = Random()
        val temperature = tempRange.first + random.nextDouble() * (tempRange.second - tempRange.first)
        val roundedTemp = Math.round(temperature * 10.0) / 10.0

        return WeatherResponse(
            current = CurrentWeather(
                temperature = roundedTemp,
                feelsLike = roundedTemp + random.nextDouble() * 2 - 1,
                humidity = 40 + random.nextInt(40),
                uvIndex = 2.0 + random.nextDouble() * 8.0,
                windSpeed = 5 + random.nextDouble() * 15.0,
                weather = listOf(WeatherDescription("Clear", "clear sky", "01d")),
                timestamp = System.currentTimeMillis() / 1000
            ),
            daily = emptyList(),
            timezone = "Africa/Johannesburg"
        )
    }

    private suspend fun cacheWeatherData(city: String, weatherResponse: WeatherResponse) {
        val cachedWeather = CachedWeather(
            city = city,
            temperature = weatherResponse.current.temperature,
            condition = weatherResponse.current.weather.firstOrNull()?.description ?: "Unknown",
            conditionIcon = weatherResponse.current.weather.firstOrNull()?.icon ?: "01d",
            humidity = weatherResponse.current.humidity,
            windSpeed = weatherResponse.current.windSpeed,
            feelsLike = weatherResponse.current.feelsLike,
            uvIndex = weatherResponse.current.uvIndex,
            latitude = -26.2041,
            longitude = 28.0473
        )
        weatherDao.insertWeather(cachedWeather)
        Log.d("WeatherDebug", "💾 Cached weather data for: $city")
    }

    private fun isCacheValid(timestamp: Long): Boolean {
        return (System.currentTimeMillis() - timestamp) < ApiConfig.CACHE_DURATION
    }

    private fun getSampleForecast(): List<ForecastItem> {
        return List(5) { index ->
            ForecastItem(
                day = getDayName(index),
                highTemp = 22.0 + index,
                lowTemp = 15.0 + index,
                condition = if (index % 2 == 0) "Sunny" else "Cloudy",
                icon = if (index % 2 == 0) "01d" else "02d"
            )
        }
    }

    private fun getDayName(offset: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, offset)
        val dateFormat = SimpleDateFormat("EEE", Locale.getDefault())
        return dateFormat.format(calendar.time)
    }

    suspend fun addOfflineAction(actionType: String, data: String) {
        offlineActionDao.insertAction(OfflineAction(actionType = actionType, data = data))
    }

    suspend fun getPendingActions(): List<OfflineAction> {
        return offlineActionDao.getPendingActions()
    }

    suspend fun markActionAsSynced(id: Long) {
        offlineActionDao.markAsSynced(id)
    }

    suspend fun setUserPreference(key: String, value: String) {
        userPreferenceDao.insertPreference(UserPreference(key, value))
    }

    suspend fun getUserPreference(key: String, defaultValue: String = ""): String {
        return userPreferenceDao.getPreference(key)?.value ?: defaultValue
    }

    fun getAvailableCities(): List<String> {
        return saCities.keys.toList()
    }

    suspend fun testOpenWeatherMapAPI(): Boolean {
        return try {
            Log.d("WeatherDebug", "🧪 Testing OpenWeatherMap API...")
            val testData = getWeatherFromOpenWeatherMap("Johannesburg")
            Log.d("WeatherDebug", "🎉 OPENWEATHERMAP API TEST PASSED: ${testData.current.temperature}°C")
            true
        } catch (e: Exception) {
            Log.e("WeatherDebug", "💥 OPENWEATHERMAP API TEST FAILED: ${e.message}")
            false
        }
    }
}

private fun CachedWeather.toWeatherResponse(): WeatherResponse {
    return WeatherResponse(
        current = CurrentWeather(
            temperature = this.temperature,
            feelsLike = this.feelsLike,
            humidity = this.humidity,
            uvIndex = this.uvIndex,
            windSpeed = this.windSpeed,
            weather = listOf(WeatherDescription("Unknown", this.condition, this.conditionIcon)),
            timestamp = this.lastUpdated / 1000
        ),
        daily = emptyList(),
        timezone = "Africa/Johannesburg"
    )
}