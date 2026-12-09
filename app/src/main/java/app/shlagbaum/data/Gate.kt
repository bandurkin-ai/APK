package app.shlagbaum.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Gate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val icon: String = "barrier",
    val color: Int = 0,
    /** Слот SIM для звонка: -1 — как в настройках, 0 — SIM 1, 1 — SIM 2. */
    val sim: Int = -1,
)

/** Компактная форма для QR-кода и ссылки. */
@Serializable
data class SharedGate(
    val n: String,
    val p: String,
    val i: String? = null,
    val c: Int? = null,
)

data class AppSettings(
    val autoHangup: Boolean = true,
    val hangupSeconds: Int = 8,
    /** SIM по умолчанию: -1 — как в системе, 0 — SIM 1, 1 — SIM 2. */
    val defaultSim: Int = -1,
    val haptics: Boolean = true,
    /** Звонить только после удержания карточки (защита от случайного нажатия). */
    val holdToCall: Boolean = true,
    /** Сколько держать карточку, мс (1–5 сек, шаг 0,5). */
    val holdMs: Int = 3000,
)

object Phone {
    fun normalize(raw: String): String {
        val t = raw.trim()
        val digits = t.filter { it.isDigit() }
        return if (t.startsWith("+")) "+$digits" else digits
    }

    fun isValid(raw: String): Boolean = normalize(raw).count { it.isDigit() } in 3..15

    fun format(phone: String): String {
        val d = phone.filter { it.isDigit() }
        fun body(s: String) = "(${s.substring(0, 3)}) ${s.substring(3, 6)}-${s.substring(6, 8)}-${s.substring(8, 10)}"
        return when {
            phone.startsWith("+7") && d.length == 11 -> "+7 " + body(d.substring(1))
            !phone.startsWith("+") && d.length == 11 && (d[0] == '8' || d[0] == '7') ->
                (if (d[0] == '7') "+7 " else "8 ") + body(d.substring(1))
            else -> phone
        }
    }
}
