package app.shlagbaum.auto.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.shlagbaum.auto.call.DialMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "shlagbaum_auto")

class GateRepository private constructor(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val GATES = stringPreferencesKey("gates")
        val AUTO_HANGUP = booleanPreferencesKey("auto_hangup")
        val HANGUP_SEC = intPreferencesKey("hangup_sec")
        val METHOD = stringPreferencesKey("method")
        val HOLD_TO_CALL = booleanPreferencesKey("hold_to_call")
        val HOLD_MS = longPreferencesKey("hold_ms")
    }

    val gates: Flow<List<Gate>> = context.dataStore.data.map { decode(it) }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            autoHangup = p[Keys.AUTO_HANGUP] ?: true,
            hangupSeconds = (p[Keys.HANGUP_SEC] ?: 8).coerceIn(AppSettings.MIN_SECONDS, AppSettings.MAX_SECONDS),
            method = p[Keys.METHOD]?.let { name -> DialMethod.entries.firstOrNull { it.name == name } } ?: DialMethod.AUTO,
            holdToCall = p[Keys.HOLD_TO_CALL] ?: true,
            holdMs = (p[Keys.HOLD_MS] ?: AppSettings.HOLD_MS).coerceIn(AppSettings.HOLD_MIN_MS, AppSettings.HOLD_MAX_MS),
        )
    }

    private fun decode(p: Preferences): List<Gate> =
        p[Keys.GATES]?.let { runCatching { json.decodeFromString<List<Gate>>(it) }.getOrNull() } ?: emptyList()

    suspend fun upsert(gate: Gate) = editGates { list ->
        val i = list.indexOfFirst { it.id == gate.id }
        if (i >= 0) list.toMutableList().also { it[i] = gate } else list + gate
    }

    suspend fun delete(id: String) = editGates { list -> list.filterNot { it.id == id } }

    suspend fun addAll(newGates: List<Gate>) = editGates { it + newGates }

    private suspend fun editGates(transform: (List<Gate>) -> List<Gate>) {
        context.dataStore.edit { p -> p[Keys.GATES] = json.encodeToString(transform(decode(p))) }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val current = AppSettings(
                autoHangup = p[Keys.AUTO_HANGUP] ?: true,
                hangupSeconds = p[Keys.HANGUP_SEC] ?: 8,
                method = p[Keys.METHOD]?.let { name -> DialMethod.entries.firstOrNull { it.name == name } } ?: DialMethod.AUTO,
                holdToCall = p[Keys.HOLD_TO_CALL] ?: true,
                holdMs = (p[Keys.HOLD_MS] ?: AppSettings.HOLD_MS).coerceIn(AppSettings.HOLD_MIN_MS, AppSettings.HOLD_MAX_MS),
            )
            val s = transform(current)
            p[Keys.AUTO_HANGUP] = s.autoHangup
            p[Keys.HANGUP_SEC] = s.hangupSeconds.coerceIn(AppSettings.MIN_SECONDS, AppSettings.MAX_SECONDS)
            p[Keys.METHOD] = s.method.name
            p[Keys.HOLD_TO_CALL] = s.holdToCall
            p[Keys.HOLD_MS] = s.holdMs.coerceIn(AppSettings.HOLD_MIN_MS, AppSettings.HOLD_MAX_MS)
        }
    }

    companion object {
        @Volatile private var instance: GateRepository? = null
        fun get(context: Context): GateRepository = instance ?: synchronized(this) {
            instance ?: GateRepository(context.applicationContext).also { instance = it }
        }
    }
}
