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
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import app.shlagbaum.data.AppSettings
import app.shlagbaum.data.Gate

data class SimOption(val slot: Int, val label: String, val handle: PhoneAccountHandle?)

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
    fun requiredPermissions(s: AppSettings, gate: Gate): Array<String> = buildList {
        add(Manifest.permission.CALL_PHONE)
        if (s.autoHangup && hangupSupported()) add(Manifest.permission.ANSWER_PHONE_CALLS)
        if (simSlotFor(gate, s) >= 0) add(Manifest.permission.READ_PHONE_STATE)
    }.toTypedArray()

    /** Какой слот SIM использовать для шлагбаума: -1 — решает система. */
    fun simSlotFor(gate: Gate, s: AppSettings): Int = if (gate.sim >= 0) gate.sim else s.defaultSim

    @SuppressLint("MissingPermission")
    fun call(context: Context, gate: Gate, s: AppSettings): Boolean {
        val app = context.applicationContext
        if (!hasCallPermission(app)) return false
        val uri = Uri.fromParts("tel", gate.phone, null)
        val slot = simSlotFor(gate, s)
        val sim = if (slot >= 0) sims(app).firstOrNull { it.slot == slot } else null
        val handle = sim?.handle

        // Сервис автосброса запускаем до звонка, пока приложение ещё на экране:
        // из фона Android может не разрешить foreground-сервис.
        pendingHangup?.let(handler::removeCallbacks)
        pendingHangup = null
        val wantHangup = s.autoHangup && canHangup(app)
        val delayMs = s.hangupSeconds * 1000L
        val serviceStarted = wantHangup && HangupService.start(context, delayMs, gate.name)

        val placed = (sim == null || handle != null) && try {
            val telecom = app.getSystemService(TelecomManager::class.java)
            val extras = Bundle()
            if (handle != null) extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
            telecom.placeCall(uri, extras)
            true
        } catch (e: Exception) {
            false
        } || try {
                val intent = Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (handle != null) intent.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
                if (sim != null) slotExtras(intent, sim.slot)
                context.startActivity(intent)
                true
            } catch (e2: Exception) {
                false
            }
        if (!placed) {
            if (serviceStarted) app.stopService(Intent(app, HangupService::class.java))
            return false
        }
        if (wantHangup && !serviceStarted) {
            // Запасной путь: обычный таймер (может не сработать, если систему «заморозит» приложение).
            val r = Runnable { endCall(app) }
            pendingHangup = r
            handler.postDelayed(r, delayMs)
        }
        return true
    }

    /** Дополнительные ключи слота, которые понимают звонилки разных производителей. */
    private fun slotExtras(intent: Intent, slot: Int) {
        listOf(
            "com.android.phone.extra.slot", "slot", "simslot", "sim_slot", "subscription",
            "Subscription", "phone", "com.android.phone.DialingMode", "simSlot", "slot_id",
            "simId", "simnum", "phone_type", "slotId", "slotIdx",
        ).forEach { intent.putExtra(it, slot) }
    }

    private fun endCall(c: Context) {
        pendingHangup = null
        endCallNow(c)
    }

    /** Завершает текущий вызов. Нужно разрешение ANSWER_PHONE_CALLS (Android 9+). */
    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun endCallNow(c: Context): Boolean {
        if (!canHangup(c)) return false
        return runCatching { c.getSystemService(TelecomManager::class.java).endCall() }.getOrDefault(false)
    }

    /** Активные SIM-карты, по порядку слотов. Пусто — нет разрешения или SIM не найдены. */
    @SuppressLint("MissingPermission")
    fun sims(c: Context): List<SimOption> {
        if (!canReadSims(c)) return emptyList()
        return runCatching {
            val subs = c.getSystemService(SubscriptionManager::class.java)
                ?.activeSubscriptionInfoList.orEmpty()
                .sortedBy { it.simSlotIndex }
            val telecom = c.getSystemService(TelecomManager::class.java)
            val handles = telecom.callCapablePhoneAccounts
            subs.mapIndexed { i, info ->
                val subId = info.subscriptionId.toString()
                val iccId = runCatching { info.iccId }.getOrNull().orEmpty()
                val handle = handles.firstOrNull { it.id == subId }
                    ?: handles.firstOrNull { iccId.isNotEmpty() && (it.id == iccId || iccId.startsWith(it.id) || it.id.startsWith(iccId)) }
                    ?: handles.getOrNull(i)
                val carrier = info.displayName?.toString()?.takeIf { it.isNotBlank() }
                    ?: info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                val slot = if (info.simSlotIndex >= 0) info.simSlotIndex else i
                SimOption(slot, if (carrier != null) "SIM ${slot + 1} · $carrier" else "SIM ${slot + 1}", handle)
            }
        }.getOrDefault(emptyList())
    }
}
