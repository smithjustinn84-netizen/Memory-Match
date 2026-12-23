package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.mutator_blackout
import io.github.smithjustinn.resources.mutator_blackout_hint
import io.github.smithjustinn.resources.mutator_mirage
import io.github.smithjustinn.resources.mutator_mirage_hint
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.theme.animateFloatOrStill
import io.github.smithjustinn.ui.components.AppIcons
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val CONTAINER_PADDING_DP = 8
private const val ITEM_GAP_DP = 8
private const val PLAQUE_SHADOW_DP = 3
private const val PLAQUE_TOP_SURFACE_ALPHA = 0.92f
private const val PLAQUE_BOTTOM_SURFACE_ALPHA = 0.96f
private const val PLAQUE_BORDER_WIDTH_DP = 1.25f
private const val PLAQUE_ACCENT_BORDER_ALPHA = 0.80f
private const val PLAQUE_BRASS_BORDER_ALPHA = 0.45f
private const val PLAQUE_SPECULAR_STROKE_DP = 1f
private const val PLAQUE_SPECULAR_ALPHA = 0.30f
private const val PLAQUE_SPECULAR_MARGIN_DP = 10
private const val PLAQUE_H_PADDING_COMPACT_DP = 8
private const val PLAQUE_H_PADDING_NORMAL_DP = 12
private const val PLAQUE_V_PADDING_COMPACT_DP = 4
private const val PLAQUE_V_PADDING_NORMAL_DP = 6
private const val PLAQUE_CONTENT_GAP_COMPACT_DP = 4
private const val PLAQUE_CONTENT_GAP_NORMAL_DP = 6
private const val ICON_SIZE_COMPACT_DP = 15
private const val ICON_SIZE_NORMAL_DP = 18
private const val LABEL_FONT_SIZE_COMPACT_SP = 10
private const val LABEL_FONT_SIZE_NORMAL_SP = 11
private const val LABEL_TRACKING_EM = 0.08f
private const val PULSE_ALPHA_MIN = 0.72f
private const val PULSE_ALPHA_MAX = 1.0f
private const val PULSE_DURATION_MS = 1500

@Composable
fun MutatorIndicators(
    activeMutators: Set<DailyChallengeMutator>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    movesToSwap: Int = 0,
) {
    FlowRow(
        modifier = modifier.padding(CONTAINER_PADDING_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(ITEM_GAP_DP.dp),
        verticalArrangement = Arrangement.spacedBy(ITEM_GAP_DP.dp),
        maxItemsInEachRow = if (compact) 1 else Int.MAX_VALUE,
    ) {
        // Two side by side need the small size to fit one row of a 360dp phone.
        val isSmall = compact || activeMutators.size > 1
        activeMutators.forEach { mutator ->
            MutatorBadge(mutator = mutator, compact = isSmall, movesToSwap = movesToSwap)
        }
    }
}

@Composable
private fun MutatorBadge(
    mutator: DailyChallengeMutator,
    compact: Boolean,
    movesToSwap: Int,
) {
    val colors = PokerTheme.colors
    val shape = PokerTheme.shapes.medium
    val config = getMutatorConfig(mutator)
    // Read only inside the layer blocks below, so the pulse redraws the plaque without recomposing it.
    val alpha = rememberPulsingAlpha()
    val pulse = Modifier.graphicsLayer { this.alpha = alpha.value }
    val fillBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.mahoganySurface.copy(alpha = PLAQUE_TOP_SURFACE_ALPHA),
                    colors.mahoganyDark.copy(alpha = PLAQUE_BOTTOM_SURFACE_ALPHA),
                ),
        )
    val borderBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    config.color.copy(alpha = PLAQUE_ACCENT_BORDER_ALPHA),
                    colors.goldenYellow.copy(alpha = PLAQUE_BRASS_BORDER_ALPHA),
                ),
        )
    val champagne = colors.champagneGold

    Row(
        modifier =
            Modifier
                .shadow(elevation = PLAQUE_SHADOW_DP.dp, shape = shape)
                .clip(shape)
                .background(fillBrush)
                .drawBehind {
                    val specularPx = PLAQUE_SPECULAR_STROKE_DP.dp.toPx()
                    val margin = PLAQUE_SPECULAR_MARGIN_DP.dp.toPx()
                    if (size.width > margin * 2f) {
                        drawLine(
                            brush =
                                Brush.horizontalGradient(
                                    colors =
                                        listOf(
                                            Color.Transparent,
                                            champagne.copy(alpha = PLAQUE_SPECULAR_ALPHA),
                                            Color.Transparent,
                                        ),
                                ),
                            start = Offset(margin, specularPx),
                            end = Offset(size.width - margin, specularPx),
                            strokeWidth = specularPx,
                        )
                    }
                }.border(
                    width = PLAQUE_BORDER_WIDTH_DP.dp,
                    brush = borderBrush,
                    shape = shape,
                ).padding(
                    horizontal = if (compact) PLAQUE_H_PADDING_COMPACT_DP.dp else PLAQUE_H_PADDING_NORMAL_DP.dp,
                    vertical = if (compact) PLAQUE_V_PADDING_COMPACT_DP.dp else PLAQUE_V_PADDING_NORMAL_DP.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(
                if (compact) PLAQUE_CONTENT_GAP_COMPACT_DP.dp else PLAQUE_CONTENT_GAP_NORMAL_DP.dp,
            ),
    ) {
        Icon(
            imageVector = config.icon,
            contentDescription = null,
            tint = config.color,
            modifier = pulse.size(if (compact) ICON_SIZE_COMPACT_DP.dp else ICON_SIZE_NORMAL_DP.dp),
        )

        Text(
            text = stringResource(config.labelRes).uppercase(),
            style =
                PokerTheme.typography.labelSmall.copy(
                    fontFamily = PokerTheme.fonts.mono,
                    fontSize = if (compact) LABEL_FONT_SIZE_COMPACT_SP.sp else LABEL_FONT_SIZE_NORMAL_SP.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = LABEL_TRACKING_EM.em,
                ),
            color = colors.ivory,
            maxLines = 1,
            modifier = pulse,
        )

        Text(
            text =
                when (mutator) {
                    DailyChallengeMutator.BLACKOUT -> stringResource(Res.string.mutator_blackout_hint)
                    DailyChallengeMutator.MIRAGE -> stringResource(Res.string.mutator_mirage_hint, movesToSwap)
                },
            style =
                PokerTheme.typography.labelSmall.copy(
                    fontSize = if (compact) LABEL_FONT_SIZE_COMPACT_SP.sp else LABEL_FONT_SIZE_NORMAL_SP.sp,
                ),
            color = colors.sageLight,
            maxLines = 1,
        )
    }
}

@Composable
private fun rememberPulsingAlpha() =
    rememberInfiniteTransition(label = "mutator_glimmer").animateFloatOrStill(
        still = PULSE_ALPHA_MAX,
        initialValue = PULSE_ALPHA_MIN,
        targetValue = PULSE_ALPHA_MAX,
        animationSpec =
            infiniteRepeatable(
                animation = tween(PULSE_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "alpha",
    )

private data class MutatorConfig(
    val icon: ImageVector,
    val labelRes: StringResource,
    val color: Color,
)

@Composable
private fun getMutatorConfig(mutator: DailyChallengeMutator): MutatorConfig =
    when (mutator) {
        DailyChallengeMutator.BLACKOUT ->
            MutatorConfig(
                icon = AppIcons.VisibilityOff,
                labelRes = Res.string.mutator_blackout,
                color = PokerTheme.colors.alertRed,
            )
        DailyChallengeMutator.MIRAGE ->
            MutatorConfig(
                icon = AppIcons.SwapHoriz,
                labelRes = Res.string.mutator_mirage,
                color = PokerTheme.colors.softBlue,
            )
    }
