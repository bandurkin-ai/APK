package app.shlagbaum.auto.call

/** Способы позвонить через телефон, подключённый к магнитоле по Bluetooth. */
enum class DialMethod(val title: String, val hint: String) {
    AUTO("Авто", "Приложение выбирает само"),
    FYT("FYT", "Teyes CC2/SPro, Mekede, Joying и другие на UIS7862/7870"),
    MTC("Microntek", "Магнитолы MTCD/MTCE (PX5, PX6)"),
    TELECOM("Bluetooth Android", "Bluetooth-линия самой системы Android"),
    CALL_INTENT("Вызов в приложении", "Команда «позвонить» Bluetooth-приложению магнитолы"),
    DIAL_INTENT("Открыть набор", "Откроется набор с номером, вызов нажимаете сами"),
}

/** Что нашлось на магнитоле. */
data class Probe(
    val fyt: Boolean = false,
    val mtc: Boolean = false,
    val hfpAccount: Boolean = false,
    /** Bluetooth-приложение производителя, принимающее ACTION_CALL. */
    val btCallPackage: String? = null,
    /** Bluetooth-приложение производителя, принимающее ACTION_DIAL. */
    val btDialPackage: String? = null,
    val callHandlers: List<String> = emptyList(),
    val dialHandlers: List<String> = emptyList(),
) {
    fun available(method: DialMethod): Boolean = when (method) {
        DialMethod.AUTO, DialMethod.DIAL_INTENT -> true
        DialMethod.FYT -> fyt
        DialMethod.MTC -> mtc
        DialMethod.TELECOM -> hfpAccount
        DialMethod.CALL_INTENT -> btCallPackage != null
    }
}

private val AUTO_ORDER = listOf(
    DialMethod.FYT, DialMethod.MTC, DialMethod.TELECOM, DialMethod.CALL_INTENT, DialMethod.DIAL_INTENT,
)

/**
 * Порядок попыток. Закреплённый способ идёт первым, даже если не найден
 * (вдруг определение ошиблось), дальше — всё найденное по убыванию надёжности.
 */
fun chain(probe: Probe, preferred: DialMethod): List<DialMethod> {
    val auto = AUTO_ORDER.filter { probe.available(it) }
    return if (preferred == DialMethod.AUTO) auto else listOf(preferred) + auto.filter { it != preferred }
}

private val NOT_BT = setOf(
    "com.android.phone", "com.android.server.telecom", "com.android.dialer", "com.google.android.dialer",
    "com.android.contacts", "com.google.android.contacts", "com.android.incallui",
)

/** Похоже ли имя пакета на Bluetooth-телефон производителя магнитолы. */
fun isBtPackage(name: String): Boolean {
    val n = name.lowercase()
    if (n in NOT_BT || n.startsWith("app.shlagbaum")) return false
    if (n.startsWith("com.syu.") || "microntek" in n) return true
    return n.split('.').any { seg -> seg.startsWith("bt") || seg.endsWith("bt") || "bluetooth" in seg }
}
