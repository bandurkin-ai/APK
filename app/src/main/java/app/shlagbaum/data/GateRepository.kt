package app.shlagbaum.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import app.shlagbaum.call.Shortcuts
import app.shlagbaum.widget.GatesWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "shlagbaum")

class GateRepository private constructor(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val GATES = stringPreferencesKey("gates")
        val AUTO_HANGUP = booleanPreferencesKey("auto_hangup")
        val HANGUP_SEC = intPreferencesKey("hangup_sec")
        val DEFAULT_SIM = intPreferencesKey("default_sim")
        val HAPTICS = booleanPreferencesKey("haptics")
        val HOLD_TO_CALL = booleanPreferencesKey("hold_to_call")
        val HOLD_MS = intPreferencesKey("hold_ms")
    }

    val gates: Flow<List<Gate>> = context.dataStore.data.map { decode(it) }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            autoHangup = p[Keys.AUTO_HANGUP] ?: true,
            hangupSeconds = p[Keys.HANGUP_SEC] ?: 8,
            defaultSim = p[Keys.DEFAULT_SIM] ?: -1,
            haptics = p[Keys.HAPTICS] ?: true,
            holdToCall = p[Keys.HOLD_TO_CALL] ?: true,
            holdMs = (p[Keys.HOLD_MS] ?: 3000).coerceIn(1000, 5000),
        )
    }

    private fun decode(p: Preferences): List<Gate> =
        p[Keys.GATES]?.let { runCatching { json.decodeFromString<List<Gate>>(it) }.getOrNull() } ?: emptyList()

    suspend fun upsert(gate: Gate) = editGates { list ->
        val i = list.indexOfFirst { it.id == gate.id }
        if (i >= 0) list.toMutableList().also { it[i] = gate } else list + gate
    }

    suspend fun insertAt(gate: Gate, index: Int) = editGates { list ->
        list.toMutableList().also { it.add(index.coerceIn(0, it.size), gate) }
    }

    suspend fun delete(id: String) = editGates { list -> list.filterNot { it.id == id } }

    /** Новый порядок карточек (по id). */
    suspend fun reorder(ids: List<String>) = editGates { list ->
        val byId = list.associateBy { it.id }
        val ordered = ids.mapNotNull { byId[it] }
        ordered + list.filter { it.id !in ids }
    }

    suspend fun addAll(newGates: List<Gate>) = editGates { it + newGates }

    private suspend fun editGates(transform: (List<Gate>) -> List<Gate>) {
        context.dataStore.edit { p -> p[Keys.GATES] = json.encodeToString(transform(decode(p))) }
        refreshSurfaces()
    }

    suspend fun refreshSurfaces() {
        runCatching { GatesWidget().updateAll(context) }
        runCatching { Shortcuts.publish(context, gates.first()) }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val s = transform(settings.first())
        context.dataStore.edit { p ->
            p[Keys.AUTO_HANGUP] = s.autoHangup
            p[Keys.HANGUP_SEC] = s.hangupSeconds
            p[Keys.DEFAULT_SIM] = s.defaultSim
            p[Keys.HAPTICS] = s.haptics
            p[Keys.HOLD_TO_CALL] = s.holdToCall
            p[Keys.HOLD_MS] = s.holdMs
        }
    }

    companion object {
        @Volatile private var instance: GateRepository? = null
        fun get(context: Context): GateRepository = instance ?: synchronized(this) {
            instance ?: GateRepository(context.applicationContext).also { instance = it }
        }
    }
}
