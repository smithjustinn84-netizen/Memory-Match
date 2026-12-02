package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/** The colour role of one layer of card art, resolved against the theme when drawn. */
internal enum class ArtInk { BASE, GOLD, AMBER, CORAL, CREAM, SUIT, HAIR, INK, RED, BLUE }

/** One run of same-coloured shapes, as SVG path data in the art's own units. */
internal class ArtLayer(
    val ink: ArtInk,
    val pathData: String,
)

/**
 * Vector art for the middle of a card back or face, [width] by [height] units, painted layer by layer in
 * order. Later layers cut detail into earlier ones by painting in [ArtInk.BASE].
 */
internal class CardArt(
    val width: Float,
    val height: Float,
    private val layers: List<ArtLayer>,
) {
    /** Parsed once and shared by every card: path data never changes, only the transform does. */
    val paths: List<Pair<ArtInk, Path>> by lazy {
        layers.map { it.ink to PathParser().parsePathString(it.pathData).toPath() }
    }
}
