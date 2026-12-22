package io.github.smithjustinn.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.smithjustinn.domain.models.GameMode
import kotlinx.coroutines.flow.Flow

@Dao
interface GameStatsDao {
    @Query("SELECT * FROM game_stats WHERE pairCount = :pairCount AND gameMode = :gameMode")
    fun getStats(
        pairCount: Int,
        gameMode: GameMode,
    ): Flow<GameStatsEntity?>

    @Query("SELECT * FROM game_stats")
    fun getAllStats(): Flow<List<GameStatsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStats(stats: GameStatsEntity)
}
