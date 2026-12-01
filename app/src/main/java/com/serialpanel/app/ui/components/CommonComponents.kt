package com.serialpanel.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.UsbOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.ui.theme.PanelColors

@Composable
fun ConnectionStatusBar(
    status: ConnectionStatus,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (dotColor, subtitle, buttonLabel) = when (status) {
        is ConnectionStatus.Connected -> Triple(
            PanelColors.Secondary,
            "${status.deviceName} • 115200 8N1",
            "Disconnect"
        )
        is ConnectionStatus.PermissionNeeded -> Triple(
            PanelColors.Warning,
            "${status.deviceName} • Tap to grant USB access",
            "Grant"
        )
        is ConnectionStatus.Disconnected -> Triple(
            PanelColors.Error,
            status.detail ?: "Plug in USB OTG board and tap Connect",
            "Connect"
        )
    }

    val isConnected = status is ConnectionStatus.Connected

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = PanelColors.Surface,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = PanelColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PanelColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = if (isConnected) onDisconnectClick else onConnectClick,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConnected) Color(0xFF3A1D22) else PanelColors.Primary,
                    contentColor = if (isConnected) PanelColors.Error else PanelColors.OnPrimary
                )
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.UsbOff else Icons.Rounded.Usb,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = buttonLabel,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun CompactStatusPill(
    status: ConnectionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when (status) {
        is ConnectionStatus.Connected -> PanelColors.Secondary
        is ConnectionStatus.PermissionNeeded -> PanelColors.Warning
        is ConnectionStatus.Disconnected -> PanelColors.Error
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = PanelColors.SurfaceElevated,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when (status) {
                    is ConnectionStatus.Connected -> "Connected"
                    is ConnectionStatus.PermissionNeeded -> "Permission"
                    is ConnectionStatus.Disconnected -> "Connect"
                },
                style = MaterialTheme.typography.labelMedium,
                color = PanelColors.TextPrimary
            )
        }
    }
}

@Composable
fun LiveLogFooter(
    lines: List<String>,
    onOpenTerminal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentLines = lines.takeLast(4)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = PanelColors.TerminalBg,
        border = BorderStroke(1.dp, PanelColors.Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenTerminal)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = PanelColors.Primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LIVE LOG",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PanelColors.Primary,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = if (lines.isEmpty()) "Waiting for output" else "Tap for Terminal (${lines.size})",
                    fontSize = 11.sp,
                    color = PanelColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (recentLines.isEmpty()) {
                Text(
                    text = "— No serial output yet —",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = PanelColors.TextSecondary.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                recentLines.forEach { line ->
                    Text(
                        text = line.ifEmpty { " " },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = PanelColors.Secondary.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
