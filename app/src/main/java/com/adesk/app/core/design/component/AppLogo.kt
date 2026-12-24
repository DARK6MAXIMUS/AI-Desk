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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adesk.app.App

@Composable
fun AnimatedAppLogo(
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val profile = (LocalContext.current.applicationContext as? App)?.container?.deviceProfile
    val canAnimate = animated &&
        (profile?.animationsEnabled ?: true) &&
        ValueAnimator.areAnimatorsEnabled()
    var rotation = 0f
    var pulse = 1f
    if (canAnimate) {
        val transition = rememberInfiniteTransition(label = "appLogo")
        rotation = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing)
            ),
            label = "sparkRotation"
        ).value
        pulse = transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sparkPulse"
        ).value
    }
    val bubblePath = remember {
        PathParser().parsePathString(
            "M42,30 H66 A12,12 0 0 1 78,42 V54 A12,12 0 0 1 66,66 H48 L38,78 L41,66 H42 A12,12 0 0 1 30,54 V42 A12,12 0 0 1 42,30 Z"
        ).toPath()
    }
    val sparkPath = remember {
        PathParser().parsePathString(
            "M54,35 L57.2,44.8 L67,48 L57.2,51.2 L54,61 L50.8,51.2 L41,48 L50.8,44.8 Z"
        ).toPath()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1B3152), Color(0xFF3B6EA8))
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val scaleFactor = size.minDimension / 108f
            withTransform({ scale(scaleFactor, scaleFactor, pivot = Offset.Zero) }) {
                drawPath(bubblePath, Color.White)
                rotate(rotation, pivot = Offset(54f, 48f)) {
                    scale(pulse, pulse, pivot = Offset(54f, 48f)) {
                        drawPath(sparkPath, Color(0xFF2B5C94))
                    }
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.8f),
                    start = Offset(44f, 84f),
                    end = Offset(64f, 84f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
