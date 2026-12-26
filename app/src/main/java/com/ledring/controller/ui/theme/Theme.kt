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
 * Shared interaction & animation tokens (NightCockpit Hardware UI + Emil Kowalski motion discipline):
 * - Crisp ease-out state transitions (100-200 ms)
 * - Exit transitions faster than enter transitions
 * - GPU-only tactile press scale (0.97) with spring return
 */
object MotionTokens {
    val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOutStrong = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    const val EnterMs = 200
    const val ExitMs = 140
    const val ColorMs = 160
    const val PressScale = 0.97f

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessHigh
    )
}

/**
 * NightCockpit Hardware UI Color Tokens (from Stitch DESIGN.md)
 */
object AppColors {
    // Deep Neutral Dark Surfaces (NightCockpit)
    val Background = Color(0xFF0E1416)
    val SurfaceLowest = Color(0xFF090F11)
    val HeaderBg = Color(0xFF161D1E)          // surface-container-low
    val SurfaceLow = Color(0xFF161D1E)
    val Surface = Color(0xFF1A2122)           // surface-container
    val Surface2 = Color(0xFF252B2D)          // surface-container-high
    val Surface3 = Color(0xFF303638)          // surface-container-highest
    val DrawerBg = Color(0xFF161D1E)
    val LogTerminalBg = Color(0xFF090F11)
    val SliderTrackInactive = Color(0xFF303638)
    val DisconnectBannerBg = Color(0xFF2B0B0D)

    // Borders & Outlines
    val Border = Color(0xFF3C494C)            // outline-variant
    val BorderSubtle = Color(0xFF2A3437)
    val BorderStrong = Color(0xFF869397)      // outline
    val GlassHighlight = Color(0x14FFFFFF)

    // High-Contrast Crisp Dark-Mode Ink (WCAG AA+)
    val TextPrimary = Color(0xFFDEE3E5)       // on-surface
    val TextMuted = Color(0xFFBBC9CD)         // on-surface-variant
    val TextDim = Color(0xFF869397)           // outline

    // Primary Interactive Accent — Electric Turquoise (NightCockpit signature)
    val Primary = Color(0xFF49D7F4)
    val OnPrimary = Color(0xFF00363F)
    val PrimaryContainer = Color(0xFF00B8D4)
    val OnPrimaryContainer = Color(0xFF00444F)
    val PrimaryTint = Color(0xFF112A30)
    val PrimaryBorder = Color(0xFF246A7A)

    // Compatibility aliases so shared dialogs/components seamlessly adopt Electric Turquoise
    val Ochre = Primary
    val OchreInk = Primary
    val OchreSurface = PrimaryTint
    val OchreBorder = PrimaryBorder
    val OchreOnFill = OnPrimary

    // Street-Legal Safelight Crimson (reserved exclusively for Legal Mode & warnings)
    val LegalRed = Color(0xFFE5252A)
    val LegalRedDeep = Color(0xFFB71C24)
    val LegalRedBright = Color(0xFFFF5A5E)
    val LegalRedSurface = Color(0xFF3B090B)
    val LegalRedCardBg = Color(0xFF270B0D)
    val LegalRedBorder = Color(0xFF7A1D21)
    val LegalRedText = Color(0xFFFFDAD8)
    val LegalOnFill = Color(0xFFFFFFFF)

    // Connected Status Emerald
    val ConnectedGreen = Color(0xFF22C55E)
    val ConnectedBg = Color(0xFF0F2619)
    val ConnectedBorder = Color(0xFF1F5736)

    // Category Accent Dots
    val CatOrbit = Color(0xFF49D7F4)
    val CatGlow = Color(0xFFFDE68A)
    val CatColor = Color(0xFFC084FC)
    val CatSignal = Color(0xFFE5252A)
    val CatShow = Color(0xFF22C55E)

    // Hardware RGB Channel Indicators
    val ChannelRed = Color(0xFFE5252A)
    val ChannelGreen = Color(0xFF22C55E)
    val ChannelBlue = Color(0xFF2563EB)
    val SwatchRing = Color(0x4DFFFFFF)
}

private val NightCockpitDarkColors = darkColorScheme(
    primary = AppColors.Primary,
    onPrimary = AppColors.OnPrimary,
    primaryContainer = AppColors.PrimaryTint,
    onPrimaryContainer = AppColors.Primary,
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

val NightCockpitTypography = Typography(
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
        fontSize = 18.5.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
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
        colorScheme = NightCockpitDarkColors,
        typography = NightCockpitTypography,
        content = content
    )
}
