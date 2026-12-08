package app.shlagbaum.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Перетаскивание карточек в LazyColumn за «ручку».
 * [canMoveTo] — можно ли поставить элемент на место элемента с этим ключом.
 */
class ReorderState(
    private val listState: LazyListState,
    private val canMoveTo: (Any) -> Boolean,
    private val onMove: (fromKey: Any, toKey: Any) -> Unit,
    private val onDrop: () -> Unit,
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(key: Any) {
        draggingKey = key
        offset = 0f
    }

    fun drag(dy: Float) {
        val key = draggingKey ?: return
        offset += dy
        val items = listState.layoutInfo.visibleItemsInfo
        val current = items.firstOrNull { it.key == key } ?: return
        val center = current.offset + offset + current.size / 2f
        val target = items.firstOrNull {
            it.key != key && canMoveTo(it.key) && center > it.offset && center < it.offset + it.size
        } ?: return
        // Перескочили через соседа: меняем местами и компенсируем сдвиг.
        val passed = if (target.index > current.index) center > target.offset + target.size / 2f
        else center < target.offset + target.size / 2f
        if (!passed) return
        onMove(key, target.key)
        offset -= (target.offset - current.offset).toFloat()
    }

    fun end() {
        if (draggingKey != null) onDrop()
        draggingKey = null
        offset = 0f
    }
}

fun Modifier.reorderHandle(state: ReorderState, key: Any): Modifier = pointerInput(key) {
    detectDragGestures(
        onDragStart = { state.start(key) },
        onDrag = { change, amount ->
            change.consume()
            state.drag(amount.y)
        },
        onDragEnd = { state.end() },
        onDragCancel = { state.end() },
    )
}
