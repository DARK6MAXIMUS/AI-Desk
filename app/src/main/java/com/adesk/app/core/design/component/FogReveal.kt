package com.adesk.app.core.design.component

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Появление текста «из тумана»: при каждом новом фрагменте ответа буквы
 * проявляются из мягкой дымки — прозрачность растёт, размытие и лёгкий сдвиг
 * вверх уходят за полсекунды. Уважает системное отключение анимаций.
 */
@Composable
fun FogReveal(
    key: Any,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(key) {
        if (!animationsEnabled) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }
    val p = progress.value
    val alpha = 0.4f + 0.6f * p
    val blurRadius = ((1f - p) * 5f).dp
    Box(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                translationY = (1f - p) * 4.dp.toPx()
            }
            .blur(blurRadius, BlurredEdgeTreatment.Unbounded)
    ) {
        content()
    }
}
