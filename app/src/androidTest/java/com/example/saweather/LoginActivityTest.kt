package com.example.saweather

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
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
class LoginActivityTest {

    private lateinit var activityScenario: ActivityScenario<LoginActivity>

    @Before
    fun setup() {
        activityScenario = ActivityScenario.launch(LoginActivity::class.java)
    }

    @After
    fun tearDown() {
        activityScenario.close()
    }

    @Test
    fun testLoginScreenDisplaysAllRequiredElements() {
        // Verify all required UI elements are present
        onView(withId(R.id.etEmail)).check(matches(isDisplayed()))
        onView(withId(R.id.etPassword)).check(matches(isDisplayed()))
        onView(withId(R.id.btnLogin)).check(matches(isDisplayed()))
        onView(withId(R.id.btnRegister)).check(matches(isDisplayed()))
        onView(withId(R.id.btnGoogleSignIn)).check(matches(isDisplayed()))
    }

    @Test
    fun testEmailFieldAcceptsInput() {
        val testEmail = "test@example.com"

        onView(withId(R.id.etEmail))
            .perform(typeText(testEmail), closeSoftKeyboard())
            .check(matches(withText(testEmail)))
    }

    @Test
    fun testPasswordFieldAcceptsInput() {
        val testPassword = "password123"

        onView(withId(R.id.etPassword))
            .perform(typeText(testPassword), closeSoftKeyboard())
            .check(matches(withText(testPassword)))
    }

    @Test
    fun testLoginButtonIsEnabled() {
        onView(withId(R.id.btnLogin))
            .check(matches(isEnabled()))
    }

    @Test
    fun testRegisterButtonIsEnabled() {
        onView(withId(R.id.btnRegister))
            .check(matches(isEnabled()))
    }

    @Test
    fun testInputFieldsAreEmptyInitially() {
        onView(withId(R.id.etEmail)).check(matches(withText("")))
        onView(withId(R.id.etPassword)).check(matches(withText("")))
    }
}