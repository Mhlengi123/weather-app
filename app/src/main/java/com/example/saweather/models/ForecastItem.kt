package com.example.saweather.models

data class ForecastItem(
    val day: String,
    val highTemp: Double,
    val lowTemp: Double,
    val condition: String,
    val icon: String
)