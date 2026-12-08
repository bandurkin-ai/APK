package app.shlagbaum.auto.call

import android.content.Context
import android.os.Build
import app.shlagbaum.auto.BuildConfig

/** Текстовый отчёт о магнитоле: показывается на экране проверки и в QR-коде. */
object Report {
    private val KEYWORDS = listOf("bt", "bluetooth", "syu", "microntek", "mtc", "hct", "fyt", "phone", "dialer", "telecom", "com.ts.", "zx", "desay", "dsv")

    fun interestingPackages(c: Context): List<String> = runCatching {
        c.packageManager.getInstalledPackages(0).map { it.packageName }
            .filter { name -> KEYWORDS.any { it in name.lowercase() } }
            .sorted()
            .take(40)
    }.getOrDefault(emptyList())

    fun build(probe: Probe, packages: List<String>, permissions: Boolean): String = buildString {
        fun yn(b: Boolean) = if (b) "да" else "нет"
        appendLine("Шлагбаум Авто ${BuildConfig.VERSION_NAME}")
        appendLine("${Build.BRAND} ${Build.MODEL} (${Build.DEVICE}, ${Build.BOARD}, ${Build.HARDWARE})")
        appendLine("Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT}")
        appendLine(Build.DISPLAY.take(60))
        appendLine("FYT: ${yn(probe.fyt)}; MTC: ${yn(probe.mtc)}; HFP: ${if (permissions) yn(probe.hfpAccount) else "нет разрешения"}")
        appendLine("CALL: ${probe.callHandlers.joinToString().ifEmpty { "-" }}")
        appendLine("DIAL: ${probe.dialHandlers.joinToString().ifEmpty { "-" }}")
        appendLine("Авто: ${chain(probe, DialMethod.AUTO).joinToString(">") { it.name }}")
        append("Пакеты: ${packages.joinToString().ifEmpty { "-" }}")
    }
}
