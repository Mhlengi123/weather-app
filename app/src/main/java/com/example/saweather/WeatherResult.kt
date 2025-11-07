package com.example.saweather

import com.example.saweather.models.WeatherResponse

sealed class WeatherResult {
    data class Success(val data: WeatherResponse, val isOffline: Boolean = false) : WeatherResult()
    data class Error(val message: String) : WeatherResult()
}