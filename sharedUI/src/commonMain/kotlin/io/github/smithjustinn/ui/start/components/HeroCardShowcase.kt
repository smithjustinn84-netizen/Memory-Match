package io.github.smithjustinn.ui.start.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.theme.animateFloatOrStill
import io.github.smithjustinn.ui.assets.getPreferredColor
import io.github.smithjustinn.ui.assets.toColor
import io.github.smithjustinn.ui.game.components.cards.CardBack
import io.github.smithjustinn.ui.game.components.cards.CardFace
import io.github.smithjustinn.ui.game.components.cards.HALF_ROTATION
import io.github.smithjustinn.ui.game.components.cards.calculateSuitColor
import io.github.smithjustinn.ui.game.components.grid.CARD_ASPECT_RATIO
import io.github.smithjustinn.ui.splash.HeroLeftCard
import io.github.smithjustinn.ui.splash.HeroRightCard
import io.github.smithjustinn.ui.splash.SplashCardSpec
import io.github.smithjustinn.ui.splash.computeHeroCardTransform
import io.github.smithjustinn.ui.splash.splashIdleBlend
import io.github.smithjustinn.ui.splash.splashMatchBloomAlpha
import io.github.smithjustinn.ui.splash.splashMatchBloomScale
import io.github.smithjustinn.ui.splash.splashMatchFoilSweep
import io.github.smithjustinn.ui.splash.timelinePulse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private const val PAIR_WIDTH_FACTOR = 2.92f
private const val CARD_ELEVATION_DP = 12
private const val CARD_INNER_FRAME_INSET_DP = 6f
private const val CARD_INNER_FRAME_RADIUS_DP = 8f
private const val CARD_INNER_FRAME_STROKE_DP = 0.75f
private const val CARD_INNER_FRAME_ALPHA = 0.32f
private const val CAMERA_DISTANCE = 12f
private const val FULL_CIRCLE_DEG = 360f
private const val THREE_QUARTER_CIRCLE_DEG = 270f

private const val IDLE_FLOAT_DURATION_MS = 2800
private const val IDLE_SWAY_DURATION_MS = 3400
private const val IDLE_HALO_PULSE_DURATION_MS = 4200
private const val GLINT_CYCLE_DURATION_MS = 5600
private const val IDLE_MAX_FLOAT_DP = 3.5f
private const val IDLE_MAX_SWAY_DEG = 2.0f
private const val IDLE_HALO_PULSE_MIN = 0.88f
private const val IDLE_HALO_PULSE_MAX = 1.08f

private const val BLOOM_RADIUS_FACTOR = 0.76f
private const val BLOOM_CORE_ALPHA = 0.56f
private const val BLOOM_MID_ALPHA = 0.20f

private const val SHEEN_BAND_HALF_WIDTH = 0.28f
private const val SHEEN_PEAK_ALPHA = 0.36f
private const val SHEEN_TRAVEL_PADDING = 0.4f

private const val FLOURISH_DURATION_MS = 520
private const val FLOURISH_RIGHT_DELAY_MS = 75L
private const val GLINT_MIN_SCALE = 0.35f
private const val GLINT_PEAK_ALPHA = 0.85f
private const val GLINT_HALO_ALPHA = 0.48f
private const val GLINT_ROTATION_DEG = 25f
private const val TWO_PI = (2.0 * PI).toFloat()

@Immutable
private data class BrassGlintSpec(
    val offsetXFactor: Float,
    val offsetYFactor: Float,
    val radiusDp: Float,
    val phase: Float,
)

private val HeroGlints: List<BrassGlintSpec> =
    listOf(
        BrassGlintSpec(-0.37f, -0.43f, 8.5f, 0.0f),
        BrassGlintSpec(0.41f, -0.36f, 6.5f, 1.4f),
        BrassGlintSpec(-0.44f, 0.29f, 5.5f, 2.8f),
        BrassGlintSpec(0.33f, 0.41f, 7.5f, 4.1f),
        BrassGlintSpec(0.0f, -0.46f, 5.0f, 5.2f),
        BrassGlintSpec(-0.30f, 0.45f, 4.5f, 2.0f),
    )

@Immutable
data class HeroCardStyle(
    val backTheme: CardBackTheme = CardBackTheme.CLASSIC,
    val symbolTheme: CardSymbolTheme = CardSymbolTheme.CLASSIC,
    val areSuitsMultiColored: Boolean = false,
)

/**
 * Unified hero pair of Aces (Hearts over Spades) used continuously from the Splash deal/flip/match
 * sequence straight into the settled Start screen header.
 *
 * All motion, halo bloom, specular foil sweep, and ambient brass glints read state strictly in
 * draw/graphicsLayer phases so the sequence never recomposes per frame.
 */
@Composable
fun HeroCardShowcase(
    cardWidth: Dp,
    introTimeProvider: () -> Float,
    isInteractive: Boolean,
    onFlourishTrigger: () -> Unit,
    modifier: Modifier = Modifier,
    style: HeroCardStyle = HeroCardStyle(),
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_showcase_idle")
    val idleFloatDp =
        infiniteTransition.animateFloatOrStill(
            still = 0f,
            initialValue = -IDLE_MAX_FLOAT_DP,
            targetValue = IDLE_MAX_FLOAT_DP,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(IDLE_FLOAT_DURATION_MS, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "hero_float",
        )
    val idleSwayDeg =
        infiniteTransition.animateFloatOrStill(
            still = 0f,
            initialValue = -IDLE_MAX_SWAY_DEG,
            targetValue = IDLE_MAX_SWAY_DEG,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(IDLE_SWAY_DURATION_MS, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "hero_sway",
        )
    val haloBreath =
        infiniteTransition.animateFloatOrStill(
            still = 1f,
            initialValue = IDLE_HALO_PULSE_MIN,
            targetValue = IDLE_HALO_PULSE_MAX,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(IDLE_HALO_PULSE_DURATION_MS, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "hero_halo_breath",
        )
    val glintPhase =
        infiniteTransition.animateFloatOrStill(
            still = 0f,
            initialValue = 0f,
            targetValue = TWO_PI,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(GLINT_CYCLE_DURATION_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "hero_glints",
        )

    val scope = rememberCoroutineScope()
    val leftFlourish = remember { Animatable(0f) }
    val rightFlourish = remember { Animatable(0f) }

    val clickModifier =
        if (isInteractive && !PokerTheme.isMotionReduced) {
            // A flourish for the eye only, so screen readers are not offered a nameless button.
            Modifier.clearAndSetSemantics { }.clickable(
                interactionSource = null,
                indication = null,
                onClick = {
                    if (!leftFlourish.isRunning && !rightFlourish.isRunning) {
                        onFlourishTrigger()
                        scope.launch {
                            launch {
                                leftFlourish.snapTo(0f)
                                leftFlourish.animateTo(
                                    FULL_CIRCLE_DEG,
                                    tween(FLOURISH_DURATION_MS, easing = FastOutSlowInEasing),
                                )
                                leftFlourish.snapTo(0f)
                            }
                            launch {
                                delay(FLOURISH_RIGHT_DELAY_MS)
                                rightFlourish.snapTo(0f)
                                rightFlourish.animateTo(
                                    FULL_CIRCLE_DEG,
                                    tween(FLOURISH_DURATION_MS, easing = FastOutSlowInEasing),
                                )
                                rightFlourish.snapTo(0f)
                            }
                        }
                    }
                },
            )
        } else {
            Modifier
        }

    val pairWidth = cardWidth * PAIR_WIDTH_FACTOR
    val cardHeight = cardWidth / CARD_ASPECT_RATIO

    Box(
        modifier =
            modifier
                .size(width = pairWidth, height = cardHeight)
                .then(clickModifier)
                .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        HeroBrassHalo(
            introTimeProvider = introTimeProvider,
            haloBreathProvider = { haloBreath.value },
            modifier = Modifier.matchParentSize(),
        )

        BrassWings(introTimeProvider, Modifier.matchParentSize())
        HeroBrassGlints(
            introTimeProvider = introTimeProvider,
            glintPhaseProvider = { glintPhase.value },
            modifier = Modifier.matchParentSize(),
        )

        HeroShowcaseCards(
            cardWidth = cardWidth,
            style = style,
            introTimeProvider = introTimeProvider,
            idleFloatDpProvider = { idleFloatDp.value },
            idleSwayDegProvider = { idleSwayDeg.value },
            leftFlourish = { leftFlourish.value },
            rightFlourish = { rightFlourish.value },
        )
    }
}

@Composable
private fun HeroShowcaseCards(
    cardWidth: Dp,
    style: HeroCardStyle,
    introTimeProvider: () -> Float,
    idleFloatDpProvider: () -> Float,
    idleSwayDegProvider: () -> Float,
    leftFlourish: () -> Float,
    rightFlourish: () -> Float,
) {
    Box(
        modifier =
            Modifier.graphicsLayer {
                val idle = splashIdleBlend(introTimeProvider())
                translationY = idleFloatDpProvider().dp.toPx() * idle
            },
        contentAlignment = Alignment.Center,
    ) {
        HeroAceCard(
            spec = HeroRightCard,
            cardWidth = cardWidth,
            style = style,
            introTimeProvider = introTimeProvider,
            idleSwayProvider = idleSwayDegProvider,
            flourishRotationProvider = rightFlourish,
        )
        HeroAceCard(
            spec = HeroLeftCard,
            cardWidth = cardWidth,
            style = style,
            introTimeProvider = introTimeProvider,
            idleSwayProvider = idleSwayDegProvider,
            flourishRotationProvider = leftFlourish,
        )
    }
}

/** Warm brass-gold ambient halo that surges at the match beat and settles into living idle breath. */
@Composable
private fun HeroBrassHalo(
    introTimeProvider: () -> Float,
    haloBreathProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val gold = PokerTheme.colors.goldenYellow

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val radius = size.maxDimension * BLOOM_RADIUS_FACTOR
                    val brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    gold.copy(alpha = BLOOM_CORE_ALPHA),
                                    gold.copy(alpha = BLOOM_MID_ALPHA),
                                    Color.Transparent,
                                ),
                            radius = radius,
                        )
                    onDrawBehind {
                        val now = introTimeProvider()
                        val alpha = splashMatchBloomAlpha(now)
                        if (alpha <= 0f) return@onDrawBehind

                        val idle = splashIdleBlend(now)
                        val pulseScale = lerp(1f, haloBreathProvider(), idle)
                        val bloomScale = splashMatchBloomScale(now) * pulseScale
                        scale(bloomScale) {
                            drawCircle(brush = brush, radius = radius, alpha = alpha)
                        }
                    }
                },
    )
}

/** Single-canvas twinkling champagne-gold 4-point sparkles that fade in once the hero settles. */
@Composable
private fun HeroBrassGlints(
    introTimeProvider: () -> Float,
    glintPhaseProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val champagne = PokerTheme.colors.champagneGold
    val gold = PokerTheme.colors.goldenYellow

    Spacer(
        modifier =
            modifier
                .graphicsLayer()
                .drawWithCache {
                    val densityPx = 1.dp.toPx()
                    val halo = Brush.radialGradient(listOf(gold, gold.copy(alpha = 0f)), Offset.Zero, 1.8f)
                    val unitStarPath =
                        Path().apply {
                            moveTo(0f, -1f)
                            quadraticTo(0f, 0f, 1f, 0f)
                            quadraticTo(0f, 0f, 0f, 1f)
                            quadraticTo(0f, 0f, -1f, 0f)
                            quadraticTo(0f, 0f, 0f, -1f)
                            close()
                        }

                    onDrawBehind {
                        val idle = splashIdleBlend(introTimeProvider())
                        if (idle <= 0f) return@onDrawBehind

                        val phase = glintPhaseProvider()
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f

                        HeroGlints.forEach { glint ->
                            val wave = (sin(phase + glint.phase) + 1f) * 0.5f
                            val alpha = wave * GLINT_PEAK_ALPHA * idle
                            if (alpha > 0f) {
                                val radius = glint.radiusDp * densityPx * lerp(GLINT_MIN_SCALE, 1f, wave)
                                val cx = centerX + size.width * glint.offsetXFactor
                                val cy = centerY + size.height * glint.offsetYFactor
                                val angle = sin(phase + glint.phase) * GLINT_ROTATION_DEG

                                withTransform({
                                    translate(left = cx, top = cy)
                                    rotate(degrees = angle, pivot = Offset.Zero)
                                    scale(scaleX = radius, scaleY = radius, pivot = Offset.Zero)
                                }) {
                                    drawCircle(halo, 1.8f, Offset.Zero, alpha = alpha * GLINT_HALO_ALPHA)
                                    drawPath(path = unitStarPath, color = champagne, alpha = alpha)
                                }
                            }
                        }
                    }
                },
    )
}

@Composable
private fun HeroAceCard(
    spec: SplashCardSpec,
    cardWidth: Dp,
    style: HeroCardStyle,
    introTimeProvider: () -> Float,
    idleSwayProvider: () -> Float,
    flourishRotationProvider: () -> Float,
) {
    val cardTheme = CardTheme(back = style.backTheme, skin = style.symbolTheme)
    val backColor = cardTheme.backColorHex?.toColor() ?: cardTheme.back.getPreferredColor()
    val suitColor =
        calculateSuitColor(
            suit = spec.suit,
            areSuitsMultiColored = style.areSuitsMultiColored,
            theme = cardTheme.skin,
        )
    val colors = PokerTheme.colors
    val shape = PokerTheme.shapes.medium
    val linenBrush = Brush.verticalGradient(colors = listOf(colors.cardStock, colors.ivory))
    val cardPaperBrush = PokerTheme.textures.cardPaperBrush
    val gold = colors.goldenYellow

    val flipRotation =
        remember(spec, introTimeProvider, flourishRotationProvider) {
            derivedStateOf {
                computeHeroCardTransform(
                    spec = spec,
                    timeMs = introTimeProvider(),
                    flourishRotationY = flourishRotationProvider(),
                ).rotationY
            }
        }
    val showFace by remember(flipRotation) {
        derivedStateOf {
            val normalized = ((flipRotation.value % FULL_CIRCLE_DEG) + FULL_CIRCLE_DEG) % FULL_CIRCLE_DEG
            normalized <= HALF_ROTATION || normalized >= THREE_QUARTER_CIRCLE_DEG
        }
    }

    Box(
        modifier =
            Modifier
                .width(cardWidth)
                .aspectRatio(CARD_ASPECT_RATIO)
                .graphicsLayer {
                    val t =
                        computeHeroCardTransform(
                            spec = spec,
                            timeMs = introTimeProvider(),
                            idleSwayDeg = idleSwayProvider(),
                            flourishRotationY = flourishRotationProvider(),
                        )
                    translationX = t.translationXFactor * size.width
                    translationY = t.translationYFactor * size.height
                    rotationZ = t.rotationZ
                    rotationY = t.rotationY
                    scaleX = t.scale
                    scaleY = t.scale
                    alpha = t.alpha
                    cameraDistance = CAMERA_DISTANCE * density
                    shadowElevation = CARD_ELEVATION_DP.dp.toPx()
                    this.shape = shape
                    clip = true
                }.then(
                    if (showFace) {
                        Modifier.background(linenBrush)
                    } else {
                        Modifier.background(backColor)
                    },
                ).drawWithContent {
                    drawContent()
                    if (showFace) {
                        if (cardPaperBrush != null) {
                            drawRect(brush = cardPaperBrush, alpha = CARD_PAPER_TEXTURE_ALPHA)
                        }
                        val insetPx = CARD_INNER_FRAME_INSET_DP.dp.toPx()
                        val cornerPx = CARD_INNER_FRAME_RADIUS_DP.dp.toPx()
                        drawRoundRect(
                            color = gold.copy(alpha = CARD_INNER_FRAME_ALPHA),
                            topLeft = Offset(insetPx, insetPx),
                            size = Size(size.width - insetPx * 2f, size.height - insetPx * 2f),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = CARD_INNER_FRAME_STROKE_DP.dp.toPx()),
                        )
                        val sweep = splashMatchFoilSweep(introTimeProvider())
                        if (sweep > 0f) {
                            val sheenAlpha = timelinePulse(sweep) * SHEEN_PEAK_ALPHA
                            val travel = lerp(-SHEEN_TRAVEL_PADDING, 1f + SHEEN_TRAVEL_PADDING, sweep)
                            val band = size.maxDimension * SHEEN_BAND_HALF_WIDTH
                            val center = Offset(size.width * travel, size.height * travel)
                            val sheenBrush =
                                Brush.linearGradient(
                                    colors =
                                        listOf(
                                            Color.Transparent,
                                            gold.copy(alpha = sheenAlpha),
                                            Color.Transparent,
                                        ),
                                    start = Offset(center.x - band, center.y - band),
                                    end = Offset(center.x + band, center.y + band),
                                )
                            drawRect(brush = sheenBrush)
                        }
                    }
                },
    ) {
        if (showFace) {
            CardFace(
                rank = Rank.Ace,
                suit = spec.suit,
                suitColor = suitColor,
                theme = cardTheme.skin,
                cardWidth = cardWidth,
            )
        } else {
            CardBack(
                theme = cardTheme.back,
                backColor = backColor,
                rotation = flipRotation,
            )
        }
    }
}
