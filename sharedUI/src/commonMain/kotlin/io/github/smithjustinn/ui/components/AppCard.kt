package io.github.smithjustinn.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

private const val CARD_CORNER_RADIUS_DP = 20
private const val CARD_INNER_INSET_DP = 4
private const val DEFAULT_CARD_ELEVATION_DP = 6
private const val CARD_INNER_STROKE_DP = 0.75f
private const val CARD_INNER_BORDER_ALPHA = 0.16f
private const val CARD_SPECULAR_STROKE_DP = 1f
private const val CARD_SPECULAR_ALPHA = 0.26f
private const val CARD_SPECULAR_MARGIN_MULTIPLIER = 4f
private const val CARD_TOP_SURFACE_ALPHA = 0.96f
private const val CARD_BOTTOM_SURFACE_ALPHA = 0.98f
private const val CARD_TOP_BORDER_ALPHA = 0.55f
private const val CARD_MID_BORDER_ALPHA = 0.38f
private const val CARD_BOTTOM_BORDER_ALPHA = 0.25f
private const val CARD_BORDER_WIDTH_DP = 1.5f

/**
 * Speakeasy Card Parlor mahogany panel card used by secondary screens (Shop, Stats, Settings,
 * Debug).
 *
 * By default, renders the full [mahoganyPanelChrome] aesthetic: vertical `mahoganySurface` ->
 * `mahoganyDark` fill, 3-stop beveled brass outer rim, recessed brass hairline inlay, and top
 * champagne specular highlight. Passing a custom [border] replaces the outer rim (e.g. for
 * equipped or highlighted shop items) while preserving the mahogany surface, recessed inlay, and
 * specular line; passing a specified [backgroundColor] overrides the fill while retaining the
 * parlor frame. All default colors read from [PokerTheme.colors] so Heat Mode adapts automatically.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(PokerTheme.spacing.medium),
    elevation: Dp = DEFAULT_CARD_ELEVATION_DP.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PokerTheme.colors
    val cardShape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp)

    CompositionLocalProvider(LocalContentColor provides colors.ivory) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .appCardChrome(
                        shape = cardShape,
                        cornerRadius = CARD_CORNER_RADIUS_DP.dp,
                        backgroundColor = backgroundColor,
                        border = border,
                        elevation = elevation,
                    ).padding(contentPadding),
            content = content,
        )
    }
}

@Composable
private fun Modifier.appCardChrome(
    shape: RoundedCornerShape,
    cornerRadius: Dp,
    backgroundColor: Color,
    border: BorderStroke?,
    elevation: Dp,
): Modifier {
    if (backgroundColor == Color.Unspecified && border == null) {
        return mahoganyPanelChrome(
            shape = shape,
            cornerRadius = cornerRadius,
            innerInset = CARD_INNER_INSET_DP.dp,
            elevation = elevation,
        )
    }

    val colors = PokerTheme.colors
    val fillMod =
        if (backgroundColor == Color.Unspecified) {
            Modifier.background(
                Brush.verticalGradient(
                    colors =
                        listOf(
                            colors.mahoganySurface.copy(alpha = CARD_TOP_SURFACE_ALPHA),
                            colors.mahoganyDark.copy(alpha = CARD_BOTTOM_SURFACE_ALPHA),
                        ),
                ),
            )
        } else {
            Modifier.background(backgroundColor)
        }
    val borderMod =
        if (border != null) {
            Modifier.border(border = border, shape = shape)
        } else {
            Modifier.border(
                width = CARD_BORDER_WIDTH_DP.dp,
                brush =
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                colors.champagneGold.copy(alpha = CARD_TOP_BORDER_ALPHA),
                                colors.goldenYellow.copy(alpha = CARD_MID_BORDER_ALPHA),
                                colors.goldDeep.copy(alpha = CARD_BOTTOM_BORDER_ALPHA),
                            ),
                    ),
                shape = shape,
            )
        }
    val innerInset = CARD_INNER_INSET_DP.dp
    val innerRadius = (cornerRadius - innerInset).coerceAtLeast(0.dp)
    val shadowMod = if (elevation > 0.dp) Modifier.shadow(elevation = elevation, shape = shape) else Modifier

    return this
        .then(shadowMod)
        .clip(shape)
        .then(fillMod)
        .drawBehind {
            val insetPx = innerInset.toPx()
            val innerWidth = (size.width - insetPx * 2f).coerceAtLeast(0f)
            val innerHeight = (size.height - insetPx * 2f).coerceAtLeast(0f)
            if (innerWidth > 0f && innerHeight > 0f) {
                val innerRadiusPx = innerRadius.toPx()
                drawRoundRect(
                    color = colors.goldenYellow.copy(alpha = CARD_INNER_BORDER_ALPHA),
                    topLeft = Offset(insetPx, insetPx),
                    size = Size(innerWidth, innerHeight),
                    cornerRadius = CornerRadius(innerRadiusPx, innerRadiusPx),
                    style = Stroke(width = CARD_INNER_STROKE_DP.dp.toPx()),
                )
            }
            val specularPx = CARD_SPECULAR_STROKE_DP.dp.toPx()
            val specularMargin = insetPx * CARD_SPECULAR_MARGIN_MULTIPLIER
            if (size.width > specularMargin * 2f) {
                drawLine(
                    brush =
                        Brush.horizontalGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    colors.champagneGold.copy(alpha = CARD_SPECULAR_ALPHA),
                                    Color.Transparent,
                                ),
                        ),
                    start = Offset(specularMargin, specularPx),
                    end = Offset(size.width - specularMargin, specularPx),
                    strokeWidth = specularPx,
                )
            }
        }.then(borderMod)
}
