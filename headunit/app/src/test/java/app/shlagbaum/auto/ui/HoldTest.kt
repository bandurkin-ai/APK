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
}
