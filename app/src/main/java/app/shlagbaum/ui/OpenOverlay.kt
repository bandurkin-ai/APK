package app.shlagbaum.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.shlagbaum.OpenPhase
import app.shlagbaum.OpenState
import app.shlagbaum.data.Phone
import kotlinx.coroutines.delay

private val Amber = Color(0xFFF59E0B)

/** Полноэкранная анимация «Звоним… → Готово!» с поднимающимся шлагбаумом. */
@Composable
fun OpenOverlay(state: OpenState, fallbackMs: Long, onDone: () -> Unit, onClose: () -> Unit) {
    val color = gateColor(state.gate.color)
    val done = state.phase == OpenPhase.Done

    val raise by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessVeryLow),
        label = "raise",
    )
    val t = rememberInfiniteTransition(label = "overlay")
    val blink by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "blink")
    val ring by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "ring")

    LaunchedEffect(state.phase, state.startedAt) {
        if (!done) {
            delay(fallbackMs)
            onDone()
        } else {
            delay(3200)
            onClose()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Bg0.copy(alpha = 0.95f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (done) onClose()
            }
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Box(
                Modifier
                    .size(320.dp)
                    .drawBehind {
                        val r = size.minDimension / 2
                        if (!done) {
                            for (k in 0..2) {
                                val p = (ring + k / 3f) % 1f
                                drawCircle(
                                    color = color.copy(alpha = (1f - p) * 0.35f),
                                    radius = r * (0.35f + 0.65f * p),
                                    style = Stroke(width = 3.dp.toPx()),
                                )
                            }
                        } else {
                            drawCircle(
                                Brush.radialGradient(listOf(Accent.copy(alpha = 0.28f * raise.coerceIn(0f, 1f)), Color.Transparent)),
                                radius = r,
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Barrier(
                    raise = raise,
                    lamp = if (done) Accent else Amber,
                    lampGlow = if (done) 1f else blink,
                    // Поднятый шлагбаум смещаем, чтобы стойка оказалась по центру.
                    modifier = Modifier.size(260.dp, 220.dp).graphicsLayer { translationX = 88.dp.toPx() * raise.coerceIn(0f, 1.2f) },
                )
            }
            Spacer(Modifier.height(8.dp))
            AnimatedContent(
                targetState = done,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
                label = "text",
            ) { isDone ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isDone) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Accent, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Готово!", style = MaterialTheme.typography.displaySmall, color = TextMain)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "«${state.gate.name}» открывается.\nСчастливого пути!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text("Звоним…", style = MaterialTheme.typography.displaySmall, color = TextMain)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${state.gate.name}\n${Phone.format(state.gate.phone)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            TextButton(onClick = onClose) { Text(if (done) "Закрыть" else "Скрыть", color = TextMuted) }
        }
    }
}
