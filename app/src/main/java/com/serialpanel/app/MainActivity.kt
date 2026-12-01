package com.serialpanel.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.serialpanel.app.ui.screens.BluetoothScreen
import com.serialpanel.app.ui.screens.DeviceScreen
import com.serialpanel.app.ui.screens.HomeScreen
import com.serialpanel.app.ui.screens.LiveListScreen
import com.serialpanel.app.ui.screens.QuickCommandsScreen
import com.serialpanel.app.ui.screens.TerminalScreen
import com.serialpanel.app.ui.screens.WifiScreen
import com.serialpanel.app.ui.theme.SerialPanelTheme

enum class AppScreen {
    HOME,
    WIFI,
    BLUETOOTH,
    DEVICE,
    QUICK_COMMANDS,
    LIVE_LIST,
    TERMINAL
}

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        viewModel.handleUsbIntent(intent)

        setContent {
            SerialPanelTheme {
                val status by viewModel.status.collectAsStateWithLifecycle()
                val lines by viewModel.lines.collectAsStateWithLifecycle()
                val lineSequence by viewModel.lineSequence.collectAsStateWithLifecycle()
                val lastSent by viewModel.lastSent.collectAsStateWithLifecycle()
                val quickCommands by viewModel.quickCommands.collectAsStateWithLifecycle()
                val snapshotSeq by viewModel.liveListSnapshotSeq.collectAsStateWithLifecycle()

                var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }

                BackHandler(enabled = currentScreen != AppScreen.HOME) {
                    currentScreen = AppScreen.HOME
                }

                when (currentScreen) {
                    AppScreen.HOME -> {
                        HomeScreen(
                            status = status,
                            lines = lines,
                            lastSent = lastSent,
                            onConnectClick = { viewModel.connect() },
                            onDisconnectClick = { viewModel.disconnect() },
                            onSendCommand = { cmd -> viewModel.send(cmd) },
                            onOpenWifi = { currentScreen = AppScreen.WIFI },
                            onOpenBluetooth = { currentScreen = AppScreen.BLUETOOTH },
                            onOpenLiveList = { currentScreen = AppScreen.LIVE_LIST },
                            onOpenDevice = { currentScreen = AppScreen.DEVICE },
                            onOpenQuickCommands = { currentScreen = AppScreen.QUICK_COMMANDS },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.WIFI -> {
                        WifiScreen(
                            status = status,
                            lines = lines,
                            lastSent = lastSent,
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onSendCommand = { cmd -> viewModel.send(cmd) },
                            onOpenTargets = { currentScreen = AppScreen.LIVE_LIST },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.BLUETOOTH -> {
                        BluetoothScreen(
                            status = status,
                            lines = lines,
                            lastSent = lastSent,
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onSendCommand = { cmd -> viewModel.send(cmd) },
                            onOpenTargets = { currentScreen = AppScreen.LIVE_LIST },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.DEVICE -> {
                        DeviceScreen(
                            status = status,
                            lines = lines,
                            lastSent = lastSent,
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onSendCommand = { cmd -> viewModel.send(cmd) },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.QUICK_COMMANDS -> {
                        QuickCommandsScreen(
                            status = status,
                            lines = lines,
                            lastSent = lastSent,
                            commands = quickCommands,
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onSendCommand = { cmd -> viewModel.send(cmd) },
                            onAddCustomCommand = { label, cmd ->
                                viewModel.addCustomCommand(label, cmd)
                            },
                            onUpdateCommand = { id, label, cmd ->
                                viewModel.updateCommand(id, label, cmd)
                            },
                            onDeleteCommand = { id -> viewModel.deleteCommand(id) },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.LIVE_LIST -> {
                        LiveListScreen(
                            status = status,
                            lines = lines,
                            lineSequence = lineSequence,
                            snapshotSequence = snapshotSeq,
                            lastSent = lastSent,
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onRefresh = { flag -> viewModel.refreshLiveList(flag) },
                            onSelectIndex = { flag, idx -> viewModel.selectLiveListIndex(flag, idx) },
                            onSendCommand = { cmd -> viewModel.send(cmd) },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.TERMINAL -> {
                        TerminalScreen(
                            status = status,
                            lines = lines,
                            lineSequence = lineSequence,
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onSendRaw = { raw -> viewModel.send(raw) },
                            onClearLog = { viewModel.clearLog() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleUsbIntent(intent)
    }
}
