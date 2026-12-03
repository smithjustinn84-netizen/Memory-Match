package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.TextUnit
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.min

private const val COURT_WIDTH_FRACTION = 0.58f
private const val COURT_HEIGHT_FRACTION = 0.68f
private const val COURT_SUIT_WIDTH_FRACTION = 0.24f
private const val COURT_SUIT_HALO = 24f
private const val COURT_BASELINE_STROKE_FRACTION = 0.02f
private const val COURT_HAIR_SHADE = 0.3f

/** The figure for a court rank, or null for the ranks that keep the classic face. */
internal fun courtArt(rank: Rank): CardArt? =
    when (rank) {
        Rank.King -> KingArt
        Rank.Queen -> QueenArt
        Rank.Jack -> JackArt
        else -> null
    }

/** Court: a figure wearing the suit on J, Q and K; every other rank is the classic face. */
@Composable
internal fun CourtCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    val art = courtArt(rank)
    if (art == null) {
        ClassicCardFace(rank, suit, suitColor, getFontSize)
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ClassicCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.TopStart),
        )
        CourtFigure(
            art = art,
            suit = suit,
            suitColor = suitColor,
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(COURT_WIDTH_FRACTION)
                    .fillMaxHeight(COURT_HEIGHT_FRACTION),
        )
        ClassicCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
private fun CourtFigure(
    art: CardArt,
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier =
            modifier.drawWithCache {
                val scale = min(size.width / art.width, size.height / art.height)
                val width = art.width * scale
                val left = (size.width - width) / 2
                val bottom = (size.height + art.height * scale) / 2
                val top = bottom - art.height * scale
                val hair = lerp(colors.bronze, colors.ink, COURT_HAIR_SHADE)
                val layers =
                    art.paths.map { (ink, path) ->
                        path to
                            when (ink) {
                                ArtInk.SUIT -> suitColor
                                ArtInk.HAIR -> hair
                                ArtInk.INK -> colors.ink
                                ArtInk.GOLD -> colors.goldenYellow
                                else -> colors.cardStock
                            }
                    }
                val suitPath = pipPaths.getValue(suit)
                val suitWidth = width * COURT_SUIT_WIDTH_FRACTION
                val suitLeft = (size.width - suitWidth) / 2
                val suitTop = bottom - suitWidth / 2
                val suitHalo = Stroke(width = COURT_SUIT_HALO)
                val baselineWidth = width * COURT_BASELINE_STROKE_FRACTION

                onDrawBehind {
                    withTransform({
                        translate(left, top)
                        scale(scale, scale, pivot = Offset.Zero)
                    }) {
                        layers.forEach { (path, color) -> drawPath(path, color) }
                    }
                    drawLine(
                        color = colors.goldenYellow,
                        start = Offset(left, bottom),
                        end = Offset(left + width, bottom),
                        strokeWidth = baselineWidth,
                        cap = StrokeCap.Round,
                    )
                    withTransform({
                        translate(suitLeft, suitTop)
                        scale(suitWidth / PIP_VIEWPORT, suitWidth / PIP_VIEWPORT, pivot = Offset.Zero)
                    }) {
                        drawPath(suitPath, colors.cardStock, style = suitHalo)
                        drawPath(suitPath, suitColor)
                    }
                }
            },
    )
}
