package com.example.saweather

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.yourteam.saweather.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var repository: EnhancedWeatherRepository
    private lateinit var languageManager: LanguageManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = EnhancedWeatherRepository(this)
        languageManager = LanguageManager(this)

        setupUI()
        loadCurrentSettings()
    }

    private fun setupUI() {
        binding.btnSaveSettings.setOnClickListener {
            saveSettings()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun loadCurrentSettings() {
        lifecycleScope.launch {
            // Load notification preferences
            val notificationsEnabled = repository.getUserPreference("notifications_enabled", "true")
            binding.switchNotifications.isChecked = notificationsEnabled.toBoolean()
        }
    }

    private fun saveSettings() {
        lifecycleScope.launch {
            try {
                // Save notification preferences
                repository.setUserPreference(
                    "notifications_enabled",
                    binding.switchNotifications.isChecked.toString()
                )

                Toast.makeText(this@SettingsActivity,
                    "Settings saved successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@SettingsActivity,
                    "Error saving settings", Toast.LENGTH_SHORT).show()
            }
        }
    }
}