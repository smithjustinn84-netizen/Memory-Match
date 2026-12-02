package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.GameDomainEvent
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MatchScoreResult
import io.github.smithjustinn.domain.models.MatchScoringUpdate
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.ScoreBreakdown
import io.github.smithjustinn.domain.models.ScoringConfig

/**
 * Pure functions for calculating match scores and bonuses.
 */
@Suppress("TooManyFunctions")
object ScoringCalculator {
    private const val DOUBLE_DOWN_MULTIPLIER = 2L
    private val MAX_SCORE = Int.MAX_VALUE.toLong()

    /**
     * Calculates the score update for a match, including pot accumulation and milestone checks.
     */
    fun calculateMatchUpdate(
        state: MemoryGameState,
        isWon: Boolean,
        matchesFound: Int,
    ): MatchScoringUpdate {
        require(matchesFound >= 0) { "Matches found cannot be negative" }
        val points = calculateMatchPoints(state)
        val matchTotalPoints = points.base + points.bonus

        val potentialPot = calculatePot(state.currentPot, matchTotalPoints)
        val isMilestone = matchesFound > 0 && matchesFound % state.config.matchMilestoneInterval == 0

        val scoreWithPot = calculateScoreWithPot(state, potentialPot, isWon, isMilestone)
        val doubleDownResult = calculateDoubleDown(isWon, state, scoreWithPot)

        return MatchScoringUpdate(
            matchBasePoints = points.base.toInt(),
            matchComboBonus = points.bonus.toInt(),
            potentialPot = potentialPot,
            isMilestone = isMilestone,
            scoreResult =
                MatchScoreResult(
                    finalScore = doubleDownResult.finalScore.coerceIn(0, MAX_SCORE).toInt(),
                    ddBonus = doubleDownResult.bonus.coerceIn(0, MAX_SCORE).toInt(),
                ),
        )
    }

    /**
     * Calculates final bonuses (Time and Move Efficiency) when the game is won.
     */
    fun applyFinalBonuses(
        state: MemoryGameState,
        elapsedTimeSeconds: Long,
    ): MemoryGameState {
        require(elapsedTimeSeconds >= 0) { "Elapsed time cannot be negative" }
        return if (state.isGameWon) {
            val config = state.config
            val timeBonus = calculateTimeBonus(state, elapsedTimeSeconds, config)
            val moveBonus = calculateMoveBonus(state, config)
            val totalScore = (state.score.toLong() + timeBonus + moveBonus).coerceIn(0, MAX_SCORE).toInt()
            val earnedCurrency = calculateEarnedCurrency(state, totalScore)
            val dailyChallengeBonus = if (state.mode == GameMode.DAILY_CHALLENGE) config.dailyChallengeChips else 0

            state.copy(
                score = totalScore,
                scoreBreakdown =
                    ScoreBreakdown(
                        basePoints = state.totalBasePoints,
                        comboBonus = state.totalComboBonus,
                        doubleDownBonus = state.totalDoubleDownBonus,
                        timeBonus = timeBonus,
                        moveBonus = moveBonus,
                        dailyChallengeBonus = dailyChallengeBonus,
                        totalScore = totalScore,
                        earnedCurrency = earnedCurrency,
                    ),
            )
        } else {
            state
        }
    }

    /**
     * Determines which game event to fire based on the match result.
     */
    fun determineSuccessEvent(
        isWon: Boolean,
        comboMultiplier: Int,
        config: ScoringConfig,
    ): GameDomainEvent =
        when {
            isWon -> GameDomainEvent.GameWon
            comboMultiplier > config.theNutsThreshold -> GameDomainEvent.TheNutsAchieved
            else -> GameDomainEvent.MatchSuccess
        }

    private fun calculateMatchPoints(state: MemoryGameState): MatchPoints {
        val comboFactor = state.comboMultiplier.toLong() * state.comboMultiplier.toLong()
        val matchBasePoints = state.config.baseMatchPoints.toLong()
        val matchComboBonus =
            (comboFactor * state.config.comboBonusPoints)
                .coerceAtMost(MAX_SCORE)
        return MatchPoints(
            base = matchBasePoints,
            bonus = matchComboBonus,
        )
    }

    private fun calculatePot(
        currentPot: Int,
        matchTotalPoints: Long,
    ): Long = (currentPot + matchTotalPoints).coerceAtMost(MAX_SCORE)

    private fun calculateScoreWithPot(
        state: MemoryGameState,
        potentialPot: Long,
        isWon: Boolean,
        isMilestone: Boolean,
    ): Long =
        if (isMilestone || isWon) {
            state.score + potentialPot
        } else {
            state.score.toLong()
        }

    private fun calculateDoubleDown(
        isWon: Boolean,
        state: MemoryGameState,
        scoreWithPot: Long,
    ): DoubleDownResult =
        if (isWon && state.isDoubleDownActive) {
            val doubledScore = scoreWithPot * DOUBLE_DOWN_MULTIPLIER
            DoubleDownResult(
                finalScore = doubledScore,
                bonus = scoreWithPot,
            )
        } else {
            DoubleDownResult(
                finalScore = scoreWithPot,
                bonus = 0L,
            )
        }

    private fun calculateMoveBonus(
        state: MemoryGameState,
        config: ScoringConfig,
    ): Int {
        // Move Efficiency Bonus (dominant factor)
        // Ensure moves is at least 1 to avoid division by zero or infinity.
        val effectiveMoves = state.moves.coerceAtLeast(1)
        return (state.pairCount.toLong() * config.moveBonusMultiplier / effectiveMoves).toInt()
    }

    private fun calculateTimeBonus(
        state: MemoryGameState,
        elapsedTimeSeconds: Long,
        config: ScoringConfig,
    ): Int =
        if (state.mode == GameMode.TIME_ATTACK) {
            (elapsedTimeSeconds * config.timeAttackPointsPerSecond).toInt()
        } else {
            (
                state.pairCount * config.timeBonusPerPair -
                    elapsedTimeSeconds * config.timePenaltyPerSecond
            ).coerceAtLeast(0)
                .toInt()
        }

    private fun calculateEarnedCurrency(
        state: MemoryGameState,
        totalScore: Int,
    ): Int {
        val config = state.config
        val chips = totalScore / config.pointsPerChip
        return if (state.mode == GameMode.DAILY_CHALLENGE) {
            chips + config.dailyChallengeChips
        } else {
            val multiplier = config.payoutMultipliers[state.difficulty] ?: state.difficulty.payoutMultiplier
            (chips * multiplier).toInt()
        }
    }

    private data class MatchPoints(
        val base: Long,
        val bonus: Long,
    )

    private data class DoubleDownResult(
        val finalScore: Long,
        val bonus: Long,
    )
}
