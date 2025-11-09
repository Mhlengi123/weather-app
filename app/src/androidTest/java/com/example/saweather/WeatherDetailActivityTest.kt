package com.example.saweather

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class WeatherDetailActivityTest {

    private lateinit var activityScenario: ActivityScenario<WeatherDetailActivity>

    @Before
    fun setup() {
        activityScenario = ActivityScenario.launch(WeatherDetailActivity::class.java)
    }

    @After
    fun tearDown() {
        activityScenario.close()
    }

    @Test
    fun testActivityLaunchesAndDisplaysBasicUI() {
        // Verify main UI elements are displayed
        onView(withId(R.id.tvLocation)).check(matches(isDisplayed()))
        onView(withId(R.id.tvTemperature)).check(matches(isDisplayed()))
        onView(withId(R.id.tvCondition)).check(matches(isDisplayed()))
    }

    @Test
    fun testRefreshButtonVisibleAndClickable() {
        onView(withId(R.id.btnRefresh))
            .check(matches(isDisplayed()))
            .check(matches(isClickable()))
    }

    @Test
    fun testNavigationButtonsVisible() {
        onView(withId(R.id.btnLocations)).check(matches(isDisplayed()))
        onView(withId(R.id.btnForecast)).check(matches(isDisplayed()))
        onView(withId(R.id.btnSettings)).check(matches(isDisplayed()))
    }

    @Test
    fun testUserInfoDisplayed() {
        onView(withId(R.id.tvUserEmail)).check(matches(isDisplayed()))
    }

    @Test
    fun testWeatherDetailsDisplayed() {
        onView(withId(R.id.tvHumidity)).check(matches(isDisplayed()))
        onView(withId(R.id.tvWind)).check(matches(isDisplayed()))
        onView(withId(R.id.tvFeelsLike)).check(matches(isDisplayed()))
    }
}