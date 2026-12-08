package app.shlagbaum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp

private val ArmRed = Color(0xFFF43F5E)
private val Metal = Color(0xFFE2E8F0)
private val MetalDark = Color(0xFF94A3B8)

/**
 * Рисованный шлагбаум.
 * @param raise 0 — опущен, 1 — поднят.
 * @param lamp цвет сигнальной лампы.
 */
@Composable
fun Barrier(raise: Float, lamp: Color, modifier: Modifier = Modifier, lampGlow: Float = 1f) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val postW = w * 0.09f
        val postX = w * 0.16f
        val postTop = h * 0.42f
        val groundY = h * 0.86f
        val pivot = Offset(postX + postW / 2, postTop + postW * 0.9f)

        // тень на земле
        drawOval(
            brush = Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)),
            topLeft = Offset(w * 0.02f, groundY - h * 0.03f),
            size = Size(w * 0.96f, h * 0.08f),
        )

        // стрела
        val armLen = w * 0.76f
        val armH = h * 0.055f
        rotate(degrees = -82f * raise, pivot = pivot) {
            val top = pivot.y - armH / 2
            val rr = RoundRect(pivot.x - armH * 0.4f, top, pivot.x + armLen, top + armH, CornerRadius(armH / 2))
            val path = Path().apply { addRoundRect(rr) }
            drawPath(path, Color.White)
            clipPath(path) {
                val seg = armLen / 8f
                for (k in 1 until 8 step 2) {
                    drawRect(ArmRed, topLeft = Offset(pivot.x + seg * k, top), size = Size(seg, armH))
                }
            }
            // световозвращатель на конце
            drawCircle(ArmRed.copy(alpha = 0.9f), radius = armH * 0.22f, center = Offset(pivot.x + armLen - armH * 0.6f, pivot.y))
        }

        // стойка
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Metal, MetalDark), startX = postX, endX = postX + postW),
            topLeft = Offset(postX, postTop),
            size = Size(postW, groundY - postTop),
            cornerRadius = CornerRadius(postW * 0.3f),
        )
        // основание
        drawRoundRect(
            color = Color(0xFF64748B),
            topLeft = Offset(postX - postW * 0.9f, groundY - h * 0.035f),
            size = Size(postW * 2.8f, h * 0.045f),
            cornerRadius = CornerRadius(h * 0.02f),
        )
        // ось
        drawCircle(Color(0xFF0F172A), radius = postW * 0.22f, center = pivot)

        // лампа со свечением
        val lampC = Offset(postX + postW / 2, postTop - postW * 0.55f)
        drawCircle(
            brush = Brush.radialGradient(listOf(lamp.copy(alpha = 0.55f * lampGlow), Color.Transparent), center = lampC, radius = postW * 3f),
            radius = postW * 3f,
            center = lampC,
        )
        drawCircle(lerp(lamp, Color.White, 0.25f), radius = postW * 0.5f, center = lampC)
    }
}
