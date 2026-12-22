package io.github.smithjustinn.ui.root

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.SavedGame
import io.github.smithjustinn.test.BaseComponentTest
import io.github.smithjustinn.ui.game.GameComponent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals

/** Android can close the app in the background and rebuild its screens later; the game must carry on. */
@OptIn(ExperimentalCoroutinesApi::class)
class GameRestoreTest : BaseComponentTest() {
    @Test
    fun `a new game carries on after the system closes the app`() =
        runTest { lifecycle ->
            val screens = startGameThenClose(lifecycle, GameMode.TIME_ATTACK, DifficultyType.CASUAL)
            saveInDatabase(GameMode.TIME_ATTACK)

            withRestoredGame(screens) { game ->
                assertEquals(SAVED_MOVES, game.state.value.game.moves)
                assertEquals(SAVED_TIME, game.state.value.elapsedTimeSeconds)
            }
        }

    @Test
    fun `a Daily Challenge carries on whichever difficulty was selected in the lobby`() =
        runTest { lifecycle ->
            val screens = startGameThenClose(lifecycle, GameMode.DAILY_CHALLENGE, DifficultyType.SHARK)
            saveInDatabase(GameMode.DAILY_CHALLENGE)

            withRestoredGame(screens) { game ->
                assertEquals(SAVED_MOVES, game.state.value.game.moves)
            }
        }

    @Test
    fun `restarting a restored game still deals a new one`() =
        runTest { lifecycle ->
            val screens = startGameThenClose(lifecycle, GameMode.TIME_ATTACK, DifficultyType.CASUAL)
            saveInDatabase(GameMode.TIME_ATTACK)

            withRestoredGame(screens) { game ->
                game.onRestart()
                testDispatcher.scheduler.runCurrent()
                assertEquals(0, game.state.value.game.moves)
            }
        }

    @Test
    fun `starting a new game still ignores an older save`() =
        runTest { lifecycle ->
            saveInDatabase(GameMode.TIME_ATTACK)
            val root = createRoot(lifecycle, StateKeeperDispatcher())
            root.start(GameMode.TIME_ATTACK, DifficultyType.CASUAL)

            assertEquals(
                0,
                root
                    .activeGame()
                    .state.value.game.moves,
            )
        }

    private fun startGameThenClose(
        lifecycle: LifecycleRegistry,
        mode: GameMode,
        difficulty: DifficultyType,
    ): SerializableContainer {
        val stateKeeper = StateKeeperDispatcher()
        createRoot(lifecycle, stateKeeper).start(mode, difficulty)
        return stateKeeper.save().also { lifecycle.destroy() }
    }

    private fun withRestoredGame(
        screens: SerializableContainer,
        block: (GameComponent) -> Unit,
    ) {
        val lifecycle = LifecycleRegistry()
        lifecycle.resume()
        try {
            val root = createRoot(lifecycle, StateKeeperDispatcher(screens))
            testDispatcher.scheduler.runCurrent()
            block(root.activeGame())
        } finally {
            lifecycle.destroy()
        }
    }

    private fun createRoot(
        lifecycle: Lifecycle,
        stateKeeper: StateKeeperDispatcher,
    ) = DefaultRootComponent(
        componentContext = DefaultComponentContext(lifecycle = lifecycle, stateKeeper = stateKeeper),
        appGraph = context.appGraph,
    )

    private fun RootComponent.start(
        mode: GameMode,
        difficulty: DifficultyType,
    ) {
        testDispatcher.scheduler.runCurrent()
        val lobby = (childStack.value.active.instance as RootComponent.Child.Start).component
        lobby.onModeSelected(mode)
        lobby.onDifficultySelected(DifficultyLevel.defaultLevels.first { it.type == difficulty })
        lobby.onStartGame()
        testDispatcher.scheduler.runCurrent()
    }

    private fun RootComponent.activeGame(): GameComponent {
        val child = childStack.value.active.instance as RootComponent.Child.Game
        return child.component
    }

    private fun saveInDatabase(mode: GameMode) {
        val game =
            MemoryGameState(pairCount = 8, mode = mode, difficulty = DifficultyType.CASUAL, moves = SAVED_MOVES)
        everySuspend { context.gameStateRepository.getSavedGameState() } returns SavedGame(game, SAVED_TIME)
    }

    private companion object {
        const val SAVED_MOVES = 5
        const val SAVED_TIME = 17L
    }
}
