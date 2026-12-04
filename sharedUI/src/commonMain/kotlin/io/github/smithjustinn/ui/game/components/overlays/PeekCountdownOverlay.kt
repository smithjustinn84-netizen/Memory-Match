package io.github.smithjustinn.ui.game.components.overlays

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.theme.PokerTheme

private const val SCRIM_ALPHA = 0.52f
private const val MEDALLION_SIZE_DP = 140
private const val MEDALLION_SHADOW_DP = 16
private const val OUTER_RIM_WIDTH_DP = 3
private const val INNER_RING_INSET_DP = 8
private const val INNER_RING_STROKE_DP = 1
private const val INNER_RING_DASH_DP = 4
private const val INNER_RING_GAP_DP = 3
private const val INNER_RING_ALPHA = 0.55f
private const val HALO_RADIUS_MULTIPLIER = 1.65f
private const val HALO_CORE_ALPHA = 0.22f
private const val HALO_MID_ALPHA = 0.06f
private const val NUMERAL_FONT_SIZE_SP = 80
private const val NUMERAL_SHADOW_ALPHA = 0.7f
private const val NUMERAL_SHADOW_OFFSET_Y = 4f
private const val NUMERAL_SHADOW_BLUR = 10f

@Composable
fun PeekCountdownOverlay(
    countdown: Int,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.oakWood.copy(alpha = SCRIM_ALPHA)),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = countdown,
            transitionSpec = {
                (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut())
            },
            label = "peekCountdown",
        ) { targetCount ->
            PeekCountdownMedallion(count = targetCount)
        }
    }
}

@Composable
private fun PeekCountdownMedallion(count: Int) {
    val colors = PokerTheme.colors
    val fillBrush =
        remember(colors.mahoganySurface, colors.mahoganyDark) {
            Brush.verticalGradient(colors = listOf(colors.mahoganySurface, colors.mahoganyDark))
        }
    val rimBrush =
        remember(colors.champagneGold, colors.goldenYellow, colors.goldDeep) {
            Brush.verticalGradient(
                colors = listOf(colors.champagneGold, colors.goldenYellow, colors.goldDeep),
            )
        }
    val numeralShadow =
        remember(colors.oakWood) {
            Shadow(
                color = colors.oakWood.copy(alpha = NUMERAL_SHADOW_ALPHA),
                offset = Offset(0f, NUMERAL_SHADOW_OFFSET_Y),
                blurRadius = NUMERAL_SHADOW_BLUR,
            )
        }

    Box(
        modifier =
            Modifier
                .drawBehind {
                    val haloRadius = size.minDimension / 2f * HALO_RADIUS_MULTIPLIER
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        colors.champagneGold.copy(alpha = HALO_CORE_ALPHA),
                                        colors.goldenYellow.copy(alpha = HALO_MID_ALPHA),
                                        Color.Transparent,
                                    ),
                                center = center,
                                radius = haloRadius,
                            ),
                        radius = haloRadius,
                        center = center,
                    )
                }.size(MEDALLION_SIZE_DP.dp)
                .shadow(elevation = MEDALLION_SHADOW_DP.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(fillBrush)
                .drawBehind {
                    val insetPx = INNER_RING_INSET_DP.dp.toPx()
                    val ringRadius = (size.minDimension / 2f - insetPx).coerceAtLeast(0f)
                    if (ringRadius > 0f) {
                        drawCircle(
                            color = colors.goldenYellow.copy(alpha = INNER_RING_ALPHA),
                            radius = ringRadius,
                            center = center,
                            style =
                                Stroke(
                                    width = INNER_RING_STROKE_DP.dp.toPx(),
                                    pathEffect =
                                        PathEffect.dashPathEffect(
                                            floatArrayOf(INNER_RING_DASH_DP.dp.toPx(), INNER_RING_GAP_DP.dp.toPx()),
                                            0f,
                                        ),
                                ),
                        )
                    }
                }.border(width = OUTER_RIM_WIDTH_DP.dp, brush = rimBrush, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            style =
                TextStyle(
                    brush = rimBrush,
                    fontSize = NUMERAL_FONT_SIZE_SP.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PokerTheme.fonts.display,
                    shadow = numeralShadow,
                ),
        )
    }
}
