package io.github.smithjustinn.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RewriteQueriesToDropUnusedColumns
import io.github.smithjustinn.domain.models.GameMode
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaderboardDao {
    /** Equal scores rank by time: the most seconds left in Time Attack, the fewest taken in a Daily Challenge. */
    @RewriteQueriesToDropUnusedColumns
    @Query(
        "SELECT * FROM (" +
            "SELECT *, ROW_NUMBER() OVER(PARTITION BY pairCount ORDER BY score DESC, " +
            "CASE WHEN gameMode = 'TIME_ATTACK' THEN -timeSeconds ELSE timeSeconds END ASC) as rn " +
            "FROM leaderboard " +
            "WHERE gameMode = :gameMode" +
            ") WHERE rn <= 10 ORDER BY pairCount, rn",
    )
    fun getAllTopEntries(gameMode: GameMode): Flow<List<LeaderboardEntity>>

    @Insert
    suspend fun insertEntry(entry: LeaderboardEntity)
}
