package io.github.smithjustinn.theme

import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.mokkery.MockMode
import dev.mokkery.mock
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.ui.components.AuroraEffect
import io.github.smithjustinn.ui.components.CardRoomTableBackground
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.game.components.cards.MatchFoil
import io.github.smithjustinn.ui.game.components.cards.ShimmerEffect
import io.github.smithjustinn.ui.game.components.effects.HeatFlames
import io.github.smithjustinn.ui.game.components.grid.GridBackground
import io.github.smithjustinn.ui.game.components.hud.ComboBadge
import io.github.smithjustinn.ui.game.components.hud.ComboBadgeState
import io.github.smithjustinn.ui.game.components.hud.GameTopBar
import io.github.smithjustinn.ui.game.components.hud.GameTopBarState
import io.github.smithjustinn.ui.game.components.hud.MutatorIndicators
import io.github.smithjustinn.ui.start.components.HeroCardShowcase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Every endless animation, in motion and then held still by the system's reduced-motion setting. */
@OptIn(ExperimentalTestApi::class)
class ReducedMotionTest {
    @Test
    fun auroraHoldsStill() = assertHoldsStill { AuroraEffect() }

    @Test
    fun cardRoomBackdropHoldsStill() = assertHoldsStill { CardRoomTableBackground() }

    @Test
    fun heroCardsHoldStill() =
        assertHoldsStill {
            HeroCardShowcase(cardWidth = 90.dp, introTimeProvider = {
                SETTLED_INTRO_MS
            }, isInteractive = true, onFlourishTrigger = {})
        }

    @Test
    fun buttonSheenHoldsStill() = assertHoldsStill { PokerButton("Play", {}, isPrimary = true, showSheen = true) }

    @Test
    fun tableLightingHoldsStill() = assertHoldsStill { GridBackground() }

    @Test
    fun flamesHoldStill() = assertHoldsStill { HeatFlames(isVisible = true, height = 200.dp) }

    @Test
    fun matchFoilHoldsStill() = assertHoldsStill { MatchFoil() }

    @Test
    fun shimmerHoldsStill() = assertHoldsStill { ShimmerEffect() }

    @Test
    fun mutatorPlaquesHoldStill() {
        val mutators = setOf(DailyChallengeMutator.MIRAGE)
        assertHoldsStill { MutatorIndicators(activeMutators = mutators) }
    }

    @Test
    fun comboBadgeHoldsStill() =
        assertHoldsStill {
            ComboBadge(
                state = ComboBadgeState(combo = 3, isHeatMode = true),
                infiniteTransition = rememberInfiniteTransition(),
            )
        }

    @Test
    fun lowTimeWarningHoldsStill() =
        assertHoldsStill {
            GameTopBar(
                state = GameTopBarState(time = 4, maxTime = 60, isLowTime = true, isCriticalTime = true),
                onBackClick = {},
                onRestartClick = {},
                onMuteClick = {},
            )
        }

    /** Left to itself Compose would stop on the target value: here, a warning at half strength. */
    @Test
    fun aStilledLoopRestsOnItsChosenFrame() =
        runComposeUiTest(ComposeUiTestConfig(effectContext = Setting(0f))) {
            var alpha = 0f
            show {
                val loop = infiniteRepeatable<Float>(tween(durationMillis = 800))
                alpha = rememberInfiniteTransition().animateFloatOrStill(1f, 0.8f, 0.5f, loop).value
            }
            assertEquals(1f, alpha)
        }

    @Test
    fun aChangeOfTheSettingIsFollowedWhileRunning() {
        val setting = Setting(1f)
        runComposeUiTest(ComposeUiTestConfig(effectContext = setting)) {
            show { CardRoomTableBackground() }
            assertTrue(isMoving())
            setting.scaleFactor = 0f
            mainClock.advanceTimeBy(FRAME_MS)
            assertFalse(isMoving(), "Should stop when the setting is turned on")
            setting.scaleFactor = 1f
            mainClock.advanceTimeBy(FRAME_MS)
            assertTrue(isMoving(), "Should start again when it is turned off")
        }
    }

    private class Setting(
        initial: Float,
    ) : MotionDurationScale {
        override var scaleFactor by mutableFloatStateOf(initial)
    }

    private fun assertHoldsStill(content: @Composable () -> Unit) {
        runComposeUiTest(ComposeUiTestConfig(effectContext = Setting(1f))) {
            show(content)
            assertTrue(isMoving(), "The animation should run when motion is wanted")
        }
        runComposeUiTest(ComposeUiTestConfig(effectContext = Setting(0f))) {
            show(content)
            assertFalse(isMoving(), "The animation should hold still when motion is reduced")
        }
    }

    private fun ComposeUiTest.show(content: @Composable () -> Unit) {
        mainClock.autoAdvance = false
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalAppGraph provides mock<AppGraph>(MockMode.autofill)) {
                    Box(Modifier.testTag(TAG).size(STAGE_DP.dp)) { content() }
                }
            }
        }
        mainClock.advanceTimeBy(SETTLE_MS)
    }

    /** Compares frames at uneven gaps, so a loop is not caught twice at the same point. */
    private fun ComposeUiTest.isMoving(): Boolean {
        val first = pixels()
        return GAPS_MS.any { gap ->
            mainClock.advanceTimeBy(gap)
            !first.contentEquals(pixels())
        }
    }

    private fun ComposeUiTest.pixels() =
        onNodeWithTag(TAG)
            .captureToImage()
            .toPixelMap()
            .buffer
            .copyOf()

    private companion object {
        const val TAG = "stage"
        const val STAGE_DP = 300
        const val SETTLED_INTRO_MS = 10_000f
        const val SETTLE_MS = 1_200L
        const val FRAME_MS = 48L
        val GAPS_MS = listOf(170L, 430L, 710L, 1_130L, 1_900L, 3_300L)
    }
}
