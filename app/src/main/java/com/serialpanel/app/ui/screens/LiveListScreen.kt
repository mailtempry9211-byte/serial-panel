package com.serialpanel.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.serial.LiveListParser
import com.serialpanel.app.serial.LiveListRow
import com.serialpanel.app.serial.TxEvent
import com.serialpanel.app.ui.components.CompactStatusPill
import com.serialpanel.app.ui.components.LiveLogFooter
import com.serialpanel.app.ui.components.StopScanTopButton
import com.serialpanel.app.ui.theme.PanelColors
import kotlinx.coroutines.launch

private data class ListTargetCategory(
    val label: String,
    val flag: String,
    val selectable: Boolean,
    val clearable: Boolean
)

private val LIST_CATEGORIES = listOf(
    ListTargetCategory("APs", "-a", selectable = true, clearable = true),
    ListTargetCategory("Stations", "-c", selectable = true, clearable = true),
    ListTargetCategory("SSIDs", "-s", selectable = true, clearable = true),
    ListTargetCategory("BLE", "-b", selectable = false, clearable = false),
    ListTargetCategory("Flippers", "-f", selectable = false, clearable = false),
    ListTargetCategory("AirTags", "-t", selectable = false, clearable = false),
    ListTargetCategory("Probes", "-p", selectable = false, clearable = false),
    ListTargetCategory("IPs", "-i", selectable = false, clearable = false)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveListScreen(
    status: ConnectionStatus,
    lines: List<String>,
    lineSequence: Long,
    snapshotSequence: Long?,
    lastSent: TxEvent?,
    onBack: () -> Unit,
    onConnectToggle: () -> Unit,
    onRefresh: (String) -> Boolean,
    onSelectIndex: (flag: String, index: String) -> Boolean,
    onSendCommand: (String) -> Boolean,
    onOpenTerminal: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var activeFlag by rememberSaveable { mutableStateOf("-a") }

    val activeCategory = remember(activeFlag) {
        LIST_CATEGORIES.firstOrNull { it.flag == activeFlag } ?: LIST_CATEGORIES.first()
    }

    val replyLines = remember(lines, lineSequence, snapshotSequence) {
        if (snapshotSequence == null) {
            emptyList()
        } else {
            val offset = (lineSequence - lines.size).coerceAtLeast(0L)
            val startIdx = (snapshotSequence - offset).toInt().coerceIn(0, lines.size)
            lines.subList(startIdx, lines.size)
        }
    }

    val rows = remember(replyLines) {
        LiveListParser.parse(replyLines)
    }

    fun showSendStatus(cmd: String, sent: Boolean) {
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
                    Text(
                        text = "Targets & Lists",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    StopScanTopButton(onClick = {
                        val sent = onSendCommand("stopscan")
                        showSendStatus("stopscan", sent)
                    })
                    Spacer(modifier = Modifier.width(6.dp))
                    CompactStatusPill(
                        status = status,
                        onClick = onConnectToggle
                    )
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
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LIST_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = activeFlag == cat.flag,
                        onClick = {
                            activeFlag = cat.flag
                            val sent = onRefresh(cat.flag)
                            showSendStatus("list ${cat.flag}", sent)
                        },
                        label = { Text("${cat.label} (${cat.flag})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PanelColors.Primary.copy(alpha = 0.25f),
                            selectedLabelColor = PanelColors.Primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val sent = onRefresh(activeFlag)
                    showSendStatus("list $activeFlag", sent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PanelColors.Primary,
                    contentColor = PanelColors.OnPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Refresh (list $activeFlag)",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (activeCategory.selectable || activeCategory.clearable) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeCategory.selectable) {
                        FilledTonalButton(
                            onClick = {
                                val cmd = "select $activeFlag all"
                                val sent = onSendCommand(cmd)
                                showSendStatus(cmd, sent)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = PanelColors.SurfaceElevated,
                                contentColor = PanelColors.Secondary
                            )
                        ) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Select All")
                        }
                    }
                    if (activeCategory.clearable) {
                        FilledTonalButton(
                            onClick = {
                                val cmd = "clearlist $activeFlag"
                                val sent = onSendCommand(cmd)
                                showSendStatus(cmd, sent)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = PanelColors.SurfaceElevated,
                                contentColor = PanelColors.Error
                            )
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (snapshotSequence == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "First run a scan in WiFi / Bluetooth, then tap Refresh (list $activeFlag).",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PanelColors.TextSecondary
                    )
                }
            } else if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Waiting for reply to \"list $activeFlag\"...\nIf empty, run a scan first (e.g. scanall).",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PanelColors.TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(rows) { row ->
                        when (row) {
                            is LiveListRow.Parsed -> {
                                Card(
                                    onClick = {
                                        if (activeCategory.selectable) {
                                            val sent = onSelectIndex(activeFlag, row.index)
                                            showSendStatus("select $activeFlag ${row.index}", sent)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (row.isSelected) Color(0xFF102A24) else PanelColors.Surface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (row.isSelected) PanelColors.Secondary
                                        else PanelColors.Secondary.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PanelColors.Secondary.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "#${row.index}",
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = PanelColors.Secondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = row.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PanelColors.TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!row.extra.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = row.extra,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = PanelColors.TextSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        if (activeCategory.selectable) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = if (row.isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.TouchApp,
                                                contentDescription = "Select",
                                                tint = if (row.isSelected) PanelColors.Secondary else PanelColors.Primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            is LiveListRow.Raw -> {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = PanelColors.TerminalBg,
                                    border = BorderStroke(1.dp, PanelColors.Border)
                                ) {
                                    Text(
                                        text = row.text,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PanelColors.TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
