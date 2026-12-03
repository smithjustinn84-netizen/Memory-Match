package io.github.smithjustinn.ui.start

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.Lifecycle
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.verifySuspend
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.SavedGame
import io.github.smithjustinn.test.BaseComponentTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StartComponentTest : BaseComponentTest() {
    private lateinit var component: DefaultStartComponent
    private var navigatedToGame: GameNavArgs? = null
    private var navigatedToSettings = false
    private var navigatedToStats = false
    private var navigatedToShop = false
    private var navigatedToDebug = false

    @Test
    fun `initial state is correct`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.state.test {
                val state = awaitItem()
                assertEquals(DifficultyLevel.defaultLevels.size, state.difficulties.size)
                assertEquals(DifficultyLevel.defaultLevels[1].pairs, state.selectedDifficulty.pairs)
                assertFalse(state.hasSavedGame)
                assertEquals(GameMode.TIME_ATTACK, state.selectedMode)
                assertTrue(state.isMusicEnabled)
            }
        }

    @Test
    fun `onDifficultySelected updates state`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            val newDifficulty = DifficultyLevel.defaultLevels[0]
            component.state.test {
                awaitItem() // Initial state
                component.onDifficultySelected(newDifficulty)
                val newState = awaitItem()
                assertEquals(newDifficulty.pairs, newState.selectedDifficulty.pairs)
            }
        }

    @Test
    fun `onModeSelected updates state`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            val newMode = GameMode.DAILY_CHALLENGE
            component.state.test {
                awaitItem() // Initial state
                component.onModeSelected(newMode)
                val newState = awaitItem()
                assertEquals(newMode, newState.selectedMode)
            }
        }

    @Test
    fun `initial state reflects current balance`() =
        runTest { lifecycle ->
            every { context.playerEconomyRepository.balance } returns MutableStateFlow(5000L)
            every { context.playerEconomyRepository.selectedTheme } returns
                MutableStateFlow(CardBackTheme.PATTERN)
            every { context.playerEconomyRepository.selectedSkin } returns
                MutableStateFlow(CardSymbolTheme.POKER)

            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.state.test {
                val state = awaitItem()
                assertEquals(5000L, state.totalBalance)
                assertEquals(CardBackTheme.PATTERN, state.cardBackTheme)
                assertEquals(CardSymbolTheme.POKER, state.cardSymbolTheme)
            }
        }

    @Test
    fun `state updates when selected theme or skin changes`() =
        runTest { lifecycle ->
            val themeFlow = MutableStateFlow(CardBackTheme.GEOMETRIC)
            val skinFlow = MutableStateFlow(CardSymbolTheme.CLASSIC)
            every { context.playerEconomyRepository.selectedTheme } returns themeFlow
            every { context.playerEconomyRepository.selectedSkin } returns skinFlow

            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.state.test {
                val initial = awaitItem()
                assertEquals(CardBackTheme.GEOMETRIC, initial.cardBackTheme)
                assertEquals(CardSymbolTheme.CLASSIC, initial.cardSymbolTheme)

                themeFlow.value = CardBackTheme.POKER
                val stateAfterTheme = awaitItem()
                assertEquals(CardBackTheme.POKER, stateAfterTheme.cardBackTheme)

                skinFlow.value = CardSymbolTheme.MINIMAL
                val stateAfterSkin = awaitItem()
                assertEquals(
                    CardSymbolTheme.MINIMAL,
                    stateAfterSkin.cardSymbolTheme,
                )
            }
        }

    @Test
    fun `Checks saved game on init and updates state when game exists`() =
        runTest { lifecycle ->
            val savedGame =
                MemoryGameState(pairCount = 12, mode = GameMode.TIME_ATTACK, isGameOver = false)
            everySuspend { context.gameStateRepository.getSavedGameState() } returns
                SavedGame(savedGame, 100L)

            component = createDefaultComponent(lifecycle)

            component.state.test {
                // The initial state before checkSavedGame finishes
                val initial = awaitItem()
                assertFalse(initial.hasSavedGame)

                testDispatcher.scheduler.runCurrent()

                val updated = expectMostRecentItem()
                assertTrue(updated.hasSavedGame)
                assertEquals(12, updated.savedGamePairCount)
                assertEquals(GameMode.TIME_ATTACK, updated.savedGameMode)
            }
        }

    @Test
    fun `onStartGame triggers navigation callback`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onDifficultySelected(DifficultyLevel.defaultLevels[2]) // 10 pairs
            component.onModeSelected(GameMode.DAILY_CHALLENGE)
            testDispatcher.scheduler.runCurrent()

            component.onStartGame()
            assertEquals(GameNavArgs(10, GameMode.DAILY_CHALLENGE, DifficultyType.MASTER, true), navigatedToGame)
        }

    @Test
    fun `onResumeGame triggers navigation callback if saved game exists`() =
        runTest { lifecycle ->
            val savedGame =
                MemoryGameState(pairCount = 12, mode = GameMode.TIME_ATTACK, isGameOver = false)
            everySuspend { context.gameStateRepository.getSavedGameState() } returns
                SavedGame(savedGame, 100L)

            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onResumeGame()
            assertEquals(GameNavArgs(12, GameMode.TIME_ATTACK, DifficultyType.CASUAL, false), navigatedToGame)
        }

    @Test
    fun `onSettingsClick triggers navigation callback`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onSettingsClick()
            assertTrue(navigatedToSettings)
        }

    @Test
    fun `onStatsClick triggers navigation callback`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onStatsClick()
            assertTrue(navigatedToStats)
        }

    @Test
    fun `onShopClick triggers navigation callback`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onShopClick()
            assertTrue(navigatedToShop)
        }

    @Test
    fun `onDebugClick triggers navigation callback`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onDebugClick()
            assertTrue(navigatedToDebug)
        }

    @Test
    fun `onEntranceAnimationCompleted updates shouldAnimateEntrance to false`() =
        runTest { lifecycle ->
            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.state.test {
                val initialState = awaitItem()
                assertTrue(initialState.shouldAnimateEntrance)

                component.onEntranceAnimationCompleted()

                val updatedState = awaitItem()
                assertFalse(updatedState.shouldAnimateEntrance)
            }
        }

    @Test
    fun `debug menu is only available in debug builds`() =
        runTest { lifecycle ->
            assertTrue(createDefaultComponent(lifecycle, isDebugBuild = true).state.value.isDebugMenuAvailable)
            assertFalse(createDefaultComponent(lifecycle, isDebugBuild = false).state.value.isDebugMenuAvailable)
        }

    @Test
    fun `state updates when music enabled setting changes`() =
        runTest { lifecycle ->
            val musicEnabledFlow = MutableStateFlow(true)
            every { context.settingsRepository.isMusicEnabled } returns musicEnabledFlow

            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.state.test {
                assertTrue(awaitItem().isMusicEnabled)

                musicEnabledFlow.value = false
                assertFalse(awaitItem().isMusicEnabled)

                musicEnabledFlow.value = true
                assertTrue(awaitItem().isMusicEnabled)

                expectNoEvents()
            }
        }

    @Test
    fun `onToggleMusic disables music when currently enabled`() =
        runTest { lifecycle ->
            every { context.settingsRepository.isMusicEnabled } returns MutableStateFlow(true)
            everySuspend { context.settingsRepository.setMusicEnabled(any()) } returns Unit

            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onToggleMusic()
            testDispatcher.scheduler.runCurrent()

            verifySuspend { context.settingsRepository.setMusicEnabled(false) }
        }

    @Test
    fun `onToggleMusic enables music when currently disabled`() =
        runTest { lifecycle ->
            every { context.settingsRepository.isMusicEnabled } returns MutableStateFlow(false)
            everySuspend { context.settingsRepository.setMusicEnabled(any()) } returns Unit

            component = createDefaultComponent(lifecycle)
            testDispatcher.scheduler.runCurrent()

            component.onToggleMusic()
            testDispatcher.scheduler.runCurrent()

            verifySuspend { context.settingsRepository.setMusicEnabled(true) }
        }

    private fun createDefaultComponent(
        lifecycle: Lifecycle,
        isDebugBuild: Boolean = false,
    ): DefaultStartComponent =
        DefaultStartComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            dependencies = context.startDependencies,
            isDebugBuild = isDebugBuild,
            onNavigateToGame = { pairs, mode, difficulty, isNewGame ->
                navigatedToGame = GameNavArgs(pairs, mode, difficulty, isNewGame)
            },
            onNavigateToSettings = { navigatedToSettings = true },
            onNavigateToStats = { navigatedToStats = true },
            onNavigateToShop = { navigatedToShop = true },
            onNavigateToDebug = { navigatedToDebug = true },
        )
}

data class GameNavArgs(
    val pairs: Int,
    val mode: GameMode,
    val difficulty: DifficultyType,
    val isNewGame: Boolean,
)
