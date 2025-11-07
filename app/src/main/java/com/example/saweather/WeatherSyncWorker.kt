package com.example.saweather

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class WeatherSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val repository = EnhancedWeatherRepository(context)
    private val notificationService = NotificationService()

    override suspend fun doWork(): Result {
        return try {
            // Update weather data for all cities
            val cities = repository.getAvailableCities()
            cities.forEach { city ->
                try {
                    val result = repository.getWeather(city)
                    if (result is WeatherResult.Success) {
                        notificationService.checkWeatherAlerts(result.data, city)
                    }
                } catch (e: Exception) {
                    // Continue with next city
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}