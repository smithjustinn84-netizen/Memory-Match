package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every face paints its suit marks in the colour it is given, not in the platform's emoji colours. */
@OptIn(ExperimentalTestApi::class)
class SuitPipColorTest {
    @Test
    fun pipsTakeTheSuitColor() {
        facesWithPips().forEach { theme -> Suit.entries.forEach { suit -> assertPipsAreTinted(theme, suit) } }
    }

    private fun assertPipsAreTinted(
        theme: CardSymbolTheme,
        suit: Suit,
    ) = runComposeUiTest {
        setContent {
            AppTheme {
                Box(Modifier.size(CARD_WIDTH, CARD_HEIGHT).background(Color.White)) {
                    CardFace(Rank.Queen, suit, TINT, theme, cardWidth = CARD_WIDTH)
                }
            }
        }
        val pips = onAllNodesWithText(suit.symbol)
        val count = pips.fetchSemanticsNodes().size
        assertTrue(count > 0, "$theme has no pip for $suit")

        repeat(count) { index ->
            val pixels = pips[index].captureToImage().toPixelMap()
            val colors = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
            // Over white, even a faded pip keeps the green channel of TINT full.
            assertTrue(colors.any { it.green - it.red > MIN_TINT }, "$theme $suit pip $index is not tinted")
            assertTrue(colors.none { it.red - it.green > MIN_TINT }, "$theme $suit pip $index has emoji red")
            assertTrue(colors.none { it.green < MIN_GREEN }, "$theme $suit pip $index has emoji black")
        }
    }

    // Text-only has no pips; Neon and Futuristic choose their own colour; Poker and Cyberpunk lay
    // other colours (a gold glow, a magenta echo) over or beside the mark.
    private fun facesWithPips() =
        CardSymbolTheme.entries -
            setOf(
                CardSymbolTheme.TEXT_ONLY,
                CardSymbolTheme.NEON,
                CardSymbolTheme.FUTURISTIC,
                CardSymbolTheme.POKER,
                CardSymbolTheme.CYBERPUNK,
            )

    private companion object {
        val TINT = Color(0xFF00FF00)
        val CARD_WIDTH = 240.dp
        val CARD_HEIGHT = 360.dp
        const val MIN_TINT = 0.1f
        const val MIN_GREEN = 0.8f
    }
}
