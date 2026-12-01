package com.serialpanel.app

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.serialpanel.app.data.QuickCommand
import com.serialpanel.app.data.QuickCommandStore
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.serial.SerialManager
import com.serialpanel.app.serial.TxEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val serialManager = SerialManager(application)
    private val commandStore = QuickCommandStore(application)

    val status: StateFlow<ConnectionStatus> = serialManager.status
    val lines: StateFlow<List<String>> = serialManager.lines
    val lineSequence: StateFlow<Long> = serialManager.lineSequence
    val lastSent: StateFlow<TxEvent?> = serialManager.lastSent

    val quickCommands: StateFlow<List<QuickCommand>> = commandStore.commandsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = QuickCommandStore.DEFAULT_PRESETS
        )

    private val _liveListSnapshotSeq = MutableStateFlow<Long?>(null)
    val liveListSnapshotSeq: StateFlow<Long?> = _liveListSnapshotSeq.asStateFlow()

    init {
        serialManager.register()
    }

    fun handleUsbIntent(intent: Intent?) {
        serialManager.handleIntent(intent)
    }

    fun connect() {
        serialManager.connect()
    }

    fun disconnect() {
        serialManager.disconnect()
    }

    fun toggleConnect() {
        if (status.value is ConnectionStatus.Connected) {
            serialManager.disconnect()
        } else {
            serialManager.connect()
        }
    }

    fun send(command: String): Boolean {
        return serialManager.send(command)
    }

    fun clearLog() {
        serialManager.clearLog()
        if (_liveListSnapshotSeq.value != null) {
            _liveListSnapshotSeq.value = serialManager.lineSequence.value
        }
    }

    fun refreshLiveList(flag: String = "-a"): Boolean {
        _liveListSnapshotSeq.value = serialManager.lineSequence.value
        return serialManager.send("list $flag")
    }

    fun selectLiveListIndex(flag: String, index: String): Boolean {
        return serialManager.send("select $flag $index")
    }

    fun addCustomCommand(label: String, command: String) {
        viewModelScope.launch {
            commandStore.addCustomCommand(label, command)
        }
    }

    fun updateCommand(id: String, label: String, command: String) {
        viewModelScope.launch {
            commandStore.updateCommand(id, label, command)
        }
    }

    fun deleteCommand(id: String) {
        viewModelScope.launch {
            commandStore.deleteCommand(id)
        }
    }

    override fun onCleared() {
        serialManager.release()
        super.onCleared()
    }
}
