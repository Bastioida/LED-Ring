package com.ledring.controller.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Shared interaction & animation tokens following Emil Kowalski's design-engineering discipline:
 * - Strong ease-out for instant responsiveness
 * - Exit transitions faster than enter transitions
 * - Subtle tactile press scale (0.97) on GPU compositor transform only
 */
object MotionTokens {
    val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    const val EnterMs = 210
    const val ExitMs = 140
    const val ColorMs = 180
    const val PressScale = 0.97f

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessHigh
    )
}

object AppColors {
    // Deep AMOLED Obsidian & Layered Dark Glass Surfaces
    val Background = Color(0xFF08090D)
    val HeaderBg = Color(0xFF0D0F16)
    val Surface = Color(0xFF12151F)
    val Surface2 = Color(0xFF181C29)
    val Surface3 = Color(0xFF212638)
    val DrawerBg = Color(0xFF0C0E14)
    val LogTerminalBg = Color(0xFF07080C)
    val SliderTrackInactive = Color(0xFF252A3B)
    val PresetIdleBg = Color(0xFF1A1419)
    val PresetIdleBorder = Color(0xFF42232A)
    val StopIdleBg = Color(0xFF161924)
    val StopIdleBorder = Color(0xFF262B3D)
    val StopLitBg = Color(0xFF5D1A22)
    val DisconnectBannerBg = Color(0xFF1E1216)

    val Border = Color(0xFF23283A)
    val BorderStrong = Color(0xFF343C54)
    val GlassHighlight = Color(0x1AFFFFFF)

    // High-Contrast Neutral Ink (WCAG AA+ on all dark surfaces)
    val TextPrimary = Color(0xFFF4F6FA)
    val TextMuted = Color(0xFFA8B1C2)
    val TextDim = Color(0xFF7B8599)

    // Street-Legal Safelight Crimson (reserved exclusively for Legal Mode & warnings)
    val LegalRed = Color(0xFFE53935)
    val LegalRedDeep = Color(0xFFB71C24)
    val LegalRedBright = Color(0xFFFF5252)
    val LegalRedSurface = Color(0xFF1C1014)
    val LegalRedBorder = Color(0xFF6B222A)
    val LegalRedBadgeIdle = Color(0xFF2B151B)
    val LegalRedText = Color(0xFFFFE5E5)
    val LegalOnFill = Color(0xFFFFF8F8)

    // Refined Luminous Amber Accent (interactive primary controls)
    val Ochre = Color(0xFFF5A524)
    val OchreInk = Color(0xFFFFCF7A)
    val OchreSurface = Color(0xFF1E1A14)
    val OchreBorder = Color(0xFF5C4520)
    val OchreCodeBg = Color(0x1FF5A524)
    val OchreOnFill = Color(0xFF140E05)

    // Connected Status Emerald
    val ConnectedGreen = Color(0xFF22C55E)
    val ConnectedBg = Color(0xFF0F2117)
    val ConnectedBorder = Color(0xFF1F5736)

    // Category Accent Dots for Effects Grid
    val CatOrbit = Color(0xFF38BDF8)
    val CatGlow = Color(0xFFFBBF24)
    val CatColor = Color(0xFFC084FC)
    val CatSignal = Color(0xFFFB7185)
    val CatShow = Color(0xFF34D399)

    // Hardware RGB Channel Indicators
    val ChannelRed = Color(0xFFEF4444)
    val ChannelGreen = Color(0xFF22C55E)
    val ChannelBlue = Color(0xFF3B82F6)
    val SwatchRing = Color(0x4DFFFFFF)
}

private val ObsidianGlassDarkColors = darkColorScheme(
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
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun LedRingControllerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ObsidianGlassDarkColors,
        typography = SafelightTypography,
        content = content
    )
}
