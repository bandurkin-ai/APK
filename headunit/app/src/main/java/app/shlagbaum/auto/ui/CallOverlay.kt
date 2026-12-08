package app.shlagbaum.auto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.shlagbaum.auto.CallPhase
import app.shlagbaum.auto.CallState
import kotlin.math.ceil

/** Полноэкранное состояние звонка: видно боковым зрением, одна огромная кнопка. */
@Composable
fun CallOverlay(state: CallState, onHangup: () -> Unit, onClose: () -> Unit, onDiagnostics: () -> Unit) {
    val color = when (state.phase) {
        CallPhase.Failed -> Danger
        CallPhase.Ended -> Accent
        else -> gateColor(state.gate.color)
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Bg0)
            .background(Brush.horizontalGradient(listOf(lerp(Bg0, color, 0.30f), Bg0)))
            // Перехватываем касания, чтобы под оверлеем ничего не нажималось.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
            .padding(horizontal = 40.dp, vertical = 28.dp),
    ) {
        val ring = min(maxHeight, maxWidth * 0.36f).coerceIn(180.dp, 420.dp)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(ring), contentAlignment = Alignment.Center) {
                when (state.phase) {
                    CallPhase.Connecting -> Dial(ring, color, Icons.Rounded.Call)
                    CallPhase.Ringing ->
                        if (state.autoMs > 0) Countdown(ring, color, state.autoMs) else Dial(ring, color, Icons.Rounded.Call)
                    CallPhase.Manual -> Dial(ring, color, Icons.Rounded.Dialpad)
                    CallPhase.Ended -> Dial(ring, color, Icons.Rounded.Check, filled = true)
                    CallPhase.Failed -> Dial(ring, color, Icons.Rounded.ErrorOutline)
                }
            }
            Spacer(Modifier.width(44.dp))
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Text(
                    when (state.phase) {
                        CallPhase.Connecting -> "СОЕДИНЯЮ"
                        CallPhase.Ringing -> "ОТКРЫВАЮ"
                        CallPhase.Manual -> "НАБОР ОТКРЫТ"
                        CallPhase.Ended -> "ГОТОВО"
                        CallPhase.Failed -> "НЕ ПОЛУЧИЛОСЬ"
                    },
                    color = color, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    state.gate.name,
                    color = TextMain, fontSize = 56.sp, lineHeight = 62.sp, fontWeight = FontWeight.ExtraBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    when (state.phase) {
                        CallPhase.Connecting -> "Передаю номер телефону…"
                        CallPhase.Ringing -> when {
                            state.autoMs > 0 -> "Звонок идёт через телефон. Трубка ляжет сама."
                            state.canHangup -> "Звонок идёт через телефон."
                            else -> "Звонок идёт. Завершите его в окне телефона."
                        }
                        CallPhase.Manual -> "Нажмите «Вызов» в окне телефона магнитолы."
                        CallPhase.Ended -> "Звонок завершён."
                        CallPhase.Failed -> "Проверьте, что смартфон подключён к магнитоле по Bluetooth."
                    },
                    color = TextMuted, fontSize = 24.sp, lineHeight = 32.sp,
                )
                if (state.method != null && state.phase == CallPhase.Ringing) {
                    Spacer(Modifier.height(4.dp))
                    Text("Способ: ${state.method.title}", color = TextMuted.copy(alpha = 0.7f), fontSize = 18.sp)
                }
                Spacer(Modifier.height(28.dp))
                when (state.phase) {
                    CallPhase.Connecting, CallPhase.Ended -> Spacer(Modifier.height(128.dp))
                    CallPhase.Ringing ->
                        if (state.canHangup) {
                            BigButton("Сбросить", onHangup, Modifier.fillMaxWidth(), Icons.Rounded.CallEnd, Danger, Color.White, height = 128.dp)
                        } else {
                            BigButton("Закрыть", onClose, Modifier.fillMaxWidth(), Icons.Rounded.Close, Surface2, TextMain, height = 128.dp)
                        }
                    CallPhase.Manual ->
                        BigButton("Закрыть", onClose, Modifier.fillMaxWidth(), Icons.Rounded.Close, Surface2, TextMain, height = 128.dp)
                    CallPhase.Failed -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        BigButton("Проверка", onDiagnostics, Modifier.weight(1f), Icons.Rounded.Tune, Surface2, TextMain, height = 128.dp)
                        BigButton("Закрыть", onClose, Modifier.weight(1f), Icons.Rounded.Close, Danger, Color.White, height = 128.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Dial(size: Dp, color: Color, icon: ImageVector, filled: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val w = this.size.minDimension * 0.07f
        if (filled) {
            drawCircle(color, radius = this.size.minDimension / 2 - w)
        } else {
            drawCircle(color.copy(alpha = 0.22f), radius = this.size.minDimension / 2 - w, style = Stroke(w))
        }
    }
    Icon(icon, contentDescription = null, tint = if (filled) Bg0 else color, modifier = Modifier.size(size * 0.44f))
}

/** Кольцо обратного отсчёта до автосброса. */
@Composable
private fun Countdown(size: Dp, color: Color, totalMs: Long) {
    val progress = remember(totalMs) { Animatable(1f) }
    LaunchedEffect(totalMs) {
        progress.animateTo(0f, tween(totalMs.toInt(), easing = LinearEasing))
    }
    Canvas(Modifier.size(size)) {
        val w = this.size.minDimension * 0.07f
        val inset = w
        val arc = Size(this.size.width - inset * 2, this.size.height - inset * 2)
        drawArc(color.copy(alpha = 0.18f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
        drawArc(color, -90f, 360f * progress.value, false, Offset(inset, inset), arc, style = Stroke(w, cap = StrokeCap.Round))
    }
    val left = ceil(progress.value * totalMs / 1000f).toInt().coerceAtLeast(0)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$left", color = TextMain, fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.ExtraBold)
        Text("сек", color = TextMuted, fontSize = (size.value * 0.08f).sp, fontWeight = FontWeight.Medium)
    }
}
