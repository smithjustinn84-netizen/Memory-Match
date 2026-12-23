package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.hud_peek_prompt
import io.github.smithjustinn.theme.PokerTheme
import org.jetbrains.compose.resources.stringResource

// As tall as the combo pill that takes its place, so the table does not move when the peek ends.
private const val MEDALLION_SIZE_DP = 36
private const val MEDALLION_SHADOW_DP = 4
private const val MEDALLION_RIM_DP = 1.5f

@Composable
internal fun PeekPrompt(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.hud_peek_prompt),
        style = PokerTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = PokerTheme.colors.champagneGold,
        maxLines = 1,
        modifier = modifier,
    )
}

/** Seconds left of the opening peek. It sits in the HUD, clear of the cards the player is memorising. */
@Composable
internal fun PeekCountdown(
    countdown: Int,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Box(
        modifier =
            modifier
                .size(MEDALLION_SIZE_DP.dp)
                .shadow(elevation = MEDALLION_SHADOW_DP.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(colors.mahoganySurface, colors.mahoganyDark)))
                .border(
                    width = MEDALLION_RIM_DP.dp,
                    brush = Brush.verticalGradient(listOf(colors.champagneGold, colors.goldenYellow, colors.goldDeep)),
                    shape = CircleShape,
                ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = countdown,
            transitionSpec = { (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut()) },
            label = "peekCountdown",
        ) { count ->
            Text(
                text = count.toString(),
                style =
                    PokerTheme.typography.titleMedium.copy(
                        fontFamily = PokerTheme.fonts.display,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                    ),
                color = colors.champagneGold,
            )
        }
    }
}
