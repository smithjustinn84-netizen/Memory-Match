package io.github.smithjustinn.ui.assets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.settings_enable_heat_shield
import io.github.smithjustinn.resources.settings_enable_third_eye
import io.github.smithjustinn.resources.settings_four_color_deck
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.game.components.cards.CARD_CORNER_RADIUS_DP
import io.github.smithjustinn.ui.game.components.cards.CardBack
import io.github.smithjustinn.ui.game.components.cards.CardFace
import io.github.smithjustinn.ui.game.components.cards.ShimmerEffect
import io.github.smithjustinn.ui.game.components.cards.calculateSuitColor
import io.github.smithjustinn.ui.game.components.grid.CARD_ASPECT_RATIO
import io.github.smithjustinn.ui.resources.upgrade_four_color
import io.github.smithjustinn.ui.resources.upgrade_heat_shield
import io.github.smithjustinn.ui.resources.upgrade_third_eye
import io.github.smithjustinn.utils.Constants
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.smithjustinn.ui.resources.Res as Art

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

    /** Fan two samples in the shop. Compact settings swatches still use a single card. */
    @Composable
    internal fun ShopPreview(
        shopItemId: String,
        modifier: Modifier = Modifier,
        hexColor: String? = null,
    ) {
        val face = getSymbolTheme(shopItemId)
        val back = getBackTheme(shopItemId)
        if (face == null && back == null) {
            CardPreview(shopItemId, modifier, hexColor)
            return
        }

        val colors = PokerTheme.colors
        val paper = PokerTheme.textures.cardPaperBrush
        val cardShape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp)
        Box(
            modifier = modifier.aspectRatio(CARD_ASPECT_RATIO).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            repeat(2) { index ->
                val front = index == 1
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(if (face != null) 0.74f else 0.80f)
                            .aspectRatio(CARD_ASPECT_RATIO)
                            .graphicsLayer {
                                val spread =
                                    when (face) {
                                        null -> 0.12f
                                        CardSymbolTheme.MINIMAL -> 0.14f
                                        else -> 0.20f
                                    }
                                translationX = size.width * if (front) spread else -spread
                                rotationZ = if (front) 6f else -11f
                                shadowElevation = 5.dp.toPx()
                                shape = cardShape
                                clip = true
                            }.background(colors.cardStock)
                            .drawBehind {
                                if (face != null && paper != null) drawRect(paper, alpha = CARD_PAPER_TEXTURE_ALPHA)
                            },
                ) {
                    if (face != null) {
                        CardFacePreview(theme = face, secondary = !front, modifier = Modifier.fillMaxSize())
                    } else if (back != null) {
                        CardBackPreview(
                            theme = back,
                            hexColor = hexColor,
                            modifier = Modifier.fillMaxSize(),
                            shimmer = front,
                        )
                    }
                }
            }
        }
    }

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
                shopItemId == Constants.FEATURE_FOUR_COLOR_SUITS ->
                    UpgradeArtwork(Art.drawable.upgrade_four_color, Res.string.settings_four_color_deck)
                shopItemId == Constants.FEATURE_THIRD_EYE ->
                    UpgradeArtwork(Art.drawable.upgrade_third_eye, Res.string.settings_enable_third_eye)
                shopItemId == Constants.FEATURE_HEAT_SHIELD ->
                    UpgradeArtwork(Art.drawable.upgrade_heat_shield, Res.string.settings_enable_heat_shield)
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
        shimmer: Boolean = true,
    ) {
        val backColor = hexColor?.toColor() ?: theme.getPreferredColor()
        Box(modifier = modifier) {
            CardBack(
                theme = theme,
                backColor = backColor,
                rotation = rememberUpdatedState(0f),
            )
            if (shimmer) ShimmerEffect()
        }
    }

    @Composable
    private fun CardFacePreview(
        theme: CardSymbolTheme,
        modifier: Modifier = Modifier,
        secondary: Boolean = false,
    ) {
        val rank =
            when {
                secondary -> Rank.Queen
                theme == CardSymbolTheme.COURT || theme == CardSymbolTheme.TRADITIONAL -> Rank.King
                else -> Rank.Ace
            }
        val red = if (theme == CardSymbolTheme.TRADITIONAL) !secondary else secondary
        val suit = if (red) Suit.Hearts else Suit.Spades
        val suitColor = calculateSuitColor(suit, areSuitsMultiColored = false, theme = theme)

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
    private fun UpgradeArtwork(
        art: DrawableResource,
        label: StringResource,
    ) {
        Image(
            painter = painterResource(art),
            contentDescription = stringResource(label),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
