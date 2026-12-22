package io.github.smithjustinn.domain.repositories

import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.GameStats
import kotlinx.coroutines.flow.Flow

interface GameStatsRepository {
    fun getStats(
        pairCount: Int,
        gameMode: GameMode,
    ): Flow<GameStats?>

    fun getAllStats(): Flow<List<GameStats>>

    suspend fun updateStats(stats: GameStats)
}
