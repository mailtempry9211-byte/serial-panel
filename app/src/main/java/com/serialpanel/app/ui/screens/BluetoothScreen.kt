package com.serialpanel.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.serial.TxEvent
import com.serialpanel.app.ui.components.CommandActionCard
import com.serialpanel.app.ui.components.CompactStatusPill
import com.serialpanel.app.ui.components.LiveLogFooter
import com.serialpanel.app.ui.components.SectionHeader
import com.serialpanel.app.ui.components.StopScanTopButton
import com.serialpanel.app.ui.theme.PanelColors
import kotlinx.coroutines.launch

private data class BtCmdSpec(
    val title: String,
    val command: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector
)

private enum class BtPromptKind {
    SPOOF_AIRTAG,
    FINDMY_SOUND
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothScreen(
    status: ConnectionStatus,
    lines: List<String>,
    lastSent: TxEvent?,
    onBack: () -> Unit,
    onConnectToggle: () -> Unit,
    onSendCommand: (String) -> Boolean,
    onOpenTargets: () -> Unit,
    onOpenTerminal: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activePrompt by remember { mutableStateOf<BtPromptKind?>(null) }

    fun trigger(cmd: String) {
        val sent = onSendCommand(cmd)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (sent) "Sent: $cmd" else "Not connected — connect USB device first"
            )
        }
    }

    val sniffCommands = remember {
        listOf(
            BtCmdSpec("Sniff All Bluetooth / BLE", "sniffbt", "Scan nearby BLE advertisements", PanelColors.Primary, Icons.Rounded.BluetoothSearching),
            BtCmdSpec("Sniff AirTags", "sniffbt -t airtag", "Detect Apple FindMy / AirTag trackers", PanelColors.Primary, Icons.Rounded.Radar),
            BtCmdSpec("Sniff iBeacons", "sniffbt -t ibeacon", "Detect Apple iBeacon frames", PanelColors.Secondary, Icons.Rounded.Bluetooth),
            BtCmdSpec("Sniff Flipper Zero", "sniffbt -t flipper", "Detect nearby Flipper Zero BLE", Color(0xFFF97316), Icons.Rounded.BluetoothSearching),
            BtCmdSpec("Sniff Flock", "sniffbt -t flock", "Detect Flock BLE devices", Color(0xFFF97316), Icons.Rounded.BluetoothSearching),
            BtCmdSpec("Sniff Meta Glasses", "sniffbt -t meta", "Detect Meta Ray-Ban BLE beacons", PanelColors.Primary, Icons.Rounded.Bluetooth),
            BtCmdSpec("Sniff CC Skimmers", "sniffskim", "Detect suspicious BT skimmer modules", PanelColors.Error, Icons.Rounded.Radar),
            BtCmdSpec("Recon BLE", "recon ble", "Background BLE recon mode", PanelColors.Secondary, Icons.Rounded.Radar),
            BtCmdSpec("Stop BLE Scan / Spam", "stopscan", "Stops active BLE operation", PanelColors.Error, Icons.Rounded.StopCircle)
        )
    }

    val spamCommands = remember {
        val spamAccent = Color(0xFFEC4899)
        listOf(
            BtCmdSpec("Sour Apple (iOS)", "blespam -t sourapple", "Apple BLE action spam", spamAccent, Icons.Rounded.NotificationsActive),
            BtCmdSpec("Apple Juice", "blespam -t applejuice", "Apple proximity pairing spam", spamAccent, Icons.Rounded.NotificationsActive),
            BtCmdSpec("Google Fast Pair", "blespam -t google", "Android Fast Pair advertisement spam", PanelColors.Secondary, Icons.Rounded.NotificationsActive),
            BtCmdSpec("Samsung BLE Spam", "blespam -t samsung", "Samsung Buds / Watch pairing spam", PanelColors.Primary, Icons.Rounded.NotificationsActive),
            BtCmdSpec("Windows SwiftPair", "blespam -t windows", "Windows Swift Pair popup spam", PanelColors.Primary, Icons.Rounded.NotificationsActive),
            BtCmdSpec("Flipper BLE Spam", "blespam -t flipper", "Flipper advertisement spam", Color(0xFFF97316), Icons.Rounded.NotificationsActive),
            BtCmdSpec("Spam All Platforms", "blespam -t all", "Cycle all BLE spam payloads", PanelColors.Error, Icons.Rounded.NotificationsActive),
            BtCmdSpec("Stop BLE Spam", "stopscan", "Immediately stop BLE spam", PanelColors.Error, Icons.Rounded.StopCircle)
        )
    }

    val tabs = listOf("Sniffers", "BLE Spam", "AirTag & Lists")

    Scaffold(
        containerColor = PanelColors.Background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PanelColors.Background,
                    titleContentColor = PanelColors.TextPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PanelColors.TextPrimary
                        )
                    }
                },
                title = {
                    Text(text = "Bluetooth", style = MaterialTheme.typography.titleLarge)
                },
                actions = {
                    StopScanTopButton(onClick = { trigger("stopscan") })
                    Spacer(modifier = Modifier.width(6.dp))
                    CompactStatusPill(status = status, onClick = onConnectToggle)
                    Spacer(modifier = Modifier.width(8.dp))
                }
            )
        },
        bottomBar = {
            LiveLogFooter(
                lines = lines,
                lastSent = lastSent,
                onOpenTerminal = onOpenTerminal
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = PanelColors.Surface,
                contentColor = PanelColors.Primary
            ) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item { SectionHeader("Bluetooth & BLE Sniffers") }
                        items(sniffCommands) { cmd ->
                            CommandActionCard(
                                title = cmd.title,
                                command = cmd.command,
                                subtitle = cmd.subtitle,
                                accent = cmd.accent,
                                icon = cmd.icon,
                                onClick = { trigger(cmd.command) }
                            )
                        }
                    }

                    1 -> {
                        item { SectionHeader("BLE Advertisement Spam", accent = PanelColors.Warning) }
                        items(spamCommands) { cmd ->
                            CommandActionCard(
                                title = cmd.title,
                                command = cmd.command,
                                subtitle = cmd.subtitle,
                                accent = cmd.accent,
                                icon = cmd.icon,
                                onClick = { trigger(cmd.command) }
                            )
                        }
                    }

                    2 -> {
                        item { SectionHeader("Captured BLE Lists") }
                        item {
                            CommandActionCard(
                                title = "List BLE Devices",
                                command = "list -b",
                                subtitle = "Print scanned BLE devices to log",
                                accent = PanelColors.Primary,
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                onClick = { trigger("list -b") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "List AirTags",
                                command = "list -t",
                                subtitle = "Print captured AirTags to log",
                                accent = PanelColors.Primary,
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                onClick = { trigger("list -t") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "List Flippers",
                                command = "list -f",
                                subtitle = "Print captured Flipper Zeros",
                                accent = Color(0xFFF97316),
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                onClick = { trigger("list -f") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Open Interactive Targets View",
                                command = "Targets & Lists",
                                subtitle = "Browse BLE, AirTag & Flipper rows visually",
                                accent = PanelColors.Secondary,
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                onClick = onOpenTargets
                            )
                        }
                        item { SectionHeader("AirTag & FindMy Tools") }
                        item {
                            CommandActionCard(
                                title = "Spoof AirTag by Index...",
                                command = "spoofat -t <index>",
                                subtitle = "Spoof AirTag captured in list -t",
                                accent = PanelColors.Warning,
                                icon = Icons.Rounded.Bluetooth,
                                onClick = { activePrompt = BtPromptKind.SPOOF_AIRTAG }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Play FindMy Sound...",
                                command = "findmy -t <index>",
                                subtitle = "Trigger FindMy sound on AirTag index",
                                accent = PanelColors.Secondary,
                                icon = Icons.Rounded.NotificationsActive,
                                onClick = { activePrompt = BtPromptKind.FINDMY_SOUND }
                            )
                        }
                    }
                }
            }
        }
    }

    activePrompt?.let { kind ->
        var indexInput by remember { mutableStateOf("") }
        val title = if (kind == BtPromptKind.SPOOF_AIRTAG) "Spoof AirTag" else "FindMy Sound"
        AlertDialog(
            onDismissRequest = { activePrompt = null },
            containerColor = PanelColors.Surface,
            title = { Text(title, color = PanelColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = indexInput,
                    onValueChange = { indexInput = it },
                    label = { Text("AirTag Index (from list -t)") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idx = indexInput.trim()
                        val cmd = if (kind == BtPromptKind.SPOOF_AIRTAG) "spoofat -t $idx" else "findmy -t $idx"
                        activePrompt = null
                        trigger(cmd)
                    },
                    enabled = indexInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PanelColors.Primary,
                        contentColor = PanelColors.OnPrimary
                    )
                ) {
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = { activePrompt = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
