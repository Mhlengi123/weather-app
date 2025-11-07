package com.example.saweather

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface AlternativeWeatherApiService {
    @GET("v1/forecast")
    suspend fun getWeatherData(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,uv_index",
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min,weather_code",
        @Query("timezone") timezone: String = "auto"
    ): AlternativeWeatherResponse
}

data class AlternativeWeatherResponse(
    val current: AlternativeCurrentWeather,
    val daily: AlternativeDailyWeather
)

data class AlternativeCurrentWeather(
    val temperature_2m: Double,
    val relative_humidity_2m: Int,
    val apparent_temperature: Double,
    val wind_speed_10m: Double,
    val uv_index: Double
)

data class AlternativeDailyWeather(
    val time: List<String>,
    val temperature_2m_max: List<Double>,
    val temperature_2m_min: List<Double>,
    val weather_code: List<Int>
)

object AlternativeWeatherApi {
    private const val BASE_URL = "https://api.open-meteo.com/"

    val instance: AlternativeWeatherApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AlternativeWeatherApiService::class.java)
    }
}