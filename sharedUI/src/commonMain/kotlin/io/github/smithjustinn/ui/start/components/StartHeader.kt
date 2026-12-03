package io.github.smithjustinn.ui.start.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.app_name
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.splash.BrassDiamondOrnament
import io.github.smithjustinn.ui.splash.SplashTimeline
import io.github.smithjustinn.ui.splash.splashOrnamentReveal
import io.github.smithjustinn.ui.splash.splashTitleReveal
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_CARD_WIDTH_DP = 108
private const val TITLE_FONT_SP = 42
private const val TITLE_LINE_HEIGHT_SP = 46
private const val TITLE_COMPACT_FONT_SP = 34
private const val TITLE_COMPACT_LINE_HEIGHT_SP = 38
private const val TITLE_RISE_DP = 14
private const val TITLE_SHADOW_ALPHA = 0.62f
private const val TITLE_SHADOW_OFFSET_Y = 3.5f
private const val TITLE_SHADOW_BLUR = 10f
private const val ORNAMENT_HALO_RADIUS_DP = 20f
private const val ORNAMENT_HALO_CORE_ALPHA = 0.36f
private const val ORNAMENT_HALO_MID_ALPHA = 0.12f

/**
 * Unified brand lockup for both the Splash climax and Start screen header:
 * the fanned Aces ([HeroCardShowcase]), the two-tone Fraunces "Memory Match" title, and the
 * centered glowing [BrassDiamondOrnament] divider.
 */
@Composable
fun StartHeader(
    modifier: Modifier = Modifier,
    style: HeroCardStyle = HeroCardStyle(),
    cardWidth: Dp = DEFAULT_CARD_WIDTH_DP.dp,
    compactTitle: Boolean = false,
    introTimeProvider: () -> Float = { SplashTimeline.TOTAL_INTRO_MS.toFloat() },
    isInteractive: Boolean = true,
    onHeroCardClick: () -> Unit = {},
) {
    val spacing = PokerTheme.spacing
    val champagne = PokerTheme.colors.champagneGold
    val gold = PokerTheme.colors.goldenYellow

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroCardShowcase(
            cardWidth = cardWidth,
            introTimeProvider = introTimeProvider,
            isInteractive = isInteractive,
            onFlourishTrigger = onHeroCardClick,
            style = style,
        )

        Spacer(modifier = Modifier.height(if (compactTitle) spacing.small else spacing.medium))

        StartTitle(
            compact = compactTitle,
            modifier =
                Modifier.graphicsLayer {
                    val reveal = splashTitleReveal(introTimeProvider())
                    alpha = reveal
                    translationY = (1f - reveal) * TITLE_RISE_DP.dp.toPx()
                },
        )

        BrassDiamondOrnament(
            progressProvider = { splashOrnamentReveal(introTimeProvider()) },
            modifier =
                Modifier
                    .padding(top = spacing.small)
                    .drawBehind {
                        val grow = splashOrnamentReveal(introTimeProvider()).coerceIn(0f, 1f)
                        if (grow > 0f) {
                            val haloRadius = ORNAMENT_HALO_RADIUS_DP.dp.toPx()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                champagne.copy(alpha = ORNAMENT_HALO_CORE_ALPHA * grow),
                                                gold.copy(alpha = ORNAMENT_HALO_MID_ALPHA * grow),
                                                Color.Transparent,
                                            ),
                                        center = center,
                                        radius = haloRadius,
                                    ),
                                radius = haloRadius,
                                center = center,
                            )
                        }
                    },
        )
    }
}

/** "Memory Match" in the Fraunces display face, with the final word stamped in vertical gold foil. */
@Composable
private fun StartTitle(
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(Res.string.app_name)
    val colors = PokerTheme.colors
    val champagne = colors.champagneGold
    val gold = colors.goldenYellow
    val goldDeep = colors.goldDeep
    val dropShadow =
        remember {
            Shadow(
                color = Color.Black.copy(alpha = TITLE_SHADOW_ALPHA),
                offset = Offset(0f, TITLE_SHADOW_OFFSET_Y),
                blurRadius = TITLE_SHADOW_BLUR,
            )
        }
    val title =
        remember(name, champagne, gold, goldDeep, dropShadow) {
            val foilBrush = Brush.verticalGradient(colors = listOf(champagne, gold, goldDeep))
            val split = name.lastIndexOf(' ')
            buildAnnotatedString {
                if (split >= 0) {
                    append(name.substring(0, split + 1))
                    withStyle(SpanStyle(brush = foilBrush, shadow = dropShadow)) {
                        append(name.substring(split + 1))
                    }
                } else {
                    append(name)
                }
            }
        }

    val fontSize = if (compact) TITLE_COMPACT_FONT_SP.sp else TITLE_FONT_SP.sp
    val lineHeight = if (compact) TITLE_COMPACT_LINE_HEIGHT_SP.sp else TITLE_LINE_HEIGHT_SP.sp

    Text(
        text = title,
        style =
            PokerTheme.typography.displaySmall.copy(
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = FontWeight.SemiBold,
                shadow = dropShadow,
            ),
        color = colors.ivory,
        textAlign = TextAlign.Center,
        modifier = modifier.semantics { heading() },
    )
}
