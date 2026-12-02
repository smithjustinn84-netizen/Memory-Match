package io.github.smithjustinn.ui.game

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import io.github.smithjustinn.domain.GameAction
import io.github.smithjustinn.domain.GameEffect
import io.github.smithjustinn.domain.GameStateMachine
import io.github.smithjustinn.domain.TimeAttackLogic
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.SavedGame
import io.github.smithjustinn.domain.models.ShopItem
import io.github.smithjustinn.domain.services.MatchEvaluator
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.ad_unit_id
import io.github.smithjustinn.utils.Constants
import io.github.smithjustinn.utils.componentScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

class DefaultGameComponent(
    componentContext: ComponentContext,
    private val dependencies: GameDependencies,
    private val args: GameArgs,
    private val onBackClicked: () -> Unit,
) : GameComponent,
    ComponentContext by componentContext {
    private val dispatchers = dependencies.dispatchers
    private val scope = lifecycle.componentScope(dispatchers.mainImmediate)

    private var gameSessionJob: Job? = null
    private val activeGameScope: CoroutineScope?
        get() = gameSessionJob?.let { CoroutineScope(scope.coroutineContext + it) }

    private val _state = MutableStateFlow(GameUIState())
    override val state: StateFlow<GameUIState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<GameUiEvent>(extraBufferCapacity = 64)
    override val events: Flow<GameUiEvent> = _events.asSharedFlow()

    private var gameStateMachine: GameStateMachine? = null
    private var lastAdShownTimestamp: Long = 0L
    private var lastEarnedAmount: Long = 0
    private var hasDoubledRewards: Boolean = false

    init {
        registerLifecycleObservers()
        initializeGame()
    }

    private fun registerLifecycleObservers() {
        lifecycle.doOnDestroy {
            scope.launch {
                gameStateMachine?.flush()
            }
        }
    }

    private fun initializeGame() {
        scope.launch {
            val settingsFlow = createSettingsFlow()

            launch { collectSettings(settingsFlow) }

            settingsFlow.first() // Wait for first emission

            startGame(args)

            val shopItems = dependencies.shopItemRepository.getShopItems()

            launch { observeGameStats() }

            launch { initializeAds() }

            observeTheme(shopItems)
        }
    }

    private fun createSettingsFlow(): Flow<GameSettingsState> {
        val settings = dependencies.settingsRepository
        val unlockedIds = dependencies.playerEconomyRepository.unlockedItemIds

        val validThirdEye =
            combine(settings.isThirdEyeEnabled, unlockedIds) { enabled, ids ->
                enabled && ids.contains(Constants.FEATURE_THIRD_EYE)
            }

        val validHeatShield =
            combine(settings.isHeatShieldEnabled, unlockedIds) { enabled, ids ->
                enabled && ids.contains(Constants.FEATURE_HEAT_SHIELD)
            }

        return combine(
            settings.isPeekEnabled,
            settings.isWalkthroughCompleted,
            settings.isMusicEnabled,
            settings.isSoundEnabled,
            validThirdEye,
            validHeatShield,
        ) { values: Array<Boolean> ->
            GameSettingsState(
                peek = values[0],
                walkthrough = values[1],
                music = values[2],
                sound = values[3],
                thirdEye = values[4],
                heatShield = values[5],
            )
        }
    }

    private suspend fun collectSettings(settingsFlow: Flow<GameSettingsState>) {
        settingsFlow.collect { settingsState ->
            _state.update {
                it.copy(
                    isPeekFeatureEnabled = settingsState.peek,
                    showWalkthrough = !settingsState.walkthrough,
                    isMusicEnabled = settingsState.music,
                    isSoundEnabled = settingsState.sound,
                    isThirdEyeEnabled = settingsState.thirdEye,
                    isHeatShieldEnabled = settingsState.heatShield,
                )
            }
        }
    }

    private suspend fun observeGameStats() {
        dependencies.gameStatsRepository.getAllStats().collect { statsList ->
            val totalGames = statsList.sumOf { it.gamesPlayed }
            _state.update { it.copy(totalGamesPlayed = totalGames) }
        }
    }

    private suspend fun initializeAds() {
        val adUnitId =
            @Suppress("TooGenericExceptionCaught")
            try {
                getString(Res.string.ad_unit_id)
            } catch (e: Exception) {
                dependencies.logger.w(e) { "Failed to load ad unit ID" }
                return
            }

        // Observe ad loaded state and update UI
        scope.launch {
            dependencies.adService.isAdLoaded.collect {
                updateAdAvailability()
            }
        }

        dependencies.adService.loadRewardedAd(adUnitId)
    }

    private suspend fun observeTheme(shopItems: List<ShopItem>) {
        combine(
            dependencies.playerEconomyRepository.selectedThemeId,
            dependencies.playerEconomyRepository.selectedSkin,
            dependencies.settingsRepository.areSuitsMultiColored,
        ) { themeId: String, skin: CardSymbolTheme, multiColor: Boolean ->
            val theme = CardBackTheme.fromIdOrName(themeId)
            val hexColor = shopItems.find { item -> item.id == themeId }?.hexColor
            _state.update {
                it.copy(
                    cardTheme = CardTheme(back = theme, skin = skin, backColorHex = hexColor),
                    areSuitsMultiColored = multiColor,
                )
            }
        }.collect()
    }

    @Suppress("TooGenericExceptionCaught")
    private fun startGame(args: GameArgs) {
        // Cancel any existing game session to prevent state/timer leaks
        val oldMachine = gameStateMachine
        gameSessionJob?.cancel()

        val newJob = Job(scope.coroutineContext[Job])
        gameSessionJob = newJob

        // Flush the old machine state in the background using application scope
        // to ensure it completes even if this component is being destroyed.
        oldMachine?.let { machine ->
            dependencies.applicationScope.launch(dispatchers.io) {
                machine.flush()
            }
        }
        // Create a temporary scope reference for initialization
        val gameScope = CoroutineScope(scope.coroutineContext + newJob)

        gameScope.launch {
            try {
                loadGameStats(args.pairCount)
                val initResult = initializeGameState(args)
                setupUIState(initResult.state, initResult.initialTime, args)
                startStateMachine(initResult.state, initResult.initialTime, initResult.isResumed)
                handleGameStartSequence(initResult.isResumed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                dependencies.logger.e(e) { "Error starting game" }
            }
        }
    }

    private fun loadGameStats(pairCount: Int) {
        activeGameScope?.launch {
            dependencies.getGameStatsUseCase(pairCount).collect { stats ->
                _state.update {
                    it.copy(
                        bestScore = stats?.bestScore ?: 0,
                        bestTimeSeconds = stats?.bestTimeSeconds ?: 0,
                    )
                }
            }
        }
    }

    private suspend fun initializeGameState(args: GameArgs): GameInitResult {
        val savedGame = if (args.forceNewGame) null else dependencies.getSavedGameUseCase()
        return if (savedGame != null && isSavedGameValid(savedGame, args.pairCount, args.mode, args.difficulty)) {
            GameInitResult(savedGame.gameState, savedGame.elapsedTimeSeconds, isResumed = true)
        } else {
            val newState = setupNewGame(args.pairCount, args.mode, args.difficulty, args.seed)
            val initialTime =
                if (args.mode == GameMode.TIME_ATTACK) {
                    TimeAttackLogic.calculateInitialTime(args.pairCount, newState.config)
                } else {
                    0L
                }
            GameInitResult(newState, initialTime, isResumed = false)
        }
    }

    private fun setupUIState(
        initialState: MemoryGameState,
        initialTime: Long,
        args: GameArgs,
    ) {
        val maxTime =
            if (args.mode == GameMode.TIME_ATTACK) {
                TimeAttackLogic.calculateInitialTime(args.pairCount, initialState.config)
            } else {
                0L
            }
        _state.update {
            it.copy(
                game = initialState,
                elapsedTimeSeconds = initialTime,
                maxTimeSeconds = maxTime,
                isHeatMode = initialState.comboMultiplier >= initialState.config.heatModeThreshold,
            )
        }
    }

    private fun startStateMachine(
        initialState: MemoryGameState,
        initialTime: Long,
        isResumed: Boolean,
    ) {
        val sessionScope = activeGameScope ?: return

        gameStateMachine =
            GameStateMachine(
                scope = sessionScope,
                dispatchers = dispatchers,
                initialState = initialState,
                initialTimeSeconds = initialTime,
                onSaveState = { state, time -> saveGame(state, time) },
                isResumed = isResumed,
            ).also { machine ->
                sessionScope.launch {
                    machine.state.collectLatest { gameState ->
                        _state.update { it.copy(game = gameState) }
                    }
                }
                sessionScope.launch {
                    machine.state
                        .map { it.matchComment }
                        .distinctUntilChanged()
                        .collectLatest { comment ->
                            if (comment != null) {
                                delay(GameConstants.COMMENT_DURATION_MS)
                                machine.dispatch(GameAction.ClearComment)
                            }
                        }
                }
                sessionScope.launch { machine.effects.collect { effect -> handleEffect(effect) } }
            }
    }

    private fun handleGameStartSequence(isResumed: Boolean) {
        val currentState = _state.value
        when {
            currentState.showWalkthrough -> { /* Walkthrough handles it */ }

            currentState.isPeekFeatureEnabled && (!isResumed || currentState.game.moves == 0) -> {
                startPeekSequence()
            }

            else -> {
                gameStateMachine?.dispatch(GameAction.StartGame)
            }
        }
    }

    private fun startPeekSequence() {
        activeGameScope?.launch {
            _state.update {
                it.copy(isPeeking = true, peekCountdown = GameConstants.PEEK_DURATION_SECONDS)
            }

            for (i in GameConstants.PEEK_DURATION_SECONDS downTo 1) {
                _state.update { it.copy(peekCountdown = i) }
                _events.tryEmit(GameUiEvent.VibrateTick)
                delay(GameConstants.PEEK_COUNTDOWN_DELAY_MS)
            }

            _state.update { it.copy(isPeeking = false, peekCountdown = 0) }
            _events.emit(GameUiEvent.PlayFlip)
            gameStateMachine?.dispatch(GameAction.StartGame)
        }
    }

    private fun setupNewGame(
        pairCount: Int,
        mode: GameMode,
        difficulty: DifficultyType,
        seed: Long?,
    ): MemoryGameState {
        val initialState =
            dependencies
                .startNewGameUseCase(
                    pairCount = pairCount,
                    mode = mode,
                    difficulty = difficulty,
                    isHeatShieldEnabled = _state.value.isHeatShieldEnabled,
                    seed = seed,
                )

        _events.tryEmit(GameUiEvent.PlayDeal)
        return initialState
    }

    private fun handleEffect(effect: GameEffect) {
        when (effect) {
            is GameEffect.TimerUpdate -> handleTimerUpdate(effect)
            is GameEffect.TimeGain -> handleTimeGain(effect)
            is GameEffect.TimeLoss -> handleTimeLoss(effect)
            is GameEffect.PlayMatchSound -> handleMatchSound(effect.combo)
            GameEffect.GameOver -> handleGameLost()
            is GameEffect.GameWon -> handleGameWon(effect.finalState)
            is GameEffect.EarnCurrency -> handleEarnCurrency(effect)
            else -> effectToEventMap[effect]?.let { _events.tryEmit(it) }
        }
    }

    private val effectToEventMap =
        mapOf(
            GameEffect.PlayFlipSound to GameUiEvent.PlayFlip,
            GameEffect.PlayTheNutsSound to GameUiEvent.PlayTheNuts,
            GameEffect.PlayWinSound to GameUiEvent.PlayWin,
            GameEffect.PlayLoseSound to GameUiEvent.PlayLose,
            GameEffect.PlayMismatch to GameUiEvent.PlayMismatch,
            GameEffect.VibrateMatch to GameUiEvent.VibrateMatch,
            GameEffect.VibrateMismatch to GameUiEvent.VibrateMismatch,
            GameEffect.VibrateHeat to GameUiEvent.VibrateHeat,
            GameEffect.VibrateWarning to GameUiEvent.VibrateWarning,
            GameEffect.VibrateTick to GameUiEvent.VibrateTick,
            GameEffect.HeatShieldUsed to GameUiEvent.VibrateHeat, // Re-use heat vibration for now
        )

    private fun handleTimerUpdate(effect: GameEffect.TimerUpdate) {
        _state.update { it.copy(elapsedTimeSeconds = effect.seconds) }
    }

    private fun handleTimeGain(effect: GameEffect.TimeGain) {
        val currentCombo = _state.value.game.comboMultiplier
        val heatThreshold = _state.value.game.config.heatModeThreshold
        _state.update {
            it.copy(
                showTimeGain = true,
                timeGainAmount = effect.amount,
                isMegaBonus = currentCombo >= GameConstants.MEGA_BONUS_THRESHOLD,
                isHeatMode = currentCombo >= heatThreshold,
            )
        }
        scope.launch {
            delay(GameConstants.UI_FEEDBACK_DURATION_MS)
            _state.update { it.copy(showTimeGain = false) }
        }
    }

    private fun handleTimeLoss(effect: GameEffect.TimeLoss) {
        _state.update {
            it.copy(
                showTimeLoss = true,
                timeLossAmount = effect.amount.toLong(),
                isHeatMode = false, // Combo is broken on mismatch
            )
        }
        scope.launch {
            delay(GameConstants.UI_FEEDBACK_DURATION_MS)
            _state.update { it.copy(showTimeLoss = false) }
        }
    }

    private fun handleMatchSound(combo: Int) {
        _events.tryEmit(GameUiEvent.PlayMatch(combo))
        if (combo > GameConstants.COMBO_EXPLOSION_THRESHOLD) {
            scope.launch {
                _state.update { it.copy(showComboExplosion = true) }
                delay(GameConstants.COMBO_EXPLOSION_DURATION_MS)
                _state.update { it.copy(showComboExplosion = false) }
            }
        }
    }

    private fun handleEarnCurrency(effect: GameEffect.EarnCurrency) {
        lastEarnedAmount = effect.amount
        hasDoubledRewards = false
        _state.update {
            it.copy(
                canDoubleRewards =
                    it.totalGamesPlayed + 1 >= GameUIState.MIN_GAMES_BEFORE_ADS &&
                        effect.amount > 0,
            )
        }
        scope.launch {
            dependencies.earnCurrencyUseCase.execute(effect.amount)
        }
    }

    override fun onFlipCard(cardId: Int) {
        val currentState = _state.value
        if (currentState.isPeeking || currentState.game.isGameOver || currentState.showWalkthrough) return
        gameStateMachine?.dispatch(GameAction.FlipCard(cardId))
    }

    override fun onDoubleDown() {
        if (!_state.value.isHeatMode) return

        // UI Check for eligibility to avoid unnecessary dispatch?
        val game = _state.value.game
        val unmatchedPairs = game.cards.count { !it.isMatched } / 2
        if (unmatchedPairs < MatchEvaluator.MIN_PAIRS_FOR_DOUBLE_DOWN) return

        if (!game.isDoubleDownActive && !_state.value.hasUsedDoubleDownPeek) {
            _state.update { it.copy(hasUsedDoubleDownPeek = true) }
        }

        gameStateMachine?.dispatch(GameAction.DoubleDown)
    }

    override fun onShowRewardedAd() {
        val currentState = _state.value
        if (!currentState.canShowRewardedAd || currentState.game.mode != GameMode.TIME_ATTACK) return

        dependencies.adService.showRewardedAd { bonusSeconds ->
            scope.launch {
                gameStateMachine?.dispatch(GameAction.AddTime(bonusSeconds))

                // Update cooldown
                lastAdShownTimestamp = Clock.System.now().toEpochMilliseconds()
                updateAdAvailability()

                // Reload ad for next time
                val adUnitId = getString(Res.string.ad_unit_id)
                dependencies.adService.loadRewardedAd(adUnitId)
            }
        }
    }

    override fun onDoubleRewardsAd() {
        val currentState = _state.value
        if (!currentState.canShowRewardedAd || !currentState.canDoubleRewards || hasDoubledRewards) return

        dependencies.adService.showRewardedAd {
            scope.launch {
                dependencies.earnCurrencyUseCase.execute(lastEarnedAmount)
                hasDoubledRewards = true
                _state.update { it.copy(canDoubleRewards = false) }

                // Update cooldown
                lastAdShownTimestamp = Clock.System.now().toEpochMilliseconds()
                updateAdAvailability()

                // Reload ad for next time
                val adUnitId = getString(Res.string.ad_unit_id)
                dependencies.adService.loadRewardedAd(adUnitId)
            }
        }
    }

    private fun updateAdAvailability() {
        val now = Clock.System.now().toEpochMilliseconds()
        val timeSinceLastAd = now - lastAdShownTimestamp
        val isCooldownOver = timeSinceLastAd >= AD_COOLDOWN_MILLIS
        val isAdReady = dependencies.adService.isAdLoaded.value

        val isAvailable = isCooldownOver && isAdReady
        _state.update { it.copy(isRewardedAdAvailable = isAvailable) }

        if (!isCooldownOver) {
            // Schedule re-check when cooldown expires
            scope.launch {
                val remainingTime = AD_COOLDOWN_MILLIS - timeSinceLastAd
                delay(remainingTime)
                updateAdAvailability()
            }
        }
    }

    private fun handleGameWon(wonState: MemoryGameState) {
        val isNewHigh = wonState.score > _state.value.bestScore

        if (isNewHigh) {
            _events.tryEmit(GameUiEvent.PlayHighScore)
        }

        _state.update { it.copy(game = wonState, isNewHighScore = isNewHigh) }

        scope.launch {
            // Security: Custom seeds in modes other than Daily Challenge are for practice only
            // and should not be saved to leaderboards to prevent cheating.
            val isLeaderboardEligible = args.mode == GameMode.DAILY_CHALLENGE || args.seed == null

            if (isLeaderboardEligible) {
                dependencies.saveGameResultUseCase(
                    pairCount = wonState.pairCount,
                    score = wonState.score,
                    timeSeconds = _state.value.elapsedTimeSeconds, // Or from wonState / internal stat
                    moves = wonState.moves,
                    gameMode = wonState.mode,
                )
            }

            handleDailyChallenge(wonState)
            dependencies.clearSavedGameUseCase()
        }
    }

    private fun handleGameLost() {
        // Game Over logic already mostly handled by state update in Machine
        // Helper to clear save
        scope.launch {
            dependencies.clearSavedGameUseCase()
        }
    }

    private suspend fun handleDailyChallenge(bonuses: MemoryGameState) {
        if (bonuses.mode == GameMode.DAILY_CHALLENGE) {
            dependencies.dailyChallengeRepository.saveChallengeResult(
                Clock.System.now().toEpochMilliseconds() / GameConstants.MILLIS_IN_DAY,
                bonuses.score,
                _state.value.elapsedTimeSeconds,
                bonuses.moves,
            )
        }
    }

    override fun onRestart() = startGame(args.copy(forceNewGame = true))

    override fun onBack() = onBackClicked()

    override fun onToggleAudio() {
        scope.launch {
            val enabled = !(_state.value.isMusicEnabled || _state.value.isSoundEnabled)
            dependencies.settingsRepository.setMusicEnabled(enabled)
            dependencies.settingsRepository.setSoundEnabled(enabled)
        }
    }

    override fun onWalkthroughAction(isComplete: Boolean) {
        if (isComplete) {
            scope.launch {
                _state.update { it.copy(showWalkthrough = false) }
                dependencies.settingsRepository.setWalkthroughCompleted(true)
                if (dependencies.settingsRepository.isPeekEnabled.first()) {
                    startPeekSequence()
                } else {
                    gameStateMachine?.dispatch(GameAction.StartGame)
                }
            }
        } else {
            _state.update { it.copy(walkthroughStep = it.walkthroughStep + 1) }
        }
    }

    private fun isSavedGameValid(
        savedGame: SavedGame,
        pairCount: Int,
        mode: GameMode,
        difficulty: DifficultyType,
    ): Boolean =
        savedGame.gameState.pairCount == pairCount &&
            !savedGame.gameState.isGameOver &&
            savedGame.gameState.mode == mode &&
            savedGame.gameState.difficulty == difficulty

    private fun saveGame(
        game: MemoryGameState,
        time: Long,
    ) {
        dependencies.applicationScope.launch(dependencies.dispatchers.io) {
            if (game.isGameOver) {
                dependencies.clearSavedGameUseCase()
            } else if (game.cards.isNotEmpty()) {
                dependencies.saveGameStateUseCase(game, time)
            }
        }
    }

    private data class GameInitResult(
        val state: MemoryGameState,
        val initialTime: Long,
        val isResumed: Boolean,
    )

    private data class GameSettingsState(
        val peek: Boolean,
        val walkthrough: Boolean,
        val music: Boolean,
        val sound: Boolean,
        val thirdEye: Boolean,
        val heatShield: Boolean,
    )

    companion object {
        private val AD_COOLDOWN_MILLIS = 10.minutes.inWholeMilliseconds
    }
}
