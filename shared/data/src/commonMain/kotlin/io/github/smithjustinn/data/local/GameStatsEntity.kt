package io.github.smithjustinn.data.local

import androidx.room.Entity
import io.github.smithjustinn.domain.models.GameMode

@Entity(tableName = "game_stats", primaryKeys = ["pairCount", "gameMode"])
data class GameStatsEntity(
    val pairCount: Int,
    val gameMode: GameMode,
    val bestScore: Int,
    val gamesPlayed: Int = 0,
)
