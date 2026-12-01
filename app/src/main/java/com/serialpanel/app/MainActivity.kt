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
import com.serialpanel.app.ui.screens.HomeScreen
import com.serialpanel.app.ui.screens.LiveListScreen
import com.serialpanel.app.ui.screens.QuickCommandsScreen
import com.serialpanel.app.ui.screens.TerminalScreen
import com.serialpanel.app.ui.theme.SerialPanelTheme

enum class AppScreen {
    HOME,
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
                            onConnectClick = { viewModel.connect() },
                            onDisconnectClick = { viewModel.disconnect() },
                            onOpenQuickCommands = { currentScreen = AppScreen.QUICK_COMMANDS },
                            onOpenLiveList = { currentScreen = AppScreen.LIVE_LIST },
                            onOpenTerminal = { currentScreen = AppScreen.TERMINAL }
                        )
                    }

                    AppScreen.QUICK_COMMANDS -> {
                        QuickCommandsScreen(
                            status = status,
                            lines = lines,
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
                            onBack = { currentScreen = AppScreen.HOME },
                            onConnectToggle = { viewModel.toggleConnect() },
                            onRefresh = { viewModel.refreshLiveList() },
                            onSelectIndex = { idx -> viewModel.selectLiveListIndex(idx) },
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
