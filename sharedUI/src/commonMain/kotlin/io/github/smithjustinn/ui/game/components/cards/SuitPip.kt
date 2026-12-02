package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.isSpecified
import io.github.smithjustinn.domain.models.Suit

/** Side of the square, in path units, that each suit is drawn in. */
internal const val PIP_VIEWPORT = 100f

private const val HEART =
    "M50 96 C22 72 2 54 2 31 C2 15 14 5 27 5 C37 5 46 11 50 21 C54 11 63 5 73 5 C86 5 98 15 98 31 " +
        "C98 54 78 72 50 96 Z"
private const val DIAMOND = "M50 2 L88 50 L50 98 L12 50 Z"

// Three lobes, a centre to close the gap between them, and a stem. All wind the same way, so they fill as one.
private const val CLUB =
    "M27 26 A23 23 0 1 1 73 26 A23 23 0 1 1 27 26 Z M3 62 A23 23 0 1 1 49 62 A23 23 0 1 1 3 62 Z " +
        "M51 62 A23 23 0 1 1 97 62 A23 23 0 1 1 51 62 Z M50 38 L64 52 L50 68 L36 52 Z " +
        "M46 52 L54 52 C54 80 58 92 67 97 L33 97 C42 92 46 80 46 52 Z"
private const val SPADE =
    "M50 3 C58 22 95 42 95 65 C95 78 85 86 74 86 C65 86 58 82 53.5 75 C54.5 85 59 93 67 97 L33 97 " +
        "C41 93 45.5 85 46.5 75 C42 82 35 86 26 86 C15 86 5 78 5 65 C5 42 42 22 50 3 Z"

/** Parsed once and shared by every card: path data never changes, only the transform does. */
internal val pipPaths: Map<Suit, Path> by lazy {
    Suit.entries.associateWith { suit ->
        val pathData =
            when (suit) {
                Suit.Hearts -> HEART
                Suit.Diamonds -> DIAMOND
                Suit.Clubs -> CLUB
                Suit.Spades -> SPADE
            }
        PathParser().parsePathString(pathData).toPath()
    }
}

/**
 * A suit mark in exactly [color].
 *
 * Drawn as a path because the platforms set [Suit.symbol] in their emoji font, which ignores the
 * text colour; U+FE0E (text presentation) only helps on Android. It takes the space one line of
 * [style] would, and keeps the symbol as its text for accessibility. The style's shadow, if any, is
 * drawn as a glow of the same shape.
 */
@Composable
internal fun SuitPip(
    suit: Suit,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val path = pipPaths.getValue(suit)
    val shadow = style.shadow
    val (width, height) =
        with(LocalDensity.current) {
            val em = style.fontSize.toDp()
            em to if (style.lineHeight.isSpecified) style.lineHeight.toDp() else em
        }

    Spacer(
        modifier =
            modifier
                .semantics { text = AnnotatedString(suit.symbol) }
                .size(width = width, height = height)
                .then(
                    if (shadow == null) {
                        Modifier
                    } else {
                        Modifier.dropShadow(PipShape(path)) {
                            radius = shadow.blurRadius
                            this.color = shadow.color
                        }
                    },
                ).drawBehind { drawPip(path, color) },
    )
}

/** Fills the width, centred in the height: a line box is often taller, or shorter, than its glyph. */
private fun DrawScope.drawPip(
    path: Path,
    color: Color,
) {
    val scale = size.width / PIP_VIEWPORT
    withTransform({
        translate(top = (size.height - size.width) / 2)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        drawPath(path, color)
    }
}

private class PipShape(
    private val path: Path,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val scale = size.width / PIP_VIEWPORT
        val matrix =
            Matrix().apply {
                translate(y = (size.height - size.width) / 2)
                scale(scale, scale)
            }
        val outline = Path().apply { addPath(path) }
        outline.transform(matrix)
        return Outline.Generic(outline)
    }
}
