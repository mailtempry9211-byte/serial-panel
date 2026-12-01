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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceScreen(
    status: ConnectionStatus,
    lines: List<String>,
    lastSent: TxEvent?,
    onBack: () -> Unit,
    onConnectToggle: () -> Unit,
    onSendCommand: (String) -> Boolean,
    onOpenTerminal: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedBrightness by rememberSaveable { mutableIntStateOf(7) }
    var showLsDialog by remember { mutableStateOf(false) }

    fun trigger(cmd: String) {
        val sent = onSendCommand(cmd)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (sent) "Sent: $cmd" else "Not connected — connect USB device first"
            )
        }
    }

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
                    Text(text = "Device & Admin", style = MaterialTheme.typography.titleLarge)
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { SectionHeader("System & Firmware") }
            item {
                CommandActionCard(
                    title = "Device & Firmware Info",
                    command = "info",
                    subtitle = "Show firmware version, board target & free heap",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.Info,
                    onClick = { trigger("info") }
                )
            }
            item {
                CommandActionCard(
                    title = "Show Firmware Help",
                    command = "help",
                    subtitle = "List all CLI commands supported by your board",
                    accent = PanelColors.Secondary,
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    onClick = { trigger("help") }
                )
            }
            item {
                CommandActionCard(
                    title = "View Settings",
                    command = "settings",
                    subtitle = "Print current JSON settings",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.Settings,
                    onClick = { trigger("settings") }
                )
            }
            item {
                CommandActionCard(
                    title = "Reset Settings to Default",
                    command = "settings -r",
                    subtitle = "Restore default SPIFFS settings",
                    accent = PanelColors.Warning,
                    icon = Icons.Rounded.Settings,
                    onClick = { trigger("settings -r") }
                )
            }
            item {
                CommandActionCard(
                    title = "Reboot ESP32",
                    command = "reboot",
                    subtitle = "Restart the microcontroller",
                    accent = PanelColors.Error,
                    icon = Icons.Rounded.RestartAlt,
                    onClick = { trigger("reboot") }
                )
            }

            item { SectionHeader("LED & Display") }
            item {
                CommandActionCard(
                    title = "LED Rainbow Mode",
                    command = "led -p rainbow",
                    subtitle = "Enable NeoPixel rainbow effect",
                    accent = Color(0xFFA78BFA),
                    icon = Icons.Rounded.Lightbulb,
                    onClick = { trigger("led -p rainbow") }
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PanelColors.Surface,
                    border = BorderStroke(1.dp, PanelColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "LED Color Presets",
                            style = MaterialTheme.typography.titleMedium,
                            color = PanelColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Cyan" to "#00FFFF",
                                "Green" to "#00FF00",
                                "Red" to "#FF0000",
                                "Blue" to "#0066FF",
                                "Off" to "#000000"
                            ).forEach { (name, hex) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { trigger("led -s $hex") },
                                    label = { Text(name) }
                                )
                            }
                        }
                    }
                }
            }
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
                                text = "Screen Brightness (0–9)",
                                style = MaterialTheme.typography.titleMedium,
                                color = PanelColors.TextPrimary
                            )
                            TextButton(onClick = { trigger("brightness -c") }) {
                                Icon(Icons.Rounded.Brightness6, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cycle")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (0..9).forEach { level ->
                                FilterChip(
                                    selected = selectedBrightness == level,
                                    onClick = {
                                        selectedBrightness = level
                                        trigger("brightness -s $level")
                                    },
                                    label = { Text("$level") },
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

            item { SectionHeader("GPS & Wardrive") }
            item {
                CommandActionCard(
                    title = "GPS Data",
                    command = "gpsdata",
                    subtitle = "Stream live GPS coordinates & status",
                    accent = PanelColors.Secondary,
                    icon = Icons.Rounded.GpsFixed,
                    onClick = { trigger("gpsdata") }
                )
            }
            item {
                CommandActionCard(
                    title = "GPS Fix Status",
                    command = "gps -g fix",
                    subtitle = "Check GPS fix state",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.GpsFixed,
                    onClick = { trigger("gps -g fix") }
                )
            }
            item {
                CommandActionCard(
                    title = "GPS Satellites",
                    command = "gps -g sat",
                    subtitle = "Show visible satellite count",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.GpsFixed,
                    onClick = { trigger("gps -g sat") }
                )
            }
            item {
                CommandActionCard(
                    title = "NMEA Stream",
                    command = "nmea",
                    subtitle = "Print raw GPS NMEA sentences",
                    accent = PanelColors.Secondary,
                    icon = Icons.Rounded.GpsFixed,
                    onClick = { trigger("nmea") }
                )
            }
            item {
                CommandActionCard(
                    title = "GPS Tracker Start",
                    command = "gpstracker -c start",
                    subtitle = "Start GPX tracking log",
                    accent = PanelColors.Secondary,
                    icon = Icons.Rounded.GpsFixed,
                    onClick = { trigger("gpstracker -c start") }
                )
            }
            item {
                CommandActionCard(
                    title = "GPS Tracker Stop",
                    command = "gpstracker -c stop",
                    subtitle = "Stop GPX tracking log",
                    accent = PanelColors.Error,
                    icon = Icons.Rounded.GpsFixed,
                    onClick = { trigger("gpstracker -c stop") }
                )
            }

            item { SectionHeader("SD Card & Storage") }
            item {
                CommandActionCard(
                    title = "List SD Root",
                    command = "ls /",
                    subtitle = "Show files in SD root directory",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.Folder,
                    onClick = { trigger("ls /") }
                )
            }
            item {
                CommandActionCard(
                    title = "List SD Folder...",
                    command = "ls <directory>",
                    subtitle = "Browse a specific SD path",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.Folder,
                    onClick = { showLsDialog = true }
                )
            }
            item {
                CommandActionCard(
                    title = "Save APs to SD",
                    command = "save -a",
                    subtitle = "Save discovered APs",
                    accent = PanelColors.Secondary,
                    icon = Icons.Rounded.Save,
                    onClick = { trigger("save -a") }
                )
            }
            item {
                CommandActionCard(
                    title = "Load APs from SD",
                    command = "load -a",
                    subtitle = "Load saved AP list",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.Save,
                    onClick = { trigger("load -a") }
                )
            }
            item {
                CommandActionCard(
                    title = "Save SSIDs to SD",
                    command = "save -s",
                    subtitle = "Save SSID list",
                    accent = PanelColors.Secondary,
                    icon = Icons.Rounded.Save,
                    onClick = { trigger("save -s") }
                )
            }
            item {
                CommandActionCard(
                    title = "Load SSIDs from SD",
                    command = "load -s",
                    subtitle = "Load saved SSID list",
                    accent = PanelColors.Primary,
                    icon = Icons.Rounded.Save,
                    onClick = { trigger("load -s") }
                )
            }
        }
    }

    if (showLsDialog) {
        var dirPath by remember { mutableStateOf("/") }
        AlertDialog(
            onDismissRequest = { showLsDialog = false },
            containerColor = PanelColors.Surface,
            title = { Text("List SD Directory", color = PanelColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = dirPath,
                    onValueChange = { dirPath = it },
                    label = { Text("Directory Path") },
                    placeholder = { Text("/pcaps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val path = dirPath.trim().ifEmpty { "/" }
                        showLsDialog = false
                        trigger("ls $path")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PanelColors.Primary,
                        contentColor = PanelColors.OnPrimary
                    )
                ) {
                    Text("List")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
