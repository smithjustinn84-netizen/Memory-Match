package io.github.smithjustinn.domain.models

import kotlinx.serialization.Serializable

/**
 * Configuration for game scoring and bonuses.
 *
 * All point values and thresholds are tunable for balancing gameplay.
 */
@Serializable
data class ScoringConfig(
    /** Base points awarded for each successful card match. */
    val baseMatchPoints: Int = DEFAULT_BASE_MATCH_POINTS,
    /** Additional points per combo level (stacks with each consecutive match). */
    val comboBonusPoints: Int = DEFAULT_COMBO_BONUS_POINTS,
    /** Streak past which the combo bonus stops growing; the bonus is comboBonusPoints times the streak squared. */
    val comboBonusMaxStreak: Int = DEFAULT_COMBO_BONUS_MAX_STREAK,
    /** Bonus points per pair when completing the game quickly. */
    val timeBonusPerPair: Int = DEFAULT_TIME_BONUS_PER_PAIR,
    /** Points deducted per second over the target completion time. */
    val timePenaltyPerSecond: Int = DEFAULT_TIME_PENALTY_PER_SECOND,
    /** Base value for move efficiency calculation (higher rewards fewer moves). */
    val moveBonusMultiplier: Int = DEFAULT_MOVE_BONUS_MULTIPLIER,
    /** Combo streak required to activate heat mode visual effects. */
    val heatModeThreshold: Int = DEFAULT_HEAT_MODE_THRESHOLD,
    /** Combo streak required for "The Nuts" achievement (very difficult). */
    val theNutsThreshold: Int = DEFAULT_THE_NUTS_THRESHOLD,
    /** Map of pair counts to initial time bank in Time Attack mode. */
    val timeAttackInitialTimeMap: Map<Int, Long> =
        mapOf(
            PAIR_COUNT_6 to INITIAL_TIME_25,
            PAIR_COUNT_8 to INITIAL_TIME_32,
            PAIR_COUNT_10 to INITIAL_TIME_38,
            PAIR_COUNT_12 to INITIAL_TIME_44,
        ),
    /** Base time gain on match in Time Attack. */
    val timeAttackBaseGain: Int = DEFAULT_TIME_ATTACK_BASE_GAIN,
    /** Bonus time per combo level in Time Attack. */
    val timeAttackComboBonusMultiplier: Int = DEFAULT_TIME_ATTACK_COMBO_BONUS_MULTIPLIER,
    /** Penalty in seconds for a mismatch in Time Attack. */
    val timeAttackMismatchPenalty: Long = DEFAULT_TIME_ATTACK_MISMATCH_PENALTY,
    /** Divisor used to determine "Pot Odds" comment timing. */
    val commentPotOddsDivisor: Int = DEFAULT_COMMENT_POT_ODDS_DIVISOR,
    /** Number of matches required to bank the current pot. */
    val matchMilestoneInterval: Int = DEFAULT_MATCH_MILESTONE_INTERVAL,
    /** Percentage of the current pot lost on a mismatch (0.0 to 1.0). */
    val potMismatchPenalty: Double = DEFAULT_POT_MISMATCH_PENALTY,
    /** Points per second left on the clock when Time Attack is won. */
    val timeAttackPointsPerSecond: Int = DEFAULT_TIME_ATTACK_POINTS_PER_SECOND,
    /** Most seconds one match can add in Time Attack. */
    val timeAttackMaxGain: Int = DEFAULT_TIME_ATTACK_MAX_GAIN,
    /** Points that earn one chip. */
    val pointsPerChip: Int = DEFAULT_POINTS_PER_CHIP,
    /** Chip multiplier for each difficulty in Time Attack. */
    val payoutMultipliers: Map<DifficultyType, Double> = DEFAULT_PAYOUT_MULTIPLIERS,
    /** Flat chips for winning a Daily Challenge. */
    val dailyChallengeChips: Int = DEFAULT_DAILY_CHALLENGE_CHIPS,
) {
    init {
        require(baseMatchPoints > 0) { "Base match points must be positive" }
        require(heatModeThreshold > 0) { "Heat mode threshold must be positive" }
        require(theNutsThreshold > 0) { "The Nuts threshold must be positive" }
        require(potMismatchPenalty in 0.0..1.0) { "Pot mismatch penalty must be between 0.0 and 1.0" }
        require(timePenaltyPerSecond >= 0) { "Time penalty cannot be negative" }
        require(timeAttackMismatchPenalty >= 0) { "Time attack mismatch penalty cannot be negative" }
        require(comboBonusPoints >= 0) { "Combo bonus points cannot be negative" }
        require(comboBonusMaxStreak >= 0) { "Combo bonus max streak cannot be negative" }
        require(moveBonusMultiplier >= 0) { "Move bonus multiplier cannot be negative" }
        require(commentPotOddsDivisor > 0) { "Pot odds divisor must be positive" }
        require(matchMilestoneInterval > 0) { "Match milestone interval must be positive" }
        require(timeBonusPerPair >= 0) { "Time bonus per pair cannot be negative" }
        require(timeAttackBaseGain >= 0) { "Time attack base gain cannot be negative" }
        require(timeAttackComboBonusMultiplier >= 0) { "Time attack combo bonus multiplier cannot be negative" }
        require(timeAttackPointsPerSecond >= 0) { "Time attack points per second cannot be negative" }
        require(timeAttackMaxGain >= 0) { "Time attack max gain cannot be negative" }
        require(pointsPerChip > 0) { "Points per chip must be positive" }
        require(payoutMultipliers.values.all { it >= 0 }) { "Payout multipliers cannot be negative" }
        require(dailyChallengeChips >= 0) { "Daily challenge chips cannot be negative" }
    }

    companion object {
        const val DEFAULT_BASE_MATCH_POINTS = 100
        const val DEFAULT_COMBO_BONUS_POINTS = 100
        const val DEFAULT_COMBO_BONUS_MAX_STREAK = Int.MAX_VALUE
        const val DEFAULT_TIME_BONUS_PER_PAIR = 700
        const val DEFAULT_TIME_PENALTY_PER_SECOND = 50
        const val DEFAULT_MOVE_BONUS_MULTIPLIER = 3400
        const val DEFAULT_HEAT_MODE_THRESHOLD = 3
        const val DEFAULT_THE_NUTS_THRESHOLD = 6

        const val PAIR_COUNT_6 = 6
        const val PAIR_COUNT_8 = 8
        const val PAIR_COUNT_10 = 10
        const val PAIR_COUNT_12 = 12

        const val INITIAL_TIME_25 = 25L
        const val INITIAL_TIME_32 = 32L
        const val INITIAL_TIME_38 = 38L
        const val INITIAL_TIME_44 = 44L

        const val DEFAULT_TIME_ATTACK_BASE_GAIN = 3
        const val DEFAULT_TIME_ATTACK_COMBO_BONUS_MULTIPLIER = 2
        const val DEFAULT_TIME_ATTACK_MAX_GAIN = 4
        const val DEFAULT_TIME_ATTACK_MISMATCH_PENALTY = 2L
        const val DEFAULT_COMMENT_POT_ODDS_DIVISOR = 2

        const val DEFAULT_MATCH_MILESTONE_INTERVAL = 4
        const val DEFAULT_POT_MISMATCH_PENALTY = 0.25

        const val DEFAULT_TIME_ATTACK_POINTS_PER_SECOND = 120
        const val DEFAULT_POINTS_PER_CHIP = 80
        const val DEFAULT_DAILY_CHALLENGE_CHIPS = 500

        val DEFAULT_PAYOUT_MULTIPLIERS: Map<DifficultyType, Double> =
            mapOf(
                DifficultyType.TOURIST to 0.4,
                DifficultyType.CASUAL to 1.0,
                DifficultyType.MASTER to 1.75,
                DifficultyType.SHARK to 2.75,
            )
    }
}
