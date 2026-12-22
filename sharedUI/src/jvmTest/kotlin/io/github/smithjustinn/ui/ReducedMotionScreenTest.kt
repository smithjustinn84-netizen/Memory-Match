package io.github.smithjustinn.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.ScoreBreakdown
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.test.MokkeryTestContext
import io.github.smithjustinn.test.NoMotion
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.ui.game.FakeGameComponent
import io.github.smithjustinn.ui.game.GameContent
import io.github.smithjustinn.ui.game.GameUIState
import io.github.smithjustinn.ui.start.DifficultyState
import io.github.smithjustinn.ui.start.FakeStartComponent
import io.github.smithjustinn.ui.start.StartContent
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.test.StandardTestDispatcher
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue

/**
 * Whole screens with the system's reduced-motion setting on: nothing on them may move by itself.
 * Set MM_MOTION_PREVIEW_DIR to save what they rest on.
 */
@OptIn(ExperimentalTestApi::class)
class ReducedMotionScreenTest {
    @Test
    fun lobbyIsStill() =
        phones.forEach { (width, height) ->
            assertStill("lobby_still_${width}x$height", width, height) {
                StartContent(FakeStartComponent(DifficultyState(totalBalance = 12_450L)))
            }
        }

    @Test
    fun tableIsStillAtLowTime() =
        phones.forEach { (width, height) ->
            assertStill("game_still_${width}x$height", width, height) { GameContent(FakeGameComponent(lowTime)) }
        }

    @Test
    fun heatTableIsStill() =
        assertStill("game_still_heat_390x844", 390, 844) {
            GameContent(FakeGameComponent(lowTime.copy(isHeatMode = true)))
        }

    @Test
    fun receiptIsStillWithoutConfetti() =
        assertStill("game_still_receipt_390x844", 390, 844) {
            GameContent(FakeGameComponent(won))
        }

    @Test
    fun splashCutsStraightToTheLobbyInSilence() =
        runComposeUiTest(ComposeUiTestConfig(effectContext = NoMotion)) {
            val context = createTestContext()
            val component = FakeStartComponent(DifficultyState())
            var isFinished = false
            show(context, 390, 844) {
                StartContent(component, playSplashIntro = true, onSplashIntroFinished = { isFinished = true })
            }
            mainClock.advanceTimeBy(FRAME_MS)
            assertTrue(isFinished)
            assertTrue(component.entranceCompleted)
            mainClock.advanceTimeBy(SETTLE_MS)
            verify(VerifyMode.not) { context.audioService.playEffect(any(), any()) }
        }

    private fun assertStill(
        name: String,
        width: Int,
        height: Int,
        content: @Composable () -> Unit,
    ) = runComposeUiTest(ComposeUiTestConfig(effectContext = NoMotion)) {
        show(createTestContext(), width, height, content)
        mainClock.advanceTimeBy(SETTLE_MS)
        val image = capture()
        save(name, image)
        val resting = image.pixels()
        repeat(FRAMES) {
            mainClock.advanceTimeBy(GAP_MS)
            assertContentEquals(resting, capture().pixels(), "$name moved")
        }
    }

    private fun ComposeUiTest.show(
        context: MokkeryTestContext,
        width: Int,
        height: Int,
        content: @Composable () -> Unit,
    ) {
        mainClock.autoAdvance = false
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalAppGraph provides context.appGraph) {
                    Box(Modifier.testTag(TAG).size(width.dp, height.dp)) { content() }
                }
            }
        }
    }

    private fun ComposeUiTest.capture() = onNodeWithTag(TAG).captureToImage().toAwtImage()

    private fun BufferedImage.pixels(): IntArray = getRGB(0, 0, width, height, null, 0, width)

    private fun save(
        name: String,
        image: BufferedImage,
    ) {
        val dir = System.getenv("MM_MOTION_PREVIEW_DIR")?.takeIf { it.isNotBlank() } ?: return
        ImageIO.write(image, "png", File(dir).apply { mkdirs() }.resolve("$name.png"))
    }

    private fun createTestContext() =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.startMusic() } returns Unit
            every { audioService.stopMusic() } returns Unit
            every { audioService.setMusicMood(any()) } returns Unit
            every { audioService.setMusicUrgent(any()) } returns Unit
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
            every { hapticsService.vibrateTick() } returns Unit
        }

    private companion object {
        const val TAG = "stage"
        const val FRAME_MS = 64L
        const val SETTLE_MS = 2_000L
        const val GAP_MS = 730L
        const val FRAMES = 3
        val phones = listOf(390 to 844, 390 to 750, 375 to 647, 360 to 640)

        /** One pair just matched, one card up, one miss, and little time left. */
        val lowTime =
            GameUIState(
                game =
                    MemoryGameState(
                        cards =
                            Rank.entries
                                .take(8)
                                .flatMapIndexed { index, rank ->
                                    List(2) {
                                        CardState(id = index * 2 + it, suit = Suit.entries[index % 4], rank = rank)
                                    }
                                }.map { card ->
                                    when (card.id) {
                                        0, 1 -> card.copy(isFaceUp = true, isMatched = true)
                                        2, 5 -> card.copy(isFaceUp = true, isError = true)
                                        else -> card
                                    }
                                }.toPersistentList(),
                        lastMatchedIds = persistentListOf(0, 1),
                        score = 850,
                        currentPot = 300,
                        comboMultiplier = 3,
                        mode = GameMode.TIME_ATTACK,
                        activeMutators = setOf(DailyChallengeMutator.MIRAGE),
                    ),
                elapsedTimeSeconds = 5,
                maxTimeSeconds = 60,
            )

        val won =
            lowTime.copy(
                game =
                    lowTime.game.copy(
                        cards =
                            lowTime.game.cards
                                .map { it.copy(isFaceUp = true, isMatched = true, isError = false) }
                                .toPersistentList(),
                        isGameWon = true,
                        isGameOver = true,
                        score = 4_850,
                        scoreBreakdown = ScoreBreakdown(basePoints = 1_600, totalScore = 4_850, earnedCurrency = 485),
                    ),
            )
    }
}
