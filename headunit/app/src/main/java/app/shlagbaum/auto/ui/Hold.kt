package app.shlagbaum.auto.ui

import app.shlagbaum.auto.data.AppSettings

/** Доля заполнения плитки при удержании: 0..1, линейно по времени. */
fun holdProgress(elapsedMs: Long, totalMs: Long = AppSettings.HOLD_MS): Float =
    if (totalMs <= 0) 1f else (elapsedMs.toFloat() / totalMs).coerceIn(0f, 1f)

/** Удержали достаточно — пора звонить. */
fun holdCompleted(elapsedMs: Long, totalMs: Long = AppSettings.HOLD_MS): Boolean = elapsedMs >= totalMs

/** Сколько делений у шкалы «Время нажатия»: по одному на каждый шаг настройки. */
val HOLD_LEVELS: Int = ((AppSettings.HOLD_MAX_MS - AppSettings.HOLD_MIN_MS) / AppSettings.HOLD_STEP_MS).toInt() + 1

/** Номер деления шкалы для длительности удержания: 1..[HOLD_LEVELS]. */
fun holdLevel(ms: Long): Int =
    (((ms - AppSettings.HOLD_MIN_MS) / AppSettings.HOLD_STEP_MS).toInt() + 1).coerceIn(1, HOLD_LEVELS)
