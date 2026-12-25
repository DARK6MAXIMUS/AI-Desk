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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.adesk.app.App

private val LogoGoldLight = Color(0xFFFFF1D6)
private val LogoGold = Color(0xFFE3B873)
private val LogoIvory = Color(0xFFF4F1EA)

/**
 * Премиальная иконка AI Desk: глубокий графитово-синий фон с мягким светом,
 * стеклянное облачко чата, золотая искра с орбитами и медленный блик.
 * Анимации читаются в фазе отрисовки, при отключённых анимациях — статика.
 */
@Composable
fun AnimatedAppLogo(
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val profile = (LocalContext.current.applicationContext as? App)?.container?.deviceProfile
    val canAnimate = animated &&
        (profile?.animationsEnabled ?: true) &&
        ValueAnimator.areAnimatorsEnabled()
    val bubblePath = remember {
        PathParser().parsePathString(
            "M42,30 H66 A12,12 0 0 1 78,42 V54 A12,12 0 0 1 66,66 H48 L38,78 L41,66 H42 " +
                "A12,12 0 0 1 30,54 V42 A12,12 0 0 1 42,30 Z"
        ).toPath()
    }
    val sparkPath = remember {
        PathParser().parsePathString(
            "M54,33.5 L57.4,44.6 L67,48 L57.4,51.4 L54,62.5 L50.6,51.4 L41,48 L50.6,44.6 Z"
        ).toPath()
    }
    val transition = if (canAnimate) rememberInfiniteTransition(label = "appLogo") else null
    val timeState = transition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logoTime"
    )
    val pulseState = transition?.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoPulse"
    )
    val breatheState = transition?.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoBreathe"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0A111E), Color(0xFF13243D), Color(0xFF2C4A6E)),
                    start = Offset(0f, 0f),
                    end = Offset(108f, 108f)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val scaleFactor = size.minDimension / 108f
            drawPremiumLogo(
                scaleFactor = scaleFactor,
                time = timeState?.value ?: 0.18f,
                pulse = pulseState?.value ?: 1f,
                breathe = breatheState?.value ?: 1f,
                bubblePath = bubblePath,
                sparkPath = sparkPath
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPremiumLogo(
    scaleFactor: Float,
    time: Float,
    pulse: Float,
    breathe: Float,
    bubblePath: Path,
    sparkPath: Path
) {
    withTransform({ scale(scaleFactor, scaleFactor, pivot = Offset.Zero) }) {
        // Мягкий объёмный свет сверху слева и виньетка снизу
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6F9BD1).copy(alpha = 0.30f), Color.Transparent),
                center = Offset(30f, 24f),
                radius = 72f
            ),
            radius = 72f,
            center = Offset(30f, 24f)
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFF02060D).copy(alpha = 0.35f)),
                startY = 58f,
                endY = 108f
            ),
            topLeft = Offset.Zero,
            size = Size(108f, 108f)
        )
        // Тонкая стеклянная рамка
        drawRoundRect(
            color = LogoIvory.copy(alpha = 0.16f),
            topLeft = Offset(3f, 3f),
            size = Size(102f, 102f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(21f, 21f),
            style = Stroke(width = 1.2f)
        )
        // Стеклянное облачко чата
        drawPath(bubblePath, LogoIvory.copy(alpha = 0.08f))
        drawPath(
            path = bubblePath,
            color = LogoIvory,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Золотое свечение и орбиты вокруг искры
        val glowAlpha = 0.28f + 0.18f * breathe
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(LogoGold.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(54f, 48f),
                radius = 20f
            ),
            radius = 20f,
            center = Offset(54f, 48f)
        )
        rotate(degrees = time * 360f, pivot = Offset(54f, 48f)) {
            val orbitRect = androidx.compose.ui.geometry.Rect(54f - 20f, 48f - 11f, 54f + 20f, 48f + 11f)
            drawArc(
                color = LogoGold.copy(alpha = 0.55f),
                startAngle = 20f,
                sweepAngle = 62f,
                useCenter = false,
                topLeft = Offset(orbitRect.left, orbitRect.top),
                size = Size(orbitRect.width, orbitRect.height),
                style = Stroke(width = 1.2f, cap = StrokeCap.Round)
            )
            drawArc(
                color = LogoGoldLight.copy(alpha = 0.42f),
                startAngle = 200f,
                sweepAngle = 62f,
                useCenter = false,
                topLeft = Offset(orbitRect.left, orbitRect.top),
                size = Size(orbitRect.width, orbitRect.height),
                style = Stroke(width = 1.2f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = LogoGoldLight.copy(alpha = 0.9f),
                radius = 1.5f,
                center = Offset(74f, 48f)
            )
        }
        // Золотая искра с плавным дыханием
        scale(pulse, pulse, pivot = Offset(54f, 48f)) {
            drawPath(
                path = sparkPath,
                brush = Brush.linearGradient(
                    colors = listOf(LogoGoldLight, LogoGold),
                    start = Offset(42f, 34f),
                    end = Offset(66f, 62f)
                )
            )
        }
        // Медленный диагональный блик по стеклу
        val shimmerX = -70f + ((time * 1.4f) % 1f) * 250f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                start = Offset(shimmerX, 0f),
                end = Offset(shimmerX + 58f, 108f)
            ),
            topLeft = Offset.Zero,
            size = Size(108f, 108f)
        )
    }
}
