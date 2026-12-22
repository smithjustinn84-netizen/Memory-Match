package io.github.smithjustinn.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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

@OptIn(ExperimentalTestApi::class)
class SettingsScreenRenderTest {
    @Test
    fun portraitSettingsRendersParlorChromeCosmeticsAndAudio() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeSettingsComponent(
                    SettingsUIState(
                        cardBacks = sampleCardBacks(),
                        symbolStyles = sampleSymbolStyles(),
                        isThirdEyeUnlocked = true,
                        isThirdEyeEnabled = false,
                        isSoundEnabled = true,
                        soundVolume = 0.8f,
                        isMusicEnabled = true,
                        musicVolume = 0.65f,
                        isPeekEnabled = true,
                        isWalkthroughCompleted = true,
                    ),
                )

            setContent {
                SettingsTestHarness(
                    context = context,
                    width = PORTRAIT_WIDTH_DP.dp,
                    height = PORTRAIT_HEIGHT_DP.dp,
                ) {
                    SettingsContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("Settings").assertIsDisplayed()
            onNodeWithContentDescription("Back").assertIsDisplayed()
            onNodeWithText("APPEARANCE").assertIsDisplayed()
            onNodeWithText("Card back style").assertIsDisplayed()
            onNodeWithContentDescription("Gilded Deco").assertIsDisplayed()
            onNodeWithText("Symbol style").assertIsDisplayed()
            onNodeWithContentDescription("Poker Face").assertIsDisplayed()
            onNodeWithText("Memory aid").assertIsDisplayed()
            onNodeWithText("GAMEPLAY & AUDIO").assertIsDisplayed()
            onNodeWithText("Sound effects").assertIsDisplayed()
            onNodeWithContentDescription("Sound effects volume").assert(hasStateDescription("80%"))
            maybeSaveSnapshot("settings_portrait_390x844.png")

            onNodeWithText("Game music").assertExists()
            onNodeWithContentDescription("Game music volume").assert(hasStateDescription("65%"))
            onNodeWithText("Enable memory peek").assertExists()
            onNodeWithText("Reset walkthrough").assertExists()
            onNodeWithText("Reset").assertExists()
        }

    @Test
    fun compactPhoneWidthRendersAllUnlockablesAndGameplayControls() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeSettingsComponent(
                    SettingsUIState(
                        cardBacks = sampleCardBacks(),
                        symbolStyles = sampleSymbolStyles(),
                        isFourColorUnlocked = true,
                        areSuitsMultiColored = true,
                        isThirdEyeUnlocked = true,
                        isThirdEyeEnabled = false,
                        isHeatShieldUnlocked = true,
                        isHeatShieldEnabled = true,
                        isSoundEnabled = true,
                        soundVolume = 0.75f,
                        isMusicEnabled = true,
                        musicVolume = 0.5f,
                        isPeekEnabled = true,
                        isWalkthroughCompleted = true,
                    ),
                )

            setContent {
                SettingsTestHarness(
                    context = context,
                    width = COMPACT_WIDTH_DP.dp,
                    height = PORTRAIT_HEIGHT_DP.dp,
                ) {
                    SettingsContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("Settings").assertIsDisplayed()
            onNodeWithText("APPEARANCE").assertIsDisplayed()
            onNodeWithText("Four color deck").assertIsDisplayed()
            onNodeWithText("Memory aid").assertIsDisplayed()
            onNodeWithText("Heat shield").assertIsDisplayed()
            onNodeWithText("Sound effects").assertExists()
            onNodeWithContentDescription("Sound effects volume").assert(hasStateDescription("75%"))
            onNodeWithText("Game music").assertExists()
            onNodeWithContentDescription("Game music volume").assert(hasStateDescription("50%"))
            onNodeWithText("Enable memory peek").assertExists()
            onNodeWithText("Reset walkthrough").assertExists()
            onNodeWithText("Reset").assertExists()
        }

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
        }

    private fun sampleCardBacks(): List<CosmeticOption> =
        listOf(
            CosmeticOption(
                id = "theme_classic",
                name = "Classic Oxblood",
                hexColor = "#7A1F2B",
                isSelected = false,
            ),
            CosmeticOption(
                id = "theme_art_deco",
                name = "Gilded Deco",
                hexColor = "#0D3B3E",
                isSelected = true,
            ),
            CosmeticOption(
                id = "theme_filigree",
                name = "Filigree",
                hexColor = "#4A2618",
                isSelected = false,
            ),
            CosmeticOption(
                id = "theme_celestial",
                name = "Midnight Celestial",
                hexColor = "#101B36",
                isSelected = false,
            ),
        )

    private fun sampleSymbolStyles(): List<CosmeticOption> =
        listOf(
            CosmeticOption(
                id = "skin_classic",
                name = "Standard Face",
                hexColor = null,
                isSelected = false,
            ),
            CosmeticOption(
                id = "skin_poker",
                name = "Poker Face",
                hexColor = null,
                isSelected = true,
            ),
            CosmeticOption(
                id = "skin_elegant",
                name = "Elegant Face",
                hexColor = null,
                isSelected = false,
            ),
            CosmeticOption(
                id = "skin_court",
                name = "Court Face",
                hexColor = null,
                isSelected = false,
            ),
        )

    @Composable
    private fun SettingsTestHarness(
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
        const val ROOT_TAG = "settings_stage_root"
        const val PORTRAIT_WIDTH_DP = 390
        const val COMPACT_WIDTH_DP = 360
        const val PORTRAIT_HEIGHT_DP = 844
        const val SETTLE_MS = 400L
    }
}

private class FakeSettingsComponent(
    initialState: SettingsUIState,
) : SettingsComponent {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<SettingsUIState> = _state

    override fun toggleSoundEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isSoundEnabled = enabled)
    }

    override fun setSoundVolume(volume: Float) {
        _state.value = _state.value.copy(soundVolume = volume)
    }

    override fun toggleMusicEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isMusicEnabled = enabled)
    }

    override fun setMusicVolume(volume: Float) {
        _state.value = _state.value.copy(musicVolume = volume)
    }

    override fun togglePeekEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isPeekEnabled = enabled)
    }

    override fun toggleSuitsMultiColored(enabled: Boolean) {
        _state.value = _state.value.copy(areSuitsMultiColored = enabled)
    }

    override fun toggleThirdEyeEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isThirdEyeEnabled = enabled)
    }

    override fun toggleHeatShieldEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isHeatShieldEnabled = enabled)
    }

    override fun selectCardBack(id: String) {
        _state.value =
            _state.value.copy(
                cardBacks = _state.value.cardBacks.map { it.copy(isSelected = it.id == id) },
            )
    }

    override fun selectSymbolStyle(id: String) {
        _state.value =
            _state.value.copy(
                symbolStyles = _state.value.symbolStyles.map { it.copy(isSelected = it.id == id) },
            )
    }

    override fun resetWalkthrough() {
        _state.value = _state.value.copy(isWalkthroughCompleted = false)
    }

    override fun onBack() = Unit
}
