package com.example.saweather

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.*

class LanguageManager(private val context: Context) {
    private val sharedPref: SharedPreferences = context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)

    companion object {
        private const val LANGUAGE_KEY = "app_language"
        private const val DEFAULT_LANGUAGE = "en"
    }

    fun setAppLanguage(languageCode: String) {
        val validLanguageCode = when (languageCode) {
            "en", "af", "zu" -> languageCode
            else -> DEFAULT_LANGUAGE
        }

        sharedPref.edit().putString(LANGUAGE_KEY, validLanguageCode).apply()
        updateAppLanguage(validLanguageCode)
    }

    private fun updateAppLanguage(languageCode: String) {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val resources = context.resources
        val configuration = Configuration(resources.configuration)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            configuration.setLocales(LocaleList(locale))

            // Also update for Android 10+ to ensure complete language change
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                configuration.setLocales(LocaleList(locale))
            }
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
        }

        @Suppress("DEPRECATION")
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }

    // Helper function to wrap context with new locale
    fun wrapContext(newContext: Context, languageCode: String): ContextWrapper {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)

        val resources = newContext.resources
        val configuration = Configuration(resources.configuration)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            configuration.setLocales(LocaleList(locale))
            ContextWrapper(newContext.createConfigurationContext(configuration))
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
            @Suppress("DEPRECATION")
            resources.updateConfiguration(configuration, resources.displayMetrics)
            ContextWrapper(newContext)
        }
    }

    fun getCurrentLanguage(): String {
        return sharedPref.getString(LANGUAGE_KEY, DEFAULT_LANGUAGE) ?: DEFAULT_LANGUAGE
    }

    fun getCurrentLocale(): Locale {
        return Locale(getCurrentLanguage())
    }

    fun getAvailableLanguages(): Map<String, String> {
        return mapOf(
            "en" to "English",
            "af" to "Afrikaans",
            "zu" to "Zulu"
        )
    }

    // Apply language when app starts
    fun applySavedLanguage() {
        val savedLanguage = getCurrentLanguage()
        updateAppLanguage(savedLanguage)
    }

    // Create context with current language
    fun createLocalizedContext(): Context {
        return wrapContext(context, getCurrentLanguage())
    }

    // Check if language is RTL (simplified version)
    fun isRTL(): Boolean {
        // For now, return false since none of our languages (en, af, zu) are RTL
        return false
    }

    // Clear language preference (reset to default)
    fun clearLanguagePreference() {
        sharedPref.edit().remove(LANGUAGE_KEY).apply()
        updateAppLanguage(DEFAULT_LANGUAGE)
    }

    // Get display name of current language
    fun getCurrentLanguageDisplayName(): String {
        return when (getCurrentLanguage()) {
            "en" -> "English"
            "af" -> "Afrikaans"
            "zu" -> "Zulu"
            else -> "English"
        }
    }

    // Check if language change is needed
    fun isLanguageChangeNeeded(newLanguageCode: String): Boolean {
        return getCurrentLanguage() != newLanguageCode
    }

    // Force update configuration for a specific context
    fun updateConfiguration(context: Context) {
        val locale = getCurrentLocale()
        val resources = context.resources
        val configuration = Configuration(resources.configuration)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            configuration.setLocales(LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
        }

        @Suppress("DEPRECATION")
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }

    // Get resource with current locale
    fun getLocalizedResources(): Resources {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(getCurrentLocale())
        return context.createConfigurationContext(configuration).resources
    }

    // Get supported locales
    fun getSupportedLocales(): List<Locale> {
        return listOf(
            Locale("en"), // English
            Locale("af"), // Afrikaans
            Locale("zu")  // Zulu
        )
    }

    // Validate language code
    fun isValidLanguageCode(languageCode: String): Boolean {
        return languageCode in setOf("en", "af", "zu")
    }

    // Get language code from locale
    fun getLanguageCodeFromLocale(locale: Locale): String {
        return when (locale.language) {
            "af" -> "af"
            "zu" -> "zu"
            else -> "en"
        }
    }

    // Set language from locale object
    fun setAppLanguageFromLocale(locale: Locale) {
        setAppLanguage(getLanguageCodeFromLocale(locale))
    }

    // Check if the current language is different from system language
    fun isUsingCustomLanguage(): Boolean {
        val systemLanguage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.resources.configuration.locales[0]?.language
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale.language
        }
        return getCurrentLanguage() != systemLanguage
    }

    // Reset to system language
    fun resetToSystemLanguage() {
        val systemLanguage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.resources.configuration.locales[0]?.language ?: DEFAULT_LANGUAGE
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale.language
        }

        val validSystemLanguage = if (isValidLanguageCode(systemLanguage)) {
            systemLanguage
        } else {
            DEFAULT_LANGUAGE
        }

        setAppLanguage(validSystemLanguage)
    }
}