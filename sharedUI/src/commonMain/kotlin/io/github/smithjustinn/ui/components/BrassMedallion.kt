package io.github.smithjustinn.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.extensions.pokerClickable

private const val DEFAULT_MEDALLION_SIZE_DP = 44
private const val DEFAULT_MEDALLION_ICON_SIZE_DP = 22
private const val MEDALLION_BORDER_WIDTH_DP = 1.5f
private const val MEDALLION_TOP_BORDER_ALPHA = 0.55f
private const val MEDALLION_BOTTOM_BORDER_ALPHA = 0.35f
private const val MEDALLION_SPECULAR_ALPHA = 0.52f
private const val MEDALLION_SPECULAR_STROKE_DP = 1f
private const val MEDALLION_SPECULAR_FADE_STOP = 0.45f
private const val MEDALLION_SHADOW_DP = 4
private const val MEDALLION_PRESS_SCALE = 0.93f
private const val MEDALLION_DISABLED_ALPHA = 0.5f

/**
 * Vertical beveled brass [BorderStroke] shared by Speakeasy Card Parlor medallions and pills.
 * Reads from [PokerTheme.colors], so Heat Mode shifts the brass rim to ember gold automatically.
 */
@Composable
fun brassMedallionBorder(borderWidth: Dp = MEDALLION_BORDER_WIDTH_DP.dp): BorderStroke {
    val colors = PokerTheme.colors
    return BorderStroke(
        width = borderWidth,
        brush =
            Brush.verticalGradient(
                listOf(
                    colors.goldenYellow.copy(alpha = MEDALLION_TOP_BORDER_ALPHA),
                    colors.goldDeep.copy(alpha = MEDALLION_BOTTOM_BORDER_ALPHA),
                ),
            ),
    )
}

/**
 * Beveled brass-rimmed chrome container used for circular icon medallions and pill badges across
 * the Lobby and Game screens.
 *
 * Features a felt-to-dark gradient fill, 1.5dp vertical brass gradient border, top champagne
 * specular rim highlight, drop shadow, spring press scale, and `LIGHT` haptic feedback.
 */
@Composable
fun BeveledBrassChrome(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    soundEffect: AudioService.SoundEffect? = null,
    content: @Composable () -> Unit,
) {
    val colors = PokerTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale =
        animateFloatAsState(
            targetValue = if (isPressed && enabled) MEDALLION_PRESS_SCALE else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "medallionPressScale",
        )
    val fillBrush =
        Brush.linearGradient(
            colors = listOf(colors.feltGreenTop, colors.feltGreenDark),
        )
    val border = brassMedallionBorder()
    val champagne = colors.champagneGold

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .graphicsLayer {
                    val scale = pressScale.value
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else MEDALLION_DISABLED_ALPHA
                }.shadow(elevation = MEDALLION_SHADOW_DP.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(fillBrush)
                .drawBehind {
                    // A highlight that follows the upper rim just inside the border, so it shows on
                    // round medallions as well as on pills.
                    val strokePx = MEDALLION_SPECULAR_STROKE_DP.dp.toPx()
                    val inset = MEDALLION_BORDER_WIDTH_DP.dp.toPx() + strokePx / 2f
                    val rimHeight = (size.height - inset * 2f).coerceAtLeast(0f)
                    val rimWidth = (size.width - inset * 2f).coerceAtLeast(0f)
                    if (rimHeight > 0f && rimWidth > 0f) {
                        drawRoundRect(
                            brush =
                                Brush.verticalGradient(
                                    0f to champagne.copy(alpha = MEDALLION_SPECULAR_ALPHA),
                                    MEDALLION_SPECULAR_FADE_STOP to Color.Transparent,
                                ),
                            topLeft = Offset(inset, inset),
                            size = Size(rimWidth, rimHeight),
                            cornerRadius = CornerRadius(rimHeight / 2f),
                            style = Stroke(width = strokePx),
                        )
                    }
                }.border(border = border, shape = CircleShape)
                // The theme's indication, so keyboard focus and hover are visible, not only presses.
                .pokerClickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    role = Role.Button,
                    hapticType = HapticFeedbackType.LIGHT,
                    soundEffect = soundEffect,
                    onClick = onClick,
                ).semantics(mergeDescendants = true) {
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                    role = Role.Button
                },
    ) {
        content()
    }
}

/**
 * Circular beveled brass hardware button displaying a single [icon].
 */
@Composable
fun BrassMedallionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = DEFAULT_MEDALLION_SIZE_DP.dp,
    iconSize: Dp = DEFAULT_MEDALLION_ICON_SIZE_DP.dp,
    tint: Color = PokerTheme.colors.goldenYellow,
    enabled: Boolean = true,
    soundEffect: AudioService.SoundEffect? = null,
) {
    BrassMedallionButton(
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        size = size,
        enabled = enabled,
        soundEffect = soundEffect,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Circular beveled brass hardware button with custom [content] (e.g. animated toggles or badges).
 */
@Composable
fun BrassMedallionButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = DEFAULT_MEDALLION_SIZE_DP.dp,
    enabled: Boolean = true,
    soundEffect: AudioService.SoundEffect? = null,
    content: @Composable () -> Unit,
) {
    BeveledBrassChrome(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        enabled = enabled,
        soundEffect = soundEffect,
        content = content,
    )
}

/**
 * Pill-shaped beveled brass hardware control with fixed [height] (e.g. shop/wallet pill).
 */
@Composable
fun BrassMedallionPill(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    height: Dp = DEFAULT_MEDALLION_SIZE_DP.dp,
    enabled: Boolean = true,
    soundEffect: AudioService.SoundEffect? = null,
    content: @Composable () -> Unit,
) {
    BeveledBrassChrome(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier.height(height),
        enabled = enabled,
        soundEffect = soundEffect,
        content = content,
    )
}
