package io.github.smithjustinn.ui.shop

import dev.zacsweers.metro.Inject
import io.github.smithjustinn.domain.repositories.PlayerEconomyRepository
import io.github.smithjustinn.domain.services.AdService
import io.github.smithjustinn.domain.usecases.economy.BuyItemUseCase
import io.github.smithjustinn.domain.usecases.economy.EarnCurrencyUseCase
import io.github.smithjustinn.domain.usecases.economy.GetPlayerBalanceUseCase
import io.github.smithjustinn.domain.usecases.economy.GetShopItemsUseCase
import io.github.smithjustinn.domain.usecases.economy.SetActiveCosmeticUseCase
import io.github.smithjustinn.services.HapticsService
import io.github.smithjustinn.utils.CoroutineDispatchers

/** Everything [DefaultShopComponent] uses, and nothing else. */
@Inject
class ShopDependencies(
    val dispatchers: CoroutineDispatchers,
    val playerEconomyRepository: PlayerEconomyRepository,
    val buyItemUseCase: BuyItemUseCase,
    val getPlayerBalanceUseCase: GetPlayerBalanceUseCase,
    val getShopItemsUseCase: GetShopItemsUseCase,
    val setActiveCosmeticUseCase: SetActiveCosmeticUseCase,
    val earnCurrencyUseCase: EarnCurrencyUseCase,
    val adService: AdService,
    val hapticsService: HapticsService,
)
