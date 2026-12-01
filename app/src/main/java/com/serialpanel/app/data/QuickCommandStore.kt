package com.serialpanel.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.quickCommandsDataStore by preferencesDataStore(name = "serial_panel_quick_commands")

data class QuickCommand(
    val id: String,
    val label: String,
    val command: String,
    val isCustom: Boolean
)

class QuickCommandStore(private val context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private val KEY_COMMANDS_JSON = stringPreferencesKey("quick_commands_json")

        val DEFAULT_PRESETS: List<QuickCommand> = listOf(
            "scanall",
            "scanap",
            "stopscan",
            "list -a",
            "scansta",
            "list -c",
            "sniffbeacon",
            "sniffprobe",
            "sniffbt",
            "info",
            "settings"
        ).mapIndexed { idx, cmd ->
            QuickCommand(
                id = "preset_$idx",
                label = cmd,
                command = cmd,
                isCustom = false
            )
        }
    }

    val commandsFlow: Flow<List<QuickCommand>> = appContext.quickCommandsDataStore.data.map { prefs ->
        val raw = prefs[KEY_COMMANDS_JSON]
        if (raw == null) {
            DEFAULT_PRESETS
        } else {
            decodeCommands(raw)
        }
    }

    suspend fun addCustomCommand(label: String, command: String) {
        val cleanLabel = label.ifBlank { command }
        val newItem = QuickCommand(
            id = UUID.randomUUID().toString(),
            label = cleanLabel,
            command = command,
            isCustom = true
        )
        mutateCommands { current -> current + newItem }
    }

    suspend fun updateCommand(id: String, label: String, command: String) {
        mutateCommands { current ->
            current.map { item ->
                if (item.id == id) {
                    item.copy(label = label.ifBlank { command }, command = command)
                } else {
                    item
                }
            }
        }
    }

    suspend fun deleteCommand(id: String) {
        mutateCommands { current -> current.filterNot { it.id == id } }
    }

    suspend fun resetPresets() {
        mutateCommands { current ->
            val customOnly = current.filter { it.isCustom }
            DEFAULT_PRESETS + customOnly
        }
    }

    private suspend fun mutateCommands(transform: (List<QuickCommand>) -> List<QuickCommand>) {
        appContext.quickCommandsDataStore.edit { prefs ->
            val existing = prefs[KEY_COMMANDS_JSON]?.let { decodeCommands(it) } ?: DEFAULT_PRESETS
            prefs[KEY_COMMANDS_JSON] = encodeCommands(transform(existing))
        }
    }

    private fun encodeCommands(commands: List<QuickCommand>): String {
        val array = JSONArray()
        commands.forEach { cmd ->
            val obj = JSONObject().apply {
                put("id", cmd.id)
                put("label", cmd.label)
                put("command", cmd.command)
                put("isCustom", cmd.isCustom)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeCommands(raw: String): List<QuickCommand> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        QuickCommand(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            label = obj.optString("label", ""),
                            command = obj.optString("command", ""),
                            isCustom = obj.optBoolean("isCustom", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            DEFAULT_PRESETS
        }
    }
}
