package io.github.smithjustinn.domain.balance

import io.github.smithjustinn.domain.GameAction
import io.github.smithjustinn.domain.GameEffect
import io.github.smithjustinn.domain.TimeAttackLogic
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.ScoreBreakdown
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.domain.services.MatchEvaluator
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.random.Random
import kotlin.random.asJavaRandom

/**
 * How well a simulated player remembers. These are assumptions, not measurements of real players.
 *
 * @property remember Chance that a flipped card is remembered at all.
 * @property forget Chance, per move, that each remembered card is lost again.
 * @property peekCards How many cards are taken in during the three-second peek.
 */
enum class Skill(
    val remember: Double,
    val forget: Double,
    val peekCards: Int,
) {
    RANDOM(0.0, 1.0, 0),
    WEAK(0.75, 0.15, 3),
    AVERAGE(0.90, 0.07, 5),
    STRONG(0.98, 0.02, 8),
    PERFECT(1.0, 0.0, Int.MAX_VALUE),
}

/** When the player presses Double Down, given that the game allows it. */
enum class DoubleDownPolicy { NEVER, ALWAYS, LAST_THREE_PAIRS }

data class PlayerProfile(
    val skill: Skill,
    val secondsPerFlip: Double,
    val peek: Boolean = true,
    val doubleDown: DoubleDownPolicy = DoubleDownPolicy.NEVER,
)

data class GameResult(
    val won: Boolean,
    val busted: Boolean,
    val usedDoubleDown: Boolean,
    val moves: Int,
    val score: Int,
    val breakdown: ScoreBreakdown,
    val chips: Long,
    /** Seconds left in Time Attack, seconds taken otherwise. */
    val clockSeconds: Long,
    /** Real time spent, including the peek. */
    val playSeconds: Double,
    val bestCombo: Int,
    val reachedTheNuts: Boolean,
)

/** Plays one game. Remembers cards by board position, so a Mirage swap makes memories wrong. */
class SimulatedPlayer(
    private val profile: PlayerProfile,
    private val random: Random,
) {
    private val memory = mutableMapOf<Int, Pair<Suit, Rank>>()
    private var bestCombo = 0

    fun play(
        initialState: MemoryGameState,
        gameRandom: Random,
    ): GameResult {
        val game = SimulatedGame(initialState, startTime(initialState), gameRandom)
        if (profile.peek) study(game, profile.skill.peekCards)
        game.dispatch(GameAction.StartGame)

        var usedDoubleDown = false
        while (!game.game.isGameOver && game.game.moves < MAX_MOVES) {
            if (shouldDoubleDown(game.game)) {
                usedDoubleDown = true
                game.dispatch(GameAction.DoubleDown)
                // A two-second look instead of three.
                study(game, (profile.skill.peekCards * SCAN_SHARE_OF_PEEK).coerceAtMost(MAX_STUDY).roundToInt())
                while (game.snapshot.isScanning && game.advanceToNextEvent()) Unit
            } else {
                takeTurn(game)
            }
            bestCombo = maxOf(bestCombo, game.game.comboMultiplier)
        }
        return result(game, usedDoubleDown)
    }

    private fun startTime(state: MemoryGameState) =
        if (state.mode ==
            GameMode.TIME_ATTACK
        ) {
            TimeAttackLogic.calculateInitialTime(state.pairCount, state.config)
        } else {
            0L
        }

    @Suppress("ReturnCount") // Each return is the game ending mid-turn.
    private fun takeTurn(game: SimulatedGame) {
        val pair = knownPair(game.game)
        if (!flip(game, pair?.first ?: unfamiliar(game.game) ?: return)) return
        val first = game.game.cards.indexOfFirst { it.isFaceUp && !it.isMatched }
        if (first < 0) return
        flip(game, pair?.second ?: mateOf(game.game, first) ?: unfamiliar(game.game) ?: return)
        memory.keys.removeAll { random.nextDouble() < profile.skill.forget }
        // While a mismatch is showing nothing can be flipped, so wait for it to clear.
        while (!game.game.isGameOver && game.game.cards.count(::isShowing) >= PAIR_SIZE) {
            if (!game.advanceToNextEvent()) return
        }
    }

    /** Spends the time a flip takes, then flips. Returns false if the game ended first. */
    private fun flip(
        game: SimulatedGame,
        position: Int,
    ): Boolean {
        val spread = exp(FLIP_TIME_SPREAD * random.asJavaRandom().nextGaussian())
        game.advanceBy((profile.secondsPerFlip * spread * MILLIS).roundToLong())
        if (game.game.isGameOver) return false
        val card = game.game.cards[position]
        game.dispatch(GameAction.FlipCard(card.id))
        memory.remove(position)
        if (random.nextDouble() < profile.skill.remember) memory[position] = card.suit to card.rank
        return !game.game.isGameOver
    }

    private fun knownPair(state: MemoryGameState): Pair<Int, Int>? =
        memory.entries
            .filter { isFaceDown(state.cards[it.key]) }
            .groupBy({ it.value }, { it.key })
            .values
            .firstOrNull { it.size >= PAIR_SIZE }
            ?.let { it[0] to it[1] }

    private fun mateOf(
        state: MemoryGameState,
        first: Int,
    ): Int? {
        val face = state.cards[first].let { it.suit to it.rank }
        // A random clicker has an empty memory, so never finds one.
        return memory.entries
            .firstOrNull {
                it.key != first && it.value == face &&
                    isFaceDown(
                        state.cards[it.key],
                    )
            }?.key
    }

    /** A face-down card the player can't place, or any face-down card if they know them all. */
    private fun unfamiliar(state: MemoryGameState): Int? {
        val faceDown = state.cards.indices.filter { isFaceDown(state.cards[it]) }
        return faceDown.filter { it !in memory }.ifEmpty { faceDown }.randomOrNull(random)
    }

    private fun study(
        game: SimulatedGame,
        count: Int,
    ) {
        game.game.cards.indices
            .filter { !game.game.cards[it].isMatched }
            .shuffled(random)
            .take(count)
            .forEach { memory[it] = game.game.cards[it].let { card -> card.suit to card.rank } }
    }

    private fun shouldDoubleDown(state: MemoryGameState): Boolean {
        if (profile.doubleDown == DoubleDownPolicy.NEVER) return false
        if (MatchEvaluator.activateDoubleDown(state) === state) return false
        val pairsLeft = state.cards.count { !it.isMatched } / PAIR_SIZE
        return profile.doubleDown == DoubleDownPolicy.ALWAYS || pairsLeft == MatchEvaluator.MIN_PAIRS_FOR_DOUBLE_DOWN
    }

    private fun result(
        game: SimulatedGame,
        usedDoubleDown: Boolean,
    ) = GameResult(
        won = game.game.isGameWon,
        busted = game.game.isBusted,
        usedDoubleDown = usedDoubleDown,
        moves = game.game.moves,
        score = game.game.score,
        breakdown = game.game.scoreBreakdown,
        chips = game.effects.filterIsInstance<GameEffect.EarnCurrency>().sumOf { it.amount },
        clockSeconds = game.snapshot.timeSeconds,
        playSeconds = game.now / MILLIS + if (profile.peek) PEEK_SECONDS else 0.0,
        bestCombo = bestCombo,
        reachedTheNuts = GameEffect.PlayTheNutsSound in game.effects,
    )

    private fun isFaceDown(card: CardState) = !card.isFaceUp && !card.isMatched

    private fun isShowing(card: CardState) = card.isFaceUp && !card.isMatched

    private companion object {
        const val PAIR_SIZE = 2
        const val MILLIS = 1000.0
        const val PEEK_SECONDS = 3.0
        const val SCAN_SHARE_OF_PEEK = 2.0 / 3.0
        const val MAX_STUDY = 52.0
        const val FLIP_TIME_SPREAD = 0.25

        /** Stops a hopeless player in a mode without a clock. */
        const val MAX_MOVES = 2000
    }
}
