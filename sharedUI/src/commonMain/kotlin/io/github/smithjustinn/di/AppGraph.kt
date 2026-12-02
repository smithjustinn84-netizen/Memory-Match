package io.github.smithjustinn.di

import androidx.compose.runtime.staticCompositionLocalOf
import co.touchlab.kermit.Logger
import io.github.smithjustinn.domain.repositories.LeaderboardRepository
import io.github.smithjustinn.domain.repositories.PlayerEconomyRepository
import io.github.smithjustinn.domain.repositories.SettingsRepository
import io.github.smithjustinn.domain.repositories.ShopItemRepository
import io.github.smithjustinn.domain.services.AdService
import io.github.smithjustinn.domain.usecases.economy.SetActiveCosmeticUseCase
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticsService
import io.github.smithjustinn.ui.game.GameDependencies
import io.github.smithjustinn.ui.shop.ShopDependencies
import io.github.smithjustinn.ui.start.StartDependencies
import io.github.smithjustinn.utils.CoroutineDispatchers
import kotlinx.coroutines.CoroutineScope

/**
 * The primary entry point for the dependency graph.
 * This is a plain interface in commonMain defining all dependencies needed by the UI layer.
 * Each platform creates a concrete @DependencyGraph implementation that includes
 * platform-specific providers alongside shared core and data providers.
 */
interface AppGraph {
    val logger: Logger
    val audioService: AudioService
    val hapticsService: HapticsService
    val adService: AdService
    val coroutineDispatchers: CoroutineDispatchers
    val applicationScope: CoroutineScope

    // Repositories
    val settingsRepository: SettingsRepository
    val leaderboardRepository: LeaderboardRepository
    val playerEconomyRepository: PlayerEconomyRepository
    val shopItemRepository: ShopItemRepository

    // Use Cases
    val setActiveCosmeticUseCase: SetActiveCosmeticUseCase

    // Per-screen dependencies, so each component sees only what it uses
    val startDependencies: StartDependencies
    val shopDependencies: ShopDependencies
    val gameDependencies: GameDependencies
}

val LocalAppGraph =
    staticCompositionLocalOf<AppGraph> {
        error("No AppGraph provided")
    }
