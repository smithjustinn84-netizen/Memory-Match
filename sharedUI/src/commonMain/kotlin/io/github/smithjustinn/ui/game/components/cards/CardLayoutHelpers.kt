package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.ChipBlue
import io.github.smithjustinn.theme.ChipGreen
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.ShopIcons
import kotlin.math.abs

internal const val CARD_CORNER_RADIUS_DP = 10
internal const val CARD_BORDER_WIDTH_DP = 3

private const val SHADOW_AMBIENT_ALPHA = 0.3f
private const val SHADOW_SPOT_ALPHA = 0.6f
private const val RIM_LIGHT_THRESHOLD = 0.1f
private const val BORDER_SIZE_MULTIPLIER = 2f
private const val FACE_EDGE_ALPHA = 0.12f
private const val FACE_INNER_FRAME_INSET_DP = 3f
private const val FACE_INNER_FRAME_STROKE_DP = 0.75f
private const val FACE_INNER_FRAME_ALPHA = 0.26f

private const val SLOT_STROKE_DP = 1f
private const val SLOT_DASH_DP = 5
private const val SLOT_GAP_DP = 4
private const val SLOT_OUTLINE_ALPHA = 0.22f
private const val SLOT_FILL_ALPHA = 0.40f

private const val SHADOW_OFFSET_DIVISOR = 3f
private const val BADGE_SIZE_DP = 20
private const val BADGE_OVERHANG_DP = 6

@Composable
@Suppress("ktlint:compose:state-param-check")
fun CardShadowLayer(
    elevation: State<Dp>,
    isRecentlyMatched: Boolean,
) {
    val glowColor = PokerTheme.colors.goldenYellow
    val baseShadowColor = if (isRecentlyMatched) glowColor else PokerTheme.colors.tableShadow
    val shadowShape = remember { RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp) }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    shadowElevation = elevation.value.toPx()
                    translationY = shadowElevation / SHADOW_OFFSET_DIVISOR
                    shape = shadowShape
                    clip = false
                    ambientShadowColor = baseShadowColor.copy(alpha = SHADOW_AMBIENT_ALPHA)
                    spotShadowColor = baseShadowColor.copy(alpha = SHADOW_SPOT_ALPHA)
                },
    )
}

/** Draws a stroke that sits fully inside the card's rounded outline. */
private fun DrawScope.drawInsetCardStroke(
    color: Color,
    width: Float,
) {
    val radius = (CARD_CORNER_RADIUS_DP.dp.toPx() - width / 2).coerceAtLeast(0f)
    drawRoundRect(
        color = color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(radius),
        style = Stroke(width = width),
    )
}

@Composable
@Suppress("ktlint:compose:state-param-check")
fun Modifier.cardBorder(
    rotation: State<Float>,
    visualState: CardVisualState,
): Modifier {
    val primaryColor = PokerTheme.colors.goldenYellow
    val errorColor = PokerTheme.colors.tacticalRed
    val faceEdgeColor = PokerTheme.colors.ink.copy(alpha = FACE_EDGE_ALPHA)

    val highlight = PokerTheme.colors.champagneGold
    return this.drawWithCache {
        val sheen =
            Brush.linearGradient(
                listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset(-size.width, 0f),
                end = Offset(0f, size.width * 0.4f),
            )
        val radius = CornerRadius(CARD_CORNER_RADIUS_DP.dp.toPx())
        onDrawWithContent {
            drawContent()

            val currentRotation = rotation.value

            if (currentRotation <= HALF_ROTATION) {
                val tilt = (currentRotation / HALF_ROTATION).coerceIn(0f, 1f)
                if (tilt > 0f) {
                    val shift = (1f - tilt) * size.width * 2.4f
                    translate(left = shift) {
                        drawRoundRect(sheen, Offset(-shift, 0f), size, radius, alpha = tilt * 0.38f)
                    }
                }
                val (width, color) =
                    when {
                        visualState.isRecentlyMatched -> CARD_BORDER_WIDTH_DP.dp to primaryColor
                        visualState.isMatched -> 1.dp to primaryColor.copy(alpha = MEDIUM_ALPHA)
                        visualState.isError -> CARD_BORDER_WIDTH_DP.dp to errorColor
                        else -> 1.dp to faceEdgeColor
                    }

                drawInsetCardStroke(color = color, width = width.toPx())

                if (!visualState.isRecentlyMatched && !visualState.isError) {
                    val insetPx = FACE_INNER_FRAME_INSET_DP.dp.toPx()
                    val innerRadiusPx = (CARD_CORNER_RADIUS_DP - FACE_INNER_FRAME_INSET_DP).dp.toPx().coerceAtLeast(0f)
                    val innerWidth = (size.width - insetPx * 2f).coerceAtLeast(0f)
                    val innerHeight = (size.height - insetPx * 2f).coerceAtLeast(0f)
                    if (innerWidth > 0f && innerHeight > 0f) {
                        drawRoundRect(
                            color = primaryColor.copy(alpha = FACE_INNER_FRAME_ALPHA),
                            topLeft = Offset(insetPx, insetPx),
                            size = Size(innerWidth, innerHeight),
                            cornerRadius = CornerRadius(innerRadiusPx, innerRadiusPx),
                            style = Stroke(width = FACE_INNER_FRAME_STROKE_DP.dp.toPx()),
                        )
                    }
                }
            } else {
                // The back paints its own card-stock border; this only adds the rim light mid-flip.
                val rimLightAlpha = (1f - abs(currentRotation - HALF_ROTATION) / HALF_ROTATION).coerceIn(0f, 1f)

                if (rimLightAlpha > RIM_LIGHT_THRESHOLD) {
                    val width = CARD_BORDER_WIDTH_DP.dp + (rimLightAlpha * BORDER_SIZE_MULTIPLIER).dp
                    drawInsetCardStroke(
                        color = highlight.copy(alpha = rimLightAlpha * HIGH_ALPHA),
                        width = width.toPx(),
                    )
                }
            }
        }
    }
}

// A blind impression of the card-room diamond, with the rays of the lobby engraving.
private val slotSeal =
    PathParser()
        .parsePathString(
            "M0 -17 Q4 -5 13 0 Q4 5 0 17 Q-4 5 -13 0 Q-4 -5 0 -17 Z M0 -9 L6 0 L0 9 L-6 0 Z " +
                "M16 0 L22 -2 L34 0 L22 2 Z M12 -5 L27 -10 L22 -6 Z M12 5 L27 10 L22 6 Z " +
                "M-16 0 L-22 -2 L-34 0 L-22 2 Z M-12 -5 L-27 -10 L-22 -6 Z M-12 5 L-27 10 L-22 6 Z",
        ).toPath()
        .apply { fillType = PathFillType.EvenOdd }

/** A recessed felt bay remains after a matched card has cleared. */
@Composable
internal fun EmptyCardSlot(modifier: Modifier = Modifier) {
    val colors = PokerTheme.colors
    val outline = colors.goldenYellow.copy(alpha = SLOT_OUTLINE_ALPHA)
    val fill = colors.feltGreenDark.copy(alpha = SLOT_FILL_ALPHA)

    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val stroke = SLOT_STROKE_DP.dp.toPx()
                val radius = CornerRadius(CARD_CORNER_RADIUS_DP.dp.toPx())
                val inset = Offset(stroke / 2, stroke / 2)
                val bounds = Size(size.width - stroke, size.height - stroke)
                val dash = PathEffect.dashPathEffect(floatArrayOf(SLOT_DASH_DP.dp.toPx(), SLOT_GAP_DP.dp.toPx()))
                val stitch = Stroke(width = stroke, pathEffect = dash)
                val unit = size.minDimension / 130f
                onDrawBehind {
                    drawRoundRect(color = fill, cornerRadius = radius)
                    drawRoundRect(outline, inset, bounds, radius, style = stitch)
                    withTransform({
                        translate(center.x, center.y)
                        scale(unit, unit, Offset.Zero)
                    }) {
                        translate(top = 1.5f) { drawPath(slotSeal, colors.champagneGold, alpha = 0.18f) }
                        drawPath(slotSeal, colors.feltGreenDark, alpha = 0.84f)
                    }
                }
            },
    )
}

/** Gold check that marks a fresh match without relying on colour alone. Decorative only. */
@Composable
internal fun MatchedBadge(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .offset(x = BADGE_OVERHANG_DP.dp, y = (-BADGE_OVERHANG_DP).dp)
                .size(BADGE_SIZE_DP.dp)
                .background(PokerTheme.colors.onGold, CircleShape),
    ) {
        Icon(
            imageVector = ShopIcons.CheckCircle,
            contentDescription = null,
            tint = PokerTheme.colors.goldenYellow,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun calculateSuitColor(
    suit: Suit,
    areSuitsMultiColored: Boolean,
    theme: CardSymbolTheme,
): Color {
    val ink = PokerTheme.colors.ink
    val red = PokerTheme.colors.tacticalRed

    return if (areSuitsMultiColored && theme != CardSymbolTheme.POKER) {
        when (suit) {
            Suit.Hearts -> red
            Suit.Diamonds -> ChipBlue
            Suit.Clubs -> ChipGreen
            Suit.Spades -> ink
        }
    } else {
        if (suit.isRed) red else ink
    }
}
