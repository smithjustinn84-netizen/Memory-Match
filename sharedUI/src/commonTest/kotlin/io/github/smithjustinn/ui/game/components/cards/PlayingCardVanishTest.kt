package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.mock
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.test.NoMotion
import io.github.smithjustinn.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A matched card goes from the table by itself, leaving only its slot. */
@OptIn(ExperimentalTestApi::class)
class PlayingCardVanishTest {
    @Test
    fun matchedCardStaysAWhileThenGoes() =
        runComposeUiTest {
            var state by mutableStateOf(CardVisualState(isFaceUp = true))
            mainClock.autoAdvance = false
            setContent { Table { Card(state) } }
            mainClock.advanceTimeBy(SETTLE_MS)

            state = state.copy(isMatched = true, isRecentlyMatched = true)
            mainClock.advanceTimeBy(DURING_HOLD_MS)
            assertEquals(1, cardsOnTable())

            // The next flip ends the match for the game; the card still goes in its own time.
            state = state.copy(isRecentlyMatched = false)
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(0, cardsOnTable())
        }

    @Test
    fun matchedCardIsHeldJustAsLongWithReducedMotion() =
        runComposeUiTest(ComposeUiTestConfig(effectContext = NoMotion)) {
            var state by mutableStateOf(CardVisualState(isFaceUp = true))
            mainClock.autoAdvance = false
            setContent { Table { Card(state) } }
            mainClock.advanceTimeBy(SETTLE_MS)

            state = state.copy(isMatched = true, isRecentlyMatched = true)
            mainClock.advanceTimeBy(DURING_HOLD_MS)
            assertEquals(1, cardsOnTable())
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals(0, cardsOnTable())
        }

    @Test
    fun cardMatchedBeforeItAppearsIsAlreadyGone() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent { Table { Card(CardVisualState(isFaceUp = true, isMatched = true)) } }
            mainClock.advanceTimeBy(FRAME_MS)

            assertEquals(0, cardsOnTable())
        }

    /** A card is one element to a screen reader; the unmerged tree still shows what is drawn in it. */
    private fun ComposeUiTest.cardsOnTable(): Int {
        val cards = onAllNodes(hasClickAction(), useUnmergedTree = true)
        return cards.fetchSemanticsNodes().size
    }

    @Composable
    private fun Table(content: @Composable () -> Unit) {
        AppTheme {
            CompositionLocalProvider(LocalAppGraph provides mock<AppGraph>(MockMode.autofill), content = content)
        }
    }

    @Composable
    private fun Card(state: CardVisualState) {
        PlayingCard(content = CardContent(Suit.Hearts, Rank.Queen, state))
    }

    private companion object {
        const val FRAME_MS = 32L
        const val DURING_HOLD_MS = 500L
        const val SETTLE_MS = 2000L
    }
}
