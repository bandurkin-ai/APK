package app.shlagbaum.call

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import app.shlagbaum.R
import app.shlagbaum.data.Gate

/** Ярлыки по долгому нажатию на иконку приложения и на рабочем столе. */
object Shortcuts {
    fun callIntent(context: Context, gate: Gate): Intent =
        Intent(context, CallActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse("shlagbaum://call/${gate.id}"))

    private fun info(context: Context, gate: Gate, rank: Int) =
        ShortcutInfoCompat.Builder(context, "gate_${gate.id}")
            .setShortLabel(gate.name.take(24))
            .setLongLabel("Открыть: ${gate.name}".take(40))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_barrier))
            .setIntent(callIntent(context, gate))
            .setRank(rank)
            .build()

    fun publish(context: Context, gates: List<Gate>) {
        val max = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context).coerceAtMost(4)
        ShortcutManagerCompat.setDynamicShortcuts(
            context,
            gates.take(max).mapIndexed { i, g -> info(context, g, i) },
        )
    }

    fun canPin(context: Context) = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    fun pin(context: Context, gate: Gate): Boolean =
        runCatching { ShortcutManagerCompat.requestPinShortcut(context, info(context, gate, 0), null) }
            .getOrDefault(false)
}
