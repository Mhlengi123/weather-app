package com.example.saweather

import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class ApiConfigTest {

    @Test
    fun testApiConfigConstants() {
        assertTrue(ApiConfig.USE_REAL_API)
        assertEquals("OPENWEATHERMAP", ApiConfig.API_PROVIDER)
        assertEquals(35.0, ApiConfig.HIGH_TEMP_THRESHOLD, 0.01)
        assertEquals(5.0, ApiConfig.LOW_TEMP_THRESHOLD, 0.01)
        assertEquals(8.0, ApiConfig.HIGH_UV_THRESHOLD, 0.01)
        assertEquals(30.0, ApiConfig.HIGH_WIND_THRESHOLD, 0.01)
        assertTrue(ApiConfig.CACHE_DURATION > 0)
        assertEquals(3, ApiConfig.API_RETRY_COUNT)
        assertEquals(30L, ApiConfig.API_TIMEOUT_SECONDS)
    }

    @Test
    fun testThresholdValuesAreReasonable() {
        assertTrue("High temp should be greater than low temp",
            ApiConfig.HIGH_TEMP_THRESHOLD > ApiConfig.LOW_TEMP_THRESHOLD)
        assertTrue("UV threshold should be positive",
            ApiConfig.HIGH_UV_THRESHOLD > 0)
        assertTrue("Wind threshold should be positive",
            ApiConfig.HIGH_WIND_THRESHOLD > 0)
    }

    @Test
    fun testCacheDurationIs30Minutes() {
        val expectedCacheDuration = 30 * 60 * 1000L // 30 minutes in milliseconds
        assertEquals(expectedCacheDuration, ApiConfig.CACHE_DURATION)
    }
}