package io.github.smithjustinn.ui.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.services.AudioPitch
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.AppColors
import io.github.smithjustinn.theme.FELT_TEXTURE_ALPHA
import io.github.smithjustinn.theme.HeatAppColors
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.ShaderProgram
import io.github.smithjustinn.ui.components.createShaderProgram
import io.github.smithjustinn.ui.game.components.effects.CardFountainOverlay
import io.github.smithjustinn.ui.game.components.effects.ConfettiEffect
import io.github.smithjustinn.ui.game.components.effects.FELT_BURN_DURATION_MS
import io.github.smithjustinn.ui.game.components.effects.FELT_BURN_SHADER
import io.github.smithjustinn.ui.game.components.effects.FeltGeometry
import io.github.smithjustinn.ui.game.components.effects.HeatFlames
import io.github.smithjustinn.ui.game.components.effects.drawFeltBurn
import io.github.smithjustinn.ui.game.components.grid.GridBackground
import io.github.smithjustinn.ui.game.components.hud.ResultsCard
import io.github.smithjustinn.utils.Constants
import kotlinx.coroutines.launch

private const val HEAT_TRANSITION_DURATION_MS = 800
private const val FELT_RADIUS_WIDTH_FRACTION = 1.2f
private const val FELT_RADIUS_HEIGHT_FRACTION = 0.7f
private const val FELT_FOCUS_X = 0.5f
private const val FELT_FOCUS_Y = 0.45f
private const val FELT_MID_STOP = 0.5f
private const val RESULTS_SCRIM_ALPHA = 0.86f
private const val RESULTS_MAX_WIDTH = 550

/**
 * The table: one felt gradient, lit slightly above centre and falling off to the rail colour. Heat
 * mode burns it away from the bottom up to the ember palette, and cooling burns it back.
 *
 * @param coldColors the palette outside heat mode, whichever one is in force now.
 */
@Composable
internal fun GameBackground(
    isHeatMode: Boolean,
    comboMultiplier: Int,
    coldColors: AppColors,
    isGameOver: Boolean = false,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val burnShader = remember { createShaderProgram(FELT_BURN_SHADER) }
        if (burnShader != null) {
            BurningFelt(burnShader, isHeatMode, coldColors, Modifier.matchParentSize())
        } else {
            FadingFelt(Modifier.matchParentSize())
        }
        // One continuous weave under the HUD, grid and footer, independent of the animated burn.
        PokerTheme.textures.feltBrush?.let { grain ->
            Spacer(
                Modifier.matchParentSize().graphicsLayer().drawBehind {
                    drawRect(grain, alpha = FELT_TEXTURE_ALPHA)
                },
            )
        }
        // Keep animated lighting continuous behind the HUD and safe areas. The receipt
        // only needs the static felt underneath its own celebration.
        if (isGameOver) return@Box
        GridBackground(modifier = Modifier.matchParentSize())
        HeatFlames(
            isVisible = isHeatMode,
            height = (250 + comboMultiplier * 10).coerceAtMost(500).dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun BurningFelt(
    shader: ShaderProgram,
    isHeatMode: Boolean,
    coldColors: AppColors,
    modifier: Modifier = Modifier,
) {
    // Read only while drawing. At either end the plain gradient is drawn and the shader is idle.
    val burn =
        animateFloatAsState(
            targetValue = if (isHeatMode) 1f else 0f,
            animationSpec = tween(FELT_BURN_DURATION_MS, easing = LinearEasing),
            label = "feltBurn",
        )
    Spacer(
        modifier =
            modifier
                // Own layer: the burn redraws every frame and must not make the table redraw with it.
                .graphicsLayer()
                .drawWithCache {
                    val geometry = feltGeometry(size)
                    val cold =
                        felt(
                            geometry,
                            coldColors.feltGreenCenter,
                            coldColors.feltGreen,
                            coldColors.feltGreenDark,
                        )
                    val hot =
                        felt(
                            geometry,
                            HeatAppColors.feltGreenCenter,
                            HeatAppColors.feltGreen,
                            HeatAppColors.feltGreenDark,
                        )
                    onDrawBehind {
                        val progress = burn.value
                        if (progress >= 1f) hot() else cold()
                        if (progress > 0f && progress < 1f) drawFeltBurn(shader, geometry, HeatAppColors, progress)
                    }
                },
    )
}

/** Where shaders don't exist: the felt tokens are the ember palette in heat mode, so cross-fade to them. */
@Composable
private fun FadingFelt(modifier: Modifier = Modifier) {
    val colors = PokerTheme.colors
    val transition = tween<Color>(durationMillis = HEAT_TRANSITION_DURATION_MS)

    val centerColor by animateColorAsState(colors.feltGreenCenter, transition, label = "feltCenter")
    val feltColor by animateColorAsState(colors.feltGreen, transition, label = "felt")
    val edgeColor by animateColorAsState(colors.feltGreenDark, transition, label = "feltEdge")

    Spacer(
        // The gradient is rebuilt only when the size or a felt colour changes.
        modifier =
            modifier.drawWithCache {
                val felt = felt(feltGeometry(size), centerColor, feltColor, edgeColor)
                onDrawBehind { felt() }
            },
    )
}

/** The felt's gradient is a circular one, stretched horizontally around its focus. */
private fun feltGeometry(size: Size): FeltGeometry =
    FeltGeometry(
        focus = Offset(size.width * FELT_FOCUS_X, size.height * FELT_FOCUS_Y),
        radiusX = size.width * FELT_RADIUS_WIDTH_FRACTION,
        radiusY = size.height * FELT_RADIUS_HEIGHT_FRACTION,
        midStop = FELT_MID_STOP,
    )

private fun felt(
    geometry: FeltGeometry,
    centerColor: Color,
    feltColor: Color,
    edgeColor: Color,
): DrawScope.() -> Unit {
    val radius = geometry.radiusY
    if (radius <= 0f) return { drawRect(edgeColor) }

    val brush =
        Brush.radialGradient(
            0f to centerColor,
            geometry.midStop to feltColor,
            1f to edgeColor,
            center = geometry.focus,
            radius = radius,
        )
    return {
        drawRect(edgeColor)
        scale(scaleX = geometry.radiusX / radius, scaleY = 1f, pivot = geometry.focus) {
            drawCircle(brush = brush, radius = radius, center = geometry.focus)
        }
    }
}

@Composable
fun GameGameOverOverlay(
    state: GameUIState,
    component: GameComponent,
    useCompactUI: Boolean,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(PokerTheme.colors.oakWood.copy(alpha = RESULTS_SCRIM_ALPHA)),
    ) {
        if (state.game.isGameWon && !PokerTheme.isMotionReduced) {
            CardFountainOverlay(
                cards = state.game.cards,
                theme = state.cardTheme,
                areSuitsMultiColored = state.areSuitsMultiColored,
            )

            ConfettiEffect()
        }

        // Keep the receipt and its controls legible throughout the celebration.
        GameResultsOverlay(
            state = state,
            component = component,
            useCompactUI = useCompactUI,
        )
    }
}

@Composable
private fun BoxScope.GameResultsOverlay(
    state: GameUIState,
    component: GameComponent,
    useCompactUI: Boolean,
) {
    val graph = LocalAppGraph.current
    val audioService = graph.audioService
    val hapticsService = graph.hapticsService
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    ResultsCard(
        isWon = state.game.isGameWon,
        highScore = maxOf(state.game.score, state.bestScore),
        moves = state.game.moves,
        elapsedTimeSeconds = state.elapsedTimeSeconds,
        scoreBreakdown = state.game.scoreBreakdown,
        onPlayAgain = {
            hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
            audioService.playEffect(AudioService.SoundEffect.CLICK)
            component.onRestart()
            audioService.startMusic()
        },
        onShareReplay = {
            audioService.playEffect(AudioService.SoundEffect.CLICK)
            val seed = state.game.seed ?: 0L
            val link =
                "${Constants.DEEP_LINK_PREFIX}?" +
                    "${Constants.QUERY_PARAM_MODE}=${state.game.mode}&" +
                    "${Constants.QUERY_PARAM_PAIRS}=${state.game.pairCount}&" +
                    "${Constants.QUERY_PARAM_SEED}=$seed"
            scope.launch {
                clipboard.setClipEntry(plainTextClipEntry(link))
            }
            hapticsService.vibrateMatch()
        },
        onScoreTick = { hapticsService.vibrateTick() },
        onChipLanded = { index -> audioService.playEffect(AudioService.SoundEffect.PLINK, AudioPitch.chipRate(index)) },
        isNewHighScore = state.isNewHighScore,
        onBackToLobby = {
            audioService.playEffect(AudioService.SoundEffect.CLICK)
            component.onBack()
        },
        onDoubleRewards = { component.onDoubleRewardsAd() },
        canDoubleRewards = state.canDoubleRewards,
        modifier =
            Modifier
                .align(Alignment.Center)
                .widthIn(max = RESULTS_MAX_WIDTH.dp)
                .padding(
                    vertical = if (useCompactUI) PokerTheme.spacing.small else PokerTheme.spacing.large,
                ),
        mode = state.game.mode,
        pairsFound = state.game.cards.count { it.isMatched } / 2,
        totalPairs = state.game.pairCount,
    )
}

@Composable
fun HeatModeTransitionHandler(
    isHeatMode: Boolean,
    onHeatLost: () -> Unit,
) {
    val currentOnHeatLost by rememberUpdatedState(onHeatLost)
    var lastHeatMode by remember { mutableStateOf(isHeatMode) }
    LaunchedEffect(isHeatMode) {
        if (lastHeatMode && !isHeatMode) {
            currentOnHeatLost()
        }
        lastHeatMode = isHeatMode
    }
}

private const val SHAKE_MAX_OFFSET = 20f
private const val SHAKE_MID_OFFSET = 10f
private const val SHAKE_RESET_OFFSET = 0f

suspend fun runShakeAnimation(animatable: Animatable<Float, *>) {
    animatable.animateTo(SHAKE_MAX_OFFSET, spring(stiffness = Spring.StiffnessHigh))
    animatable.animateTo(-SHAKE_MAX_OFFSET, spring(stiffness = Spring.StiffnessHigh))
    animatable.animateTo(SHAKE_MID_OFFSET, spring(stiffness = Spring.StiffnessHigh))
    animatable.animateTo(SHAKE_RESET_OFFSET, spring(stiffness = Spring.StiffnessMedium))
}
