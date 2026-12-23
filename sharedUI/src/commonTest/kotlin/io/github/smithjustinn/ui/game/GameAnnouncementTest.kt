package io.github.smithjustinn.ui.game

import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.ui.game.GameAnnouncement.Outcome
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

/** What gets announced, worked out from two states of the table. */
class GameAnnouncementTest {
    private val aceLeft = CardState(id = 0, suit = Suit.Hearts, rank = Rank.Ace)
    private val queen = CardState(id = 1, suit = Suit.Clubs, rank = Rank.Queen)
    private val aceRight = CardState(id = 2, suit = Suit.Hearts, rank = Rank.Ace)
    private val otherQueen = CardState(id = 3, suit = Suit.Clubs, rank = Rank.Queen)

    private fun table(vararg changed: CardState) =
        TableMoment(
            cards =
                listOf(aceLeft, queen, aceRight, otherQueen).map { card ->
                    changed.firstOrNull { it.id == card.id } ?: card
                },
        )

    private fun CardState.up() = copy(isFaceUp = true)

    private fun CardState.matched() = copy(isFaceUp = true, isMatched = true)

    private fun CardState.missed() = copy(isFaceUp = true, isError = true)

    @Test
    fun turningACardOverNamesIt() {
        val result = assertNotNull(null.next(table(), table(queen.up())))
        assertEquals(queen.up(), result.card)
        assertEquals(Outcome.NONE, result.outcome)
    }

    @Test
    fun aMatchNamesTheSecondCardAndCountsThePairs() {
        val result = assertNotNull(null.next(table(aceLeft.up()), table(aceLeft.matched(), aceRight.matched())))
        assertEquals(aceRight.id, result.card?.id)
        assertEquals(Outcome.MATCH, result.outcome)
        assertEquals(1 to 2, result.pairsFound to result.totalPairs)
    }

    @Test
    fun aMirageSwapSaysWhichPlacesChanged() {
        val before = table(aceLeft.up())
        val pair = table(aceLeft.missed(), queen.missed())
        val swapped = pair.copy(cards = pair.cards.toMutableList().apply { add(removeAt(2)) })
        assertEquals(3 to 4, assertNotNull(null.next(before, swapped)).swapped)
        assertNull(assertNotNull(null.next(before, pair)).swapped)
    }

    @Test
    fun aMissNamesTheSecondCard() {
        val result = assertNotNull(null.next(table(aceLeft.up()), table(aceLeft.missed(), queen.missed())))
        assertEquals(queen.id, result.card?.id)
        assertEquals(Outcome.MISS, result.outcome)
    }

    @Test
    fun theAnnouncementIsWithdrawnWhenTheCardsTurnBackDown() {
        val miss = GameAnnouncement(card = queen, outcome = Outcome.MISS)
        assertNull(miss.next(table(aceLeft.missed(), queen.missed()), table()))
    }

    @Test
    fun aTickChangesNothing() {
        val current = GameAnnouncement(card = queen)
        val before = table(queen.up()).copy(secondsLeft = 42)
        assertSame(current, current.next(before, before.copy(secondsLeft = 41)))
        assertSame(current, current.next(before.copy(secondsLeft = 9), before.copy(secondsLeft = 8)))
    }

    @Test
    fun lowTimeIsAnnouncedOnceAsItIsCrossed() {
        val before = table().copy(secondsLeft = 11)
        assertEquals(10, null.next(before, before.copy(secondsLeft = 10))?.secondsLeft)
        assertNull(null.next(before.copy(secondsLeft = 10), before.copy(secondsLeft = 9)))
    }

    @Test
    fun aPenaltyThatMakesTimeLowDoesNotNameTheHiddenCards() {
        val before = table(aceLeft.missed(), queen.missed()).copy(secondsLeft = 11)
        val result = assertNotNull(null.next(before, table().copy(secondsLeft = 9)))
        assertNull(result.card)
        assertEquals(9, result.secondsLeft)
    }

    @Test
    fun theEndOfTheGameIsAnnounced() {
        val before = table(aceLeft.matched(), aceRight.matched(), queen.up())
        val won =
            table(aceLeft.matched(), aceRight.matched(), queen.matched(), otherQueen.matched())
                .copy(isGameOver = true, isGameWon = true, score = 1200)
        assertEquals(Outcome.WON, null.next(before, won)?.outcome)

        val lost = before.copy(isGameOver = true, secondsLeft = 0)
        val result = assertNotNull(null.next(before.copy(secondsLeft = 1), lost))
        assertEquals(Outcome.TIME_UP, result.outcome)
        assertNull(result.secondsLeft)
    }

    @Test
    fun theEndOfThePeekIsAnnouncedWithoutNamingACard() {
        val result = assertNotNull(null.next(table().copy(isPeeking = true), table()))
        assertEquals(Outcome.PEEK_OVER, result.outcome)
        assertNull(result.card)
        assertNull(null.next(table(), table().copy(isPeeking = true)))
    }

    @Test
    fun dealingANewDeckOrResumingOneSaysNothing() {
        val current = GameAnnouncement(card = queen)
        assertNull(current.next(TableMoment(emptyList()), table(aceLeft.matched(), aceRight.matched())))
        val reshuffled = TableMoment(listOf(aceLeft, queen, aceRight, otherQueen).map { it.copy(id = 3 - it.id) })
        assertNull(current.next(table(aceLeft.up()), reshuffled))
    }
}
