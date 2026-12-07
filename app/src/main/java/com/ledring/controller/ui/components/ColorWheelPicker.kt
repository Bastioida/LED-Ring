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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

@Composable
fun ColorWheelPicker(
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
            .border(2.dp, Color(0x26FFFFFF), CircleShape)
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
