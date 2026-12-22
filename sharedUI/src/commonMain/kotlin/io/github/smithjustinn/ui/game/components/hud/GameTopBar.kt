package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.back_content_description
import io.github.smithjustinn.resources.combo_badge_format
import io.github.smithjustinn.resources.hud_heat_label
import io.github.smithjustinn.resources.hud_pot_label
import io.github.smithjustinn.resources.hud_score_label
import io.github.smithjustinn.resources.mute_all_content_description
import io.github.smithjustinn.resources.restart_content_description
import io.github.smithjustinn.resources.unmute_all_content_description
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.theme.animateFloatOrStill
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.BrassMedallionButton
import io.github.smithjustinn.ui.game.LocalTableOrigin
import io.github.smithjustinn.ui.game.components.timer.TimerDisplay
import io.github.smithjustinn.ui.game.components.timer.TimerFeedback
import io.github.smithjustinn.ui.game.components.timer.TimerLayout
import io.github.smithjustinn.ui.game.components.timer.TimerState
import io.github.smithjustinn.ui.game.positionInTable
import org.jetbrains.compose.resources.stringResource

@Composable
fun GameTopBar(
    state: GameTopBarState,
    onBackClick: () -> Unit,
    onRestartClick: () -> Unit,
    onMuteClick: () -> Unit,
    onScorePositioned: (Offset) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spacing = PokerTheme.spacing

    GlassDashboard(
        modifier =
            modifier
                .statusBarsPadding()
                .padding(horizontal = spacing.medium, vertical = spacing.small),
        isHeatMode = state.isHeatMode,
    ) {
        val isTimeAttack = state.mode == GameMode.TIME_ATTACK
        val infiniteTransition = rememberInfiniteTransition(label = "TopBar")

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (state.compact) spacing.extraSmall else ROW_GAP_DP.dp),
        ) {
            // Bolt: Every child takes flat, stable parameters, so only the timer recomposes each second
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                BackButton(onClick = onBackClick, compact = state.compact)

                HudStats(
                    state = state,
                    infiniteTransition = infiniteTransition,
                    onScorePositioned = onScorePositioned,
                    modifier = Modifier.weight(1f),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RIGHT_CLUSTER_GAP_DP.dp),
                ) {
                    MuteButton(
                        isAudioEnabled = state.isAudioEnabled,
                        onClick = onMuteClick,
                        compact = state.compact,
                    )

                    RestartButton(onClick = onRestartClick, compact = state.compact)
                }
            }

            if (isTimeAttack && state.maxTime > 0) {
                TimeProgressBar(
                    time = state.time,
                    maxTime = state.maxTime,
                    isLowTime = state.isLowTime,
                    infiniteTransition = infiniteTransition,
                )
            }
        }
    }
}

@Composable
private fun HudStats(
    state: GameTopBarState,
    infiniteTransition: InfiniteTransition,
    onScorePositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.padding(start = PokerTheme.spacing.extraSmall)) {
        // On a phone the stats share about 200dp, so they sit closer and use the denser numeral.
        val narrow = maxWidth < WIDE_STATS_MIN_WIDTH_DP.dp
        HudStatsRow(
            state = state,
            infiniteTransition = infiniteTransition,
            onScorePositioned = onScorePositioned,
            dense = state.compact || state.isHeatMode || narrow,
            // Four stats do not fit a phone; the combo pill below still shows the multiplier.
            showHeat = state.isHeatMode && !narrow,
            modifier = Modifier.shrinkToFitWidth(),
        )
    }
}

@Composable
private fun HudStatsRow(
    state: GameTopBarState,
    infiniteTransition: InfiniteTransition,
    onScorePositioned: (Offset) -> Unit,
    dense: Boolean,
    showHeat: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val tableOrigin = LocalTableOrigin.current
    val heatGlowShadow =
        remember(colors.goldenYellow) {
            Shadow(
                color = colors.goldenYellow.copy(alpha = HEAT_GLOW_ALPHA),
                offset = Offset.Zero,
                blurRadius = HEAT_GLOW_BLUR_PX,
            )
        }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (dense) STAT_GAP_DENSE_DP.dp else STAT_GAP_DP.dp),
    ) {
        TimerDisplay(
            infiniteTransition = infiniteTransition,
            state =
                TimerState(
                    time = state.time,
                    isLowTime = state.isLowTime,
                    isCriticalTime = state.isCriticalTime,
                ),
            feedback =
                TimerFeedback(
                    showTimeGain = state.showTimeGain,
                    timeGainAmount = state.timeGainAmount,
                    showTimeLoss = state.showTimeLoss,
                    timeLossAmount = state.timeLossAmount,
                    isMegaBonus = state.isMegaBonus,
                ),
            layout = if (dense) TimerLayout.COMPACT else TimerLayout.STANDARD,
        )

        if (!dense) {
            HudStatDivider()
        }

        HudStat(
            label = stringResource(Res.string.hud_pot_label),
            value = state.currentPot.toString(),
            dense = dense,
            valueColor = if (state.isHeatMode) colors.champagneGold else colors.goldenYellow,
            modifier =
                remember(onScorePositioned, tableOrigin) {
                    // Bolt: Prevent recreating Modifier.onGloballyPositioned on every recomposition
                    Modifier.onGloballyPositioned { coords ->
                        onScorePositioned(coords.positionInTable(tableOrigin))
                    }
                },
        )

        if (!dense) {
            HudStatDivider()
        }

        HudStat(
            label = stringResource(Res.string.hud_score_label),
            value = state.bankedScore.toString(),
            dense = dense,
            valueColor = colors.ivory,
        )

        if (showHeat) {
            if (!dense) {
                HudStatDivider()
            }

            HudStat(
                label = stringResource(Res.string.hud_heat_label),
                value = stringResource(Res.string.combo_badge_format, state.comboMultiplier),
                dense = dense,
                labelColor = colors.goldenYellow,
                valueColor = colors.champagneGold,
                valueShadow = heatGlowShadow,
            )
        }
    }
}

@Composable
private fun HudStatDivider(modifier: Modifier = Modifier) {
    val gold = PokerTheme.colors.goldenYellow
    val dividerBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    Color.Transparent,
                    gold.copy(alpha = DIVIDER_ALPHA),
                    gold.copy(alpha = DIVIDER_ALPHA),
                    Color.Transparent,
                ),
        )
    Box(
        modifier =
            modifier
                .width(1.dp)
                .height(DIVIDER_HEIGHT_DP.dp)
                .background(dividerBrush),
    )
}

/**
 * Scales the stats down together when they are wider than the space between the buttons, so a
 * five-digit score on a narrow phone shrinks instead of being clipped.
 */
private fun Modifier.shrinkToFitWidth(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val overflows = constraints.hasBoundedWidth && placeable.width > constraints.maxWidth
        val scale = if (overflows) constraints.maxWidth.toFloat() / placeable.width else 1f
        val width = if (overflows) constraints.maxWidth else placeable.width
        layout(width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0.5f)
            }
        }
    }

@Composable
private fun HudStat(
    label: String,
    value: String,
    dense: Boolean,
    modifier: Modifier = Modifier,
    labelColor: Color = PokerTheme.colors.sage,
    valueColor: Color = PokerTheme.colors.goldenYellow,
    valueShadow: Shadow? = null,
) {
    val numeralStyle = hudNumeralStyle(dense = dense)
    // Cleared, since iOS would read the label and then both texts again.
    Column(
        modifier =
            modifier.clearAndSetSemantics {
                contentDescription = "$label: $value"
            },
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        HudStatLabel(text = label, color = labelColor)
        Text(
            text = value,
            style = if (valueShadow != null) numeralStyle.copy(shadow = valueShadow) else numeralStyle,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HudIconButton(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val hapticsService = LocalAppGraph.current.hapticsService
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { Text(contentDesc) },
        state = rememberTooltipState(),
        // The tooltip's anchor is a nameless element of its own around the button; make them one.
        modifier =
            modifier.clearAndSetSemantics {
                contentDescription = contentDesc
                role = Role.Button
                onClick {
                    hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
                    onClick()
                    true
                }
            },
    ) {
        BrassMedallionButton(
            icon = icon,
            contentDescription = contentDesc,
            onClick = onClick,
            size = if (compact) BUTTON_SIZE_COMPACT_DP.dp else BUTTON_SIZE_DP.dp,
            iconSize = if (compact) ICON_SIZE_COMPACT_DP.dp else ICON_SIZE_DP.dp,
            tint = tint,
        )
    }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    HudIconButton(
        icon = AppIcons.ChevronLeft,
        contentDesc = stringResource(Res.string.back_content_description),
        tint = PokerTheme.colors.champagneGold,
        onClick = onClick,
        compact = compact,
        modifier = modifier,
    )
}

@Composable
private fun RestartButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    HudIconButton(
        icon = AppIcons.Restart,
        contentDesc = stringResource(Res.string.restart_content_description),
        tint = PokerTheme.colors.champagneGold,
        onClick = onClick,
        compact = compact,
        modifier = modifier,
    )
}

@Composable
private fun MuteButton(
    isAudioEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    HudIconButton(
        icon = if (isAudioEnabled) AppIcons.VolumeUp else AppIcons.VolumeOff,
        contentDesc =
            stringResource(
                if (isAudioEnabled) {
                    Res.string.mute_all_content_description
                } else {
                    Res.string.unmute_all_content_description
                },
            ),
        tint = if (isAudioEnabled) PokerTheme.colors.goldenYellow else PokerTheme.colors.alertRed,
        onClick = onClick,
        compact = compact,
        modifier = modifier,
    )
}

@Composable
private fun TimeProgressBar(
    time: Long,
    maxTime: Long,
    isLowTime: Boolean,
    infiniteTransition: InfiniteTransition,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val progressState =
        animateFloatAsState(
            targetValue = (time.toFloat() / maxTime.toFloat()).coerceIn(0f, 1f),
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "timeProgress",
        )
    val lowTimeBlendState =
        animateFloatAsState(
            targetValue = if (isLowTime) 1f else 0f,
            animationSpec = tween(durationMillis = LOW_TIME_BLEND_DURATION_MS),
            label = "lowTimeBlend",
        )
    val pulsingAlpha =
        if (isLowTime) {
            infiniteTransition.animateFloatOrStill(
                still = 1f,
                initialValue = 1f,
                targetValue = PULSE_MIN_ALPHA,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(PULSE_DURATION, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "pulseAlpha",
            )
        } else {
            null
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(PROGRESS_HEIGHT_DP.dp)
                .clip(CircleShape)
                .background(colors.feltGreenDark.copy(alpha = TRACK_BG_ALPHA))
                .border(
                    width = TRACK_RIM_WIDTH_DP.dp,
                    color = colors.goldenYellow.copy(alpha = TRACK_RIM_ALPHA),
                    shape = CircleShape,
                ),
    ) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = pulsingAlpha?.value ?: 1f }
                    .drawWithCache {
                        val brassFill =
                            Brush.horizontalGradient(
                                colors = listOf(colors.goldDeep, colors.goldenYellow, colors.champagneGold),
                            )
                        val rtl = layoutDirection == LayoutDirection.Rtl
                        onDrawBehind {
                            // Keep the layout fixed. Inset the drawing area so the gradient follows the fill.
                            val width = size.width * progressState.value.coerceIn(0f, 1f)
                            if (width <= 0f) return@onDrawBehind
                            val gap = size.width - width
                            val radius = CornerRadius(minOf(width, size.height) / 2f)
                            inset(left = if (rtl) gap else 0f, top = 0f, right = if (rtl) 0f else gap, bottom = 0f) {
                                drawRoundRect(brush = brassFill, cornerRadius = radius)
                                val blend = lowTimeBlendState.value
                                if (blend > 0f) {
                                    drawRoundRect(color = colors.tacticalRed, alpha = blend, cornerRadius = radius)
                                }
                            }
                        }
                    },
        )
    }
}

private const val ROW_GAP_DP = 10
private const val RIGHT_CLUSTER_GAP_DP = 6
private const val STAT_GAP_DP = 18
private const val STAT_GAP_DENSE_DP = 12
private const val WIDE_STATS_MIN_WIDTH_DP = 300
private const val DIVIDER_HEIGHT_DP = 30
private const val DIVIDER_ALPHA = 0.28f
private const val HEAT_GLOW_ALPHA = 0.55f
private const val HEAT_GLOW_BLUR_PX = 10f
private const val BUTTON_SIZE_DP = 38
private const val BUTTON_SIZE_COMPACT_DP = 34
private const val ICON_SIZE_DP = 19
private const val ICON_SIZE_COMPACT_DP = 17
private const val PROGRESS_HEIGHT_DP = 5
private const val TRACK_BG_ALPHA = 0.85f
private const val TRACK_RIM_WIDTH_DP = 0.75f
private const val TRACK_RIM_ALPHA = 0.22f
private const val LOW_TIME_BLEND_DURATION_MS = 300
private const val PULSE_MIN_ALPHA = 0.5f
private const val PULSE_DURATION = 800
