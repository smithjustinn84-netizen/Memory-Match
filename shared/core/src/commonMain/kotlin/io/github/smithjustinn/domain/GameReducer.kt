package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.GameDomainEvent
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.services.MatchConstants
import io.github.smithjustinn.domain.services.MatchEvaluator
import io.github.smithjustinn.domain.services.MutatorEngine
import io.github.smithjustinn.utils.TimeConstants
import kotlinx.collections.immutable.persistentListOf
import kotlin.random.Random

/**
 * Everything the game logic reads and writes. [game] is what gets saved; [timeSeconds] is saved beside it.
 *
 * @property timeSeconds Seconds left in Time Attack, seconds elapsed otherwise.
 */
data class GameSnapshot(
    val game: MemoryGameState,
    val timeSeconds: Long,
) {
    init {
        require(timeSeconds >= 0) { "Time cannot be negative" }
    }
}

/** Work the reducer asks its host to do later; the host turns each one back into an action. */
sealed interface GameCommand {
    data object StartTimer : GameCommand

    data object StopTimer : GameCommand

    /** Dispatch [GameAction.ProcessMismatch] after [delayMs]. */
    data class ScheduleMismatchReset(
        val delayMs: Long,
    ) : GameCommand

    /** Drop the scheduled reset: the player's next flip has already done it. */
    data object CancelMismatchReset : GameCommand
}

data class GameTransition(
    val snapshot: GameSnapshot,
    val effects: List<GameEffect> = emptyList(),
    val commands: List<GameCommand> = emptyList(),
)

/**
 * The game rules as a pure function: `(snapshot, action) -> (snapshot, effects, commands)`.
 * No coroutines, clocks or I/O; randomness comes in through [Random], so a seeded game replays exactly.
 * [GameStateMachine] runs it and carries out the commands.
 */
@Suppress("TooManyFunctions") // One small handler per action keeps each rule readable on its own.
object GameReducer {
    const val MISMATCH_DELAY_MS = TimeConstants.MILLIS_IN_SECOND
    private const val LOW_TIME_WARNING_THRESHOLD = 5L

    /**
     * Brings a freshly loaded game in line. A game saved mid-turn can hold cards that would otherwise
     * stay face up for good, since no card can be flipped while two are showing:
     * - cards marked as a mismatch get their reset (and any Time Attack penalty) scheduled as usual;
     * - other face-up pairs were left by a card scan in an older version, so they turn back over at once, free.
     * Stale match highlights are cleared too.
     */
    fun initialize(snapshot: GameSnapshot): GameTransition =
        step(snapshot, Random) {
            if (game.lastMatchedIds.isNotEmpty()) game = game.copy(lastMatchedIds = persistentListOf())
            val cards = game.cards
            val faceUp = cards.count { it.isFaceUp && !it.isMatched }
            when {
                cards.any { it.isError } -> command(GameCommand.ScheduleMismatchReset(mismatchDelay(game)))
                faceUp >= MatchConstants.PAIR_SIZE -> game = MatchEvaluator.resetUnmatchedCards(game)
            }
        }

    fun reduce(
        snapshot: GameSnapshot,
        action: GameAction,
        random: Random = Random,
    ): GameTransition {
        if (snapshot.game.isGameOver) return GameTransition(snapshot)
        return step(snapshot, random) {
            when (action) {
                GameAction.StartGame -> command(GameCommand.StartTimer)
                is GameAction.FlipCard -> flipCard(action.cardId)
                GameAction.ProcessMismatch -> processMismatch()
                GameAction.Tick -> tick()
                GameAction.ClearComment -> game = game.copy(matchComment = null)
            }
        }
    }

    private inline fun step(
        snapshot: GameSnapshot,
        random: Random,
        block: Step.() -> Unit,
    ): GameTransition = Step(snapshot, random).apply(block).build()

    private fun Step.flipCard(cardId: Int) {
        if (isNextFlipAfterMiss(game, cardId)) {
            command(GameCommand.CancelMismatchReset)
            processMismatch()
            if (game.isGameOver) return
        }
        val before = game
        val (flipped, event) = MatchEvaluator.flipCard(before, cardId, random)
        if (flipped === before && event == null) return
        game = flipped
        when (event) {
            GameDomainEvent.CardFlipped -> +GameEffect.PlayFlipSound
            GameDomainEvent.MatchSuccess, GameDomainEvent.TheNutsAchieved -> matched(event)
            GameDomainEvent.MatchFailure -> mismatched()
            GameDomainEvent.HeatShieldUsed -> shieldUsed()
            GameDomainEvent.GameWon -> won()
            null -> Unit
        }
    }

    private fun Step.matched(event: GameDomainEvent) {
        +GameEffect.PlayFlipSound
        +GameEffect.VibrateMatch
        +GameEffect.PlayMatchSound(game.comboMultiplier)
        if (event == GameDomainEvent.TheNutsAchieved) {
            +GameEffect.PlayTheNutsSound
        } else if (game.comboMultiplier >= game.config.heatModeThreshold) {
            +GameEffect.VibrateHeat
        }
        if (game.mode == GameMode.TIME_ATTACK) {
            val bonus = TimeAttackLogic.calculateTimeGain(game.comboMultiplier, game.config)
            time += bonus
            +GameEffect.TimerUpdate(time)
            +GameEffect.TimeGain(bonus)
        }
        game = MutatorEngine.applyMutators(game, random)
    }

    private fun Step.mismatched() {
        +GameEffect.PlayFlipSound
        +GameEffect.PlayMismatch
        +GameEffect.VibrateMismatch
        command(GameCommand.ScheduleMismatchReset(mismatchDelay(game)))
        game = MutatorEngine.applyMutators(game, random)
    }

    private fun Step.shieldUsed() {
        +GameEffect.PlayFlipSound
        +GameEffect.HeatShieldUsed
        command(GameCommand.ScheduleMismatchReset(mismatchDelay(game)))
        game = MutatorEngine.applyMutators(game, random)
    }

    private fun Step.won() {
        +GameEffect.PlayFlipSound
        +GameEffect.VibrateMatch
        +GameEffect.PlayMatchSound(game.comboMultiplier)
        command(GameCommand.StopTimer)
        game = ScoringCalculator.applyFinalBonuses(game, time)
        +GameEffect.EarnCurrency(game.scoreBreakdown.earnedCurrency.toLong())
        +GameEffect.PlayWinSound
        +GameEffect.VibrateMatch
        +GameEffect.GameWon(game)
    }

    /** A player who has seen enough of a miss can tap the next card without waiting for the pair to turn back. */
    private fun isNextFlipAfterMiss(
        game: MemoryGameState,
        cardId: Int,
    ): Boolean =
        game.cards.any { it.isError } &&
            game.cards.any { it.id == cardId && !it.isFaceUp && !it.isMatched }

    private fun Step.processMismatch() {
        // Already done by the next flip, just before the host could cancel this one.
        if (game.cards.none { it.isError }) return
        if (game.mode == GameMode.TIME_ATTACK) {
            val penalty = game.config.timeAttackMismatchPenalty
            time = (time - penalty).coerceAtLeast(0)
            +GameEffect.TimerUpdate(time)
            +GameEffect.TimeLoss(penalty.toInt())
            if (time == 0L) {
                timeRanOut()
                return
            }
        }
        game = MatchEvaluator.resetUnmatchedCards(game)
    }

    private fun Step.tick() {
        if (game.mode != GameMode.TIME_ATTACK) {
            time += 1
            +GameEffect.TimerUpdate(time)
            return
        }
        time = (time - 1).coerceAtLeast(0)
        +GameEffect.TimerUpdate(time)
        when {
            time == 0L -> timeRanOut()
            time <= LOW_TIME_WARNING_THRESHOLD -> +GameEffect.VibrateTick
        }
    }

    private fun Step.timeRanOut() {
        command(GameCommand.StopTimer)
        +GameEffect.VibrateWarning
        +GameEffect.PlayLoseSound
        game = game.copy(isGameOver = true, isGameWon = false, score = 0)
        +GameEffect.GameOver
    }

    private fun mismatchDelay(game: MemoryGameState): Long =
        if (DailyChallengeMutator.BLACKOUT in game.activeMutators) MISMATCH_DELAY_MS / 2 else MISMATCH_DELAY_MS

    /** Accumulates one transition. */
    private class Step(
        var snapshot: GameSnapshot,
        val random: Random,
    ) {
        private val effects = mutableListOf<GameEffect>()
        private val commands = mutableListOf<GameCommand>()

        var game: MemoryGameState
            get() = snapshot.game
            set(value) {
                snapshot = snapshot.copy(game = value)
            }

        var time: Long
            get() = snapshot.timeSeconds
            set(value) {
                snapshot = snapshot.copy(timeSeconds = value)
            }

        operator fun GameEffect.unaryPlus() {
            effects += this
        }

        fun command(command: GameCommand) {
            commands += command
        }

        fun build() = GameTransition(snapshot, effects.toList(), commands.toList())
    }
}
