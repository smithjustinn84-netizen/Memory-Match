package io.github.smithjustinn.ui.assets

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.utils.Constants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AssetProviderTest {
    @Test
    fun `getBackTheme returns correct theme for valid IDs`() {
        assertEquals(CardBackTheme.GEOMETRIC, AssetProvider.getBackTheme("theme_standard"))
        assertEquals(CardBackTheme.CLASSIC, AssetProvider.getBackTheme("theme_classic"))
        assertEquals(CardBackTheme.POKER, AssetProvider.getBackTheme("theme_poker"))
    }

    @Test
    fun `getBackTheme returns null for invalid ID`() {
        assertNull(AssetProvider.getBackTheme("invalid_id"))
    }

    @Test
    fun `getBackTheme resolves base theme for variant IDs`() {
        assertEquals(CardBackTheme.GEOMETRIC, AssetProvider.getBackTheme("theme_standard_green"))
        assertEquals(CardBackTheme.GEOMETRIC, AssetProvider.getBackTheme("theme_standard_charcoal"))
        assertEquals(CardBackTheme.CLASSIC, AssetProvider.getBackTheme("theme_classic_blue"))
        assertEquals(CardBackTheme.POKER, AssetProvider.getBackTheme("theme_poker_red"))
    }

    @Test
    fun `getSymbolTheme returns correct theme for valid IDs`() {
        assertEquals(CardSymbolTheme.CLASSIC, AssetProvider.getSymbolTheme("skin_classic"))
        assertEquals(CardSymbolTheme.MINIMAL, AssetProvider.getSymbolTheme("skin_minimal"))
        assertEquals(CardSymbolTheme.POKER, AssetProvider.getSymbolTheme("skin_poker"))
        assertEquals(CardSymbolTheme.ELEGANT, AssetProvider.getSymbolTheme("skin_elegant"))
        assertEquals(CardSymbolTheme.COURT, AssetProvider.getSymbolTheme("skin_court"))
        assertEquals(CardSymbolTheme.TRADITIONAL, AssetProvider.getSymbolTheme("skin_traditional"))
    }

    @Test
    fun `getSymbolTheme returns null for invalid ID`() {
        assertNull(AssetProvider.getSymbolTheme("invalid_id"))
        assertNull(AssetProvider.getSymbolTheme("skin_neon"))
    }

    @Test
    fun `all shop item IDs resolve to valid themes`() {
        // Test all curated back theme IDs
        val backThemeIds =
            listOf(
                "theme_classic",
                "theme_classic_blue",
                "theme_standard",
                "theme_standard_charcoal",
                "theme_pattern",
                "theme_poker_red",
                "theme_art_deco",
                "theme_filigree",
                "theme_ember",
                "theme_botanical",
                "theme_celestial",
            )
        backThemeIds.forEach { id ->
            assertNotNull(AssetProvider.getBackTheme(id), "Back theme ID '$id' should resolve")
        }

        // Test all curated symbol theme IDs
        val symbolThemeIds =
            listOf("skin_classic", "skin_minimal", "skin_traditional", "skin_court", "skin_poker", "skin_elegant")
        symbolThemeIds.forEach { id ->
            assertNotNull(AssetProvider.getSymbolTheme(id), "Symbol theme ID '$id' should resolve")
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders card back preview successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = "theme_standard")
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders card face preview successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = "skin_classic")
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders traditional card face preview successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = "skin_traditional")
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders four color preview successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = Constants.FEATURE_FOUR_COLOR_SUITS)
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders third eye preview successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = Constants.FEATURE_THIRD_EYE)
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders heat shield preview successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = Constants.FEATURE_HEAT_SHIELD)
            }
        }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `CardPreview renders empty box for unknown ID successfully`() =
        runComposeUiTest {
            setContent {
                AssetProvider.CardPreview(shopItemId = "unknown_id")
            }
        }
}
