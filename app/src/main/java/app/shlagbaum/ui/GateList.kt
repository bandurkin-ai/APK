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
    holdToCall: Boolean = false,
    holdMs: Int = HOLD_TO_CALL_MS,
    onHoldHint: () -> Unit = {},
    header: LazyListScope.() -> Unit = {},
    footer: LazyListScope.() -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    var local by remember { mutableStateOf(gates) }
    val listState = rememberLazyListState()
    val reorder = remember { ReorderState(listState) }
    val currentOnReorder by rememberUpdatedState(onReorder)
    val currentHold by rememberUpdatedState(holdToCall)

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
            // Ручка ⋮⋮ (28dp) стоит перед кнопкой меню (48dp) и отступом (4dp) справа; зону берём с запасом.
            val gesture = remember(gate.id) { Modifier.reorderDrag(reorder, gate.id, CARD_HANDLE_START_DP..CARD_ACTIONS_END_DP, longPressEnabled = { !currentHold }) }
            GateCard(
                gate = gate,
                canPin = canPin,
                onOpen = { onOpen(gate) },
                onEdit = { onEdit(gate) },
                onShare = { onShare(gate) },
                onPin = { onPin(gate) },
                onDelete = { onDelete(gate) },
                dragging = dragging,
                holdToCall = holdToCall,
                holdMs = holdMs,
                onHoldHint = onHoldHint,
                modifier = (if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                    .then(gesture)
                    .graphicsLayer { translationY = if (reorder.draggingKey == gate.id) reorder.offset else 0f },
            )
        }
        footer()
    }
}
