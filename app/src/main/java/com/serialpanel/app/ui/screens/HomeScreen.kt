package com.serialpanel.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.serial.TxEvent
import com.serialpanel.app.ui.components.ConnectionStatusBar
import com.serialpanel.app.ui.components.LiveLogFooter
import com.serialpanel.app.ui.theme.PanelColors
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    status: ConnectionStatus,
    lines: List<String>,
    lastSent: TxEvent?,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSendCommand: (String) -> Boolean,
    onOpenWifi: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenLiveList: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenQuickCommands: () -> Unit,
    onOpenTerminal: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun quickSend(cmd: String) {
        val sent = onSendCommand(cmd)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (sent) "Sent: $cmd" else "Not connected — plug in USB device first"
            )
        }
    }

    Scaffold(
        containerColor = PanelColors.Background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Serial Panel",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PanelColors.TextPrimary
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PanelColors.SurfaceElevated,
                    border = BorderStroke(1.dp, PanelColors.Border)
                ) {
                    Text(
                        text = "115200 8N1",
                        style = MaterialTheme.typography.labelSmall,
                        color = PanelColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ConnectionStatusBar(
                status = status,
                onConnectClick = onConnectClick,
                onDisconnectClick = onDisconnectClick
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { quickSend("scanall") },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PanelColors.SurfaceElevated,
                        contentColor = PanelColors.Primary
                    )
                ) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Scan All", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = { quickSend("stopscan") },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF3A1D22),
                        contentColor = PanelColors.Error
                    )
                ) {
                    Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stop", maxLines = 1)
                }

                FilledTonalButton(
                    onClick = { quickSend("info") },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PanelColors.SurfaceElevated,
                        contentColor = PanelColors.Secondary
                    )
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Info", maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NavCard(
                        title = "WiFi",
                        subtitle = "Scanners, Sniffers, Attacks, Tools",
                        icon = Icons.Rounded.Wifi,
                        accent = PanelColors.Primary,
                        onClick = onOpenWifi,
                        modifier = Modifier.height(142.dp)
                    )
                }
                item {
                    NavCard(
                        title = "Bluetooth",
                        subtitle = "BLE Sniff, Spam, AirTag",
                        icon = Icons.Rounded.Bluetooth,
                        accent = Color(0xFF60A5FA),
                        onClick = onOpenBluetooth,
                        modifier = Modifier.height(142.dp)
                    )
                }
                item {
                    NavCard(
                        title = "Live List",
                        subtitle = "APs, Stations, SSIDs, BLE",
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        accent = PanelColors.Secondary,
                        onClick = onOpenLiveList,
                        modifier = Modifier.height(142.dp)
                    )
                }
                item {
                    NavCard(
                        title = "Device & Admin",
                        subtitle = "Settings, LED, GPS, SD",
                        icon = Icons.Rounded.DeveloperBoard,
                        accent = PanelColors.Warning,
                        onClick = onOpenDevice,
                        modifier = Modifier.height(142.dp)
                    )
                }
                item {
                    NavCard(
                        title = "Quick Commands",
                        subtitle = "Presets & custom buttons",
                        icon = Icons.Rounded.Bolt,
                        accent = Color(0xFFF472B6),
                        onClick = onOpenQuickCommands,
                        modifier = Modifier.height(138.dp)
                    )
                }
                item {
                    NavCard(
                        title = "Terminal",
                        subtitle = "Raw console & copy/clear",
                        icon = Icons.Rounded.Terminal,
                        accent = Color(0xFFA78BFA),
                        onClick = onOpenTerminal,
                        modifier = Modifier.height(138.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = PanelColors.Surface
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier
                        .padding(9.dp)
                        .fillMaxSize()
                )
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PanelColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PanelColors.TextSecondary,
                    maxLines = 2
                )
            }
        }
    }
}
