package io.github.smithjustinn.ui.game.components.grid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.HeatAmber
import io.github.smithjustinn.theme.HeatAppColors
import io.github.smithjustinn.theme.HeatCoral
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.theme.animateFloatOrStill
import io.github.smithjustinn.ui.components.dustPhase
import io.github.smithjustinn.ui.components.dustProgress
import io.github.smithjustinn.ui.game.components.effects.FELT_BURN_DURATION_MS
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private const val SPOTLIGHT_X_START = 0.2f
private const val SPOTLIGHT_X_END = 0.8f
private const val SPOTLIGHT_X_STILL = 0.5f
private const val SPOTLIGHT_Y_OFFSET_FRACTION = 0.3f
private const val SPOTLIGHT_DURATION_MS = 15000
private const val SPOTLIGHT_OUT_MS = 150
private const val SPOTLIGHT_IN_MS = 400
private const val SPOTLIGHT_ALPHA = 0.35f
private const val SPOTLIGHT_RADIUS_MULTIPLIER = 0.9f

private const val LAMP_CENTER_X = 0.5f
private const val LAMP_CENTER_Y = 0.34f
private const val LAMP_RADIUS_FACTOR = 0.62f
private const val LAMP_CORE_ALPHA = 0.20f
private const val LAMP_MID_ALPHA = 0.05f

private const val VIGNETTE_MID_STOP = 0.74f
private const val VIGNETTE_MID_ALPHA = 0.12f
private const val VIGNETTE_EDGE_ALPHA = 0.42f
private const val VIGNETTE_RADIUS_FACTOR = 0.68f

private const val MOTES_CYCLE_DURATION_MS = 24000
private const val MOTE_DRIFT_X_FACTOR = 0.02f
private const val MOTE_EDGE_FADE_MARGIN = 0.14f
private const val MOTE_CORE_RADIUS_FACTOR = 0.45f
private const val MOTE_HALO_ALPHA_FACTOR = 0.25f
private const val TWO_PI = (2.0 * PI).toFloat()

@Immutable
private data class TableDustMoteSpec(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val phaseOffset: Float,
    val isIvory: Boolean,
)

private val TableDustMotes: List<TableDustMoteSpec> =
    listOf(
        TableDustMoteSpec(0.14f, 0.18f, 1.0f, 1.8f, 0.18f, 0.5f, isIvory = false),
        TableDustMoteSpec(0.26f, 0.62f, 1.2f, 1.5f, 0.15f, 1.7f, isIvory = true),
        TableDustMoteSpec(0.35f, 0.34f, 0.9f, 2.2f, 0.20f, 2.8f, isIvory = false),
        TableDustMoteSpec(0.43f, 0.81f, 1.1f, 1.6f, 0.16f, 0.9f, isIvory = true),
        TableDustMoteSpec(0.51f, 0.22f, 0.85f, 2.4f, 0.22f, 3.6f, isIvory = false),
        TableDustMoteSpec(0.57f, 0.54f, 1.3f, 1.5f, 0.17f, 4.9f, isIvory = true),
        TableDustMoteSpec(0.64f, 0.77f, 0.95f, 2.0f, 0.19f, 2.1f, isIvory = false),
        TableDustMoteSpec(0.72f, 0.29f, 1.15f, 1.7f, 0.16f, 5.4f, isIvory = true),
        TableDustMoteSpec(0.81f, 0.65f, 0.9f, 2.1f, 0.18f, 1.2f, isIvory = false),
        TableDustMoteSpec(0.88f, 0.41f, 1.25f, 1.5f, 0.14f, 4.0f, isIvory = true),
        TableDustMoteSpec(0.21f, 0.89f, 1.05f, 1.9f, 0.16f, 3.2f, isIvory = false),
        TableDustMoteSpec(0.48f, 0.46f, 1.0f, 2.0f, 0.20f, 5.8f, isIvory = false),
    )

/**
 * Felt texture and parlor atmosphere for the table: a slow drifting emerald spotlight, warm
 * overhead banker's lamp core, subtle drifting gold dust motes, and a
 * soft oak-rail perimeter vignette. Transparent to the screen-wide textured felt painted by
 * GameBackground so the HUD, cards, and table share one continuous surface.
 */
@Composable
internal fun GridBackground(modifier: Modifier = Modifier) {
    val colors = PokerTheme.colors
    val targetColor = colors.feltGreenCenter
    val isHeatMode = colors == HeatAppColors

    val burnProgress =
        animateFloatAsState(
            targetValue = if (isHeatMode) 1f else 0f,
            animationSpec = tween(durationMillis = FELT_BURN_DURATION_MS, easing = LinearEasing),
            label = "gridBurnProgress",
        )

    // The wrong colour of light greys the felt, so while the felt burns to another palette the
    // spotlight goes out and comes back in the new colour once the burn is over.
    var spotlightColor by remember { mutableStateOf(targetColor) }
    val strength = remember { Animatable(1f) }
    val isMotionReduced = PokerTheme.isMotionReduced
    LaunchedEffect(targetColor) {
        if (isMotionReduced) spotlightColor = targetColor
        if (spotlightColor != targetColor) {
            strength.animateTo(0f, tween(SPOTLIGHT_OUT_MS))
            spotlightColor = targetColor
            delay(FELT_BURN_DURATION_MS.toLong() - SPOTLIGHT_OUT_MS)
        }
        strength.animateTo(1f, tween(SPOTLIGHT_IN_MS))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "tableAtmosphere")
    val spotlightXState =
        infiniteTransition.animateFloatOrStill(
            still = SPOTLIGHT_X_STILL,
            initialValue = SPOTLIGHT_X_START,
            targetValue = SPOTLIGHT_X_END,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = SPOTLIGHT_DURATION_MS, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "spotlightX",
        )

    Box(modifier = modifier) {
        DriftingSpotlightLayer(
            spotlightColor = spotlightColor,
            spotlightXProvider = { spotlightXState.value },
            strengthProvider = { strength.value },
            modifier = Modifier.matchParentSize(),
        )

        OverheadBankerLampLayer(
            coolAtmosphereAlphaProvider = { (1f - burnProgress.value).coerceIn(0f, 1f) },
            modifier = Modifier.matchParentSize(),
        )

        val motesProgress = infiniteTransition.dustProgress(MOTES_CYCLE_DURATION_MS)
        TableDustMotesLayer(
            motesProgressProvider = { motesProgress.value },
            coolAtmosphereAlphaProvider = { (1f - burnProgress.value).coerceIn(0f, 1f) },
            modifier = Modifier.matchParentSize(),
        )

        TableRailVignetteLayer(modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun DriftingSpotlightLayer(
    spotlightColor: Color,
    spotlightXProvider: () -> Float,
    strengthProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    // Own layer, and nothing else in it: the spotlight redraws every frame, so it must not
    // re-record the grain or make the screen-wide felt and its siblings redraw with it.
    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    // Built once per size around x = 0 and slid sideways while drawing.
                    val spotlight =
                        Brush.radialGradient(
                            colors = listOf(spotlightColor.copy(alpha = SPOTLIGHT_ALPHA), Color.Transparent),
                            center = Offset(0f, size.height * SPOTLIGHT_Y_OFFSET_FRACTION),
                            radius = size.maxDimension * SPOTLIGHT_RADIUS_MULTIPLIER,
                        )

                    onDrawBehind {
                        val shift = size.width * spotlightXProvider()
                        translate(left = shift) {
                            drawRect(
                                brush = spotlight,
                                topLeft = Offset(-shift, 0f),
                                size = size,
                                alpha = strengthProvider(),
                            )
                        }
                    }
                },
    )
}

/** Warm overhead banker's lamp core that softly pools over the felt and yields to Heat Mode. */
@Composable
private fun OverheadBankerLampLayer(
    coolAtmosphereAlphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val champagne = PokerTheme.colors.champagneGold
    val gold = PokerTheme.colors.goldenYellow

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val center = Offset(size.width * LAMP_CENTER_X, size.height * LAMP_CENTER_Y)
                    val radius = size.maxDimension * LAMP_RADIUS_FACTOR
                    val lampBrush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    champagne.copy(alpha = LAMP_CORE_ALPHA),
                                    gold.copy(alpha = LAMP_MID_ALPHA),
                                    Color.Transparent,
                                ),
                            center = center,
                            radius = radius,
                        )

                    // The fire below the cards takes over as the overhead light fades.
                    val firelight =
                        Brush.radialGradient(
                            0f to HeatAmber.copy(alpha = 0.30f),
                            0.5f to HeatCoral.copy(alpha = 0.15f),
                            1f to Color.Transparent,
                            center = Offset(size.width / 2, size.height),
                            radius = size.height * 0.76f,
                        )
                    onDrawBehind {
                        val alpha = coolAtmosphereAlphaProvider()
                        if (alpha < 1f) drawRect(firelight, alpha = 1f - alpha)
                        if (alpha > 0f) {
                            drawCircle(brush = lampBrush, radius = radius, center = center, alpha = alpha)
                        }
                    }
                },
    )
}

/** Gentle champagne-gold dust motes drifting across the lamp cone; fades out as Heat Mode ignites. */
@Composable
private fun TableDustMotesLayer(
    motesProgressProvider: () -> Float,
    coolAtmosphereAlphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val champagne = PokerTheme.colors.champagneGold
    val ivory = PokerTheme.colors.ivory

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val densityPx = 1.dp.toPx()

                    onDrawBehind {
                        val masterAlpha = coolAtmosphereAlphaProvider()
                        if (masterAlpha <= 0f) return@onDrawBehind

                        val progress = motesProgressProvider()
                        TableDustMotes.forEach { mote ->
                            val phase = dustPhase(progress, mote.speed)
                            val rawY = mote.yOffset - phase
                            val yFrac = if (rawY < 0f) rawY + 1f else rawY
                            val sway = sin(phase * TWO_PI + mote.phaseOffset) * MOTE_DRIFT_X_FACTOR
                            val x = size.width * (mote.xFraction + sway)
                            val y = size.height * yFrac
                            val edgeFade = computeVerticalEdgeFade(yFrac)
                            val alpha = mote.peakAlpha * edgeFade * masterAlpha

                            if (alpha > 0f) {
                                val radius = mote.radiusDp * densityPx
                                val color = if (mote.isIvory) ivory else champagne
                                drawCircle(
                                    color = color,
                                    radius = radius,
                                    center = Offset(x, y),
                                    alpha = alpha * MOTE_HALO_ALPHA_FACTOR,
                                )
                                drawCircle(
                                    color = color,
                                    radius = radius * MOTE_CORE_RADIUS_FACTOR,
                                    center = Offset(x, y),
                                    alpha = alpha,
                                )
                            }
                        }
                    }
                },
    )
}

/** Static perimeter rail vignette grounding the baize felt edges like the Lobby card table. */
@Composable
private fun TableRailVignetteLayer(modifier: Modifier = Modifier) {
    val edgeColor = PokerTheme.colors.oakWood

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val vignette =
                        Brush.radialGradient(
                            0f to Color.Transparent,
                            VIGNETTE_MID_STOP to edgeColor.copy(alpha = VIGNETTE_MID_ALPHA),
                            1f to edgeColor.copy(alpha = VIGNETTE_EDGE_ALPHA),
                            center = center,
                            radius = size.maxDimension * VIGNETTE_RADIUS_FACTOR,
                        )
                    onDrawBehind {
                        drawRect(brush = vignette)
                    }
                },
    )
}

private fun computeVerticalEdgeFade(yFraction: Float): Float {
    val topFade = (yFraction / MOTE_EDGE_FADE_MARGIN).coerceIn(0f, 1f)
    val bottomFade = ((1f - yFraction) / MOTE_EDGE_FADE_MARGIN).coerceIn(0f, 1f)
    return minOf(topFade, bottomFade)
}
