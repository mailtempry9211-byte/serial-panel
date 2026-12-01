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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.serialpanel.app.serial.ConnectionStatus
import com.serialpanel.app.ui.components.ConnectionStatusBar
import com.serialpanel.app.ui.components.LiveLogFooter
import com.serialpanel.app.ui.theme.PanelColors

@Composable
fun HomeScreen(
    status: ConnectionStatus,
    lines: List<String>,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onOpenQuickCommands: () -> Unit,
    onOpenLiveList: () -> Unit,
    onOpenTerminal: () -> Unit
) {
    Scaffold(
        containerColor = PanelColors.Background,
        bottomBar = {
            LiveLogFooter(
                lines = lines,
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
            Spacer(modifier = Modifier.height(12.dp))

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

            Spacer(modifier = Modifier.height(14.dp))

            ConnectionStatusBar(
                status = status,
                onConnectClick = onConnectClick,
                onDisconnectClick = onDisconnectClick
            )

            Spacer(modifier = Modifier.height(18.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    NavCard(
                        title = "Quick Commands",
                        subtitle = "Preset & custom buttons",
                        icon = Icons.Rounded.Bolt,
                        accent = PanelColors.Primary,
                        onClick = onOpenQuickCommands,
                        modifier = Modifier.height(164.dp)
                    )
                }
                item {
                    NavCard(
                        title = "Live List",
                        subtitle = "Refresh & select items",
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        accent = PanelColors.Secondary,
                        onClick = onOpenLiveList,
                        modifier = Modifier.height(164.dp)
                    )
                }
                item(span = { GridItemSpan(2) }) {
                    NavCard(
                        title = "Terminal",
                        subtitle = "Full raw serial console, send any command, copy & clear",
                        icon = Icons.Rounded.Terminal,
                        accent = Color(0xFFA78BFA),
                        onClick = onOpenTerminal,
                        modifier = Modifier.height(136.dp)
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = PanelColors.Surface
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier
                        .padding(11.dp)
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
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PanelColors.TextSecondary
                )
            }
        }
    }
}
