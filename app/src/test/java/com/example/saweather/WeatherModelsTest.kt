package com.example.saweather

import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.junit.runners.JUnit4
import com.example.saweather.models.WeatherResponse
import com.example.saweather.models.CurrentWeather
import com.example.saweather.models.WeatherDescription
import com.example.saweather.models.ForecastItem
import com.example.saweather.models.Temperature

@RunWith(JUnit4::class)
class WeatherModelsTest {

    @Test
    fun testWeatherResponseCreation() {
        val currentWeather = CurrentWeather(
            temperature = 25.5,
            feelsLike = 26.0,
            humidity = 60,
            uvIndex = 5.5,
            windSpeed = 15.0,
            weather = listOf(WeatherDescription("Clear", "clear sky"))
        )

        val response = WeatherResponse(
            current = currentWeather,
            daily = emptyList()
        )

        assertEquals(25.5, response.current.temperature, 0.01)
        assertEquals(60, response.current.humidity)
        assertEquals("Clear", response.current.weather.first().main)
    }

    @Test
    fun testForecastItemCreation() {
        val forecast = ForecastItem(
            day = "Monday",
            highTemp = "28°",
            lowTemp = "18°",
            icon = "01d"
        )

        assertEquals("Monday", forecast.day)
        assertEquals("28°", forecast.highTemp)
        assertEquals("18°", forecast.lowTemp)
        assertEquals("01d", forecast.icon)
    }

    @Test
    fun testWeatherResultSuccess() {
        val currentWeather = CurrentWeather(
            temperature = 20.0,
            feelsLike = 19.0,
            humidity = 50,
            uvIndex = 3.0,
            windSpeed = 10.0,
            weather = listOf(WeatherDescription("Clouds", "scattered clouds"))
        )

        val response = WeatherResponse(
            current = currentWeather,
            daily = emptyList()
        )

        val result = WeatherResult.Success(response, false)

        assertTrue(result is WeatherResult.Success)
        assertEquals(20.0, result.data.current.temperature, 0.01)
        assertFalse(result.isOffline)
    }

    @Test
    fun testWeatherResultError() {
        val result = WeatherResult.Error("Network error")

        assertTrue(result is WeatherResult.Error)
        assertEquals("Network error", result.message)
    }

    @Test
    fun testWeatherDescriptionCreation() {
        val weatherDesc = WeatherDescription("Rain", "light rain")

        assertEquals("Rain", weatherDesc.main)
        assertEquals("light rain", weatherDesc.description)
    }

    @Test
    fun testTemperatureRange() {
        val temperature = Temperature(min = 15.0, max = 25.0)

        assertEquals(15.0, temperature.min, 0.01)
        assertEquals(25.0, temperature.max, 0.01)
    }
}