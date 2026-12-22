package io.github.smithjustinn.theme

import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.MotionDurationScale

/** Provided by [AppTheme]; read it as [PokerTheme.isMotionReduced]. */
internal val LocalReducedMotion = compositionLocalOf { false }

/**
 * Whether the player asked the system for less motion: "Remove animations" (an animator duration
 * scale of 0) on Android, "Reduce Motion" on iOS. Compose puts both into the composition's
 * [MotionDurationScale], whose factor is snapshot state, so readers recompose when it changes.
 * Desktop has no such element and always moves.
 */
@Composable
internal fun isReducedMotionRequested(): Boolean =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f

/**
 * An endless decorative animation, or [still] when motion is reduced.
 *
 * Under a duration scale of 0 Compose stops an infinite transition on its target value, which is an
 * extreme (dimmest, furthest left), so every loop names the frame it should rest on instead.
 */
@Composable
internal fun InfiniteTransition.animateFloatOrStill(
    still: Float,
    initialValue: Float,
    targetValue: Float,
    animationSpec: InfiniteRepeatableSpec<Float>,
    label: String = "FloatAnimation",
): State<Float> =
    if (PokerTheme.isMotionReduced) {
        rememberUpdatedState(still)
    } else {
        animateFloat(
            initialValue = initialValue,
            targetValue = targetValue,
            animationSpec = animationSpec,
            label = label,
        )
    }
