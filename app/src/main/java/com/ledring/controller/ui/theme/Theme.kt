package com.ledring.controller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val Background = Color(0xFF0D1017)
    val HeaderBg = Color(0xFF10141E)
    val Surface = Color(0xFF151923)
    val Surface2 = Color(0xFF1C2230)
    val Surface3 = Color(0xFF232A3B)
    val Border = Color(0x14FFFFFF)
    val BorderStrong = Color(0x29FFFFFF)
    val TextPrimary = Color(0xFFF3F5F9)
    val TextMuted = Color(0xFF98A2B3)
    val TextDim = Color(0xFF667085)

    val LegalRed = Color(0xFFFF2A3C)
    val LegalRedDeep = Color(0xFF990A1B)
    val LegalRedBright = Color(0xFFE11D2F)
    val LegalRedTint = Color(0xFF2B1218)
    val LegalRedText = Color(0xFFFF8A94)

    val AccentBlue = Color(0xFF3B82F6)
    val AccentBlueSoft = Color(0x263B82F6)
    val AccentBlueLight = Color(0xFF93C5FD)

    val ConnectedGreen = Color(0xFF22C55E)
    val SystemAmber = Color(0xFFF59E0B)
}

private val DarkColors = darkColorScheme(
    primary = AppColors.AccentBlue,
    onPrimary = Color.White,
    secondary = AppColors.LegalRed,
    onSecondary = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.Surface2,
    onSurfaceVariant = AppColors.TextMuted
)

@Composable
fun LedRingControllerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
