package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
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
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.ChipBlue
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.max

// The framed panel a court figure sits in, as fractions of the face
private const val FRAME_LEFT = 0.225f
private const val FRAME_TOP = 0.05f
private const val FRAME_RIGHT = 0.775f
private const val FRAME_BOTTOM = 0.95f
private const val FRAME_STROKE_FRACTION = 0.012f

// The suit mark in the panel's corner, as fractions of the panel width
private const val COURT_PIP_FRACTION = 0.19f
private const val COURT_PIP_INSET_FRACTION = 0.05f

// Card-stock outline that keeps the mark clear of the figure, in pip path units
private const val COURT_PIP_HALO = 22f

/** The classic face's half-figure for a court rank, or null for the ranks that show pips. */
internal fun classicCourtArt(rank: Rank): CardArt? =
    when (rank) {
        Rank.King -> ClassicKingArt
        Rank.Queen -> ClassicQueenArt
        Rank.Jack -> ClassicJackArt
        else -> null
    }

/**
 * A double-ended court card: [art] fills the top half of a framed panel, cut off at the waist, and
 * is repeated upside down in the bottom half. The figure keeps its own colours on every suit, as in
 * a standard deck; the suit shows as a mark in the panel's corners.
 */
@Composable
internal fun ClassicCourtField(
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
                val scale = max(frame.width / art.width, frame.height / 2 / art.height)
                val artLeft = frame.center.x - art.width * scale / 2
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
                            translate(artLeft, frame.top)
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
                    drawRect(colors.ink, frame.topLeft, frame.size, style = frameStroke)
                }
            },
    )
}
