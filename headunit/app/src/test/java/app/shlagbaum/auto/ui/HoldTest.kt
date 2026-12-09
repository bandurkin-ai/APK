package app.shlagbaum.auto.ui

import app.shlagbaum.auto.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldTest {
    private val total = AppSettings.HOLD_MS

    @Test fun holdIsThreeSeconds() {
        assertEquals(3000L, total)
    }

    @Test fun progressGrowsLinearlyAndIsClamped() {
        assertEquals(0f, holdProgress(0), 0f)
        assertEquals(0.5f, holdProgress(total / 2), 0.0001f)
        assertEquals(1f, holdProgress(total), 0f)
        assertEquals(1f, holdProgress(total * 2), 0f)
        assertEquals(0f, holdProgress(-500), 0f)
    }

    @Test fun completesOnlyAtFullHold() {
        assertFalse(holdCompleted(0))
        assertFalse(holdCompleted(total / 2))
        assertFalse(holdCompleted(total - 1))
        assertTrue(holdCompleted(total))
        assertTrue(holdCompleted(total + 1000))
        assertFalse(holdCompleted(-1))
    }

    @Test fun customDuration() {
        assertEquals(0.25f, holdProgress(250, 1000), 0.0001f)
        assertTrue(holdCompleted(1000, 1000))
    }

    @Test fun secondsLeftRoundUp() {
        assertEquals(3, holdSecondsLeft(0))
        assertEquals(3, holdSecondsLeft(-100))
        assertEquals(2, holdSecondsLeft(1000))
        assertEquals(2, holdSecondsLeft(1500))
        assertEquals(1, holdSecondsLeft(2999))
        assertEquals(0, holdSecondsLeft(total))
        assertEquals(0, holdSecondsLeft(total + 5000))
    }

    @Test fun settingsDefaultsAndRange() {
        assertEquals(AppSettings.HOLD_MS, AppSettings().holdMs)
        assertEquals(1000L, AppSettings.HOLD_MIN_MS)
        assertEquals(5000L, AppSettings.HOLD_MAX_MS)
        assertEquals(500L, AppSettings.HOLD_STEP_MS)
        assertTrue(AppSettings.HOLD_MS in AppSettings.HOLD_MIN_MS..AppSettings.HOLD_MAX_MS)
        assertEquals(0L, (AppSettings.HOLD_MAX_MS - AppSettings.HOLD_MIN_MS) % AppSettings.HOLD_STEP_MS)
        assertEquals(0L, (AppSettings.HOLD_MS - AppSettings.HOLD_MIN_MS) % AppSettings.HOLD_STEP_MS)
    }

    @Test fun labelUsesDecimalComma() {
        assertEquals("1 сек", holdLabel(1000))
        assertEquals("2,5 сек", holdLabel(2500))
        assertEquals("3 сек", holdLabel(3000))
        assertEquals("5 сек", holdLabel(5000))
        assertEquals("1,5 сек", holdLabel(1500))
    }

    @Test fun customDurationProgressAndSecondsLeft() {
        assertEquals(0.5f, holdProgress(750, 1500), 0.0001f)
        assertEquals(0.5f, holdProgress(2500, 5000), 0.0001f)
        assertFalse(holdCompleted(4999, 5000))
        assertTrue(holdCompleted(1500, 1500))
        assertEquals(5, holdSecondsLeft(0, 5000))
        assertEquals(3, holdSecondsLeft(0, 2500))
        assertEquals(2, holdSecondsLeft(1000, 2500))
        assertEquals(1, holdSecondsLeft(0, 1000))
        assertEquals(1, holdSecondsLeft(500, 1000))
        assertEquals(0, holdSecondsLeft(1000, 1000))
    }
}
