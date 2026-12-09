package app.shlagbaum.auto.data

import app.shlagbaum.auto.call.DialMethod
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class Gate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val icon: String = "barrier",
    val color: Int = 0,
)

/** Компактная форма из ссылки телефонного «Шлагбаума». */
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
    /** Способ звонка: AUTO — приложение выбирает само. */
    val method: DialMethod = DialMethod.AUTO,
    /** Звонок только после удержания плитки [holdMs] — от случайных нажатий. */
    val holdToCall: Boolean = true,
    /** Сколько держать плитку до звонка, мс: [HOLD_MIN_MS]..[HOLD_MAX_MS] с шагом [HOLD_STEP_MS]. */
    val holdMs: Long = HOLD_MS,
) {
    companion object {
        const val MIN_SECONDS = 3
        const val MAX_SECONDS = 20
        /** Время удержания по умолчанию. */
        const val HOLD_MS = 3000L
        const val HOLD_MIN_MS = 1000L
        const val HOLD_MAX_MS = 5000L
        const val HOLD_STEP_MS = 500L
    }
}

object GateIconKeys {
    val all = listOf("barrier", "car", "parking", "home", "building", "office", "city", "truck", "star")
    const val COLORS = 8
}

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
