package com.adesk.app.core.design.component

import android.animation.ValueAnimator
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adesk.app.App
import com.adesk.app.core.util.DeviceTier
import kotlin.math.PI
import kotlin.math.sin

/**
 * «Рассеянный туман» — индикатор генерации.
 * Дешёвый Canvas без blur: 4 дрейфующих радиальных пятна.
 * Композируется только во время ответа — вне экрана не работает.
 */
@Composable
fun FogAnimation(modifier: Modifier = Modifier) {
    val profile = (LocalContext.current.applicationContext as? App)?.container?.deviceProfile
    val animationsEnabled = (profile == null || (profile.tier == DeviceTier.HIGH && profile.animationsEnabled)) &&
        ValueAnimator.areAnimatorsEnabled()
    if (!animationsEnabled) {
        val color = MaterialTheme.colorScheme.primary
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val w = size.width
            val h = size.height
            listOf(0.3f, 0.5f, 0.7f).forEach { fraction ->
                drawCircle(
                    color = color.copy(alpha = 0.18f),
                    radius = h * 0.22f,
                    center = Offset(w * fraction, h * 0.5f)
                )
            }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "fog")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fogT"
    )
    val color = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        val w = size.width
        val h = size.height
        repeat(4) { i ->
            val phase = (t + i * 0.25f) % 1f
            val x = phase * w
            val y = h * (0.4f + 0.25f * sin((phase * 2 * PI + i).toFloat()))
            val r = h * (0.55f + 0.2f * sin((phase * 4 * PI + i * 2).toFloat()))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(x, y),
                    radius = r
                ),
                radius = r,
                center = Offset(x, y)
            )
        }
    }
}
