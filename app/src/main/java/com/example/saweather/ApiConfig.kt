package com.example.saweather

object ApiConfig {
    const val USE_REAL_API = true
    const val API_PROVIDER = "OPENWEATHERMAP"
    const val HIGH_TEMP_THRESHOLD = 35.0
    const val LOW_TEMP_THRESHOLD = 5.0
    const val HIGH_UV_THRESHOLD = 8.0
    const val HIGH_WIND_THRESHOLD = 30.0
    const val CACHE_DURATION = 30 * 60 * 1000L
    const val API_RETRY_COUNT = 3
    const val API_TIMEOUT_SECONDS = 30L
}