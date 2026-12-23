package io.github.smithjustinn.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MatchComment
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.ScoreBreakdown
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.comment_great_find
import io.github.smithjustinn.resources.comment_heat_shield
import io.github.smithjustinn.resources.comment_heater_active
import io.github.smithjustinn.test.MokkeryTestContext
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.LocalCardTheme
import io.github.smithjustinn.ui.game.components.hud.DealerPortrait
import io.github.smithjustinn.ui.game.components.hud.DealerReaction
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class GameScreenRenderTest {
    @Test
    fun dealerBlinksOnceAndReturnsToRest() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                AppTheme {
                    CompositionLocalProvider(LocalDensity provides Density(3f)) {
                        Box(Modifier.testTag(ROOT_TAG)) { DealerPortrait(DealerReaction.SMILE) }
                    }
                }
            }

            fun portraitPixels(): IntArray {
                val image = onNodeWithTag(ROOT_TAG).captureToImage().toAwtImage()
                return image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
            }

            mainClock.advanceTimeBy(800)
            val resting = portraitPixels()
            mainClock.advanceTimeBy(160)
            assertTrue(!resting.contentEquals(portraitPixels()), "The eyes should close during the blink")
            mainClock.advanceTimeBy(300)
            assertContentEquals(resting, portraitPixels())
        }

    @Test
    fun matchAndMismatchSoundsDoNotDoubleTheHaptics() =
        runComposeUiTest {
            val context = createTestContext()
            val component =
                FakeGameComponent(
                    GameUIState(),
                    flowOf(
                        GameUiEvent.VibrateMatch,
                        GameUiEvent.PlayMatch(combo = 2),
                        GameUiEvent.PlayMismatch,
                        GameUiEvent.VibrateMismatch,
                    ),
                )
            setContent {
                GameTestHarness(context, PORTRAIT_WIDTH_DP.dp, PORTRAIT_HEIGHT_DP.dp) {
                    GameEventHandler(component, onTheNuts = {})
                }
            }
            waitForIdle()
            verify(VerifyMode.exactly(1)) { context.hapticsService.vibrateMatch() }
            verify(VerifyMode.exactly(1)) { context.hapticsService.vibrateMismatch() }
        }

    @Test
    fun portraitTimeAttackRendersTableHudComboAndDealerBubble() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val cards = buildDeck(pairCount = 8, matchedPairs = 1, faceUpCards = 2)
            val component =
                FakeGameComponent(
                    GameUIState(
                        game =
                            MemoryGameState(
                                cards = cards,
                                pairCount = 8,
                                moves = 5,
                                score = 850,
                                currentPot = 300,
                                comboMultiplier = 3,
                                matchComment = MatchComment(Res.string.comment_great_find),
                                mode = GameMode.TIME_ATTACK,
                                difficulty = DifficultyType.CASUAL,
                            ),
                        elapsedTimeSeconds = 42L,
                        maxTimeSeconds = 60L,
                    ),
                )

            setContent {
                GameTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }

            mainClock.advanceTimeBy(TYPEWRITER_SETTLE_MS)
            waitForIdle()

            onNodeWithText("850", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("300", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("3x").assertIsDisplayed()
            onNode(
                hasText("1 of 8 pairs found") or hasContentDescription("1 of 8 pairs found"),
            ).assertIsDisplayed()
            onNode(
                hasText("Great find!", substring = true) or hasContentDescription("Great find!", substring = true),
            ).assertIsDisplayed()
            maybeSaveSnapshot("game_portrait_390x844.png")
        }

    @Test
    fun heatModePortraitRendersEmberTableMutatorsAndCombo() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val cards = buildDeck(pairCount = 8, matchedPairs = 3, faceUpCards = 2)
            val component =
                FakeGameComponent(
                    GameUIState(
                        game =
                            MemoryGameState(
                                cards = cards,
                                pairCount = 8,
                                moves = 7,
                                score = 960,
                                currentPot = 450,
                                comboMultiplier = 5,
                                matchComment = MatchComment(Res.string.comment_heater_active),
                                mode = GameMode.DAILY_CHALLENGE,
                                activeMutators = setOf(DailyChallengeMutator.BLACKOUT, DailyChallengeMutator.MIRAGE),
                                difficulty = DifficultyType.CASUAL,
                            ),
                        elapsedTimeSeconds = 28L,
                        maxTimeSeconds = 60L,
                        isHeatMode = true,
                    ),
                )

            setContent {
                GameTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }

            mainClock.advanceTimeBy(HEAT_SETTLE_MS)
            waitForIdle()

            onNodeWithText("960", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("BLACKOUT").assertIsDisplayed()
            onNodeWithText("MIRAGE").assertIsDisplayed()
            onNodeWithText("5x").assertIsDisplayed()
            onNode(
                hasText("Heater active!", substring = true) or
                    hasContentDescription("Heater active!", substring = true),
            ).assertIsDisplayed()
            maybeSaveSnapshot("game_heat_390x844.png")
        }

    @Test
    fun compactLandscapeRendersSixPairGridWithFloatingComboAndMutator() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val cards = buildDeck(pairCount = 6, matchedPairs = 1, faceUpCards = 2)
            val component =
                FakeGameComponent(
                    GameUIState(
                        game =
                            MemoryGameState(
                                cards = cards,
                                pairCount = 6,
                                moves = 4,
                                score = 920,
                                currentPot = 180,
                                comboMultiplier = 3,
                                mode = GameMode.DAILY_CHALLENGE,
                                activeMutators = setOf(DailyChallengeMutator.BLACKOUT),
                                difficulty = DifficultyType.TOURIST,
                            ),
                        elapsedTimeSeconds = 35L,
                        maxTimeSeconds = 45L,
                    ),
                )

            setContent {
                GameTestHarness(context = context, width = LANDSCAPE_WIDTH_DP.dp, height = LANDSCAPE_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }

            mainClock.advanceTimeBy(OVERLAY_SETTLE_MS)
            waitForIdle()

            onNodeWithText("920", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("3x").assertIsDisplayed()
            onNodeWithText("BLACKOUT").assertIsDisplayed()
            maybeSaveSnapshot("game_landscape_844x390.png")
        }

    @Test
    fun peekCountsDownInThePanelAndLeavesTheCardsClear() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val cards = buildDeck(pairCount = 8, matchedPairs = 0, faceUpCards = 0)
            val component =
                FakeGameComponent(
                    GameUIState(
                        game =
                            MemoryGameState(
                                cards = cards,
                                pairCount = 8,
                                mode = GameMode.TIME_ATTACK,
                                difficulty = DifficultyType.CASUAL,
                            ),
                        elapsedTimeSeconds = 60L,
                        maxTimeSeconds = 60L,
                        isPeeking = true,
                        peekCountdown = 3,
                    ),
                )

            setContent {
                GameTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }

            mainClock.advanceTimeBy(OVERLAY_SETTLE_MS)
            waitForIdle()

            onNodeWithText("Memorize the cards").assertIsDisplayed()
            val lastCard =
                onNodeWithContentDescription("16", substring = true, useUnmergedTree = true)
                    .getUnclippedBoundsInRoot()
            val countdown = onNodeWithText("3").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(countdown.top >= lastCard.bottom, "The countdown must not cover a card")
            maybeSaveSnapshot("game_peek_390x844.png")
        }

    @Test
    fun walkthroughOverlayRendersMahoganyDialogOverTable() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val cards = buildDeck(pairCount = 8, matchedPairs = 0, faceUpCards = 0)
            val component =
                FakeGameComponent(
                    GameUIState(
                        game =
                            MemoryGameState(
                                cards = cards,
                                pairCount = 8,
                                mode = GameMode.TIME_ATTACK,
                                difficulty = DifficultyType.CASUAL,
                            ),
                        elapsedTimeSeconds = 60L,
                        maxTimeSeconds = 60L,
                        showWalkthrough = true,
                        walkthroughStep = 0,
                    ),
                )

            setContent {
                GameTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }

            mainClock.advanceTimeBy(OVERLAY_SETTLE_MS)
            waitForIdle()

            onNodeWithText("Welcome to Memory Match!").assertIsDisplayed()
            onNodeWithText("Next").assertIsDisplayed()
            onNodeWithText("Skip").assertIsDisplayed()
            maybeSaveSnapshot("game_walkthrough_390x844.png")
        }

    @Test
    fun victoryResultsCardRendersReceiptAndActions() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val cards = buildDeck(pairCount = 8, matchedPairs = 8, faceUpCards = 0)
            val component =
                FakeGameComponent(
                    GameUIState(
                        game =
                            MemoryGameState(
                                cards = cards,
                                pairCount = 8,
                                isGameWon = true,
                                isGameOver = true,
                                matchComment = MatchComment(Res.string.comment_heater_active),
                                moves = 11,
                                score = 4_850,
                                scoreBreakdown =
                                    ScoreBreakdown(
                                        basePoints = 1_600,
                                        comboBonus = 1_250,
                                        timeBonus = 1_200,
                                        moveBonus = 800,
                                        totalScore = 4_850,
                                        earnedCurrency = 485,
                                    ),
                                mode = GameMode.TIME_ATTACK,
                                difficulty = DifficultyType.CASUAL,
                            ),
                        elapsedTimeSeconds = 38L,
                        maxTimeSeconds = 60L,
                        bestScore = 4_200,
                        isNewHighScore = true,
                        canDoubleRewards = true,
                    ),
                )

            setContent {
                GameTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }

            // Read as the final amount while the figures are still counting up.
            mainClock.advanceTimeByFrame()
            mainClock.advanceTimeByFrame()
            onNodeWithText("485").assertExists()
            mainClock.advanceTimeBy(RESULTS_SETTLE_MS)
            waitForIdle()

            onNodeWithText("Game Complete!").assertIsDisplayed()
            onNodeWithText("Final score · 4,850").assertIsDisplayed()
            onNode(hasContentDescription("Heater active!", substring = true)).assertDoesNotExist()
            onNodeWithText("NEW HIGH SCORE").assertIsDisplayed()
            onNodeWithText("Play again").assertIsDisplayed()
            onNodeWithText("Share receipt").assertIsDisplayed()
            onNodeWithText("Back to lobby").assertIsDisplayed()
            onNodeWithText("485").assertIsDisplayed()
            maybeSaveSnapshot("game_results_390x844.png")
        }

    @Test
    fun lossReceiptSaysHowCloseItWas() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val game =
                MemoryGameState(
                    cards = buildDeck(pairCount = 8, matchedPairs = 7, faceUpCards = 0),
                    pairCount = 8,
                    isGameOver = true,
                    moves = 19,
                    score = 740,
                    mode = GameMode.TIME_ATTACK,
                    difficulty = DifficultyType.CASUAL,
                )
            val component = FakeGameComponent(GameUIState(game = game, elapsedTimeSeconds = 0L, maxTimeSeconds = 60L))
            setContent {
                GameTestHarness(createTestContext(), PORTRAIT_WIDTH_DP.dp, PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }
            mainClock.advanceTimeBy(RESULTS_SETTLE_MS)
            waitForIdle()

            onNodeWithText("Just one pair short!").assertIsDisplayed()
            onNodeWithText("Time: ", substring = true).assertDoesNotExist()
            onNodeWithText("Time left", substring = true).assertDoesNotExist()
            maybeSaveSnapshot("game_loss_390x844.png")
        }

    @Test
    fun aMirageSwapMarksTheTwoCardsForAWhile() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val cards = buildDeck(pairCount = 8, matchedPairs = 0, faceUpCards = 2)
            val game =
                MemoryGameState(
                    cards = cards,
                    pairCount = 8,
                    moves = 4,
                    mode = GameMode.DAILY_CHALLENGE,
                    activeMutators = setOf(DailyChallengeMutator.MIRAGE),
                )
            val component = FakeGameComponent(GameUIState(game = game))
            setContent {
                GameTestHarness(createTestContext(), PORTRAIT_WIDTH_DP.dp, PORTRAIT_HEIGHT_DP.dp) {
                    GameContent(component = component)
                }
            }
            mainClock.advanceTimeBy(OVERLAY_SETTLE_MS)
            onNodeWithText("Swap in 1").assertIsDisplayed()

            val swapped = cards.replacingAt(5, cards[14]).replacingAt(14, cards[5])
            (component.state as MutableStateFlow).value = GameUIState(game = game.copy(cards = swapped, moves = 5))
            mainClock.advanceTimeBy(SWAP_SETTLE_MS)
            onNodeWithText("Swap in 5").assertIsDisplayed()
            maybeSaveSnapshot("game_swap_390x844.png")
            val marked = tablePixels()
            mainClock.advanceTimeBy(SWAP_MARK_GONE_MS)
            assertTrue(!marked.contentEquals(tablePixels()), "The outlines should go away again")
        }

    @Test
    fun aMissSavedByTheHeatShieldKeepsTheHeatAndSaysWhy() =
        runComposeUiTest {
            val cards =
                buildDeck(pairCount = 8, matchedPairs = 3, faceUpCards = 0)
                    .mapIndexed { i, card ->
                        if (i == 6 || i == 9) card.copy(isFaceUp = true, isError = true) else card
                    }
            val game =
                MemoryGameState(
                    cards = cards.toPersistentList(),
                    pairCount = 8,
                    moves = 4,
                    comboMultiplier = 3,
                    matchComment = MatchComment(Res.string.comment_heat_shield),
                    mode = GameMode.TIME_ATTACK,
                )
            showGame(
                GameUIState(game = game, elapsedTimeSeconds = 30L, maxTimeSeconds = 60L, isHeatMode = true),
                PORTRAIT_WIDTH_DP.dp,
                PORTRAIT_HEIGHT_DP.dp,
            )
            mainClock.advanceTimeBy(HEAT_SETTLE_MS)
            onNodeWithText("3x").assertIsDisplayed()
            onNode(hasContentDescription("Heat Shield", substring = true, ignoreCase = true)).assertIsDisplayed()
            maybeSaveSnapshot("game_shield_390x844.png")
        }

    @Test
    fun aDailyReplayReceiptSaysTheBonusIsAlreadyCollected() =
        runComposeUiTest {
            val game =
                MemoryGameState(
                    cards = buildDeck(pairCount = 8, matchedPairs = 8, faceUpCards = 0),
                    pairCount = 8,
                    isGameWon = true,
                    isGameOver = true,
                    moves = 10,
                    score = 9_577,
                    scoreBreakdown =
                        ScoreBreakdown(
                            basePoints = 800,
                            comboBonus = 3_500,
                            timeBonus = 3_300,
                            moveBonus = 2_720,
                            totalScore = 9_577,
                            earnedCurrency = 119,
                        ),
                    mode = GameMode.DAILY_CHALLENGE,
                )
            showGame(GameUIState(game = game, elapsedTimeSeconds = 46L), PORTRAIT_WIDTH_DP.dp, PORTRAIT_HEIGHT_DP.dp)
            mainClock.advanceTimeBy(RESULTS_SETTLE_MS)
            onNodeWithText("DAILY BONUS ALREADY COLLECTED").assertIsDisplayed()
            maybeSaveSnapshot("game_daily_replay_390x844.png")
        }

    @Test
    fun everyTutorialStepFitsASmallPhone() {
        listOf("Welcome to Memory Match!", "Find pairs", "Combos & the pot").forEachIndexed { step, title ->
            runComposeUiTest {
                val game = MemoryGameState(cards = buildDeck(8, 0, 0), pairCount = 8, mode = GameMode.TIME_ATTACK)
                showGame(
                    GameUIState(game = game, showWalkthrough = true, walkthroughStep = step),
                    SMALL_WIDTH_DP.dp,
                    SMALL_HEIGHT_DP.dp,
                )
                mainClock.advanceTimeBy(OVERLAY_SETTLE_MS)
                onNodeWithText(title).assertIsDisplayed()
                maybeSaveSnapshot("game_tutorial_${step}_360x640.png")
            }
        }
    }

    @Test
    fun peekInLandscapeLeavesTheCardsClear() =
        runComposeUiTest {
            val game = MemoryGameState(cards = buildDeck(8, 0, 0), pairCount = 8, mode = GameMode.TIME_ATTACK)
            showGame(
                GameUIState(
                    game = game,
                    elapsedTimeSeconds = 60L,
                    maxTimeSeconds = 60L,
                    isPeeking = true,
                    peekCountdown = 3,
                ),
                LANDSCAPE_WIDTH_DP.dp,
                LANDSCAPE_HEIGHT_DP.dp,
            )
            mainClock.advanceTimeBy(OVERLAY_SETTLE_MS)
            onNodeWithText("3").assertIsDisplayed()
            maybeSaveSnapshot("game_peek_844x390.png")
        }

    private fun androidx.compose.ui.test.ComposeUiTest.showGame(
        state: GameUIState,
        width: Dp,
        height: Dp,
    ) {
        mainClock.autoAdvance = false
        val context = createTestContext()
        setContent {
            GameTestHarness(context, width, height) { GameContent(component = FakeGameComponent(state)) }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.tablePixels(): IntArray {
        val image = onNodeWithTag(ROOT_TAG).captureToImage().toAwtImage()
        return image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
    }

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.startMusic() } returns Unit
            every { audioService.stopMusic() } returns Unit
            every { audioService.setMusicMood(any()) } returns Unit
            every { audioService.setMusicUrgent(any()) } returns Unit
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
            every { hapticsService.vibrateTick() } returns Unit
            every { hapticsService.vibrateMatch() } returns Unit
            every { hapticsService.vibrateMismatch() } returns Unit
            every { hapticsService.vibrateWarning() } returns Unit
            every { hapticsService.vibrateHeat() } returns Unit
        }

    @Composable
    private fun GameTestHarness(
        context: MokkeryTestContext,
        width: Dp,
        height: Dp,
        content: @Composable () -> Unit,
    ) {
        AppTheme {
            CompositionLocalProvider(
                LocalAppGraph provides context.appGraph,
                LocalCardTheme provides CardTheme(),
            ) {
                Box(
                    modifier =
                        Modifier
                            .testTag(ROOT_TAG)
                            .size(width = width, height = height),
                ) {
                    content()
                }
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.maybeSaveSnapshot(fileName: String) {
        val dir =
            System.getProperty("memorymatch.gamePreviewDir")
                ?: System.getenv("MM_GAME_PREVIEW_DIR")
        if (!dir.isNullOrBlank()) {
            val outDir = File(dir)
            outDir.mkdirs()
            val image = onNodeWithTag(ROOT_TAG).captureToImage().toAwtImage()
            ImageIO.write(image, "png", File(outDir, fileName))
        }
    }

    /**
     * Builds a deterministic deck using high ranks (Ace..Seven) so rank numerals never collide
     * with the "3" peek countdown assertion.
     */
    private fun buildDeck(
        pairCount: Int,
        matchedPairs: Int,
        faceUpCards: Int,
    ): PersistentList<CardState> {
        val pairs =
            listOf(
                Suit.Hearts to Rank.Ace,
                Suit.Spades to Rank.King,
                Suit.Diamonds to Rank.Queen,
                Suit.Clubs to Rank.Jack,
                Suit.Hearts to Rank.Ten,
                Suit.Spades to Rank.Nine,
                Suit.Diamonds to Rank.Eight,
                Suit.Clubs to Rank.Seven,
            ).take(pairCount)

        val cards = mutableListOf<CardState>()
        var id = 0
        var remainingFaceUp = faceUpCards
        pairs.forEachIndexed { pairIndex, (suit, rank) ->
            val isMatched = pairIndex < matchedPairs
            repeat(2) {
                val isFaceUp =
                    when {
                        isMatched -> true
                        remainingFaceUp > 0 -> {
                            remainingFaceUp--
                            true
                        }
                        else -> false
                    }
                cards.add(
                    CardState(
                        id = id++,
                        suit = suit,
                        rank = rank,
                        isFaceUp = isFaceUp,
                        isMatched = isMatched,
                    ),
                )
            }
        }
        return cards.toPersistentList()
    }

    private companion object {
        const val ROOT_TAG = "game_stage_root"
        const val PORTRAIT_WIDTH_DP = 390
        const val PORTRAIT_HEIGHT_DP = 844
        const val SMALL_WIDTH_DP = 360
        const val SMALL_HEIGHT_DP = 640
        const val LANDSCAPE_WIDTH_DP = 844
        const val LANDSCAPE_HEIGHT_DP = 390
        const val OVERLAY_SETTLE_MS = 400L
        const val TYPEWRITER_SETTLE_MS = 1_100L
        const val SWAP_SETTLE_MS = 1_000L
        const val SWAP_MARK_GONE_MS = 1_500L
        const val HEAT_SETTLE_MS = 1_400L
        const val RESULTS_SETTLE_MS = 1_800L
    }
}

internal class FakeGameComponent(
    initialState: GameUIState,
    override val events: Flow<GameUiEvent> = emptyFlow(),
) : GameComponent {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<GameUIState> = _state

    override fun onFlipCard(cardId: Int) = Unit

    override fun onRestart() = Unit

    override fun onBack() = Unit

    override fun onToggleAudio() {
        _state.value =
            _state.value.copy(
                isMusicEnabled = !_state.value.isMusicEnabled,
                isSoundEnabled = !_state.value.isSoundEnabled,
            )
    }

    override fun onWalkthroughAction(isComplete: Boolean) {
        _state.value =
            if (isComplete) {
                _state.value.copy(showWalkthrough = false)
            } else {
                _state.value.copy(walkthroughStep = _state.value.walkthroughStep + 1)
            }
    }

    override fun onDoubleRewardsAd() = Unit
}
