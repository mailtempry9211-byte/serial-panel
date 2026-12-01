package com.serialpanel.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.serialpanel.app.data.QuickCommand
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.serial.TxEvent
import com.serialpanel.app.ui.components.CompactStatusPill
import com.serialpanel.app.ui.components.LiveLogFooter
import com.serialpanel.app.ui.components.StopScanTopButton
import com.serialpanel.app.ui.theme.PanelColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun QuickCommandsScreen(
    status: ConnectionStatus,
    lines: List<String>,
    lastSent: TxEvent?,
    commands: List<QuickCommand>,
    onBack: () -> Unit,
    onConnectToggle: () -> Unit,
    onSendCommand: (String) -> Boolean,
    onAddCustomCommand: (label: String, command: String) -> Unit,
    onUpdateCommand: (id: String, label: String, command: String) -> Unit,
    onDeleteCommand: (id: String) -> Unit,
    onOpenTerminal: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCommand by remember { mutableStateOf<QuickCommand?>(null) }
    var deletingCommand by remember { mutableStateOf<QuickCommand?>(null) }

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
                        text = "Quick Commands",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    StopScanTopButton(onClick = {
                        val sent = onSendCommand("stopscan")
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (sent) "Sent: stopscan" else "Not connected — plug in USB device first"
                            )
                        }
                    })
                    Spacer(modifier = Modifier.width(6.dp))
                    CompactStatusPill(
                        status = status,
                        onClick = onConnectToggle
                    )
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add custom command",
                            tint = PanelColors.Primary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PanelColors.Primary,
                contentColor = PanelColors.OnPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add custom button"
                )
            }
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
            contentPadding = PaddingValues(top = 6.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Tap a button to send. Long-press any button to edit or delete.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PanelColors.TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            items(commands, key = { it.id }) { item ->
                val shape = RoundedCornerShape(16.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(shape)
                        .combinedClickable(
                            onClick = {
                                val sent = onSendCommand(item.command)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (sent) "Sent: ${item.command}"
                                        else "Not connected — plug in USB device first"
                                    )
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                deletingCommand = item
                            }
                        ),
                    shape = shape,
                    color = PanelColors.Surface,
                    border = BorderStroke(
                        1.dp,
                        if (item.isCustom) PanelColors.Secondary.copy(alpha = 0.45f)
                        else PanelColors.Border
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PanelColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.isCustom) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PanelColors.Secondary.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "CUSTOM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PanelColors.Secondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (item.label != item.command) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.command,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PanelColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = if (item.isCustom) PanelColors.Secondary else PanelColors.Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CommandEditorDialog(
            title = "Add Custom Button",
            initialLabel = "",
            initialCommand = "",
            confirmLabel = "Add",
            onDismiss = { showAddDialog = false },
            onConfirm = { label, command ->
                onAddCustomCommand(label, command)
                showAddDialog = false
            }
        )
    }

    editingCommand?.let { target ->
        CommandEditorDialog(
            title = "Edit Button",
            initialLabel = target.label,
            initialCommand = target.command,
            confirmLabel = "Save",
            onDismiss = { editingCommand = null },
            onConfirm = { label, command ->
                onUpdateCommand(target.id, label, command)
                editingCommand = null
            }
        )
    }

    deletingCommand?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCommand = null },
            containerColor = PanelColors.Surface,
            title = {
                Text(
                    text = if (target.isCustom) "Delete Custom Button?" else "Edit or Remove Button?",
                    color = PanelColors.TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = target.label,
                        fontWeight = FontWeight.Bold,
                        color = PanelColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Command: ${target.command}",
                        fontFamily = FontFamily.Monospace,
                        color = PanelColors.TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCommand(target.id)
                        deletingCommand = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PanelColors.Error,
                        contentColor = PanelColors.Background
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            editingCommand = target
                            deletingCommand = null
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }
                    TextButton(onClick = { deletingCommand = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun CommandEditorDialog(
    title: String,
    initialLabel: String,
    initialCommand: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (label: String, command: String) -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var command by remember { mutableStateOf(initialCommand) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelColors.Surface,
        title = {
            Text(text = title, color = PanelColors.TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Button Label") },
                    placeholder = { Text("e.g. Board Info") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Raw Command Text") },
                    placeholder = { Text("e.g. info") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(label, command) },
                enabled = command.isNotEmpty() || label.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PanelColors.Primary,
                    contentColor = PanelColors.OnPrimary
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
