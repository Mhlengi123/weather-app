package com.example.saweather

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface OpenWeatherMapService {
    @GET("weather")
    suspend fun getCurrentWeather(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") language: String = "en"
    ): OpenWeatherMapResponse

    @GET("forecast")
    suspend fun getWeatherForecast(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric",
        @Query("lang") language: String = "en"
    ): OpenWeatherMapForecastResponse
}

// Response classes for OpenWeatherMap API
data class OpenWeatherMapResponse(
    val coord: Coord,
    val weather: List<OpenWeatherMapWeather>,
    val main: OpenWeatherMapMain,
    val wind: OpenWeatherMapWind,
    val clouds: OpenWeatherMapClouds,
    val dt: Long,
    val sys: OpenWeatherMapSys,
    val timezone: Int,
    val name: String
)

data class OpenWeatherMapForecastResponse(
    val list: List<OpenWeatherMapForecastItem>,
    val city: OpenWeatherMapCity
)

data class Coord(
    val lon: Double,
    val lat: Double
)

data class OpenWeatherMapWeather(
    val id: Int,
    val main: String,
    val description: String,
    val icon: String
)

data class OpenWeatherMapMain(
    val temp: Double,
    val feels_like: Double,
    val temp_min: Double,
    val temp_max: Double,
    val pressure: Int,
    val humidity: Int
)

data class OpenWeatherMapWind(
    val speed: Double,
    val deg: Int
)

data class OpenWeatherMapClouds(
    val all: Int
)

data class OpenWeatherMapSys(
    val country: String,
    val sunrise: Long,
    val sunset: Long
)

data class OpenWeatherMapForecastItem(
    val dt: Long,
    val main: OpenWeatherMapMain,
    val weather: List<OpenWeatherMapWeather>,
    val wind: OpenWeatherMapWind,
    val dt_txt: String
)

data class OpenWeatherMapCity(
    val name: String,
    val country: String
)

object OpenWeatherMapApi {
    private const val BASE_URL = "https://api.openweathermap.org/data/2.5/"
    private const val API_KEY = "faa13a8e4724bf0915ddb64e7372747f"
    private const val TIMEOUT_SECONDS = 30L

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("User-Agent", "SAWeather-App/1.0")
                .addHeader("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        .build()

    val instance: OpenWeatherMapService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenWeatherMapService::class.java)
    }

    fun getApiKey(): String = API_KEY
}