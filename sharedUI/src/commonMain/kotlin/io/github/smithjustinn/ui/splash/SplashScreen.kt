package io.github.smithjustinn.ui.splash

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.splash_skip
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.theme.SplashCurtainGreen
import org.jetbrains.compose.resources.stringResource

private const val ORNAMENT_WIDTH_DP = 156
private const val ORNAMENT_HEIGHT_DP = 8
private const val ORNAMENT_GAP_DP = 8
private const val ORNAMENT_STROKE_DP = 1f
private const val ORNAMENT_LINE_ALPHA = 0.85f

/**
 * Curtain and tap-to-skip overlay active only while the single-stage splash beats are playing.
 *
 * Starts at opaque [SplashCurtainGreen] to match Android's `windowSplashScreenBackground` and
 * iOS's `UILaunchScreen` color with zero launch flash, then dissolves as the Card Room lamp ignites.
 * Tapping anywhere smoothly accelerates directly into the settled Start screen.
 */
@Composable
fun SplashCurtainOverlay(
    timeProvider: () -> Float,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skipLabel = stringResource(Res.string.splash_skip)

    Spacer(
        modifier =
            modifier
                .fillMaxSize()
                .drawBehind {
                    val curtain = splashCurtainAlpha(timeProvider())
                    if (curtain > 0f) {
                        drawRect(SplashCurtainGreen, alpha = curtain)
                    }
                }.semantics {
                    contentDescription = skipLabel
                }.clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = skipLabel,
                    onClick = onSkip,
                ),
    )
}

/**
 * Centered brass diamond with tapered hairlines that draw outward during the splash match beat
 * and remain as a refined architectural divider beneath the Start screen wordmark.
 */
@Composable
fun BrassDiamondOrnament(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val gold = PokerTheme.colors.goldenYellow

    Spacer(
        modifier =
            modifier
                .size(width = ORNAMENT_WIDTH_DP.dp, height = ORNAMENT_HEIGHT_DP.dp)
                .drawWithCache {
                    val gem = size.height / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val lineStart = gem + ORNAMENT_GAP_DP.dp.toPx()
                    val lineLength = size.width / 2f - lineStart
                    val stroke = ORNAMENT_STROKE_DP.dp.toPx()
                    val diamond =
                        Path().apply {
                            moveTo(center.x, center.y - gem)
                            lineTo(center.x + gem, center.y)
                            lineTo(center.x, center.y + gem)
                            lineTo(center.x - gem, center.y)
                            close()
                        }
                    val lineBrush =
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                gold.copy(alpha = ORNAMENT_LINE_ALPHA),
                                gold.copy(alpha = ORNAMENT_LINE_ALPHA),
                                Color.Transparent,
                            ),
                        )

                    onDrawBehind {
                        val grow = progressProvider().coerceIn(0f, 1f)
                        if (grow <= 0f) return@onDrawBehind

                        val reach = lineLength * grow
                        drawPath(diamond, gold, alpha = grow)
                        drawLine(
                            brush = lineBrush,
                            start = Offset(center.x - lineStart, center.y),
                            end = Offset(center.x - (lineStart + reach), center.y),
                            strokeWidth = stroke,
                        )
                        drawLine(
                            brush = lineBrush,
                            start = Offset(center.x + lineStart, center.y),
                            end = Offset(center.x + (lineStart + reach), center.y),
                            strokeWidth = stroke,
                        )
                    }
                },
    )
}
