package io.github.smithjustinn.ui.start.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.splash.splashOrnamentReveal

// Left half of a 300 x 134 engraving. The inner ends tuck under the cards as they gather.
private val wingRays =
    PathParser()
        .parsePathString(
            "M78 57 L27 33 L36 48 L78 61 M78 60 L17 50 L25 61 L78 64 " +
                "M78 77 L27 101 L36 86 L78 73 M78 74 L17 84 L25 73 L78 70 " +
                "M75 55 L45 31 L39 18 M75 79 L45 103 L39 116",
        ).toPath()
private val wingFoil =
    PathParser()
        .parsePathString(
            "M79 60 L34 39 L40 47 Z M79 63 L23 54 L28 59 Z M79 74 L34 95 L40 87 Z M79 71 L23 80 L28 75 Z " +
                "M76 65 L22 67 L76 69 Z M15 57 Q17 65 25 67 Q17 69 15 77 Q13 69 5 67 Q13 65 15 57 Z " +
                "M15 63 L18 67 L15 71 L12 67 Z M34 20 L37 25 L34 30 L31 25 Z M34 104 L37 109 L34 114 L31 109 Z",
        ).toPath()
        .apply { fillType = PathFillType.EvenOdd }

@Composable
internal fun BrassWings(
    introTimeProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Spacer(
        modifier
            .graphicsLayer {
                val reveal = splashOrnamentReveal(introTimeProvider())
                scaleX = 0.65f + 0.35f * reveal
                alpha = reveal
            }.drawWithCache {
                val foil =
                    Brush.verticalGradient(
                        listOf(colors.goldDeep, colors.champagneGold, colors.goldenYellow, colors.goldDeep),
                        startY = 16f,
                        endY = 118f,
                    )
                val hairline = Stroke(0.85f)
                onDrawBehind {
                    withTransform({ scale(size.width / 300f, size.height / 134f, Offset.Zero) }) {
                        repeat(2) { side ->
                            scale(if (side == 0) 1f else -1f, 1f, Offset(150f, 67f)) {
                                drawPath(wingRays, foil, alpha = 0.68f, style = hairline)
                                drawPath(wingFoil, foil, alpha = 0.94f)
                            }
                        }
                    }
                }
            },
    )
}
