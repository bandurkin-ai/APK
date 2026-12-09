package app.shlagbaum.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import app.shlagbaum.data.Gate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h900dp-xhdpi")
class HoldToCallTest {
    @get:Rule val rule = createComposeRule()

    private val gates = listOf("a", "b", "c").map { Gate(id = it, name = "Gate ${it.uppercase()}", phone = "+79000000000") }
    private val opened = mutableListOf<String>()
    private var hints = 0
    private var reordered: List<String>? = null

    private fun setList(hold: Boolean, holdMs: Int = HOLD_TO_CALL_MS) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            ShlagbaumTheme {
                GateList(
                    gates = gates,
                    contentPadding = PaddingValues(16.dp),
                    canPin = false,
                    onOpen = { opened += it.id },
                    onEdit = {}, onShare = {}, onPin = {}, onDelete = {},
                    onReorder = { reordered = it },
                    holdToCall = hold,
                    holdMs = holdMs,
                    onHoldHint = { hints++ },
                )
            }
        }
        rule.mainClock.advanceTimeBy(100)
    }

    @Test
    fun quickTapOnlyShowsHint() {
        setList(hold = true)
        val card = rule.onNodeWithText("Gate A")
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(200)
        card.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(4000)
        assertEquals(emptyList<String>(), opened)
        assertEquals(1, hints)
    }

    @Test
    fun releaseBeforeThreeSecondsDoesNotCall() {
        setList(hold = true)
        val card = rule.onNodeWithText("Gate A")
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(2500)
        card.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(4000)
        assertEquals(emptyList<String>(), opened)
        assertEquals(0, hints)
    }

    @Test
    fun holdThreeSecondsCallsOnce() {
        setList(hold = true)
        val card = rule.onNodeWithText("Gate B")
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(3200)
        assertEquals(listOf("b"), opened)
        card.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(listOf("b"), opened)
    }

    @Test
    fun secondHoldRightAfterFirstStillFires() {
        setList(hold = true)
        val card = rule.onNodeWithText("Gate A")
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(3200)
        card.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(150)
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(3200)
        card.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("a", "a"), opened)
    }

    @Test
    fun handleStillReordersInHoldMode() {
        setList(hold = true)
        val handle = rule.onAllNodesWithContentDescription("Перетащить", useUnmergedTree = true)[0]
        handle.performTouchInput { down(center) }
        repeat(40) {
            handle.performTouchInput { moveBy(Offset(0f, 25f)) }
            rule.mainClock.advanceTimeBy(16)
        }
        handle.performTouchInput { up() }
        rule.mainClock.advanceTimeBy(5000)
        assertEquals(listOf("b", "c", "a"), reordered)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun tapCallsImmediatelyWhenHoldDisabled() {
        setList(hold = false)
        val card = rule.onNodeWithText("Gate C")
        card.performTouchInput { down(center); up() }
        rule.mainClock.advanceTimeBy(500)
        assertEquals(listOf("c"), opened)
    }

    @Test
    fun customHoldDurationIsRespected() {
        setList(hold = true, holdMs = 1500)
        val card = rule.onNodeWithText("Gate A")
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1300)
        assertEquals(emptyList<String>(), opened)
        rule.mainClock.advanceTimeBy(300)
        assertEquals(listOf("a"), opened)
        card.performTouchInput { up() }
    }

    @Test
    fun defaultHoldFiresAtThreeSecondsNotLater() {
        setList(hold = true)
        val card = rule.onNodeWithText("Gate C")
        card.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(2850)
        assertEquals(emptyList<String>(), opened)
        rule.mainClock.advanceTimeBy(250)
        assertEquals(listOf("c"), opened)
        card.performTouchInput { up() }
    }

    @Test
    fun durationWords() {
        assertEquals("1 секунду", holdDuration(1000))
        assertEquals("1,5 секунды", holdDuration(1500))
        assertEquals("3 секунды", holdDuration(3000))
        assertEquals("4,5 секунды", holdDuration(4500))
        assertEquals("5 секунд", holdDuration(5000))
    }
}
