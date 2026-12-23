package io.github.smithjustinn.ui.game

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.test.BaseComponentTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What a round shows while it is played, and what it pays at the end. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameRoundFeedbackTest : BaseComponentTest() {
    private val scheduler get() = testDispatcher.scheduler

    @BeforeTest
    override fun setUp() {
        super.setUp()
        everySuspend { context.gameStatsRepository.updateStats(any()) } returns Unit
        everySuspend { context.leaderboardRepository.addEntry(any()) } returns Unit
        everySuspend { context.playerEconomyRepository.addCurrency(any()) } returns Unit
    }

    @Test
    fun `a streak turns the heat on in the Daily Challenge and a new deal turns it off`() =
        runTest { lifecycle ->
            val component = start(lifecycle, GameMode.DAILY_CHALLENGE)
            val threshold =
                component.state.value.game.config.heatModeThreshold
            repeat(threshold - 1) { matchNextPair(component) }
            assertFalse(component.state.value.isHeatMode)
            matchNextPair(component)
            assertTrue(component.state.value.isHeatMode)

            component.onRestart()
            scheduler.runCurrent()
            assertFalse(component.state.value.isHeatMode)
        }

    @Test
    fun `the first Daily win of a day pays the bonus and marks the day`() =
        runTest { lifecycle ->
            val component = start(lifecycle, GameMode.DAILY_CHALLENGE)
            win(component)

            val game = component.state.value.game
            assertTrue(game.scoreBreakdown.dailyChallengeBonus > 0)
            verifySuspend(VerifyMode.exactly(1)) {
                context.playerEconomyRepository.addDailyChallengePayout(
                    game.scoreBreakdown.earnedCurrency.toLong(),
                    game.seed!!,
                )
            }
            verifySuspend(VerifyMode.exactly(0)) { context.playerEconomyRepository.addCurrency(any()) }
        }

    @Test
    fun `a Daily replay on the same day pays its score without the bonus`() =
        runTest { lifecycle ->
            everySuspend { context.playerEconomyRepository.isDailyBonusPaid(any()) } returns true
            val component = start(lifecycle, GameMode.DAILY_CHALLENGE)
            win(component)

            val breakdown = component.state.value.game.scoreBreakdown
            assertEquals(0, breakdown.dailyChallengeBonus)
            verifySuspend(VerifyMode.exactly(1)) {
                context.playerEconomyRepository.addCurrency(breakdown.earnedCurrency.toLong())
            }
            verifySuspend(VerifyMode.exactly(0)) {
                context.playerEconomyRepository.addDailyChallengePayout(any(), any())
            }
        }

    @Test
    fun `a second time gain stays up for its full time`() =
        runTest { lifecycle ->
            val component = start(lifecycle, GameMode.TIME_ATTACK)
            matchNextPair(component)
            scheduler.advanceTimeBy(GameConstants.UI_FEEDBACK_DURATION_MS - 100)
            matchNextPair(component)
            scheduler.advanceTimeBy(200)
            scheduler.runCurrent()
            assertTrue(component.state.value.showTimeGain)
            scheduler.advanceTimeBy(GameConstants.UI_FEEDBACK_DURATION_MS)
            assertFalse(component.state.value.showTimeGain)
        }

    private fun matchNextPair(component: DefaultGameComponent) {
        component.state.value.game.cards
            .filterNot { it.isMatched }
            .groupBy { it.suit to it.rank }
            .values
            .first()
            .forEach { card ->
                component.onFlipCard(card.id)
                scheduler.runCurrent()
            }
    }

    private fun win(component: DefaultGameComponent) {
        repeat(component.state.value.game.pairCount) { matchNextPair(component) }
        assertTrue(component.state.value.game.isGameWon)
    }

    private fun start(
        lifecycle: Lifecycle,
        mode: GameMode,
    ): DefaultGameComponent =
        DefaultGameComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            dependencies = context.gameDependencies,
            args = GameArgs(8, mode, DifficultyType.CASUAL, forceNewGame = true),
            onBackClicked = {},
        ).also { scheduler.runCurrent() }
}
