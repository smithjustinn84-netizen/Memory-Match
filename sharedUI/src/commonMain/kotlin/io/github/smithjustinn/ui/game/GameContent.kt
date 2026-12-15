package io.github.smithjustinn.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MatchComment
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.hud_pairs_found_format
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.theme.HeatAppColors
import io.github.smithjustinn.theme.LocalAppColors
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AdaptiveDensity
import io.github.smithjustinn.ui.game.components.effects.ParticleEmbers
import io.github.smithjustinn.ui.game.components.effects.STEAM_DURATION_MS
import io.github.smithjustinn.ui.game.components.effects.SteamEffect
import io.github.smithjustinn.ui.game.components.grid.GameGrid
import io.github.smithjustinn.ui.game.components.grid.GridCardState
import io.github.smithjustinn.ui.game.components.grid.GridSettings
import io.github.smithjustinn.ui.game.components.hud.ComboBadge
import io.github.smithjustinn.ui.game.components.hud.ComboBadgeState
import io.github.smithjustinn.ui.game.components.hud.DealerSpeechBubble
import io.github.smithjustinn.ui.game.components.hud.GameTopBar
import io.github.smithjustinn.ui.game.components.hud.GameTopBarState
import io.github.smithjustinn.ui.game.components.hud.GlassDashboard
import io.github.smithjustinn.ui.game.components.hud.MutatorIndicators
import io.github.smithjustinn.ui.game.components.overlays.PeekCountdownOverlay
import io.github.smithjustinn.ui.game.components.overlays.WalkthroughOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private object LayoutConstants {
    const val SHAKE_RESET_OFFSET = 0f
    const val COMPACT_HEIGHT_THRESHOLD_DP = 500
    const val SPEECH_BUBBLE_TOP_PADDING_DP = 8
    const val SPEECH_BUBBLE_COMPACT_TOP_PADDING_DP = 4
    const val BOTTOM_PANEL_MAX_WIDTH_DP = 600
    const val PIP_WIDTH_DP = 18
    const val PIP_HEIGHT_DP = 6
    const val PIP_GAP_DP = 6
    const val PIP_EMPTY_FILL_ALPHA = 0.80f
    const val PIP_EMPTY_RIM_WIDTH_DP = 0.75f
    const val PIP_EMPTY_RIM_ALPHA = 0.22f
    const val PIP_MATCHED_RIM_WIDTH_DP = 0.5f
    const val PIP_MATCHED_RIM_ALPHA = 0.60f
    const val PIP_MATCHED_GLOW_ALPHA = 0.35f
    const val PIP_MATCHED_GLOW_RADIUS_FACTOR = 1.6f
}

private data class GameHUDState(
    val comboMultiplier: Int,
    val isMegaBonus: Boolean,
    val isHeatMode: Boolean,
    val activeMutators: Set<DailyChallengeMutator>,
    val matchComment: MatchComment?,
    val isMismatch: Boolean,
    val matchedPairs: Int,
    val totalPairs: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameContent(
    component: GameComponent,
    modifier: Modifier = Modifier,
) {
    // Read the latest snapshot in each consumer so a tick only invalidates the timer.
    val snapshot = component.state.collectAsState()
    val source = remember(snapshot) { { snapshot.value } }
    val isHeatMode by remember(source) { derivedStateOf { source().isHeatMode } }
    val isGameOver by remember(source) { derivedStateOf { source().game.isGameOver } }
    val scope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(LayoutConstants.SHAKE_RESET_OFFSET) }
    var showSteam by remember { mutableStateOf(false) }

    val isLowTime by remember(source) { derivedStateOf { source().isLowTime } }

    GameEventHandler(
        component = component,
        isHeatMode = isHeatMode,
        isLowTime = isLowTime,
        isGameOver = isGameOver,
        onTheNuts = {
            showSteam = true
            scope.launch {
                runShakeAnimation(shakeOffset)
            }
            scope.launch {
                delay(STEAM_DURATION_MS.toLong())
                showSteam = false
            }
        },
    )

    AdaptiveDensity {
        HeatModeTransitionHandler(
            isHeatMode = isHeatMode,
            onHeatLost = {
                showSteam = true
                scope.launch { runShakeAnimation(shakeOffset) }
                scope.launch {
                    delay(STEAM_DURATION_MS.toLong())
                    showSteam = false
                }
            },
        )

        // Bolt: Pass shakeOffset object to defer read to draw phase
        GameMainScreenWrapper(
            source = source,
            component = component,
            isHeatMode = isHeatMode,
            isGameOver = isGameOver,
            shakeOffset = shakeOffset,
            showSteam = showSteam,
            modifier = modifier,
        )
    }
}

// Bolt: Pass Animatable instead of Float to read .value inside graphicsLayer, avoiding composition during animation
@Composable
private fun GameMainScreenWrapper(
    source: () -> GameUIState,
    component: GameComponent,
    isHeatMode: Boolean,
    isGameOver: Boolean,
    shakeOffset: Animatable<Float, AnimationVector1D>,
    showSteam: Boolean,
    modifier: Modifier = Modifier,
) {
    val comboMultiplier by remember(source) { derivedStateOf { source().game.comboMultiplier } }
    val currentColors = PokerTheme.colors
    val targetColors = if (isHeatMode) HeatAppColors else currentColors
    val tableOrigin = remember { TableOrigin() }

    CompositionLocalProvider(LocalAppColors provides targetColors, LocalTableOrigin provides tableOrigin) {
        BoxWithConstraints(
            modifier =
                modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = shakeOffset.value },
        ) {
            val isLandscape = maxWidth > maxHeight
            val isCompactHeight = maxHeight < LayoutConstants.COMPACT_HEIGHT_THRESHOLD_DP.dp
            val useCompactUI = isLandscape && isCompactHeight

            // Inside the shake layer: positions measured against this node ignore the shake.
            Box(modifier = Modifier.fillMaxSize().onPlaced { tableOrigin.coordinates = it }) {
                GameBackground(
                    isHeatMode = isHeatMode,
                    comboMultiplier = comboMultiplier,
                    coldColors = currentColors,
                    isGameOver = isGameOver,
                )
                GameMainScreen(
                    source = source,
                    component = component,
                    useCompactUI = useCompactUI,
                )

                // Embers overlay - Foreground. Off once the round ends, so they don't drift over the receipt.
                ParticleEmbers(isHeatMode = isHeatMode && !isGameOver)

                // Steam Cool Down Effect
                SteamEffect(isVisible = showSteam)
            }
        }
    }
}

@Composable
private fun GameMainScreen(
    source: () -> GameUIState,
    component: GameComponent,
    useCompactUI: Boolean,
) {
    var scorePosition by remember { mutableStateOf(Offset.Zero) }
    // Bolt: Stabilize lambda to prevent unnecessary recompositions in GameTopBar
    val onScorePositioned = remember { { pos: Offset -> scorePosition = pos } }

    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GameTopBarContent(source, component, useCompactUI, onScorePositioned)
        },
    ) { paddingValues ->
        GameMainContent(
            source = source,
            component = component,
            useCompactUI = useCompactUI,
            scorePosition = scorePosition,
            modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
        )
    }
}

@Composable
private fun GameTopBarContent(
    source: () -> GameUIState,
    component: GameComponent,
    useCompactUI: Boolean,
    onScorePositioned: (Offset) -> Unit,
) {
    val graph = LocalAppGraph.current
    val audioService = graph.audioService

    // Hoist event handlers to keep the call site clean
    val onBackClick =
        remember(component, audioService) {
            {
                audioService.playEffect(AudioService.SoundEffect.CLICK)
                component.onBack()
            }
        }

    val onRestartClick =
        remember(component, audioService) {
            {
                audioService.playEffect(AudioService.SoundEffect.CLICK)
                component.onRestart()
                audioService.startMusic()
            }
        }

    val onMuteClick =
        remember(component, audioService) {
            {
                audioService.playEffect(AudioService.SoundEffect.CLICK)
                component.onToggleAudio()
            }
        }

    val gameTopBarState by remember(source, useCompactUI) {
        derivedStateOf {
            val state = source()
            GameTopBarState(
                time = state.elapsedTimeSeconds,
                mode = state.game.mode,
                maxTime = state.maxTimeSeconds,
                showTimeGain = state.showTimeGain,
                timeGainAmount = state.timeGainAmount,
                showTimeLoss = state.showTimeLoss,
                timeLossAmount = state.timeLossAmount,
                isMegaBonus = state.isMegaBonus,
                compact = useCompactUI,
                isAudioEnabled = state.isMusicEnabled || state.isSoundEnabled,
                isLowTime = state.isLowTime,
                isCriticalTime =
                    state.game.mode == GameMode.TIME_ATTACK &&
                        state.elapsedTimeSeconds <= GameTopBarState.CRITICAL_TIME_THRESHOLD_SEC,
                bankedScore = state.game.score,
                currentPot = state.game.currentPot,
                isHeatMode = state.isHeatMode,
                comboMultiplier = state.game.comboMultiplier,
            )
        }
    }

    GameTopBar(
        state = gameTopBarState,
        onBackClick = onBackClick,
        onRestartClick = onRestartClick,
        onMuteClick = onMuteClick,
        onScorePositioned = onScorePositioned,
    )
}

private val GameUIState.isLowTime: Boolean
    get() = game.mode == GameMode.TIME_ATTACK && elapsedTimeSeconds <= GameTopBarState.LOW_TIME_THRESHOLD_SEC

// The board changes on moves and settings updates. A clock tick belongs to the top bar.
internal data class TableState(
    val game: MemoryGameState,
    val isMegaBonus: Boolean,
    val isPeeking: Boolean,
    val settings: GridSettings,
)

private fun GameUIState.tableState() =
    TableState(
        game = game,
        isMegaBonus = isMegaBonus,
        isPeeking = isPeeking,
        settings =
            GridSettings(
                cardTheme = cardTheme,
                areSuitsMultiColored = areSuitsMultiColored,
                isThirdEyeEnabled = isThirdEyeEnabled,
                showComboExplosion = showComboExplosion,
                isHeatMode = isHeatMode,
            ),
    )

@Composable
internal fun rememberTableState(source: () -> GameUIState) =
    remember(source) { derivedStateOf { source().tableState() } }

@Composable
private fun rememberGameHUDState(state: TableState): GameHUDState {
    // A miss resets its cards before the previous comment expires. Keep that line hidden
    // for the rest of this move, even when a shield preserves the combo.
    val missedMove = remember(state.game.moves) { state.game.cards.any { it.isError } }
    return remember(
        missedMove,
        state.game.comboMultiplier,
        state.isMegaBonus,
        state.settings.isHeatMode,
        state.game.activeMutators,
        state.game.matchComment,
        state.game.cards,
    ) {
        GameHUDState(
            comboMultiplier = state.game.comboMultiplier,
            isMegaBonus = state.isMegaBonus,
            isHeatMode = state.settings.isHeatMode,
            activeMutators = state.game.activeMutators,
            matchComment = state.game.matchComment.takeUnless { missedMove },
            isMismatch = missedMove && state.game.cards.any { it.isError },
            matchedPairs = state.game.cards.count { it.isMatched } / 2,
            totalPairs = state.game.cards.size / 2,
        )
    }
}

@Composable
private fun GameMainContent(
    source: () -> GameUIState,
    component: GameComponent,
    useCompactUI: Boolean,
    scorePosition: Offset,
    modifier: Modifier = Modifier,
) {
    val onCardClick =
        remember(component) {
            { cardId: Int ->
                component.onFlipCard(cardId)
            }
        }

    val state by rememberTableState(source)
    val gridCardState =
        remember(state.game.cards, state.game.lastMatchedIds, state.isPeeking) {
            GridCardState(
                cards = state.game.cards,
                lastMatchedIds = state.game.lastMatchedIds,
                isPeeking = state.isPeeking,
            )
        }
    val hudState = rememberGameHUDState(state)

    // The bottom panel floats over the table; the grid keeps clear of it by its measured height.
    val density = LocalDensity.current
    var bottomPanelHeight by remember { mutableStateOf(0.dp) }
    var mutatorBarHeight by remember { mutableStateOf(0.dp) }
    val showBottomPanel = !useCompactUI
    val showPortraitMutators = !useCompactUI && hudState.activeMutators.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Above the cards, not over them. Compact landscape has no height to spare, so GameHUD floats them.
            if (showPortraitMutators) {
                MutatorIndicators(
                    activeMutators = hudState.activeMutators,
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .onSizeChanged { mutatorBarHeight = with(density) { it.height.toDp() } },
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                GameGrid(
                    gridCardState = gridCardState,
                    settings = state.settings,
                    onCardClick = onCardClick,
                    scorePositionInTable = scorePosition,
                    bottomInset = if (showBottomPanel) bottomPanelHeight else 0.dp,
                )
            }
        }

        if (!state.game.isGameOver) {
            GameHUD(
                state = hudState,
                useCompactUI = useCompactUI,
                mutatorBarHeight = if (showPortraitMutators) mutatorBarHeight else 0.dp,
            )
        }

        if (showBottomPanel) {
            GameBottomPanel(
                state = hudState,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { bottomPanelHeight = with(density) { it.height.toDp() } }
                        // Keeps its space so the table does not move, but must not show behind the results.
                        .graphicsLayer { alpha = if (state.game.isGameOver) 0f else 1f },
            )
        }

        GameOverlays(
            source = source,
            component = component,
            useCompactUI = useCompactUI,
        )
    }
}

@Composable
private fun BoxScope.GameHUD(
    state: GameHUDState,
    useCompactUI: Boolean,
    mutatorBarHeight: Dp,
) {
    val spacing = PokerTheme.spacing

    // Compact landscape has no height to spare for the bottom panel, so its contents float instead.
    if (useCompactUI && state.comboMultiplier > 1) {
        ComboBadge(
            state =
                ComboBadgeState(
                    combo = state.comboMultiplier,
                    isHeatMode = state.isHeatMode,
                ),
            infiniteTransition = rememberInfiniteTransition(label = "comboBadge"),
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = spacing.small, end = spacing.medium),
            compact = true,
        )
    }

    if (useCompactUI && state.activeMutators.isNotEmpty()) {
        // MutatorIndicators already pads 8dp internally, so start = spacing.small matches ComboBadge's 8dp/16dp inset.
        MutatorIndicators(
            activeMutators = state.activeMutators,
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = spacing.small),
            compact = true,
        )
    }

    val bubbleTopPadding =
        when {
            useCompactUI -> LayoutConstants.SPEECH_BUBBLE_COMPACT_TOP_PADDING_DP.dp
            mutatorBarHeight > 0.dp -> mutatorBarHeight
            else -> LayoutConstants.SPEECH_BUBBLE_TOP_PADDING_DP.dp
        }

    DealerSpeechBubble(
        matchComment = state.matchComment,
        combo = state.comboMultiplier,
        isHeatMode = state.isHeatMode,
        isMismatch = state.isMismatch,
        modifier =
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = bubbleTopPadding)
                .widthIn(max = LayoutConstants.BOTTOM_PANEL_MAX_WIDTH_DP.dp),
    )
}

/**
 * Bottom HUD panel: pairs progress on the left, the combo pill on the right.
 */
@Composable
private fun GameBottomPanel(
    state: GameHUDState,
    modifier: Modifier = Modifier,
) {
    val spacing = PokerTheme.spacing

    GlassDashboard(
        modifier =
            modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ).padding(start = spacing.medium, end = spacing.medium, bottom = spacing.small)
                .widthIn(max = LayoutConstants.BOTTOM_PANEL_MAX_WIDTH_DP.dp),
        isHeatMode = state.isHeatMode,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            PairsProgress(
                matchedPairs = state.matchedPairs,
                totalPairs = state.totalPairs,
                modifier = Modifier.weight(1f),
            )

            if (state.comboMultiplier > 1) {
                ComboBadge(
                    state =
                        ComboBadgeState(
                            combo = state.comboMultiplier,
                            isHeatMode = state.isHeatMode,
                        ),
                    infiniteTransition = rememberInfiniteTransition(label = "comboBadge"),
                    modifier = Modifier.padding(end = spacing.small),
                )
            }
        }
    }
}

@Composable
private fun PairsProgress(
    matchedPairs: Int,
    totalPairs: Int,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val label = stringResource(Res.string.hud_pairs_found_format, matchedPairs, totalPairs)
    val matchedBrush =
        Brush.verticalGradient(
            colors = listOf(colors.champagneGold, colors.goldenYellow),
        )
    val emptyFill = colors.feltGreenDark.copy(alpha = LayoutConstants.PIP_EMPTY_FILL_ALPHA)
    val emptyRim = colors.goldenYellow.copy(alpha = LayoutConstants.PIP_EMPTY_RIM_ALPHA)
    val matchedRim = colors.champagneGold.copy(alpha = LayoutConstants.PIP_MATCHED_RIM_ALPHA)
    val glowColor = colors.goldenYellow.copy(alpha = LayoutConstants.PIP_MATCHED_GLOW_ALPHA)

    Column(
        // Announced once as "3 of 8 pairs found"; the pips repeat it visually.
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
    ) {
        Text(
            text = label,
            style = PokerTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.ivory,
            maxLines = 1,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(LayoutConstants.PIP_GAP_DP.dp)) {
            repeat(totalPairs) { index ->
                val isMatched = index < matchedPairs
                val pipModifier =
                    if (isMatched) {
                        Modifier
                            .drawBehind {
                                val radius = size.maxDimension * LayoutConstants.PIP_MATCHED_GLOW_RADIUS_FACTOR
                                drawCircle(
                                    brush =
                                        Brush.radialGradient(
                                            colors = listOf(glowColor, Color.Transparent),
                                            center = center,
                                            radius = radius,
                                        ),
                                    radius = radius,
                                    center = center,
                                )
                            }.background(brush = matchedBrush, shape = CircleShape)
                            .border(
                                width = LayoutConstants.PIP_MATCHED_RIM_WIDTH_DP.dp,
                                color = matchedRim,
                                shape = CircleShape,
                            )
                    } else {
                        Modifier
                            .background(color = emptyFill, shape = CircleShape)
                            .border(
                                width = LayoutConstants.PIP_EMPTY_RIM_WIDTH_DP.dp,
                                color = emptyRim,
                                shape = CircleShape,
                            )
                    }

                Box(
                    modifier =
                        Modifier
                            .weight(1f, fill = false)
                            .width(LayoutConstants.PIP_WIDTH_DP.dp)
                            .height(LayoutConstants.PIP_HEIGHT_DP.dp)
                            .then(pipModifier),
                )
            }
        }
    }
}

@Composable
private fun GameOverlays(
    source: () -> GameUIState,
    component: GameComponent,
    useCompactUI: Boolean,
) {
    val overlay by remember(source) {
        derivedStateOf { source().takeIf { it.isPeeking || it.showWalkthrough || it.game.isGameOver } }
    }
    val state = overlay ?: return
    if (state.isPeeking) {
        PeekCountdownOverlay(countdown = state.peekCountdown)
    }

    if (state.game.isGameOver) {
        GameGameOverOverlay(
            state = state,
            component = component,
            useCompactUI = useCompactUI,
        )
    }

    if (state.showWalkthrough) {
        WalkthroughOverlay(
            step = state.walkthroughStep,
            onNext = { component.onWalkthroughAction(isComplete = false) },
            onDismiss = { component.onWalkthroughAction(isComplete = true) },
        )
    }
}
