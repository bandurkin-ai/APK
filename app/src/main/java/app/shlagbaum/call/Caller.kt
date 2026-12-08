package app.shlagbaum.call

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import app.shlagbaum.data.AppSettings
import app.shlagbaum.data.Gate

data class SimOption(val id: String, val label: String)

object Caller {
    private val handler = Handler(Looper.getMainLooper())
    private var pendingHangup: Runnable? = null

    private fun granted(c: Context, p: String) =
        ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED

    fun hasCallPermission(c: Context) = granted(c, Manifest.permission.CALL_PHONE)

    fun hangupSupported() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    fun canHangup(c: Context) = hangupSupported() && granted(c, Manifest.permission.ANSWER_PHONE_CALLS)

    fun canReadSims(c: Context) = granted(c, Manifest.permission.READ_PHONE_STATE)

    /** Разрешения, которые нужны перед звонком при текущих настройках. */
    fun requiredPermissions(s: AppSettings): Array<String> = buildList {
        add(Manifest.permission.CALL_PHONE)
        if (s.autoHangup && hangupSupported()) add(Manifest.permission.ANSWER_PHONE_CALLS)
    }.toTypedArray()

    @SuppressLint("MissingPermission")
    fun call(context: Context, gate: Gate, s: AppSettings): Boolean {
        val app = context.applicationContext
        if (!hasCallPermission(app)) return false
        val uri = Uri.fromParts("tel", gate.phone, null)
        val placed = try {
            val telecom = app.getSystemService(TelecomManager::class.java)
            val extras = Bundle()
            findAccount(app, s.simAccountId)?.let {
                extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it)
            }
            telecom.placeCall(uri, extras)
            true
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (e2: Exception) {
                false
            }
        }
        if (!placed) return false

        pendingHangup?.let(handler::removeCallbacks)
        if (s.autoHangup && canHangup(app)) {
            val r = Runnable { endCall(app) }
            pendingHangup = r
            handler.postDelayed(r, s.hangupSeconds * 1000L)
        }
        return true
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun endCall(c: Context) {
        pendingHangup = null
        if (!canHangup(c)) return
        runCatching { c.getSystemService(TelecomManager::class.java).endCall() }
    }

    @SuppressLint("MissingPermission")
    fun simOptions(c: Context): List<SimOption> {
        if (!canReadSims(c)) return emptyList()
        return runCatching {
            val telecom = c.getSystemService(TelecomManager::class.java)
            telecom.callCapablePhoneAccounts.mapIndexed { i, h ->
                val label = telecom.getPhoneAccount(h)?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${i + 1}"
                SimOption(h.id, label)
            }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    private fun findAccount(c: Context, id: String?): PhoneAccountHandle? {
        if (id == null || !canReadSims(c)) return null
        return runCatching {
            c.getSystemService(TelecomManager::class.java).callCapablePhoneAccounts.firstOrNull { it.id == id }
        }.getOrNull()
    }
}
