package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameDomainEvent
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.ScoringConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class ScoringCalculatorTest {
    @Test
    fun `applyFinalBonuses adds daily challenge bonus in Daily Challenge mode`() {
        val initialState =
            MemoryGameState(
                isGameWon = true,
                score = 10000, // Normalized for scaling
                pairCount = 8,
                moves = 20,
                mode = GameMode.DAILY_CHALLENGE,
                difficulty = DifficultyType.CASUAL,
                config =
                    ScoringConfig(
                        timeBonusPerPair = 10,
                        timePenaltyPerSecond = 1,
                        moveBonusMultiplier = 1000,
                    ),
            )

        val resultState = ScoringCalculator.applyFinalBonuses(initialState, elapsedTimeSeconds = 30)

        // Expected Score:
        // Base: 10000
        // Time Bonus: (8 * 10 - 30 * 1) = 50
        // Move Bonus: (8 / 20 * 1000) = 400
        // Total Score: 10000 + 50 + 400 = 10450
        // Earned Currency: (10450 / 80) + 500 = 130 + 500 = 630

        assertEquals(10450, resultState.score)
        assertEquals(630, resultState.scoreBreakdown.earnedCurrency)
        assertEquals(500, resultState.scoreBreakdown.dailyChallengeBonus)
    }

    @Test
    fun `applyFinalBonuses applies difficultly multipliers correctly`() {
        val score = 10000

        val touristState =
            MemoryGameState(
                isGameWon = true,
                score = score,
                difficulty = DifficultyType.TOURIST,
                mode = GameMode.TIME_ATTACK,
                moves = 8,
            )
        val casualState =
            MemoryGameState(
                isGameWon = true,
                score = score,
                difficulty = DifficultyType.CASUAL,
                mode = GameMode.TIME_ATTACK,
                moves = 8,
            )
        val masterState =
            MemoryGameState(
                isGameWon = true,
                score = score,
                difficulty = DifficultyType.MASTER,
                mode = GameMode.TIME_ATTACK,
                moves = 8,
            )
        val sharkState =
            MemoryGameState(
                isGameWon = true,
                score = score,
                difficulty = DifficultyType.SHARK,
                mode = GameMode.TIME_ATTACK,
                moves = 8,
            )

        val touristResult = ScoringCalculator.applyFinalBonuses(touristState, 0)
        val casualResult = ScoringCalculator.applyFinalBonuses(casualState, 0)
        val masterResult = ScoringCalculator.applyFinalBonuses(masterState, 0)
        val sharkResult = ScoringCalculator.applyFinalBonuses(sharkState, 0)

        // Time Attack uses simplified time bonus: 0 * 80 = 0
        // Move Bonus: 8 / 8 * 3400 = 3400
        // Total Score: 10000 + 3400 = 13400

        // Tourist: (13400 / 80) * 0.4 = 167 * 0.4 = 66
        // Casual: (13400 / 80) * 1.0 = 167 * 1.0 = 167
        // Master: (13400 / 80) * 1.75 = 167 * 1.75 = 292
        // Shark: (13400 / 80) * 2.75 = 167 * 2.75 = 459

        assertEquals(66, touristResult.scoreBreakdown.earnedCurrency)
        assertEquals(167, casualResult.scoreBreakdown.earnedCurrency)
        assertEquals(292, masterResult.scoreBreakdown.earnedCurrency)
        assertEquals(459, sharkResult.scoreBreakdown.earnedCurrency)
    }

    @Test
    fun `calculateMatchUpdate banks the pot on win`() {
        val config = ScoringConfig(baseMatchPoints = 50, comboBonusPoints = 10)
        val state =
            MemoryGameState(
                score = 100,
                currentPot = 0,
                comboMultiplier = 1,
                config = config,
                pairCount = 8,
            )
        // Match points: 50 + 10*1^2 = 60.
        // Pot: 0 + 60 = 60.
        // ScoreWithPot: 100 + 60 = 160.

        val update = ScoringCalculator.calculateMatchUpdate(state, isWon = true, matchesFound = 8)

        assertEquals(160, update.finalScore)
        assertEquals(60L, update.potentialPot) // Pot for this match
    }

    @Test
    fun `combo bonus stops growing past the max streak`() {
        val config = ScoringConfig(baseMatchPoints = 50, comboBonusPoints = 10, comboBonusMaxStreak = 3)

        fun bonusAt(streak: Int) =
            ScoringCalculator
                .calculateMatchUpdate(
                    MemoryGameState(comboMultiplier = streak, config = config, pairCount = 12),
                    isWon = false,
                    matchesFound = 1,
                ).matchComboBonus

        assertEquals(40, bonusAt(2))
        assertEquals(90, bonusAt(3))
        assertEquals(90, bonusAt(7))
    }

    @Test
    fun `calculateMatchUpdate banks the pot on a milestone`() {
        val config =
            ScoringConfig(
                baseMatchPoints = 50,
                comboBonusPoints = 10,
                matchMilestoneInterval = 4,
            )
        val state =
            MemoryGameState(
                score = 100,
                currentPot = 200,
                comboMultiplier = 1,
                config = config,
                pairCount = 8,
            )
        // Match points: 60.
        // Pot: 200 + 60 = 260.
        // Milestone (4 matches).
        // ScoreWithPot: 100 + 260 = 360.
        // Final Score: 360.

        val update = ScoringCalculator.calculateMatchUpdate(state, isWon = false, matchesFound = 4)

        assertEquals(360, update.finalScore)
    }

    @Test
    fun `determineSuccessEvent returns GameWon when isWon is true`() {
        val config = ScoringConfig()
        val event =
            ScoringCalculator.determineSuccessEvent(
                isWon = true,
                comboMultiplier = 1,
                config = config,
            )

        assertEquals(GameDomainEvent.GameWon, event)
    }

    @Test
    fun `determineSuccessEvent returns TheNutsAchieved when comboMultiplier is greater than threshold`() {
        val config = ScoringConfig(theNutsThreshold = 3)
        val event =
            ScoringCalculator.determineSuccessEvent(
                isWon = false,
                comboMultiplier = 4,
                config = config,
            )

        assertEquals(GameDomainEvent.TheNutsAchieved, event)
    }

    @Test
    fun `determineSuccessEvent returns MatchSuccess when not won and below threshold`() {
        val config = ScoringConfig(theNutsThreshold = 3)
        val event =
            ScoringCalculator.determineSuccessEvent(
                isWon = false,
                comboMultiplier = 2,
                config = config,
            )

        assertEquals(GameDomainEvent.MatchSuccess, event)
    }
}
