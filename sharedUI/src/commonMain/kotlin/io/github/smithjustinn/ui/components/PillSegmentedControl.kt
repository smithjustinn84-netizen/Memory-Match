package io.github.smithjustinn.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme

@Composable
fun <T> PillSegmentedControl(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    labelProvider: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = items.indexOf(selectedItem)
    val shape = RoundedCornerShape(TRACK_RADIUS_DP.dp)
    val indicatorShape = RoundedCornerShape(INDICATOR_RADIUS_DP.dp)
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing

    BoxWithConstraints(
        modifier =
            modifier
                .height(TRACK_HEIGHT_DP.dp)
                .clip(shape)
                .background(colors.pillUnselected)
                .drawBehind {
                    // Subtle top recess shadow inside the brass-trimmed track well.
                    val shadowHeight = TRACK_INNER_SHADOW_DP.dp.toPx()
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = TRACK_INNER_SHADOW_ALPHA), Color.Transparent),
                                startY = 0f,
                                endY = shadowHeight,
                            ),
                        size = Size(size.width, shadowHeight),
                    )
                }.border(1.dp, colors.goldenYellow.copy(alpha = TRACK_BORDER_ALPHA), shape)
                .padding(spacing.extraSmall),
    ) {
        val itemWidth = maxWidth / items.size

        // Kept as a State and read during placement, so the slide never recomposes the control.
        val indicatorOffset =
            animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                label = "indicatorOffset",
            )

        SegmentIndicator(
            itemWidth = itemWidth,
            offset = { indicatorOffset.value },
            shape = indicatorShape,
            color = colors.pillSelected,
        )

        SegmentLabels(
            items = items,
            selectedItem = selectedItem,
            itemWidth = itemWidth,
            onItemSelected = onItemSelected,
            labelProvider = labelProvider,
        )
    }
}

@Composable
private fun SegmentIndicator(
    itemWidth: Dp,
    offset: () -> Dp,
    shape: RoundedCornerShape,
    color: Color,
) {
    Box(
        modifier =
            Modifier
                .width(itemWidth)
                .fillMaxHeight()
                .offset { IntOffset(offset().roundToPx(), 0) }
                .shadow(elevation = INDICATOR_ELEVATION_DP.dp, shape = shape)
                .clip(shape)
                .background(color)
                .drawBehind {
                    val strokePx = INDICATOR_SPECULAR_DP.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = INDICATOR_SPECULAR_ALPHA),
                        start = Offset(0f, strokePx / 2f),
                        end = Offset(size.width, strokePx / 2f),
                        strokeWidth = strokePx,
                    )
                },
    )
}

@Composable
private fun <T> SegmentLabels(
    items: List<T>,
    selectedItem: T,
    itemWidth: Dp,
    onItemSelected: (T) -> Unit,
    labelProvider: @Composable (T) -> String,
) {
    val hapticsService = LocalAppGraph.current.hapticsService
    val colors = PokerTheme.colors

    Row(modifier = Modifier.fillMaxSize().selectableGroup()) {
        items.forEach { item ->
            val isSelected = item == selectedItem
            Box(
                modifier =
                    Modifier
                        .width(itemWidth)
                        .fillMaxHeight()
                        .selectable(
                            selected = isSelected,
                            onClick = {
                                if (!isSelected) {
                                    hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
                                    onItemSelected(item)
                                }
                            },
                            role = Role.RadioButton,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelProvider(item),
                    style = PokerTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) colors.ink else colors.sageLight,
                    textAlign = TextAlign.Center,
                    // Shrinks rather than losing its second word when the system text is large.
                    maxLines = 1,
                    autoSize =
                        TextAutoSize.StepBased(
                            minFontSize = LABEL_MIN_SP.sp,
                            maxFontSize = PokerTheme.typography.labelLarge.fontSize,
                        ),
                )
            }
        }
    }
}

private const val LABEL_MIN_SP = 8
private const val TRACK_HEIGHT_DP = 48
private const val TRACK_RADIUS_DP = 14
private const val INDICATOR_RADIUS_DP = 10
private const val TRACK_BORDER_ALPHA = 0.28f
private const val TRACK_INNER_SHADOW_DP = 10
private const val TRACK_INNER_SHADOW_ALPHA = 0.34f
private const val INDICATOR_ELEVATION_DP = 3
private const val INDICATOR_SPECULAR_DP = 1
private const val INDICATOR_SPECULAR_ALPHA = 0.65f
