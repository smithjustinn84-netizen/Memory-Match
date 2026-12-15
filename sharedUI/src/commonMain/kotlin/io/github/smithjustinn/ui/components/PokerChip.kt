package io.github.smithjustinn.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme

private const val ELEVATION_PRESSED = 2
private const val ELEVATION_SELECTED = 12
private const val ELEVATION_DEFAULT = 4
private const val GLOW_ALPHA_SELECTED = 0.28f
private const val GLOW_RADIUS_FACTOR = 0.85f

@Composable
fun PokerChip(
    text: String,
    contentColor: Color,
    isSelected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    chipSize: Dp = 60.dp,
    contentDescription: String? = null,
    accentColor: Color = PokerTheme.colors.cardStock,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val chipAnimations = rememberPokerChipAnimations(isSelected, interactionSource)
    val elevation = chipAnimations.elevation
    val scale = chipAnimations.scale
    val glowAlpha = chipAnimations.glowAlpha
    val tiltDeg = chipAnimations.tiltDeg

    val glowColor = PokerTheme.colors.goldenYellow

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        PokerChipContent(
            chipSize = chipSize,
            scale = scale,
            tiltDeg = tiltDeg,
            glowAlpha = glowAlpha,
            glowColor = glowColor,
            elevation = elevation,
            interactionSource = interactionSource,
            onClick = onClick,
            contentColor = contentColor,
            accentColor = accentColor,
            text = text,
            isSelected = isSelected,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun PokerChipContent(
    chipSize: Dp,
    scale: Float,
    tiltDeg: Float,
    glowAlpha: Float,
    glowColor: Color,
    elevation: Dp,
    interactionSource: MutableInteractionSource,
    onClick: (() -> Unit)?,
    contentColor: Color,
    accentColor: Color,
    text: String,
    isSelected: Boolean,
    contentDescription: String?,
) {
    val hapticsService = LocalAppGraph.current.hapticsService
    val selectableModifier =
        if (onClick != null) {
            Modifier.selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
                    onClick()
                },
                role = Role.RadioButton,
            )
        } else {
            Modifier
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(chipSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.drawBehind {
                    if (glowAlpha > 0f) {
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                                    center = center,
                                    radius = size.minDimension * GLOW_RADIUS_FACTOR,
                                ),
                            radius = size.minDimension * GLOW_RADIUS_FACTOR,
                        )
                    }
                }.shadow(elevation, CircleShape)
                .semantics {
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                }.then(selectableModifier),
    ) {
        ChipFace(
            contentColor = contentColor,
            accentColor = accentColor,
            // Only the face turns; the numeral stays upright.
            modifier = Modifier.matchParentSize().graphicsLayer { rotationZ = tiltDeg },
        )

        ChipValueText(
            text = text,
            color = accentColor,
        )
    }
}

@Composable
private fun ChipValueText(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        style =
            PokerTheme.typography.titleMedium.copy(
                fontFamily = PokerTheme.fonts.mono,
                fontSize = CHIP_VALUE_FONT_SP.sp,
                fontWeight = FontWeight.Bold,
            ),
        color = color,
    )
}

private const val CHIP_VALUE_FONT_SP = 17

@Composable
private fun rememberPokerChipAnimations(
    isSelected: Boolean,
    interactionSource: MutableInteractionSource,
): PokerChipAnimations {
    val isPressed by interactionSource.collectIsPressedAsState()

    val elevation by animateDpAsState(
        targetValue =
            when {
                isPressed -> ELEVATION_PRESSED.dp
                isSelected -> ELEVATION_SELECTED.dp
                else -> ELEVATION_DEFAULT.dp
            },
        label = "chipElevation",
    )

    val scale by animateFloatAsState(
        targetValue = if (isSelected) SCALE_SELECTED else SCALE_DEFAULT,
        label = "chipScale",
    )

    val glowAlpha by animateFloatAsState(
        targetValue = if (isSelected) GLOW_ALPHA_SELECTED else 0f,
        label = "chipGlowAlpha",
    )

    val tiltDeg by animateFloatAsState(
        targetValue = if (isSelected) SELECTED_TILT_DEG else 0f,
        label = "chipTilt",
    )

    return remember(elevation, scale, glowAlpha, tiltDeg) {
        PokerChipAnimations(elevation, scale, glowAlpha, tiltDeg)
    }
}

private data class PokerChipAnimations(
    val elevation: Dp,
    val scale: Float,
    val glowAlpha: Float,
    val tiltDeg: Float,
)

@Composable
internal fun ChipFace(
    contentColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val stock = PokerTheme.colors.cardStock
    val ink = PokerTheme.colors.ink
    Spacer(
        modifier.drawWithCache {
            val radius = size.minDimension / 2
            val disc = radius * 0.72f
            val bevel =
                Brush.linearGradient(
                    listOf(stock.copy(alpha = 0.52f), Color.Transparent, ink.copy(alpha = 0.65f)),
                )
            val enamel =
                Brush.verticalGradient(
                    listOf(lerp(contentColor, ink, 0.44f), contentColor, lerp(contentColor, stock, 0.16f)),
                )
            val insert =
                Path().apply {
                    val x = size.width / 2
                    moveTo(x, radius * 0.07f)
                    lineTo(x + radius * 0.065f, radius * 0.15f)
                    lineTo(x, radius * 0.23f)
                    lineTo(x - radius * 0.065f, radius * 0.15f)
                    close()
                }
            val step = 360f / CHIP_INSERTS
            val stroke = Stroke(radius * 0.028f)
            val edge = Stroke(radius * 0.09f)
            onDrawBehind {
                drawCircle(contentColor)
                repeat(CHIP_INSERTS) { index ->
                    rotate(index * step) {
                        // Twin ivory inserts flank each small lozenge in the clay rim.
                        drawArc(stock, -106f, 8f, useCenter = true)
                        drawArc(stock, -82f, 8f, useCenter = true)
                        drawPath(insert, accentColor)
                    }
                }
                drawCircle(bevel)
                drawCircle(bevel, radius * 0.95f, style = edge)
                drawCircle(ink.copy(alpha = 0.6f), disc + radius * 0.025f)
                drawCircle(enamel, disc)
                drawCircle(accentColor, disc, style = stroke)
                drawCircle(accentColor, radius * 0.61f, alpha = 0.55f, style = stroke)
            }
        },
    )
}

private const val CHIP_INSERTS = 8
private const val SCALE_SELECTED = 1.06f
private const val SCALE_DEFAULT = 0.96f
private const val SELECTED_TILT_DEG = 6f
