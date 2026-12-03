package io.github.smithjustinn.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.smithjustinn.domain.models.GameMode

@Entity(tableName = "leaderboard")
data class LeaderboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pairCount: Int,
    val score: Int,
    val timeSeconds: Long,
    val moves: Int,
    val gameMode: GameMode = GameMode.TIME_ATTACK,
)
