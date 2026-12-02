package io.github.smithjustinn.ui.game.components.cards

import io.github.smithjustinn.domain.models.Rank
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ClassicPipsTest {
    @Test
    fun `number cards show as many pips as their rank`() {
        val numbers = Rank.entries.filter { it.symbol.toIntOrNull() != null }

        assertEquals(NUMBER_CARD_COUNT, numbers.size)
        numbers.forEach { rank -> assertEquals(rank.symbol.toInt(), classicPips(rank).size, "$rank") }
    }

    @Test
    fun `an ace shows one pip and court cards show a figure instead`() {
        assertEquals(1, classicPips(Rank.Ace).size)
        listOf(Rank.Jack, Rank.Queen, Rank.King).forEach { rank ->
            assertTrue(classicPips(rank).isEmpty(), "$rank has pips")
            assertNotNull(classicCourtArt(rank), "$rank has no figure")
        }
        assertEquals(COURT_COUNT, Rank.entries.count { classicCourtArt(it) != null })
    }

    @Test
    fun `every face is balanced left to right and no two pips share a spot`() {
        Rank.entries.forEach { rank ->
            val pips = classicPips(rank)

            assertEquals(pips.size, pips.toSet().size, "$rank repeats a pip")
            pips.forEach { pip ->
                val hasMirror = pips.any { abs(it.x - (1f - pip.x)) < EPSILON && it.y == pip.y }
                assertTrue(hasMirror, "$rank is lopsided at $pip")
            }
        }
    }

    private companion object {
        const val NUMBER_CARD_COUNT = 9
        const val COURT_COUNT = 3
        const val EPSILON = 0.001f
    }
}
