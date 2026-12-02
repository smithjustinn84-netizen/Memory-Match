package io.github.smithjustinn.ui.game

import co.touchlab.kermit.Logger
import dev.zacsweers.metro.Inject
import io.github.smithjustinn.domain.repositories.DailyChallengeRepository
import io.github.smithjustinn.domain.repositories.GameStatsRepository
import io.github.smithjustinn.domain.repositories.PlayerEconomyRepository
import io.github.smithjustinn.domain.repositories.SettingsRepository
import io.github.smithjustinn.domain.repositories.ShopItemRepository
import io.github.smithjustinn.domain.services.AdService
import io.github.smithjustinn.domain.usecases.economy.EarnCurrencyUseCase
import io.github.smithjustinn.domain.usecases.game.ClearSavedGameUseCase
import io.github.smithjustinn.domain.usecases.game.GetSavedGameUseCase
import io.github.smithjustinn.domain.usecases.game.SaveGameStateUseCase
import io.github.smithjustinn.domain.usecases.game.StartNewGameUseCase
import io.github.smithjustinn.domain.usecases.stats.GetGameStatsUseCase
import io.github.smithjustinn.domain.usecases.stats.SaveGameResultUseCase
import io.github.smithjustinn.utils.CoroutineDispatchers
import kotlinx.coroutines.CoroutineScope

/** Everything [DefaultGameComponent] uses, and nothing else. */
@Inject
@Suppress("LongParameterList") // A plain list of the game screen's dependencies; grouping them would only hide that.
class GameDependencies(
    val dispatchers: CoroutineDispatchers,
    /** Outlives the screen, so saves started as it closes still finish. */
    val applicationScope: CoroutineScope,
    val logger: Logger,
    val settingsRepository: SettingsRepository,
    val playerEconomyRepository: PlayerEconomyRepository,
    val shopItemRepository: ShopItemRepository,
    val gameStatsRepository: GameStatsRepository,
    val dailyChallengeRepository: DailyChallengeRepository,
    val adService: AdService,
    val startNewGameUseCase: StartNewGameUseCase,
    val getGameStatsUseCase: GetGameStatsUseCase,
    val getSavedGameUseCase: GetSavedGameUseCase,
    val saveGameStateUseCase: SaveGameStateUseCase,
    val clearSavedGameUseCase: ClearSavedGameUseCase,
    val saveGameResultUseCase: SaveGameResultUseCase,
    val earnCurrencyUseCase: EarnCurrencyUseCase,
)
