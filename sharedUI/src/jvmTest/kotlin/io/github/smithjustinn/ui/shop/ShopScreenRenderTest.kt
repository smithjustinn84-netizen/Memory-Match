package io.github.smithjustinn.ui.shop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasStateDescription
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
import io.github.smithjustinn.domain.models.ShopItem
import io.github.smithjustinn.domain.models.ShopItemType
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
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ShopScreenRenderTest {
    @Test
    fun portraitShopRendersParlorChromeAdRewardAndHeaderLayout() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component = FakeShopComponent(buildRichShopState(balance = 2_155L))

            setContent {
                ShopTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = PORTRAIT_HEIGHT_DP.dp) {
                    ShopContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("The Shop").assertIsDisplayed()
            onNodeWithText("2,155", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithContentDescription("Back").assertIsDisplayed()
            onNodeWithText("Free chips!").assertIsDisplayed()
            // One element per item for a screen reader: its name, its state and one action.
            onNodeWithContentDescription("Bankroll: 2,155 chips").assertHasNoClickAction()
            onNodeWithText("Free chips!").assert(hasClickLabel("Watch ad"))
            onNodeWithText("Standard Face").assert(hasStateDescription("Active")).assertIsNotEnabled()
            onNodeWithText("Minimal Face").assert(hasStateDescription("Owned") and hasClickLabel("Equip"))
            onNodeWithText("Watch ad", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("CARD FACES").assertIsDisplayed()
            onNodeWithText("Standard Face").assertIsDisplayed()
            onNodeWithText("Active", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("Minimal Face").assertIsDisplayed()
            onNodeWithText("Equip", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("CARD BACKS").assertIsDisplayed()

            maybeSaveSnapshot("shop_portrait_390x844.png")

            onNodeWithContentDescription("Back").performClick()
            assertEquals(1, component.backClickCount)

            onNodeWithText("Watch ad", useUnmergedTree = true).performClick()
            assertEquals(1, component.watchAdClickCount)

            onNodeWithText("Equip", useUnmergedTree = true).performClick()
            assertEquals(listOf("skin_minimal"), component.equippedItemIds)
        }

    @Test
    fun cardBacksSectionRendersAffordableAndUnaffordableLockedItemsAndForwardsBuy() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeShopComponent(
                    ShopState(
                        balance = 2_155L,
                        isRewardedAdAvailable = true,
                        activeThemeId = "theme_classic",
                        items = sampleCardBacks(),
                    ),
                )

            setContent {
                ShopTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = FOCUSED_HEIGHT_DP.dp) {
                    ShopContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("CARD BACKS").assertIsDisplayed()
            onNodeWithText("Gilded Deco").assertIsDisplayed()
            onNodeWithText("800", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("Midnight Celestial").assertIsDisplayed()
            onNodeWithText("3,000", useUnmergedTree = true).assertIsDisplayed()

            maybeSaveSnapshot("shop_backs.png")
            onNodeWithText("Gilded Deco").assert(hasStateDescription("800 chips") and hasClickLabel("Buy"))
            onNodeWithText("800", useUnmergedTree = true).performClick()
            assertEquals(listOf("theme_art_deco"), component.boughtItemIds)
        }

    @Test
    fun upgradesSectionRendersUnlockedAndLockedFeatures() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component =
                FakeShopComponent(
                    ShopState(
                        balance = 2_155L,
                        isRewardedAdAvailable = false,
                        unlockedItemIds = setOf("feature_four_color_suits"),
                        items = sampleUpgrades(),
                    ),
                )

            setContent {
                ShopTestHarness(context = context, width = PORTRAIT_WIDTH_DP.dp, height = FOCUSED_HEIGHT_DP.dp) {
                    ShopContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("Available soon", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("UPGRADES").assertIsDisplayed()
            maybeSaveSnapshot("shop_upgrades.png")
            onNodeWithText("Four Color Deck").assertIsDisplayed()
            onNodeWithText("Unlocked", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("Heat Shield").assertIsDisplayed()
            onNodeWithText("1,500", useUnmergedTree = true).assertIsDisplayed()
        }

    @Test
    fun compactPhoneRendersShopWithoutClippingOrHeaderCollision() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val context = createTestContext()
            val component = FakeShopComponent(buildRichShopState(balance = 99_999L))

            setContent {
                ShopTestHarness(context = context, width = COMPACT_WIDTH_DP.dp, height = COMPACT_HEIGHT_DP.dp) {
                    ShopContent(component = component)
                }
            }

            mainClock.advanceTimeBy(SETTLE_MS)
            waitForIdle()

            onNodeWithText("The Shop").assertIsDisplayed()
            onNodeWithText("99,999", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithContentDescription("Back").assertIsDisplayed()
            onNodeWithText("Free chips!").assertIsDisplayed()
            onNodeWithText("Watch ad", useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText("CARD FACES").assertIsDisplayed()
            onNodeWithText("Standard Face").assertIsDisplayed()
            onNodeWithText("Minimal Face").assertIsDisplayed()

            maybeSaveSnapshot("shop_compact.png")
            val rootBounds = onNodeWithTag(ROOT_TAG).fetchSemanticsNode().boundsInRoot
            val titleBounds = onNodeWithText("The Shop").fetchSemanticsNode().boundsInRoot
            val balanceBounds = onNodeWithText("99,999", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

            assertTrue(
                titleBounds.right <= balanceBounds.left,
                "Expected shop title (${titleBounds.right}) not to overlap balance pill (${balanceBounds.left})",
            )
            assertTrue(
                balanceBounds.right <= rootBounds.right,
                "Expected balance pill (${balanceBounds.right}) to fit within compact width (${rootBounds.right})",
            )
        }

    private fun hasClickLabel(label: String) =
        SemanticsMatcher("click action is labelled '$label'") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == label
        }

    private fun buildRichShopState(balance: Long): ShopState =
        ShopState(
            balance = balance,
            isRewardedAdAvailable = true,
            activeSkinId = "skin_classic",
            activeThemeId = "theme_classic",
            unlockedItemIds = setOf("skin_classic", "skin_minimal", "theme_classic", "feature_four_color_suits"),
            items = sampleCardFaces() + sampleCardBacks() + sampleUpgrades(),
        )

    private fun sampleCardFaces(): List<ShopItem> =
        listOf(
            ShopItem(
                id = "skin_classic",
                name = "Standard Face",
                description = "Classic pips, ringed Ace of Spades, and court art.",
                price = 0L,
                type = ShopItemType.CARD_SKIN,
            ),
            ShopItem(
                id = "skin_minimal",
                name = "Minimal Face",
                description = "Bold center rank with crisp corner pips.",
                price = 400L,
                type = ShopItemType.CARD_SKIN,
            ),
        )

    private fun sampleCardBacks(): List<ShopItem> =
        listOf(
            ShopItem(
                id = "theme_art_deco",
                name = "Gilded Deco",
                description = "Brass sunburst arches and stepped lattice on midnight teal.",
                price = 800L,
                type = ShopItemType.THEME,
                hexColor = "#0D3B3E",
            ),
            ShopItem(
                id = "theme_celestial",
                name = "Midnight Celestial",
                description = "Brass astrolabe compass and crescent moons on deep navy.",
                price = 3_000L,
                type = ShopItemType.THEME,
                hexColor = "#101B36",
            ),
        )

    private fun sampleUpgrades(): List<ShopItem> =
        listOf(
            ShopItem(
                id = "feature_four_color_suits",
                name = "Four Color Deck",
                description = "Unlock unique colors for all four card suits (Red, Blue, Green, Black).",
                price = 800L,
                type = ShopItemType.FEATURE,
            ),
            ShopItem(
                id = "feature_heat_shield",
                name = "Heat Shield",
                description = "Prevents your combo from breaking on the first mistake of the game.",
                price = 1_500L,
                type = ShopItemType.FEATURE,
            ),
        )

    private fun createTestContext(): MokkeryTestContext =
        MokkeryTestContext(StandardTestDispatcher()).apply {
            every { audioService.playEffect(any(), any()) } returns Unit
            every { hapticsService.performHapticFeedback(any()) } returns Unit
        }

    @Composable
    private fun ShopTestHarness(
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
        const val ROOT_TAG = "shop_stage_root"
        const val PORTRAIT_WIDTH_DP = 390
        const val PORTRAIT_HEIGHT_DP = 844
        const val FOCUSED_HEIGHT_DP = 760
        const val COMPACT_WIDTH_DP = 360
        const val COMPACT_HEIGHT_DP = 640
        const val SETTLE_MS = 400L
    }
}

private class FakeShopComponent(
    initialState: ShopState,
) : ShopComponent {
    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<ShopState> = _state

    var backClickCount = 0
    var watchAdClickCount = 0
    val boughtItemIds = mutableListOf<String>()
    val equippedItemIds = mutableListOf<String>()

    override fun onBackClicked() {
        backClickCount++
    }

    override fun onBuyItemClicked(item: ShopItem) {
        boughtItemIds.add(item.id)
    }

    override fun onEquipItemClicked(item: ShopItem) {
        equippedItemIds.add(item.id)
    }

    override fun onClearError() {
        _state.value = _state.value.copy(error = null)
    }

    override fun onWatchAdForRewardClicked() {
        watchAdClickCount++
    }
}
