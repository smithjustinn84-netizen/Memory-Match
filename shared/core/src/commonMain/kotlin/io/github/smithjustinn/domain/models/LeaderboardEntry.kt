package io.github.smithjustinn.domain.models

import kotlinx.serialization.Serializable

/**
 * Domain model for a single leaderboard entry.
 *
 * @property timeSeconds seconds left on the clock in Time Attack (more is better), seconds taken in a Daily
 * Challenge (less is better).
 */
@Serializable
data class LeaderboardEntry(
    val id: Long = 0,
    val pairCount: Int,
    val score: Int,
    val timeSeconds: Long,
    val moves: Int,
    val gameMode: GameMode = GameMode.TIME_ATTACK,
) {
    init {
        require(pairCount > 0) { "Pair count must be positive" }
        require(score >= 0) { "Score cannot be negative" }
        require(timeSeconds >= 0) { "Time cannot be negative" }
        require(moves >= 0) { "Moves cannot be negative" }
    }
}
