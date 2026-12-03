package io.github.smithjustinn.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import io.github.smithjustinn.theme.FELT_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme

/**
 * Applies the standard "Premium Poker Felt" background to a Composable: radial table vignette
 * layered with a seamless woven wool baize grain.
 */
@Composable
fun Modifier.pokerBackground(): Modifier {
    val colors = PokerTheme.colors
    val feltBrush = PokerTheme.textures.feltBrush
    return this.drawWithCache {
        val gradient =
            Brush.radialGradient(
                colors =
                    listOf(
                        colors.feltGreenCenter,
                        colors.feltGreenTop,
                        colors.feltGreen,
                        colors.feltGreenDark,
                    ),
                center = Offset.Unspecified,
                radius = Float.POSITIVE_INFINITY,
            )
        onDrawBehind {
            drawRect(brush = gradient)
            if (feltBrush != null) {
                drawRect(brush = feltBrush, alpha = FELT_TEXTURE_ALPHA)
            }
        }
    }
}
