package com.adesk.app.core.design.component

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Живой объёмный туман: несколько слоёв мягких овальных «облаков» разной
 * глубины, скорости и прозрачности. Задние слои крупнее и медленнее, передние
 * ярче и подвижнее; края плавно растворяются, дыхание задаёт объём.
 * Анимация читается в фазе отрисовки (без рекомпозиции на каждом кадре),
 * при отключённых анимациях рисуется статичный туман.
 */
@Composable
fun FogAnimation(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    intensity: Float = 1f
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = listOf(primary, secondary, tertiary)
    val alphaScale = intensity * if (dark) 1f else 0.72f
    val canvasModifier = modifier.fillMaxWidth().height(height)

    if (!animationsEnabled) {
        Canvas(canvasModifier) { drawFog(colors, 0.35f, 1f, alphaScale) }
        return
    }
    val transition = rememberInfiniteTransition(label = "fog")
    val time = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fogTime"
    )
    val breathe = transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fogBreathe"
    )
    Canvas(canvasModifier) {
        drawFog(colors, time.value, breathe.value, alphaScale)
    }
}

private fun DrawScope.drawFog(colors: List<Color>, time: Float, breathe: Float, intensity: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val count = 7
    for (i in 0 until count) {
        val depth = (i % 4) / 3f
        val direction = if (i % 2 == 0) 1f else -1f
        val rawPhase = time * direction * (1f + depth * 0.35f) + i * 0.173f
        val phase = ((rawPhase % 1f) + 1f) % 1f
        val rx = w * (0.17f + 0.11f * depth) * breathe
        val ry = h * (0.42f + 0.24f * depth) * breathe
        val cx = -rx + phase * (w + 2f * rx)
        val baseY = h * (0.36f + 0.28f * ((i * 0.37f) % 1f))
        val driftY = sin((phase * 2f * PI + i * 1.7f).toFloat()) * h * (0.10f + 0.08f * depth)
        val cy = baseY + driftY
        val edge = minOf(cx / (w * 0.22f), (w - cx) / (w * 0.22f), 1f).coerceIn(0f, 1f)
        val alpha = ((0.06f + 0.085f * depth) * intensity * edge).coerceIn(0f, 1f)
        if (alpha <= 0.001f) continue
        val color = colors[i % colors.size]
        val radius = maxOf(rx, ry)
        val brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to color.copy(alpha = alpha),
                0.5f to color.copy(alpha = alpha * 0.48f),
                1f to Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = radius
        )
        drawOval(
            brush = brush,
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )
    }
}
