package com.example.saweather

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.yourteam.saweather.R
import com.yourteam.saweather.databinding.ActivityWeatherDetailBinding
import com.example.saweather.models.CurrentWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class WeatherDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWeatherDetailBinding
    private val TAG = "WeatherDetailActivity"
    private val auth = Firebase.auth
    private lateinit var repository: EnhancedWeatherRepository
    private lateinit var notificationService: NotificationService
    private lateinit var languageManager: LanguageManager

    private var currentCity = "Johannesburg"

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d(TAG, "Notification permission granted")
            Toast.makeText(this, "🔔 Notifications enabled!", Toast.LENGTH_SHORT).show()
        } else {
            Log.w(TAG, "Notification permission denied")
            Toast.makeText(this, "🔕 Notifications disabled", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            preloadFirebaseAuth()
        }

        languageManager = LanguageManager(this)
        languageManager.applySavedLanguage()

        binding = ActivityWeatherDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = EnhancedWeatherRepository(this)
        notificationService = NotificationService()

        try {
            Log.d(TAG, "WeatherDetailActivity with OpenWeatherMap API loaded")

            checkUserAuthentication()
            setupWeatherData()
            setupClickListeners()
            setupNetworkMonitoring()
            scheduleBackgroundSync()
            requestNotificationPermissionIfNeeded()

            Toast.makeText(this, getString(R.string.welcome_message), Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            Log.e(TAG, "Error loading dashboard: ${e.message}", e)
            Toast.makeText(this, "Error loading dashboard", Toast.LENGTH_LONG).show()
        }
    }

    private suspend fun preloadFirebaseAuth() = withContext(Dispatchers.IO) {
        try {
            val currentUser = auth.currentUser
            Log.d(TAG, "Firebase auth preloaded: ${currentUser?.email ?: "No user"}")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase auth preload failed: ${e.message}")
        }
    }

    private fun checkUserAuthentication() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Log.w(TAG, "User not authenticated, redirecting to login")
            redirectToLogin()
            return
        }

        binding.tvUserEmail.text = "👤 ${getString(R.string.logged_in_as)}: ${currentUser.email}"
        Log.d(TAG, "User authenticated: ${currentUser.email}")
    }

    private fun setupWeatherData() {
        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            binding.tvLoadingStatus.visibility = View.VISIBLE
            binding.tvLoadingStatus.text = "🌐 Connecting to OpenWeatherMap..."
            updateApiStatus("🔑 Authenticating with weather service...", android.R.color.holo_blue_light)

            // Test API first
            val apiTest = withContext(Dispatchers.IO) {
                repository.testOpenWeatherMapAPI()
            }

            if (!apiTest) {
                binding.progressBar.visibility = View.GONE
                binding.tvLoadingStatus.visibility = View.GONE
                updateApiStatus("❌ API Connection Failed", android.R.color.holo_red_light)
                Toast.makeText(this@WeatherDetailActivity, "Weather service unavailable. Using fallback data.", Toast.LENGTH_LONG).show()
            }

            val result = withContext(Dispatchers.IO) {
                repository.getWeather(currentCity)
            }

            binding.progressBar.visibility = View.GONE
            binding.tvLoadingStatus.visibility = View.GONE

            when (result) {
                is WeatherResult.Success -> {
                    val weather = result.data.current
                    updateWeatherUI(weather)

                    if (result.isOffline) {
                        updateApiStatus("📦 Using fallback data", android.R.color.holo_orange_light)
                        binding.tvOfflineStatus.text = "🔄 Fallback Mode Active"
                        binding.tvOfflineStatus.visibility = View.VISIBLE
                    } else {
                        updateApiStatus("✅ Live Weather Data", android.R.color.holo_green_light)
                        binding.tvOfflineStatus.visibility = View.GONE
                        Toast.makeText(this@WeatherDetailActivity, "✅ Real weather data loaded!", Toast.LENGTH_SHORT).show()
                    }

                    lifecycleScope.launch(Dispatchers.IO) {
                        val alertsEnabled = repository.getUserPreference("notifications_enabled", "true").toBoolean()
                        if (alertsEnabled) {
                            notificationService.checkWeatherAlerts(result.data, currentCity)
                        }
                    }
                }
                is WeatherResult.Error -> {
                    updateApiStatus("❌ Error: ${result.message}", android.R.color.holo_red_light)
                    binding.tvOfflineStatus.text = "❌ Service Error"
                    binding.tvOfflineStatus.visibility = View.VISIBLE
                    Toast.makeText(this@WeatherDetailActivity, "Error: ${result.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateApiStatus(message: String, colorRes: Int) {
        binding.tvApiStatus.let {
            it.text = message
            it.setBackgroundColor(ContextCompat.getColor(this, colorRes))
        }
    }

    private fun updateWeatherUI(weather: CurrentWeather) {
        binding.tvLocation.text = "📍 $currentCity, South Africa"
        binding.tvTemperature.text = "${String.format("%.1f", weather.temperature)}°C"
        binding.tvCondition.text = weather.weather.firstOrNull()?.description?.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        } ?: "Unknown"
        binding.tvHumidity.text = "💧 ${getString(R.string.humidity)}: ${weather.humidity}%"
        binding.tvWind.text = "💨 ${getString(R.string.wind_speed)}: ${String.format("%.1f", weather.windSpeed)} km/h"
        binding.tvFeelsLike.text = "🌡️ ${getString(R.string.feels_like)}: ${String.format("%.1f", weather.feelsLike)}°C"
        binding.tvUVIndex.text = "☀️ ${getString(R.string.uv_index)}: ${String.format("%.1f", weather.uvIndex)}"

        binding.tvLastUpdated.text = "🕒 ${getString(R.string.last_updated)}: ${getCurrentTime()}"

        // Show data source
        binding.tvDataSource.text = "📡 Data Source: OpenWeatherMap"
        binding.tvDataSource.visibility = View.VISIBLE
    }

    private fun getCurrentTime(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    private fun setupNetworkMonitoring() {
        val connectivityManager = getSystemService(ConnectivityManager::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            connectivityManager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    Log.d(TAG, "Network available")
                    runOnUiThread {
                        updateApiStatus("✅ Network Connected", android.R.color.holo_green_light)
                        refreshWeatherData()
                    }
                }

                override fun onLost(network: android.net.Network) {
                    Log.w(TAG, "Network lost")
                    runOnUiThread {
                        updateApiStatus("📱 Offline Mode", android.R.color.holo_orange_light)
                    }
                }
            })
        }
    }

    private fun scheduleBackgroundSync() {
        try {
            val syncRequest = PeriodicWorkRequestBuilder<WeatherSyncWorker>(
                1, TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(this).enqueue(syncRequest)
            Log.d(TAG, "Background sync scheduled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule background sync: ${e.message}")
        }
    }

    private fun setupClickListeners() {
        binding.btnLocations.setOnClickListener {
            try {
                val intent = Intent(this, LocationsActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "Locations feature coming soon", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnForecast.setOnClickListener {
            try {
                val intent = Intent(this, ForecastActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "Forecast feature coming soon", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnAirQuality.setOnClickListener {
            try {
                val intent = Intent(this, AirQualityActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "Air Quality feature coming soon", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnSettings.setOnClickListener {
            try {
                val intent = Intent(this, SettingsActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                showSettingsNotAvailable()
            }
        }

        binding.btnSwitchCity.setOnClickListener {
            showCitySelectionDialog()
        }

        binding.btnRefresh.setOnClickListener {
            refreshWeatherData()
        }

        binding.btnLanguage.setOnClickListener {
            showLanguageSelectionDialog()
        }

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation()
        }
    }

    private fun showCitySelectionDialog() {
        val cities = repository.getAvailableCities()
        AlertDialog.Builder(this)
            .setTitle("Select City")
            .setItems(cities.toTypedArray()) { _, which ->
                currentCity = cities[which]
                Toast.makeText(this, "Switched to $currentCity", Toast.LENGTH_SHORT).show()
                setupWeatherData()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun refreshWeatherData() {
        lifecycleScope.launch {
            binding.btnRefresh.isEnabled = false
            binding.btnRefresh.text = "Refreshing..."
            binding.progressBar.visibility = View.VISIBLE
            updateApiStatus("🔄 Refreshing data...", android.R.color.holo_blue_light)

            val result = withContext(Dispatchers.IO) {
                repository.getWeather(currentCity)
            }

            binding.btnRefresh.isEnabled = true
            binding.btnRefresh.text = "🔄 Refresh"
            binding.progressBar.visibility = View.GONE

            when (result) {
                is WeatherResult.Success -> {
                    val weather = result.data.current
                    updateWeatherUI(weather)

                    val statusMessage = if (result.isOffline) {
                        "Data updated (fallback mode)"
                    } else {
                        "Live data updated successfully"
                    }

                    Toast.makeText(this@WeatherDetailActivity, statusMessage, Toast.LENGTH_SHORT).show()
                }
                is WeatherResult.Error -> {
                    Toast.makeText(this@WeatherDetailActivity,
                        "Refresh failed: ${result.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    Log.d(TAG, "Notification permission already granted")
                }
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    showNotificationPermissionRationale()
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    private fun showNotificationPermissionRationale() {
        AlertDialog.Builder(this)
            .setTitle("Weather Alerts")
            .setMessage("Enable notifications to receive important weather alerts about extreme temperatures, UV index, and wind conditions.")
            .setPositiveButton("Enable") { _, _ ->
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            .setNegativeButton("Later") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showLanguageSelectionDialog() {
        val languages = languageManager.getAvailableLanguages()
        val languageNames = languages.values.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Select Language")
            .setItems(languageNames) { _, which ->
                val selectedLanguage = languages.keys.elementAt(which)
                languageManager.setAppLanguage(selectedLanguage)
                Toast.makeText(this, "Language changed to ${languages[selectedLanguage]}", Toast.LENGTH_SHORT).show()
                recreate()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Logout") { _, _ ->
                logoutUser()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun showSettingsNotAvailable() {
        Toast.makeText(this, "Settings feature coming soon", Toast.LENGTH_SHORT).show()
    }

    private fun logoutUser() {
        Log.d(TAG, "Attempting to logout user")
        try {
            val currentUser = auth.currentUser
            val userEmail = currentUser?.email ?: "User"

            auth.signOut()

            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra("FROM_LOGOUT", true)
            }

            startActivity(intent)
            finish()

            Toast.makeText(this, "Goodbye, $userEmail! 👋", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Log.e(TAG, "Logout failed: ${e.message}", e)
            Toast.makeText(this, "Logout error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        setupWeatherData()
    }
}