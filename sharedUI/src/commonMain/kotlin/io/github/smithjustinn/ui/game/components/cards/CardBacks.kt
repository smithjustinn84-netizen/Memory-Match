package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.CoalBack
import io.github.smithjustinn.theme.HeatAmber
import io.github.smithjustinn.theme.HeatCoral
import io.github.smithjustinn.theme.HeatGold
import io.github.smithjustinn.theme.ModernGold
import io.github.smithjustinn.theme.OxbloodBack
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.assets.getPreferredColor
import io.github.smithjustinn.ui.assets.toColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Animation durations (milliseconds)
private const val SHIMMER_ANIMATION_DURATION_MS = 1500
private const val SHIMMER_TRANSLATE_TARGET = 2000f
private const val SHIMMER_OFFSET = 500f

// Pattern backs: card-stock border, a framed pattern and a gold emblem of their own
private const val LATTICE_STEP_DP = 10
private const val LATTICE_ALPHA = 0.4f
private const val LATTICE_DOT_RADIUS_DP = 0.9f
private const val PANEL_INSET_DP = 6
private const val MEDALLION_WIDTH_FRACTION = 0.56f
private const val MEDALLION_HEIGHT_FRACTION = 0.74f
private const val HEAT_HATCH_ALPHA = 0.22f
private const val HARLEQUIN_ALPHA = 0.1f
private const val HARLEQUIN_WIDTH_FRACTION = 0.15f
private const val HARLEQUIN_ASPECT = 1.6f
private const val MEDALLION_RADIUS_FRACTION = 0.21f
private const val STAR_RADIUS_FRACTION = 0.15f
private const val STAR_INNER_RATIO = 0.45f
private const val STAR_POINTS = 8
private const val STAR_EYE_RATIO = 0.22f
private const val STAR_PUPIL_RATIO = 0.1f
private const val DOT_STEP_DP = 12
private const val DOT_RADIUS_DP = 1.6f
private const val DOT_SMALL_RADIUS_DP = 0.8f
private const val DOT_ALPHA = 0.7f
private const val ROSETTE_RING_RATIO = 0.82f
private const val ROSETTE_RADIUS_FRACTION = 0.1f
private const val ROSETTE_DOT_FRACTION = 0.026f
private const val ROSETTE_DOTS = 8
private const val ROSETTE_CORE_RATIO = 1.8f
private const val CHIP_RADIUS_FRACTION = 0.22f
private const val CHIP_SPOTS = 8
private const val CHIP_SPOT_WIDTH_RATIO = 0.26f
private const val CHIP_SPOT_DEPTH_RATIO = 0.2f
private const val CHIP_FACE_RATIO = 0.74f
private const val CHIP_RING_RATIO = 0.64f
private const val CHIP_SPADE_RATIO = 0.62f
private const val STRIPE_WIDTH_DP = 8
private const val STRIPE_SHADE = 0.25f
private const val EMBLEM_WIDTH_FRACTION = 0.29f
private const val EMBLEM_CORE_FRACTION = 0.25f
private const val EMBLEM_STROKE_FRACTION = 0.085f
private const val SQRT_2 = 1.4142135f
private const val ART_INSET_FRACTION = 0.09f

// Strokes that thicken hairline art, in the art's own units (Filigree is 2549 wide, Celestial 549).
private const val FILIGREE_OUTLINE_UNITS = 44f
private const val CELESTIAL_OUTLINE_UNITS = 2f

private val CardBackShape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp)

@Composable
@Suppress("ktlint:compose:state-param-check")
internal fun CardBack(
    theme: CardBackTheme,
    backColor: Color,
    rotation: State<Float>,
    isHeatMode: Boolean = false,
) {
    val rimLightBrush =
        remember {
            Brush.horizontalGradient(
                colors =
                    listOf(
                        Color.Transparent,
                        Color.White,
                        Color.Transparent,
                    ),
            )
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                // Un-mirror the back, which faces away on a card turned 180 degrees. A mirror, not
                // rotationY = 180: that is a perspective transform, and Skia rasterises paths drawn
                // under one on the CPU every frame.
                .graphicsLayer { scaleX = -1f }
                .drawWithContent {
                    drawContent()

                    val currentRotation = rotation.value
                    val rimLightAlpha = (1f - abs(currentRotation - HALF_ROTATION) / HALF_ROTATION).coerceIn(0f, 1f)

                    if (rimLightAlpha > 0f) {
                        drawRect(
                            brush = rimLightBrush,
                            alpha = rimLightAlpha * HIGH_ALPHA,
                        )
                    }
                },
    ) {
        when (theme) {
            CardBackTheme.GEOMETRIC -> GeometricCardBack(backColor, isHeatMode)
            CardBackTheme.CLASSIC -> ClassicCardBack(backColor, isHeatMode)
            CardBackTheme.PATTERN -> PatternCardBack(backColor)
            CardBackTheme.POKER -> PokerCardBack(backColor)
            CardBackTheme.EMBER -> EmberCardBack(backColor)
            CardBackTheme.FILIGREE -> FiligreeCardBack(backColor, isHeatMode)
            CardBackTheme.ART_DECO -> ArtDecoCardBack(backColor, isHeatMode)
            CardBackTheme.CELESTIAL -> CelestialCardBack(backColor, isHeatMode)
            CardBackTheme.BOTANICAL -> BotanicalCardBack(backColor, isHeatMode)
        }
    }
}

/**
 * A diagonal gold sheen sweeping across a card back. The gradient is built once per size and the
 * animation is read only while drawing, on its own layer, so a sweep never recomposes anything
 * and never makes the card underneath redraw.
 */
@Composable
internal fun ShimmerEffect() {
    val infiniteTransition = rememberInfiniteTransition()
    val translateState =
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = SHIMMER_TRANSLATE_TARGET,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(SHIMMER_ANIMATION_DURATION_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
        )

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer()
                .drawWithCache {
                    val brush =
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    Color.White.copy(alpha = 0.0f),
                                    ModernGold.copy(alpha = MEDIUM_ALPHA),
                                    Color.White.copy(alpha = 0.0f),
                                ),
                            start = Offset(-SHIMMER_OFFSET, -SHIMMER_OFFSET),
                            end = Offset.Zero,
                        )
                    onDrawBehind {
                        val shift = translateState.value
                        translate(left = shift, top = shift) {
                            drawRect(brush = brush, topLeft = Offset(-shift, -shift), size = size)
                        }
                    }
                },
    )
}

/** Colours every back shares; read once per composition so heat mode re-tints them for free. */
private class CardBackPalette(
    val border: Color,
    val pattern: Color,
    val emblem: Color,
)

@Composable
private fun rememberCardBackPalette(
    patternAlpha: Float,
    isHeatMode: Boolean = false,
): CardBackPalette {
    val colors = PokerTheme.colors
    val pattern =
        if (isHeatMode) {
            colors.goldenYellow.copy(alpha = HEAT_HATCH_ALPHA)
        } else {
            colors.cardStock.copy(alpha = patternAlpha)
        }
    return remember(colors, pattern) {
        CardBackPalette(border = colors.cardStock, pattern = pattern, emblem = colors.goldenYellow)
    }
}

/** The small diamond-in-a-diamond mark at the centre of the Classic back. */
private class CardBackEmblem(
    val outer: Path,
    val core: Path,
    val stroke: Stroke,
)

private fun createEmblem(size: Size): CardBackEmblem {
    val side = size.width * EMBLEM_WIDTH_FRACTION
    val outerRadius = side / SQRT_2
    val coreRadius = side * EMBLEM_CORE_FRACTION / SQRT_2
    val centerX = size.width / 2
    val centerY = size.height / 2
    return CardBackEmblem(
        outer = createDiamondPath(centerX, centerY, outerRadius),
        core = createDiamondPath(centerX, centerY, coreRadius),
        stroke = Stroke(width = side * EMBLEM_STROKE_FRACTION),
    )
}

private fun createDiamondPath(
    centerX: Float,
    centerY: Float,
    radius: Float,
): Path =
    Path().apply {
        moveTo(centerX, centerY - radius)
        lineTo(centerX + radius, centerY)
        lineTo(centerX, centerY + radius)
        lineTo(centerX - radius, centerY)
        close()
    }

/**
 * Parallel 45-degree lines [step] apart (measured across the lines), in one or both directions.
 */
private fun createDiagonalPath(
    size: Size,
    step: Float,
    crossed: Boolean,
): Path {
    val path = Path()
    val axisStep = step * SQRT_2
    val count = ((size.width + size.height) / axisStep).toInt() + 1
    for (i in 0..count) {
        val offset = i * axisStep
        path.moveTo(offset, 0f)
        path.lineTo(offset - size.height, size.height)
        if (crossed) {
            path.moveTo(offset - size.height, 0f)
            path.lineTo(offset, size.height)
        }
    }
    return path
}

/** Emblem and card-stock border, drawn over the pattern. The clip trims the border's outer half. */
private fun DrawScope.drawBackFrame(
    palette: CardBackPalette,
    emblem: CardBackEmblem,
    coreColor: Color,
) {
    drawPath(emblem.outer, color = coreColor)
    drawPath(emblem.outer, color = palette.emblem, style = emblem.stroke)
    drawPath(emblem.core, color = palette.emblem)
    drawBackBorder(palette)
}

/** The card-stock border. The clip trims its outer half. */
private fun DrawScope.drawBackBorder(palette: CardBackPalette) {
    drawRoundRect(
        color = palette.border,
        cornerRadius = CornerRadius(CARD_CORNER_RADIUS_DP.dp.toPx()),
        style = Stroke(width = CARD_BORDER_WIDTH_DP.dp.toPx() * 2),
    )
}

/** A centred diamond lattice with a dot on every crossing, built once per card size. */
private class Lattice(
    val lines: Path,
    val dots: Path,
)

/** Lines run at 45 degrees, [step] apart along each axis, and one crossing lands on the card's centre. */
private fun createLattice(
    size: Size,
    step: Float,
    dotRadius: Float,
): Lattice {
    val lines = Path()
    val dots = Path()
    val center = Offset(size.width / 2, size.height / 2)
    val reach = center.x + center.y
    val count = (reach / step).toInt() + 1
    for (i in -count..count) {
        val offset = i * step
        lines.moveTo(center.x + (offset - reach) / 2, center.y + (offset + reach) / 2)
        lines.lineTo(center.x + (offset + reach) / 2, center.y + (offset - reach) / 2)
        lines.moveTo(center.x + (offset - reach) / 2, center.y - (offset + reach) / 2)
        lines.lineTo(center.x + (offset + reach) / 2, center.y - (offset - reach) / 2)
        for (j in -count..count) {
            val dot = Offset(center.x + (offset + j * step) / 2, center.y + (offset - j * step) / 2)
            if (dot.x in 0f..size.width && dot.y in 0f..size.height) dots.addOval(Rect(dot, dotRadius))
        }
    }
    return Lattice(lines, dots)
}

/** Classic: a framed diamond lattice around an oval medallion. The default back, and the one the heat deck uses. */
@Composable
internal fun ClassicCardBack(
    baseColor: Color,
    isHeatMode: Boolean = false,
) {
    val palette = rememberCardBackPalette(LATTICE_ALPHA, isHeatMode)
    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(CardBackShape)
                .drawWithCache {
                    val lattice = createLattice(size, LATTICE_STEP_DP.dp.toPx(), LATTICE_DOT_RADIUS_DP.dp.toPx())
                    val hairline = Stroke(width = 1.dp.toPx())
                    val inset = PANEL_INSET_DP.dp.toPx()
                    val panelRadius = CornerRadius((CARD_CORNER_RADIUS_DP - PANEL_INSET_DP).dp.toPx())
                    val panel =
                        Path().apply {
                            addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(inset), panelRadius))
                        }
                    val medallionSize =
                        Size(size.width * MEDALLION_WIDTH_FRACTION, size.width * MEDALLION_HEIGHT_FRACTION)
                    val medallionTopLeft =
                        Offset((size.width - medallionSize.width) / 2, (size.height - medallionSize.height) / 2)
                    val emblem = createEmblem(size)

                    onDrawBehind {
                        drawRect(baseColor)
                        clipPath(panel) {
                            drawPath(lattice.lines, color = palette.pattern, style = hairline)
                            drawPath(lattice.dots, color = palette.emblem)
                        }
                        drawPath(panel, color = palette.border, style = hairline)
                        drawOval(baseColor, medallionTopLeft, medallionSize)
                        drawOval(palette.border, medallionTopLeft, medallionSize, style = hairline)
                        drawBackFrame(palette, emblem, coreColor = baseColor)
                    }
                },
    )
}

/** Geometric: two-tone harlequin diamonds in a framed panel, round a gold eight-point star. */
@Composable
internal fun GeometricCardBack(
    baseColor: Color,
    isHeatMode: Boolean = false,
) {
    val palette = rememberCardBackPalette(HARLEQUIN_ALPHA, isHeatMode)
    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(CardBackShape)
                .drawWithCache {
                    val panel = createPanel(size, PANEL_INSET_DP.dp.toPx())
                    val harlequin = createHarlequinPath(size, size.width * HARLEQUIN_WIDTH_FRACTION)
                    val hairline = Stroke(width = 1.dp.toPx())
                    val center = Offset(size.width / 2, size.height / 2)
                    val discRadius = size.width * MEDALLION_RADIUS_FRACTION
                    val starRadius = size.width * STAR_RADIUS_FRACTION
                    val star = createStarPath(center, starRadius, starRadius * STAR_INNER_RATIO, STAR_POINTS)

                    onDrawBehind {
                        drawRect(baseColor)
                        clipPath(panel) {
                            drawPath(harlequin, color = palette.pattern)
                            drawPath(harlequin, color = palette.pattern, style = hairline)
                        }
                        drawPath(panel, color = palette.border, style = hairline)
                        drawCircle(baseColor, discRadius, center)
                        drawCircle(palette.emblem, discRadius, center, style = hairline)
                        drawPath(star, color = palette.emblem)
                        drawCircle(baseColor, starRadius * STAR_EYE_RATIO, center)
                        drawCircle(palette.emblem, starRadius * STAR_PUPIL_RATIO, center)
                        drawBackBorder(palette)
                    }
                },
    )
}

/**
 * Tall diamonds [width] wide, every other one filled, so the gaps read as the second tone. One
 * filled diamond sits on the card's centre.
 */
private fun createHarlequinPath(
    size: Size,
    width: Float,
): Path {
    val path = Path()
    val height = width * HARLEQUIN_ASPECT
    val center = Offset(size.width / 2, size.height / 2)
    val columns = (size.width / width).toInt() / 2 + 2
    val rows = (size.height / height).toInt() / 2 + 2
    for (i in -columns..columns) {
        for (j in -rows..rows) {
            val cx = center.x + i * width
            val cy = center.y + j * height
            path.moveTo(cx, cy - height / 2)
            path.lineTo(cx + width / 2, cy)
            path.lineTo(cx, cy + height / 2)
            path.lineTo(cx - width / 2, cy)
            path.close()
        }
    }
    return path
}

/** A star of [points] points alternating between [outer] and [inner] radii, one point straight up. */
private fun createStarPath(
    center: Offset,
    outer: Float,
    inner: Float,
    points: Int,
): Path =
    Path().apply {
        val vertices = points * 2
        for (k in 0 until vertices) {
            val radius = if (k % 2 == 0) outer else inner
            val angle = k * PI / points - PI / 2
            val x = center.x + radius * cos(angle).toFloat()
            val y = center.y + radius * sin(angle).toFloat()
            if (k == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

/** Velvet Dots: staggered gold dots, large and small, round a rosette of dots. */
@Composable
internal fun PatternCardBack(baseColor: Color) {
    val palette = rememberCardBackPalette(patternAlpha = 0f)
    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(CardBackShape)
                .drawWithCache {
                    val panel = createPanel(size, PANEL_INSET_DP.dp.toPx())
                    val dots =
                        createQuincunxPath(
                            size,
                            DOT_STEP_DP.dp.toPx(),
                            DOT_RADIUS_DP.dp.toPx(),
                            DOT_SMALL_RADIUS_DP.dp.toPx(),
                        )
                    val dotColor = palette.emblem.copy(alpha = DOT_ALPHA)
                    val hairline = Stroke(width = 1.dp.toPx())
                    val center = Offset(size.width / 2, size.height / 2)
                    val discRadius = size.width * MEDALLION_RADIUS_FRACTION
                    val rosette = createRosettePath(center, size.width)

                    onDrawBehind {
                        drawRect(baseColor)
                        clipPath(panel) { drawPath(dots, color = dotColor) }
                        drawPath(panel, color = palette.border, style = hairline)
                        drawCircle(baseColor, discRadius, center)
                        drawCircle(palette.emblem, discRadius, center, style = hairline)
                        drawCircle(palette.emblem, discRadius * ROSETTE_RING_RATIO, center, style = hairline)
                        drawPath(rosette, color = palette.emblem)
                        drawBackBorder(palette)
                    }
                },
    )
}

/** Large dots on a grid [step] apart, a small dot in the middle of every cell, centred on the card. */
private fun createQuincunxPath(
    size: Size,
    step: Float,
    radius: Float,
    smallRadius: Float,
): Path {
    val path = Path()
    val center = Offset(size.width / 2, size.height / 2)
    val columns = (size.width / step).toInt() / 2 + 1
    val rows = (size.height / step).toInt() / 2 + 1
    for (i in -columns..columns) {
        for (j in -rows..rows) {
            val big = Offset(center.x + i * step, center.y + j * step)
            path.addOval(Rect(center = big, radius = radius))
            path.addOval(Rect(center = big + Offset(step / 2, step / 2), radius = smallRadius))
        }
    }
    return path
}

/** Eight dots in a ring with a larger one in the middle, sized to the card [width]. */
private fun createRosettePath(
    center: Offset,
    width: Float,
): Path =
    Path().apply {
        val ring = width * ROSETTE_RADIUS_FRACTION
        val petal = width * ROSETTE_DOT_FRACTION
        repeat(ROSETTE_DOTS) { k ->
            val angle = k * 2 * PI / ROSETTE_DOTS
            val dot = center + Offset((ring * cos(angle)).toFloat(), (ring * sin(angle)).toFloat())
            addOval(Rect(center = dot, radius = petal))
        }
        addOval(Rect(center = center, radius = petal * ROSETTE_CORE_RATIO))
    }

/** Poker Cardinal: diagonal stripes in two shades in a framed panel, round a gold poker chip. */
@Composable
internal fun PokerCardBack(baseColor: Color) {
    val palette = rememberCardBackPalette(patternAlpha = 0f)
    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(CardBackShape)
                .drawWithCache {
                    val panel = createPanel(size, PANEL_INSET_DP.dp.toPx())
                    val stripeWidth = STRIPE_WIDTH_DP.dp.toPx()
                    val stripes = createDiagonalPath(size, stripeWidth * 2, crossed = false)
                    val stripeStroke = Stroke(width = stripeWidth)
                    val shade = lerp(baseColor, Color.Black, STRIPE_SHADE)
                    val hairline = Stroke(width = 1.dp.toPx())
                    val chip = createChip(Offset(size.width / 2, size.height / 2), size.width * CHIP_RADIUS_FRACTION)

                    onDrawBehind {
                        drawRect(baseColor)
                        clipPath(panel) { drawPath(stripes, color = shade, style = stripeStroke) }
                        drawPath(panel, color = palette.border, style = hairline)
                        drawChip(chip, palette, face = baseColor, hairline = hairline)
                        drawBackBorder(palette)
                    }
                },
    )
}

/** A poker chip: gold rim with edge spots, an inner face, a hairline ring and a spade. */
private class Chip(
    val center: Offset,
    val radius: Float,
    val spots: Path,
    val spadeTopLeft: Offset,
    val spadeScale: Float,
)

private fun createChip(
    center: Offset,
    radius: Float,
): Chip {
    val spots = Path()
    val spotHalfWidth = radius * CHIP_SPOT_WIDTH_RATIO / 2
    val spotDepth = radius * CHIP_SPOT_DEPTH_RATIO
    repeat(CHIP_SPOTS) { k ->
        val angle = (k * 2 * PI / CHIP_SPOTS).toFloat()
        // A notch through the rim: a quad from the edge inward, turned to its angle.
        val corners =
            listOf(
                Offset(-spotHalfWidth, -radius),
                Offset(spotHalfWidth, -radius),
                Offset(spotHalfWidth, -radius + spotDepth),
                Offset(-spotHalfWidth, -radius + spotDepth),
            ).map { (x, y) ->
                center + Offset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
            }
        spots.moveTo(corners[0].x, corners[0].y)
        corners.drop(1).forEach { spots.lineTo(it.x, it.y) }
        spots.close()
    }
    val spadeSize = radius * CHIP_SPADE_RATIO
    val spadeTopLeft = center - Offset(spadeSize / 2, spadeSize / 2)
    return Chip(center, radius, spots, spadeTopLeft, spadeSize / PIP_VIEWPORT)
}

private fun DrawScope.drawChip(
    chip: Chip,
    palette: CardBackPalette,
    face: Color,
    hairline: Stroke,
) {
    drawCircle(palette.emblem, chip.radius, chip.center)
    drawPath(chip.spots, color = palette.border)
    drawCircle(face, chip.radius * CHIP_FACE_RATIO, chip.center)
    drawCircle(palette.emblem, chip.radius * CHIP_RING_RATIO, chip.center, style = hairline)
    withTransform({
        translate(chip.spadeTopLeft.x, chip.spadeTopLeft.y)
        scale(chip.spadeScale, chip.spadeScale, pivot = Offset.Zero)
    }) {
        drawPath(pipPaths.getValue(Suit.Spades), color = palette.emblem)
    }
}

/** The inset card-stock panel the patterned backs frame their pattern in. */
private fun Density.createPanel(
    size: Size,
    inset: Float,
): Path =
    Path().apply {
        val radius = CornerRadius(maxOf(CARD_CORNER_RADIUS_DP.dp.toPx() - inset, 0f))
        addRoundRect(RoundRect(Rect(Offset.Zero, size).deflate(inset), radius))
    }

/**
 * Filigree: brass scrollwork on mahogany, mirrored top to bottom, outlined so it holds up on a phone grid.
 * The gold follows the theme, so heat mode re-tints it.
 */
@Composable
internal fun FiligreeCardBack(
    baseColor: Color,
    isHeatMode: Boolean = false,
) {
    val palette = rememberCardBackPalette(patternAlpha = 0f, isHeatMode)
    ArtCardBack(FiligreeArt, baseColor, palette, outlineWidth = FILIGREE_OUTLINE_UNITS) { ink ->
        if (ink == ArtInk.BASE) baseColor else palette.emblem
    }
}

/** Ember: amber and gold flames on coal. Already the heat palette, so heat mode leaves it as it is. */
@Composable
internal fun EmberCardBack(baseColor: Color) {
    val palette = rememberCardBackPalette(patternAlpha = 0f)
    ArtCardBack(EmberArt, baseColor, palette) { ink ->
        when (ink) {
            ArtInk.BASE -> baseColor
            ArtInk.GOLD -> HeatGold
            ArtInk.AMBER -> HeatAmber
            ArtInk.CORAL -> HeatCoral
            else -> palette.border
        }
    }
}

/** Gilded Deco: brass sunburst arches and stepped lattice, re-tinted automatically in heat mode. */
@Composable
internal fun ArtDecoCardBack(
    baseColor: Color,
    isHeatMode: Boolean = false,
) {
    val palette = rememberCardBackPalette(patternAlpha = 0f, isHeatMode)
    ArtCardBack(ArtDecoArt, baseColor, palette) { ink ->
        when (ink) {
            ArtInk.BASE -> baseColor
            ArtInk.GOLD -> palette.emblem
            else -> palette.border
        }
    }
}

/** Midnight Celestial: antique astrolabe compass and crescent moons in brass and ivory. */
@Composable
internal fun CelestialCardBack(
    baseColor: Color,
    isHeatMode: Boolean = false,
) {
    val palette = rememberCardBackPalette(patternAlpha = 0f, isHeatMode)
    ArtCardBack(CelestialArt, baseColor, palette, outlineWidth = CELESTIAL_OUTLINE_UNITS) { ink ->
        when (ink) {
            ArtInk.BASE -> baseColor
            ArtInk.GOLD -> palette.emblem
            else -> palette.border
        }
    }
}

/** Botanical Parlour: Victorian laurel vines and central ivory rosette on deep hunter green. */
@Composable
internal fun BotanicalCardBack(
    baseColor: Color,
    isHeatMode: Boolean = false,
) {
    val palette = rememberCardBackPalette(patternAlpha = 0f, isHeatMode)
    ArtCardBack(BotanicalArt, baseColor, palette) { ink ->
        when (ink) {
            ArtInk.BASE -> baseColor
            ArtInk.GOLD -> palette.emblem
            else -> palette.border
        }
    }
}

/**
 * A back whose middle is vector [art], scaled to fit inside the border and centred. It takes the
 * place of the emblem, so only the border is drawn over it. A non-zero [outlineWidth], in art
 * units, also strokes every coloured layer, thickening hairline art so it still reads on a phone grid.
 */
@Composable
private fun ArtCardBack(
    art: CardArt,
    baseColor: Color,
    palette: CardBackPalette,
    outlineWidth: Float = 0f,
    inkColor: (ArtInk) -> Color,
) {
    Spacer(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(CardBackShape)
                .drawWithCache {
                    val inset = CARD_BORDER_WIDTH_DP.dp.toPx() + size.width * ART_INSET_FRACTION
                    val scale = min((size.width - inset * 2) / art.width, (size.height - inset * 2) / art.height)
                    val left = (size.width - art.width * scale) / 2
                    val top = (size.height - art.height * scale) / 2
                    val layers = art.paths.map { (ink, path) -> Triple(path, inkColor(ink), ink != ArtInk.BASE) }
                    val outline = if (outlineWidth > 0f) Stroke(width = outlineWidth) else null

                    onDrawBehind {
                        drawRect(baseColor)
                        withTransform({
                            translate(left, top)
                            scale(scale, scale, pivot = Offset.Zero)
                        }) {
                            layers.forEach { (path, color, isInk) ->
                                drawPath(path, color)
                                if (outline != null && isInk) drawPath(path, color, style = outline)
                            }
                        }
                        drawBackBorder(palette)
                    }
                },
    )
}
