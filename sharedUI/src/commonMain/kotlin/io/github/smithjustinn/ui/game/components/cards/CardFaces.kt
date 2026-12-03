package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme

// Corner rank of the classic face, relative to BASE_CARD_WIDTH
private const val CLASSIC_INDEX_FONT_SIZE = 18f

// Helper to adjust font size for wider ranks (like "10") to prevent overlap
private val Rank.fontScale: Float
    get() = if (this == Rank.Ten) 0.75f else 1f

object CardFaces {
    @Composable
    fun Classic(modifier: Modifier = Modifier) =
        PreviewContainer(modifier) {
            ClassicCardFace(
                rank = Rank.Ace,
                suit = Suit.Spades,
                suitColor = Color.Black,
                getFontSize = { getPreviewFontSize(it) },
            )
        }

    @Composable
    fun Minimal(modifier: Modifier = Modifier) =
        PreviewContainer(modifier) {
            MinimalCardFace(
                rank = Rank.Ace,
                suit = Suit.Spades,
                suitColor = Color.Black,
                getFontSize = { getPreviewFontSize(it) },
            )
        }

    @Composable
    fun Poker(modifier: Modifier = Modifier) =
        PreviewContainer(modifier) {
            PokerCardFace(
                rank = Rank.Ace,
                suit = Suit.Spades,
                suitColor = Color.Black,
                getFontSize = { getPreviewFontSize(it) },
            )
        }

    @Composable
    fun Elegant(modifier: Modifier = Modifier) =
        PreviewContainer(modifier) {
            ElegantCardFace(
                rank = Rank.Ace,
                suit = Suit.Spades,
                suitColor = Color.Black,
                getFontSize = { getPreviewFontSize(it) },
            )
        }

    @Composable
    fun Court(modifier: Modifier = Modifier) =
        PreviewContainer(modifier) {
            CourtCardFace(
                rank = Rank.King,
                suit = Suit.Spades,
                suitColor = Color.Black,
                getFontSize = { getPreviewFontSize(it) },
            )
        }

    @Composable
    fun Traditional(modifier: Modifier = Modifier) =
        PreviewContainer(modifier) {
            TraditionalCardFace(
                rank = Rank.King,
                suit = Suit.Hearts,
                suitColor = PokerTheme.colors.tacticalRed,
                getFontSize = { getPreviewFontSize(it) },
            )
        }

    @Composable
    fun Render(
        theme: CardTheme,
        rank: Rank,
        suit: Suit,
        suitColor: Color,
        modifier: Modifier = Modifier,
    ) {
        Box(modifier = modifier) {
            CardFace(
                rank = rank,
                suit = suit,
                suitColor = suitColor,
                theme = theme.skin,
            )
        }
    }

    @Composable
    private fun PreviewContainer(
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    ) {
        val cardPaperBrush = PokerTheme.textures.cardPaperBrush
        Card(
            modifier = modifier.fillMaxSize(),
            shape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = PokerTheme.colors.cardStock,
                ),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            if (cardPaperBrush != null) {
                                drawRect(brush = cardPaperBrush, alpha = CARD_PAPER_TEXTURE_ALPHA)
                            }
                        }.padding(PokerTheme.spacing.extraSmall),
            ) {
                content()
            }
        }
    }

    private fun getPreviewFontSize(baseSize: Float) = (baseSize * (80f / BASE_CARD_WIDTH)).sp
}

@Composable
internal fun CardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    theme: CardSymbolTheme,
    cardWidth: Dp = Dp.Unspecified,
) {
    val modifier = Modifier.fillMaxSize().padding(CARD_FACE_PADDING)
    if (cardWidth.isSpecified) {
        // The caller knows the width, so the face skips a subcomposition when it first appears mid-flip.
        Box(modifier = modifier) {
            CardFaceSymbols(rank, suit, suitColor, theme, baseSize = cardWidth - CARD_FACE_PADDING * 2)
        }
    } else {
        BoxWithConstraints(modifier = modifier) {
            CardFaceSymbols(rank, suit, suitColor, theme, baseSize = maxWidth)
        }
    }
}

private val CARD_FACE_PADDING = 6.dp

@Composable
private fun CardFaceSymbols(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    theme: CardSymbolTheme,
    baseSize: Dp,
) {
    val fontScale = LocalDensity.current.fontScale

    // Helper to get size that ignores system font scaling
    fun getFontSize(size: Float) = (size * (baseSize.value / BASE_CARD_WIDTH) / fontScale).sp

    when (theme) {
        CardSymbolTheme.CLASSIC -> ClassicCardFace(rank, suit, suitColor, ::getFontSize)
        CardSymbolTheme.MINIMAL -> MinimalCardFace(rank, suit, suitColor, ::getFontSize)
        CardSymbolTheme.POKER -> PokerCardFace(rank, suit, suitColor, ::getFontSize)
        CardSymbolTheme.ELEGANT -> ElegantCardFace(rank, suit, suitColor, ::getFontSize)
        CardSymbolTheme.COURT -> CourtCardFace(rank, suit, suitColor, ::getFontSize)
        CardSymbolTheme.TRADITIONAL -> TraditionalCardFace(rank, suit, suitColor, ::getFontSize)
    }
}

@Composable
internal fun ElegantCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    val elegantStyle =
        MaterialTheme.typography.bodyMedium.copy(
            fontFamily = PokerTheme.fonts.display,
            fontStyle = FontStyle.Italic,
        )

    // Decorative border
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 2.dp.toPx()
        drawRect(
            color = suitColor.copy(alpha = 0.3f),
            topLeft = Offset(strokeWidth * 3, strokeWidth * 3),
            size =
                size.copy(
                    width = size.width - strokeWidth * 6,
                    height = size.height - strokeWidth * 6,
                ),
            style = Stroke(width = strokeWidth),
        )
    }

    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // Centered Rank only, very stylish
        Text(
            text = rank.symbol,
            color = suitColor,
            style = elegantStyle.copy(fontSize = getFontSize(FONT_SIZE_HERO * rank.fontScale)),
            modifier = Modifier.align(Alignment.Center),
        )

        // Suit at top center and bottom center
        SuitPip(
            suit = suit,
            color = suitColor,
            style = elegantStyle.copy(fontSize = getFontSize(FONT_SIZE_LARGE)),
            modifier = Modifier.align(Alignment.TopCenter),
        )
        SuitPip(
            suit = suit,
            color = suitColor,
            style = elegantStyle.copy(fontSize = getFontSize(FONT_SIZE_LARGE)),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
internal fun ClassicCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        ClassicCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.TopStart),
        )

        val court = classicCourtArt(rank)
        if (court == null) {
            ClassicPipField(rank, suit, suitColor, Modifier.fillMaxSize())
        } else {
            ClassicCourtField(court, suit, suitColor, Modifier.fillMaxSize())
        }

        ClassicCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
internal fun ClassicCornerIndex(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    val rankSize = getFontSize(CLASSIC_INDEX_FONT_SIZE * rank.fontScale)
    val suitSize = getFontSize(FONT_SIZE_SMALL)

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = rank.symbol,
            color = suitColor,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PokerTheme.fonts.display,
                    fontWeight = FontWeight.Bold,
                    fontSize = rankSize,
                    lineHeight = rankSize,
                    letterSpacing = 0.sp,
                ),
        )
        SuitPip(
            suit = suit,
            color = suitColor,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = suitSize, lineHeight = suitSize),
        )
    }
}

@Composable
internal fun MinimalCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Large Rank in Center
        Text(
            text = rank.symbol,
            color = suitColor,
            style =
                MaterialTheme.typography.displayLarge.copy(
                    fontFamily = PokerTheme.fonts.display,
                    fontWeight = FontWeight.Bold,
                    fontSize = getFontSize(FONT_SIZE_DISPLAY * rank.fontScale),
                ),
            modifier = Modifier.align(Alignment.Center),
        )

        // Small Suit in Corners
        SuitPip(
            suit = suit,
            color = suitColor.copy(alpha = MODERATE_ALPHA),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = getFontSize(FONT_SIZE_LARGE)),
            modifier = Modifier.align(Alignment.TopStart).padding(PokerTheme.spacing.extraSmall),
        )

        SuitPip(
            suit = suit,
            color = suitColor.copy(alpha = MODERATE_ALPHA),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = getFontSize(FONT_SIZE_LARGE)),
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(PokerTheme.spacing.extraSmall)
                    .graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
internal fun PokerCardFace(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    getFontSize: (Float) -> TextUnit,
) {
    PokerCardBorder()

    // Serif Typography for Premium Look
    val serifTypography =
        MaterialTheme.typography.displaySmall.copy(
            fontFamily = PokerTheme.fonts.display,
            fontWeight = FontWeight.Bold,
        )

    val labelTypography =
        MaterialTheme.typography.labelMedium.copy(
            fontFamily = PokerTheme.fonts.display,
            fontWeight = FontWeight.SemiBold,
        )

    Box(modifier = Modifier.fillMaxSize().padding(PokerTheme.spacing.small)) {
        // Top Left Jumbo Index
        PokerCardCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            serifStyle = serifTypography,
            labelStyle = labelTypography,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.TopStart),
        )

        // Center Elegant Element
        PokerCardCenterContent(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            serifStyle = serifTypography,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.Center),
        )

        // Bottom Right Jumbo Index (Inverted)
        PokerCardCornerIndex(
            rank = rank,
            suit = suit,
            suitColor = suitColor,
            serifStyle = serifTypography,
            labelStyle = labelTypography,
            getFontSize = getFontSize,
            modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { rotationZ = FULL_ROTATION },
        )
    }
}

@Composable
private fun PokerCardBorder() {
    val density = LocalDensity.current
    val strokeWidth = with(density) { 2.dp.toPx() }
    val borderColor = PokerTheme.colors.goldenYellow

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            color = borderColor,
            style = Stroke(width = strokeWidth),
        )
        // Inner thin border
        drawRect(
            color = borderColor.copy(alpha = 0.5f),
            topLeft = Offset(strokeWidth * 2, strokeWidth * 2),
            size = size.copy(width = size.width - strokeWidth * 4, height = size.height - strokeWidth * 4),
            style = Stroke(width = strokeWidth / 2),
        )
    }
}

@Composable
private fun PokerCardCornerIndex(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    serifStyle: TextStyle,
    labelStyle: TextStyle,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = rank.symbol,
            color = suitColor,
            style = serifStyle.copy(fontSize = getFontSize(FONT_SIZE_TITLE * rank.fontScale)),
            lineHeight = getFontSize(FONT_SIZE_TITLE * rank.fontScale),
        )
        SuitPip(
            suit = suit,
            color = suitColor,
            style = labelStyle.copy(fontSize = getFontSize(FONT_SIZE_MEDIUM)),
            modifier = Modifier.align(Alignment.CenterHorizontally).offset(y = (-4).dp),
        )
    }
}

@Composable
private fun PokerCardCenterContent(
    rank: Rank,
    suit: Suit,
    suitColor: Color,
    serifStyle: TextStyle,
    getFontSize: (Float) -> TextUnit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        SuitPip(
            suit = suit,
            color = suitColor.copy(alpha = 0.15f),
            style = serifStyle.copy(fontSize = getFontSize(FONT_SIZE_HUGE)),
        )
        Text(
            text = rank.symbol,
            color = suitColor.copy(alpha = 0.8f),
            style =
                serifStyle.copy(
                    fontSize = getFontSize(FONT_SIZE_DISPLAY * rank.fontScale),
                    shadow =
                        Shadow(
                            color =
                                PokerTheme.colors.goldenYellow
                                    .copy(alpha = 0.5f),
                            blurRadius = 4f,
                        ),
                ),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
