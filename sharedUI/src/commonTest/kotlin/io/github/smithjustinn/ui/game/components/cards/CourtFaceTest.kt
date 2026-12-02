package io.github.smithjustinn.ui.game.components.cards

import io.github.smithjustinn.domain.models.Rank
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CourtFaceTest {
    @Test
    fun `only jack queen and king have court art`() {
        val withArt = Rank.entries.filter { courtArt(it) != null }.toSet()

        assertEquals(setOf(Rank.Jack, Rank.Queen, Rank.King), withArt)
    }

    @Test
    fun `court art fits its own bounds and wears the suit colour`() {
        listOf(Rank.Jack, Rank.Queen, Rank.King).forEach { rank ->
            val art = assertNotNull(courtArt(rank))

            assertTrue(art.paths.any { (ink, _) -> ink == ArtInk.SUIT }, "$rank has no suit-coloured layer")
            art.paths.forEach { (_, path) ->
                val bounds = path.getBounds()
                assertTrue(bounds.left >= -1f && bounds.top >= -1f, "$rank starts outside its bounds: $bounds")
                assertTrue(bounds.right <= art.width + 1f, "$rank is wider than its bounds: $bounds")
                assertTrue(bounds.bottom <= art.height + 1f, "$rank is taller than its bounds: $bounds")
            }
        }
    }
}
