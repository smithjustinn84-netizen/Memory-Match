package io.github.smithjustinn.ui.game

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.GameStats
import io.github.smithjustinn.domain.models.LeaderboardEntry
import io.github.smithjustinn.test.BaseComponentTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A finished game is judged against the record it will be saved under. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameBestScoreTest : BaseComponentTest() {
    private val scheduler get() = testDispatcher.scheduler
    private val savedEntries = mutableListOf<LeaderboardEntry>()

    @Test
    fun `a Daily Challenge ignores the best score of the difficulty picked in the lobby`() =
        runTest { lifecycle ->
            givenBestScores(daily = 10, shark = UNBEATABLE)
            val component = startDailyWithSharkSelected(lifecycle)
            assertEquals(10, component.state.value.bestScore)

            win(component)

            assertTrue(component.state.value.isNewHighScore)
            assertEquals(GameMode.DAILY_CHALLENGE, savedEntries.single().gameMode)
            assertEquals(8, savedEntries.single().pairCount)
        }

    @Test
    fun `a Daily Challenge below its own best is not a new high score`() =
        runTest { lifecycle ->
            givenBestScores(daily = UNBEATABLE, shark = 10)
            val component = startDailyWithSharkSelected(lifecycle)
            assertEquals(UNBEATABLE, component.state.value.bestScore)

            win(component)

            assertFalse(component.state.value.isNewHighScore)
        }

    private fun givenBestScores(
        daily: Int,
        shark: Int,
    ) {
        every { context.gameStatsRepository.getStats(any(), any()) } calls { (pairCount: Int, mode: GameMode) ->
            val best =
                when (pairCount to mode) {
                    8 to GameMode.DAILY_CHALLENGE -> daily
                    12 to GameMode.TIME_ATTACK -> shark
                    else -> null
                }
            flowOf(best?.let { GameStats(pairCount = pairCount, gameMode = mode, bestScore = it) })
        }
        everySuspend { context.gameStatsRepository.updateStats(any()) } returns Unit
        everySuspend { context.leaderboardRepository.addEntry(any()) } calls { (entry: LeaderboardEntry) ->
            savedEntries += entry
        }
        everySuspend { context.playerEconomyRepository.addCurrency(any()) } returns Unit
    }

    private fun win(component: DefaultGameComponent) {
        val pairs =
            component.state.value.game.cards
                .groupBy { it.suit to it.rank }
                .values
        pairs.forEach { pair ->
            pair.forEach { card ->
                component.onFlipCard(card.id)
                scheduler.runCurrent()
            }
        }
        assertTrue(component.state.value.game.isGameWon)
    }

    private fun startDailyWithSharkSelected(lifecycle: Lifecycle): DefaultGameComponent =
        DefaultGameComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            dependencies = context.gameDependencies,
            args =
                GameArgs(
                    pairCount = 12,
                    mode = GameMode.DAILY_CHALLENGE,
                    difficulty = DifficultyType.SHARK,
                    forceNewGame = true,
                ),
            onBackClicked = {},
        ).also { scheduler.runCurrent() }

    private companion object {
        const val UNBEATABLE = 1_000_000_000
    }
}
