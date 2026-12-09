package app.shlagbaum.auto.call

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import app.shlagbaum.auto.data.AppSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class DialResult(val method: DialMethod, val canHangup: Boolean)

/** Звонок через телефон, подключённый к магнитоле, и его завершение. */
object Dialer {
    private const val BIND_TIMEOUT_MS = 2500L

    val runtimePermissions: Array<String> = buildList {
        add(Manifest.permission.CALL_PHONE)
        add(Manifest.permission.READ_PHONE_STATE)
        add(Manifest.permission.ANSWER_PHONE_CALLS)
    }.toTypedArray()

    private fun granted(c: Context, p: String) =
        ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED

    fun hasPermissions(c: Context) = runtimePermissions.all { granted(c, it) }

    private fun installed(pm: PackageManager, pkg: String) = runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess

    fun probe(c: Context): Probe {
        val pm = c.packageManager
        val tel = Uri.fromParts("tel", "123", null)
        fun handlers(action: String): List<String> = runCatching {
            pm.queryIntentActivities(Intent(action, tel), 0).map { it.activityInfo.packageName }.distinct()
        }.getOrDefault(emptyList())
        val call = handlers(Intent.ACTION_CALL)
        val dial = handlers(Intent.ACTION_DIAL)
        return Probe(
            fyt = installed(pm, Fyt.PACKAGE),
            mtc = installed(pm, Mtc.PACKAGE),
            hfpAccount = hfpAccount(c) != null,
            btCallPackage = call.firstOrNull(::isBtPackage),
            btDialPackage = dial.firstOrNull(::isBtPackage),
            callHandlers = call,
            dialHandlers = dial,
        )
    }

    /** Телефонная линия Bluetooth (HFP-клиент Android). Линии SIM-карт магнитолы не подходят. */
    @SuppressLint("MissingPermission")
    private fun hfpAccount(c: Context): PhoneAccountHandle? {
        if (!granted(c, Manifest.permission.READ_PHONE_STATE)) return null
        return runCatching {
            c.getSystemService(TelecomManager::class.java).callCapablePhoneAccounts.firstOrNull {
                val cn = it.componentName
                cn.packageName == "com.android.bluetooth" || cn.className.contains("hfpclient", ignoreCase = true)
            }
        }.getOrNull()
    }

    private fun canEndTelecomCall(c: Context) =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && granted(c, Manifest.permission.ANSWER_PHONE_CALLS)

    fun canHangup(c: Context, method: DialMethod): Boolean = when (method) {
        DialMethod.FYT, DialMethod.MTC -> true
        DialMethod.TELECOM, DialMethod.CALL_INTENT -> canEndTelecomCall(c)
        DialMethod.AUTO, DialMethod.DIAL_INTENT -> false
    }

    /** Пробует способы по цепочке; null — не получилось ни одним. */
    suspend fun dial(c: Context, phone: String, settings: AppSettings, force: DialMethod? = null): DialResult? {
        val app = c.applicationContext
        val probe = probe(app)
        val methods = if (force != null && force != DialMethod.AUTO) listOf(force) else chain(probe, settings.method)
        for (m in methods) {
            if (tryMethod(app, m, phone, probe)) return DialResult(m, canHangup(app, m))
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun tryMethod(c: Context, method: DialMethod, phone: String, probe: Probe): Boolean {
        val uri = Uri.fromParts("tel", phone, null)
        return when (method) {
            DialMethod.AUTO -> false
            DialMethod.FYT -> withService(c, Fyt.intents()) { Fyt.cmd(it, Fyt.CMD_DIAL, arrayOf(phone)) } == true
            DialMethod.MTC -> withService(c, Mtc.intents()) { Mtc.dial(it, phone) } == true
            DialMethod.TELECOM -> {
                val handle = hfpAccount(c)
                handle != null && granted(c, Manifest.permission.CALL_PHONE) && runCatching {
                    val extras = Bundle().apply { putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle) }
                    c.getSystemService(TelecomManager::class.java).placeCall(uri, extras)
                }.isSuccess
            }
            DialMethod.CALL_INTENT -> {
                val pkg = probe.btCallPackage
                pkg != null && granted(c, Manifest.permission.CALL_PHONE) &&
                    start(c, Intent(Intent.ACTION_CALL, uri).setPackage(pkg))
            }
            DialMethod.DIAL_INTENT -> {
                val pkg = probe.btDialPackage
                (pkg != null && start(c, Intent(Intent.ACTION_DIAL, uri).setPackage(pkg))) ||
                    start(c, Intent(Intent.ACTION_DIAL, uri))
            }
        }
    }

    private fun start(c: Context, intent: Intent): Boolean =
        runCatching { c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    suspend fun hangup(c: Context, method: DialMethod): Boolean {
        val app = c.applicationContext
        return when (method) {
            DialMethod.FYT -> withService(app, Fyt.intents()) { Fyt.cmd(it, Fyt.CMD_HANG) } == true
            DialMethod.MTC -> withService(app, Mtc.intents()) { Mtc.hangup(it) } == true
            DialMethod.TELECOM, DialMethod.CALL_INTENT -> canEndTelecomCall(app) &&
                runCatching { app.getSystemService(TelecomManager::class.java).endCall() }.getOrDefault(false)
            DialMethod.AUTO, DialMethod.DIAL_INTENT -> false
        }
    }

    /** Подключается к первому доступному сервису, выполняет [block] и отключается. */
    private suspend fun <T> withService(c: Context, intents: List<Intent>, block: (IBinder) -> T): T? {
        for (intent in intents) {
            val r = withTimeoutOrNull(BIND_TIMEOUT_MS) { bindOnce(c, intent, block) }
            if (r != null) return r
        }
        return null
    }

    private suspend fun <T> bindOnce(c: Context, intent: Intent, block: (IBinder) -> T): T? =
        suspendCancellableCoroutine { cont ->
            val conn = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    val r = runCatching { binder?.let(block) }.getOrNull()
                    runCatching { c.unbindService(this) }
                    if (cont.isActive) cont.resume(r)
                }

                override fun onServiceDisconnected(name: ComponentName?) = Unit

                override fun onNullBinding(name: ComponentName?) {
                    runCatching { c.unbindService(this) }
                    if (cont.isActive) cont.resume(null)
                }
            }
            val bound = runCatching { c.bindService(intent, conn, Context.BIND_AUTO_CREATE) }.getOrDefault(false)
            if (!bound) {
                runCatching { c.unbindService(conn) }
                if (cont.isActive) cont.resume(null)
            }
            cont.invokeOnCancellation { runCatching { c.unbindService(conn) } }
        }
}
