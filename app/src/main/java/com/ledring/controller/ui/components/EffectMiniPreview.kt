package com.ledring.controller.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ledring.controller.model.RgbColor
import com.ledring.controller.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Shared seamless 12-second animation phase (0f..12f) driving all miniature effect previews
 * from a single clock with zero per-card coroutine overhead.
 */
@Composable
fun rememberEffectPreviewClock(): State<Float> {
    val transition = rememberInfiniteTransition(label = "EffectMiniClock")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "EffectMiniPhase"
    )
}

/**
 * 100% offline live animated miniature LED-ring preview ("kleines passendes Gif")
 * rendered directly on a Compose Canvas for every one of the 32 show effects (M0..M31).
 */
@Composable
fun EffectMiniPreview(
    command: String,
    phaseProvider: () -> Float,
    active: Boolean,
    primaryColor: RgbColor,
    secondaryColor: RgbColor,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val modeIdx = command.removePrefix("M").toIntOrNull() ?: 0

    Canvas(modifier = modifier.size(size)) {
        val phase = phaseProvider()
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val minDim = min(cx, cy)
        val bezelR = minDim * 0.96f
        val ringR = minDim * 0.67f
        val ledR = minDim * 0.145f

        // Recessed hardware mini-bezel
        drawCircle(
            color = AppColors.SurfaceLowest,
            radius = bezelR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = if (active) AppColors.Primary.copy(alpha = 0.72f) else AppColors.Border.copy(alpha = 0.75f),
            radius = bezelR,
            center = Offset(cx, cy),
            style = Stroke(width = if (active) 1.3.dp.toPx() else 1.dp.toPx())
        )
        // Subtle dark PCB ring groove
        drawCircle(
            color = AppColors.Surface3.copy(alpha = 0.55f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = ledR * 1.6f)
        )

        val dotCount = 12
        val colors = computeMiniEffectDots(
            modeIdx = modeIdx,
            phase = phase,
            dotCount = dotCount,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor
        )

        for (i in 0 until dotCount) {
            val angle = (i.toDouble() / dotCount) * PI * 2.0 - PI / 2.0
            val lx = cx + (cos(angle) * ringR).toFloat()
            val ly = cy + (sin(angle) * ringR).toFloat()
            val col = colors[i]
            val lum = maxOf(col.red, col.green, col.blue)

            if (lum > 0.04f) {
                // Soft radial light bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            col.copy(alpha = (0.58f * lum).coerceIn(0f, 0.65f)),
                            Color.Transparent
                        ),
                        center = Offset(lx, ly),
                        radius = ledR * 2.2f
                    ),
                    radius = ledR * 2.2f,
                    center = Offset(lx, ly)
                )
                drawCircle(
                    color = col,
                    radius = ledR,
                    center = Offset(lx, ly)
                )
            } else {
                drawCircle(
                    color = Color(0xFF1F2729),
                    radius = ledR * 0.78f,
                    center = Offset(lx, ly)
                )
            }
        }
    }
}

private fun hsvColor(hueDeg: Float, sat: Float = 1f, value: Float = 1f): Color {
    val h = ((hueDeg % 360f) + 360f) % 360f
    val argb = AndroidColor.HSVToColor(
        floatArrayOf(h, sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    return Color(argb)
}

private fun scaleColor(c: Color, factor: Float): Color {
    val f = factor.coerceIn(0f, 1f)
    return Color(red = c.red * f, green = c.green * f, blue = c.blue * f, alpha = 1f)
}

private fun circularTailDistance(dotIdx: Int, headPos: Float, dotCount: Int): Float {
    var diff = (headPos - dotIdx) % dotCount
    if (diff < 0f) diff += dotCount
    return diff
}

private fun circularMinDist(dotIdx: Int, pos: Float, dotCount: Int): Float {
    val raw = abs((dotIdx - pos) % dotCount)
    val wrapped = if (raw > dotCount / 2f) dotCount - raw else raw
    return wrapped
}

private fun computeMiniEffectDots(
    modeIdx: Int,
    phase: Float,
    dotCount: Int,
    primaryColor: RgbColor,
    secondaryColor: RgbColor
): Array<Color> {
    val off = Color.Black
    val c1 = primaryColor.composeColor
    val c2 = secondaryColor.composeColor

    // Auto-Show cycles through 4 distinct signature modes across the 12s loop (3s each)
    val effectiveMode = if (modeIdx == 0) {
        when (((phase / 3f).toInt()) % 4) {
            0 -> 2   // Rainbow
            1 -> 5   // Comet
            2 -> 4   // Police
            else -> 6 // Fire
        }
    } else {
        modeIdx
    }

    return Array(dotCount) { i ->
        when (effectiveMode) {
            // M1: Weißer Umlauf-Spot
            1 -> {
                val head = (phase * 6f) % dotCount
                val d = circularTailDistance(i, head, dotCount)
                val v = if (d < 3.6f) (1f - d / 3.6f).pow(1.6f) else 0f
                scaleColor(Color.White, v)
            }
            // M2: Regenbogen-Welle
            2 -> {
                hsvColor(i * (360f / dotCount) - phase * 90f, 1f, 0.96f)
            }
            // M3: Blaues Atem-Pulsieren
            3 -> {
                val breath = 0.22f + 0.78f * ((sin(phase * PI.toFloat() * 0.6667f) + 1f) * 0.5f)
                Color(red = 0.05f * breath, green = 0.42f * breath, blue = 1f * breath)
            }
            // M4: Polizei-Blaulicht (Rot/Blau Doppel-Blitz)
            4 -> {
                val sub = (phase * 2f) % 1f
                val leftHalf = i >= dotCount / 2
                val redFlash = sub < 0.44f && ((sub * 9f).toInt() % 2 == 0)
                val blueFlash = sub >= 0.50f && sub < 0.94f && (((sub - 0.50f) * 9f).toInt() % 2 == 0)
                when {
                    leftHalf && redFlash -> Color(0xFFFF242B)
                    !leftHalf && blueFlash -> Color(0xFF2575FF)
                    leftHalf -> Color(0xFF26090B)
                    else -> Color(0xFF0A1633)
                }
            }
            // M5: Komet / Lichtschweif
            5 -> {
                val head = (phase * 7f) % dotCount
                val d = circularTailDistance(i, head, dotCount)
                val v = if (d < 6.5f) (1f - d / 6.5f).pow(1.8f) else 0f
                val cometCol = if (d < 1.0f) Color(0xFFE6FCFF) else Color(0xFF2ED8FF)
                scaleColor(cometCol, v)
            }
            // M6: Feuer / Lagerfeuer-Flackern
            6 -> {
                val flicker = 0.45f + 0.55f * ((sin(phase * PI.toFloat() * 3f + i * 2.1f) *
                    cos(phase * PI.toFloat() * 1.5f + i * 1.3f) + 1f) * 0.5f)
                Color(
                    red = (0.85f + 0.15f * flicker).coerceAtMost(1f),
                    green = (0.12f + 0.58f * flicker * flicker).coerceAtMost(1f),
                    blue = (0.04f * flicker)
                )
            }
            // M7: Knight Rider (Scanner)
            7 -> {
                val pos = ((sin(phase * PI.toFloat() * 1f) + 1f) * 0.5f) * (dotCount - 1)
                val d = abs(i - pos)
                val v = if (d < 3.2f) (1f - d / 3.2f).pow(1.5f) else 0f
                scaleColor(Color(0xFFFF2025), v)
            }
            // M8: Sternenfunkeln (Sparkle)
            8 -> {
                val twinkle = ((sin(phase * PI.toFloat() * 2f + i * 2.7f) +
                    sin(phase * PI.toFloat() * 3f - i * 4.1f)) * 0.25f + 0.5f)
                val peak = if (twinkle > 0.72f) ((twinkle - 0.72f) / 0.28f).pow(1.4f) else 0.08f
                scaleColor(Color(0xFFE6F4FF), peak)
            }
            // M9: Theater-Lauflicht (Chase)
            9 -> {
                val step = ((phase * 5f).toInt()) % 3
                if ((i + step) % 3 == 0) Color(0xFFFFC857) else Color(0xFF1F1B12)
            }
            // M10: Farb-Stroboskop
            10 -> {
                val slot = (phase * 4f).toInt()
                val on = ((phase * 8f).toInt() % 2) == 0
                if (on) hsvColor((slot * 67f) % 360f, 0.95f, 1f) else Color(0xFF12181B)
            }
            // M11: Cyberpunk / Neon-Pulse
            11 -> {
                val wave = (sin(phase * PI.toFloat() * 1.5f + i * (2f * PI.toFloat() / dotCount)) + 1f) * 0.5f
                val neonCyan = Color(0xFF00F0FF)
                val neonMagenta = Color(0xFFFF24B8)
                Color(
                    red = neonCyan.red * (1f - wave) + neonMagenta.red * wave,
                    green = neonCyan.green * (1f - wave) + neonMagenta.green * wave,
                    blue = neonCyan.blue * (1f - wave) + neonMagenta.blue * wave
                )
            }
            // M12: Weiß-Glow + heller Spot (alle gedimmt weiß, 1 superhell!)
            12 -> {
                val head = (phase * 5f) % dotCount
                val d = circularMinDist(i, head, dotCount)
                val v = if (d < 1.2f) 1f else if (d < 2.2f) 0.52f else 0.25f
                scaleColor(Color.White, v)
            }
            // M13: Rot-Glow + heller Spot (alle gedimmt rot, 1 superhell!)
            13 -> {
                val head = (phase * 5f) % dotCount
                val d = circularMinDist(i, head, dotCount)
                if (d < 1.15f) Color(0xFFFF5252)
                else if (d < 2.1f) Color(0xFFBA1C20)
                else Color(0xFF540D10)
            }
            // M14: Lava / Sonnenuntergang
            14 -> {
                val w = (sin(phase * PI.toFloat() * 0.6667f + i * (2f * PI.toFloat() / dotCount)) + 1f) * 0.5f
                Color(
                    red = 0.78f + 0.22f * w,
                    green = 0.08f + 0.48f * w,
                    blue = 0.16f * (1f - w)
                )
            }
            // M15: Ozean / Eis-Welle
            15 -> {
                val w = (sin(phase * PI.toFloat() * 1f + i * (4f * PI.toFloat() / dotCount)) + 1f) * 0.5f
                Color(
                    red = 0.06f + 0.35f * w,
                    green = 0.40f + 0.55f * w,
                    blue = 0.72f + 0.28f * w
                )
            }
            // M16: Dual-Umlauf-Spot (2×)
            16 -> {
                val h1 = (phase * 5f) % dotCount
                val h2 = (h1 + dotCount / 2f) % dotCount
                val d1 = circularTailDistance(i, h1, dotCount)
                val d2 = circularTailDistance(i, h2, dotCount)
                when {
                    d1 < 2.8f -> scaleColor(c1, (1f - d1 / 2.8f).pow(1.4f))
                    d2 < 2.8f -> scaleColor(c2, (1f - d2 / 2.8f).pow(1.4f))
                    else -> off
                }
            }
            // M17: Triple-Turbine (3× Rotor)
            17 -> {
                val base = (phase * 6f) % dotCount
                var maxV = 0f
                for (arm in 0 until 3) {
                    val d = circularTailDistance(i, (base + arm * 4f) % dotCount, dotCount)
                    if (d < 2.4f) maxV = maxOf(maxV, (1f - d / 2.4f).pow(1.5f))
                }
                scaleColor(Color(0xFF49D7F4), maxV)
            }
            // M18: Quad-Radar (4× Kreuz)
            18 -> {
                val base = (phase * 4f) % dotCount
                var chosen = off
                for (arm in 0 until 4) {
                    val d = circularTailDistance(i, (base + arm * 3f) % dotCount, dotCount)
                    if (d < 1.6f) {
                        val f = 1f - d / 1.6f
                        chosen = scaleColor(if (arm % 2 == 0) c1 else c2, f)
                    }
                }
                chosen
            }
            // M19: Farb-Glow + heller Spot
            19 -> {
                val head = (phase * 5f) % dotCount
                val d = circularMinDist(i, head, dotCount)
                val v = if (d < 1.2f) 1f else if (d < 2.1f) 0.55f else 0.24f
                scaleColor(c1, v)
            }
            // M20: Gegenlauf-Kollision
            20 -> {
                val cycle = (phase * 0.5f) % 1f
                val p1 = cycle * dotCount
                val p2 = (dotCount - cycle * dotCount) % dotCount
                val d1 = circularMinDist(i, p1, dotCount)
                val d2 = circularMinDist(i, p2, dotCount)
                val collide = abs(cycle - 0.5f) < 0.08f || cycle < 0.06f || cycle > 0.94f
                when {
                    collide && (d1 < 1.8f || d2 < 1.8f) -> Color.White
                    d1 < 1.7f -> scaleColor(Color(0xFF49D7F4), 1f - d1 / 1.7f)
                    d2 < 1.7f -> scaleColor(Color(0xFFF97316), 1f - d2 / 1.7f)
                    else -> off
                }
            }
            // M21: Herzschlag (Doppel-Puls)
            21 -> {
                val cyc = (phase * 0.5f) % 1f
                val beat = (exp(-((cyc - 0.16f) * 11f).pow(2)) +
                    0.75f * exp(-((cyc - 0.36f) * 13f).pow(2)) + 0.10f).coerceAtMost(1f)
                scaleColor(Color(0xFFFF2436), beat)
            }
            // M22: Matrix-Regen (Tropfen)
            22 -> {
                val h1 = (phase * 5f) % dotCount
                val h2 = (phase * 3f + 5f) % dotCount
                val d1 = circularTailDistance(i, h1, dotCount)
                val d2 = circularTailDistance(i, h2, dotCount)
                val v = maxOf(
                    if (d1 < 3.5f) (1f - d1 / 3.5f).pow(1.5f) else 0f,
                    if (d2 < 3.0f) (1f - d2 / 3.0f).pow(1.6f) * 0.78f else 0f
                )
                scaleColor(Color(0xFF22E55A), v)
            }
            // M23: Plasma-Aurora (Nordlicht)
            23 -> {
                val w = (sin(phase * PI.toFloat() * 0.6667f + i * 0.65f) + 1f) * 0.5f
                hsvColor(135f + w * 135f, 0.92f, 0.45f + 0.55f * w)
            }
            // M24: Warnblinker / Baustelle
            24 -> {
                val blink = ((phase * 2.5f).toInt() % 2) == 0
                if (blink) Color(0xFFFF8A00) else Color(0xFF291806)
            }
            // M25: Blinker Links (Lauflicht)
            25 -> {
                val sweep = (phase * 1.5f) % 1f
                val leftIdx = if (i >= 6) i - 6 else -1
                if (leftIdx in 0..5 && sweep < 0.75f) {
                    val litCount = ((sweep / 0.75f) * 6.5f)
                    if (leftIdx <= litCount) Color(0xFFFF9200) else Color(0xFF241606)
                } else {
                    off
                }
            }
            // M26: Blinker Rechts (Lauflicht)
            26 -> {
                val sweep = (phase * 1.5f) % 1f
                if (i in 0..5 && sweep < 0.75f) {
                    val litCount = ((sweep / 0.75f) * 6.5f)
                    if (i <= litCount) Color(0xFFFF9200) else Color(0xFF241606)
                } else {
                    off
                }
            }
            // M27: F1-Bremslicht (3× Blitz + Dauer-Rot)
            27 -> {
                val cyc = (phase * 0.5f) % 1f
                val lit = when {
                    cyc < 0.48f -> ((cyc * 12.5f).toInt() % 2) == 0
                    else -> true
                }
                if (lit) Color(0xFFFF1F26) else Color(0xFF2B090B)
            }
            // M28: Yin-Yang (2-Farben-Drehung)
            28 -> {
                val rot = ((phase * 3f).toInt()) % dotCount
                if (((i + rot) % dotCount) < dotCount / 2) c1 else c2
            }
            // M29: Pendel / Metronom
            29 -> {
                val swing = sin(phase * PI.toFloat() * 1f) * 3.6f
                val pos = (6f + swing + dotCount) % dotCount
                val d = circularMinDist(i, pos, dotCount)
                val v = if (d < 2.3f) (1f - d / 2.3f).pow(1.4f) else 0f
                scaleColor(Color(0xFF49D7F4), v)
            }
            // M30: Konfetti / Party-Blitze
            30 -> {
                val tick = (phase * 4f).toInt()
                val hash = ((i * 37 + tick * 19) % 11)
                if (hash < 4) hsvColor(((i * 53 + tick * 83) % 360).toFloat(), 0.95f, 1f)
                else Color(0xFF151C1E)
            }
            // M31: Radar-Sweep (Sonar)
            31 -> {
                val head = (phase * 4f) % dotCount
                val d = circularTailDistance(i, head, dotCount)
                val v = if (d < 5.5f) (1f - d / 5.5f).pow(1.7f) else 0.05f
                val col = if (d < 0.9f) Color(0xFFB8FFD0) else Color(0xFF16C958)
                scaleColor(col, v)
            }
            else -> scaleColor(c1, 0.8f)
        }
    }
}
