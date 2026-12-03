package io.github.smithjustinn.domain.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CardThemeTest {
    @Test
    fun testCardBackThemeFromIdOrName() {
        // Exact ID match
        assertEquals(CardBackTheme.GEOMETRIC, CardBackTheme.fromIdOrName("theme_standard"))
        assertEquals(CardBackTheme.PATTERN, CardBackTheme.fromIdOrName("theme_pattern"))
        assertEquals(CardBackTheme.FILIGREE, CardBackTheme.fromIdOrName("theme_filigree"))
        assertEquals(CardBackTheme.EMBER, CardBackTheme.fromIdOrName("theme_ember"))
        assertEquals(CardBackTheme.ART_DECO, CardBackTheme.fromIdOrName("theme_art_deco"))
        assertEquals(CardBackTheme.CELESTIAL, CardBackTheme.fromIdOrName("theme_celestial"))
        assertEquals(CardBackTheme.BOTANICAL, CardBackTheme.fromIdOrName("theme_botanical"))

        // Exact name match
        assertEquals(CardBackTheme.CLASSIC, CardBackTheme.fromIdOrName("CLASSIC"))
        assertEquals(CardBackTheme.POKER, CardBackTheme.fromIdOrName("POKER"))

        // Value starting with ID
        assertEquals(CardBackTheme.GEOMETRIC, CardBackTheme.fromIdOrName("theme_standard_suffix"))
        assertEquals(CardBackTheme.PATTERN, CardBackTheme.fromIdOrName("theme_pattern_other"))

        // Fallback to CLASSIC for invalid inputs
        assertEquals(CardBackTheme.CLASSIC, CardBackTheme.fromIdOrName("invalid_theme"))
        assertEquals(CardBackTheme.CLASSIC, CardBackTheme.fromIdOrName(""))
    }

    @Test
    fun testCardSymbolThemeFromIdOrName() {
        // Exact ID match
        assertEquals(CardSymbolTheme.CLASSIC, CardSymbolTheme.fromIdOrName("skin_classic"))
        assertEquals(CardSymbolTheme.ELEGANT, CardSymbolTheme.fromIdOrName("skin_elegant"))
        assertEquals(CardSymbolTheme.COURT, CardSymbolTheme.fromIdOrName("skin_court"))
        assertEquals(CardSymbolTheme.TRADITIONAL, CardSymbolTheme.fromIdOrName("skin_traditional"))

        // Exact name match
        assertEquals(CardSymbolTheme.MINIMAL, CardSymbolTheme.fromIdOrName("MINIMAL"))
        assertEquals(CardSymbolTheme.POKER, CardSymbolTheme.fromIdOrName("POKER"))
        assertEquals(CardSymbolTheme.TRADITIONAL, CardSymbolTheme.fromIdOrName("TRADITIONAL"))

        // Fallback to CLASSIC for retired or invalid inputs
        assertEquals(CardSymbolTheme.CLASSIC, CardSymbolTheme.fromIdOrName("skin_neon"))
        assertEquals(CardSymbolTheme.CLASSIC, CardSymbolTheme.fromIdOrName("skin_pixel"))
        assertEquals(CardSymbolTheme.CLASSIC, CardSymbolTheme.fromIdOrName("skin_elegant_suffix"))
        assertEquals(CardSymbolTheme.CLASSIC, CardSymbolTheme.fromIdOrName("invalid_skin"))
        assertEquals(CardSymbolTheme.CLASSIC, CardSymbolTheme.fromIdOrName(""))
    }

    @Test
    fun testCardThemeDefaults() {
        val theme = CardTheme()
        assertEquals(CardBackTheme.CLASSIC, theme.back)
        assertEquals(CardSymbolTheme.CLASSIC, theme.skin)
        assertNull(theme.backColorHex)

        val customTheme =
            CardTheme(
                back = CardBackTheme.POKER,
                skin = CardSymbolTheme.ELEGANT,
                backColorHex = "#FFFFFF",
            )
        assertEquals(CardBackTheme.POKER, customTheme.back)
        assertEquals(CardSymbolTheme.ELEGANT, customTheme.skin)
        assertEquals("#FFFFFF", customTheme.backColorHex)
    }
}
