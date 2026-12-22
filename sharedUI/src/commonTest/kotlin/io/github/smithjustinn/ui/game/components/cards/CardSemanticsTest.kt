package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.services.HapticsService
import io.github.smithjustinn.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** What a screen reader is told about one card. */
@OptIn(ExperimentalTestApi::class)
class CardSemanticsTest {
    private val haptics = mock<HapticsService>(MockMode.autofill)
    private val graph = mock<AppGraph>(MockMode.autofill) { every { hapticsService } returns haptics }

    @Test
    fun faceDownCardSaysWhereItIsAndCanBeTurnedOver() =
        runComposeUiTest {
            var flips = 0
            show { Card(CardVisualState(isFaceUp = false)) { flips++ } }

            val card = onNodeWithContentDescription("Card 7, face down").assertIsEnabled()
            val semantics = card.fetchSemanticsNode().config
            assertEquals(Role.Button, semantics.getOrNull(SemanticsProperties.Role))
            assertEquals("turn over", semantics.getOrNull(SemanticsActions.OnClick)?.label)
            card.performSemanticsAction(SemanticsActions.OnClick)
            assertEquals(1, flips)
        }

    @Test
    fun faceUpCardIsNamedAndCannotBeTurnedOver() =
        runComposeUiTest {
            show { Card(CardVisualState(isFaceUp = true)) }
            onNodeWithContentDescription("Card 7, Queen of Hearts").assertIsNotEnabled()
        }

    @Test
    fun seenCardIsMarkedOnlyWhileTheMemoryAidIsOn() =
        runComposeUiTest {
            var isAidOn by mutableStateOf(true)
            show { Card(CardVisualState(isFaceUp = false), isAidOn = isAidOn) }
            onNodeWithContentDescription("Card 7, face down, seen before").assertExists()
            isAidOn = false
            mainClock.advanceTimeBy(FRAME_MS)
            onNodeWithContentDescription("Card 7, face down").assertExists()
        }

    @Test
    fun matchedCardStaysUntilTheNextFlipThenLeavesTheTree() =
        runComposeUiTest {
            var state by mutableStateOf(CardVisualState(isFaceUp = true))
            show { Card(state) }

            state = state.copy(isMatched = true, isRecentlyMatched = true)
            // Long enough for the card itself to have gone from the table.
            mainClock.advanceTimeBy(SETTLE_MS)
            onNodeWithContentDescription("Card 7, Queen of Hearts, matched").assertIsNotEnabled()

            state = state.copy(isRecentlyMatched = false)
            mainClock.advanceTimeBy(FRAME_MS)
            assertEquals(emptyList(), spoken())
        }

    @Test
    fun peekingCardIsShownButNeverNamed() =
        runComposeUiTest {
            var state by mutableStateOf(CardVisualState(isFaceUp = false, isPeeking = true))
            show { Card(state) }
            repeat(FLIP_FRAMES) { assertHidden() }
            onNodeWithContentDescription("Card 7, face down").assertIsNotEnabled()
            assertTrue(isFaceDrawn(), "The peek should still show the face")

            state = CardVisualState(isFaceUp = false)
            repeat(FLIP_FRAMES) { assertHidden() }
            assertFalse(isFaceDrawn())
        }

    @Test
    fun cardTurningBackDownIsHiddenFromTheFirstFrame() =
        runComposeUiTest {
            var state by mutableStateOf(CardVisualState(isFaceUp = true, isError = true))
            show { Card(state) }

            state = CardVisualState(isFaceUp = false)
            mainClock.advanceTimeByFrame()
            assertTrue(isFaceDrawn(), "The face should still be on screen as the turn starts")
            repeat(FLIP_FRAMES) { assertHidden() }
        }

    private fun ComposeUiTest.assertHidden() {
        mainClock.advanceTimeByFrame()
        assertEquals(listOf("Card 7, face down"), spoken())
    }

    /** Every text and description in the tree that screen readers walk. */
    private fun ComposeUiTest.spoken(): List<String> = texts(onNode(isRoot()).fetchSemanticsNode())

    private fun texts(node: SemanticsNode): List<String> =
        node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
            node.config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .map { it.text } +
            node.children.flatMap(::texts)

    /** The unmerged tree still holds what the card cleared, so it tells what is drawn. */
    private fun ComposeUiTest.isFaceDrawn(): Boolean {
        val rank =
            SemanticsMatcher("shows the rank") { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .any { it.text == Rank.Queen.symbol }
            }
        return onAllNodes(rank, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.show(content: @Composable () -> Unit) {
        mainClock.autoAdvance = false
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalAppGraph provides graph, content = content)
            }
        }
        mainClock.advanceTimeBy(SETTLE_MS)
        assertNotNull(onNode(isRoot()).fetchSemanticsNode())
    }

    @Composable
    private fun Card(
        state: CardVisualState,
        isAidOn: Boolean = false,
        onClick: () -> Unit = {},
    ) {
        PlayingCard(
            content = CardContent(Suit.Hearts, Rank.Queen, state),
            wasSeen = isAidOn || state.isFaceUp,
            isThirdEyeEnabled = isAidOn,
            position = 7,
            onClick = onClick,
        )
    }

    private companion object {
        const val FRAME_MS = 32L
        const val SETTLE_MS = 2500L
        const val FLIP_FRAMES = 90
    }
}
