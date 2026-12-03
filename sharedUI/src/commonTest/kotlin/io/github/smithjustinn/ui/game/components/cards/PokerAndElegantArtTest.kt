package io.github.smithjustinn.ui.game.components.cards

import io.github.smithjustinn.domain.models.Rank
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PokerAndElegantArtTest {
    @Test
    fun pokerArtAssetsParseWithExpectedInkRoles() {
        val pokerAssets =
            listOf(
                PokerAceOfSpadesArt,
                PokerKingArt,
                PokerQueenArt,
                PokerJackArt,
            )
        pokerAssets.forEach { art ->
            assertTrue(art.width > 0f && art.height > 0f, "Poker art must have positive bounds")
            val inks = art.paths.map { it.first }.toSet()
            assertTrue(ArtInk.SUIT in inks, "Poker art should tint with ArtInk.SUIT")
            assertTrue(ArtInk.GOLD in inks, "Poker art should include brass ArtInk.GOLD accents")
        }
    }

    @Test
    fun elegantArtAssetsParseWithExpectedInkRoles() {
        assertTrue(ElegantCornerArt.width > 0f && ElegantCornerArt.height > 0f)
        assertTrue(ArtInk.GOLD in ElegantCornerArt.paths.map { it.first })

        val elegantSubjects =
            listOf(
                ElegantAceOfSpadesArt,
                ElegantKingArt,
                ElegantQueenArt,
                ElegantJackArt,
            )
        elegantSubjects.forEach { art ->
            assertTrue(art.width > 0f && art.height > 0f, "Elegant art must have positive bounds")
            val inks = art.paths.map { it.first }.toSet()
            assertTrue(ArtInk.SUIT in inks, "Elegant art should tint with ArtInk.SUIT")
            assertTrue(ArtInk.GOLD in inks, "Elegant art should include brass ArtInk.GOLD accents")
        }
    }

    @Test
    fun courtArtResolversMapOnlyCourtRanks() {
        assertEquals(PokerKingArt, pokerCourtArt(Rank.King))
        assertEquals(PokerQueenArt, pokerCourtArt(Rank.Queen))
        assertEquals(PokerJackArt, pokerCourtArt(Rank.Jack))
        assertEquals(ElegantKingArt, elegantCourtArt(Rank.King))
        assertEquals(ElegantQueenArt, elegantCourtArt(Rank.Queen))
        assertEquals(ElegantJackArt, elegantCourtArt(Rank.Jack))

        val nonCourtRanks = Rank.entries - setOf(Rank.King, Rank.Queen, Rank.Jack)
        nonCourtRanks.forEach { rank ->
            assertNull(pokerCourtArt(rank), "Expected null poker court art for $rank")
            assertNull(elegantCourtArt(rank), "Expected null elegant court art for $rank")
        }
        listOf(Rank.King, Rank.Queen, Rank.Jack).forEach { rank ->
            assertNotNull(pokerCourtArt(rank))
            assertNotNull(elegantCourtArt(rank))
        }
    }
}
