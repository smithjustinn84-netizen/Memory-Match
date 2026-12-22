package io.github.smithjustinn.data.repositories

import app.cash.turbine.test
import co.touchlab.kermit.Logger
import io.github.smithjustinn.data.local.AppDatabase
import io.github.smithjustinn.data.local.createTestDatabase
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.GameStats
import io.github.smithjustinn.domain.usecases.stats.SaveGameResultUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GameStatsRepositoryIntegrationTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: GameStatsRepositoryImpl

    @BeforeTest
    fun setup() {
        database = createTestDatabase()
        repository =
            GameStatsRepositoryImpl(
                dao = database.gameStatsDao(),
                logger = Logger.withTag("Test"),
            )
    }

    @AfterTest
    fun cleanup() {
        database.close()
    }

    @Test
    fun getStats_emitsUpdates() =
        runTest {
            val pairCount = 8
            val stats = GameStats(pairCount = pairCount, gameMode = GameMode.TIME_ATTACK, bestScore = 1000)

            repository.getStats(pairCount, GameMode.TIME_ATTACK).test {
                assertEquals(null, awaitItem())

                repository.updateStats(stats)
                assertEquals(stats, awaitItem())

                val updatedStats = stats.copy(bestScore = 1200)
                repository.updateStats(updatedStats)
                assertEquals(updatedStats, awaitItem())
            }
        }

    @Test
    fun `each game mode keeps its own best score at the same pair count`() =
        runTest {
            save(score = 9_000, gameMode = GameMode.DAILY_CHALLENGE)
            save(score = 4_000, gameMode = GameMode.TIME_ATTACK)
            save(score = 3_000, gameMode = GameMode.TIME_ATTACK)

            assertEquals(9_000, repository.getStats(8, GameMode.DAILY_CHALLENGE).first()?.bestScore)
            assertEquals(4_000, repository.getStats(8, GameMode.TIME_ATTACK).first()?.bestScore)
        }

    @Test
    fun `games played counts every mode`() =
        runTest {
            save(score = 9_000, gameMode = GameMode.DAILY_CHALLENGE)
            save(score = 4_000, gameMode = GameMode.TIME_ATTACK)
            save(score = 3_000, gameMode = GameMode.TIME_ATTACK)

            assertEquals(3, repository.getAllStats().first().sumOf { it.gamesPlayed })
        }

    private suspend fun save(
        score: Int,
        gameMode: GameMode,
    ) {
        val logger = Logger.withTag("Test")
        val saveGameResult =
            SaveGameResultUseCase(repository, LeaderboardRepositoryImpl(database.leaderboardDao(), logger), logger)
        saveGameResult(pairCount = 8, score = score, timeSeconds = 40, moves = 12, gameMode = gameMode).getOrThrow()
    }
}
