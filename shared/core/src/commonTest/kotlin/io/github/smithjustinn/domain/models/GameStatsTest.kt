package io.github.smithjustinn.domain.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GameStatsTest {
    @Test
    fun `init with valid inputs succeeds`() {
        val stats =
            GameStats(
                pairCount = 8,
                gameMode = GameMode.TIME_ATTACK,
                bestScore = 100,
                gamesPlayed = 5,
            )
        assertEquals(8, stats.pairCount)
        assertEquals(GameMode.TIME_ATTACK, stats.gameMode)
        assertEquals(100, stats.bestScore)
        assertEquals(5, stats.gamesPlayed)
    }

    @Test
    fun `init with zero pair count fails`() {
        assertFailsWith<IllegalArgumentException> {
            GameStats(
                pairCount = 0,
                gameMode = GameMode.TIME_ATTACK,
                bestScore = 100,
            )
        }
    }

    @Test
    fun `init with negative pair count fails`() {
        assertFailsWith<IllegalArgumentException> {
            GameStats(
                pairCount = -1,
                gameMode = GameMode.TIME_ATTACK,
                bestScore = 100,
            )
        }
    }

    @Test
    fun `init with negative best score fails`() {
        assertFailsWith<IllegalArgumentException> {
            GameStats(
                pairCount = 8,
                gameMode = GameMode.TIME_ATTACK,
                bestScore = -1,
            )
        }
    }

    @Test
    fun `init with negative games played fails`() {
        assertFailsWith<IllegalArgumentException> {
            GameStats(
                pairCount = 8,
                gameMode = GameMode.TIME_ATTACK,
                bestScore = 100,
                gamesPlayed = -1,
            )
        }
    }
}
