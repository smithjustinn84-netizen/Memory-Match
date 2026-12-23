package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.ScoringConfig
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.comment_eagle_eyes
import io.github.smithjustinn.resources.comment_flopped_a_set
import io.github.smithjustinn.resources.comment_grinding
import io.github.smithjustinn.resources.comment_heater_active
import io.github.smithjustinn.resources.comment_on_a_roll
import io.github.smithjustinn.resources.comment_one_more
import io.github.smithjustinn.resources.comment_photographic
import io.github.smithjustinn.resources.comment_pot_banked
import io.github.smithjustinn.resources.comment_reading_tells
import io.github.smithjustinn.resources.comment_river_magic
import io.github.smithjustinn.resources.comment_sharp
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameCommentGeneratorTest {
    private fun comment(
        moves: Int = 5,
        matchesFound: Int = 2,
        streak: Int = 1,
        isPotBanked: Boolean = false,
        seed: Int = 0,
    ) = GameCommentGenerator
        .generateMatchComment(
            moves = moves,
            matchesFound = matchesFound,
            totalPairs = 8,
            streak = streak,
            isPotBanked = isPotBanked,
            config = ScoringConfig(),
            random = Random(seed),
        ).res

    private fun allComments(
        moves: Int,
        matchesFound: Int,
        streak: Int = 1,
    ) = (0 until SEEDS).map { comment(moves, matchesFound, streak, seed = it) }.toSet()

    @Test
    fun `the last pair gets a send-off`() {
        val expected = setOf(Res.string.comment_one_more, Res.string.comment_river_magic)
        assertEquals(expected, allComments(moves = 12, matchesFound = 7))
    }

    @Test
    fun `the heater is announced on the match that starts it and not again`() {
        assertEquals(Res.string.comment_heater_active, comment(moves = 3, matchesFound = 3, streak = 3))
        assertFalse(Res.string.comment_heater_active in allComments(moves = 5, matchesFound = 5, streak = 5))
    }

    @Test
    fun `banking the pot is said when it happens`() {
        assertEquals(Res.string.comment_pot_banked, comment(moves = 9, matchesFound = 4, isPotBanked = true))
        assertEquals(Res.string.comment_pot_banked, comment(4, 4, streak = 4, isPotBanked = true))
    }

    @Test
    fun `a match on the first move is a flop`() {
        assertEquals(Res.string.comment_flopped_a_set, comment(moves = 1, matchesFound = 1))
    }

    @Test
    fun `few moves earn praise for memory`() {
        val expected =
            setOf(
                Res.string.comment_photographic,
                Res.string.comment_reading_tells,
                Res.string.comment_eagle_eyes,
                Res.string.comment_sharp,
            )
        assertEquals(expected, allComments(moves = 4, matchesFound = 2))
    }

    @Test
    fun `many moves are a grind`() {
        assertEquals(Res.string.comment_grinding, comment(moves = 20, matchesFound = 3))
    }

    @Test
    fun `an ordinary match claims no streak`() {
        val comments = allComments(moves = 5, matchesFound = 2)
        assertTrue(comments.size > 1)
        assertFalse(Res.string.comment_on_a_roll in comments)
    }

    private companion object {
        const val SEEDS = 200
    }
}
