package io.github.smithjustinn.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.GameAction
import io.github.smithjustinn.domain.GameReducer
import io.github.smithjustinn.domain.GameSnapshot
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.test.MokkeryTestContext
import io.github.smithjustinn.theme.AppTheme
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A round played on the real rules, seen as a screen reader sees it. */
@OptIn(ExperimentalTestApi::class)
class GameScreenReaderTest {
    @Test
    fun aMissAndAMatchAreReadableAndAnnounced() =
        runComposeUiTest {
            val game = show()
            assertEquals((1..CARD_COUNT).map { "Card $it, face down" }, cards())
            assertEquals("", announcement())

            flip("Card 1, face down")
            assertEquals("Ace of Hearts.", announcement())
            assertEquals("Card 1, Ace of Hearts", cards().first())

            flip("Card 2, face down")
            assertEquals("King of Spades. No match.", announcement())
            assertEquals(listOf("Card 1, Ace of Hearts", "Card 2, King of Spades"), cards().take(2))

            game.reduce(GameAction.ProcessMismatch)
            mainClock.advanceTimeByFrame()
            mainClock.advanceTimeByFrame()
            assertEquals((1..CARD_COUNT).map { "Card $it, face down" }, cards())
            assertEquals("", announcement(), "The hidden card must not be left to read")

            flip("Card 1, face down")
            flip("Card 7, face down")
            assertEquals("Ace of Hearts. Match! 1 of 6 pairs found", announcement())
            mainClock.advanceTimeBy(SETTLE_MS)
            assertEquals("Card 1, Ace of Hearts, matched", cards().first())

            // Card 1 and card 7 have gone, and the others keep their numbers.
            flip("Card 3, face down")
            assertEquals(CARD_COUNT - 2, cards().size)
            assertEquals("Card 2, face down", cards().first())
        }

    @Test
    fun everyControlHasANameAndTheStatsAreReadOnce() =
        runComposeUiTest {
            show()
            val hasLongClickAction = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
            val actions = onAllNodes(hasClickAction() or hasLongClickAction).fetchSemanticsNodes()
            assertEquals(emptyList(), actions.filter { it.label().isEmpty() }.map { it.boundsInRoot })
            onNodeWithContentDescription("Restart game").assertHasClickAction()
            onNodeWithContentDescription("SCORE: 0").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        }

    @Test
    fun readingOrderFollowsTheGrid() =
        runComposeUiTest {
            show()
            val bounds = onAllNodes(isCard).fetchSemanticsNodes().map { it.boundsInRoot }
            assertEquals(bounds.sortedWith(compareBy({ it.top }, { it.left })), bounds)
        }

    @Test
    fun thePeekShowsTheCardsWithoutNamingThem() =
        runComposeUiTest {
            val game = show(isPeeking = true)
            assertEquals((1..CARD_COUNT).map { "Card $it, face down" }, cards())

            game.state.value = game.state.value.copy(isPeeking = false)
            repeat(FLIP_FRAMES) {
                mainClock.advanceTimeByFrame()
                assertEquals((1..CARD_COUNT).map { "Card $it, face down" }, cards())
            }
            assertEquals("Cards face down. Your turn.", announcement())
        }

    @Test
    fun onlyTheReceiptIsLeftOnceTheRoundEnds() =
        runComposeUiTest {
            val game = show()
            (0 until CARD_COUNT / 2).forEach { pair ->
                game.reduce(GameAction.FlipCard(pair))
                game.reduce(GameAction.FlipCard(pair + CARD_COUNT / 2))
                mainClock.advanceTimeByFrame()
            }
            mainClock.advanceTimeBy(SETTLE_MS)
            assertTrue(game.state.value.game.isGameWon)
            assertTrue("Game complete! Final score" in announcement(), announcement())
            assertEquals(emptyList(), cards())
        }

    @Test
    fun theWalkthroughHidesTheTableBehindIt() =
        runComposeUiTest {
            show(isWalkthrough = true)
            assertEquals(emptyList(), cards())
        }

    @Test
    fun lowTimeIsAnnouncedAndTheClockIsNot() =
        runComposeUiTest {
            val game = show(seconds = 12)
            game.reduce(GameAction.Tick)
            mainClock.advanceTimeBy(TICK_MS)
            assertEquals("", announcement())
            repeat(3) {
                game.reduce(GameAction.Tick)
                mainClock.advanceTimeBy(TICK_MS)
                assertEquals("10 seconds left.", announcement())
            }
        }

    private fun ComposeUiTest.flip(label: String) {
        onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick)
        repeat(3) { mainClock.advanceTimeByFrame() }
    }

    private fun ComposeUiTest.cards() = onAllNodes(isCard).fetchSemanticsNodes().map { it.label() }

    private fun ComposeUiTest.announcement() = onNodeWithTag(GAME_ANNOUNCER_TAG).fetchSemanticsNode().label()

    private fun ComposeUiTest.show(
        isPeeking: Boolean = false,
        isWalkthrough: Boolean = false,
        seconds: Long = 60,
    ): ReducerGameComponent {
        val context =
            MokkeryTestContext(StandardTestDispatcher()).apply {
                every { audioService.startMusic() } returns Unit
                every { audioService.stopMusic() } returns Unit
                every { audioService.setMusicMood(any()) } returns Unit
                every { audioService.setMusicUrgent(any()) } returns Unit
                every { audioService.playEffect(any(), any()) } returns Unit
                every { hapticsService.performHapticFeedback(any()) } returns Unit
                every { hapticsService.vibrateTick() } returns Unit
            }
        val component =
            ReducerGameComponent(
                GameUIState(
                    game = MemoryGameState(cards = deck(), pairCount = CARD_COUNT / 2, mode = GameMode.TIME_ATTACK),
                    elapsedTimeSeconds = seconds,
                    maxTimeSeconds = 60,
                    isPeeking = isPeeking,
                    peekCountdown = 3,
                    showWalkthrough = isWalkthrough,
                ),
            )
        mainClock.autoAdvance = false
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalAppGraph provides context.appGraph) {
                    Box(Modifier.size(390.dp, 700.dp)) { GameContent(component) }
                }
            }
        }
        mainClock.advanceTimeBy(SETTLE_MS)
        onNode(isRoot()).assertExists()
        return component
    }

    /** Six pairs; the second half of the deck repeats the first. */
    private fun deck() =
        listOf(
            Suit.Hearts to Rank.Ace,
            Suit.Spades to Rank.King,
            Suit.Diamonds to Rank.Queen,
            Suit.Clubs to Rank.Jack,
            Suit.Hearts to Rank.Ten,
            Suit.Spades to Rank.Nine,
        ).let { it + it }
            .mapIndexed { index, (suit, rank) -> CardState(id = index, suit = suit, rank = rank) }
            .toPersistentList()

    private class ReducerGameComponent(
        initialState: GameUIState,
    ) : GameComponent {
        override val state = MutableStateFlow(initialState)
        override val events: Flow<GameUiEvent> = emptyFlow()

        fun reduce(action: GameAction) {
            val before = GameSnapshot(state.value.game, state.value.elapsedTimeSeconds)
            val snapshot = GameReducer.reduce(before, action).snapshot
            state.value = state.value.copy(game = snapshot.game, elapsedTimeSeconds = snapshot.timeSeconds)
        }

        override fun onFlipCard(cardId: Int) = reduce(GameAction.FlipCard(cardId))

        override fun onRestart() = Unit

        override fun onBack() = Unit

        override fun onToggleAudio() = Unit

        override fun onWalkthroughAction(isComplete: Boolean) = Unit

        override fun onDoubleRewardsAd() = Unit
    }

    private companion object {
        const val CARD_COUNT = 12
        const val SETTLE_MS = 2_500L
        const val TICK_MS = 1_000L
        const val FLIP_FRAMES = 60

        fun SemanticsNode.label() = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString().orEmpty()

        val isCard = SemanticsMatcher("is a card") { it.label().startsWith("Card ") }
    }
}
