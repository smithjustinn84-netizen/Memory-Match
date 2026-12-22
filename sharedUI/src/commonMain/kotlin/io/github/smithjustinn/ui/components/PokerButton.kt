package io.github.smithjustinn.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.extensions.pokerClickable
import kotlin.math.PI
import kotlin.math.sin

private const val SECONDARY_PRESS_SCALE_TARGET = 0.95f
private const val PRIMARY_PRESS_SCALE_TARGET = 0.985f
private const val ICON_SIZE_DP = 20
private const val ICON_SPACING_DP = 8
private const val BUTTON_HEIGHT_DP = 56
private const val PRIMARY_LIP_REST_DP = 5f
private const val PRIMARY_LIP_PRESSED_DP = 2f
private const val PRIMARY_PRESS_DEPRESS_DP = 3f
private const val PRIMARY_RADIUS_DP = 14
private const val PRIMARY_BEVEL_ALPHA = 0.75f
private const val SECONDARY_BORDER_ALPHA = 0.55f
private const val DISABLED_ALPHA = 0.5f
private const val SHEEN_CYCLE_DURATION_MS = 4200
private const val SHEEN_SWEEP_DURATION_MS = 1176
private const val SHEEN_PEAK_ALPHA = 0.28f
private const val SHEEN_BAND_HALF_WIDTH_FACTOR = 0.24f
private const val SHEEN_SKEW_FACTOR = 0.45f
private const val SHEEN_TRAVEL_PADDING = 0.35f

@Composable
fun PokerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    containerColor: Color = PokerTheme.colors.raisedSurface,
    contentColor: Color = PokerTheme.colors.goldenYellow,
    isPrimary: Boolean = false,
    showSheen: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgressState =
        animateFloatAsState(
            targetValue = if (isPressed) 1f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "pressProgress",
        )
    val sheenState = if (showSheen && enabled && !PokerTheme.isMotionReduced) rememberSheenProgress() else null

    val colors = PokerTheme.colors
    val buttonColors = rememberPokerButtonColors(isPrimary, containerColor, contentColor, enabled)
    val shape = PokerTheme.shapes.medium
    val border = rememberPokerButtonBorder(isPrimary, buttonColors.content, colors.champagneGold)
    val primaryBrush = rememberPrimaryBrassBrush(enabled)
    val isActivePrimary = isPrimary && enabled

    Box(
        modifier =
            modifier
                .height(BUTTON_HEIGHT_DP.dp)
                .pokerButtonPressEffect(
                    isActivePrimary = isActivePrimary,
                    pressProgressState = pressProgressState,
                    lipColor = colors.bronzeShadow,
                ).clip(shape)
                .pokerButtonSurface(
                    isPrimary = isPrimary,
                    enabled = enabled,
                    primaryBrush = primaryBrush,
                    containerColor = buttonColors.container,
                    border = border,
                    shape = shape,
                    sheenState = sheenState,
                    sheenColor = colors.champagneGold,
                ).pokerClickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    onClick = onClick,
                    role = Role.Button,
                    hapticType = if (isPrimary) HapticFeedbackType.HEAVY else HapticFeedbackType.LIGHT,
                ).padding(horizontal = PokerTheme.spacing.medium),
        contentAlignment = Alignment.Center,
    ) {
        ButtonContent(
            text = text,
            leadingIcon = leadingIcon,
            contentColor = buttonColors.content,
        )
    }
}

private fun Modifier.pokerButtonPressEffect(
    isActivePrimary: Boolean,
    pressProgressState: State<Float>,
    lipColor: Color,
): Modifier {
    val paddingMod = if (isActivePrimary) Modifier.padding(bottom = PRIMARY_LIP_REST_DP.dp) else Modifier
    val lipMod =
        if (isActivePrimary) {
            // Tactile stamped-brass 3D bronze lip that compresses as the button depresses.
            Modifier.drawBehind {
                val lipPx = lerp(PRIMARY_LIP_REST_DP, PRIMARY_LIP_PRESSED_DP, pressProgressState.value).dp.toPx()
                drawRoundRect(
                    color = lipColor,
                    topLeft = Offset(0f, lipPx),
                    size = size,
                    cornerRadius = CornerRadius(PRIMARY_RADIUS_DP.dp.toPx()),
                )
            }
        } else {
            Modifier
        }
    return this
        .then(paddingMod)
        .graphicsLayer {
            val press = pressProgressState.value
            val scaleTarget = if (isActivePrimary) PRIMARY_PRESS_SCALE_TARGET else SECONDARY_PRESS_SCALE_TARGET
            val scale = lerp(1f, scaleTarget, press)
            scaleX = scale
            scaleY = scale
            if (isActivePrimary) {
                translationY = press * PRIMARY_PRESS_DEPRESS_DP.dp.toPx()
            }
        }.then(lipMod)
}

private fun Modifier.pokerButtonSurface(
    isPrimary: Boolean,
    enabled: Boolean,
    primaryBrush: Brush,
    containerColor: Color,
    border: BorderStroke,
    shape: Shape,
    sheenState: State<Float>?,
    sheenColor: Color,
): Modifier {
    val bgMod = if (isPrimary) Modifier.background(primaryBrush) else Modifier.background(containerColor)
    val borderMod = if (enabled) Modifier.border(border, shape) else Modifier
    val sheenMod = if (sheenState != null) Modifier.brassSheen(sheenState, sheenColor) else Modifier
    return this.then(bgMod).then(borderMod).then(sheenMod)
}

@Composable
private fun rememberSheenProgress(): State<Float> {
    val transition = rememberInfiniteTransition(label = "pokerButtonSheen")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                // The sweep takes the first part of the cycle; the value then holds at 1, so nothing
                // is redrawn while the sheen is off the button.
                animation =
                    keyframes {
                        durationMillis = SHEEN_CYCLE_DURATION_MS
                        0f at 0 using LinearEasing
                        1f at SHEEN_SWEEP_DURATION_MS
                    },
                repeatMode = RepeatMode.Restart,
            ),
        label = "sheenSweep",
    )
}

private fun Modifier.brassSheen(
    progressState: State<Float>,
    sheenColor: Color,
): Modifier =
    drawWithContent {
        drawContent()
        val sweep = progressState.value
        if (sweep > 0f && sweep < 1f) {
            val alpha = sin(PI.toFloat() * sweep) * SHEEN_PEAK_ALPHA
            if (alpha > 0f) {
                val travel = lerp(-SHEEN_TRAVEL_PADDING, 1f + SHEEN_TRAVEL_PADDING, sweep)
                val centerX = size.width * travel
                val bandHalfWidth = size.width * SHEEN_BAND_HALF_WIDTH_FACTOR
                val skew = size.height * SHEEN_SKEW_FACTOR
                val brush =
                    Brush.linearGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                sheenColor.copy(alpha = alpha),
                                Color.Transparent,
                            ),
                        start = Offset(centerX - bandHalfWidth, 0f),
                        end = Offset(centerX + bandHalfWidth - skew, size.height),
                    )
                drawRect(brush = brush)
            }
        }
    }

@Composable
private fun rememberPrimaryBrassBrush(enabled: Boolean): Brush {
    val colors = PokerTheme.colors
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    return Brush.verticalGradient(
        colors =
            listOf(
                colors.champagneGold.copy(alpha = alpha),
                colors.goldenYellow.copy(alpha = alpha),
                colors.goldDeep.copy(alpha = alpha),
            ),
    )
}

private data class PokerButtonColors(
    val container: Color,
    val content: Color,
)

@Composable
private fun rememberPokerButtonColors(
    isPrimary: Boolean,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
): PokerButtonColors {
    val container = if (isPrimary) PokerTheme.colors.goldenYellow else containerColor
    val content = if (isPrimary) PokerTheme.colors.onGold else contentColor

    return if (enabled) {
        PokerButtonColors(container, content)
    } else {
        PokerButtonColors(container.copy(alpha = DISABLED_ALPHA), content.copy(alpha = DISABLED_ALPHA))
    }
}

@Composable
private fun rememberPokerButtonBorder(
    isPrimary: Boolean,
    contentColor: Color,
    bevelColor: Color,
): BorderStroke =
    if (isPrimary) {
        BorderStroke(1.dp, bevelColor.copy(alpha = PRIMARY_BEVEL_ALPHA))
    } else {
        BorderStroke(1.dp, contentColor.copy(alpha = SECONDARY_BORDER_ALPHA))
    }

@Composable
private fun ButtonContent(
    text: String,
    leadingIcon: ImageVector?,
    contentColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(ICON_SIZE_DP.dp),
            )
            Spacer(modifier = Modifier.width(ICON_SPACING_DP.dp))
        }

        Text(
            text = text,
            style =
                PokerTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}
