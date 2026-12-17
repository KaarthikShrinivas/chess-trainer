package com.chesstrainer.app.feature.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClockDisplayTest {

    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("3:00", formatClock(180_000))
        assertEquals("10:05", formatClock(605_400))
        assertEquals("0:20", formatClock(20_000))
    }

    @Test
    fun showsTenthsWhenLowAndNeverNegative() {
        assertEquals("0:19.9", formatClock(19_999))
        assertEquals("0:05.3", formatClock(5_350))
        assertEquals("0:00.0", formatClock(-50))
    }

    @Test
    fun marksLowTime() {
        assertTrue(clockDisplay(19_000, isRunning = true).isLow)
        assertFalse(clockDisplay(60_000, isRunning = true).isLow)
    }
}
