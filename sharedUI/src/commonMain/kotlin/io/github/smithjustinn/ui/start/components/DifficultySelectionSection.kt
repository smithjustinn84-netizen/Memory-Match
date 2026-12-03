package io.github.smithjustinn.ui.start.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.pairs_format
import io.github.smithjustinn.resources.resume_game
import io.github.smithjustinn.resources.select_difficulty
import io.github.smithjustinn.resources.start
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.ChipBlue
import io.github.smithjustinn.theme.ChipGreen
import io.github.smithjustinn.theme.Ink
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.components.PokerChip
import io.github.smithjustinn.ui.start.DifficultyState
import io.github.smithjustinn.ui.start.displayNameRes
import io.github.smithjustinn.ui.stats.components.ModeSelector
import org.jetbrains.compose.resources.stringResource

private const val SECTION_LETTER_SPACING_EM = 0.08f
private const val SUMMARY_SEPARATOR = " \u00B7 "
private const val TRAY_SURFACE_ALPHA = 0.66f
private const val TRAY_TOP_BORDER_ALPHA = 0.34f
private const val TRAY_MID_BORDER_ALPHA = 0.16f
private const val TRAY_BOTTOM_BORDER_ALPHA = 0.08f
private const val TRAY_BORDER_WIDTH_DP = 1f
private const val TRAY_DIVIDER_ALPHA = 0.12f
private const val TRAY_DIVIDER_HEIGHT_DP = 1f
private const val TILE_FILL_ALPHA = 0.65f
private const val TILE_UNSELECTED_FILL_ALPHA = 0.18f
private const val TILE_RING_WIDTH_DP = 1.5f
private const val TILE_BOTTOM_PADDING_DP = 10
private const val TILE_COMPACT_PADDING_DP = 6
private const val TILE_COLOR_ANIM_MS = 220
private const val COMPACT_TRAY_VERTICAL_PADDING_DP = 12
private const val COMPACT_CONTENT_SPACING_DP = 12
private const val ROW_REVEAL_OFFSET_DP = 18
private const val ROW_INDEX_DIFFICULTY = 0
private const val ROW_INDEX_MODE = 1
private const val ROW_INDEX_ACTIONS = 2
private const val PAIRS_EASY = 6
private const val PAIRS_MEDIUM = 8
private const val PAIRS_HARD = 10
private const val COMPACT_CHIP_SIZE_DP = 46
private const val DEFAULT_CHIP_SIZE_DP = 58

/**
 * Callbacks for [DifficultySelectionSection].
 */
data class StartSetupCallbacks(
    val onDifficultySelected: (DifficultyLevel) -> Unit,
    val onModeSelected: (GameMode) -> Unit,
    val onStartGame: () -> Unit,
    val onResumeGame: () -> Unit,
)

/**
 * Card Room setup rail tray framing difficulty chips, mode selector, and Play / Resume actions.
 *
 * Reads [rowRevealProvider] inside `graphicsLayer` so the staggered entrance cascade never
 * recomposes the tray or its chips.
 */
@Composable
fun DifficultySelectionSection(
    state: DifficultyState,
    callbacks: StartSetupCallbacks,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    rowRevealProvider: (Int) -> Float = { 1f },
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val trayShape = PokerTheme.shapes.large
    val borderBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.goldenYellow.copy(alpha = TRAY_TOP_BORDER_ALPHA),
                    colors.goldenYellow.copy(alpha = TRAY_MID_BORDER_ALPHA),
                    colors.goldenYellow.copy(alpha = TRAY_BOTTOM_BORDER_ALPHA),
                ),
        )
    val contentSpacing = if (compact) COMPACT_CONTENT_SPACING_DP.dp else spacing.large
    val horizontalPadding = if (compact) spacing.medium else spacing.large
    val verticalPadding = if (compact) COMPACT_TRAY_VERTICAL_PADDING_DP.dp else spacing.large

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(trayShape)
                .background(colors.hudBackground.copy(alpha = TRAY_SURFACE_ALPHA))
                .border(width = TRAY_BORDER_WIDTH_DP.dp, brush = borderBrush, shape = trayShape)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
        ) {
            DifficultySelector(
                state = state,
                compact = compact,
                onDifficultySelected = callbacks.onDifficultySelected,
                modifier = Modifier.staggeredReveal(ROW_INDEX_DIFFICULTY, rowRevealProvider),
            )

            TrayHairlineDivider(
                modifier = Modifier.staggeredReveal(ROW_INDEX_MODE, rowRevealProvider),
            )

            ModeSelector(
                selectedMode = state.selectedMode,
                onModeSelected = callbacks.onModeSelected,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .staggeredReveal(ROW_INDEX_MODE, rowRevealProvider),
            )

            PrimaryActionButtons(
                state = state,
                onStartGame = callbacks.onStartGame,
                onResumeGame = callbacks.onResumeGame,
                modifier = Modifier.staggeredReveal(ROW_INDEX_ACTIONS, rowRevealProvider),
            )
        }
    }
}

private fun Modifier.staggeredReveal(
    rowIndex: Int,
    rowRevealProvider: (Int) -> Float,
): Modifier =
    this.graphicsLayer {
        val reveal = rowRevealProvider(rowIndex).coerceIn(0f, 1f)
        alpha = reveal
        translationY = (1f - reveal) * ROW_REVEAL_OFFSET_DP.dp.toPx()
    }

@Composable
private fun TrayHairlineDivider(modifier: Modifier = Modifier) {
    val gold = PokerTheme.colors.goldenYellow
    val dividerBrush =
        Brush.horizontalGradient(
            colors =
                listOf(
                    Color.Transparent,
                    gold.copy(alpha = TRAY_DIVIDER_ALPHA),
                    gold.copy(alpha = TRAY_DIVIDER_ALPHA),
                    Color.Transparent,
                ),
        )
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(TRAY_DIVIDER_HEIGHT_DP.dp)
                .background(dividerBrush),
    )
}

@Composable
private fun DifficultySelector(
    state: DifficultyState,
    compact: Boolean,
    onDifficultySelected: (DifficultyLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.select_difficulty).uppercase(),
                style = PokerTheme.typography.labelMedium.copy(letterSpacing = SECTION_LETTER_SPACING_EM.em),
                color = PokerTheme.colors.sage,
            )

            val selected = state.selectedDifficulty
            Text(
                text =
                    stringResource(selected.type.displayNameRes) +
                        SUMMARY_SEPARATOR +
                        stringResource(Res.string.pairs_format, selected.pairs),
                style = PokerTheme.typography.labelLarge,
                color = PokerTheme.colors.ivory,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
        ) {
            state.difficulties.forEach { level ->
                DifficultyItem(
                    level = level,
                    isSelected = state.selectedDifficulty == level,
                    compact = compact,
                    onSelected = onDifficultySelected,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun DifficultyItem(
    level: DifficultyLevel,
    isSelected: Boolean,
    compact: Boolean,
    onSelected: (DifficultyLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val chipColor =
        when (level.pairs) {
            PAIRS_EASY -> ChipBlue
            PAIRS_MEDIUM -> colors.tacticalRed
            PAIRS_HARD -> ChipGreen
            else -> Ink
        }
    val tileShape = PokerTheme.shapes.medium
    val chipSize = if (compact) COMPACT_CHIP_SIZE_DP.dp else DEFAULT_CHIP_SIZE_DP.dp

    val tileBackground by animateColorAsState(
        targetValue =
            if (isSelected) {
                colors.oakWood.copy(alpha = TILE_FILL_ALPHA)
            } else {
                colors.oakWood.copy(alpha = TILE_UNSELECTED_FILL_ALPHA)
            },
        animationSpec = tween(TILE_COLOR_ANIM_MS),
        label = "difficultyTileBg",
    )
    val tileBorder by animateColorAsState(
        targetValue = if (isSelected) colors.goldenYellow else Color.Transparent,
        animationSpec = tween(TILE_COLOR_ANIM_MS),
        label = "difficultyTileBorder",
    )

    val hapticsService = LocalAppGraph.current.hapticsService
    val tileTopPadding = if (compact) TILE_COMPACT_PADDING_DP.dp else PokerTheme.spacing.small
    val tileBottomPadding = if (compact) TILE_COMPACT_PADDING_DP.dp else TILE_BOTTOM_PADDING_DP.dp
    val tileSpacing = if (compact) PokerTheme.spacing.extraSmall else PokerTheme.spacing.small
    val difficultyName = stringResource(level.type.displayNameRes)
    val pairsDescription = stringResource(Res.string.pairs_format, level.pairs)
    val description = "$pairsDescription, $difficultyName"

    Column(
        modifier =
            modifier
                .clip(tileShape)
                .background(tileBackground)
                .border(
                    width = TILE_RING_WIDTH_DP.dp,
                    color = tileBorder,
                    shape = tileShape,
                ).selectable(
                    selected = isSelected,
                    onClick = {
                        hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
                        onSelected(level)
                    },
                    role = Role.RadioButton,
                ).semantics { contentDescription = description }
                .padding(top = tileTopPadding, bottom = tileBottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(tileSpacing),
    ) {
        PokerChip(
            text = level.pairs.toString(),
            contentColor = chipColor,
            isSelected = isSelected,
            chipSize = chipSize,
            onClick = null,
            modifier = Modifier.clearAndSetSemantics { },
        )

        Text(
            text = difficultyName,
            style = PokerTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = PokerTheme.spacing.extraSmall).clearAndSetSemantics { },
            color = if (isSelected) colors.ivory else colors.sageLight,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun PrimaryActionButtons(
    state: DifficultyState,
    onStartGame: () -> Unit,
    onResumeGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (state.hasSavedGame) {
            PokerButton(
                text = stringResource(Res.string.resume_game),
                onClick = onResumeGame,
                modifier = Modifier.fillMaxWidth(),
                isPrimary = true,
            )

            PokerButton(
                text = stringResource(Res.string.start),
                onClick = onStartGame,
                modifier = Modifier.fillMaxWidth(),
                isPrimary = false,
            )
        } else {
            PokerButton(
                text = stringResource(Res.string.start),
                onClick = onStartGame,
                modifier = Modifier.fillMaxWidth(),
                isPrimary = true,
            )
        }
    }
}
