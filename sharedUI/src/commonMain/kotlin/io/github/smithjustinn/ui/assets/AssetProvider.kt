package io.github.smithjustinn.ui.assets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.settings_enable_heat_shield
import io.github.smithjustinn.resources.settings_enable_third_eye
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.game.components.cards.CARD_CORNER_RADIUS_DP
import io.github.smithjustinn.ui.game.components.cards.CardBack
import io.github.smithjustinn.ui.game.components.cards.CardFace
import io.github.smithjustinn.ui.game.components.cards.ShimmerEffect
import io.github.smithjustinn.ui.game.components.cards.SuitPip
import io.github.smithjustinn.ui.game.components.cards.calculateSuitColor
import io.github.smithjustinn.ui.game.components.grid.CARD_ASPECT_RATIO
import io.github.smithjustinn.utils.Constants
import org.jetbrains.compose.resources.stringResource

/**
 * AssetProvider provides Composable previews for shop items.
 * Maps shopItemId strings to their visual representations.
 */
object AssetProvider {
    /**
     * Resolves a CardBackTheme from a shop item ID.
     */
    fun getBackTheme(id: String): CardBackTheme? =
        CardBackTheme.entries.find { id.startsWith(it.id) } ?: CardBackTheme.entries.firstOrNull { it.id == id }

    /**
     * Resolves a CardSymbolTheme from a shop item ID.
     */
    fun getSymbolTheme(id: String): CardSymbolTheme? = CardSymbolTheme.entries.firstOrNull { it.id == id }

    /**
     * Renders a preview of a card asset based on the shop item ID.
     * - For card back themes: Shows the back pattern
     * - For card skins: Shows an Ace of Spades in that style (a King for the court face)
     */
    @Composable
    fun CardPreview(
        shopItemId: String,
        modifier: Modifier = Modifier,
        hexColor: String? = null,
    ) {
        val backTheme = getBackTheme(shopItemId)
        val symbolTheme = getSymbolTheme(shopItemId)

        Box(
            modifier =
                modifier
                    .aspectRatio(CARD_ASPECT_RATIO)
                    .padding(PokerTheme.spacing.small)
                    // The card's own corners: a rounder clip would shave the border at each corner.
                    .clip(RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp))
                    .background(PokerTheme.colors.cardStock),
        ) {
            when {
                backTheme != null -> {
                    // Render card back preview
                    CardBackPreview(
                        theme = backTheme,
                        hexColor = hexColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                symbolTheme != null -> {
                    // Render card face preview (Ace of Spades)
                    CardFacePreview(
                        theme = symbolTheme,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                shopItemId == Constants.FEATURE_FOUR_COLOR_SUITS -> {
                    FourColorPreview(modifier = Modifier.fillMaxSize())
                }
                shopItemId == Constants.FEATURE_THIRD_EYE -> {
                    IconOnCardPreview(
                        icon = AppIcons.Visibility,
                        backColor = PokerTheme.colors.feltGreen,
                        rotation = 180f,
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = stringResource(Res.string.settings_enable_third_eye),
                    )
                }
                shopItemId == Constants.FEATURE_HEAT_SHIELD -> {
                    IconOnCardPreview(
                        icon = AppIcons.Shield,
                        backColor = PokerTheme.colors.tacticalRed,
                        rotation = 0f,
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = stringResource(Res.string.settings_enable_heat_shield),
                    )
                }
                else -> {
                    // Unknown ID - render empty box
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    @Composable
    private fun CardBackPreview(
        theme: CardBackTheme,
        hexColor: String?,
        modifier: Modifier = Modifier,
    ) {
        val backColor = hexColor?.toColor() ?: theme.getPreferredColor()
        Box(modifier = modifier) {
            CardBack(
                theme = theme,
                backColor = backColor,
                rotation = rememberUpdatedState(0f),
            )
            ShimmerEffect()
        }
    }

    @Composable
    private fun CardFacePreview(
        theme: CardSymbolTheme,
        modifier: Modifier = Modifier,
    ) {
        val isTraditional = theme == CardSymbolTheme.TRADITIONAL
        val rank =
            when (theme) {
                CardSymbolTheme.COURT, CardSymbolTheme.TRADITIONAL -> Rank.King
                else -> Rank.Ace
            }
        val suit = if (isTraditional) Suit.Hearts else Suit.Spades
        val suitColor = if (isTraditional) PokerTheme.colors.tacticalRed else Color.Black

        Box(modifier = modifier) {
            CardFace(
                rank = rank,
                suit = suit,
                suitColor = suitColor,
                theme = theme,
            )
        }
    }

    @Composable
    private fun FourColorPreview(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier.padding(PokerTheme.spacing.small),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.weight(1f)) {
                SuitBox(Suit.Hearts, Modifier.weight(1f))
                SuitBox(Suit.Diamonds, Modifier.weight(1f))
            }
            Row(modifier = Modifier.weight(1f)) {
                SuitBox(Suit.Clubs, Modifier.weight(1f))
                SuitBox(Suit.Spades, Modifier.weight(1f))
            }
        }
    }

    @Composable
    private fun IconOnCardPreview(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        backColor: Color,
        rotation: Float,
        modifier: Modifier = Modifier,
        contentDescription: String? = null,
    ) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            CardBack(
                theme = CardBackTheme.GEOMETRIC,
                backColor = backColor,
                rotation = rememberUpdatedState(rotation),
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(48.dp),
                tint = PokerTheme.colors.goldenYellow,
            )
        }
    }

    @Composable
    private fun SuitBox(
        suit: Suit,
        modifier: Modifier = Modifier,
    ) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            SuitPip(
                suit = suit,
                color = calculateSuitColor(suit, areSuitsMultiColored = true, theme = CardSymbolTheme.CLASSIC),
                style = PokerTheme.typography.headlineSmall,
            )
        }
    }
}
