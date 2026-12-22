package io.github.smithjustinn.domain.usecases.stats

import co.touchlab.kermit.Logger
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.GameStats
import io.github.smithjustinn.domain.repositories.GameStatsRepository
import io.github.smithjustinn.domain.repositories.LeaderboardRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class SaveGameResultUseCaseTest {
    private val statsRepository = mock<GameStatsRepository>()
    private val leaderboardRepository = mock<LeaderboardRepository>()
    private val logger = Logger.withTag("Test")
    private val useCase = SaveGameResultUseCase(statsRepository, leaderboardRepository, logger)

    @Test
    fun testInvoke_newBestScore() =
        runTest {
            val pairCount = 8
            val score = 100
            val time = 60L
            val moves = 20

            everySuspend { statsRepository.getStats(pairCount, GameMode.TIME_ATTACK) } returns flowOf(null)
            everySuspend { statsRepository.updateStats(any()) } returns Unit
            everySuspend { leaderboardRepository.addEntry(any()) } returns Unit

            useCase(pairCount, score, time, moves, GameMode.TIME_ATTACK)

            verifySuspend {
                statsRepository.updateStats(GameStats(pairCount, GameMode.TIME_ATTACK, score, gamesPlayed = 1))
                leaderboardRepository.addEntry(any())
            }
        }

    @Test
    fun testInvoke_notBestScore() =
        runTest {
            val pairCount = 8
            val score = 50
            val time = 100L
            val moves = 20
            val existingStats = GameStats(pairCount, GameMode.TIME_ATTACK, 100, gamesPlayed = 0)

            everySuspend { statsRepository.getStats(pairCount, GameMode.TIME_ATTACK) } returns flowOf(existingStats)
            everySuspend { statsRepository.updateStats(any()) } returns Unit
            everySuspend { leaderboardRepository.addEntry(any()) } returns Unit

            useCase(pairCount, score, time, moves, GameMode.TIME_ATTACK)

            verifySuspend {
                statsRepository.updateStats(GameStats(pairCount, GameMode.TIME_ATTACK, 100, gamesPlayed = 1))
                leaderboardRepository.addEntry(any())
            }
        }

    @Test
    fun testInvoke_repositoryFailure_handlesException() =
        runTest {
            val pairCount = 8
            everySuspend { statsRepository.getStats(any(), any()) } throws RuntimeException("Repository Error")

            // Should not throw
            useCase(pairCount, 100, 60L, 20, GameMode.TIME_ATTACK)

            verifySuspend(VerifyMode.not) {
                statsRepository.updateStats(any())
                leaderboardRepository.addEntry(any())
            }
        }

    @Test
    fun testInvoke_invalidInputs_returnsFailure() =
        runTest {
            val result1 = useCase(-1, 100, 60L, 20, GameMode.TIME_ATTACK)
            assertTrue(result1.isFailure)
            assertTrue(result1.exceptionOrNull() is IllegalArgumentException)

            val result2 = useCase(8, -100, 60L, 20, GameMode.TIME_ATTACK)
            assertTrue(result2.isFailure)
            assertTrue(result2.exceptionOrNull() is IllegalArgumentException)

            val result3 = useCase(8, 100, -60L, 20, GameMode.TIME_ATTACK)
            assertTrue(result3.isFailure)
            assertTrue(result3.exceptionOrNull() is IllegalArgumentException)

            val result4 = useCase(8, 100, 60L, -20, GameMode.TIME_ATTACK)
            assertTrue(result4.isFailure)
            assertTrue(result4.exceptionOrNull() is IllegalArgumentException)
        }
}
