package app.shlagbaum.auto

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.shlagbaum.auto.call.DialMethod
import app.shlagbaum.auto.call.Dialer
import app.shlagbaum.auto.call.HangupService
import app.shlagbaum.auto.data.AppSettings
import app.shlagbaum.auto.data.Gate
import app.shlagbaum.auto.data.GateRepository
import app.shlagbaum.auto.data.ShareLink
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CallPhase { Connecting, Ringing, Manual, Ended, Failed }

data class CallState(
    val gate: Gate,
    val phase: CallPhase,
    val method: DialMethod? = null,
    val canHangup: Boolean = false,
    /** Через сколько трубка ляжет сама; 0 — автосброса нет. */
    val autoMs: Long = 0,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = GateRepository.get(app)

    /** null — ещё читаем с диска. */
    val gates: StateFlow<List<Gate>?> = repo.gates.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val settings: StateFlow<AppSettings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val call = MutableStateFlow<CallState?>(null)
    val message = MutableStateFlow<String?>(null)

    private var callJob: Job? = null
    private var messageJob: Job? = null

    fun open(gate: Gate, force: DialMethod? = null) {
        val phase = call.value?.phase
        if (phase == CallPhase.Connecting || phase == CallPhase.Ringing) return
        val app = getApplication<Application>()
        callJob?.cancel()
        callJob = viewModelScope.launch {
            val s = settings.value
            call.value = CallState(gate, CallPhase.Connecting)
            val r = Dialer.dial(app, gate.phone, s, force)
            if (r == null) {
                call.value = CallState(gate, CallPhase.Failed)
                return@launch
            }
            if (!r.canHangup && r.method == DialMethod.DIAL_INTENT) {
                call.value = CallState(gate, CallPhase.Manual, r.method)
                delay(6000)
                call.value = null
                return@launch
            }
            val auto = s.autoHangup && r.canHangup
            val total = if (auto) s.hangupSeconds * 1000L else 0L
            val service = auto && HangupService.start(app, total, gate.name, r.method)
            call.value = CallState(gate, CallPhase.Ringing, r.method, r.canHangup, total)
            if (auto) {
                delay(total)
                if (!service) Dialer.hangup(app, r.method)
                ended(gate)
            }
        }
    }

    /** Большая кнопка «Сбросить». */
    fun hangupNow() {
        val st = call.value ?: return
        val app = getApplication<Application>()
        callJob?.cancel()
        callJob = viewModelScope.launch {
            HangupService.stop(app)
            if (st.canHangup && st.method != null) Dialer.hangup(app, st.method)
            ended(st.gate)
        }
    }

    fun dismissCall() {
        callJob?.cancel()
        call.value = null
    }

    private suspend fun ended(gate: Gate) {
        call.value = CallState(gate, CallPhase.Ended)
        delay(1400)
        call.value = null
    }

    fun save(gate: Gate) = viewModelScope.launch { repo.upsert(gate) }

    fun delete(id: String) = viewModelScope.launch { repo.delete(id) }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = viewModelScope.launch { repo.updateSettings(transform) }

    /** Ссылка shlagbaum://add из телефонной версии. true — что-то добавили. */
    fun importLink(text: String): Boolean {
        val found = ShareLink.parse(text) ?: return false
        viewModelScope.launch {
            repo.addAll(found)
            say(if (found.size == 1) "Добавлен «${found[0].name}»" else "Добавлено шлагбаумов: ${found.size}")
        }
        return true
    }

    fun say(text: String) {
        messageJob?.cancel()
        messageJob = viewModelScope.launch {
            message.value = text
            delay(3500)
            message.value = null
        }
    }
}
