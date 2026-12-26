package com.ledring.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ledring.controller.model.RgbColor
import com.ledring.controller.ui.theme.AppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PixelRingPainter(
    pixels: List<RgbColor>,
    rotOffset: Int,
    size: Dp = 236.dp,
    onPixelTapped: (index: Int, toggle: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    fun hitTest(offset: Offset, width: Float, height: Float): Int {
        val cx = width / 2f
        val cy = height / 2f
        val ringRadius = min(cx, cy) * 0.78f
        val hitThreshold = min(cx, cy) * 0.19f
        var best = -1
        var bestDist = hitThreshold
        for (i in 0 until 24) {
            val physIdx = (i + rotOffset) % 24
            val angle = (physIdx / 24.0) * PI * 2.0 - PI / 2.0
            val lx = cx + (cos(angle) * ringRadius).toFloat()
            val ly = cy + (sin(angle) * ringRadius).toFloat()
            val d = hypot(offset.x - lx, offset.y - ly)
            if (d < bestDist) {
                bestDist = d
                best = i
            }
        }
        return best
    }

    Canvas(
        modifier = modifier
            .size(size)
            .pointerInput(rotOffset) {
                detectTapGestures { pos ->
                    val idx = hitTest(pos, this.size.width.toFloat(), this.size.height.toFloat())
                    if (idx in 0..23) onPixelTapped(idx, true)
                }
            }
            .pointerInput(rotOffset) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val idx = hitTest(change.position, this.size.width.toFloat(), this.size.height.toFloat())
                    if (idx in 0..23) onPixelTapped(idx, false)
                }
            }
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = min(cx, cy) * 0.94f
        val innerR = min(cx, cy) * 0.62f
        val ringR = min(cx, cy) * 0.78f
        val ledR = min(cx, cy) * 0.082f

        drawCircle(
            color = AppColors.Surface3,
            radius = outerR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = AppColors.Border,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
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
            style = Stroke(width = 1.1.dp.toPx())
        )

        for (i in 0 until 24) {
            val physIdx = (i + rotOffset) % 24
            val angle = (physIdx / 24.0) * PI * 2.0 - PI / 2.0
            val lx = cx + (cos(angle) * ringR).toFloat()
            val ly = cy + (sin(angle) * ringR).toFloat()
            val px = pixels.getOrElse(i) { RgbColor(0, 0, 0) }
            val lit = px.r > 0 || px.g > 0 || px.b > 0

            if (lit) {
                val c = px.composeColor
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.copy(alpha = 0.5f), Color.Transparent),
                        center = Offset(lx, ly),
                        radius = ledR * 2.2f
                    ),
                    radius = ledR * 2.2f,
                    center = Offset(lx, ly)
                )
            }

            drawCircle(
                color = if (lit) px.composeColor else AppColors.Surface2,
                radius = ledR,
                center = Offset(lx, ly)
            )
            drawCircle(
                color = if (i == 0) AppColors.Ochre else AppColors.BorderStrong,
                radius = ledR,
                center = Offset(lx, ly),
                style = Stroke(width = if (i == 0) 1.8.dp.toPx() else 1.dp.toPx())
            )
        }
    }
}
