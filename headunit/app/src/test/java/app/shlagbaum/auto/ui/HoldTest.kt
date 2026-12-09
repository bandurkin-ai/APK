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

    @Test fun settingsDefaultsAndRange() {
        assertEquals(AppSettings.HOLD_MS, AppSettings().holdMs)
        assertEquals(1000L, AppSettings.HOLD_MIN_MS)
        assertEquals(5000L, AppSettings.HOLD_MAX_MS)
        assertEquals(500L, AppSettings.HOLD_STEP_MS)
        assertTrue(AppSettings.HOLD_MS in AppSettings.HOLD_MIN_MS..AppSettings.HOLD_MAX_MS)
        assertEquals(0L, (AppSettings.HOLD_MAX_MS - AppSettings.HOLD_MIN_MS) % AppSettings.HOLD_STEP_MS)
        assertEquals(0L, (AppSettings.HOLD_MS - AppSettings.HOLD_MIN_MS) % AppSettings.HOLD_STEP_MS)
    }

    @Test fun levelsCoverEveryStep() {
        assertEquals(9, HOLD_LEVELS)
    }

    @Test fun levelFromDuration() {
        assertEquals(1, holdLevel(1000))
        assertEquals(2, holdLevel(1500))
        assertEquals(4, holdLevel(2500))
        assertEquals(5, holdLevel(3000))
        assertEquals(9, holdLevel(5000))
        assertEquals(5, holdLevel(AppSettings.HOLD_MS))
    }

    @Test fun levelOutOfRangeIsCoerced() {
        assertEquals(1, holdLevel(0))
        assertEquals(1, holdLevel(500))
        assertEquals(1, holdLevel(-3000))
        assertEquals(9, holdLevel(5500))
        assertEquals(9, holdLevel(60_000))
    }

    @Test fun customDurationProgress() {
        assertEquals(0.5f, holdProgress(750, 1500), 0.0001f)
        assertEquals(0.5f, holdProgress(2500, 5000), 0.0001f)
        assertFalse(holdCompleted(4999, 5000))
        assertTrue(holdCompleted(1500, 1500))
    }
}
