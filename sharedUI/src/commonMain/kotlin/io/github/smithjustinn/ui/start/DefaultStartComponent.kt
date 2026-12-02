package io.github.smithjustinn.ui.start

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnResume
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.utils.componentScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class DefaultStartComponent(
    componentContext: ComponentContext,
    dependencies: StartDependencies,
    isDebugBuild: Boolean,
    private val onNavigateToGame: (
        pairs: Int,
        mode: GameMode,
        difficulty: DifficultyType,
        forceNewGame: Boolean,
    ) -> Unit,
    private val onNavigateToSettings: () -> Unit,
    private val onNavigateToStats: () -> Unit,
    private val onNavigateToShop: () -> Unit,
    private val onNavigateToDebug: () -> Unit,
) : StartComponent,
    ComponentContext by componentContext {
    private val dispatchers = dependencies.dispatchers
    private val scope = lifecycle.componentScope(dispatchers.mainImmediate)

    private val _state = MutableStateFlow(DifficultyState(isDebugMenuAvailable = isDebugBuild))
    override val state: StateFlow<DifficultyState> = _state.asStateFlow()

    private val gameStateRepository = dependencies.gameStateRepository
    private val settingsRepository = dependencies.settingsRepository
    private val dailyChallengeRepository = dependencies.dailyChallengeRepository
    private val logger = dependencies.logger
    private val playerEconomyRepository = dependencies.playerEconomyRepository

    init {
        scope.launch {
            combine(
                playerEconomyRepository.balance,
                playerEconomyRepository.selectedTheme,
                playerEconomyRepository.selectedSkin,
            ) { balance, theme, skin ->
                _state.update {
                    it.copy(
                        totalBalance = balance,
                        cardBackTheme = theme,
                        cardSymbolTheme = skin,
                    )
                }
            }.collect()
        }

        lifecycle.doOnResume { checkSavedGame() }
        observeDailyChallengeStatus()
    }

    @Suppress("TooGenericExceptionCaught")
    private fun checkSavedGame() {
        scope.launch {
            try {
                val savedGame = gameStateRepository.getSavedGameState()
                _state.update {
                    it.copy(
                        hasSavedGame = savedGame != null && !savedGame.gameState.isGameOver,
                        savedGamePairCount = savedGame?.gameState?.pairCount ?: 0,
                        savedGameMode = savedGame?.gameState?.mode ?: GameMode.TIME_ATTACK,
                        savedGameDifficulty = savedGame?.gameState?.difficulty ?: DifficultyType.CASUAL,
                    )
                }
            } catch (e: Exception) {
                logger.e(e) { "Error checking for saved game" }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun observeDailyChallengeStatus() {
        scope.launch {
            try {
                val today = Clock.System.now().toEpochMilliseconds() / MILLIS_PER_DAY

                dailyChallengeRepository.isChallengeCompleted(today).collect { isCompleted ->
                    _state.update { it.copy(isDailyChallengeCompleted = isCompleted) }
                }
            } catch (e: Exception) {
                logger.e(e) { "Error checking daily challenge status" }
            }
        }
    }

    override fun onDifficultySelected(level: DifficultyLevel) {
        _state.update { it.copy(selectedDifficulty = level) }
    }

    override fun onModeSelected(mode: GameMode) {
        _state.update { it.copy(selectedMode = mode) }
    }

    override fun onStartGame() {
        val pairs = state.value.selectedDifficulty.pairs
        val mode = state.value.selectedMode
        val difficulty = state.value.selectedDifficulty.type
        onNavigateToGame(pairs, mode, difficulty, true)
    }

    override fun onResumeGame() {
        if (state.value.hasSavedGame) {
            onNavigateToGame(
                state.value.savedGamePairCount,
                state.value.savedGameMode,
                state.value.savedGameDifficulty,
                false,
            )
        }
    }

    override fun onDailyChallengeClick() {
        if (!state.value.isDailyChallengeCompleted) {
            // Use 8 pairs for Daily Challenge (standard difficulty)
            onNavigateToGame(
                DAILY_CHALLENGE_PAIRS,
                GameMode.DAILY_CHALLENGE,
                DifficultyType.CASUAL,
                true,
            )
        }
    }

    override fun onSettingsClick() {
        onNavigateToSettings()
    }

    override fun onStatsClick() {
        onNavigateToStats()
    }

    override fun onShopClick() {
        onNavigateToShop()
    }

    override fun onDebugClick() {
        onNavigateToDebug()
    }

    override fun onEntranceAnimationCompleted() {
        _state.update { it.copy(shouldAnimateEntrance = false) }
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
        private const val DAILY_CHALLENGE_PAIRS = 8
    }
}
