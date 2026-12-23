package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.MatchComment
import io.github.smithjustinn.domain.models.ScoringConfig
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.comment_boom
import io.github.smithjustinn.resources.comment_check_mate
import io.github.smithjustinn.resources.comment_eagle_eyes
import io.github.smithjustinn.resources.comment_flopped_a_set
import io.github.smithjustinn.resources.comment_full_house
import io.github.smithjustinn.resources.comment_great_find
import io.github.smithjustinn.resources.comment_grinding
import io.github.smithjustinn.resources.comment_heat_shield
import io.github.smithjustinn.resources.comment_heater_active
import io.github.smithjustinn.resources.comment_no_bluff
import io.github.smithjustinn.resources.comment_on_a_roll
import io.github.smithjustinn.resources.comment_one_more
import io.github.smithjustinn.resources.comment_photographic
import io.github.smithjustinn.resources.comment_poker_face
import io.github.smithjustinn.resources.comment_pot_banked
import io.github.smithjustinn.resources.comment_reading_tells
import io.github.smithjustinn.resources.comment_river_magic
import io.github.smithjustinn.resources.comment_sharp
import io.github.smithjustinn.resources.comment_smooth_call
import io.github.smithjustinn.resources.comment_you_got_it
import kotlin.random.Random

/**
 * Picks the dealer's line for each match. A line that says something specific is only used when it is true.
 */
object GameCommentGenerator {
    private const val GRINDING_MOVES_PER_MATCH = 3

    val heatShieldComment = MatchComment(Res.string.comment_heat_shield)

    private val lastPairComments = listOf(Res.string.comment_one_more, Res.string.comment_river_magic)

    /** The heat is already on and still going. */
    private val hotComments =
        listOf(
            Res.string.comment_on_a_roll,
            Res.string.comment_photographic,
            Res.string.comment_eagle_eyes,
            Res.string.comment_full_house,
            Res.string.comment_boom,
        )

    private val efficientComments =
        listOf(
            Res.string.comment_photographic,
            Res.string.comment_reading_tells,
            Res.string.comment_eagle_eyes,
            Res.string.comment_sharp,
        )

    private val plainComments =
        listOf(
            Res.string.comment_great_find,
            Res.string.comment_you_got_it,
            Res.string.comment_boom,
            Res.string.comment_smooth_call,
            Res.string.comment_poker_face,
            Res.string.comment_check_mate,
            Res.string.comment_no_bluff,
        )

    /**
     * @param streak matches in a row, this one included.
     * @param isPotBanked this match moved the pot into the score.
     */
    fun generateMatchComment(
        moves: Int,
        matchesFound: Int,
        totalPairs: Int,
        streak: Int,
        isPotBanked: Boolean,
        config: ScoringConfig,
        random: Random = Random,
    ): MatchComment {
        val res =
            when {
                matchesFound == totalPairs - 1 -> lastPairComments.random(random)
                streak == config.heatModeThreshold -> Res.string.comment_heater_active
                isPotBanked -> Res.string.comment_pot_banked
                streak > config.heatModeThreshold -> hotComments.random(random)
                moves == 1 -> Res.string.comment_flopped_a_set
                moves <= matchesFound * 2 && matchesFound > 1 -> efficientComments.random(random)
                moves > matchesFound * GRINDING_MOVES_PER_MATCH -> Res.string.comment_grinding
                else -> plainComments.random(random)
            }

        return MatchComment(res)
    }
}
