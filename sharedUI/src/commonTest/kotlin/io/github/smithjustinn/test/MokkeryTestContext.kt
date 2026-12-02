package io.github.smithjustinn.test

import co.touchlab.kermit.Logger
import co.touchlab.kermit.StaticConfig
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.repositories.DailyChallengeRepository
import io.github.smithjustinn.domain.repositories.GameStateRepository
import io.github.smithjustinn.domain.repositories.GameStatsRepository
import io.github.smithjustinn.domain.repositories.LeaderboardRepository
import io.github.smithjustinn.domain.repositories.PlayerEconomyRepository
import io.github.smithjustinn.domain.repositories.SettingsRepository
import io.github.smithjustinn.domain.repositories.ShopItemRepository
import io.github.smithjustinn.domain.services.AdService
import io.github.smithjustinn.domain.usecases.economy.BuyItemUseCase
import io.github.smithjustinn.domain.usecases.economy.DefaultEarnCurrencyUseCase
import io.github.smithjustinn.domain.usecases.economy.GetPlayerBalanceUseCase
import io.github.smithjustinn.domain.usecases.economy.GetShopItemsUseCase
import io.github.smithjustinn.domain.usecases.economy.SetActiveCosmeticUseCase
import io.github.smithjustinn.domain.usecases.game.ClearSavedGameUseCase
import io.github.smithjustinn.domain.usecases.game.GetSavedGameUseCase
import io.github.smithjustinn.domain.usecases.game.SaveGameStateUseCase
import io.github.smithjustinn.domain.usecases.game.StartNewGameUseCase
import io.github.smithjustinn.domain.usecases.stats.GetGameStatsUseCase
import io.github.smithjustinn.domain.usecases.stats.SaveGameResultUseCase
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticsService
import io.github.smithjustinn.ui.game.GameDependencies
import io.github.smithjustinn.ui.shop.ShopDependencies
import io.github.smithjustinn.ui.start.StartDependencies
import io.github.smithjustinn.utils.CoroutineDispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope

/**
 * A centralized context for Mokkery-based tests. Provides pre-configured mocks for repositories and
 * services, and an [AppGraph] that returns them.
 */
class MokkeryTestContext(
    testDispatcher: TestDispatcher,
) {
    val gameStateRepository: GameStateRepository = mock()
    val settingsRepository: SettingsRepository = mock()
    val gameStatsRepository: GameStatsRepository = mock()
    val leaderboardRepository: LeaderboardRepository = mock()
    val dailyChallengeRepository: DailyChallengeRepository = mock()
    val playerEconomyRepository: PlayerEconomyRepository = mock()
    val shopItemRepository: ShopItemRepository = mock()
    val audioService: AudioService = mock()
    val hapticsService: HapticsService = mock()
    val adService: AdService = mock()
    val logger: Logger = Logger(StaticConfig())

    val appGraph: AppGraph = mock()

    val coroutineDispatchers =
        CoroutineDispatchers(
            main = testDispatcher,
            mainImmediate = testDispatcher,
            io = testDispatcher,
            default = testDispatcher,
        )

    /** What each screen's component gets, built from the mocks above (and served by [appGraph] too). */
    val startDependencies by lazy {
        StartDependencies(
            dispatchers = coroutineDispatchers,
            logger = logger,
            gameStateRepository = gameStateRepository,
            settingsRepository = settingsRepository,
            dailyChallengeRepository = dailyChallengeRepository,
            playerEconomyRepository = playerEconomyRepository,
        )
    }

    val gameDependencies by lazy {
        GameDependencies(
            dispatchers = coroutineDispatchers,
            applicationScope = appGraph.applicationScope,
            logger = logger,
            settingsRepository = settingsRepository,
            playerEconomyRepository = playerEconomyRepository,
            shopItemRepository = shopItemRepository,
            gameStatsRepository = gameStatsRepository,
            dailyChallengeRepository = dailyChallengeRepository,
            adService = adService,
            startNewGameUseCase = StartNewGameUseCase(),
            getGameStatsUseCase = GetGameStatsUseCase(gameStatsRepository),
            getSavedGameUseCase = GetSavedGameUseCase(gameStateRepository, logger),
            saveGameStateUseCase = SaveGameStateUseCase(gameStateRepository, logger),
            clearSavedGameUseCase = ClearSavedGameUseCase(gameStateRepository, logger),
            saveGameResultUseCase = SaveGameResultUseCase(gameStatsRepository, leaderboardRepository, logger),
            earnCurrencyUseCase = DefaultEarnCurrencyUseCase(playerEconomyRepository),
        )
    }

    val shopDependencies by lazy {
        ShopDependencies(
            dispatchers = coroutineDispatchers,
            playerEconomyRepository = playerEconomyRepository,
            buyItemUseCase = BuyItemUseCase(playerEconomyRepository, shopItemRepository),
            getPlayerBalanceUseCase = GetPlayerBalanceUseCase(playerEconomyRepository),
            getShopItemsUseCase = GetShopItemsUseCase(shopItemRepository),
            setActiveCosmeticUseCase = appGraph.setActiveCosmeticUseCase,
            earnCurrencyUseCase = DefaultEarnCurrencyUseCase(playerEconomyRepository),
            adService = adService,
            hapticsService = hapticsService,
        )
    }

    init {
        setupAppGraph()
        setupDefaultMockBehaviors()
    }

    private fun setupAppGraph() {
        every { appGraph.settingsRepository } returns settingsRepository
        every { appGraph.leaderboardRepository } returns leaderboardRepository
        every { appGraph.playerEconomyRepository } returns playerEconomyRepository
        every { appGraph.shopItemRepository } returns shopItemRepository
        every { appGraph.audioService } returns audioService
        every { appGraph.hapticsService } returns hapticsService
        every { appGraph.adService } returns adService
        every { appGraph.logger } returns logger
        every { appGraph.coroutineDispatchers } returns coroutineDispatchers
        every { appGraph.applicationScope } returns TestScope(coroutineDispatchers.main)

        every { appGraph.setActiveCosmeticUseCase } returns SetActiveCosmeticUseCase(playerEconomyRepository)

        every { appGraph.startDependencies } returns startDependencies
        every { appGraph.gameDependencies } returns gameDependencies
        every { appGraph.shopDependencies } returns shopDependencies
    }

    private fun setupDefaultMockBehaviors() {
        // Settings defaults
        every { settingsRepository.isPeekEnabled } returns MutableStateFlow(false)
        every { settingsRepository.isWalkthroughCompleted } returns MutableStateFlow(true)
        every { settingsRepository.isMusicEnabled } returns MutableStateFlow(true)
        every { settingsRepository.isSoundEnabled } returns MutableStateFlow(true)
        every { settingsRepository.soundVolume } returns MutableStateFlow(0.8f)
        every { settingsRepository.musicVolume } returns MutableStateFlow(0.5f)
        every { settingsRepository.areSuitsMultiColored } returns MutableStateFlow(false)
        every { settingsRepository.isThirdEyeEnabled } returns MutableStateFlow(false)
        every { settingsRepository.isHeatShieldEnabled } returns MutableStateFlow(false)

        every { playerEconomyRepository.selectedTheme } returns MutableStateFlow(CardBackTheme.CLASSIC)
        every { playerEconomyRepository.selectedThemeId } returns MutableStateFlow("theme_classic")
        every { playerEconomyRepository.selectedSkin } returns MutableStateFlow(CardSymbolTheme.CLASSIC)
        every { playerEconomyRepository.selectedSkinId } returns MutableStateFlow("skin_classic")
        every { playerEconomyRepository.balance } returns MutableStateFlow(1000L)
        every { playerEconomyRepository.unlockedItemIds } returns MutableStateFlow(emptySet())
        everySuspend { shopItemRepository.getShopItems() } returns emptyList()

        // Repository defaults
        everySuspend { gameStateRepository.getSavedGameState() } returns null
        everySuspend { gameStateRepository.saveGameState(any(), any()) } returns Unit
        everySuspend { gameStateRepository.clearSavedGameState() } returns Unit
        everySuspend { gameStatsRepository.getStatsForDifficulty(any()) } returns
            MutableStateFlow(null)
        every { gameStatsRepository.getAllStats() } returns MutableStateFlow(emptyList())

        every { adService.isAdLoaded } returns MutableStateFlow(false)
        everySuspend { adService.loadRewardedAd(any()) } returns Unit
        everySuspend { adService.showRewardedAd(any()) } returns Unit

        // Leaderboard defaults
        DifficultyLevel.defaultLevels.forEach { level ->
            every { leaderboardRepository.getTopEntries(level.pairs, any()) } returns
                MutableStateFlow(emptyList())
        }
        every { leaderboardRepository.getAllTopEntries(any()) } returns MutableStateFlow(emptyList())

        everySuspend { dailyChallengeRepository.isChallengeCompleted(any()) } returns MutableStateFlow(false)
    }
}
