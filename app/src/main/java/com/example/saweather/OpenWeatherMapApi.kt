package com.example.saweather

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// OpenWeatherMap API Response Models
data class OpenWeatherResponse(
    val name: String,
    val sys: Sys,
    val main: Main,
    val wind: Wind,
    val weather: List<Weather>,
    val dt: Long
)

data class OpenWeatherForecastResponse(
    val city: City,
    val list: List<ForecastItemResponse>
)

data class Sys(
    val country: String
)

data class Main(
    val temp: Double,
    val feels_like: Double,
    val humidity: Int,
    val temp_min: Double,
    val temp_max: Double
)

data class Wind(
    val speed: Double
)

data class Weather(
    val id: Int,
    val main: String,
    val description: String,
    val icon: String
)

data class City(
    val name: String
)

data class ForecastItemResponse(
    val dt: Long,
    val main: Main,
    val weather: List<Weather>,
    val dt_txt: String
)

interface OpenWeatherMapApiService {
    @GET("weather")
    suspend fun getCurrentWeather(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): OpenWeatherResponse

    @GET("forecast")
    suspend fun getWeatherForecast(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): OpenWeatherForecastResponse
}

object OpenWeatherMapApi {
    private const val BASE_URL = "https://api.openweathermap.org/data/2.5/"

    val instance: OpenWeatherMapApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenWeatherMapApiService::class.java)
    }

    fun getApiKey(): String {
        return "your_openweather_api_key_here"
    }
}