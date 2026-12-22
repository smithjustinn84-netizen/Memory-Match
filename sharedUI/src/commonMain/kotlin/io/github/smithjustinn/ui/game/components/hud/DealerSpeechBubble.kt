package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.MatchComment
import io.github.smithjustinn.resources.comment_poker_face
import io.github.smithjustinn.resources.comment_smooth_call
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import io.github.smithjustinn.resources.Res as GameRes

private const val ENTER_INITIAL_SCALE = 0.8f
private const val PLACARD_CORNER_RADIUS_DP = 14
private const val PLACARD_ELEVATION_DP = 8
private const val PLACARD_BORDER_WIDTH_DP = 1.5f
private const val PLACARD_INNER_INSET_DP = 3f
private const val PLACARD_INNER_STROKE_DP = 0.75f
private const val PLACARD_INNER_ALPHA = 0.25f
private const val PLACARD_TOP_BORDER_ALPHA = 0.80f
private const val PLACARD_MID_BORDER_ALPHA = 0.55f
private const val PLACARD_BOTTOM_BORDER_ALPHA = 0.45f
private const val PLACARD_MAX_WIDTH_DP = 308
private const val TYPEWRITER_DELAY_MS = 30L

@Composable
fun DealerSpeechBubble(
    matchComment: MatchComment?,
    modifier: Modifier = Modifier,
    combo: Int = 1,
    isHeatMode: Boolean = false,
    isMismatch: Boolean = false,
) {
    val portrait =
        when {
            isMismatch -> DealerReaction.WORRIED
            isHeatMode -> DealerReaction.HEAT
            combo >= 3 -> DealerReaction.LAUGH
            combo == 2 -> DealerReaction.AMAZED
            matchComment?.res == GameRes.string.comment_poker_face ||
                matchComment?.res == GameRes.string.comment_smooth_call -> DealerReaction.WINK
            else -> DealerReaction.SMILE
        }
    AnimatedVisibility(
        visible = matchComment != null || isMismatch,
        enter = fadeIn(animationSpec = spring()) + scaleIn(initialScale = ENTER_INITIAL_SCALE),
        exit = fadeOut(animationSpec = spring()) + scaleOut(targetScale = ENTER_INITIAL_SCALE),
        modifier = modifier,
    ) {
        if (isMismatch) {
            DealerPortrait(portrait)
        } else if (matchComment != null) {
            SpeechBubbleContent(matchComment, portrait, combo)
        }
    }
}

@Composable
private fun SpeechBubbleContent(
    matchComment: MatchComment,
    portrait: DealerReaction,
    combo: Int,
) {
    val commentText = stringResource(matchComment.res)
    val colors = PokerTheme.colors
    val cardPaperBrush = PokerTheme.textures.cardPaperBrush
    val linenBrush =
        Brush.verticalGradient(
            colors = listOf(colors.cardStock, colors.ivory),
        )
    val borderBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.champagneGold.copy(alpha = PLACARD_TOP_BORDER_ALPHA),
                    colors.goldenYellow.copy(alpha = PLACARD_MID_BORDER_ALPHA),
                    colors.goldDeep.copy(alpha = PLACARD_BOTTOM_BORDER_ALPHA),
                ),
        )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .clearAndSetSemantics { contentDescription = commentText }
                .widthIn(max = PLACARD_MAX_WIDTH_DP.dp)
                .shadow(
                    elevation = PLACARD_ELEVATION_DP.dp,
                    shape = PlacardShape,
                    ambientColor = colors.tableShadow,
                    spotColor = colors.tableShadow,
                ).clip(PlacardShape)
                .background(linenBrush)
                .drawBehind {
                    if (cardPaperBrush != null) {
                        drawRect(brush = cardPaperBrush, alpha = CARD_PAPER_TEXTURE_ALPHA)
                    }
                    val insetPx = PLACARD_INNER_INSET_DP.dp.toPx()
                    val innerWidth = (size.width - insetPx * 2f).coerceAtLeast(0f)
                    val innerHeight = (size.height - insetPx * 2f).coerceAtLeast(0f)
                    if (innerWidth > 0f && innerHeight > 0f) {
                        val innerRadius = (PLACARD_CORNER_RADIUS_DP.dp.toPx() - insetPx).coerceAtLeast(0f)
                        drawRoundRect(
                            color = colors.goldenYellow.copy(alpha = PLACARD_INNER_ALPHA),
                            topLeft = Offset(insetPx, insetPx),
                            size = Size(innerWidth, innerHeight),
                            cornerRadius = CornerRadius(innerRadius, innerRadius),
                            style = Stroke(width = PLACARD_INNER_STROKE_DP.dp.toPx()),
                        )
                    }
                }.border(width = PLACARD_BORDER_WIDTH_DP.dp, brush = borderBrush, shape = PlacardShape)
                .padding(start = 5.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
    ) {
        DealerPortrait(portrait, combo)
        TypewriterText(
            text = commentText,
            style =
                PokerTheme.typography.bodyMedium.copy(
                    fontFamily = PokerTheme.fonts.display,
                    color = colors.ink,
                ),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PokerTheme.typography.bodyMedium,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
) {
    val isMotionReduced = PokerTheme.isMotionReduced
    var visibleLength by remember(text) { mutableStateOf(if (isMotionReduced) text.length else 0) }

    LaunchedEffect(text) {
        var currentIndex = visibleLength
        while (currentIndex < text.length) {
            delay(TYPEWRITER_DELAY_MS)

            // Advance by length to avoid splitting surrogate pairs
            val charLength =
                if (text[currentIndex].isHighSurrogate() && currentIndex + 1 < text.length) {
                    2
                } else {
                    1
                }
            currentIndex += charLength

            visibleLength = currentIndex
        }
    }

    Text(
        text =
            buildAnnotatedString {
                // Reserve the complete line so the portrait stays put as each character appears.
                append(text)
                if (visibleLength < text.length) {
                    addStyle(SpanStyle(color = Color.Transparent), visibleLength, text.length)
                }
            },
        modifier = modifier,
        style = style,
        fontWeight = fontWeight,
        textAlign = textAlign,
    )
}

private val PlacardShape = RoundedCornerShape(PLACARD_CORNER_RADIUS_DP.dp)
