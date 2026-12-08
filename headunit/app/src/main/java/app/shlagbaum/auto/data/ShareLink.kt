package app.shlagbaum.auto.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Base64

/** Ссылка-приглашение телефонного «Шлагбаума»: shlagbaum://add?d=<base64url(JSON)>. */
object ShareLink {
    private const val PREFIX = "shlagbaum://add?d="
    private val json = Json { ignoreUnknownKeys = true }
    private val linkRegex = Regex("""shlagbaum://add\?d=([A-Za-z0-9_\-]+)""")

    fun build(gates: List<Gate>): String {
        val payload = json.encodeToString(gates.map { SharedGate(it.name, it.phone, it.icon, it.color) })
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray(Charsets.UTF_8))
    }

    /** Разбирает ссылку, текст со ссылкой или tel:-адрес. null — ничего не найдено. */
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
