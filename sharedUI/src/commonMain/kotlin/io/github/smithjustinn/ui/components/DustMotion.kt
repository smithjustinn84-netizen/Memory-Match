package io.github.smithjustinn.ui.components

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import io.github.smithjustinn.theme.animateFloatOrStill

// Speeds are multiples of 0.05. After 20 base cycles every mote has made a whole
// number of trips, so restarting the clock preserves both height and sideways sway.
internal const val DUST_CYCLES = 20

@Composable
internal fun InfiniteTransition.dustProgress(cycleMillis: Int): State<Float> =
    animateFloatOrStill(
        still = 0f,
        initialValue = 0f,
        targetValue = DUST_CYCLES.toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = cycleMillis * DUST_CYCLES, easing = LinearEasing)),
        label = "dustProgress",
    )

internal fun dustPhase(
    progress: Float,
    speed: Float,
): Float = progress * speed % 1f
