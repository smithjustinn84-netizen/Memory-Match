package io.github.smithjustinn.ui.stats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.LeaderboardEntry
import io.github.smithjustinn.test.MokkeryTestContext
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.LocalCardTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertFalse

@OptIn(ExperimentalTestApi::class)
class StatsScreenRenderTest {
    @Test
    fun populatedLeaderboardRendersHighRollersAtPhoneWidth() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val casualEntries = sampleCasualEntries()
            val leaderboards =
                DifficultyLevel.defaultLevels
                    .map { level ->
                        val entries =
                            if (level.type == DifficultyType.CASUAL) {
                                casualEntries
                            } else {
                                persistentListOf()
                            }
                        level to entries
                    }.toImmutableList()
            val component =
                FakeStatsComponent(
                    StatsState(
                        difficultyLeaderboards = leaderboards,
                        selectedGameMode = GameMode.TIME_ATTACK,
                    ),
                )

            setContent {
                StatsTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    StatsContent(component = component)
                }
            }

            mainClock.advanceTimeBy(INITIAL_SETTLE_MS)
            waitForIdle()

            onNodeWithContentDescription("Casual Player, 8 pairs").performClick()
            mainClock.advanceTimeBy(TAB_SETTLE_MS)
            waitForIdle()

            onNodeWithText("High Scores").assertIsDisplayed()
            onNodeWithText("CASUAL PLAYER").assertIsDisplayed()
            onNodeWithText("8 PAIRS").assertIsDisplayed()
            onNodeWithText("4,850", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("4,320", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("3,910", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("3,480", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("2,950", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("00:38").assertIsDisplayed()
            onNodeWithText("01:07").assertIsDisplayed()
            // One stop per entry for a screen reader.
            onNodeWithContentDescription("Score: 4850").assert(hasText("00:38") and hasText("MOVES") and hasText("11"))
            // Time Attack records the seconds left on the clock, not the time taken.
            onAllNodesWithText("TIME LEFT").assertCountEquals(casualEntries.size)
            maybeSaveSnapshot("stats_portrait_390x844.png")
        }

    @Test
    fun largeTextKeepsScoresTitleAndModesReadable() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val entries = sampleCasualEntries()
            val level = DifficultyLevel.defaultLevels.first { it.type == DifficultyType.CASUAL }
            val component =
                FakeStatsComponent(
                    StatsState(
                        difficultyLeaderboards = persistentListOf(level to entries),
                        selectedGameMode = GameMode.TIME_ATTACK,
                    ),
                )
            setContent {
                StatsTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                        StatsContent(component = component)
                    }
                }
            }
            mainClock.advanceTimeBy(INITIAL_SETTLE_MS)
            waitForIdle()

            maybeSaveSnapshot("stats_large_text_390x844.png")

            listOf("High Scores", "Time Attack", "Daily Challenge", "4,850").forEach { text ->
                val layouts = mutableListOf<TextLayoutResult>()
                onNodeWithText(text, useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .config[SemanticsActions.GetTextLayoutResult]
                    .action
                    ?.invoke(layouts)
                assertFalse(layouts.single().isLineEllipsized(0), "$text is cut off")
            }
        }

    @Test
    fun dailyChallengeLeaderboardShowsTimeTaken() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val entries =
                sampleCasualEntries().map { it.copy(gameMode = GameMode.DAILY_CHALLENGE) }.toImmutableList()
            val component =
                FakeStatsComponent(
                    StatsState(
                        difficultyLeaderboards =
                            persistentListOf(
                                DifficultyLevel.defaultLevels.first { it.type == DifficultyType.CASUAL } to entries,
                            ),
                        selectedGameMode = GameMode.DAILY_CHALLENGE,
                    ),
                )

            setContent {
                StatsTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    StatsContent(component = component)
                }
            }

            mainClock.advanceTimeBy(INITIAL_SETTLE_MS)
            waitForIdle()

            onAllNodesWithText("TIME").assertCountEquals(entries.size)
            onAllNodesWithText("TIME LEFT").assertCountEquals(0)
        }

    @Test
    fun emptyLeaderboardRendersTrophyMedallionAtPhoneWidth() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val leaderboards =
                DifficultyLevel.defaultLevels
                    .map { level -> level to persistentListOf<LeaderboardEntry>() }
                    .toImmutableList()
            val component =
                FakeStatsComponent(
                    StatsState(
                        difficultyLeaderboards = leaderboards,
                        selectedGameMode = GameMode.TIME_ATTACK,
                    ),
                )

            setContent {
                StatsTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    StatsContent(component = component)
                }
            }

            mainClock.advanceTimeBy(INITIAL_SETTLE_MS)
            waitForIdle()

            onNodeWithText("High Scores").assertIsDisplayed()
            onNodeWithText("THE TOURIST").assertIsDisplayed()
            onNodeWithText("6 PAIRS").assertIsDisplayed()
            onNodeWithText("No games played yet").assertIsDisplayed()
            maybeSaveSnapshot("stats_empty_390x844.png")
        }

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
        }

    private fun sampleCasualEntries(): ImmutableList<LeaderboardEntry> =
        persistentListOf(
            LeaderboardEntry(
                id = 1L,
                pairCount = 8,
                score = 4_850,
                timeSeconds = 38L,
                moves = 11,
                gameMode = GameMode.TIME_ATTACK,
            ),
            LeaderboardEntry(
                id = 2L,
                pairCount = 8,
                score = 4_320,
                timeSeconds = 44L,
                moves = 13,
                gameMode = GameMode.TIME_ATTACK,
            ),
            LeaderboardEntry(
                id = 3L,
                pairCount = 8,
                score = 3_910,
                timeSeconds = 51L,
                moves = 15,
                gameMode = GameMode.TIME_ATTACK,
            ),
            LeaderboardEntry(
                id = 4L,
                pairCount = 8,
                score = 3_480,
                timeSeconds = 58L,
                moves = 17,
                gameMode = GameMode.TIME_ATTACK,
            ),
            LeaderboardEntry(
                id = 5L,
                pairCount = 8,
                score = 2_950,
                timeSeconds = 67L,
                moves = 19,
                gameMode = GameMode.TIME_ATTACK,
            ),
        )

    @Composable
    private fun StatsTestHarness(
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

    private fun ComposeUiTest.maybeSaveSnapshot(fileName: String) {
        val dir =
            System.getenv("MM_PARLOR_PREVIEW_DIR")
                ?: System.getProperty("memorymatch.parlorPreviewDir")
        if (!dir.isNullOrBlank()) {
            val outDir = File(dir)
            outDir.mkdirs()
            val image = onNodeWithTag(ROOT_TAG).captureToImage().toAwtImage()
            ImageIO.write(image, "png", File(outDir, fileName))
        }
    }

    private companion object {
        const val ROOT_TAG = "stats_screen_root"
        const val PORTRAIT_WIDTH_DP = 390
        const val PORTRAIT_HEIGHT_DP = 844
        const val INITIAL_SETTLE_MS = 400L
        const val TAB_SETTLE_MS = 400L
    }
}

private class FakeStatsComponent(
    initialState: StatsState,
) : StatsComponent {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<StatsState> = _state

    override fun onGameModeSelected(mode: GameMode) {
        _state.value = _state.value.copy(selectedGameMode = mode)
    }

    override fun onBack() = Unit
}
