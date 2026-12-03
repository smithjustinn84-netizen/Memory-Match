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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Jumbo casino index sizing, relative to BASE_CARD_WIDTH
private const val POKER_INDEX_FONT_SIZE = 20f
private const val POKER_SUIT_FONT_SIZE = 11.5f
private const val POKER_TEN_HEIGHT_SCALE = 0.86f
private const val POKER_TEN_WIDTH_SCALE = 0.78f
private const val POKER_INDEX_HORIZONTAL_PADDING_DP = 4
private const val POKER_INDEX_VERTICAL_PADDING_DP = 4

// Outer chamfered gilded casino border
private const val OUTER_CHAMFER_FRACTION = 0.062f
private const val OUTER_STROKE_FRACTION = 0.014f
private const val INNER_FRAME_INSET_FRACTION = 0.024f
private const val INNER_STROKE_FRACTION = 0.007f
private const val INNER_BORDER_ALPHA = 0.50f
private const val RIVET_RADIUS_FRACTION = 0.022f

// Inner casino cartouche clear of the jumbo top-left and bottom-right corner indices
private const val CARTOUCHE_LEFT = 0.265f
private const val CARTOUCHE_TOP = 0.115f
private const val CARTOUCHE_RIGHT = 0.735f
private const val CARTOUCHE_BOTTOM = 0.885f
private const val CARTOUCHE_CHAMFER_FRACTION = 0.055f
private const val CARTOUCHE_STROKE_FRACTION = 0.009f
private const val CARTOUCHE_BORDER_ALPHA = 0.58f
private const val CARTOUCHE_WASH_ALPHA = 0.055f

// Number card pips inside the inner cartouche
private const val CARTOUCHE_PIP_WIDTH_FRACTION = 0.29f
private const val CARTOUCHE_PIP_PAD_X = 0.08f
private const val CARTOUCHE_PIP_PAD_Y = 0.05f
private const val CLASSIC_COL_MIN = 0.335f
private const val CLASSIC_COL_SPAN = 0.33f
private const val CLASSIC_ROW_MIN = 0.15f
private const val CLASSIC_ROW_SPAN = 0.70f

// Heraldic royal crest sizing inside the court cartouche
private const val CREST_WIDTH_FRACTION = 0.88f
private const val CREST_HEIGHT_FRACTION = 0.72f
private const val CREST_VERTICAL_BIAS = 0.50f
private const val CREST_SUIT_WIDTH_FRACTION = 0.25f
private const val CREST_SUIT_EDGE_OFFSET_FRACTION = 0.085f
private const val CREST_SUIT_HALO = 20f

// Ace of Spades and scalloped casino medallion for non-spade Aces
private const val POKER_ACE_SPADES_WIDTH_FRACTION = 0.65f
private const val POKER_ACE_SPADES_HEIGHT_FRACTION = 0.56f
private const val CHIP_RING_RADIUS_FRACTION = 0.285f
private const val CHIP_INNER_RING_FRACTION = 0.23f
private const val CHIP_INNER_HAIRLINE_FRACTION = 0.205f
private const val CHIP_SCALLOP_COUNT = 16
private const val CHIP_SCALLOP_DEPTH_FRACTION = 0.026f
private const val CHIP_SEAL_STROKE_FRACTION = 0.018f
private const val CHIP_INNER_STROKE_FRACTION = 0.009f
private const val CHIP_ACE_PIP_WIDTH_FRACTION = 0.30f
private const val CHIP_CARDINAL_DIAMOND_FRACTION = 0.030f
private const val CHIP_BAND_ALPHA = 0.18f
private const val FULL_CIRCLE_RAD = 2.0 * PI
private const val HALF_ANGLE_OFFSET = 0.5

/** The Monte Carlo heraldic coat-of-arms for a Poker court rank, or null for non-court ranks. */
internal fun pokerCourtArt(rank: Rank): CardArt? =
    when (rank) {
        Rank.King -> PokerKingArt
        Rank.Queen -> PokerQueenArt
        Rank.Jack -> PokerJackArt
        else -> null
    }

/**
 * High-roller Monte Carlo casino face: chamfered double-rule brass frame, crisp jumbo corner indices,
 * inner casino-framed pip fields for 2-10, scalloped poker-chip medallions for Aces, and gilded
 * heraldic royal crests for J, Q, and K.
 */
@Composable
internal fun PokerCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        PokerCasinoFrame(modifier = Modifier.fillMaxSize())

        val court = pokerCourtArt(rank)
        when {
            court != null -> PokerCourtField(court, suit, suitColor, Modifier.fillMaxSize())
            rank == Rank.Ace && suit == Suit.Spades -> PokerAceOfSpadesField(suitColor, Modifier.fillMaxSize())
            rank == Rank.Ace -> PokerCasinoAceField(suit, suitColor, Modifier.fillMaxSize())
            else -> PokerPipField(rank, suit, suitColor, Modifier.fillMaxSize())
        }

        PokerCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        horizontal = POKER_INDEX_HORIZONTAL_PADDING_DP.dp,
                        vertical = POKER_INDEX_VERTICAL_PADDING_DP.dp,
                    ),
        )

        PokerCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        horizontal = POKER_INDEX_HORIZONTAL_PADDING_DP.dp,
                        vertical = POKER_INDEX_VERTICAL_PADDING_DP.dp,
                    ).graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
private fun PokerCornerIndex(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    val isTen = rank == Rank.Ten
    val rankSize = getFontSize(POKER_INDEX_FONT_SIZE * if (isTen) POKER_TEN_HEIGHT_SCALE else 1f)
    val suitSize = getFontSize(POKER_SUIT_FONT_SIZE)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = rank.symbol,
            color = suitColor,
            style =
                MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PokerTheme.fonts.display,
                    fontWeight = FontWeight.Bold,
                    fontSize = rankSize,
                    lineHeight = rankSize,
                    letterSpacing = 0.sp,
                ),
            modifier =
                if (isTen) {
                    Modifier.graphicsLayer { scaleX = POKER_TEN_WIDTH_SCALE }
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
private fun PokerCasinoFrame(modifier: Modifier = Modifier) {
    val gold = PokerTheme.colors.goldenYellow
    Spacer(
        modifier =
            modifier.drawWithCache {
                val outerStroke = size.width * OUTER_STROKE_FRACTION
                val innerInset = size.width * INNER_FRAME_INSET_FRACTION
                val innerStroke = size.width * INNER_STROKE_FRACTION
                val outerChamfer = size.width * OUTER_CHAMFER_FRACTION
                val innerChamfer = (outerChamfer - innerInset * 0.5f).coerceAtLeast(0f)

                val outerRect =
                    Rect(
                        outerStroke / 2f,
                        outerStroke / 2f,
                        size.width - outerStroke / 2f,
                        size.height - outerStroke / 2f,
                    )
                val innerRect =
                    Rect(
                        innerInset,
                        innerInset,
                        size.width - innerInset,
                        size.height - innerInset,
                    )
                val outerPath = chamferedRectPath(outerRect, outerChamfer)
                val innerPath = chamferedRectPath(innerRect, innerChamfer)
                val rivetRadius = size.width * RIVET_RADIUS_FRACTION
                val topRivet = diamondPath(Offset(size.width / 2f, outerRect.top), rivetRadius)
                val bottomRivet = diamondPath(Offset(size.width / 2f, outerRect.bottom), rivetRadius)

                onDrawBehind {
                    drawPath(outerPath, gold, style = Stroke(width = outerStroke))
                    drawPath(innerPath, gold.copy(alpha = INNER_BORDER_ALPHA), style = Stroke(width = innerStroke))
                    drawPath(topRivet, gold)
                    drawPath(bottomRivet, gold)
                }
            },
    )
}

@Composable
private fun PokerAceOfSpadesField(
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val art = PokerAceOfSpadesArt
                val maxWidth = size.width * POKER_ACE_SPADES_WIDTH_FRACTION
                val maxHeight = size.height * POKER_ACE_SPADES_HEIGHT_FRACTION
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
private fun PokerCasinoAceField(
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val gold = colors.goldenYellow
    Spacer(
        modifier =
            modifier.drawWithCache {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.width * CHIP_RING_RADIUS_FRACTION
                val innerRadius = size.width * CHIP_INNER_RING_FRACTION
                val hairlineRadius = size.width * CHIP_INNER_HAIRLINE_FRACTION
                val scallopDepth = size.width * CHIP_SCALLOP_DEPTH_FRACTION
                val scallopPath = scallopedSealPath(center, outerRadius, scallopDepth, CHIP_SCALLOP_COUNT)
                val outerStroke = Stroke(width = size.width * CHIP_SEAL_STROKE_FRACTION)
                val innerStroke = Stroke(width = size.width * CHIP_INNER_STROKE_FRACTION)
                val diamondSize = size.width * CHIP_CARDINAL_DIAMOND_FRACTION
                val cardinalDiamonds =
                    listOf(
                        diamondPath(Offset(center.x, center.y - outerRadius - scallopDepth * 0.5f), diamondSize),
                        diamondPath(Offset(center.x, center.y + outerRadius + scallopDepth * 0.5f), diamondSize),
                        diamondPath(Offset(center.x - outerRadius - scallopDepth * 0.5f, center.y), diamondSize),
                        diamondPath(Offset(center.x + outerRadius + scallopDepth * 0.5f, center.y), diamondSize),
                    )
                val pipPath = pipPaths.getValue(suit)
                val pipSize = size.width * CHIP_ACE_PIP_WIDTH_FRACTION
                val pipScale = pipSize / PIP_VIEWPORT

                onDrawBehind {
                    drawPath(scallopPath, gold.copy(alpha = CHIP_BAND_ALPHA))
                    drawPath(scallopPath, gold, style = outerStroke)
                    drawCircle(colors.cardStock, radius = innerRadius, center = center)
                    drawCircle(gold, radius = innerRadius, center = center, style = innerStroke)
                    drawCircle(
                        gold.copy(alpha = INNER_BORDER_ALPHA),
                        radius = hairlineRadius,
                        center = center,
                        style = innerStroke,
                    )
                    cardinalDiamonds.forEach { drawPath(it, gold) }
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
private fun PokerCourtField(
    art: CardArt,
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val cartouche = pokerCartoucheRect(size.width, size.height)
                val cartouchePath = chamferedRectPath(cartouche, size.width * CARTOUCHE_CHAMFER_FRACTION)
                val cartoucheStroke = Stroke(width = size.width * CARTOUCHE_STROKE_FRACTION)

                val maxWidth = cartouche.width * CREST_WIDTH_FRACTION
                val maxHeight = cartouche.height * CREST_HEIGHT_FRACTION
                val scale = min(maxWidth / art.width, maxHeight / art.height)
                val artWidth = art.width * scale
                val artHeight = art.height * scale
                val artLeft = cartouche.center.x - artWidth / 2f
                val artTop = cartouche.top + (cartouche.height - artHeight) * CREST_VERTICAL_BIAS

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

                val suitPath = pipPaths.getValue(suit)
                val suitSize = cartouche.width * CREST_SUIT_WIDTH_FRACTION
                val suitHalf = suitSize / 2f
                val suitLeft = cartouche.center.x - suitHalf
                val topSuitTop = cartouche.top + cartouche.height * CREST_SUIT_EDGE_OFFSET_FRACTION - suitHalf
                val bottomSuitTop = cartouche.bottom - cartouche.height * CREST_SUIT_EDGE_OFFSET_FRACTION - suitHalf
                val suitScale = suitSize / PIP_VIEWPORT
                val suitHalo = Stroke(width = CREST_SUIT_HALO)

                onDrawBehind {
                    drawCartouche(cartouchePath, colors.goldenYellow, cartoucheStroke)
                    withTransform({
                        translate(artLeft, artTop)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        layers.forEach { (path, color) -> drawPath(path, color) }
                    }
                    withTransform({
                        translate(suitLeft, topSuitTop)
                        scale(suitScale, suitScale, pivot = Offset.Zero)
                    }) {
                        drawPath(suitPath, colors.cardStock, style = suitHalo)
                        drawPath(suitPath, suitColor)
                    }
                    withTransform({
                        translate(suitLeft, bottomSuitTop)
                        rotate(FULL_ROTATION, pivot = Offset(suitHalf, suitHalf))
                        scale(suitScale, suitScale, pivot = Offset.Zero)
                    }) {
                        drawPath(suitPath, colors.cardStock, style = suitHalo)
                        drawPath(suitPath, suitColor)
                    }
                }
            },
    )
}

@Composable
private fun PokerPipField(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val gold = PokerTheme.colors.goldenYellow
    Spacer(
        modifier =
            modifier.drawWithCache {
                val cartouche = pokerCartoucheRect(size.width, size.height)
                val cartouchePath = chamferedRectPath(cartouche, size.width * CARTOUCHE_CHAMFER_FRACTION)
                val cartoucheStroke = Stroke(width = size.width * CARTOUCHE_STROKE_FRACTION)
                val pips = classicPips(rank)
                val pipPath = pipPaths.getValue(suit)
                val pipSize = cartouche.width * CARTOUCHE_PIP_WIDTH_FRACTION
                val half = pipSize / 2f
                val pipScale = pipSize / PIP_VIEWPORT

                val usableLeft = cartouche.left + cartouche.width * CARTOUCHE_PIP_PAD_X + half
                val usableRight = cartouche.right - cartouche.width * CARTOUCHE_PIP_PAD_X - half
                val usableTop = cartouche.top + cartouche.height * CARTOUCHE_PIP_PAD_Y + half
                val usableBottom = cartouche.bottom - cartouche.height * CARTOUCHE_PIP_PAD_Y - half

                onDrawBehind {
                    drawCartouche(cartouchePath, gold, cartoucheStroke)
                    pips.forEach { pip ->
                        val normX = ((pip.x - CLASSIC_COL_MIN) / CLASSIC_COL_SPAN).coerceIn(0f, 1f)
                        val normY = ((pip.y - CLASSIC_ROW_MIN) / CLASSIC_ROW_SPAN).coerceIn(0f, 1f)
                        val cx = usableLeft + (usableRight - usableLeft) * normX
                        val cy = usableTop + (usableBottom - usableTop) * normY
                        withTransform({
                            translate(cx - half, cy - half)
                            if (pip.isFlipped) rotate(FULL_ROTATION, pivot = Offset(half, half))
                            scale(pipScale, pipScale, pivot = Offset.Zero)
                        }) {
                            drawPath(pipPath, suitColor)
                        }
                    }
                }
            },
    )
}

private fun pokerCartoucheRect(
    width: Float,
    height: Float,
): Rect =
    Rect(
        left = width * CARTOUCHE_LEFT,
        top = height * CARTOUCHE_TOP,
        right = width * CARTOUCHE_RIGHT,
        bottom = height * CARTOUCHE_BOTTOM,
    )

private fun DrawScope.drawCartouche(
    path: Path,
    gold: Color,
    stroke: Stroke,
) {
    drawPath(path, gold.copy(alpha = CARTOUCHE_WASH_ALPHA))
    drawPath(path, gold.copy(alpha = CARTOUCHE_BORDER_ALPHA), style = stroke)
}

private fun chamferedRectPath(
    rect: Rect,
    chamfer: Float,
): Path =
    Path().apply {
        moveTo(rect.left + chamfer, rect.top)
        lineTo(rect.right - chamfer, rect.top)
        lineTo(rect.right, rect.top + chamfer)
        lineTo(rect.right, rect.bottom - chamfer)
        lineTo(rect.right - chamfer, rect.bottom)
        lineTo(rect.left + chamfer, rect.bottom)
        lineTo(rect.left, rect.bottom - chamfer)
        lineTo(rect.left, rect.top + chamfer)
        close()
    }

private fun diamondPath(
    center: Offset,
    radius: Float,
): Path =
    Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }

private fun scallopedSealPath(
    center: Offset,
    baseRadius: Float,
    depth: Float,
    scallops: Int,
): Path =
    Path().apply {
        val step = FULL_CIRCLE_RAD / scallops
        for (index in 0 until scallops) {
            val angle0 = index * step
            val angleMid = (index + HALF_ANGLE_OFFSET) * step
            val angle1 = (index + 1) * step
            val x0 = center.x + (baseRadius - depth * 0.5f) * cos(angle0).toFloat()
            val y0 = center.y + (baseRadius - depth * 0.5f) * sin(angle0).toFloat()
            val cx = center.x + (baseRadius + depth) * cos(angleMid).toFloat()
            val cy = center.y + (baseRadius + depth) * sin(angleMid).toFloat()
            val x1 = center.x + (baseRadius - depth * 0.5f) * cos(angle1).toFloat()
            val y1 = center.y + (baseRadius - depth * 0.5f) * sin(angle1).toFloat()
            if (index == 0) moveTo(x0, y0)
            quadraticTo(cx, cy, x1, y1)
        }
        close()
    }
