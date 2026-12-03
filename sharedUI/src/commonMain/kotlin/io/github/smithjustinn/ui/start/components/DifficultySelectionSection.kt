package io.github.smithjustinn.ui.start.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.lobby_saved_game_summary_format
import io.github.smithjustinn.resources.mode_daily_challenge_caps
import io.github.smithjustinn.resources.mode_hint_daily_challenge
import io.github.smithjustinn.resources.mode_hint_time_attack
import io.github.smithjustinn.resources.mode_time_attack_caps
import io.github.smithjustinn.resources.pairs_format
import io.github.smithjustinn.resources.resume_game
import io.github.smithjustinn.resources.select_difficulty
import io.github.smithjustinn.resources.start
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.components.PokerChip
import io.github.smithjustinn.ui.start.DifficultyState
import io.github.smithjustinn.ui.start.displayNameRes
import io.github.smithjustinn.ui.stats.components.ModeSelector
import org.jetbrains.compose.resources.stringResource

private const val SECTION_LETTER_SPACING_EM = 0.12f
private const val SUMMARY_MIN_FONT_SP = 10
private const val SUMMARY_FONT_STEP_SP = 0.5f
private const val SUMMARY_SEPARATOR = " · "
private const val TRAY_INNER_INSET_DP = 4f
private const val TRAY_INNER_RADIUS_DP = 16f
private const val TRAY_INNER_STROKE_DP = 0.75f
private const val TRAY_INNER_BORDER_ALPHA = 0.16f
private const val TRAY_SPECULAR_STROKE_DP = 1f
private const val TRAY_SPECULAR_ALPHA = 0.26f
private const val TRAY_TOP_SURFACE_ALPHA = 0.96f
private const val TRAY_BOTTOM_SURFACE_ALPHA = 0.98f
private const val TRAY_TOP_BORDER_ALPHA = 0.55f
private const val TRAY_MID_BORDER_ALPHA = 0.38f
private const val TRAY_BOTTOM_BORDER_ALPHA = 0.25f
private const val TRAY_BORDER_WIDTH_DP = 1.5f
private const val TRAY_DIVIDER_ALPHA = 0.16f
private const val TRAY_DIVIDER_HEIGHT_DP = 1f
private const val TILE_UNSELECTED_FILL_ALPHA = 0.68f
private const val TILE_SELECTED_TOP_ALPHA = 0.90f
private const val TILE_SELECTED_BOTTOM_ALPHA = 0.95f
private const val TILE_UNSELECTED_BORDER_ALPHA = 0.16f
private const val TILE_UNSELECTED_BORDER_DP = 1f
private const val TILE_SELECTED_BORDER_DP = 1.5f
private const val TILE_LIFT_DP = 2f
private const val TILE_GLOW_ALPHA = 0.20f
private const val TILE_GLOW_RADIUS_FACTOR = 0.78f
private const val TILE_BOTTOM_PADDING_DP = 10
private const val TILE_COMPACT_PADDING_DP = 6
private const val TILE_COLOR_ANIM_MS = 220
private const val COMPACT_TRAY_VERTICAL_PADDING_DP = 10
private const val COMPACT_CONTENT_SPACING_DP = 8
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
 * Mahogany Card Parlor dealer tray framing difficulty chips, mode selector, and Play / Resume actions.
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
    val trayFillBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.mahoganySurface.copy(alpha = TRAY_TOP_SURFACE_ALPHA),
                    colors.mahoganyDark.copy(alpha = TRAY_BOTTOM_SURFACE_ALPHA),
                ),
        )
    val borderBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.champagneGold.copy(alpha = TRAY_TOP_BORDER_ALPHA),
                    colors.goldenYellow.copy(alpha = TRAY_MID_BORDER_ALPHA),
                    colors.goldDeep.copy(alpha = TRAY_BOTTOM_BORDER_ALPHA),
                ),
        )
    val contentSpacing = if (compact) COMPACT_CONTENT_SPACING_DP.dp else spacing.large
    val horizontalPadding = if (compact) spacing.medium else spacing.large
    val verticalPadding = if (compact) COMPACT_TRAY_VERTICAL_PADDING_DP.dp else spacing.large
    val modeHint =
        when (state.selectedMode) {
            GameMode.TIME_ATTACK -> stringResource(Res.string.mode_hint_time_attack)
            GameMode.DAILY_CHALLENGE -> stringResource(Res.string.mode_hint_daily_challenge)
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(trayShape)
                .background(trayFillBrush)
                .drawBehind {
                    val insetPx = TRAY_INNER_INSET_DP.dp.toPx()
                    val innerRadiusPx = TRAY_INNER_RADIUS_DP.dp.toPx()
                    drawRoundRect(
                        color = colors.goldenYellow.copy(alpha = TRAY_INNER_BORDER_ALPHA),
                        topLeft = Offset(insetPx, insetPx),
                        size = Size(size.width - insetPx * 2f, size.height - insetPx * 2f),
                        cornerRadius = CornerRadius(innerRadiusPx, innerRadiusPx),
                        style = Stroke(width = TRAY_INNER_STROKE_DP.dp.toPx()),
                    )
                    val specularPx = TRAY_SPECULAR_STROKE_DP.dp.toPx()
                    drawLine(
                        brush =
                            Brush.horizontalGradient(
                                colors =
                                    listOf(
                                        Color.Transparent,
                                        colors.champagneGold.copy(alpha = TRAY_SPECULAR_ALPHA),
                                        Color.Transparent,
                                    ),
                            ),
                        start = Offset(insetPx * 4f, specularPx),
                        end = Offset(size.width - insetPx * 4f, specularPx),
                        strokeWidth = specularPx,
                    )
                }.border(width = TRAY_BORDER_WIDTH_DP.dp, brush = borderBrush, shape = trayShape)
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
                hintText = modeHint,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .staggeredReveal(ROW_INDEX_MODE, rowRevealProvider),
            )

            PrimaryActionButtons(
                state = state,
                compact = compact,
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
    val colors = PokerTheme.colors

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.select_difficulty).uppercase(),
                style = PokerTheme.typography.labelMedium.copy(letterSpacing = SECTION_LETTER_SPACING_EM.em),
                color = colors.sage,
                maxLines = 1,
            )

            val selected = state.selectedDifficulty
            val selectedName = stringResource(selected.type.displayNameRes)
            val selectedPairs = stringResource(Res.string.pairs_format, selected.pairs)
            val summaryText =
                buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.ivory)) { append(selectedName) }
                    withStyle(SpanStyle(color = colors.goldenYellow)) { append(SUMMARY_SEPARATOR) }
                    withStyle(SpanStyle(color = colors.champagneGold)) { append(selectedPairs) }
                }
            val summaryStyle = if (compact) PokerTheme.typography.labelMedium else PokerTheme.typography.labelLarge
            Text(
                text = summaryText,
                style = summaryStyle,
                // The longest name ("Memory Master · 10 pairs") does not fit beside the label on a
                // phone at full size, so the line steps down before it would be cut off.
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = SUMMARY_MIN_FONT_SP.sp,
                        maxFontSize = summaryStyle.fontSize,
                        stepSize = SUMMARY_FONT_STEP_SP.sp,
                    ),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).clearAndSetSemantics { },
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

private data class DifficultyChipPalette(
    val chipColor: Color,
    val accentColor: Color,
)

@Composable
private fun rememberDifficultyChipPalette(pairs: Int): DifficultyChipPalette {
    val colors = PokerTheme.colors
    val chipColor =
        when (pairs) {
            PAIRS_EASY -> colors.chipBlue
            PAIRS_MEDIUM -> colors.tacticalRed
            PAIRS_HARD -> colors.chipGreen
            else -> colors.ink
        }
    val accentColor = if (pairs > PAIRS_HARD) colors.champagneGold else colors.cardStock
    return DifficultyChipPalette(chipColor = chipColor, accentColor = accentColor)
}

private fun Modifier.tileSelectionGlow(
    glowAlphaProvider: () -> Float,
    glowColor: Color,
): Modifier =
    drawBehind {
        val glow = glowAlphaProvider()
        if (glow > 0f) {
            val radius = size.maxDimension * TILE_GLOW_RADIUS_FACTOR
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = TILE_GLOW_ALPHA * glow), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
            )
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
    val palette = rememberDifficultyChipPalette(level.pairs)
    val tileShape = PokerTheme.shapes.medium
    val chipSize = if (compact) COMPACT_CHIP_SIZE_DP.dp else DEFAULT_CHIP_SIZE_DP.dp
    val selectionProgress =
        animateFloatAsState(
            targetValue = if (isSelected) 1f else 0f,
            animationSpec = tween(TILE_COLOR_ANIM_MS),
            label = "difficultyTileSelection",
        )
    val tileBorder by animateColorAsState(
        targetValue =
            if (isSelected) {
                colors.goldenYellow
            } else {
                colors.goldenYellow.copy(alpha = TILE_UNSELECTED_BORDER_ALPHA)
            },
        animationSpec = tween(TILE_COLOR_ANIM_MS),
        label = "difficultyTileBorder",
    )
    val recessedFill = colors.feltGreenDark.copy(alpha = TILE_UNSELECTED_FILL_ALPHA)
    val selectedFill =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.feltGreenTop.copy(alpha = TILE_SELECTED_TOP_ALPHA),
                    colors.feltGreenDark.copy(alpha = TILE_SELECTED_BOTTOM_ALPHA),
                ),
        )

    val hapticsService = LocalAppGraph.current.hapticsService
    val tileTopPadding = if (compact) TILE_COMPACT_PADDING_DP.dp else PokerTheme.spacing.small
    val tileBottomPadding = if (compact) TILE_COMPACT_PADDING_DP.dp else TILE_BOTTOM_PADDING_DP.dp
    val tileSpacing = if (compact) PokerTheme.spacing.extraSmall else PokerTheme.spacing.small
    val difficultyName = stringResource(level.type.displayNameRes)
    val pairsDescription = stringResource(Res.string.pairs_format, level.pairs)
    val description = "$pairsDescription, $difficultyName"
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) TILE_SELECTED_BORDER_DP.dp else TILE_UNSELECTED_BORDER_DP.dp,
        animationSpec = tween(TILE_COLOR_ANIM_MS),
        label = "difficultyTileBorderWidth",
    )

    Column(
        modifier =
            modifier
                .graphicsLayer {
                    translationY = -selectionProgress.value * TILE_LIFT_DP.dp.toPx()
                }.tileSelectionGlow(
                    glowAlphaProvider = { selectionProgress.value },
                    glowColor = colors.goldenYellow,
                ).clip(tileShape)
                .background(recessedFill)
                // The lit fill cross-fades in with the lift and glow rather than snapping.
                .drawBehind { drawRect(brush = selectedFill, alpha = selectionProgress.value) }
                .border(width = borderWidth, color = tileBorder, shape = tileShape)
                .selectable(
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
            contentColor = palette.chipColor,
            isSelected = isSelected,
            chipSize = chipSize,
            onClick = null,
            accentColor = palette.accentColor,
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
    compact: Boolean,
    onStartGame: () -> Unit,
    onResumeGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonGap = if (compact) PokerTheme.spacing.extraSmall else PokerTheme.spacing.small

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(buttonGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (state.hasSavedGame) {
            if (state.savedGamePairCount > 0) {
                SavedGameSummaryCaption(state = state)
            }

            PokerButton(
                text = stringResource(Res.string.resume_game),
                onClick = onResumeGame,
                modifier = Modifier.fillMaxWidth(),
                isPrimary = true,
                showSheen = true,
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
                showSheen = true,
            )
        }
    }
}

@Composable
private fun SavedGameSummaryCaption(
    state: DifficultyState,
    modifier: Modifier = Modifier,
) {
    val difficultyLabel = stringResource(state.savedGameDifficulty.displayNameRes)
    val modeLabel =
        when (state.savedGameMode) {
            GameMode.TIME_ATTACK -> stringResource(Res.string.mode_time_attack_caps)
            GameMode.DAILY_CHALLENGE -> stringResource(Res.string.mode_daily_challenge_caps)
        }
    val summary =
        stringResource(
            Res.string.lobby_saved_game_summary_format,
            difficultyLabel,
            stringResource(Res.string.pairs_format, state.savedGamePairCount),
            modeLabel,
        )

    // A plain caption: a bordered pill here read as a fourth control.
    Text(
        text = summary,
        style = PokerTheme.typography.labelSmall,
        color = PokerTheme.colors.sage,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
