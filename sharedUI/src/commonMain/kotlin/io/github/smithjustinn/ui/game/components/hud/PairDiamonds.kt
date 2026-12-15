package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.PokerTheme
import kotlin.math.PI
import kotlin.math.sin

/** One setting per pair. Light the new stone once, leaving the rest of the rail still. */
@Composable
internal fun PairDiamonds(
    matchedPairs: Int,
    totalPairs: Int,
    modifier: Modifier = Modifier,
) {
    if (totalPairs <= 0) return
    val colors = PokerTheme.colors
    val progress =
        animateFloatAsState(
            targetValue = matchedPairs.toFloat(),
            animationSpec = if (matchedPairs == 0) snap() else tween(360, easing = LinearEasing),
            label = "pairDiamonds",
        )
    Spacer(
        modifier
            .width((totalPairs * 19).dp)
            .height(12.dp)
            .graphicsLayer()
            .drawWithCache {
                val pitch = size.width / totalPairs
                val radius = minOf(size.height * 0.43f, pitch * 0.34f)
                val rim = Stroke(1.dp.toPx())
                val line = colors.goldenYellow.copy(alpha = 0.46f)
                val gem =
                    Path().apply {
                        moveTo(0f, -radius)
                        lineTo(radius, 0f)
                        lineTo(0f, radius)
                        lineTo(-radius, 0f)
                        close()
                    }
                val foil =
                    Brush.verticalGradient(
                        listOf(colors.ivory, colors.champagneGold, colors.goldenYellow, colors.goldDeep),
                        startY = -radius,
                        endY = radius,
                    )
                val glow =
                    Brush.radialGradient(
                        listOf(colors.goldenYellow, colors.goldenYellow.copy(alpha = 0f)),
                        center = Offset.Zero,
                        radius = radius * 2.4f,
                    )
                onDrawBehind {
                    val lit = progress.value
                    val start = Offset(pitch / 2f, center.y)
                    drawLine(line, start, Offset(size.width - start.x, center.y), 0.75.dp.toPx())
                    repeat(totalPairs) { index ->
                        translate(start.x + pitch * index, start.y) {
                            val amount = (lit - index).coerceIn(0f, 1f)
                            val pulse = sin(PI.toFloat() * amount)
                            drawPath(gem, colors.mahoganyDark)
                            drawPath(gem, line, style = rim)
                            if (amount > 0f) {
                                drawCircle(glow, radius * 2.4f, Offset.Zero, alpha = 0.24f + 0.42f * pulse)
                                scale(minOf(1f, amount * 4f) + 0.38f * pulse, Offset.Zero) {
                                    drawPath(gem, foil)
                                    drawPath(gem, colors.champagneGold, style = rim)
                                }
                            }
                        }
                    }
                }
            },
    )
}
