package io.github.smithjustinn.domain.models

import kotlinx.serialization.Serializable

/**
 * Best score and games played for one game mode and pair count. The modes score time differently, so
 * their records are never compared.
 */
@Serializable
data class GameStats(
    val pairCount: Int,
    val gameMode: GameMode,
    val bestScore: Int,
    val gamesPlayed: Int = 0,
) {
    init {
        require(pairCount > 0) { "Pair count must be positive" }
        require(bestScore >= 0) { "Best score cannot be negative" }
        require(gamesPlayed >= 0) { "Games played cannot be negative" }
    }
}
