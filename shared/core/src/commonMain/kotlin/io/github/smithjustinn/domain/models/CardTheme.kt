package io.github.smithjustinn.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class CardBackTheme(
    val id: String,
) {
    GEOMETRIC("theme_standard"),
    CLASSIC("theme_classic"),
    PATTERN("theme_pattern"),
    POKER("theme_poker"),
    EMBER("theme_ember"),
    FILIGREE("theme_filigree"),
    ART_DECO("theme_art_deco"),
    CELESTIAL("theme_celestial"),
    BOTANICAL("theme_botanical"),
    ;

    companion object {
        fun fromIdOrName(value: String): CardBackTheme =
            entries.find { value.startsWith(it.id) || it.name == value } ?: CLASSIC
    }
}

@Serializable
enum class CardSymbolTheme(
    val id: String,
) {
    CLASSIC("skin_classic"),
    MINIMAL("skin_minimal"),
    POKER("skin_poker"),
    ELEGANT("skin_elegant"),
    COURT("skin_court"),
    TRADITIONAL("skin_traditional"),
    ;

    companion object {
        fun fromIdOrName(value: String): CardSymbolTheme =
            entries.find { it.id == value || it.name == value } ?: CLASSIC
    }
}

@Serializable
data class CardTheme(
    val back: CardBackTheme = CardBackTheme.CLASSIC,
    val skin: CardSymbolTheme = CardSymbolTheme.CLASSIC,
    val backColorHex: String? = null,
)
