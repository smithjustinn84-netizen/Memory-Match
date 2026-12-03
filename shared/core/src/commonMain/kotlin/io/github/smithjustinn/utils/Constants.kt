package io.github.smithjustinn.utils

/**
 * Shared constants for the application.
 */
object Constants {
    // Deep Link components
    const val DEEP_LINK_SCHEME = "memorymatch"
    const val DEEP_LINK_HOST_GAME = "game"
    const val DEEP_LINK_PREFIX = "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST_GAME"

    const val QUERY_PARAM_MODE = "mode"
    const val QUERY_PARAM_PAIRS = "pairs"
    const val QUERY_PARAM_SEED = "seed"

    // Feature IDs
    const val FEATURE_FOUR_COLOR_SUITS = "feature_four_color_suits"
    const val FEATURE_THIRD_EYE = "feature_third_eye"
    const val FEATURE_HEAT_SHIELD = "feature_heat_shield"
}
