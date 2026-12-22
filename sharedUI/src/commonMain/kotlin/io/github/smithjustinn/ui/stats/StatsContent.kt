package io.github.smithjustinn.ui.stats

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.high_scores
import io.github.smithjustinn.resources.pairs_format
import io.github.smithjustinn.resources.select_difficulty
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.BrassHairlineDivider
import io.github.smithjustinn.ui.components.MahoganyPanel
import io.github.smithjustinn.ui.components.ParlorBackdrop
import io.github.smithjustinn.ui.components.ParlorTopBar
import io.github.smithjustinn.ui.components.PokerChip
import io.github.smithjustinn.ui.start.displayNameRes
import io.github.smithjustinn.ui.stats.components.LeaderboardSection
import io.github.smithjustinn.ui.stats.components.ModeSelector
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

@Composable
fun StatsContent(
    component: StatsComponent,
    modifier: Modifier = Modifier,
) {
    val graph = LocalAppGraph.current
    val state by component.state.collectAsState()
    val audioService = graph.audioService

    ParlorBackdrop(modifier = modifier) {
        StatsMainContent(state, component, audioService)
    }
}

@Composable
private fun StatsMainContent(
    state: StatsState,
    component: StatsComponent,
    audioService: AudioService,
) {
    // Which difficulty tab is showing is view state only; it falls back to the first leaderboard.
    var selectedDifficultyName by rememberSaveable { mutableStateOf<String?>(null) }
    val leaderboards = state.difficultyLeaderboards
    val selected =
        leaderboards.firstOrNull { (level, _) -> level.type.name == selectedDifficultyName }
            ?: leaderboards.firstOrNull()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            ParlorTopBar(
                title = stringResource(Res.string.high_scores),
                onBackClick = component::onBack,
                modifier =
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
            )
        },
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = PokerTheme.spacing.medium,
                            end = PokerTheme.spacing.medium,
                            top = PokerTheme.spacing.medium,
                            bottom = PokerTheme.spacing.large,
                        ).align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(SECTION_GAP_DP.dp),
            ) {
                StatsFilterTray(
                    selectedGameMode = state.selectedGameMode,
                    onGameModeSelected = {
                        audioService.playEffect(AudioService.SoundEffect.CLICK)
                        component.onGameModeSelected(it)
                    },
                    levels = leaderboards.map { it.first }.toImmutableList(),
                    selectedLevel = selected?.first,
                    onLevelSelected = {
                        audioService.playEffect(AudioService.SoundEffect.CLICK)
                        selectedDifficultyName = it.type.name
                    },
                )

                if (selected != null) {
                    val (level, entries) = selected
                    LeaderboardSection(level, entries)
                }
            }
        }
    }
}

@Composable
private fun StatsFilterTray(
    selectedGameMode: GameMode,
    onGameModeSelected: (GameMode) -> Unit,
    levels: ImmutableList<DifficultyLevel>,
    selectedLevel: DifficultyLevel?,
    onLevelSelected: (DifficultyLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    MahoganyPanel(
        modifier = modifier.fillMaxWidth(),
        elevation = FILTER_TRAY_ELEVATION_DP.dp,
        contentPadding =
            PaddingValues(
                horizontal = TRAY_HORIZONTAL_PADDING_DP.dp,
                vertical = TRAY_VERTICAL_PADDING_DP.dp,
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(TRAY_SECTION_GAP_DP.dp),
        ) {
            ModeSelector(
                selectedMode = selectedGameMode,
                onModeSelected = onGameModeSelected,
                modifier = Modifier.fillMaxWidth(),
            )

            if (selectedLevel != null) {
                BrassHairlineDivider()

                DifficultyTabs(
                    levels = levels,
                    selectedLevel = selectedLevel,
                    onLevelSelected = onLevelSelected,
                )
            }
        }
    }
}

@Composable
private fun DifficultyTabs(
    levels: ImmutableList<DifficultyLevel>,
    selectedLevel: DifficultyLevel,
    onLevelSelected: (DifficultyLevel) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TABS_HEADER_GAP_DP.dp),
    ) {
        Text(
            text = stringResource(Res.string.select_difficulty).uppercase(),
            style = PokerTheme.typography.labelMedium.copy(letterSpacing = LABEL_LETTER_SPACING_EM.em),
            color = PokerTheme.colors.sage,
            maxLines = 1,
            modifier = Modifier.semantics { heading() },
        )

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(TAB_HORIZONTAL_GAP_DP.dp),
        ) {
            levels.forEach { level ->
                DifficultyTab(
                    level = level,
                    isSelected = level == selectedLevel,
                    onSelected = { onLevelSelected(level) },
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
            PAIRS_TOURIST -> colors.chipBlue
            PAIRS_CASUAL -> colors.tacticalRed
            PAIRS_MASTER -> colors.chipGreen
            else -> colors.ink
        }
    val accentColor = if (pairs > PAIRS_MASTER) colors.champagneGold else colors.cardStock
    return DifficultyChipPalette(chipColor = chipColor, accentColor = accentColor)
}

private fun Modifier.tabSelectionGlow(
    glowAlphaProvider: () -> Float,
    glowColor: Color,
): Modifier =
    drawBehind {
        val glow = glowAlphaProvider()
        if (glow > 0f) {
            val radius = size.maxDimension * TAB_GLOW_RADIUS_FACTOR
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = TAB_GLOW_ALPHA * glow), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
            )
        }
    }

@Composable
private fun DifficultyTab(
    level: DifficultyLevel,
    isSelected: Boolean,
    onSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val palette = rememberDifficultyChipPalette(level.pairs)
    val hapticsService = LocalAppGraph.current.hapticsService
    val shape = PokerTheme.shapes.medium
    val difficultyName = stringResource(level.type.displayNameRes)
    val pairsDescription = stringResource(Res.string.pairs_format, level.pairs)
    val selectionProgress =
        animateFloatAsState(
            targetValue = if (isSelected) 1f else 0f,
            animationSpec = tween(TAB_ANIM_MS),
            label = "statsDifficultyTabSelection",
        )
    val borderColor by animateColorAsState(
        targetValue =
            if (isSelected) {
                colors.goldenYellow
            } else {
                colors.goldenYellow.copy(alpha = TAB_UNSELECTED_BORDER_ALPHA)
            },
        animationSpec = tween(TAB_ANIM_MS),
        label = "statsDifficultyTabBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) TAB_SELECTED_RING_WIDTH_DP.dp else TAB_UNSELECTED_RING_WIDTH_DP.dp,
        animationSpec = tween(TAB_ANIM_MS),
        label = "statsDifficultyTabBorderWidth",
    )
    val recessedFill = colors.feltGreenDark.copy(alpha = TAB_UNSELECTED_FILL_ALPHA)
    val selectedFill =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.feltGreenTop.copy(alpha = TAB_SELECTED_TOP_ALPHA),
                    colors.feltGreenDark.copy(alpha = TAB_SELECTED_BOTTOM_ALPHA),
                ),
        )
    val select = { if (!isSelected) onSelected() }

    Column(
        modifier =
            modifier
                .graphicsLayer {
                    translationY = -selectionProgress.value * TAB_LIFT_DP.dp.toPx()
                }.tabSelectionGlow(
                    glowAlphaProvider = { selectionProgress.value },
                    glowColor = colors.goldenYellow,
                ).clip(shape)
                .background(recessedFill)
                .drawBehind { drawRect(brush = selectedFill, alpha = selectionProgress.value) }
                .border(
                    width = borderWidth,
                    color = borderColor,
                    shape = shape,
                ).selectable(
                    selected = isSelected,
                    onClick = {
                        hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
                        select()
                    },
                    role = Role.RadioButton,
                ).semantics { contentDescription = "$difficultyName, $pairsDescription" }
                .padding(
                    start = PokerTheme.spacing.extraSmall,
                    end = PokerTheme.spacing.extraSmall,
                    top = PokerTheme.spacing.small,
                    bottom = TAB_BOTTOM_PADDING_DP.dp,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TAB_CONTENT_GAP_DP.dp),
    ) {
        // The tab itself is the radio button; the chip and label are decoration for it.
        Box(modifier = Modifier.clearAndSetSemantics { }) {
            PokerChip(
                text = level.pairs.toString(),
                contentColor = palette.chipColor,
                isSelected = isSelected,
                onClick = null,
                chipSize = TAB_CHIP_SIZE_DP.dp,
                accentColor = palette.accentColor,
            )
        }

        Text(
            text = difficultyName,
            style =
                PokerTheme.typography.labelMedium.copy(
                    fontSize = TAB_LABEL_SP.sp,
                    lineHeight = TAB_LABEL_LINE_HEIGHT_SP.sp,
                ),
            color = if (isSelected) colors.ivory else colors.sageLight,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

private const val MAX_CONTENT_WIDTH_DP = 600
private const val SECTION_GAP_DP = 20
private const val FILTER_TRAY_ELEVATION_DP = 6
private const val TRAY_HORIZONTAL_PADDING_DP = 14
private const val TRAY_VERTICAL_PADDING_DP = 14
private const val TRAY_SECTION_GAP_DP = 14
private const val TABS_HEADER_GAP_DP = 10
private const val LABEL_LETTER_SPACING_EM = 0.08f

private const val PAIRS_TOURIST = 6
private const val PAIRS_CASUAL = 8
private const val PAIRS_MASTER = 10
private const val TAB_CHIP_SIZE_DP = 44
private const val TAB_HORIZONTAL_GAP_DP = 6
private const val TAB_UNSELECTED_RING_WIDTH_DP = 1f
private const val TAB_SELECTED_RING_WIDTH_DP = 1.5f
private const val TAB_UNSELECTED_BORDER_ALPHA = 0.18f
private const val TAB_UNSELECTED_FILL_ALPHA = 0.68f
private const val TAB_SELECTED_TOP_ALPHA = 0.90f
private const val TAB_SELECTED_BOTTOM_ALPHA = 0.95f
private const val TAB_LIFT_DP = 2f
private const val TAB_GLOW_ALPHA = 0.20f
private const val TAB_GLOW_RADIUS_FACTOR = 0.78f
private const val TAB_ANIM_MS = 220
private const val TAB_CONTENT_GAP_DP = 6
private const val TAB_BOTTOM_PADDING_DP = 8
private const val TAB_LABEL_SP = 11
private const val TAB_LABEL_LINE_HEIGHT_SP = 14
