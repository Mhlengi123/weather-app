package com.example.saweather

import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mockito.*
import org.mockito.kotlin.mock

class EnhancedWeatherRepositoryTest {

    private lateinit var repository: EnhancedWeatherRepository
    private val mockContext: android.content.Context = mock()

    @Before
    fun setup() {
        repository = EnhancedWeatherRepository(mockContext)
    }

    @Test
    fun testGetAvailableCities() {
        val cities = repository.getAvailableCities()

        assertTrue("Should contain Durban", cities.contains("Durban"))
        assertTrue("Should contain Johannesburg", cities.contains("Johannesburg"))
        assertTrue("Should contain Cape Town", cities.contains("Cape Town"))
        assertTrue("Should contain Pretoria", cities.contains("Pretoria"))
        assertTrue("Should contain Port Elizabeth", cities.contains("Port Elizabeth"))
        assertTrue("Should contain Bloemfontein", cities.contains("Bloemfontein"))
        assertEquals("Should have 6 cities", 6, cities.size)
    }

    @Test
    fun testCalculateUVIndexClearSkyHighTemp() {
        val uvIndex = repository.calculateUVIndex(800, 35.0)
        assertEquals("High temp clear sky should have high UV", 8.0, uvIndex, 0.01)
    }

    @Test
    fun testCalculateUVIndexRainy() {
        val uvIndex = repository.calculateUVIndex(500, 25.0)
        assertEquals("Rainy weather should have low UV", 1.0, uvIndex, 0.01)
    }

    @Test
    fun testCalculateUVIndexSnow() {
        val uvIndex = repository.calculateUVIndex(600, -5.0)
        assertEquals("Snow weather should have medium UV", 2.0, uvIndex, 0.01)
    }

    @Test
    fun testCalculateUVIndexUnknown() {
        val uvIndex = repository.calculateUVIndex(999, 20.0)
        assertEquals("Unknown weather should have default UV", 3.0, uvIndex, 0.01)
    }

    @Test
    fun testGetDayName() {
        val dayName = repository.getDayName(0)
        assertNotNull("Day name should not be null", dayName)
        assertTrue("Day name should not be empty", dayName.isNotEmpty())
    }

    @Test
    fun testGetDayNameForFutureDays() {
        val today = repository.getDayName(0)
        val tomorrow = repository.getDayName(1)

        assertNotNull("Today should not be null", today)
        assertNotNull("Tomorrow should not be null", tomorrow)
    }
}