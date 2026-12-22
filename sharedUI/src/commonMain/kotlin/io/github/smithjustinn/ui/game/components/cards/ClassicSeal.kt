package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Shared engraving in a 160 by 216 view box. Only the frame stretches for taller shop cards.
private val rays =
    PathParser()
        .parsePathString(
            "M18 80V36Q36 36 36 18H124Q124 36 142 36V80 M18 69L58 29H102L142 69 " +
                "M18 54L46 26M142 54L114 26M34 65L61 38L50 61M126 65L99 38L110 61",
        ).toPath()
private val jewels =
    PathParser()
        .parsePathString(
            "M80 15l6 6-6 6-6-6zM24 20l4 4-4 4-4-4zM136 20l4 4-4 4-4-4zM80 33l4 10-4 8-4-8z",
        ).toPath()
private val diamond =
    PathParser()
        .parsePathString(
            "M80 79Q84 97 103 108Q84 119 80 137Q76 119 57 108Q76 97 80 79Z M80 93L90 108 80 123 70 108Z",
        ).toPath()
        .apply { fillType = PathFillType.EvenOdd }
private val dieCenter = Offset(80f, 108f)
private val rule = Stroke(2f)
private val scallops =
    Path().apply {
        repeat(24) { i ->
            val angle = i * PI / 12
            val radial = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
            val tangent = Offset(-radial.y, radial.x)
            val base = dieCenter + radial * 48f
            val start = base - tangent * 7f
            val end = base + tangent * 7f
            val tip = dieCenter + radial * 64f
            moveTo(start.x, start.y)
            quadraticTo(tip.x, tip.y, end.x, end.y)
        }
    }

internal fun DrawScope.drawClassicSeal(
    foil: Brush,
    accent: Color,
) {
    val sx = size.width / 160f
    val sy = size.height / 216f
    withTransform({ scale(sx, sy, Offset.Zero) }) {
        drawRoundRect(foil, Offset(12f, 12f), Size(136f, 192f), CornerRadius(6f), style = rule)
        repeat(2) {
            rotate(it * 180f, dieCenter) {
                drawPath(rays, foil, style = rule)
                drawPath(jewels, accent)
            }
        }
    }
    val unit = minOf(sx, sy)
    withTransform({
        translate(center.x - dieCenter.x * unit, center.y - dieCenter.y * unit)
        scale(unit, unit, Offset.Zero)
    }) {
        drawPath(scallops, foil, style = rule)
        drawCircle(foil, 48f, dieCenter, style = rule)
        drawCircle(foil, 36f, dieCenter, style = rule)
        drawPath(diamond, accent)
    }
}

// The grid can split a spare pixel across columns. Keep both widths without retaining old
// tables after a resize. Only the static engraving is shared, never the flip's moving foil.
internal val LocalSealCache = staticCompositionLocalOf<SealCache?> { null }

/**
 * Bitmaps of the card backs' static art, shared by every card on the table. Drawn as paths, detailed
 * art is rasterised again for each card on every frame.
 */
internal class SealCache {
    private val images = mutableMapOf<Any, ImageBitmap>()

    fun image(
        size: Size,
        foil: Brush,
        accent: Color,
    ): ImageBitmap? = image(size, key = size) { drawClassicSeal(foil, accent) }

    /** The bitmap for [key], drawn by [draw] the first time. [key] must cover all that [draw] depends on. */
    fun image(
        size: Size,
        key: Any,
        draw: DrawScope.() -> Unit,
    ): ImageBitmap? {
        if (size.minDimension < 1f) return null
        return images.getOrPut(key) {
            val image = ImageBitmap(size.width.toInt(), size.height.toInt())
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size, draw)
            image.prepareToDraw()
            image
        }
    }
}
