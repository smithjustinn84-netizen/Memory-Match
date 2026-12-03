package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.ChipBlue
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.min

// Corner index sizing, relative to BASE_CARD_WIDTH
private const val TRADITIONAL_INDEX_FONT_SIZE = 18f
private const val TRADITIONAL_TEN_HEIGHT_SCALE = 0.9f
private const val TRADITIONAL_TEN_WIDTH_SCALE = 0.72f

// Pip sizing as fractions of the face width
private const val TRADITIONAL_PIP_WIDTH_FRACTION = 0.185f
private const val TRADITIONAL_ACE_PIP_WIDTH_FRACTION = 0.44f
private const val TRADITIONAL_ACE_OF_SPADES_WIDTH_FRACTION = 0.72f
private const val TRADITIONAL_ACE_OF_SPADES_HEIGHT_FRACTION = 0.62f

// Blue-bordered court panel bounds, as fractions of the face
private const val FRAME_LEFT = 0.215f
private const val FRAME_TOP = 0.075f
private const val FRAME_RIGHT = 0.785f
private const val FRAME_BOTTOM = 0.925f
private const val FRAME_STROKE_FRACTION = 0.013f

// Figure fit inside one half of the court panel (anchored to the centre waist)
private const val ART_WIDTH_OVERFILL = 1.03f
private const val ART_HEIGHT_FILL = 0.97f

// Interior suit pip inside the court frame corners, as fractions of the panel width
private const val COURT_PIP_FRACTION = 0.22f
private const val COURT_PIP_INSET_FRACTION = 0.055f
private const val COURT_PIP_HALO = 20f

/** The traditional face's woodcut half-figure for a court rank, or null for number cards and aces. */
internal fun traditionalCourtArt(rank: Rank): CardArt? =
    when (rank) {
        Rank.King -> TraditionalKingArt
        Rank.Queen -> TraditionalQueenArt
        Rank.Jack -> TraditionalJackArt
        else -> null
    }

/**
 * Heritage playing-card face inspired by traditional English/French decks: condensed corner indices,
 * standard 2-10 pip layouts, clean single-pip aces, and blue-framed double-ended woodcut court cards.
 */
@Composable
internal fun TraditionalCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        TraditionalCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.TopStart),
        )

        val court = traditionalCourtArt(rank)
        if (court == null) {
            TraditionalPipField(rank, suit, suitColor, Modifier.fillMaxSize())
        } else {
            TraditionalCourtField(court, suit, suitColor, Modifier.fillMaxSize())
        }

        TraditionalCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
private fun TraditionalCornerIndex(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    val isTen = rank == Rank.Ten
    val rankSize = getFontSize(TRADITIONAL_INDEX_FONT_SIZE * if (isTen) TRADITIONAL_TEN_HEIGHT_SCALE else 1f)
    val suitSize = getFontSize(FONT_SIZE_SMALL)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = rank.symbol,
            color = suitColor,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PokerTheme.fonts.display,
                    fontWeight = FontWeight.Bold,
                    fontSize = rankSize,
                    lineHeight = rankSize,
                    letterSpacing = 0.sp,
                ),
            modifier =
                if (isTen) {
                    Modifier.graphicsLayer { scaleX = TRADITIONAL_TEN_WIDTH_SCALE }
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
private fun TraditionalPipField(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val isAceOfSpades = rank == Rank.Ace && suit == Suit.Spades
    Spacer(
        modifier =
            modifier.drawWithCache {
                if (isAceOfSpades) {
                    val art = TraditionalAceOfSpadesArt
                    val maxWidth = size.width * TRADITIONAL_ACE_OF_SPADES_WIDTH_FRACTION
                    val maxHeight = size.height * TRADITIONAL_ACE_OF_SPADES_HEIGHT_FRACTION
                    val scale = min(maxWidth / art.width, maxHeight / art.height)
                    val left = (size.width - art.width * scale) / 2
                    val top = (size.height - art.height * scale) / 2
                    val layers =
                        art.paths.map { (ink, path) ->
                            path to
                                when (ink) {
                                    ArtInk.INK -> colors.ink
                                    ArtInk.RED -> colors.tacticalRed
                                    ArtInk.BLUE -> ChipBlue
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
                } else {
                    val path = pipPaths.getValue(suit)
                    val pips = classicPips(rank)
                    val widthFraction =
                        if (pips.size == 1) TRADITIONAL_ACE_PIP_WIDTH_FRACTION else TRADITIONAL_PIP_WIDTH_FRACTION
                    val pipSize = size.width * widthFraction
                    val half = pipSize / 2
                    val scale = pipSize / PIP_VIEWPORT

                    onDrawBehind {
                        pips.forEach { pip ->
                            withTransform({
                                translate(size.width * pip.x - half, size.height * pip.y - half)
                                if (pip.isFlipped) rotate(FULL_ROTATION, pivot = Offset(half, half))
                                scale(scale, scale, pivot = Offset.Zero)
                            }) {
                                drawPath(path, suitColor)
                            }
                        }
                    }
                }
            },
    )
}

@Composable
private fun TraditionalCourtField(
    art: CardArt,
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val frame =
                    Rect(
                        left = size.width * FRAME_LEFT,
                        top = size.height * FRAME_TOP,
                        right = size.width * FRAME_RIGHT,
                        bottom = size.height * FRAME_BOTTOM,
                    )
                val halfFrameHeight = frame.height / 2
                val scale =
                    min(
                        frame.width * ART_WIDTH_OVERFILL / art.width,
                        halfFrameHeight * ART_HEIGHT_FILL / art.height,
                    )
                val artLeft = frame.center.x - art.width * scale / 2
                val artTop = frame.center.y - art.height * scale
                val layers =
                    art.paths.map { (ink, path) ->
                        path to
                            when (ink) {
                                ArtInk.INK -> colors.ink
                                ArtInk.RED -> colors.tacticalRed
                                ArtInk.BLUE -> ChipBlue
                                ArtInk.GOLD -> colors.goldenYellow
                                else -> colors.cardStock
                            }
                    }
                val pip = pipPaths.getValue(suit)
                val pipSize = frame.width * COURT_PIP_FRACTION
                val pipInset = frame.width * COURT_PIP_INSET_FRACTION
                val pipHalo = Stroke(width = COURT_PIP_HALO)
                val frameStroke = Stroke(width = size.width * FRAME_STROKE_FRACTION)

                val drawHalf: DrawScope.() -> Unit = {
                    clipRect(frame.left, frame.top, frame.right, frame.center.y) {
                        withTransform({
                            translate(artLeft, artTop)
                            scale(scale, scale, pivot = Offset.Zero)
                        }) {
                            layers.forEach { (path, color) -> drawPath(path, color) }
                        }
                        withTransform({
                            translate(frame.left + pipInset, frame.top + pipInset)
                            scale(pipSize / PIP_VIEWPORT, pipSize / PIP_VIEWPORT, pivot = Offset.Zero)
                        }) {
                            drawPath(pip, colors.cardStock, style = pipHalo)
                            drawPath(pip, suitColor)
                        }
                    }
                }

                onDrawBehind {
                    drawHalf()
                    rotate(FULL_ROTATION, pivot = frame.center) { drawHalf() }
                    drawRect(ChipBlue, frame.topLeft, frame.size, style = frameStroke)
                }
            },
    )
}
