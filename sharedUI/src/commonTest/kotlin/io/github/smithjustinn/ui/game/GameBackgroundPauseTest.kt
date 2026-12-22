package io.github.smithjustinn.ui.game

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.stop
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.test.BaseComponentTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Nothing in a game may move on while the app is in the background. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameBackgroundPauseTest : BaseComponentTest() {
    private val scheduler get() = testDispatcher.scheduler

    @Test
    fun `the clock stops in the background and carries on afterwards`() =
        runTest { lifecycle ->
            val component = startGame(lifecycle)
            advance(2_500)
            val timeLeft = component.state.value.elapsedTimeSeconds

            lifecycle.stop()
            advance(AWAY_MS)
            assertEquals(timeLeft, component.state.value.elapsedTimeSeconds)
            assertFalse(component.state.value.game.isGameOver)

            lifecycle.resume()
            advance(2_000)
            assertEquals(timeLeft - 2, component.state.value.elapsedTimeSeconds)
        }

    @Test
    fun `the clock keeps running when the app only loses focus`() =
        runTest { lifecycle ->
            val component = startGame(lifecycle)
            advance(500)
            val timeLeft = component.state.value.elapsedTimeSeconds

            lifecycle.onPause()
            advance(2_000)
            assertEquals(timeLeft - 2, component.state.value.elapsedTimeSeconds)
            lifecycle.onResume()
        }

    @Test
    fun `the peek waits for the player to come back`() =
        runTest { lifecycle ->
            every { context.settingsRepository.isPeekEnabled } returns MutableStateFlow(true)
            val component = startGame(lifecycle)
            advance(1_500)
            assertEquals(2, component.state.value.peekCountdown)

            lifecycle.stop()
            advance(AWAY_MS)
            assertTrue(component.state.value.isPeeking)
            assertEquals(2, component.state.value.peekCountdown)

            lifecycle.resume()
            advance(2_100)
            assertFalse(component.state.value.isPeeking)
        }

    @Test
    fun `a mismatch is settled only after the player comes back`() =
        runTest { lifecycle ->
            val component = startGame(lifecycle)
            val cards = component.state.value.game.cards
            val first = cards.first()
            val second = cards.first { it.rank != first.rank }
            component.onFlipCard(first.id)
            component.onFlipCard(second.id)
            advance(100)
            val timeLeft = component.state.value.elapsedTimeSeconds

            lifecycle.stop()
            advance(AWAY_MS)
            assertEquals(
                2,
                component.state.value.game.cards
                    .count { it.isFaceUp },
            )
            assertEquals(timeLeft, component.state.value.elapsedTimeSeconds)

            lifecycle.resume()
            advance(1_100)
            assertEquals(
                0,
                component.state.value.game.cards
                    .count { it.isFaceUp },
            )
        }

    @Test
    fun `the exact time is saved on the way to the background`() =
        runTest { lifecycle ->
            var savedTime: Long? = null
            everySuspend { context.gameStateRepository.saveGameState(any(), any()) } calls { (_: Any, time: Long) ->
                savedTime = time
            }
            val component = startGame(lifecycle)
            // Between the debounced clock saves, which run every two seconds.
            advance(3_500)

            lifecycle.stop()
            scheduler.runCurrent()
            assertEquals(component.state.value.elapsedTimeSeconds, savedTime)
            lifecycle.resume()
        }

    private fun advance(millis: Long) {
        scheduler.advanceTimeBy(millis)
        scheduler.runCurrent()
    }

    private fun startGame(lifecycle: Lifecycle): DefaultGameComponent =
        DefaultGameComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            dependencies = context.gameDependencies,
            args =
                GameArgs(
                    pairCount = 8,
                    mode = GameMode.TIME_ATTACK,
                    difficulty = DifficultyType.CASUAL,
                    forceNewGame = true,
                ),
            onBackClicked = {},
        ).also { scheduler.runCurrent() }

    private companion object {
        /** Longer than any Time Attack clock. */
        const val AWAY_MS = 300_000L
    }
}
