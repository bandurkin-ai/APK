package app.shlagbaum.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Перетаскивание карточек в LazyColumn.
 * Колбэки читаются через свойства, поэтому объект можно создать один раз и не пересоздавать жесты.
 */
class ReorderState(private val listState: LazyListState) {
    var canMoveTo: (Any) -> Boolean = { true }
    var onMove: (fromKey: Any, toKey: Any) -> Unit = { _, _ -> }
    var onDrop: () -> Unit = {}
    var onStart: () -> Unit = {}

    var draggingKey by mutableStateOf<Any?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(key: Any) {
        draggingKey = key
        offset = 0f
        onStart()
    }

    fun drag(dy: Float) {
        val key = draggingKey ?: return
        offset += dy
        val items = listState.layoutInfo.visibleItemsInfo
        val current = items.firstOrNull { it.key == key } ?: return
        val top = current.offset + offset
        val bottom = top + current.size
        val target = if (offset > 0) {
            items.firstOrNull { it.index > current.index && canMoveTo(it.key) && bottom > it.offset + it.size / 2f }
                ?.let { first -> items.lastOrNull { it.index > current.index && canMoveTo(it.key) && bottom > it.offset + it.size / 2f } ?: first }
        } else {
            items.lastOrNull { it.index < current.index && canMoveTo(it.key) && top < it.offset + it.size / 2f }
                ?.let { first -> items.firstOrNull { it.index < current.index && canMoveTo(it.key) && top < it.offset + it.size / 2f } ?: first }
        } ?: return
        val oldOffset = current.offset
        onMove(key, target.key)
        // После перестановки элемент встанет на место цели: компенсируем, чтобы он не прыгал под пальцем.
        val newOffset = if (target.index > current.index) target.offset + target.size - current.size else target.offset
        offset -= (newOffset - oldOffset).toFloat()
    }

    fun end() {
        if (draggingKey != null) onDrop()
        draggingKey = null
        offset = 0f
    }
}

private class DragTracker {
    var coords: LayoutCoordinates? = null
    var lastY = 0f
    fun rootY(local: Offset): Float =
        coords?.takeIf { it.isAttached }?.localToRoot(local)?.y ?: local.y
}

/**
 * Жест перетаскивания. Позиция пальца считается в координатах экрана,
 * потому что сама карточка сдвигается под пальцем.
 */
private fun Modifier.reorderGesture(state: ReorderState, key: Any, afterLongPress: Boolean): Modifier {
    val t = DragTracker()
    val onStart: (Offset) -> Unit = { pos ->
        t.lastY = t.rootY(pos)
        state.start(key)
    }
    val onDrag: (PointerInputChange, Offset) -> Unit = { change, _ ->
        change.consume()
        val y = t.rootY(change.position)
        state.drag(y - t.lastY)
        t.lastY = y
    }
    return onGloballyPositioned { t.coords = it }.pointerInput(state, key) {
        if (afterLongPress) {
            detectDragGesturesAfterLongPress(onDragStart = onStart, onDrag = onDrag, onDragEnd = state::end, onDragCancel = state::end)
        } else {
            detectDragGestures(onDragStart = onStart, onDrag = onDrag, onDragEnd = state::end, onDragCancel = state::end)
        }
    }
}

/** Мгновенное перетаскивание за «ручку». */
fun Modifier.reorderHandle(state: ReorderState, key: Any): Modifier = reorderGesture(state, key, afterLongPress = false)

/** Перетаскивание по долгому нажатию на всю карточку. */
fun Modifier.reorderLongPress(state: ReorderState, key: Any): Modifier = reorderGesture(state, key, afterLongPress = true)
