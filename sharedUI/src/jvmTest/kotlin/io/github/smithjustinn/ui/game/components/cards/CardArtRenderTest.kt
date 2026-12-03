package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.CoalBack
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.assets.getPreferredColor
import io.github.smithjustinn.ui.components.pokerBackground
import io.github.smithjustinn.ui.game.components.grid.CARD_ASPECT_RATIO
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CardArtRenderTest {
    @Test
    fun aceOfSpadesAndCourtPortraitsRenderCrisply() =
        runComposeUiTest {
            val specs =
                listOf(
                    CardSpec("classic_ace", Rank.Ace, Suit.Spades, CardSymbolTheme.CLASSIC, multiColor = false),
                    CardSpec("traditional_ace", Rank.Ace, Suit.Spades, CardSymbolTheme.TRADITIONAL, multiColor = false),
                    CardSpec("court_king", Rank.King, Suit.Spades, CardSymbolTheme.COURT, multiColor = false),
                    CardSpec("court_queen", Rank.Queen, Suit.Hearts, CardSymbolTheme.COURT, multiColor = false),
                    CardSpec("court_jack", Rank.Jack, Suit.Diamonds, CardSymbolTheme.COURT, multiColor = true),
                )

            setContent {
                AppTheme {
                    val paperBrush = PokerTheme.textures.cardPaperBrush
                    Box(
                        modifier =
                            Modifier
                                .testTag("card_art_specimen")
                                .pokerBackground()
                                .padding(SHEET_PADDING_DP.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP_DP.dp)) {
                            specs.forEach { spec ->
                                val suitColor = calculateSuitColor(spec.suit, spec.multiColor, spec.skin)
                                Card(
                                    modifier =
                                        Modifier
                                            .width(CARD_WIDTH_DP.dp)
                                            .aspectRatio(CARD_ASPECT_RATIO)
                                            .testTag(spec.tag),
                                    shape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp),
                                    colors = CardDefaults.cardColors(containerColor = PokerTheme.colors.cardStock),
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .drawBehind {
                                                    if (paperBrush != null) {
                                                        drawRect(brush = paperBrush, alpha = CARD_PAPER_TEXTURE_ALPHA)
                                                    }
                                                },
                                    ) {
                                        CardFace(
                                            rank = spec.rank,
                                            suit = spec.suit,
                                            suitColor = suitColor,
                                            theme = spec.skin,
                                            cardWidth = CARD_WIDTH_DP.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            waitForIdle()
            specs.forEach { spec ->
                val pixels = onNodeWithTag(spec.tag).captureToImage().toPixelMap()
                val distinctColors =
                    (0 until pixels.width step SAMPLE_STRIDE)
                        .flatMap { x -> (0 until pixels.height step SAMPLE_STRIDE).map { y -> pixels[x, y] } }
                        .distinct()
                        .size
                assertTrue(
                    distinctColors > MIN_DISTINCT_COLORS,
                    "${spec.tag} rendered too few distinct colors ($distinctColors)",
                )
            }

            val previewPath =
                System.getProperty("memorymatch.cardArtPreviewPath")
                    ?: System.getenv("MM_CARD_ART_PREVIEW_PATH")
            if (!previewPath.isNullOrBlank()) {
                val file = File(previewPath)
                file.parentFile?.mkdirs()
                ImageIO.write(onNodeWithTag("card_art_specimen").captureToImage().toAwtImage(), "png", file)
            }
        }

    @Test
    fun newIllustratedCardBacksRenderCrisply() =
        runComposeUiTest {
            val backs =
                listOf(
                    BackSpec("back_art_deco", CardBackTheme.ART_DECO, isHeatMode = false),
                    BackSpec("back_botanical", CardBackTheme.BOTANICAL, isHeatMode = false),
                    BackSpec("back_celestial", CardBackTheme.CELESTIAL, isHeatMode = false),
                    BackSpec("back_celestial_heat", CardBackTheme.CELESTIAL, isHeatMode = true),
                )

            setContent {
                AppTheme {
                    Box(
                        modifier =
                            Modifier
                                .testTag("card_backs_specimen")
                                .pokerBackground()
                                .padding(SHEET_PADDING_DP.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP_DP.dp)) {
                            backs.forEach { spec ->
                                val baseColor =
                                    if (spec.isHeatMode) CoalBack else spec.theme.getPreferredColor()
                                Box(
                                    modifier =
                                        Modifier
                                            .width(CARD_WIDTH_DP.dp)
                                            .aspectRatio(CARD_ASPECT_RATIO)
                                            .testTag(spec.tag),
                                ) {
                                    when (spec.theme) {
                                        CardBackTheme.ART_DECO -> ArtDecoCardBack(baseColor, spec.isHeatMode)
                                        CardBackTheme.BOTANICAL -> BotanicalCardBack(baseColor, spec.isHeatMode)
                                        CardBackTheme.CELESTIAL -> CelestialCardBack(baseColor, spec.isHeatMode)
                                        else -> error("Unexpected back theme: ${spec.theme}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            waitForIdle()
            backs.forEach { spec ->
                val pixels = onNodeWithTag(spec.tag).captureToImage().toPixelMap()
                val distinctColors =
                    (0 until pixels.width step SAMPLE_STRIDE)
                        .flatMap { x -> (0 until pixels.height step SAMPLE_STRIDE).map { y -> pixels[x, y] } }
                        .distinct()
                        .size
                assertTrue(
                    distinctColors > MIN_DISTINCT_COLORS,
                    "${spec.tag} rendered too few distinct colors ($distinctColors)",
                )
            }

            val previewPath = System.getenv("MM_CARD_BACKS_PREVIEW_PATH")
            if (!previewPath.isNullOrBlank()) {
                val file = File(previewPath)
                file.parentFile?.mkdirs()
                ImageIO.write(onNodeWithTag("card_backs_specimen").captureToImage().toAwtImage(), "png", file)
            }
        }

    private data class BackSpec(
        val tag: String,
        val theme: CardBackTheme,
        val isHeatMode: Boolean,
    )

    private data class CardSpec(
        val tag: String,
        val rank: Rank,
        val suit: Suit,
        val skin: CardSymbolTheme,
        val multiColor: Boolean,
    )

    private companion object {
        const val CARD_WIDTH_DP = 160
        const val CARD_GAP_DP = 16
        const val SHEET_PADDING_DP = 24
        const val SAMPLE_STRIDE = 4
        const val MIN_DISTINCT_COLORS = 12
    }
}
