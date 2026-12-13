package com.ledring.controller.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ledring.controller.ui.theme.AppColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun ColorWheelPicker(
    selectedR: Int,
    selectedG: Int,
    selectedB: Int,
    size: Dp = 112.dp,
    onColorSelected: (r: Int, g: Int, b: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelBitmap = remember { createColorWheelBitmap(220) }
    val imageBitmap = remember(wheelBitmap) { wheelBitmap.asImageBitmap() }

    fun handlePoint(offset: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(cx, cy)
        if (radius <= 0f) return
        val dx = offset.x - cx
        val dy = offset.y - cy
        val dist = min(sqrt(dx * dx + dy * dy), radius)
        val hue = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / Math.PI) + 360.0).toFloat() % 360f
        val sat = (dist / radius).coerceIn(0f, 1f)
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, 1f))
        onColorSelected(
            AndroidColor.red(argb),
            AndroidColor.green(argb),
            AndroidColor.blue(argb)
        )
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, AppColors.BorderStrong, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    handlePoint(pos, this.size.width.toFloat(), this.size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    handlePoint(change.position, this.size.width.toFloat(), this.size.height.toFloat())
                }
            }
    ) {
        drawImage(
            image = imageBitmap,
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt())
        )

        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(selectedR, selectedG, selectedB, hsv)
        val radius = min(this.size.width, this.size.height) / 2f
        val angleRad = Math.toRadians(hsv[0].toDouble())
        val dist = min(hsv[1] * (radius - 8.dp.toPx()), radius - 8.dp.toPx()).coerceAtLeast(0f)
        val cx = this.size.width / 2f + (cos(angleRad) * dist).toFloat()
        val cy = this.size.height / 2f + (sin(angleRad) * dist).toFloat()
        val center = Offset(cx, cy)

        drawCircle(
            color = AppColors.Background,
            radius = 7.dp.toPx(),
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = AppColors.TextPrimary,
            radius = 5.2.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun createColorWheelBitmap(diameter: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(diameter, diameter, Bitmap.Config.ARGB_8888)
    val radius = diameter / 2f
    val hsv = floatArrayOf(0f, 0f, 1f)
    for (y in 0 until diameter) {
        for (x in 0 until diameter) {
            val dx = x - radius
            val dy = y - radius
            val dist = sqrt(dx * dx + dy * dy)
            if (dist <= radius) {
                hsv[0] = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / Math.PI) + 360.0).toFloat() % 360f
                hsv[1] = (dist / radius).coerceIn(0f, 1f)
                bitmap.setPixel(x, y, AndroidColor.HSVToColor(hsv))
            } else {
                bitmap.setPixel(x, y, AndroidColor.TRANSPARENT)
            }
        }
    }
    return bitmap
}
