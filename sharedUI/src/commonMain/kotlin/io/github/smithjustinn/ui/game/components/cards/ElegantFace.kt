package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.min

// Refined italic corner index sizing, relative to BASE_CARD_WIDTH
private const val ELEGANT_INDEX_FONT_SIZE = 17.5f
private const val ELEGANT_SUIT_FONT_SIZE = 10f
private const val ELEGANT_TEN_HEIGHT_SCALE = 0.85f
private const val ELEGANT_TEN_WIDTH_SCALE = 0.80f
private const val ELEGANT_INDEX_PADDING_DP = 3

// Atelier gilded filigree border & open corner brackets for the italic indices
private const val FRAME_INSET_FRACTION = 0.025f
private const val FRAME_STROKE_FRACTION = 0.009f
private const val FRAME_ALPHA = 0.65f
private const val CORNER_CUTOUT_WIDTH_FRACTION = 0.255f
private const val CORNER_CUTOUT_HEIGHT_FRACTION = 0.275f
private const val CORNER_FLOURISH_FRACTION = 0.34f
private const val CORNER_FLOURISH_INSET_FRACTION = 0.02f
private const val FINIAL_RADIUS_FRACTION = 0.018f

// Ace of Spades and Salon Ace medallion
private const val ELEGANT_ACE_SPADES_WIDTH_FRACTION = 0.72f
private const val ELEGANT_ACE_SPADES_HEIGHT_FRACTION = 0.70f
private const val SALON_OVAL_WIDTH_FRACTION = 0.58f
private const val SALON_OVAL_HEIGHT_FRACTION = 0.58f
private const val SALON_INNER_OVAL_INSET_FRACTION = 0.032f
private const val SALON_OVAL_STROKE_FRACTION = 0.011f
private const val SALON_INNER_STROKE_FRACTION = 0.006f
private const val SALON_INNER_OVAL_ALPHA = 0.45f
private const val SALON_WASH_ALPHA = 0.05f
private const val SALON_STAR_RADIUS_FRACTION = 0.032f
private const val SALON_ACE_PIP_WIDTH_FRACTION = 0.33f

// Gilded Oval Cameo Portraits (K, Q, J)
private const val CAMEO_WIDTH_FRACTION = 0.73f
private const val CAMEO_HEIGHT_FRACTION = 0.72f

// Salon Numeral centerpiece (2-10)
private const val SALON_NUMERAL_FONT_SIZE = 44f
private const val SALON_NUMERAL_TEN_SCALE = 0.76f
private const val SALON_NUMERAL_OVAL_WIDTH_FRACTION = 0.60f
private const val SALON_NUMERAL_OVAL_HEIGHT_FRACTION = 0.66f
private const val SALON_NUMERAL_PIP_WIDTH_FRACTION = 0.135f
private const val SALON_NUMERAL_PIP_Y_FRACTION = 0.275f
private const val SALON_WING_GAP_FRACTION = 0.026f
private const val SALON_WING_LENGTH_FRACTION = 0.065f
private const val STAR_INNER_RATIO = 0.34f

/** The Belle Epoque oval cameo portrait for an Elegant court rank, or null for non-court ranks. */
internal fun elegantCourtArt(rank: Rank): CardArt? =
    when (rank) {
        Rank.King -> ElegantKingArt
        Rank.Queen -> ElegantQueenArt
        Rank.Jack -> ElegantJackArt
        else -> null
    }

/**
 * Luxury Belle Epoque Atelier face: gilded Art Nouveau acanthus filigree flourishes in the free
 * corners joined by a fine brass hairline frame, delicate italic Fraunces indices, salon numeral
 * medallions for 2-10, botanical filigree Ace of Spades, and suit-colored oval royal cameos on J, Q, K.
 */
@Composable
internal fun ElegantCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        ElegantFiligreeFrame(modifier = Modifier.fillMaxSize())

        val court = elegantCourtArt(rank)
        when {
            court != null -> ElegantCameoField(court, suitColor, Modifier.fillMaxSize())
            rank == Rank.Ace && suit == Suit.Spades -> ElegantAceOfSpadesField(suitColor, Modifier.fillMaxSize())
            rank == Rank.Ace -> ElegantSalonAceField(suit, suitColor, Modifier.fillMaxSize())
            else -> ElegantSalonNumeralField(rank, suit, suitColor, getFontSize, Modifier.fillMaxSize())
        }

        ElegantCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(ELEGANT_INDEX_PADDING_DP.dp),
        )

        ElegantCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(ELEGANT_INDEX_PADDING_DP.dp)
                    .graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
private fun ElegantCornerIndex(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    val isTen = rank == Rank.Ten
    val rankSize = getFontSize(ELEGANT_INDEX_FONT_SIZE * if (isTen) ELEGANT_TEN_HEIGHT_SCALE else 1f)
    val suitSize = getFontSize(ELEGANT_SUIT_FONT_SIZE)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = rank.symbol,
            color = suitColor,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PokerTheme.fonts.display,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = rankSize,
                    lineHeight = rankSize,
                    letterSpacing = 0.sp,
                ),
            modifier =
                if (isTen) {
                    Modifier.graphicsLayer { scaleX = ELEGANT_TEN_WIDTH_SCALE }
                } else {
                    Modifier
                },
        )
        SuitPip(
            suit = suit,
            color = suitColor,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = suitSize, lineHeight = suitSize),
        )
    }
}

@Composable
private fun ElegantFiligreeFrame(modifier: Modifier = Modifier) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val inset = size.width * FRAME_INSET_FRACTION
                val left = inset
                val top = inset
                val right = size.width - inset
                val bottom = size.height - inset
                val cutX = size.width * CORNER_CUTOUT_WIDTH_FRACTION
                val cutY = size.height * CORNER_CUTOUT_HEIGHT_FRACTION
                val stroke = Stroke(width = size.width * FRAME_STROKE_FRACTION)
                val goldLine = colors.goldenYellow.copy(alpha = FRAME_ALPHA)

                val cornerArt = ElegantCornerArt
                val cornerTarget = size.width * CORNER_FLOURISH_FRACTION
                val cornerScale = cornerTarget / cornerArt.width
                val cornerInset = size.width * CORNER_FLOURISH_INSET_FRACTION
                val cornerLayers =
                    cornerArt.paths.map { (ink, path) ->
                        path to if (ink == ArtInk.GOLD) colors.goldenYellow else colors.cardStock
                    }

                // Hairline segments connecting the two gilded flourish corners while staying clear of the indices
                val topRightRail =
                    Path().apply {
                        moveTo(cutX, top)
                        lineTo(right, top)
                        lineTo(right, bottom - cutY)
                    }
                val bottomLeftRail =
                    Path().apply {
                        moveTo(left, cutY)
                        lineTo(left, bottom)
                        lineTo(right - cutX, bottom)
                    }

                val finialRadius = size.width * FINIAL_RADIUS_FRACTION
                val finials =
                    listOf(
                        fourPointStarPath(Offset(cutX, top), finialRadius),
                        fourPointStarPath(Offset(right, bottom - cutY), finialRadius),
                        fourPointStarPath(Offset(left, cutY), finialRadius),
                        fourPointStarPath(Offset(right - cutX, bottom), finialRadius),
                    )

                onDrawBehind {
                    drawPath(topRightRail, goldLine, style = stroke)
                    drawPath(bottomLeftRail, goldLine, style = stroke)
                    finials.forEach { drawPath(it, colors.goldenYellow) }

                    // Top-right gilded acanthus corner flourish (horizontally mirrored)
                    withTransform({
                        translate(size.width - cornerInset, cornerInset)
                        scale(-cornerScale, cornerScale, pivot = Offset.Zero)
                    }) {
                        cornerLayers.forEach { (path, color) -> drawPath(path, color) }
                    }

                    // Bottom-left gilded acanthus corner flourish (vertically mirrored)
                    withTransform({
                        translate(cornerInset, size.height - cornerInset)
                        scale(cornerScale, -cornerScale, pivot = Offset.Zero)
                    }) {
                        cornerLayers.forEach { (path, color) -> drawPath(path, color) }
                    }
                }
            },
    )
}

@Composable
private fun ElegantAceOfSpadesField(
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val art = ElegantAceOfSpadesArt
                val maxWidth = size.width * ELEGANT_ACE_SPADES_WIDTH_FRACTION
                val maxHeight = size.height * ELEGANT_ACE_SPADES_HEIGHT_FRACTION
                val scale = min(maxWidth / art.width, maxHeight / art.height)
                val left = (size.width - art.width * scale) / 2f
                val top = (size.height - art.height * scale) / 2f
                val layers =
                    art.paths.map { (ink, path) ->
                        path to
                            when (ink) {
                                ArtInk.SUIT -> suitColor
                                ArtInk.GOLD -> colors.goldenYellow
                                else -> colors.cardStock
                            }
                    }

                onDrawBehind {
                    withTransform({
                        translate(left, top)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        layers.forEach { (path, color) -> drawPath(path, color) }
                    }
                }
            },
    )
}

@Composable
private fun ElegantSalonAceField(
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val gold = PokerTheme.colors.goldenYellow
    Spacer(
        modifier =
            modifier.drawWithCache {
                val center = Offset(size.width / 2f, size.height / 2f)
                val ovalW = size.width * SALON_OVAL_WIDTH_FRACTION
                val ovalH = size.height * SALON_OVAL_HEIGHT_FRACTION
                val ovalRect =
                    Rect(
                        center.x - ovalW / 2f,
                        center.y - ovalH / 2f,
                        center.x + ovalW / 2f,
                        center.y + ovalH / 2f,
                    )
                val innerInset = size.width * SALON_INNER_OVAL_INSET_FRACTION
                val innerRect = ovalRect.deflate(innerInset)
                val outerStroke = Stroke(width = size.width * SALON_OVAL_STROKE_FRACTION)
                val innerStroke = Stroke(width = size.width * SALON_INNER_STROKE_FRACTION)
                val starRadius = size.width * SALON_STAR_RADIUS_FRACTION
                val stars =
                    listOf(
                        fourPointStarPath(Offset(center.x, ovalRect.top), starRadius),
                        fourPointStarPath(Offset(center.x, ovalRect.bottom), starRadius),
                        fourPointStarPath(Offset(ovalRect.left, center.y), starRadius * 0.8f),
                        fourPointStarPath(Offset(ovalRect.right, center.y), starRadius * 0.8f),
                    )
                val pipPath = pipPaths.getValue(suit)
                val pipSize = size.width * SALON_ACE_PIP_WIDTH_FRACTION
                val pipScale = pipSize / PIP_VIEWPORT

                onDrawBehind {
                    drawOval(gold.copy(alpha = SALON_WASH_ALPHA), topLeft = innerRect.topLeft, size = innerRect.size)
                    drawOval(gold, topLeft = ovalRect.topLeft, size = ovalRect.size, style = outerStroke)
                    drawOval(
                        gold.copy(alpha = SALON_INNER_OVAL_ALPHA),
                        topLeft = innerRect.topLeft,
                        size = innerRect.size,
                        style = innerStroke,
                    )
                    stars.forEach { drawPath(it, gold) }
                    withTransform({
                        translate(center.x - pipSize / 2f, center.y - pipSize / 2f)
                        scale(pipScale, pipScale, pivot = Offset.Zero)
                    }) {
                        drawPath(pipPath, suitColor)
                    }
                }
            },
    )
}

@Composable
private fun ElegantCameoField(
    art: CardArt,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val maxWidth = size.width * CAMEO_WIDTH_FRACTION
                val maxHeight = size.height * CAMEO_HEIGHT_FRACTION
                val scale = min(maxWidth / art.width, maxHeight / art.height)
                val left = (size.width - art.width * scale) / 2f
                val top = (size.height - art.height * scale) / 2f
                val layers =
                    art.paths.map { (ink, path) ->
                        path to
                            when (ink) {
                                ArtInk.SUIT -> suitColor
                                ArtInk.GOLD -> colors.goldenYellow
                                ArtInk.INK -> colors.ink
                                else -> colors.cardStock
                            }
                    }

                onDrawBehind {
                    withTransform({
                        translate(left, top)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        layers.forEach { (path, color) -> drawPath(path, color) }
                    }
                }
            },
    )
}

@Composable
private fun ElegantSalonNumeralField(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    val gold = PokerTheme.colors.goldenYellow
    val numeralScale = if (rank == Rank.Ten) SALON_NUMERAL_TEN_SCALE else 1f
    val numeralSize = getFontSize(SALON_NUMERAL_FONT_SIZE * numeralScale)

    Box(modifier = modifier) {
        Spacer(
            modifier =
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val ovalW = size.width * SALON_NUMERAL_OVAL_WIDTH_FRACTION
                        val ovalH = size.height * SALON_NUMERAL_OVAL_HEIGHT_FRACTION
                        val ovalRect =
                            Rect(
                                center.x - ovalW / 2f,
                                center.y - ovalH / 2f,
                                center.x + ovalW / 2f,
                                center.y + ovalH / 2f,
                            )
                        val innerRect = ovalRect.deflate(size.width * SALON_INNER_OVAL_INSET_FRACTION)
                        val outerStroke = Stroke(width = size.width * SALON_OVAL_STROKE_FRACTION)
                        val innerStroke = Stroke(width = size.width * SALON_INNER_STROKE_FRACTION)
                        val starRadius = size.width * (SALON_STAR_RADIUS_FRACTION * 0.85f)
                        val stars =
                            listOf(
                                fourPointStarPath(Offset(center.x, ovalRect.top), starRadius),
                                fourPointStarPath(Offset(center.x, ovalRect.bottom), starRadius),
                                fourPointStarPath(Offset(ovalRect.left, center.y), starRadius * 0.75f),
                                fourPointStarPath(Offset(ovalRect.right, center.y), starRadius * 0.75f),
                            )

                        val pipPath = pipPaths.getValue(suit)
                        val pipSize = size.width * SALON_NUMERAL_PIP_WIDTH_FRACTION
                        val halfPip = pipSize / 2f
                        val pipScale = pipSize / PIP_VIEWPORT
                        val topPipY = size.height * SALON_NUMERAL_PIP_Y_FRACTION
                        val bottomPipY = size.height * (1f - SALON_NUMERAL_PIP_Y_FRACTION)
                        val wingGap = halfPip + size.width * SALON_WING_GAP_FRACTION
                        val wingLength = size.width * SALON_WING_LENGTH_FRACTION
                        val wingStroke = size.width * SALON_INNER_STROKE_FRACTION

                        onDrawBehind {
                            drawOval(
                                gold.copy(alpha = SALON_WASH_ALPHA),
                                topLeft = innerRect.topLeft,
                                size = innerRect.size,
                            )
                            drawOval(
                                gold.copy(alpha = FRAME_ALPHA),
                                topLeft = ovalRect.topLeft,
                                size = ovalRect.size,
                                style = outerStroke,
                            )
                            drawOval(
                                gold.copy(alpha = SALON_INNER_OVAL_ALPHA),
                                topLeft = innerRect.topLeft,
                                size = innerRect.size,
                                style = innerStroke,
                            )
                            stars.forEach { drawPath(it, gold) }

                            drawPipWithWings(
                                pipPath,
                                suitColor,
                                gold,
                                center.x,
                                topPipY,
                                pipSize,
                                pipScale,
                                wingGap,
                                wingLength,
                                wingStroke,
                                flipped = false,
                            )
                            drawPipWithWings(
                                pipPath,
                                suitColor,
                                gold,
                                center.x,
                                bottomPipY,
                                pipSize,
                                pipScale,
                                wingGap,
                                wingLength,
                                wingStroke,
                                flipped = true,
                            )
                        }
                    },
        )

        Text(
            text = rank.symbol,
            color = suitColor,
            style =
                MaterialTheme.typography.displayMedium.copy(
                    fontFamily = PokerTheme.fonts.display,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontSize = numeralSize,
                    lineHeight = numeralSize,
                ),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawPipWithWings(
    pipPath: Path,
    suitColor: Color,
    gold: Color,
    centerX: Float,
    centerY: Float,
    pipSize: Float,
    pipScale: Float,
    wingGap: Float,
    wingLength: Float,
    wingStroke: Float,
    flipped: Boolean,
) {
    val half = pipSize / 2f
    val wingColor = gold.copy(alpha = FRAME_ALPHA)
    drawLine(
        wingColor,
        Offset(centerX - wingGap - wingLength, centerY),
        Offset(centerX - wingGap, centerY),
        strokeWidth = wingStroke,
    )
    drawLine(
        wingColor,
        Offset(centerX + wingGap, centerY),
        Offset(centerX + wingGap + wingLength, centerY),
        strokeWidth = wingStroke,
    )
    withTransform({
        translate(centerX - half, centerY - half)
        if (flipped) rotate(FULL_ROTATION, pivot = Offset(half, half))
        scale(pipScale, pipScale, pivot = Offset.Zero)
    }) {
        drawPath(pipPath, suitColor)
    }
}

private fun fourPointStarPath(
    center: Offset,
    radius: Float,
): Path {
    val inner = radius * STAR_INNER_RATIO
    return Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
}
