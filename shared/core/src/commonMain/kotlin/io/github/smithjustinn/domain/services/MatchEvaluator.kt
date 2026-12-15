package io.github.smithjustinn.domain.services

import io.github.smithjustinn.domain.ScoringCalculator
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.GameDomainEvent
import io.github.smithjustinn.domain.models.MemoryGameState
import kotlinx.collections.immutable.mutate
import kotlinx.collections.immutable.persistentListOf
import kotlin.random.Random

internal object MatchConstants {
    const val PAIR_SIZE = 2
}

/**
 * Domain service responsible for card flipping and match evaluation logic.
 */
object MatchEvaluator {
    /**
     * Attempts to flip a card and returns the new state and any resulting event.
     */
    fun flipCard(
        state: MemoryGameState,
        cardId: Int,
        random: Random = Random,
    ): Pair<MemoryGameState, GameDomainEvent?> {
        if (state.isGameOver) return state to null

        // A shuffle can move a card away from its id. Locate it and the open card in one pass.
        var index = -1
        var openIndex = -1
        for (i in state.cards.indices) {
            val card = state.cards[i]
            if (card.id == cardId) index = i
            if (card.isFaceUp && !card.isMatched) {
                if (openIndex >= 0) return state to null // Waiting for the mismatch reset.
                openIndex = i
            }
        }
        val card = state.cards.getOrNull(index)
        return if (card == null || card.isMatched || card.isFaceUp) {
            state to null
        } else {
            reveal(state, card, index, openIndex, random)
        }
    }

    private fun reveal(
        state: MemoryGameState,
        card: CardState,
        index: Int,
        openIndex: Int,
        random: Random,
    ): Pair<MemoryGameState, GameDomainEvent?> {
        val cards = state.cards.replacingAt(index, card.copy(isFaceUp = true))
        return if (openIndex < 0) {
            state.copy(cards = cards, lastMatchedIds = persistentListOf()) to GameDomainEvent.CardFlipped
        } else {
            // Match effects and saved ids use board order, even when the right card was tapped first.
            val first = cards[minOf(index, openIndex)]
            val second = cards[maxOf(index, openIndex)]
            checkForMatch(state.copy(cards = cards), first, second, random)
        }
    }

    /**
     * Resets all unmatched cards back to face-down.
     */
    fun resetUnmatchedCards(state: MemoryGameState): MemoryGameState {
        val newCards =
            state.cards.mutate { list ->
                for (i in list.indices) {
                    val card = list[i]
                    if (!card.isMatched && card.isFaceUp) {
                        list[i] = card.copy(isFaceUp = false, isError = false, wasSeen = true)
                    }
                }
            }

        return if (newCards !== state.cards) state.copy(cards = newCards) else state
    }
}

private fun checkForMatch(
    state: MemoryGameState,
    first: CardState,
    second: CardState,
    random: Random,
): Pair<MemoryGameState, GameDomainEvent?> =
    if (first.suit == second.suit && first.rank == second.rank) {
        handleMatchSuccess(state, first, second, random)
    } else {
        handleMatchFailure(state, first, second)
    }

private fun handleMatchSuccess(
    state: MemoryGameState,
    first: CardState,
    second: CardState,
    random: Random,
): Pair<MemoryGameState, GameDomainEvent?> {
    val newCards =
        state.cards.updateByIds(first.id, second.id) {
            it.copy(isMatched = true, isFaceUp = true)
        }
    val matchesFound = newCards.count { it.isMatched } / MatchConstants.PAIR_SIZE
    val isWon = matchesFound == state.pairCount
    val moves = state.moves + 1

    val scoringUpdate =
        ScoringCalculator.calculateMatchUpdate(
            state = state,
            isWon = isWon,
            matchesFound = matchesFound,
        )

    val newState =
        createMatchSuccessState(
            state = state,
            newCards = newCards,
            isWon = isWon,
            moves = moves,
            scoringUpdate = scoringUpdate,
            matchesFound = matchesFound,
            firstId = first.id,
            secondId = second.id,
            random = random,
        )

    return newState to
        ScoringCalculator.determineSuccessEvent(isWon, state.comboMultiplier, state.config)
}

private fun handleMatchFailure(
    state: MemoryGameState,
    first: CardState,
    second: CardState,
): Pair<MemoryGameState, GameDomainEvent?> {
    val errorCards = state.cards.updateByIds(first.id, second.id) { it.copy(isError = true) }

    return when {
        state.isHeatShieldAvailable && state.comboMultiplier > 0 -> {
            createHeatShieldUsedState(state, errorCards) to GameDomainEvent.HeatShieldUsed
        }
        else -> {
            createStandardFailureState(state, errorCards) to GameDomainEvent.MatchFailure
        }
    }
}
