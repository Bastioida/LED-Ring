package com.ledring.controller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    // Darkroom Safelight Carbon & Warm Umber Surfaces (zero blue-light glare)
    val Background = Color(0xFF0B0A0A)
    val HeaderBg = Color(0xFF100E0E)
    val Surface = Color(0xFF161212)
    val Surface2 = Color(0xFF1D1716)
    val Surface3 = Color(0xFF271E1C)
    val DrawerBg = Color(0xFF0C0A0A)
    val LogTerminalBg = Color(0xFF070606)
    val SliderTrackInactive = Color(0xFF2B1F1D)
    val PresetIdleBg = Color(0xFF1E1312)
    val PresetIdleBorder = Color(0xFF442724)
    val StopIdleBg = Color(0xFF1A1211)
    val StopIdleBorder = Color(0xFF352422)
    val StopLitBg = Color(0xFF591818)
    val DisconnectBannerBg = Color(0xFF211111)

    val Border = Color(0xFF2A201F)
    val BorderStrong = Color(0xFF43322E)

    // Warm Chalk-Ivory Typography
    val TextPrimary = Color(0xFFF0E2D0)
    val TextMuted = Color(0xFFC4AE9A)
    val TextDim = Color(0xFF9E8876)

    // Safelight Crimson (Street-Legal Mode & Red Brightness Channel)
    val LegalRed = Color(0xFFD92B2B)
    val LegalRedDeep = Color(0xFFA41A1A)
    val LegalRedBright = Color(0xFFE54848)
    val LegalRedSurface = Color(0xFF171010)
    val LegalRedBorder = Color(0xFF6E2121)
    val LegalRedBadgeIdle = Color(0xFF2C1515)
    val LegalRedText = Color(0xFFFCE4DE)
    val LegalOnFill = Color(0xFFFFF6F0)

    // Warm Ochre-Amber (Interactive Controls, Codes, Off Switch, Boot Preview)
    val Ochre = Color(0xFFD89C4E)
    val OchreInk = Color(0xFFEFC484)
    val OchreSurface = Color(0xFF1C1612)
    val OchreBorder = Color(0xFF594127)
    val OchreCodeBg = Color(0x1AD89C4E)
    val OchreOnFill = Color(0xFF120D09)

    // Muted Safelight Sage (Bluetooth Connected & RX Confirmation)
    val ConnectedGreen = Color(0xFF63B365)
    val ConnectedBg = Color(0xFF111F13)
    val ConnectedBorder = Color(0xFF2C5230)

    // Hardware WS2812B RGB Channel Sliders (night-safe desaturated channel cues)
    val ChannelRed = Color(0xFFD95B5B)
    val ChannelGreen = Color(0xFF63B365)
    val ChannelBlue = Color(0xFF8E9DB5)
    val SwatchRing = Color(0x55F0E2D0)
}

private val SafelightDarkColors = darkColorScheme(
    primary = AppColors.Ochre,
    onPrimary = AppColors.OchreOnFill,
    primaryContainer = AppColors.OchreSurface,
    onPrimaryContainer = AppColors.OchreInk,
    secondary = AppColors.LegalRed,
    onSecondary = AppColors.LegalOnFill,
    secondaryContainer = AppColors.LegalRedSurface,
    onSecondaryContainer = AppColors.LegalRedText,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.Surface2,
    onSurfaceVariant = AppColors.TextMuted,
    outline = AppColors.BorderStrong,
    outlineVariant = AppColors.Border,
    error = AppColors.LegalRedBright,
    onError = AppColors.LegalOnFill
)

val SafelightTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun LedRingControllerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SafelightDarkColors,
        typography = SafelightTypography,
        content = content
    )
}
