package app.shlagbaum.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Сколько держать карточку, чтобы позвонить (по умолчанию). */
const val HOLD_TO_CALL_MS = 3000

/** «3 секунды», «1,5 секунды», «1 секунду», «5 секунд» — для фраз «удерживайте …». */
fun holdDuration(ms: Int): String {
    val tenths = (ms + 50) / 100
    val whole = tenths % 10 == 0
    val num = if (whole) "${tenths / 10}" else "${tenths / 10},${tenths % 10}"
    val word = when {
        !whole -> "секунды"
        tenths / 10 % 10 == 1 && tenths / 10 % 100 != 11 -> "секунду"
        tenths / 10 % 10 in 2..4 && tenths / 10 % 100 !in 12..14 -> "секунды"
        else -> "секунд"
    }
    return "$num $word"
}

/** Короче этого отпустили — считаем, что человек просто нажал, и подсказываем держать. */
private const val TAP_HINT_MS = 1000L

/** Правая зона карточки (ручка ⋮⋮ и кнопка меню), где удержание не работает. */
const val CARD_HANDLE_START_DP = 50f
const val CARD_ACTIONS_END_DP = 92f

/**
 * Звонок по удержанию: пока палец на карточке, [progress] растёт 0→1 за [holdMs] реального времени,
 * на 1 вызывается [onFire]. Отпустили раньше или начали прокрутку — заливка откатывается.
 * Касания в правых [ignoreEndDp] (ручка ⋮⋮ и меню) не учитываются.
 * Колбэки читаются через лямбды, чтобы жест не перезапускался при перерисовке.
 */
fun Modifier.holdToCall(
    progress: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    holdMs: Int = HOLD_TO_CALL_MS,
    ignoreEndDp: Float = CARD_ACTIONS_END_DP,
    onStart: () -> Unit,
    onFire: () -> Unit,
    onTooShort: () -> Unit,
): Modifier {
    // Отложенный откат заливки после звонка: отменяем при новом нажатии, иначе он «съест» новое удержание.
    var resetJob: Job? = null
    return pointerInput(progress, scope, holdMs) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val fromEnd = (size.width - down.position.x).toDp().value
        if (fromEnd < ignoreEndDp) return@awaitEachGesture

        resetJob?.cancel()
        var fired = false
        onStart()
        val job = scope.launch {
            progress.snapTo(0f)
            // Время считаем по кадрам, а не через animateTo: анимации Android масштабируются
            // системной «скоростью анимации» (режим энергосбережения, настройки разработчика),
            // и 3 секунды превращались в 4–5 (или в 0, если анимации отключены).
            val start = withFrameNanos { it }
            while (progress.value < 1f) {
                val now = withFrameNanos { it }
                progress.snapTo(((now - start) / 1_000_000f / holdMs).coerceIn(0f, 1f))
            }
            fired = true
            onFire()
        }
        try {
            val up = waitForUpOrCancellation()
            if (!fired) {
                job.cancel()
                resetJob = scope.launch { progress.animateTo(0f, tween(250)) }
                if (up != null && up.uptimeMillis - down.uptimeMillis < TAP_HINT_MS) onTooShort()
            } else {
                up?.consume()
                resetJob = scope.launch {
                    delay(500)
                    progress.animateTo(0f, tween(300))
                }
            }
        } finally {
            // Жест прерван целиком (карточка убрана, режим выключен) — звонить нельзя.
            if (!fired && job.isActive) {
                job.cancel()
                scope.launch { progress.snapTo(0f) }
            }
        }
    }
    }
}
