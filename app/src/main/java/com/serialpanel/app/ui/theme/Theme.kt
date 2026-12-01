package com.serialpanel.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PanelColors {
    val Background = Color(0xFF0D1117)
    val Surface = Color(0xFF161B22)
    val SurfaceElevated = Color(0xFF1F2733)
    val TerminalBg = Color(0xFF090C10)
    val Border = Color(0xFF30363D)
    val Primary = Color(0xFF38BDF8)
    val OnPrimary = Color(0xFF06202E)
    val Secondary = Color(0xFF34D399)
    val OnSecondary = Color(0xFF052E20)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFF87171)
    val TextPrimary = Color(0xFFF0F6FC)
    val TextSecondary = Color(0xFF9BA3B0)
}

private val SerialPanelDarkScheme = darkColorScheme(
    primary = PanelColors.Primary,
    onPrimary = PanelColors.OnPrimary,
    primaryContainer = Color(0xFF113347),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = PanelColors.Secondary,
    onSecondary = PanelColors.OnSecondary,
    secondaryContainer = Color(0xFF0D3B2E),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = PanelColors.Warning,
    background = PanelColors.Background,
    onBackground = PanelColors.TextPrimary,
    surface = PanelColors.Surface,
    onSurface = PanelColors.TextPrimary,
    surfaceVariant = PanelColors.SurfaceElevated,
    onSurfaceVariant = PanelColors.TextSecondary,
    outline = PanelColors.Border,
    error = PanelColors.Error,
    onError = Color(0xFF3B0909)
)

private val SerialPanelTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp
    )
)

@Composable
fun SerialPanelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SerialPanelDarkScheme,
        typography = SerialPanelTypography,
        content = content
    )
}
