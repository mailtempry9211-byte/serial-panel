package com.serialpanel.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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

private data class WifiCmdSpec(
    val title: String,
    val command: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector
)

private enum class WifiPromptKind {
    FOXHUNT_AP,
    PORT_SCAN_IP,
    EVIL_PORTAL_HTML,
    KARMA_PROBE,
    ADD_SSID,
    CLONE_AP_MAC,
    CLONE_STA_MAC,
    JOIN_WIFI,
    CSI_START
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WifiScreen(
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
    var selectedChannel by rememberSaveable { mutableIntStateOf(1) }
    var activePrompt by remember { mutableStateOf<WifiPromptKind?>(null) }

    fun trigger(cmd: String) {
        val sent = onSendCommand(cmd)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (sent) "Sent: $cmd" else "Not connected — connect USB device first"
            )
        }
    }

    val scannerCommands = remember {
        listOf(
            WifiCmdSpec("Scan All (APs + Stations)", "scanall", "Modern Marauder v1.x+ full WiFi scan", PanelColors.Primary, Icons.Rounded.Wifi),
            WifiCmdSpec("Stop Active Scan / Task", "stopscan", "Stops current scan, sniff, or attack", PanelColors.Error, Icons.Rounded.StopCircle),
            WifiCmdSpec("Scan APs (Legacy Firmware)", "scanap", "For older Marauder builds (< v1.0)", PanelColors.Primary, Icons.Rounded.Wifi),
            WifiCmdSpec("Scan Stations (Legacy)", "scansta", "For older Marauder builds (< v1.0)", PanelColors.Primary, Icons.Rounded.Radar),
            WifiCmdSpec("Packet Count Monitor", "packetcount", "Live packet rate scan", PanelColors.Secondary, Icons.Rounded.Sensors),
            WifiCmdSpec("Ping Scan", "pingscan", "Sweep connected subnet for live hosts", PanelColors.Secondary, Icons.Rounded.Radar),
            WifiCmdSpec("ARP Scan", "arpscan", "Discover LAN MAC/IP devices", PanelColors.Secondary, Icons.Rounded.Radar),
            WifiCmdSpec("Port Scan (All Hosts)", "portscan -a", "Scan common ports across discovered IPs", PanelColors.Warning, Icons.Rounded.Radar),
            WifiCmdSpec("MAC Tracker", "mactrack", "Track target MAC signal over time", PanelColors.Primary, Icons.Rounded.Sensors),
            WifiCmdSpec("Wardrive", "wardrive", "Log APs with GPS coordinates to SD", PanelColors.Secondary, Icons.Rounded.Wifi),
            WifiCmdSpec("Recon WiFi", "recon wifi", "Start background WiFi recon mode", PanelColors.Primary, Icons.Rounded.Radar),
            WifiCmdSpec("Recon Stop", "recon stop", "Stop active recon session", PanelColors.Error, Icons.Rounded.StopCircle)
        )
    }

    val snifferCommands = remember {
        listOf(
            WifiCmdSpec("Sniff Beacons", "sniffbeacon", "Capture AP beacon management frames", PanelColors.Primary, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff Probes", "sniffprobe", "Capture client probe requests", PanelColors.Primary, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff Deauths", "sniffdeauth", "Detect deauthentication frames", PanelColors.Warning, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff PMKID", "sniffpmkid", "Passive PMKID handshake capture", PanelColors.Secondary, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff PMKID + Deauth", "sniffpmkid -d", "Active PMKID capture with deauth", PanelColors.Warning, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff PMKID (Selected APs)", "sniffpmkid -l", "Capture PMKID for selected AP list only", PanelColors.Secondary, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff Raw Packets", "sniffraw", "Capture raw 802.11 frames", PanelColors.Primary, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff Pwnagotchi", "sniffpwn", "Detect nearby Pwnagotchi units", PanelColors.Primary, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff PineScan", "sniffpinescan", "Detect WiFi Pineapple beacons", PanelColors.Warning, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff MultiSSID", "sniffmultissid", "Detect multi-SSID beacon anomalies", PanelColors.Warning, Icons.Rounded.Sensors),
            WifiCmdSpec("Sniff SAE (WPA3)", "sniffsae", "Capture WPA3 SAE authentication frames", PanelColors.Secondary, Icons.Rounded.Sensors),
            WifiCmdSpec("Remote ID Scan (Drones)", "remoteid scan", "Scan FAA/ASTM drone Remote ID beacons", PanelColors.Primary, Icons.Rounded.Radar),
            WifiCmdSpec("Remote ID List", "remoteid list", "List captured Remote ID drones", PanelColors.Primary, Icons.Rounded.Radar)
        )
    }

    val attackCommands = remember {
        val atkAccent = Color(0xFFF97316)
        listOf(
            WifiCmdSpec("Deauth (Selected APs)", "attack -t deauth", "Requires APs selected in Targets", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Deauth Targeted (Stations)", "attack -t deauth -c", "Deauth selected AP stations", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Beacon Spam (SSID List)", "attack -t beacon -l", "Broadcast custom/generated SSIDs", atkAccent, Icons.Rounded.SettingsInputAntenna),
            WifiCmdSpec("Beacon Spam (Random)", "attack -t beacon -r", "Broadcast random SSIDs", atkAccent, Icons.Rounded.SettingsInputAntenna),
            WifiCmdSpec("Beacon Spam (Scanned APs)", "attack -t beacon -a", "Clone scanned APs from list", atkAccent, Icons.Rounded.SettingsInputAntenna),
            WifiCmdSpec("Beacon Spam (Funny)", "attack -t funny", "Broadcast built-in funny SSIDs", atkAccent, Icons.Rounded.SettingsInputAntenna),
            WifiCmdSpec("Beacon Spam (Rickroll)", "attack -t rickroll", "Broadcast Rickroll lyric SSIDs", atkAccent, Icons.Rounded.SettingsInputAntenna),
            WifiCmdSpec("Probe Flood", "attack -t probe", "Broadcast probe request flood", atkAccent, Icons.Rounded.Bolt),
            WifiCmdSpec("Bad Msg (All Stations)", "attack -t badmsg", "Association/EAPOL test against all stations", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Bad Msg (Targeted)", "attack -t badmsg -c", "Targeted Bad Msg against selected stations", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Sleep Attack (All)", "attack -t sleep", "Power-save sleep attack against all", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Sleep Attack (Targeted)", "attack -t sleep -c", "Targeted sleep attack on selected stations", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("SAE Flood", "attack -t sae", "WPA3 SAE authentication flood", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("CSA Attack", "attack -t csa", "Channel Switch Announcement attack", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Quiet Attack", "attack -t quiet", "802.11h Quiet element attack", PanelColors.Error, Icons.Rounded.Bolt),
            WifiCmdSpec("Start Evil Portal", "evilportal -c start", "Starts captive portal using current HTML", Color(0xFFA78BFA), Icons.Rounded.SettingsInputAntenna)
        )
    }

    val tabs = listOf("Scanners", "Sniffers", "Attacks", "Tools")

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
                    Text(text = "WiFi", style = MaterialTheme.typography.titleLarge)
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
                        item { SectionHeader("WiFi Scanners") }
                        items(scannerCommands) { cmd ->
                            CommandActionCard(
                                title = cmd.title,
                                command = cmd.command,
                                subtitle = cmd.subtitle,
                                accent = cmd.accent,
                                icon = cmd.icon,
                                onClick = { trigger(cmd.command) }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Port Scan Target IP...",
                                command = "portscan -t <ip_index>",
                                subtitle = "Enter IP index from list -i",
                                accent = PanelColors.Warning,
                                icon = Icons.Rounded.Radar,
                                onClick = { activePrompt = WifiPromptKind.PORT_SCAN_IP }
                            )
                        }
                    }

                    1 -> {
                        item { SectionHeader("Packet & Frame Sniffers") }
                        items(snifferCommands) { cmd ->
                            CommandActionCard(
                                title = cmd.title,
                                command = cmd.command,
                                subtitle = cmd.subtitle,
                                accent = cmd.accent,
                                icon = cmd.icon,
                                onClick = { trigger(cmd.command) }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Foxhunt (AP Signal Meter)...",
                                command = "foxhunt -w <ap_index>",
                                subtitle = "Track RSSI of a specific AP index",
                                accent = PanelColors.Secondary,
                                icon = Icons.Rounded.Sensors,
                                onClick = { activePrompt = WifiPromptKind.FOXHUNT_AP }
                            )
                        }
                    }

                    2 -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PanelColors.SurfaceElevated,
                                border = BorderStroke(1.dp, PanelColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Need to pick targets first?",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PanelColors.TextSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onOpenTargets) {
                                        Text("Open Targets")
                                    }
                                }
                            }
                        }
                        item { SectionHeader("WiFi Attacks & Evil Portal", accent = PanelColors.Error) }
                        items(attackCommands) { cmd ->
                            CommandActionCard(
                                title = cmd.title,
                                command = cmd.command,
                                subtitle = cmd.subtitle,
                                accent = cmd.accent,
                                icon = cmd.icon,
                                onClick = { trigger(cmd.command) }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Evil Portal with Custom HTML...",
                                command = "evilportal -c start -w <html.html>",
                                subtitle = "Specify HTML file on SD card",
                                accent = Color(0xFFA78BFA),
                                icon = Icons.Rounded.SettingsInputAntenna,
                                onClick = { activePrompt = WifiPromptKind.EVIL_PORTAL_HTML }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Karma Attack (Probe Index)...",
                                command = "karma -p <probe_index>",
                                subtitle = "Respond to a probe index from list -p",
                                accent = Color(0xFFF97316),
                                icon = Icons.Rounded.Bolt,
                                onClick = { activePrompt = WifiPromptKind.KARMA_PROBE }
                            )
                        }
                    }

                    3 -> {
                        item { SectionHeader("WiFi Channel") }
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PanelColors.Surface,
                                border = BorderStroke(1.dp, PanelColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Select Channel (2.4 GHz)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PanelColors.TextPrimary
                                        )
                                        TextButton(onClick = { trigger("channel") }) {
                                            Text("Read")
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        (1..14).forEach { ch ->
                                            FilterChip(
                                                selected = selectedChannel == ch,
                                                onClick = {
                                                    selectedChannel = ch
                                                    trigger("channel -s $ch")
                                                },
                                                label = { Text("$ch") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = PanelColors.Primary.copy(alpha = 0.25f),
                                                    selectedLabelColor = PanelColors.Primary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item { SectionHeader("SSID Generator") }
                        item {
                            CommandActionCard(
                                title = "Generate 10 Random SSIDs",
                                command = "ssid -a -g 10",
                                subtitle = "Populate SSID list for beacon spam",
                                accent = PanelColors.Primary,
                                icon = Icons.Rounded.Build,
                                onClick = { trigger("ssid -a -g 10") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Add Custom SSID...",
                                command = "ssid -a -n <name>",
                                subtitle = "Append a custom SSID to list -s",
                                accent = PanelColors.Primary,
                                icon = Icons.Rounded.Build,
                                onClick = { activePrompt = WifiPromptKind.ADD_SSID }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Clear SSIDs",
                                command = "clearlist -s",
                                subtitle = "Clear generated/custom SSID list",
                                accent = PanelColors.Error,
                                icon = Icons.Rounded.StopCircle,
                                onClick = { trigger("clearlist -s") }
                            )
                        }

                        item { SectionHeader("MAC Spoofing & Join WiFi") }
                        item {
                            CommandActionCard(
                                title = "Randomize AP MAC",
                                command = "randapmac",
                                subtitle = "Generate random BSSID MAC",
                                accent = PanelColors.Secondary,
                                icon = Icons.Rounded.Build,
                                onClick = { trigger("randapmac") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Randomize Station MAC",
                                command = "randstamac",
                                subtitle = "Generate random client MAC",
                                accent = PanelColors.Secondary,
                                icon = Icons.Rounded.Build,
                                onClick = { trigger("randstamac") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Clone AP MAC...",
                                command = "cloneapmac -a <index>",
                                subtitle = "Clone MAC from AP index",
                                accent = PanelColors.Warning,
                                icon = Icons.Rounded.Build,
                                onClick = { activePrompt = WifiPromptKind.CLONE_AP_MAC }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Clone Station MAC...",
                                command = "clonestamac -s <index>",
                                subtitle = "Clone MAC from Station index",
                                accent = PanelColors.Warning,
                                icon = Icons.Rounded.Build,
                                onClick = { activePrompt = WifiPromptKind.CLONE_STA_MAC }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Join Saved WiFi",
                                command = "join -s",
                                subtitle = "Connect using saved WiFi credentials",
                                accent = PanelColors.Secondary,
                                icon = Icons.Rounded.Wifi,
                                onClick = { trigger("join -s") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "Join AP by Index & Password...",
                                command = "join -a <index> -p <password>",
                                subtitle = "Connect ESP32 to an AP from list -a",
                                accent = PanelColors.Primary,
                                icon = Icons.Rounded.Wifi,
                                onClick = { activePrompt = WifiPromptKind.JOIN_WIFI }
                            )
                        }

                        item { SectionHeader("CSI Motion Monitor") }
                        item {
                            CommandActionCard(
                                title = "Start CSI Motion...",
                                command = "csimotion start <ap_index>",
                                subtitle = "Monitor WiFi Channel State Information",
                                accent = PanelColors.Primary,
                                icon = Icons.Rounded.Sensors,
                                onClick = { activePrompt = WifiPromptKind.CSI_START }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "CSI Motion Status",
                                command = "csimotion status",
                                subtitle = "Check active CSI session",
                                accent = PanelColors.Secondary,
                                icon = Icons.Rounded.Sensors,
                                onClick = { trigger("csimotion status") }
                            )
                        }
                        item {
                            CommandActionCard(
                                title = "CSI Recalibrate",
                                command = "csimotion recalibrate",
                                subtitle = "Recalibrate baseline CSI",
                                accent = PanelColors.Warning,
                                icon = Icons.Rounded.Build,
                                onClick = { trigger("csimotion recalibrate") }
                            )
                        }
                    }
                }
            }
        }
    }

    activePrompt?.let { kind ->
        WifiParamDialog(
            kind = kind,
            onDismiss = { activePrompt = null },
            onSubmit = { cmd ->
                activePrompt = null
                trigger(cmd)
            }
        )
    }
}

@Composable
private fun WifiParamDialog(
    kind: WifiPromptKind,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var field1 by remember { mutableStateOf("") }
    var field2 by remember { mutableStateOf("") }

    val (title, label1, placeholder1) = when (kind) {
        WifiPromptKind.FOXHUNT_AP -> Triple("Foxhunt AP", "AP Index", "0")
        WifiPromptKind.PORT_SCAN_IP -> Triple("Port Scan Target", "IP Index (from list -i)", "0")
        WifiPromptKind.EVIL_PORTAL_HTML -> Triple("Evil Portal HTML", "HTML Filename", "index.html")
        WifiPromptKind.KARMA_PROBE -> Triple("Karma Attack", "Probe Index (from list -p)", "0")
        WifiPromptKind.ADD_SSID -> Triple("Add Custom SSID", "SSID Name", "MyTestWiFi")
        WifiPromptKind.CLONE_AP_MAC -> Triple("Clone AP MAC", "AP Index", "0")
        WifiPromptKind.CLONE_STA_MAC -> Triple("Clone Station MAC", "Station Index", "0")
        WifiPromptKind.JOIN_WIFI -> Triple("Join WiFi AP", "AP Index (from list -a)", "0")
        WifiPromptKind.CSI_START -> Triple("Start CSI Motion", "AP Index", "0")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelColors.Surface,
        title = { Text(title, color = PanelColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = field1,
                    onValueChange = { field1 = it },
                    label = { Text(label1) },
                    placeholder = { Text(placeholder1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (kind == WifiPromptKind.JOIN_WIFI) {
                    OutlinedTextField(
                        value = field2,
                        onValueChange = { field2 = it },
                        label = { Text("Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v1 = field1.trim()
                    val cmd = when (kind) {
                        WifiPromptKind.FOXHUNT_AP -> "foxhunt -w $v1"
                        WifiPromptKind.PORT_SCAN_IP -> "portscan -t $v1"
                        WifiPromptKind.EVIL_PORTAL_HTML -> "evilportal -c start -w $v1"
                        WifiPromptKind.KARMA_PROBE -> "karma -p $v1"
                        WifiPromptKind.ADD_SSID -> "ssid -a -n \"$v1\""
                        WifiPromptKind.CLONE_AP_MAC -> "cloneapmac -a $v1"
                        WifiPromptKind.CLONE_STA_MAC -> "clonestamac -s $v1"
                        WifiPromptKind.JOIN_WIFI -> "join -a $v1 -p ${field2}"
                        WifiPromptKind.CSI_START -> "csimotion start $v1"
                    }
                    onSubmit(cmd)
                },
                enabled = field1.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PanelColors.Primary,
                    contentColor = PanelColors.OnPrimary
                )
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
