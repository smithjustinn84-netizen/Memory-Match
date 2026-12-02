package io.github.smithjustinn.ui.game.components.cards

import io.github.smithjustinn.domain.models.Rank
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TraditionalFaceTest {
    @Test
    fun `only jack queen and king have traditional court art`() {
        val withArt = Rank.entries.filter { traditionalCourtArt(it) != null }.toSet()

        assertEquals(setOf(Rank.Jack, Rank.Queen, Rank.King), withArt)
    }

    @Test
    fun `traditional court art fits its bounds and uses the four woodcut inks`() {
        val expectedInks = setOf(ArtInk.INK, ArtInk.RED, ArtInk.BLUE, ArtInk.GOLD)

        listOf(Rank.Jack, Rank.Queen, Rank.King).forEach { rank ->
            val art = assertNotNull(traditionalCourtArt(rank))
            val usedInks = art.paths.map { (ink, _) -> ink }.toSet()

            assertTrue(expectedInks.all { it in usedInks }, "$rank is missing woodcut inks: ${expectedInks - usedInks}")
            art.paths.forEach { (_, path) ->
                val bounds = path.getBounds()
                assertTrue(
                    bounds.left >= -BOUNDS_TOLERANCE && bounds.top >= -BOUNDS_TOLERANCE,
                    "$rank starts outside bounds: $bounds",
                )
                assertTrue(
                    bounds.right <= art.width + BOUNDS_TOLERANCE,
                    "$rank exceeds width ${art.width}: $bounds",
                )
                assertTrue(
                    bounds.bottom <= art.height + BOUNDS_TOLERANCE,
                    "$rank exceeds height ${art.height}: $bounds",
                )
            }
        }
    }

    private companion object {
        const val BOUNDS_TOLERANCE = 2f
    }
}
