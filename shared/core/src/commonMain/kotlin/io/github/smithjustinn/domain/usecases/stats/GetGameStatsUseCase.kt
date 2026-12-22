package io.github.smithjustinn.domain.usecases.stats

import dev.zacsweers.metro.Inject
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.GameStats
import io.github.smithjustinn.domain.repositories.GameStatsRepository
import kotlinx.coroutines.flow.Flow

/**
 * Use case to retrieve game statistics for one game mode and pair count.
 */
@Inject
open class GetGameStatsUseCase(
    private val gameStatsRepository: GameStatsRepository,
) {
    open operator fun invoke(
        pairCount: Int,
        gameMode: GameMode,
    ): Flow<GameStats?> = gameStatsRepository.getStats(pairCount, gameMode)
}
