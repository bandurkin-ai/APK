package app.shlagbaum.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Base64

/** Ссылка-приглашение: shlagbaum://add?d=<base64url(JSON)>. Сервер не нужен. */
object ShareLink {
    private const val PREFIX = "shlagbaum://add?d="
    private val json = Json { ignoreUnknownKeys = true }
    private val linkRegex = Regex("""shlagbaum://add\?d=([A-Za-z0-9_\-]+)""")

    fun build(gates: List<Gate>): String {
        val payload = json.encodeToString(gates.map { SharedGate(it.name, it.phone, it.icon, it.color) })
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray(Charsets.UTF_8))
        return PREFIX + b64
    }

    fun shareText(gates: List<Gate>): String = buildString {
        append(if (gates.size == 1) "Открывайте шлагбаум с телефона 📲\n\n" else "Открывайте шлагбаумы с телефона 📲\n\n")
        gates.forEach { append("• ${it.name}: ${Phone.format(it.phone)}\n") }
        append("\nДобавить в приложение «Шлагбаум +» одним касанием:\n")
        append(build(gates))
        append("\n\nВаш номер должен быть в списке разрешённых у шлагбаума.")
    }

    /** Разбирает ссылку, текст со ссылкой или tel:-код. null — ничего не найдено. */
    fun parse(text: String): List<Gate>? {
        val t = text.trim()
        linkRegex.find(t)?.let { m ->
            return runCatching {
                val raw = String(Base64.getUrlDecoder().decode(m.groupValues[1]), Charsets.UTF_8)
                json.decodeFromString<List<SharedGate>>(raw)
                    .filter { Phone.isValid(it.p) }
                    .map {
                        Gate(
                            name = it.n.trim().take(40).ifBlank { "Шлагбаум" },
                            phone = Phone.normalize(it.p),
                            icon = it.i?.takeIf { key -> key in GateIconKeys.all } ?: "barrier",
                            color = (it.c ?: 0).coerceIn(0, GateIconKeys.COLORS - 1),
                        )
                    }
            }.getOrNull()?.takeIf { it.isNotEmpty() }
        }
        if (t.startsWith("tel:", ignoreCase = true)) {
            val phone = Phone.normalize(t.substring(4))
            if (Phone.isValid(phone)) return listOf(Gate(name = "Шлагбаум", phone = phone))
        }
        return null
    }
}

object GateIconKeys {
    val all = listOf("barrier", "car", "parking", "home", "building", "office", "city", "truck", "star")
    const val COLORS = 8
}
