package app.shlagbaum.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
class ReorderTest {
    @get:Rule val rule = createComposeRule()

    private val gates = listOf("a", "b", "c").map { Gate(id = it, name = "Gate ${it.uppercase()}", phone = "+79000000000") }

    private fun setList(onReorder: (List<String>) -> Unit) {
        rule.setContent {
            ShlagbaumTheme {
                GateList(
                    gates = gates,
                    contentPadding = PaddingValues(16.dp),
                    canPin = false,
                    onOpen = {}, onEdit = {}, onShare = {}, onPin = {}, onDelete = {},
                    onReorder = onReorder,
                )
            }
        }
    }

    @Test
    fun handleDragMovesFirstCardToEnd() {
        var result: List<String>? = null
        setList { result = it }
        val node = rule.onAllNodesWithContentDescription("Перетащить", useUnmergedTree = true)[0]
        node.performTouchInput { down(center) }
        repeat(40) {
            node.performTouchInput { moveBy(Offset(0f, 25f)) }
            rule.waitForIdle()
        }
        node.performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf("b", "c", "a"), result)
    }

    @Test
    fun longPressDragMovesLastCardToTop() {
        var result: List<String>? = null
        setList { result = it }
        val node = rule.onNodeWithText("Gate C")
        node.performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1000)
        node.performTouchInput { advanceEventTime(1000) }
        repeat(40) {
            node.performTouchInput { moveBy(Offset(0f, -25f)) }
            rule.waitForIdle()
        }
        node.performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf("c", "a", "b"), result)
    }

    @Test
    fun smallMoveKeepsOrder() {
        var result: List<String>? = null
        setList { result = it }
        rule.onAllNodesWithContentDescription("Перетащить", useUnmergedTree = true)[1].performTouchInput {
            down(center)
            repeat(3) { moveBy(Offset(0f, 10f)) }
            up()
        }
        rule.waitForIdle()
        assertEquals(null, result)
    }
}
