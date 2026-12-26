package com.ledring.controller.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledring.controller.model.LedCatalog
import com.ledring.controller.model.RgbColor
import com.ledring.controller.ui.theme.AppColors
import com.ledring.controller.ui.theme.MotionTokens
import com.ledring.controller.viewmodel.LedUiState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile press feedback:
 * GPU-only scale transform (0.97) with spring physics — never shifts layout bounds.
 */
fun Modifier.tactilePress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = MotionTokens.PressScale
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MotionTokens.pressSpring(),
        label = "TactilePressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Computes an ambient glow color matching the active LED ring mode.
 */
fun computeAmbientGlowColor(state: LedUiState): Color {
    return when {
        state.activeMode == "OFF" -> AppColors.Surface3
        state.activeMode == "LEGAL" -> AppColors.LegalRed
        state.activeMode == "COLOR" -> state.primaryColor.composeColor
        state.activeMode == "CUSTOM_PIX" -> state.painterBrushColor.composeColor
        state.activeMode == "M1" || state.activeMode == "M12" -> Color(0xFFE2E8F0)
        state.activeMode == "M13" || state.activeMode == "M7" || state.activeMode == "M27" || state.activeMode == "M21" -> AppColors.LegalRed
        state.activeMode == "M3" || state.activeMode == "M5" || state.activeMode == "M15" || state.activeMode == "M17" -> AppColors.Primary
        state.activeMode == "M4" -> Color(0xFF2563EB)
        state.activeMode == "M6" || state.activeMode == "M14" || state.activeMode == "M24" || state.activeMode == "M25" || state.activeMode == "M26" -> Color(0xFFF97316)
        state.activeMode == "M22" || state.activeMode == "M31" -> AppColors.ConnectedGreen
        state.activeMode == "M11" -> Color(0xFFEC4899)
        else -> state.primaryColor.composeColor
    }
}

/**
 * Compact 24-LED live animated ring preview used in Option C's top bar and Stitch's Anpassen header.
 */
@Composable
fun CompactLiveRing(
    state: LedUiState,
    ringSize: Dp = 80.dp,
    showGeometryPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isAnimated = !showGeometryPreview && state.activeMode.startsWith("M")
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isAnimated) {
        if (!isAnimated) return@LaunchedEffect
        var startMs = -1L
        while (true) {
            withFrameMillis { frameMs ->
                if (startMs < 0L) startMs = frameMs
                timeSec = (frameMs - startMs) / 1000f
            }
        }
    }

    val ambientColor by animateColorAsState(
        targetValue = if (showGeometryPreview) AppColors.Primary else computeAmbientGlowColor(state),
        animationSpec = tween(durationMillis = MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "CompactRingAmbient"
    )

    val ledColors = remember(
        showGeometryPreview,
        state.activeMode,
        state.redBrightness,
        state.generalBrightness,
        state.effectSpeed,
        state.primaryColor,
        state.secondaryColor,
        state.direction,
        state.mirror,
        state.spotWidth,
        state.trail,
        state.bgGlow,
        state.rotOffset,
        state.customPixels,
        if (isAnimated) (timeSec * 24f).toInt() else 0
    ) {
        if (showGeometryPreview) {
            computeGeometryPreviewLeds(state)
        } else {
            computePreviewLeds(state, timeSec)
        }
    }

    Canvas(modifier = modifier.size(ringSize)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val minDim = min(cx, cy)
        val outerR = minDim * 0.94f
        val innerR = minDim * 0.60f
        val ringR = minDim * 0.77f
        val ledR = minDim * 0.082f

        if (showGeometryPreview || state.activeMode != "OFF") {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientColor.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 1.04f
                ),
                radius = minDim * 1.04f,
                center = Offset(cx, cy)
            )
        }

        // Anodized NightCockpit ring housing
        drawCircle(
            color = AppColors.Surface3,
            radius = outerR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = AppColors.Border,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = AppColors.SurfaceLowest,
            radius = innerR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = AppColors.BorderSubtle,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        for (i in 0 until 24) {
            val phys = (i + state.rotOffset) % 24
            val angle = (phys / 24.0) * PI * 2.0 - PI / 2.0
            val lx = cx + (cos(angle) * ringR).toFloat()
            val ly = cy + (sin(angle) * ringR).toFloat()
            val col = ledColors[i]
            val lum = maxOf(col.r, col.g, col.b) / 255f

            if (lum > 0.03f) {
                val c = col.composeColor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c.copy(alpha = (0.58f * lum).coerceIn(0f, 0.65f)),
                            Color.Transparent
                        ),
                        center = Offset(lx, ly),
                        radius = ledR * 2.3f
                    ),
                    radius = ledR * 2.3f,
                    center = Offset(lx, ly)
                )
                drawCircle(
                    color = c,
                    radius = ledR,
                    center = Offset(lx, ly)
                )
            } else {
                drawCircle(
                    color = AppColors.Surface2,
                    radius = ledR * 0.84f,
                    center = Offset(lx, ly)
                )
            }
        }
    }
}

private fun computeGeometryPreviewLeds(state: LedUiState): List<RgbColor> {
    val buf = Array(24) { RgbColor(0, 0, 0) }
    val bgFactor = if (state.bgGlow <= 0) 0f else (state.bgGlow / 100f).coerceIn(0.12f, 0.65f)
    for (i in 0 until 24) {
        buf[i] = RgbColor(
            (73 * bgFactor).toInt(),
            (215 * bgFactor).toInt(),
            (244 * bgFactor).toInt()
        )
    }
    val w = state.spotWidth.coerceIn(1, 6)
    val trailLen = ((state.trail / 100f) * 5f).roundToInt()
    val dir = if (state.direction == 1) -1 else 1
    for (k in 0 until w) {
        val idx = ((k * dir) % 24 + 24) % 24
        buf[idx] = RgbColor(73, 215, 244)
    }
    for (t in 1..trailLen) {
        val f = (1f - t.toFloat() / (trailLen + 1f)) * 0.72f
        val idx = ((-t * dir) % 24 + 24) % 24
        buf[idx] = RgbColor((73 * f).toInt(), (215 * f).toInt(), (244 * f).toInt())
    }
    if (state.mirror == 1) {
        for (i in 0 until 12) {
            buf[23 - i] = buf[i]
        }
    }
    return buf.toList()
}

@Composable
fun LiveRingHero(
    state: LedUiState,
    ringSize: Dp = 184.dp,
    modifier: Modifier = Modifier
) {
    val isAnimated = state.activeMode.startsWith("M")
    var timeSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isAnimated) {
        if (!isAnimated) return@LaunchedEffect
        var startMs = -1L
        while (true) {
            withFrameMillis { frameMs ->
                if (startMs < 0L) startMs = frameMs
                timeSec = (frameMs - startMs) / 1000f
            }
        }
    }

    val ambientColor by animateColorAsState(
        targetValue = computeAmbientGlowColor(state),
        animationSpec = tween(durationMillis = MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "HeroAmbientColor"
    )

    val ledColors = remember(
        state.activeMode,
        state.redBrightness,
        state.generalBrightness,
        state.effectSpeed,
        state.primaryColor,
        state.secondaryColor,
        state.direction,
        state.mirror,
        state.spotWidth,
        state.trail,
        state.bgGlow,
        state.rotOffset,
        state.customPixels,
        if (isAnimated) (timeSec * 30f).toInt() else 0
    ) {
        computePreviewLeds(state, timeSec)
    }

    val activeBrightnessPct = when (state.activeMode) {
        "OFF" -> 0
        "LEGAL" -> ((state.redBrightness / 255f) * 100f).roundToInt()
        else -> ((state.generalBrightness / 255f) * 100f).roundToInt()
    }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = min(cx, cy)
            val outerR = minDim * 0.94f
            val innerR = minDim * 0.64f
            val ringR = minDim * 0.79f
            val ledR = minDim * 0.068f

            if (state.activeMode != "OFF") {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientColor.copy(alpha = 0.24f),
                            ambientColor.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = minDim * 1.05f
                    ),
                    radius = minDim * 1.05f,
                    center = Offset(cx, cy)
                )
            }

            drawCircle(color = AppColors.Surface3, radius = outerR, center = Offset(cx, cy))
            drawCircle(
                color = AppColors.Border,
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(color = AppColors.SurfaceLowest, radius = innerR, center = Offset(cx, cy))
            drawCircle(
                color = AppColors.BorderSubtle,
                radius = innerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )

            for (i in 0 until 24) {
                val phys = (i + state.rotOffset) % 24
                val angle = (phys / 24.0) * PI * 2.0 - PI / 2.0
                val lx = cx + (cos(angle) * ringR).toFloat()
                val ly = cy + (sin(angle) * ringR).toFloat()
                val col = ledColors[i]
                val lum = maxOf(col.r, col.g, col.b) / 255f

                if (lum > 0.03f) {
                    val c = col.composeColor
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                c.copy(alpha = (0.55f * lum).coerceIn(0f, 0.65f)),
                                Color.Transparent
                            ),
                            center = Offset(lx, ly),
                            radius = ledR * 2.5f
                        ),
                        radius = ledR * 2.5f,
                        center = Offset(lx, ly)
                    )
                    drawCircle(color = c, radius = ledR, center = Offset(lx, ly))
                    drawCircle(
                        color = Color.White.copy(alpha = (0.45f * lum).coerceIn(0f, 0.5f)),
                        radius = ledR * 0.42f,
                        center = Offset(lx, ly)
                    )
                } else {
                    drawCircle(color = AppColors.Surface2, radius = ledR * 0.88f, center = Offset(lx, ly))
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = if (state.activeMode == "OFF") "AUS" else "$activeBrightnessPct %",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (state.activeMode == "OFF") AppColors.TextDim else AppColors.TextPrimary
            )
            Text(
                text = shortCenterModeLabel(state),
                style = MaterialTheme.typography.labelSmall,
                color = AppColors.TextMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun shortCenterModeLabel(state: LedUiState): String {
    return when (state.activeMode) {
        "LEGAL" -> "Legaler Modus"
        "OFF" -> "Ausgeschaltet"
        "COLOR" -> LedCatalog.colorDisplayName(state.primaryColor)
        "CUSTOM_PIX" -> "LED-Maler"
        else -> LedCatalog.showEffects
            .firstOrNull { it.command == state.activeMode }
            ?.name
            ?.substringBefore(" (")
            ?: state.activeMode
    }
}

private fun hsvRgb(hueDeg: Float, sat: Float = 1f, value: Float = 1f): RgbColor {
    val h = ((hueDeg % 360f) + 360f) % 360f
    val argb = AndroidColor.HSVToColor(floatArrayOf(h, sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))
    return RgbColor(AndroidColor.red(argb), AndroidColor.green(argb), AndroidColor.blue(argb))
}

private fun computePreviewLeds(state: LedUiState, rawSec: Float): List<RgbColor> {
    val buf = Array(24) { RgbColor(0, 0, 0) }
    val bScale = state.generalBrightness / 255f

    fun setLed(idx: Int, r: Int, g: Int, b: Int) {
        val i = ((idx % 24) + 24) % 24
        buf[i] = RgbColor(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }

    when (state.activeMode) {
        "OFF" -> return buf.toList()
        "LEGAL" -> {
            val r = state.redBrightness
            for (i in 0 until 24) setLed(i, r, 0, 0)
            return buf.toList()
        }
        "COLOR" -> {
            val c = state.primaryColor
            for (i in 0 until 24) setLed(i, (c.r * bScale).toInt(), (c.g * bScale).toInt(), (c.b * bScale).toInt())
            return buf.toList()
        }
        "CUSTOM_PIX" -> {
            for (i in 0 until 24) {
                val p = state.customPixels.getOrElse(i) { RgbColor(0, 0, 0) }
                setLed(i, (p.r * bScale).toInt(), (p.g * bScale).toInt(), (p.b * bScale).toInt())
            }
            return buf.toList()
        }
    }

    val rawM = state.activeMode.removePrefix("M").toIntOrNull() ?: 0
    val m = if (rawM == 0) (((rawSec / state.autoTime.coerceAtLeast(2)).toInt()) % 12) + 1 else rawM
    val dir = if (state.direction == 1) -1 else 1
    val speedFactor = 0.35f + (state.effectSpeed / 100f) * 2.1f
    val t = rawSec * speedFactor
    val tailLen = (1 + (state.trail / 100f) * 9f).toInt().coerceAtLeast(1)
    val bgScale = (state.bgGlow / 100f) * bScale
    val c1 = state.primaryColor
    val c2 = state.secondaryColor

    when (m) {
        1 -> {
            val head = (t * 14f).toInt() * dir
            for (k in 0 until (state.spotWidth + tailLen)) {
                val f = (if (k < state.spotWidth) 1f else (1f - (k - state.spotWidth + 1f) / (tailLen + 1f)).coerceAtLeast(0f)) * bScale
                val v = (255 * f).toInt()
                setLed(head - k * dir, v, v, v)
            }
        }
        2 -> {
            for (i in 0 until 24) {
                buf[i] = hsvRgb(i * 15f + t * 90f * dir, 1f, bScale)
            }
        }
        3 -> {
            val p = (sin(t * 2.2f) + 1f) * 0.5f
            for (i in 0 until 24) setLed(i, 0, (45 * p * bScale).toInt(), ((30 + 225 * p) * bScale).toInt())
        }
        4 -> {
            val ph = ((t * 7f).toInt()) % 2
            for (i in 0 until 24) {
                if (ph == 0 && i < 12) setLed(i, (255 * bScale).toInt(), 0, 0)
                else if (ph == 1 && i >= 12) setLed(i, 0, (60 * bScale).toInt(), (255 * bScale).toInt())
            }
        }
        5 -> {
            val head = (t * 16f).toInt() * dir
            val len = maxOf(4, state.spotWidth + tailLen + 2)
            for (k in 0 until len) {
                val f = (1f - k.toFloat() / len).pow(1.7f) * bScale
                setLed(head - k * dir, (80 * f).toInt(), (190 * f).toInt(), (255 * f).toInt())
            }
        }
        6 -> {
            for (i in 0 until 24) {
                val h = 0.55f + 0.45f * ((sin(t * 11f + i * 2.3f) + 1f) * 0.5f)
                setLed(i, (255 * h * bScale).toInt(), (110 * h * h * bScale).toInt(), (12 * h * bScale).toInt())
            }
        }
        7 -> {
            val pos = (((sin(t * 3f) + 1f) * 0.5f) * 23f).roundToInt()
            val rad = maxOf(2, state.spotWidth + state.trail / 25)
            for (i in 0 until 24) {
                val d = abs(i - pos)
                if (d < rad) setLed(i, (255f * (1f - d.toFloat() / rad) * bScale).toInt(), 0, 0)
            }
        }
        12 -> {
            val head = (t * 14f).toInt() * dir
            val base = (255 * bgScale).toInt()
            val peak = (255 * bScale).toInt()
            for (i in 0 until 24) setLed(i, base, base, base)
            for (k in 0 until state.spotWidth) setLed(head - k * dir, peak, peak, peak)
        }
        13 -> {
            val head = (t * 14f).toInt() * dir
            val base = (255 * bgScale).toInt()
            val peak = (255 * bScale).toInt()
            for (i in 0 until 24) setLed(i, base, 0, 0)
            for (k in 0 until state.spotWidth) setLed(head - k * dir, peak, 0, 0)
        }
        14 -> {
            for (i in 0 until 24) {
                val w = (sin(t * 2.2f * dir + i * 2f * PI.toFloat() / 24f) + 1f) * 0.5f
                setLed(i, ((190 + 65 * w) * bScale).toInt(), ((15 + 115 * w) * bScale).toInt(), (40 * (1f - w) * bScale).toInt())
            }
        }
        15 -> {
            for (i in 0 until 24) {
                val w = (sin(t * 2.6f * dir + i * 4f * PI.toFloat() / 24f) + 1f) * 0.5f
                setLed(i, ((10 + 45 * w) * bScale).toInt(), ((90 + 165 * w) * bScale).toInt(), ((170 + 85 * w) * bScale).toInt())
            }
        }
        16 -> {
            val h1 = (t * 14f).toInt() * dir
            val ht = maxOf(1, tailLen / 2)
            for (k in 0 until (state.spotWidth + ht)) {
                val f = (if (k < state.spotWidth) 1f else (1f - (k - state.spotWidth + 1f) / (ht + 1f)).coerceAtLeast(0f)) * bScale
                setLed(h1 - k * dir, (c1.r * f).toInt(), (c1.g * f).toInt(), (c1.b * f).toInt())
                setLed(h1 + 12 - k * dir, (c2.r * f).toInt(), (c2.g * f).toInt(), (c2.b * f).toInt())
            }
        }
        17 -> {
            val base = (t * 16f).toInt() * dir
            val len = min(6, state.spotWidth + 2)
            for (arm in 0 until 3) {
                for (k in 0 until len) {
                    val f = (1f - k.toFloat() / len) * bScale
                    setLed(base + arm * 8 - k * dir, (c1.r * f).toInt(), (c1.g * f).toInt(), (c1.b * f).toInt())
                }
            }
        }
        18 -> {
            val base = (t * 12f).toInt() * dir
            val len = min(4, state.spotWidth + 1)
            for (arm in 0 until 4) {
                val cc = if (arm % 2 == 0) c1 else c2
                for (k in 0 until len) {
                    val f = (1f - k.toFloat() / len) * bScale
                    setLed(base + arm * 6 - k * dir, (cc.r * f).toInt(), (cc.g * f).toInt(), (cc.b * f).toInt())
                }
            }
        }
        19 -> {
            val head = (t * 14f).toInt() * dir
            for (i in 0 until 24) setLed(i, (c1.r * bgScale).toInt(), (c1.g * bgScale).toInt(), (c1.b * bgScale).toInt())
            for (k in 0 until state.spotWidth) setLed(head - k * dir, (c1.r * bScale).toInt(), (c1.g * bScale).toInt(), (c1.b * bScale).toInt())
        }
        21 -> {
            val cyc = (t * 0.9f) % 1f
            val beat = (exp(-((cyc - 0.16f) * 12f).pow(2)) + 0.72f * exp(-((cyc - 0.36f) * 14f).pow(2)) + 0.08f).coerceAtMost(1f)
            for (i in 0 until 24) setLed(i, (c1.r * beat * bScale).toInt(), (c1.g * beat * bScale).toInt(), (c1.b * beat * bScale).toInt())
        }
        28 -> {
            val rot = (((t * 8f).toInt() * dir) % 24 + 24) % 24
            for (i in 0 until 24) {
                val cc = if (((i + rot) % 24) < 12) c1 else c2
                setLed(i, (cc.r * bScale).toInt(), (cc.g * bScale).toInt(), (cc.b * bScale).toInt())
            }
        }
        else -> {
            val head = (t * 14f).toInt() * dir
            val len = maxOf(5, state.spotWidth + tailLen)
            for (k in 0 until len) {
                val f = (1f - k.toFloat() / len).pow(1.6f) * bScale
                val col = when (m) {
                    22, 31 -> RgbColor(30, 235, 95)
                    24, 25, 26 -> RgbColor(255, 135, 0)
                    27 -> RgbColor(255, 0, 0)
                    11 -> RgbColor(236, 72, 153)
                    else -> c1
                }
                setLed(head - k * dir, (col.r * f).toInt(), (col.g * f).toInt(), (col.b * f).toInt())
            }
        }
    }

    if (state.mirror == 1) {
        for (i in 0 until 12) {
            buf[23 - i] = buf[i]
        }
    }
    return buf.toList()
}
