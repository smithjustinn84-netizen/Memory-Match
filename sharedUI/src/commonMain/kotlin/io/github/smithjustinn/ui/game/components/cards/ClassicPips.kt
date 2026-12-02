package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit

// Pip positions as fractions of the face: three columns and the rows a standard deck uses.
private const val COLUMN_LEFT = 0.335f
private const val COLUMN_CENTER = 0.5f
private const val COLUMN_RIGHT = 0.665f
private const val ROW_TOP = 0.15f
private const val ROW_UPPER_THIRD = 0.3833f
private const val ROW_MIDDLE = 0.5f
private const val ROW_LOWER_THIRD = 0.6167f
private const val ROW_BOTTOM = 0.85f

// Where the odd centre pip of a 7 or 8 sits, and the two centre pips of a 10
private const val ROW_UPPER_QUARTER = 0.325f
private const val ROW_LOWER_QUARTER = 0.675f
private const val ROW_UPPER_SIXTH = 0.2667f
private const val ROW_LOWER_SIXTH = 0.7333f

// Pip widths as fractions of the face width
private const val PIP_WIDTH_FRACTION = 0.175f
private const val SINGLE_PIP_WIDTH_FRACTION = 0.52f

// The Ace of Spades: a smaller pip inside a double ring, all as fractions of the face width
private const val RINGED_PIP_WIDTH_FRACTION = 0.4f
private const val RING_RADIUS_FRACTION = 0.34f
private const val RING_STROKE_FRACTION = 0.022f
private const val INNER_RING_RADIUS_FRACTION = 0.305f
private const val INNER_RING_STROKE_FRACTION = 0.008f

/** Where one pip sits on the face. Pips below the middle are drawn upside down, as on a real card. */
internal data class ClassicPip(
    val x: Float,
    val y: Float,
) {
    val isFlipped: Boolean get() = y > ROW_MIDDLE
}

private fun center(y: Float) = listOf(ClassicPip(COLUMN_CENTER, y))

private fun sides(vararg rows: Float) =
    rows.flatMap { listOf(ClassicPip(COLUMN_LEFT, it), ClassicPip(COLUMN_RIGHT, it)) }

private val fourCorners = sides(ROW_TOP, ROW_BOTTOM)
private val sixSides = sides(ROW_TOP, ROW_MIDDLE, ROW_BOTTOM)
private val eightSides = sides(ROW_TOP, ROW_UPPER_THIRD, ROW_LOWER_THIRD, ROW_BOTTOM)

/** The pips of a classic face: the standard layout for 2 to 10, one large pip for an ace, none for a court card. */
internal fun classicPips(rank: Rank): List<ClassicPip> =
    when (rank) {
        Rank.Two -> center(ROW_TOP) + center(ROW_BOTTOM)
        Rank.Three -> center(ROW_TOP) + center(ROW_MIDDLE) + center(ROW_BOTTOM)
        Rank.Four -> fourCorners
        Rank.Five -> fourCorners + center(ROW_MIDDLE)
        Rank.Six -> sixSides
        Rank.Seven -> sixSides + center(ROW_UPPER_QUARTER)
        Rank.Eight -> sixSides + center(ROW_UPPER_QUARTER) + center(ROW_LOWER_QUARTER)
        Rank.Nine -> eightSides + center(ROW_MIDDLE)
        Rank.Ten -> eightSides + center(ROW_UPPER_SIXTH) + center(ROW_LOWER_SIXTH)
        Rank.Ace -> center(ROW_MIDDLE)
        Rank.Jack, Rank.Queen, Rank.King -> emptyList()
    }

/**
 * Draws [rank]'s pips in one pass, with a ring around the Ace of Spades. The shared suit path is
 * only transformed, never rebuilt.
 */
@Composable
internal fun ClassicPipField(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier =
            modifier.drawWithCache {
                val path = pipPaths.getValue(suit)
                val pips = classicPips(rank)
                val isRinged = rank == Rank.Ace && suit == Suit.Spades
                val widthFraction =
                    when {
                        isRinged -> RINGED_PIP_WIDTH_FRACTION
                        pips.size == 1 -> SINGLE_PIP_WIDTH_FRACTION
                        else -> PIP_WIDTH_FRACTION
                    }
                val ring = Stroke(width = size.width * RING_STROKE_FRACTION)
                val innerRing = Stroke(width = size.width * INNER_RING_STROKE_FRACTION)
                val pipSize = size.width * widthFraction
                val half = pipSize / 2
                val scale = pipSize / PIP_VIEWPORT

                onDrawBehind {
                    if (isRinged) {
                        drawCircle(suitColor, radius = size.width * RING_RADIUS_FRACTION, style = ring)
                        drawCircle(suitColor, radius = size.width * INNER_RING_RADIUS_FRACTION, style = innerRing)
                    }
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
            },
    )
}
