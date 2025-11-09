package com.example.saweather

import org.junit.Test
import org.junit.Assert.*

class SimpleTest {

    @Test
    fun testBasicMath() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testStringOperations() {
        val name = "Weather"
        assertEquals("Weather", name)
        assertTrue(name.length == 7)
    }

    @Test
    fun testBooleanLogic() {
        assertTrue(true)
        assertFalse(false)
    }
}