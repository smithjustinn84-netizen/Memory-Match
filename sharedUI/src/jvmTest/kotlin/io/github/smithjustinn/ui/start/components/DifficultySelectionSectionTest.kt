package io.github.smithjustinn.ui.start.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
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
import io.github.smithjustinn.ui.start.DifficultyState
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DifficultySelectionSectionTest {
    @Test
    fun allDifficultyTilesHaveEqualTouchTargetSizesOnPhoneWidth() =
        runComposeUiTest {
            val context = createTestContext()
            val state = DifficultyState()

            setContent {
                CompositionLocalProvider(
                    LocalAppGraph provides context.appGraph,
                    LocalCardTheme provides CardTheme(),
                ) {
                    AppTheme {
                        Box(modifier = Modifier.width(360.dp)) {
                            DifficultySelectionSection(
                                state = state,
                                callbacks =
                                    StartSetupCallbacks(
                                        onDifficultySelected = {},
                                        onModeSelected = {},
                                        onStartGame = {},
                                        onResumeGame = {},
                                    ),
                            )
                        }
                    }
                }
            }

            val nodes = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            val bounds = (0 until 4).map { index -> nodes[index].fetchSemanticsNode().boundsInRoot }
            val expectedWidth = bounds.first().width
            val expectedHeight = bounds.first().height

            bounds.forEach { rect ->
                assertEquals(expectedWidth, rect.width, 0.5f)
                assertEquals(expectedHeight, rect.height, 0.5f)
                assertTrue(rect.width >= 48f, "Expected touch target width >= 48px, got ${rect.width}")
                assertTrue(rect.height >= 48f, "Expected touch target height >= 48px, got ${rect.height}")
            }
        }

    @Test
    fun tappingTileLabelAreaSelectsDifficulty() =
        runComposeUiTest {
            val context = createTestContext()
            var state by mutableStateOf(DifficultyState())

            setContent {
                CompositionLocalProvider(
                    LocalAppGraph provides context.appGraph,
                    LocalCardTheme provides CardTheme(),
                ) {
                    AppTheme {
                        Box(modifier = Modifier.width(390.dp)) {
                            DifficultySelectionSection(
                                state = state,
                                callbacks =
                                    StartSetupCallbacks(
                                        onDifficultySelected = { level ->
                                            state = state.copy(selectedDifficulty = level)
                                        },
                                        onModeSelected = {},
                                        onStartGame = {},
                                        onResumeGame = {},
                                    ),
                            )
                        }
                    }
                }
            }

            val sharkNode = onNodeWithContentDescription("12 pairs, Card Shark")
            sharkNode.performTouchInput {
                click(Offset(centerX, bottom - 4f))
            }

            assertEquals(DifficultyLevel.defaultLevels[3], state.selectedDifficulty)
            sharkNode.assertIsSelected()
        }

    @Test
    fun modeHintUpdatesDynamicallyWhenGameModeChanges() =
        runComposeUiTest {
            val context = createTestContext()
            var state by mutableStateOf(DifficultyState(selectedMode = GameMode.TIME_ATTACK))

            setContent {
                CompositionLocalProvider(
                    LocalAppGraph provides context.appGraph,
                    LocalCardTheme provides CardTheme(),
                ) {
                    AppTheme {
                        Box(modifier = Modifier.width(390.dp)) {
                            DifficultySelectionSection(
                                state = state,
                                callbacks =
                                    StartSetupCallbacks(
                                        onDifficultySelected = {},
                                        onModeSelected = { mode -> state = state.copy(selectedMode = mode) },
                                        onStartGame = {},
                                        onResumeGame = {},
                                    ),
                            )
                        }
                    }
                }
            }

            onNodeWithText("Beat the clock").assertIsDisplayed()
            onNodeWithText("Daily Challenge").performClick()
            onNodeWithText("Daily mutators · one bonus a day").assertIsDisplayed()
        }

    @Test
    fun savedGameMetadataSummaryRendersAboveResumeButton() =
        runComposeUiTest {
            val context = createTestContext()
            val state =
                DifficultyState(
                    hasSavedGame = true,
                    savedGamePairCount = 10,
                    savedGameDifficulty = DifficultyType.MASTER,
                    savedGameMode = GameMode.DAILY_CHALLENGE,
                )

            setContent {
                CompositionLocalProvider(
                    LocalAppGraph provides context.appGraph,
                    LocalCardTheme provides CardTheme(),
                ) {
                    AppTheme {
                        Box(modifier = Modifier.width(390.dp)) {
                            DifficultySelectionSection(
                                state = state,
                                callbacks =
                                    StartSetupCallbacks(
                                        onDifficultySelected = {},
                                        onModeSelected = {},
                                        onStartGame = {},
                                        onResumeGame = {},
                                    ),
                            )
                        }
                    }
                }
            }

            onNodeWithText("Memory Master · 10 pairs · Daily Challenge").assertIsDisplayed()
            onNodeWithText("Resume saved game").assertIsDisplayed()
            onNodeWithText("Start new game").assertIsDisplayed()
        }

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
            every { hapticsService.vibrateTick() } returns Unit
            every { hapticsService.vibrateMatch() } returns Unit
        }
}
