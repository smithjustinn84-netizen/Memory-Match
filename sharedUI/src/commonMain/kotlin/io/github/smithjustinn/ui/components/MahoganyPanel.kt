package io.github.smithjustinn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.PokerTheme

private const val DEFAULT_PANEL_CORNER_RADIUS_DP = 20
private const val DEFAULT_PANEL_INNER_INSET_DP = 4
private const val DEFAULT_PANEL_ELEVATION_DP = 10
private const val PANEL_INNER_STROKE_DP = 0.75f
private const val PANEL_INNER_BORDER_ALPHA = 0.16f
private const val PANEL_INNER_BORDER_ALPHA_HEAT = 0.24f
private const val PANEL_SPECULAR_STROKE_DP = 1f
private const val PANEL_SPECULAR_ALPHA = 0.26f
private const val PANEL_SPECULAR_ALPHA_HEAT = 0.38f
private const val PANEL_SPECULAR_MARGIN_MULTIPLIER = 4f
private const val PANEL_TOP_SURFACE_ALPHA = 0.96f
private const val PANEL_BOTTOM_SURFACE_ALPHA = 0.98f
private const val PANEL_TOP_BORDER_ALPHA = 0.55f
private const val PANEL_MID_BORDER_ALPHA = 0.38f
private const val PANEL_BOTTOM_BORDER_ALPHA = 0.25f
private const val PANEL_TOP_BORDER_ALPHA_HEAT = 0.72f
private const val PANEL_MID_BORDER_ALPHA_HEAT = 0.48f
private const val PANEL_BOTTOM_BORDER_ALPHA_HEAT = 0.32f
private const val PANEL_BORDER_WIDTH_DP = 1.5f
private const val DEFAULT_DIVIDER_ALPHA = 0.16f
private const val DIVIDER_HEIGHT_DP = 1f

/**
 * Speakeasy Card Parlor mahogany panel chrome: rich vertical mahogany fill, 1.5dp 3-stop brass
 * outer rim, recessed hairline brass inlay, and top champagne specular highlight.
 *
 * Reads all tokens from [PokerTheme.colors], so Heat Mode shifts automatically to ember-mahogany
 * and pale ember champagne; passing [isHeatMode] = true additionally boosts the brass rim
 * luminescence so HUD rails visibly glow with the table heat.
 */
@Composable
fun Modifier.mahoganyPanelChrome(
    shape: RoundedCornerShape = RoundedCornerShape(DEFAULT_PANEL_CORNER_RADIUS_DP.dp),
    cornerRadius: Dp = DEFAULT_PANEL_CORNER_RADIUS_DP.dp,
    innerInset: Dp = DEFAULT_PANEL_INNER_INSET_DP.dp,
    elevation: Dp = DEFAULT_PANEL_ELEVATION_DP.dp,
    isHeatMode: Boolean = false,
): Modifier {
    val colors = PokerTheme.colors
    val fillBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.mahoganySurface.copy(alpha = PANEL_TOP_SURFACE_ALPHA),
                    colors.mahoganyDark.copy(alpha = PANEL_BOTTOM_SURFACE_ALPHA),
                ),
        )
    val borderBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.champagneGold.copy(
                        alpha = if (isHeatMode) PANEL_TOP_BORDER_ALPHA_HEAT else PANEL_TOP_BORDER_ALPHA,
                    ),
                    colors.goldenYellow.copy(
                        alpha = if (isHeatMode) PANEL_MID_BORDER_ALPHA_HEAT else PANEL_MID_BORDER_ALPHA,
                    ),
                    colors.goldDeep.copy(
                        alpha = if (isHeatMode) PANEL_BOTTOM_BORDER_ALPHA_HEAT else PANEL_BOTTOM_BORDER_ALPHA,
                    ),
                ),
        )
    val innerBorderAlpha = if (isHeatMode) PANEL_INNER_BORDER_ALPHA_HEAT else PANEL_INNER_BORDER_ALPHA
    val specularAlpha = if (isHeatMode) PANEL_SPECULAR_ALPHA_HEAT else PANEL_SPECULAR_ALPHA
    val innerRadius = (cornerRadius - innerInset).coerceAtLeast(0.dp)
    val shadowMod = if (elevation > 0.dp) Modifier.shadow(elevation = elevation, shape = shape) else Modifier

    return this
        .then(shadowMod)
        .clip(shape)
        .background(fillBrush)
        .drawBehind {
            val insetPx = innerInset.toPx()
            val innerWidth = (size.width - insetPx * 2f).coerceAtLeast(0f)
            val innerHeight = (size.height - insetPx * 2f).coerceAtLeast(0f)
            if (innerWidth > 0f && innerHeight > 0f) {
                val innerRadiusPx = innerRadius.toPx()
                drawRoundRect(
                    color = colors.goldenYellow.copy(alpha = innerBorderAlpha),
                    topLeft = Offset(insetPx, insetPx),
                    size = Size(innerWidth, innerHeight),
                    cornerRadius = CornerRadius(innerRadiusPx, innerRadiusPx),
                    style = Stroke(width = PANEL_INNER_STROKE_DP.dp.toPx()),
                )
            }
            val specularPx = PANEL_SPECULAR_STROKE_DP.dp.toPx()
            val specularMargin = insetPx * PANEL_SPECULAR_MARGIN_MULTIPLIER
            if (size.width > specularMargin * 2f) {
                drawLine(
                    brush =
                        Brush.horizontalGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    colors.champagneGold.copy(alpha = specularAlpha),
                                    Color.Transparent,
                                ),
                        ),
                    start = Offset(specularMargin, specularPx),
                    end = Offset(size.width - specularMargin, specularPx),
                    strokeWidth = specularPx,
                )
            }
        }.border(width = PANEL_BORDER_WIDTH_DP.dp, brush = borderBrush, shape = shape)
}

/**
 * Reusable mahogany dealer-panel container styled with [mahoganyPanelChrome].
 */
@Composable
fun MahoganyPanel(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(DEFAULT_PANEL_CORNER_RADIUS_DP.dp),
    cornerRadius: Dp = DEFAULT_PANEL_CORNER_RADIUS_DP.dp,
    innerInset: Dp = DEFAULT_PANEL_INNER_INSET_DP.dp,
    elevation: Dp = DEFAULT_PANEL_ELEVATION_DP.dp,
    isHeatMode: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(PokerTheme.spacing.medium),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .mahoganyPanelChrome(
                    shape = shape,
                    cornerRadius = cornerRadius,
                    innerInset = innerInset,
                    elevation = elevation,
                    isHeatMode = isHeatMode,
                ).padding(contentPadding),
        content = content,
    )
}

/**
 * Tapered horizontal brass hairline rule for separating sections inside mahogany panels.
 */
@Composable
fun BrassHairlineDivider(
    modifier: Modifier = Modifier,
    alpha: Float = DEFAULT_DIVIDER_ALPHA,
) {
    val gold = PokerTheme.colors.goldenYellow
    val dividerBrush =
        Brush.horizontalGradient(
            colors =
                listOf(
                    Color.Transparent,
                    gold.copy(alpha = alpha),
                    gold.copy(alpha = alpha),
                    Color.Transparent,
                ),
        )
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(DIVIDER_HEIGHT_DP.dp)
                .background(dividerBrush),
    )
}
