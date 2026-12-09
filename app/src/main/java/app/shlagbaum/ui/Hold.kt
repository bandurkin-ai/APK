package app.shlagbaum.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Сколько держать карточку, чтобы позвонить. */
const val HOLD_TO_CALL_MS = 3000

/** Короче этого отпустили — считаем, что человек просто нажал, и подсказываем держать. */
private const val TAP_HINT_MS = 600L

/**
 * Звонок по удержанию: пока палец на карточке, [progress] плавно растёт 0→1 за [holdMs],
 * на 1 вызывается [onFire]. Отпустили раньше или начали прокрутку — заливка откатывается.
 * Касания в правых [ignoreEndDp] (ручка ⋮⋮ и меню) не учитываются.
 * Колбэки читаются через лямбды, чтобы жест не перезапускался при перерисовке.
 */
fun Modifier.holdToCall(
    progress: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    holdMs: Int = HOLD_TO_CALL_MS,
    ignoreEndDp: Float = 92f,
    onStart: () -> Unit,
    onFire: () -> Unit,
    onTooShort: () -> Unit,
): Modifier = pointerInput(progress, scope, holdMs) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val fromEnd = (size.width - down.position.x).toDp().value
        if (fromEnd < ignoreEndDp) return@awaitEachGesture

        var fired = false
        onStart()
        val job = scope.launch {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(holdMs, easing = LinearEasing))
            fired = true
            onFire()
        }
        val up = waitForUpOrCancellation()
        if (!fired) {
            job.cancel()
            scope.launch { progress.animateTo(0f, tween(250)) }
            if (up != null && up.uptimeMillis - down.uptimeMillis < TAP_HINT_MS) onTooShort()
        } else {
            up?.consume()
            scope.launch {
                delay(500)
                progress.animateTo(0f, tween(300))
            }
        }
    }
}
