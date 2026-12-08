package app.shlagbaum.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.shlagbaum.data.Gate

/** Список карточек с перетаскиванием (долгое нажатие или ручка ⋮⋮). */
@Composable
fun GateList(
    gates: List<Gate>,
    contentPadding: PaddingValues,
    canPin: Boolean,
    onOpen: (Gate) -> Unit,
    onEdit: (Gate) -> Unit,
    onShare: (Gate) -> Unit,
    onPin: (Gate) -> Unit,
    onDelete: (Gate) -> Unit,
    onReorder: (List<String>) -> Unit,
    header: LazyListScope.() -> Unit = {},
    footer: LazyListScope.() -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    var local by remember { mutableStateOf(gates) }
    val listState = rememberLazyListState()
    val reorder = remember { ReorderState(listState) }
    val currentOnReorder by rememberUpdatedState(onReorder)

    reorder.canMoveTo = { key -> local.any { it.id == key } }
    reorder.onStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    reorder.onMove = { from, to ->
        val list = local.toMutableList()
        val i = list.indexOfFirst { it.id == from }
        val j = list.indexOfFirst { it.id == to }
        if (i >= 0 && j >= 0) {
            list.add(j, list.removeAt(i))
            local = list
        }
    }
    reorder.onDrop = {
        if (local.map { it.id } != gates.map { it.id }) currentOnReorder(local.map { it.id })
    }
    LaunchedEffect(gates) { if (reorder.draggingKey == null) local = gates }
    val shown = if (reorder.draggingKey == null && local.map { it.id }.toSet() != gates.map { it.id }.toSet()) gates else local

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        header()
        items(shown, key = { it.id }) { gate ->
            val dragging = reorder.draggingKey == gate.id
            val handle = remember(gate.id) { Modifier.reorderHandle(reorder, gate.id) }
            val longPress = remember(gate.id) { Modifier.reorderLongPress(reorder, gate.id) }
            GateCard(
                gate = gate,
                canPin = canPin,
                onOpen = { onOpen(gate) },
                onEdit = { onEdit(gate) },
                onShare = { onShare(gate) },
                onPin = { onPin(gate) },
                onDelete = { onDelete(gate) },
                dragging = dragging,
                dragHandle = handle,
                modifier = (if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                    .then(longPress)
                    .graphicsLayer { translationY = if (reorder.draggingKey == gate.id) reorder.offset else 0f },
            )
        }
        footer()
    }
}
