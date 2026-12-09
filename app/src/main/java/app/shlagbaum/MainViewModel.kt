package app.shlagbaum

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.shlagbaum.data.AppSettings
import app.shlagbaum.data.Gate
import app.shlagbaum.data.GateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class OpenPhase { Calling, Done }

data class OpenState(val gate: Gate, val phase: OpenPhase, val startedAt: Long = System.currentTimeMillis())

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = GateRepository.get(app)

    /** null — ещё загружается. */
    val gates: StateFlow<List<Gate>?> = repo.gates.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val settings: StateFlow<AppSettings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _import = MutableStateFlow<List<Gate>?>(null)
    val pendingImport = _import.asStateFlow()

    private val _open = MutableStateFlow<OpenState?>(null)
    val open = _open.asStateFlow()

    init {
        viewModelScope.launch { repo.refreshSurfaces() }
    }

    fun offerImport(gates: List<Gate>) { _import.value = gates }
    fun dismissImport() { _import.value = null }
    fun confirmImport() {
        val list = _import.value ?: return
        _import.value = null
        viewModelScope.launch { repo.addAll(list.map { it.copy(id = UUID.randomUUID().toString()) }) }
    }

    fun save(gate: Gate) = viewModelScope.launch { repo.upsert(gate) }

    fun delete(gate: Gate, onDeleted: (index: Int) -> Unit) = viewModelScope.launch {
        val index = gates.value?.indexOfFirst { it.id == gate.id } ?: -1
        repo.delete(gate.id)
        onDeleted(index)
    }

    fun reorder(ids: List<String>) = viewModelScope.launch { repo.reorder(ids) }

    fun restore(gate: Gate, index: Int) = viewModelScope.launch { repo.insertAt(gate, index) }

    fun updateSettings(transform: (AppSettings) -> AppSettings) = viewModelScope.launch { repo.updateSettings(transform) }

    fun startOpening(gate: Gate) { _open.value = OpenState(gate, OpenPhase.Calling) }
    fun markOpened() { _open.value = _open.value?.copy(phase = OpenPhase.Done) }
    fun closeOverlay() { _open.value = null }
}
