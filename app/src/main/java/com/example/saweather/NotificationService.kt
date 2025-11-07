package com.example.saweather

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.saweather.models.WeatherResponse

class NotificationService() : Service() {
    private val channelId = "weather_alerts"
    private var notificationId = 1

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        Log.d("NotificationService", "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("NotificationService", "Service started")
        // You can handle intents here to trigger notifications
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("NotificationService", "Service destroyed")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Weather Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Weather alerts and updates"
                enableVibration(true)
                setShowBadge(true)
            }

            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendWeatherAlert(title: String, message: String) {
        // Check if we have notification permission
        if (!hasNotificationPermission()) {
            Log.w("NotificationService", "Cannot send notification: Permission not granted")
            return
        }

        try {
            val builder = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))

            with(NotificationManagerCompat.from(this)) {
                notify(notificationId++, builder.build())
            }
            Log.d("NotificationService", "✅ Notification sent: $title")
        } catch (e: SecurityException) {
            Log.e("NotificationService", "SecurityException: Notification permission denied", e)
        } catch (e: Exception) {
            Log.e("NotificationService", "Error sending notification: ${e.message}", e)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        // For Android 13 (API 33) and above, we need to check for POST_NOTIFICATIONS permission
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // For older versions, notification permission is granted by default
            true
        }
    }

    fun checkWeatherAlerts(weatherResponse: WeatherResponse, city: String) {
        val current = weatherResponse.current

        // Use your actual threshold values or get them from ApiConfig
        val highTempThreshold = 35.0
        val lowTempThreshold = 5.0
        val highUvThreshold = 8.0
        val highWindThreshold = 40.0

        if (current.temperature > highTempThreshold) {
            sendWeatherAlert(
                "High Temperature Alert",
                "$city is experiencing high temperatures: ${current.temperature}°C. Stay hydrated!"
            )
        }

        if (current.temperature < lowTempThreshold) {
            sendWeatherAlert(
                "Low Temperature Alert",
                "$city is experiencing low temperatures: ${current.temperature}°C. Dress warmly!"
            )
        }

        if (current.uvIndex > highUvThreshold) {
            sendWeatherAlert(
                "High UV Alert",
                "High UV index: ${current.uvIndex}. Use sun protection!"
            )
        }

        if (current.windSpeed > highWindThreshold) {
            sendWeatherAlert(
                "High Wind Alert",
                "Strong winds: ${current.windSpeed} km/h. Be cautious!"
            )
        }
    }
}