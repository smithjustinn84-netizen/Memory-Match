package io.github.smithjustinn.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.FELT_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.PI
import kotlin.math.sin

private const val DEFAULT_LAMP_FOCUS_Y = 0.28f
private const val LAMP_BREATH_DURATION_MS = 16_000
private const val MOTES_CYCLE_DURATION_MS = 22_000
private const val LAMP_DRIFT_X_AMPLITUDE = 0.045f
private const val LAMP_CENTER_X = 0.5f
private const val LAMP_RADIUS_FACTOR = 0.92f
private const val LAMP_WARM_CORE_RADIUS_FACTOR = 0.56f
private const val LAMP_FELT_HIGHLIGHT_ALPHA = 0.42f
private const val LAMP_WARM_GOLD_CORE_ALPHA = 0.22f
private const val LAMP_WARM_GOLD_MID_ALPHA = 0.07f
private const val RAIL_VIGNETTE_EDGE_ALPHA = 0.48f
private const val RAIL_VIGNETTE_MID_ALPHA = 0.14f
private const val RAIL_VIGNETTE_RADIUS_FACTOR = 0.88f

private const val ARCH_OUTER_STROKE_DP = 1.0f
private const val ARCH_INNER_STROKE_DP = 0.75f
private const val ARCH_INNER_INSET_DP = 10f
private const val ARCH_DASH_ON_DP = 3f
private const val ARCH_DASH_OFF_DP = 4f
private const val ARCH_OUTER_TOP_ALPHA = 0.75f
private const val ARCH_OUTER_MID_ALPHA = 0.22f
private const val ARCH_INNER_TOP_ALPHA = 0.48f
private const val ARCH_INNER_MID_ALPHA = 0.15f
private const val ARCH_GRADIENT_MID_STOP = 0.48f
private const val ARCH_PORTRAIT_WIDTH_FACTOR = 0.84f
private const val ARCH_MAX_WIDTH_DP = 440f
private const val ARCH_PORTRAIT_TOP_FACTOR = 0.085f
private const val ARCH_PORTRAIT_BOTTOM_FACTOR = 0.58f
private const val ARCH_LANDSCAPE_CENTER_X_FACTOR = 0.235f
private const val ARCH_LANDSCAPE_WIDTH_FACTOR = 0.40f
private const val ARCH_LANDSCAPE_MAX_HEIGHT_FACTOR = 0.78f
private const val ARCH_LANDSCAPE_TOP_FACTOR = 0.16f
private const val ARCH_LANDSCAPE_BOTTOM_FACTOR = 0.88f
private const val ARCH_TOP_CLEARANCE_GAP_DP = 14f
private const val ARCH_DOME_HEIGHT_RATIO = 0.72f
private const val ARCH_START_DEG = 180f
private const val ARCH_SWEEP_DEG = 180f
private const val INLAY_KEYSTONE_SIZE_DP = 4.5f
private const val INLAY_KEYSTONE_HALO_DP = 12f
private const val INLAY_KEYSTONE_ALPHA = 0.90f
private const val INLAY_KEYSTONE_HALO_ALPHA = 0.30f
private const val GRADIENT_STOP_INNER_RIGHT = 0.78f

private const val MOTE_DRIFT_X_FACTOR = 0.025f
private const val MOTE_EDGE_FADE_MARGIN = 0.14f
private const val MOTE_LAMP_BOOST = 0.65f
private const val MOTE_BASE_VISIBILITY = 0.35f
private const val MOTE_CORE_RADIUS_FACTOR = 0.42f
private const val MOTE_HALO_ALPHA_FACTOR = 0.28f
private const val TWO_PI = (2.0 * PI).toFloat()

@Immutable
private data class DustMoteSpec(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val peakAlpha: Float,
    val phaseOffset: Float,
    val isIvory: Boolean,
)

private val DustMotes: List<DustMoteSpec> =
    listOf(
        DustMoteSpec(0.16f, 0.12f, 1.0f, 2.2f, 0.28f, 0.4f, isIvory = false),
        DustMoteSpec(0.24f, 0.48f, 1.4f, 1.6f, 0.24f, 1.3f, isIvory = true),
        DustMoteSpec(0.31f, 0.78f, 0.8f, 2.8f, 0.32f, 2.1f, isIvory = false),
        DustMoteSpec(0.38f, 0.26f, 1.2f, 1.9f, 0.26f, 3.0f, isIvory = true),
        DustMoteSpec(0.44f, 0.62f, 0.9f, 2.5f, 0.36f, 0.9f, isIvory = false),
        DustMoteSpec(0.49f, 0.08f, 1.5f, 1.5f, 0.30f, 4.2f, isIvory = true),
        DustMoteSpec(0.53f, 0.39f, 1.1f, 3.0f, 0.34f, 2.6f, isIvory = false),
        DustMoteSpec(0.58f, 0.85f, 0.85f, 2.0f, 0.28f, 5.1f, isIvory = false),
        DustMoteSpec(0.63f, 0.19f, 1.3f, 1.7f, 0.24f, 1.8f, isIvory = true),
        DustMoteSpec(0.69f, 0.56f, 1.0f, 2.6f, 0.30f, 3.7f, isIvory = false),
        DustMoteSpec(0.76f, 0.33f, 1.4f, 1.8f, 0.22f, 0.2f, isIvory = true),
        DustMoteSpec(0.83f, 0.71f, 0.9f, 2.3f, 0.24f, 4.8f, isIvory = false),
        DustMoteSpec(0.21f, 0.91f, 1.1f, 1.6f, 0.20f, 2.9f, isIvory = false),
        DustMoteSpec(0.47f, 0.73f, 1.25f, 2.1f, 0.32f, 5.5f, isIvory = true),
        DustMoteSpec(0.61f, 0.44f, 0.95f, 2.4f, 0.30f, 1.1f, isIvory = false),
        DustMoteSpec(0.79f, 0.15f, 1.15f, 1.5f, 0.20f, 3.4f, isIvory = true),
    )

/**
 * Styling and live draw-phase animation providers for [CardRoomTableBackground].
 * Lambdas are read strictly inside draw blocks so no frames trigger recomposition.
 */
@Immutable
data class CardRoomBackdropState(
    val lampIntensity: () -> Float = { 1f },
    val lampFocusYFraction: () -> Float = { DEFAULT_LAMP_FOCUS_Y },
    val inlayAlpha: () -> Float = { 1f },
    /** Bottom edge, in px from the top of the backdrop, of any chrome the inlay arch must stay below. */
    val inlayTopClearancePx: () -> Float = { 0f },
    /** Whether the host lays the hero out in its landscape column; the arch follows it to the left. */
    val inlayLandscape: Boolean = false,
    val motesAlpha: () -> Float = { 1f },
    val showTableInlay: Boolean = true,
    val showDustMotes: Boolean = true,
)

/**
 * Continuous "Card Room" table backdrop: woven emerald baize felt, an overhead warm brass lamp
 * spotlight, a subtle casino brass table inlay arc, lazy drifting gold dust motes, and a soft
 * table-rail vignette.
 *
 * Designed to stay mounted continuously from the splash intro into the settled Start screen so
 * there is zero backdrop fade or animation reset.
 */
@Composable
fun CardRoomTableBackground(
    modifier: Modifier = Modifier,
    state: CardRoomBackdropState = CardRoomBackdropState(),
) {
    val transition = rememberInfiniteTransition(label = "card_room_backdrop")
    val lampBreath =
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = LAMP_BREATH_DURATION_MS, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "lamp_breath",
        )
    val motesProgress =
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = MOTES_CYCLE_DURATION_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "motes_progress",
        )

    Box(modifier = modifier.fillMaxSize()) {
        StaticFeltLayer(modifier = Modifier.matchParentSize())

        OverheadLampLayer(
            lampBreathProvider = { lampBreath.value },
            lampIntensity = state.lampIntensity,
            lampFocusYFraction = state.lampFocusYFraction,
            modifier = Modifier.matchParentSize(),
        )

        if (state.showTableInlay) {
            BrassTableInlayLayer(
                inlayAlpha = state.inlayAlpha,
                topClearancePx = state.inlayTopClearancePx,
                isPhoneLandscape = state.inlayLandscape,
                modifier = Modifier.matchParentSize(),
            )
        }

        if (state.showDustMotes) {
            AmbientDustMotesLayer(
                motesProgressProvider = { motesProgress.value },
                motesAlpha = state.motesAlpha,
                lampFocusYFraction = state.lampFocusYFraction,
                modifier = Modifier.matchParentSize(),
            )
        }

        RailVignetteLayer(modifier = Modifier.matchParentSize())
    }
}

/** Static woven wool baize base, recorded once per window size. */
@Composable
private fun StaticFeltLayer(modifier: Modifier = Modifier) {
    val colors = PokerTheme.colors
    val feltBrush = PokerTheme.textures.feltBrush

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val baseGradient =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    colors.feltGreenTop,
                                    colors.feltGreen,
                                    colors.feltGreenDark,
                                ),
                            center = Offset(size.width * LAMP_CENTER_X, size.height * DEFAULT_LAMP_FOCUS_Y),
                            radius = size.maxDimension * LAMP_RADIUS_FACTOR,
                        )
                    onDrawBehind {
                        drawRect(brush = baseGradient)
                        if (feltBrush != null) {
                            drawRect(brush = feltBrush, alpha = FELT_TEXTURE_ALPHA)
                        }
                    }
                },
    )
}

/** Warm overhead banker's lamp cone that illuminates during splash and gently breathes. */
@Composable
private fun OverheadLampLayer(
    lampBreathProvider: () -> Float,
    lampIntensity: () -> Float,
    lampFocusYFraction: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val outerRadius = size.maxDimension * LAMP_RADIUS_FACTOR
                    val warmRadius = size.maxDimension * LAMP_WARM_CORE_RADIUS_FACTOR
                    val emeraldPool =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    colors.feltGreenCenter.copy(alpha = LAMP_FELT_HIGHLIGHT_ALPHA),
                                    Color.Transparent,
                                ),
                            center = Offset.Zero,
                            radius = outerRadius,
                        )
                    val brassGlow =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    colors.champagneGold.copy(alpha = LAMP_WARM_GOLD_CORE_ALPHA),
                                    colors.goldenYellow.copy(alpha = LAMP_WARM_GOLD_MID_ALPHA),
                                    Color.Transparent,
                                ),
                            center = Offset.Zero,
                            radius = warmRadius,
                        )

                    onDrawBehind {
                        val intensity = lampIntensity().coerceIn(0f, 1f)
                        if (intensity <= 0f) return@onDrawBehind

                        val focusX = size.width * (LAMP_CENTER_X + lampBreathProvider() * LAMP_DRIFT_X_AMPLITUDE)
                        val focusY = size.height * lampFocusYFraction()
                        translate(left = focusX, top = focusY) {
                            drawCircle(
                                brush = emeraldPool,
                                radius = outerRadius,
                                center = Offset.Zero,
                                alpha = intensity,
                            )
                            drawCircle(
                                brush = brassGlow,
                                radius = warmRadius,
                                center = Offset.Zero,
                                alpha = intensity,
                            )
                        }
                    }
                },
    )
}

/** Art Deco vaulted double-pinstripe brass arch with an apex keystone diamond framing the hero. */
@Composable
private fun BrassTableInlayLayer(
    inlayAlpha: () -> Float,
    topClearancePx: () -> Float,
    isPhoneLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val gold = PokerTheme.colors.goldenYellow
    val champagne = PokerTheme.colors.champagneGold

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val centerX =
                        if (isPhoneLandscape) {
                            size.width * ARCH_LANDSCAPE_CENTER_X_FACTOR
                        } else {
                            size.width * LAMP_CENTER_X
                        }
                    val archWidth =
                        if (isPhoneLandscape) {
                            minOf(
                                size.width * ARCH_LANDSCAPE_WIDTH_FACTOR,
                                size.height * ARCH_LANDSCAPE_MAX_HEIGHT_FACTOR,
                            )
                        } else {
                            minOf(size.width * ARCH_PORTRAIT_WIDTH_FACTOR, ARCH_MAX_WIDTH_DP.dp.toPx())
                        }
                    val topFactor = if (isPhoneLandscape) ARCH_LANDSCAPE_TOP_FACTOR else ARCH_PORTRAIT_TOP_FACTOR
                    val bottomFactor =
                        if (isPhoneLandscape) ARCH_LANDSCAPE_BOTTOM_FACTOR else ARCH_PORTRAIT_BOTTOM_FACTOR
                    // Read here so the paths are rebuilt when the measured chrome moves.
                    val top = maxOf(size.height * topFactor, topClearancePx() + ARCH_TOP_CLEARANCE_GAP_DP.dp.toPx())
                    val bottom = size.height * bottomFactor
                    val left = centerX - archWidth / 2f
                    val right = centerX + archWidth / 2f
                    val domeHeight = archWidth * ARCH_DOME_HEIGHT_RATIO
                    val insetPx = ARCH_INNER_INSET_DP.dp.toPx()

                    val outerPath = buildVaultedArchPath(left, top, right, bottom, domeHeight)
                    val innerPath =
                        buildVaultedArchPath(
                            left = left + insetPx,
                            top = top + insetPx,
                            right = right - insetPx,
                            bottom = bottom,
                            domeHeight = (domeHeight - insetPx * 2f).coerceAtLeast(insetPx),
                        )

                    val outerBrush =
                        Brush.verticalGradient(
                            0f to champagne.copy(alpha = ARCH_OUTER_TOP_ALPHA),
                            ARCH_GRADIENT_MID_STOP to gold.copy(alpha = ARCH_OUTER_MID_ALPHA),
                            1f to Color.Transparent,
                            startY = top,
                            endY = bottom,
                        )
                    val innerBrush =
                        Brush.verticalGradient(
                            0f to champagne.copy(alpha = ARCH_INNER_TOP_ALPHA),
                            ARCH_GRADIENT_MID_STOP to gold.copy(alpha = ARCH_INNER_MID_ALPHA),
                            1f to Color.Transparent,
                            startY = top + insetPx,
                            endY = bottom,
                        )
                    val outerStroke = Stroke(width = ARCH_OUTER_STROKE_DP.dp.toPx())
                    val innerStroke =
                        Stroke(
                            width = ARCH_INNER_STROKE_DP.dp.toPx(),
                            pathEffect =
                                PathEffect.dashPathEffect(
                                    floatArrayOf(ARCH_DASH_ON_DP.dp.toPx(), ARCH_DASH_OFF_DP.dp.toPx()),
                                    0f,
                                ),
                        )

                    val keystoneSize = INLAY_KEYSTONE_SIZE_DP.dp.toPx()
                    val keystoneHaloRadius = INLAY_KEYSTONE_HALO_DP.dp.toPx()
                    val keystoneCenter = Offset(centerX, top)
                    val keystoneHaloBrush =
                        Brush.radialGradient(
                            colors = listOf(champagne.copy(alpha = INLAY_KEYSTONE_HALO_ALPHA), Color.Transparent),
                            center = keystoneCenter,
                            radius = keystoneHaloRadius,
                        )
                    val keystonePath =
                        Path().apply {
                            moveTo(keystoneCenter.x, keystoneCenter.y - keystoneSize)
                            lineTo(keystoneCenter.x + keystoneSize, keystoneCenter.y)
                            lineTo(keystoneCenter.x, keystoneCenter.y + keystoneSize)
                            lineTo(keystoneCenter.x - keystoneSize, keystoneCenter.y)
                            close()
                        }

                    onDrawBehind {
                        val alpha = inlayAlpha().coerceIn(0f, 1f)
                        if (alpha <= 0f) return@onDrawBehind

                        drawPath(path = outerPath, brush = outerBrush, style = outerStroke, alpha = alpha)
                        drawPath(path = innerPath, brush = innerBrush, style = innerStroke, alpha = alpha)
                        drawCircle(
                            brush = keystoneHaloBrush,
                            radius = keystoneHaloRadius,
                            center = keystoneCenter,
                            alpha = alpha,
                        )
                        drawPath(path = keystonePath, color = champagne, alpha = INLAY_KEYSTONE_ALPHA * alpha)
                    }
                },
    )
}

private fun buildVaultedArchPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    domeHeight: Float,
): Path {
    val domeBottom = (top + domeHeight).coerceAtMost(bottom)
    val springY = top + (domeBottom - top) / 2f
    return Path().apply {
        moveTo(left, bottom)
        lineTo(left, springY)
        arcTo(
            rect = Rect(left, top, right, domeBottom),
            startAngleDegrees = ARCH_START_DEG,
            sweepAngleDegrees = ARCH_SWEEP_DEG,
            forceMoveTo = false,
        )
        lineTo(right, bottom)
    }
}

/** Lazy warm champagne-gold dust motes drifting upward through the overhead banker's lamp beam. */
@Composable
private fun AmbientDustMotesLayer(
    motesProgressProvider: () -> Float,
    motesAlpha: () -> Float,
    lampFocusYFraction: () -> Float,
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
                        val masterAlpha = motesAlpha().coerceIn(0f, 1f)
                        if (masterAlpha <= 0f) return@onDrawBehind

                        val progress = motesProgressProvider()
                        val lampX = size.width * LAMP_CENTER_X
                        val lampY = size.height * lampFocusYFraction()
                        val lampReach = size.maxDimension * LAMP_WARM_CORE_RADIUS_FACTOR

                        DustMotes.forEach { mote ->
                            val rawY = (mote.yOffset - progress * mote.speed) % 1f
                            val yFrac = if (rawY < 0f) rawY + 1f else rawY
                            val sway = sin(progress * TWO_PI * mote.speed + mote.phaseOffset) * MOTE_DRIFT_X_FACTOR
                            val x = size.width * (mote.xFraction + sway)
                            val y = size.height * yFrac

                            val edgeFade = computeVerticalEdgeFade(yFrac)
                            val dx = x - lampX
                            val dy = y - lampY
                            val distRatio = ((dx * dx + dy * dy) / (lampReach * lampReach)).coerceIn(0f, 1f)
                            val lampBoost = MOTE_BASE_VISIBILITY + MOTE_LAMP_BOOST * (1f - distRatio)
                            val alpha = mote.peakAlpha * edgeFade * lampBoost * masterAlpha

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

/** Soft outer perimeter darkening to frame the felt rail and give HUD controls contrast. */
@Composable
private fun RailVignetteLayer(modifier: Modifier = Modifier) {
    val edgeColor = PokerTheme.colors.oakWood

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val vignette =
                        Brush.radialGradient(
                            0f to Color.Transparent,
                            GRADIENT_STOP_INNER_RIGHT to edgeColor.copy(alpha = RAIL_VIGNETTE_MID_ALPHA),
                            1f to edgeColor.copy(alpha = RAIL_VIGNETTE_EDGE_ALPHA),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.maxDimension * RAIL_VIGNETTE_RADIUS_FACTOR,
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
