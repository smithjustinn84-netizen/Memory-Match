package io.github.smithjustinn.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class ShopItemType {
    THEME,
    CARD_SKIN,
    FEATURE,
}

@Serializable
data class ShopItem(
    val id: String,
    val name: String,
    val description: String,
    val price: Long,
    val type: ShopItemType,
    val hexColor: String? = null,
    val isVisible: Boolean = true,
) {
    init {
        require(price >= 0) { "Price cannot be negative" }
        require(name.isNotBlank()) { "Name cannot be blank" }
    }
}
