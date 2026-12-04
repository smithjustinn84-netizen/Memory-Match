package io.github.smithjustinn.ui.debug

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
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
import io.github.smithjustinn.test.MokkeryTestContext
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.LocalCardTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DebugScreenRenderTest {
    @Test
    fun portraitDebugMenuRendersTopBarPanelsAndActions() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeDebugComponent(
                    DebugState(
                        balance = 12_450L,
                        adStatus = AdStatus.Idle,
                    ),
                )

            setContent {
                DebugTestHarness(
                    context = context,
                    width = PORTRAIT_WIDTH_DP.dp,
                    height = PORTRAIT_HEIGHT_DP.dp,
                ) {
                    DebugContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("Debug Menu").assertIsDisplayed()
            onNodeWithText("12,450").assertIsDisplayed()
            onNodeWithContentDescription("Back").assertIsDisplayed()
            onNodeWithText("ECONOMY").assertIsDisplayed()
            onNodeWithText("Balance: 12450").assertIsDisplayed()
            onNodeWithText("+1000 Coins").assertIsDisplayed()
            onNodeWithText("+10k Coins").assertIsDisplayed()
            onNodeWithText("Reset Balance to 0").assertIsDisplayed()
            onNodeWithText("ADS").assertIsDisplayed()
            onNodeWithText("Idle").assertIsDisplayed()
            onNodeWithText("Show Rewarded Ad").assertIsDisplayed()
            maybeSaveSnapshot("debug_portrait_390x844.png")
        }

    @Test
    fun debugActionsInvokeComponentCallbacksAndUpdateReadouts() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeDebugComponent(
                    DebugState(
                        balance = 0L,
                        adStatus = AdStatus.Idle,
                    ),
                )

            setContent {
                DebugTestHarness(
                    context = context,
                    width = PORTRAIT_WIDTH_DP.dp,
                    height = PORTRAIT_HEIGHT_DP.dp,
                ) {
                    DebugContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("+1000 Coins").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()
            onNodeWithText("Balance: 1000").assertIsDisplayed()
            onNodeWithText("1,000").assertIsDisplayed()

            onNodeWithText("+10k Coins").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()
            onNodeWithText("Balance: 11000").assertIsDisplayed()
            onNodeWithText("11,000").assertIsDisplayed()

            onNodeWithText("Reset Balance to 0").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()
            onNodeWithText("Balance: 0").assertIsDisplayed()

            onNodeWithText("Show Rewarded Ad").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()
            onNodeWithText("Reward Earned: 200").assertIsDisplayed()

            onNodeWithContentDescription("Back").performClick()
            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            assertEquals(listOf(1_000L, 10_000L), component.addedAmounts)
            assertEquals(1, component.resetCurrencyCount)
            assertEquals(1, component.showRewardedAdCount)
            assertEquals(1, component.backClickCount)
        }

    @Test
    fun compactPhoneRendersErrorAdStatusWithoutClipping() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeDebugComponent(
                    DebugState(
                        balance = 99_999L,
                        adStatus = AdStatus.Error("No fill"),
                    ),
                )

            setContent {
                DebugTestHarness(
                    context = context,
                    width = COMPACT_WIDTH_DP.dp,
                    height = COMPACT_HEIGHT_DP.dp,
                ) {
                    DebugContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("Debug Menu").assertIsDisplayed()
            onNodeWithText("99,999").assertIsDisplayed()
            onNodeWithText("Error: No fill").assertIsDisplayed()
            onNodeWithText("Show Rewarded Ad").assertIsDisplayed()
        }

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
        }

    @Composable
    private fun DebugTestHarness(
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
            System.getProperty("memorymatch.parlorPreviewDir")
                ?: System.getenv("MM_PARLOR_PREVIEW_DIR")
        if (!dir.isNullOrBlank()) {
            val outDir = File(dir)
            outDir.mkdirs()
            val image = onNodeWithTag(ROOT_TAG).captureToImage().toAwtImage()
            ImageIO.write(image, "png", File(outDir, fileName))
        }
    }

    private companion object {
        const val ROOT_TAG = "debug_stage_root"
        const val PORTRAIT_WIDTH_DP = 390
        const val PORTRAIT_HEIGHT_DP = 844
        const val COMPACT_WIDTH_DP = 360
        const val COMPACT_HEIGHT_DP = 640
        const val SETTLE_MS = 400L
    }
}

private class FakeDebugComponent(
    initialState: DebugState,
) : DebugComponent {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<DebugState> = _state

    var backClickCount = 0
    var showRewardedAdCount = 0
    var resetCurrencyCount = 0
    val addedAmounts = mutableListOf<Long>()

    override fun onBackClicked() {
        backClickCount++
    }

    override fun onShowRewardedAdClicked() {
        showRewardedAdCount++
        _state.value = _state.value.copy(adStatus = AdStatus.RewardEarned(amount = REWARD_AMOUNT))
    }

    override fun onAddCurrencyClicked(amount: Long) {
        addedAmounts.add(amount)
        _state.value = _state.value.copy(balance = _state.value.balance + amount)
    }

    override fun onResetCurrencyClicked() {
        resetCurrencyCount++
        _state.value = _state.value.copy(balance = 0L)
    }

    private companion object {
        const val REWARD_AMOUNT = 200
    }
}
