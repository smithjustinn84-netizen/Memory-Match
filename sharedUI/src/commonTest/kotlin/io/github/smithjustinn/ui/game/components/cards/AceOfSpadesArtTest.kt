package io.github.smithjustinn.ui.game.components.cards

import kotlin.test.Test
import kotlin.test.assertTrue

class AceOfSpadesArtTest {
    @Test
    fun `classic ace of spades fits its bounds and uses suit and gold inks`() {
        val art = ClassicAceOfSpadesArt
        val usedInks = art.paths.map { (ink, _) -> ink }.toSet()

        assertTrue(ArtInk.SUIT in usedInks, "Classic Ace of Spades is missing suit ink")
        assertTrue(ArtInk.GOLD in usedInks, "Classic Ace of Spades is missing gold ink")
        assertWithinBounds(art, "ClassicAceOfSpadesArt")
    }

    @Test
    fun `traditional ace of spades fits its bounds and uses all four woodcut inks`() {
        val art = TraditionalAceOfSpadesArt
        val usedInks = art.paths.map { (ink, _) -> ink }.toSet()
        val expectedInks = setOf(ArtInk.INK, ArtInk.RED, ArtInk.BLUE, ArtInk.GOLD)

        assertTrue(
            expectedInks.all { it in usedInks },
            "Traditional Ace of Spades is missing inks: ${expectedInks - usedInks}",
        )
        assertWithinBounds(art, "TraditionalAceOfSpadesArt")
    }

    private fun assertWithinBounds(
        art: CardArt,
        label: String,
    ) {
        art.paths.forEach { (_, path) ->
            val bounds = path.getBounds()
            assertTrue(
                bounds.left >= -BOUNDS_TOLERANCE && bounds.top >= -BOUNDS_TOLERANCE,
                "$label starts outside bounds: $bounds",
            )
            assertTrue(
                bounds.right <= art.width + BOUNDS_TOLERANCE,
                "$label exceeds width ${art.width}: $bounds",
            )
            assertTrue(
                bounds.bottom <= art.height + BOUNDS_TOLERANCE,
                "$label exceeds height ${art.height}: $bounds",
            )
        }
    }

    private companion object {
        const val BOUNDS_TOLERANCE = 2f
    }
}
