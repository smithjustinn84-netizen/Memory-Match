package io.github.smithjustinn.ui.start

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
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
import io.github.smithjustinn.test.MokkeryTestContext
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.LocalCardTheme
import io.github.smithjustinn.ui.splash.SplashTimeline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class StartSplashTransitionRenderTest {
    @Test
    fun settledPortraitPhoneDisplaysHeroAndSetupControls() =
        runComposeUiTest {
            val context = MokkeryTestContext(StandardTestDispatcher())
            val component = FakeStartComponent(DifficultyState(totalBalance = 12_450L, hasSavedGame = false))

            setContent {
                StartTestHarness(context = context, width = 390.dp, height = 844.dp) {
                    StartContent(component = component, playSplashIntro = false)
                }
            }

            onNodeWithText("Memory Match").assertIsDisplayed()
            onNodeWithText("Start new game").assertIsDisplayed()
            onNodeWithText("12,450", useUnmergedTree = true).assertIsDisplayed()
            maybeSaveSnapshot("start_portrait_390x844.png")
        }

    @Test
    fun compactPhoneWithSavedGameShowsResumeAndStartWithoutOverflow() =
        runComposeUiTest {
            val context = createTestContext()
            val component =
                FakeStartComponent(
                    DifficultyState(
                        totalBalance = 99_999L,
                        hasSavedGame = true,
                        savedGamePairCount = 8,
                        savedGameDifficulty = DifficultyType.CASUAL,
                        savedGameMode = GameMode.TIME_ATTACK,
                    ),
                )

            setContent {
                StartTestHarness(context = context, width = 360.dp, height = 640.dp) {
                    StartContent(component = component, playSplashIntro = false)
                }
            }

            onNodeWithText("Memory Match").assertIsDisplayed()
            onNodeWithText("Casual Player · 8 pairs · Time Attack").assertIsDisplayed()
            onNodeWithText("Resume saved game").assertIsDisplayed()
            onNodeWithText("Start new game").assertIsDisplayed()
            maybeSaveSnapshot("start_compact_360x640_saved.png")
        }

    @Test
    fun longestDifficultyNameRendersOnNarrowAndRegularPhones() {
        // "Memory Master · 10 pairs" is the widest summary.
        val longest = DifficultyLevel.defaultLevels.first { it.type == DifficultyType.MASTER }
        listOf(360 to 640, 390 to 844).forEach { (width, height) ->
            runComposeUiTest {
                val context = createTestContext()
                val component = FakeStartComponent(DifficultyState(selectedDifficulty = longest))

                setContent {
                    StartTestHarness(context = context, width = width.dp, height = height.dp) {
                        StartContent(component = component, playSplashIntro = false)
                    }
                }

                onNodeWithText("Start new game").assertIsDisplayed()
                maybeSaveSnapshot("start_longest_difficulty_${width}x$height.png")
            }
        }
    }

    @Test
    fun musicToggleMedallionSwitchesContentDescriptionAndTriggersComponent() =
        runComposeUiTest {
            val context = createTestContext()
            val component = FakeStartComponent(DifficultyState(totalBalance = 5_000L, isMusicEnabled = true))

            setContent {
                StartTestHarness(context = context, width = 390.dp, height = 844.dp) {
                    StartContent(component = component, playSplashIntro = false)
                }
            }

            onNodeWithContentDescription("Mute music").assertIsDisplayed().performClick()
            assertFalse(component.state.value.isMusicEnabled)
            assertEquals(1, component.musicToggleCount)

            onNodeWithContentDescription("Unmute music").assertIsDisplayed().performClick()
            assertTrue(component.state.value.isMusicEnabled)
            assertEquals(2, component.musicToggleCount)
        }

    @Test
    fun walletBadgeOpensShopAndDebugTopBarFitsNarrowPhone() =
        runComposeUiTest {
            val context = createTestContext()
            val component =
                FakeStartComponent(
                    DifficultyState(
                        totalBalance = 12_450L,
                        isDebugMenuAvailable = true,
                    ),
                )

            setContent {
                StartTestHarness(context = context, width = 360.dp, height = 800.dp) {
                    StartContent(component = component, playSplashIntro = false)
                }
            }

            onNodeWithContentDescription("Stats").assertIsDisplayed()
            onNodeWithContentDescription("Settings").assertIsDisplayed()
            onNodeWithContentDescription("Mute music").assertIsDisplayed()
            onNodeWithContentDescription("Debug").assertIsDisplayed()
            onNodeWithContentDescription("Bankroll: 12,450 chips. Open shop").assertIsDisplayed().performClick()
            assertTrue(component.shopClicked)
        }

    @Test
    fun landscapePhoneRendersTwoColumnCardRoomLayout() =
        runComposeUiTest {
            val context = createTestContext()
            val component = FakeStartComponent(DifficultyState(totalBalance = 4_200L, hasSavedGame = false))

            setContent {
                StartTestHarness(context = context, width = 844.dp, height = 390.dp) {
                    StartContent(component = component, playSplashIntro = false)
                }
            }

            onNodeWithText("Memory Match").assertIsDisplayed()
            onNodeWithText("Start new game").assertIsDisplayed()
            maybeSaveSnapshot("start_landscape_844x390.png")
        }

    @Test
    fun splashIntroSkipsSmoothlyOnTapAndRevealsInteractiveStart() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component = FakeStartComponent(DifficultyState(totalBalance = 1_500L))
            var splashFinished = false

            setContent {
                StartTestHarness(context = context, width = 390.dp, height = 844.dp) {
                    StartContent(
                        component = component,
                        playSplashIntro = true,
                        onSplashIntroFinished = { splashFinished = true },
                    )
                }
            }

            // Advance into the matched splash beat and capture a keyframe if requested.
            mainClock.advanceTimeBy(SplashTimeline.MATCH_AT_MS + 250L)
            waitForIdle()
            maybeSaveSnapshot("splash_match_beat_390x844.png")

            // Tap the skip overlay to glide smoothly into settled Start.
            onNodeWithContentDescription("Skip intro").performClick()
            mainClock.advanceTimeBy(SplashTimeline.SKIP_MORPH_DURATION_MS + 100L)
            waitForIdle()

            assertTrue(splashFinished, "Expected onSplashIntroFinished to fire after skip")
            onNodeWithText("Start new game").assertIsDisplayed()
            onNodeWithText("Start new game").performClick()
            assertTrue(component.startGameClicked, "Expected Start button to be interactive after skip")
        }

    @Test
    fun fullSplashIntroCompletesIntoSettledStartScreen() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component = FakeStartComponent(DifficultyState(totalBalance = 8_800L))
            var splashFinished = false

            setContent {
                StartTestHarness(context = context, width = 390.dp, height = 844.dp) {
                    StartContent(
                        component = component,
                        playSplashIntro = true,
                        onSplashIntroFinished = { splashFinished = true },
                    )
                }
            }

            // Capture mid-morph frame (~50% through the 2D upward glide).
            mainClock.advanceTimeBy(SplashTimeline.MORPH_START_MS + SplashTimeline.MORPH_DURATION_MS / 2L)
            waitForIdle()
            maybeSaveSnapshot("splash_mid_morph_390x844.png")

            // Finish the full sequence.
            mainClock.advanceTimeBy(SplashTimeline.TOTAL_INTRO_MS.toLong())
            waitForIdle()

            assertTrue(splashFinished, "Expected onSplashIntroFinished to fire at end of intro")
            assertTrue(component.entranceCompleted, "Expected StartComponent entrance completion callback")
            onNodeWithText("Start new game").assertIsDisplayed()
        }

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
            every { hapticsService.vibrateTick() } returns Unit
            every { hapticsService.vibrateMatch() } returns Unit
        }

    @Composable
    private fun StartTestHarness(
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
                            .testTag("start_stage_root")
                            .size(width = width, height = height),
                ) {
                    content()
                }
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.maybeSaveSnapshot(fileName: String) {
        val dir =
            System.getProperty("memorymatch.startPreviewDir")
                ?: System.getenv("MM_START_PREVIEW_DIR")
        if (!dir.isNullOrBlank()) {
            val outDir = File(dir)
            outDir.mkdirs()
            val image = onNodeWithTag("start_stage_root").captureToImage().toAwtImage()
            ImageIO.write(image, "png", File(outDir, fileName))
        }
    }
}

internal class FakeStartComponent(
    initialState: DifficultyState,
) : StartComponent {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<DifficultyState> = _state

    var startGameClicked = false
    var shopClicked = false
    var entranceCompleted = false
    var musicToggleCount = 0

    override fun onDifficultySelected(level: DifficultyLevel) {
        _state.value = _state.value.copy(selectedDifficulty = level)
    }

    override fun onModeSelected(mode: GameMode) {
        _state.value = _state.value.copy(selectedMode = mode)
    }

    override fun onStartGame() {
        startGameClicked = true
    }

    override fun onResumeGame() = Unit

    override fun onSettingsClick() = Unit

    override fun onStatsClick() = Unit

    override fun onShopClick() {
        shopClicked = true
    }

    override fun onDebugClick() = Unit

    override fun onToggleMusic() {
        musicToggleCount++
        _state.value = _state.value.copy(isMusicEnabled = !_state.value.isMusicEnabled)
    }

    override fun onEntranceAnimationCompleted() {
        entranceCompleted = true
        _state.value = _state.value.copy(shouldAnimateEntrance = false)
    }
}
