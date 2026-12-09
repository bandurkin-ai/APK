package app.shlagbaum.auto.ui

import app.shlagbaum.auto.data.AppSettings

/** Доля заполнения плитки при удержании: 0..1, линейно по времени. */
fun holdProgress(elapsedMs: Long, totalMs: Long = AppSettings.HOLD_MS): Float =
    if (totalMs <= 0) 1f else (elapsedMs.toFloat() / totalMs).coerceIn(0f, 1f)

/** Удержали достаточно — пора звонить. */
fun holdCompleted(elapsedMs: Long, totalMs: Long = AppSettings.HOLD_MS): Boolean = elapsedMs >= totalMs

/** Сколько целых секунд ещё держать (округление вверх): для подсказки «Держите… 2». */
fun holdSecondsLeft(elapsedMs: Long, totalMs: Long = AppSettings.HOLD_MS): Int {
    val left = (totalMs - elapsedMs.coerceAtLeast(0)).coerceAtLeast(0)
    return ((left + 999) / 1000).toInt()
}

/** Длительность удержания для людей: «3 сек», «2,5 сек» (десятичная запятая). */
fun holdLabel(ms: Long): String {
    val whole = ms / 1000
    val tenths = (ms % 1000) / 100
    return if (tenths == 0L) "$whole сек" else "$whole,$tenths сек"
}
