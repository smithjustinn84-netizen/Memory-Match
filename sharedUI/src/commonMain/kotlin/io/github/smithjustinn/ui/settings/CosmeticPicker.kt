package io.github.smithjustinn.ui.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.assets.AssetProvider

/**
 * A titled row of card-shaped swatches for the card backs or symbol styles the player owns.
 * The row scrolls sideways, because the number of owned items grows with shop purchases.
 */
@Composable
internal fun CosmeticPicker(
    title: String,
    options: List<CosmeticOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(PICKER_TITLE_GAP_DP.dp),
    ) {
        Text(
            text = title,
            style = PokerTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = PokerTheme.colors.ivory,
            modifier = Modifier.semantics { heading() },
        )

        LazyRow(
            modifier = Modifier.selectableGroup(),
            contentPadding = PaddingValues(vertical = ROW_VERTICAL_PADDING_DP.dp),
            horizontalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
        ) {
            items(options, key = { it.id }) { option ->
                CosmeticTile(option = option, onSelect = onSelect)
            }
        }
    }
}

@Composable
private fun CosmeticTile(
    option: CosmeticOption,
    onSelect: (String) -> Unit,
) {
    val colors = PokerTheme.colors
    val shape = PokerTheme.shapes.medium
    val selectionProgress =
        animateFloatAsState(
            targetValue = if (option.isSelected) 1f else 0f,
            animationSpec = tween(TILE_ANIM_DURATION_MS),
            label = "cosmeticTileSelection",
        )
    val borderWidth by animateDpAsState(
        targetValue =
            if (option.isSelected) {
                TILE_SELECTED_RING_WIDTH_DP.dp
            } else {
                TILE_UNSELECTED_RING_WIDTH_DP.dp
            },
        animationSpec = tween(TILE_ANIM_DURATION_MS),
        label = "cosmeticTileBorderWidth",
    )
    val recessedBayFill =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.feltGreenDark.copy(alpha = TILE_BAY_TOP_ALPHA),
                    colors.mahoganyDark.copy(alpha = TILE_BAY_BOTTOM_ALPHA),
                ),
        )
    val selectedBayFill =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.feltGreenTop.copy(alpha = TILE_SELECTED_TOP_ALPHA),
                    colors.feltGreenDark.copy(alpha = TILE_SELECTED_BOTTOM_ALPHA),
                ),
        )
    val borderBrush =
        if (option.isSelected) {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.champagneGold,
                        colors.goldenYellow,
                        colors.goldDeep,
                    ),
            )
        } else {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.goldenYellow.copy(alpha = TILE_UNSELECTED_BORDER_TOP_ALPHA),
                        colors.goldDeep.copy(alpha = TILE_UNSELECTED_BORDER_BOTTOM_ALPHA),
                    ),
            )
        }

    Column(
        modifier =
            Modifier
                .width(TILE_WIDTH_DP.dp)
                .clip(shape)
                .background(recessedBayFill)
                .drawBehind {
                    val recessShadowHeight = TILE_RECESS_SHADOW_DP.dp.toPx()
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                colors = listOf(colors.tableShadow, Color.Transparent),
                                startY = 0f,
                                endY = recessShadowHeight,
                            ),
                        size = Size(size.width, recessShadowHeight),
                    )
                    val selection = selectionProgress.value
                    if (selection > 0f) {
                        drawRect(brush = selectedBayFill, alpha = selection)
                        val glowCenter = Offset(size.width / 2f, size.height * TILE_GLOW_CENTER_Y_FACTOR)
                        val glowRadius = size.maxDimension * TILE_GLOW_RADIUS_FACTOR
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    colors =
                                        listOf(
                                            colors.goldenYellow.copy(alpha = TILE_GLOW_ALPHA * selection),
                                            Color.Transparent,
                                        ),
                                    center = glowCenter,
                                    radius = glowRadius,
                                ),
                            radius = glowRadius,
                            center = glowCenter,
                        )
                        val specularPx = TILE_SPECULAR_STROKE_DP.dp.toPx()
                        val specularMargin = TILE_SPECULAR_MARGIN_DP.dp.toPx()
                        if (size.width > specularMargin * 2f) {
                            drawLine(
                                brush =
                                    Brush.horizontalGradient(
                                        colors =
                                            listOf(
                                                Color.Transparent,
                                                colors.champagneGold.copy(alpha = TILE_SPECULAR_ALPHA * selection),
                                                Color.Transparent,
                                            ),
                                    ),
                                start = Offset(specularMargin, specularPx),
                                end = Offset(size.width - specularMargin, specularPx),
                                strokeWidth = specularPx,
                            )
                        }
                    }
                }.border(
                    width = borderWidth,
                    brush = borderBrush,
                    shape = shape,
                ).selectable(
                    selected = option.isSelected,
                    role = Role.RadioButton,
                    onClick = { if (!option.isSelected) onSelect(option.id) },
                ).semantics { contentDescription = option.name }
                .padding(vertical = PokerTheme.spacing.small, horizontal = PokerTheme.spacing.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TILE_LABEL_GAP_DP.dp),
    ) {
        // Drawn at double size and scaled down, so the card's corners and details keep their proportions.
        Box(
            modifier = Modifier.size(width = SWATCH_WIDTH_DP.dp, height = SWATCH_HEIGHT_DP.dp).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            AssetProvider.CardPreview(
                shopItemId = option.id,
                hexColor = option.hexColor,
                modifier =
                    Modifier
                        .requiredSize(
                            width = (SWATCH_WIDTH_DP * SWATCH_RENDER_SCALE).dp,
                            height = (SWATCH_HEIGHT_DP * SWATCH_RENDER_SCALE).dp,
                        ).graphicsLayer {
                            scaleX = 1f / SWATCH_RENDER_SCALE
                            scaleY = 1f / SWATCH_RENDER_SCALE
                        },
            )
        }

        Text(
            text = option.name,
            style = PokerTheme.typography.labelSmall,
            color = if (option.isSelected) colors.champagneGold else colors.ivory,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

private const val PICKER_TITLE_GAP_DP = 10
private const val ROW_VERTICAL_PADDING_DP = 2
private const val TILE_WIDTH_DP = 86
private const val TILE_ANIM_DURATION_MS = 220
private const val TILE_SELECTED_RING_WIDTH_DP = 1.5f
private const val TILE_UNSELECTED_RING_WIDTH_DP = 1f
private const val TILE_BAY_TOP_ALPHA = 0.86f
private const val TILE_BAY_BOTTOM_ALPHA = 0.94f
private const val TILE_SELECTED_TOP_ALPHA = 0.90f
private const val TILE_SELECTED_BOTTOM_ALPHA = 0.96f
private const val TILE_UNSELECTED_BORDER_TOP_ALPHA = 0.24f
private const val TILE_UNSELECTED_BORDER_BOTTOM_ALPHA = 0.14f
private const val TILE_RECESS_SHADOW_DP = 8
private const val TILE_GLOW_CENTER_Y_FACTOR = 0.42f
private const val TILE_GLOW_RADIUS_FACTOR = 0.72f
private const val TILE_GLOW_ALPHA = 0.24f
private const val TILE_SPECULAR_STROKE_DP = 1f
private const val TILE_SPECULAR_MARGIN_DP = 10
private const val TILE_SPECULAR_ALPHA = 0.55f
private const val TILE_LABEL_GAP_DP = 6
private const val SWATCH_WIDTH_DP = 44
private const val SWATCH_HEIGHT_DP = 62
private const val SWATCH_RENDER_SCALE = 2.5f
