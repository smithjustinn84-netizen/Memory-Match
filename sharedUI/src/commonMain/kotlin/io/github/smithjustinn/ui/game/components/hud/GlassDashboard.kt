package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.mahoganyPanelChrome

private const val HUD_PANEL_CORNER_RADIUS_DP = 20
private const val HUD_PANEL_INNER_INSET_DP = 3
private const val HUD_PANEL_ELEVATION_DP = 6
private const val STAT_LABEL_FONT_SIZE_SP = 11
private const val STAT_LABEL_TRACKING_EM = 0.08f
private const val STAT_NUMERAL_FONT_SIZE_SP = 22
private const val STAT_NUMERAL_FONT_SIZE_DENSE_SP = 20
private const val STAT_NUMERAL_LINE_HEIGHT_SP = 26

/**
 * The Speakeasy mahogany rail panel shared by the game HUD: the top bar and the bottom progress
 * panel. Outer margins are the caller's job; the panel only draws its brass-trimmed mahogany
 * chrome and pads its content.
 */
@Composable
fun GlassDashboard(
    modifier: Modifier = Modifier,
    isHeatMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(HUD_PANEL_CORNER_RADIUS_DP.dp)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .mahoganyPanelChrome(
                    shape = shape,
                    cornerRadius = HUD_PANEL_CORNER_RADIUS_DP.dp,
                    innerInset = HUD_PANEL_INNER_INSET_DP.dp,
                    elevation = HUD_PANEL_ELEVATION_DP.dp,
                    isHeatMode = isHeatMode,
                ).padding(PokerTheme.spacing.small),
    ) {
        content()
    }
}

/** Small uppercase caption above a HUD numeral ("TIME", "POT"). */
@Composable
internal fun HudStatLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = PokerTheme.colors.sage,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        maxLines = 1,
        softWrap = false,
        style =
            PokerTheme.typography.labelSmall.copy(
                fontSize = STAT_LABEL_FONT_SIZE_SP.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = STAT_LABEL_TRACKING_EM.em,
            ),
    )
}

/** Mono numeral style for HUD stats; [dense] is for the three-stat heat row and compact layouts. */
@Composable
internal fun hudNumeralStyle(dense: Boolean = false): TextStyle =
    PokerTheme.typography.titleLarge.copy(
        fontFamily = PokerTheme.fonts.mono,
        fontWeight = FontWeight.Bold,
        fontSize = (if (dense) STAT_NUMERAL_FONT_SIZE_DENSE_SP else STAT_NUMERAL_FONT_SIZE_SP).sp,
        lineHeight = STAT_NUMERAL_LINE_HEIGHT_SP.sp,
        letterSpacing = 0.sp,
    )
