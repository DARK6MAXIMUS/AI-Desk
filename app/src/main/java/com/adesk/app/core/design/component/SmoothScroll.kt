package com.adesk.app.core.design.component

import android.animation.ValueAnimator
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.math.abs

/**
 * Плавная инерция с ограничением максимальной скорости:
 * мягкий выкат без рывков на быстром свайпе. Системное отключение анимаций уважается.
 */
@Composable
fun rememberSmoothFlingBehavior(): FlingBehavior {
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    if (!animationsEnabled) return remember { NoFlingBehavior }
    val decay = remember {
        exponentialDecay<Float>(frictionMultiplier = 0.55f, absVelocityThreshold = 0.1f)
    }
    return remember(decay) { SmoothFlingBehavior(decay) }
}

private object NoFlingBehavior : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float = 0f
}

private class SmoothFlingBehavior(
    private val decay: DecayAnimationSpec<Float>
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val clampedVelocity = initialVelocity.coerceIn(-MAX_FLING_VELOCITY, MAX_FLING_VELOCITY)
        var lastVelocity = clampedVelocity
        var lastValue = 0f
        AnimationState(initialValue = 0f, initialVelocity = clampedVelocity).animateDecay(decay) {
            val delta = value - lastValue
            val consumed = scrollBy(delta)
            lastValue = value
            lastVelocity = velocity
            if (abs(delta - consumed) > 0.5f) cancelAnimation()
        }
        return lastVelocity
    }

    private companion object {
        const val MAX_FLING_VELOCITY = 5200f
    }
}
