package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.card_face_down
import io.github.smithjustinn.resources.card_matched_format
import io.github.smithjustinn.resources.card_name_format
import io.github.smithjustinn.resources.rank_ace
import io.github.smithjustinn.resources.rank_eight
import io.github.smithjustinn.resources.rank_five
import io.github.smithjustinn.resources.rank_four
import io.github.smithjustinn.resources.rank_jack
import io.github.smithjustinn.resources.rank_king
import io.github.smithjustinn.resources.rank_nine
import io.github.smithjustinn.resources.rank_queen
import io.github.smithjustinn.resources.rank_seven
import io.github.smithjustinn.resources.rank_six
import io.github.smithjustinn.resources.rank_ten
import io.github.smithjustinn.resources.rank_three
import io.github.smithjustinn.resources.rank_two
import io.github.smithjustinn.resources.settings_enable_third_eye
import io.github.smithjustinn.resources.suit_clubs
import io.github.smithjustinn.resources.suit_diamonds
import io.github.smithjustinn.resources.suit_hearts
import io.github.smithjustinn.resources.suit_spades
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.CoalBack
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.extensions.pokerClickable
import io.github.smithjustinn.ui.game.components.grid.CARD_ASPECT_RATIO
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.sin

// Animation durations (milliseconds)
private const val SHAKE_ANIMATION_DURATION_MS = 50
private const val MATCH_PEAK_MS = 180
private const val MATCH_SETTLE_MS = 520
private const val MATCH_REST_ALPHA = 0.22f

// Animation values
private const val SHAKE_OFFSET_PX = 10f
private const val CAMERA_DISTANCE_MULTIPLIER = 12f

// Rotation angles (degrees)
internal const val HALF_ROTATION = 90f
internal const val FULL_ROTATION = 180f

// Alpha values for transparency
internal const val MEDIUM_ALPHA = 0.4f
internal const val MODERATE_ALPHA = 0.6f
internal const val HIGH_ALPHA = 0.8f

// Font size scaling factors
internal const val FONT_SIZE_SMALL = 10f
internal const val FONT_SIZE_LARGE = 16f
internal const val FONT_SIZE_DISPLAY = 48f
internal const val BASE_CARD_WIDTH = 80f

// Size ratios and scaling
private const val GLOW_SIZE_MULTIPLIER = 0.75f
private const val GLOW_SOLID_STOP = 0.5f
private const val SHAKE_REPEAT_COUNT = 3

data class CardVisualState(
    val isFaceUp: Boolean,
    val isMatched: Boolean = false,
    val isRecentlyMatched: Boolean = false,
    val isError: Boolean = false,
)

data class CardContent(
    val suit: Suit,
    val rank: Rank,
    val visualState: CardVisualState,
)

data class CardContainerVisuals(
    val visualState: CardVisualState,
    val rotation: State<Float>,
    val scale: State<Float>,
    val vanish: State<Float>,
    val matchedGlowAlpha: State<Float>,
    val shadowElevation: State<Dp>,
    val shadowYOffset: State<Dp>,
)

data class CardInteractions(
    val interactionSource: MutableInteractionSource,
    val onClick: () -> Unit,
)

data class CardAnimations(
    val rotation: State<Float>,
    val scale: State<Float>,
    val shakeOffset: State<Float>,
    val matchedGlowAlpha: State<Float>,
    val shadowElevation: State<Dp>,
    val shadowYOffset: State<Dp>,
)

@Composable
fun PlayingCard(
    content: CardContent,
    modifier: Modifier = Modifier,
    backColor: Color = PokerTheme.colors.feltGreen,
    theme: CardTheme = CardTheme(),
    areSuitsMultiColored: Boolean = false,
    wasSeen: Boolean = false,
    isThirdEyeEnabled: Boolean = false,
    // Off for a matched card that is still to be seen, such as the celebration's.
    vanishesWhenMatched: Boolean = true,
    isHeatMode: Boolean = false,
    cardWidth: Dp = Dp.Unspecified,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isVanishing = vanishesWhenMatched && content.visualState.isMatched
    val vanish = rememberVanish(isVanishing)
    val isGone by remember(vanish) { derivedStateOf { vanish.value >= 1f } }
    // The next flip ends the match for the game, but the card keeps its gold until it has gone.
    val visualState =
        content.visualState.copy(
            isRecentlyMatched = content.visualState.isRecentlyMatched || (isVanishing && !isGone),
        )
    val animations =
        rememberCardAnimations(
            visualState = visualState,
            isHovered = isHovered,
            isPressed = isPressed,
            vanishesWhenMatched = vanishesWhenMatched,
        )
    val suitColor = calculateSuitColor(content.suit, areSuitsMultiColored, theme.skin)
    // Heat mode deals from a coal deck with ember accents, whichever back colour is equipped.
    val effectiveBackColor = if (isHeatMode) CoalBack else backColor

    val contentDescription =
        if (content.visualState.isFaceUp || content.visualState.isMatched) {
            val rankName = stringResource(getRankResource(content.rank))
            val suitName = stringResource(getSuitResource(content.suit))
            val cardName = stringResource(Res.string.card_name_format, rankName, suitName)
            if (content.visualState.isMatched) {
                stringResource(Res.string.card_matched_format, cardName)
            } else {
                cardName
            }
        } else {
            stringResource(Res.string.card_face_down)
        }

    // Bolt: Memoize visuals to prevent unnecessary CardContainer recompositions on parent layout changes
    val visuals =
        remember(visualState, animations, vanish) {
            CardContainerVisuals(
                visualState = visualState,
                rotation = animations.rotation,
                scale = animations.scale,
                vanish = vanish,
                matchedGlowAlpha = animations.matchedGlowAlpha,
                shadowElevation = animations.shadowElevation,
                shadowYOffset = animations.shadowYOffset,
            )
        }

    CardContainer(
        modifier = modifier,
        visuals = visuals,
        shakeOffset = animations.shakeOffset,
        backColor = effectiveBackColor,
        contentDescription = contentDescription,
        interactions = CardInteractions(interactionSource = interactionSource, onClick = onClick),
        showEmptySlot = isVanishing,
        isGone = isGone,
    ) {
        CardContentSelectors(
            content = content.copy(visualState = visualState),
            rotation = animations.rotation,
            suitColor = suitColor,
            theme = theme,
            backColor = effectiveBackColor,
            wasSeen = wasSeen,
            isThirdEyeEnabled = isThirdEyeEnabled,
            isHeatMode = isHeatMode,
            cardWidth = cardWidth,
        )
    }
}

@Composable
@Suppress("ktlint:compose:state-param-check")
private fun CardContentSelectors(
    content: CardContent,
    rotation: State<Float>,
    suitColor: Color,
    theme: CardTheme,
    backColor: Color,
    wasSeen: Boolean,
    isThirdEyeEnabled: Boolean,
    isHeatMode: Boolean,
    cardWidth: Dp,
) {
    val showFace by remember { derivedStateOf { rotation.value <= HALF_ROTATION } }
    val colors = PokerTheme.colors
    val cardPaperBrush = PokerTheme.textures.cardPaperBrush

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val linenBrush = Brush.verticalGradient(colors = listOf(colors.cardStock, colors.ivory))
                    onDrawBehind {
                        if (showFace) {
                            drawRect(brush = linenBrush)
                            if (cardPaperBrush != null) {
                                drawRect(brush = cardPaperBrush, alpha = CARD_PAPER_TEXTURE_ALPHA)
                            }
                        }
                    }
                },
    ) {
        if (showFace) {
            CardFace(
                rank = content.rank,
                suit = content.suit,
                suitColor = suitColor,
                theme = theme.skin,
                cardWidth = cardWidth,
            )
            if (content.visualState.isRecentlyMatched) MatchFoil()
        } else {
            CardBack(
                theme = theme.back,
                backColor = backColor,
                rotation = rotation,
                isHeatMode = isHeatMode,
            )
            // Show "Third Eye" indicator if card was seen and feature is enabled
            if (wasSeen && isThirdEyeEnabled && !content.visualState.isMatched) {
                Icon(
                    imageVector = AppIcons.Visibility,
                    contentDescription = stringResource(Res.string.settings_enable_third_eye),
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(PokerTheme.spacing.extraSmall)
                            .size(PokerTheme.spacing.medium),
                    tint = PokerTheme.colors.goldenYellow.copy(alpha = MODERATE_ALPHA),
                )
            }
        }
    }
}

private const val MATCHED_SCALE = 0.4f
private const val PULSE_SCALE = 1.15f
private const val PRESSED_SCALE = 0.95f
private const val DEFAULT_SCALE = 1f
private const val MATCH_HOLD_MS = 900
private const val VANISH_DURATION_MS = 300
private const val VANISH_SHRINK = 0.2f
private const val ELEVATION_RECENTLY_MATCHED = 12
private const val ELEVATION_MATCHED = 0
private const val ELEVATION_HOVERED = 16
private const val ELEVATION_DEFAULT = 2
private const val SHADOW_OFFSET_DIVISOR = 3

// Helper class to encapsulate all states that drive animations
private data class AnimationTargetState(
    val isFaceUp: Boolean,
    val isShrunk: Boolean,
    val isRecentlyMatched: Boolean,
    val isPressed: Boolean,
    val isHovered: Boolean,
)

@Composable
private fun rememberCardTransform(targetState: AnimationTargetState): Pair<State<Float>, State<Float>> {
    val transition = updateTransition(targetState, label = "cardTransition")

    val rotation =
        transition.animateFloat(
            transitionSpec = {
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                )
            },
            label = "rotation",
        ) { state ->
            if (state.isFaceUp) 0f else FULL_ROTATION
        }

    val scale =
        animateFloatAsState(
            targetValue =
                when {
                    targetState.isShrunk -> MATCHED_SCALE
                    targetState.isPressed && !targetState.isFaceUp -> PRESSED_SCALE
                    targetState.isRecentlyMatched || (targetState.isHovered && !targetState.isFaceUp) -> PULSE_SCALE
                    else -> DEFAULT_SCALE
                },
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            label = "cardScale",
        )

    return rotation to scale
}

@Composable
private fun rememberCardEffects(visualState: CardVisualState): Pair<State<Float>, State<Float>> {
    val shakeOffset = rememberShakeAnimation(visualState.isError)
    val matchedGlowAlpha = rememberMatchedGlowAnimation(visualState.isRecentlyMatched)
    return shakeOffset to matchedGlowAlpha
}

/**
 * 0 while the card is on the table, 1 once it has gone. A match leaves the card up long enough to be
 * seen, then fades it out. A card already matched when it first appears (a resumed game) starts gone.
 */
@Composable
private fun rememberVanish(isVanishing: Boolean): State<Float> {
    val vanish = remember { Animatable(if (isVanishing) 1f else 0f) }
    LaunchedEffect(isVanishing) {
        if (isVanishing) {
            vanish.animateTo(1f, tween(VANISH_DURATION_MS, delayMillis = MATCH_HOLD_MS))
        } else {
            vanish.snapTo(0f)
        }
    }
    return remember(vanish) { vanish.asState() }
}

@Composable
private fun rememberCardAnimations(
    visualState: CardVisualState,
    isHovered: Boolean,
    isPressed: Boolean,
    vanishesWhenMatched: Boolean,
): CardAnimations {
    val targetState =
        remember(visualState, isHovered, isPressed, vanishesWhenMatched) {
            AnimationTargetState(
                isFaceUp = visualState.isFaceUp,
                isShrunk = visualState.isMatched && !vanishesWhenMatched,
                isRecentlyMatched = visualState.isRecentlyMatched,
                isPressed = isPressed,
                isHovered = isHovered,
            )
        }

    val (rotation, scale) = rememberCardTransform(targetState)
    val (shakeOffset, matchedGlowAlpha) = rememberCardEffects(visualState)
    val (shadowElevation, shadowYOffset) = rememberShadowAnimation(visualState, isHovered, isPressed)

    // Bolt: Return stable object to prevent downstream recompositions
    return remember(
        rotation,
        scale,
        shakeOffset,
        matchedGlowAlpha,
        shadowElevation,
        shadowYOffset,
    ) {
        CardAnimations(
            rotation = rotation,
            scale = scale,
            shakeOffset = shakeOffset,
            matchedGlowAlpha = matchedGlowAlpha,
            shadowElevation = shadowElevation,
            shadowYOffset = shadowYOffset,
        )
    }
}

@Composable
private fun rememberShakeAnimation(isError: Boolean): State<Float> {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError) {
            repeat(SHAKE_REPEAT_COUNT) {
                shakeOffset.animateTo(SHAKE_OFFSET_PX, tween(SHAKE_ANIMATION_DURATION_MS))
                shakeOffset.animateTo(-SHAKE_OFFSET_PX, tween(SHAKE_ANIMATION_DURATION_MS))
            }
            shakeOffset.animateTo(0f, tween(SHAKE_ANIMATION_DURATION_MS))
        }
    }
    // Bolt: Wrap in remember to ensure State instance stability
    return remember(shakeOffset) { shakeOffset.asState() }
}

/** Both cards start together, even while the second is still turning. Hold a quiet halo until exit. */
@Composable
private fun rememberMatchedGlowAnimation(isRecentlyMatched: Boolean): State<Float> {
    val glow = remember { Animatable(0f) }
    LaunchedEffect(isRecentlyMatched) {
        glow.snapTo(0f)
        if (isRecentlyMatched) {
            glow.animateTo(
                targetValue = MATCH_REST_ALPHA,
                animationSpec =
                    keyframes {
                        durationMillis = MATCH_SETTLE_MS
                        0f at 0 using FastOutSlowInEasing
                        MODERATE_ALPHA at MATCH_PEAK_MS using FastOutSlowInEasing
                    },
            )
        }
    }
    return remember(glow) { glow.asState() }
}

@Composable
private fun rememberShadowAnimation(
    visualState: CardVisualState,
    isHovered: Boolean,
    isPressed: Boolean,
): Pair<State<Dp>, State<Dp>> {
    val targetElevation =
        when {
            visualState.isRecentlyMatched -> ELEVATION_RECENTLY_MATCHED.dp
            visualState.isMatched -> ELEVATION_MATCHED.dp
            isPressed && !visualState.isFaceUp -> ELEVATION_DEFAULT.dp
            visualState.isFaceUp || isHovered -> ELEVATION_HOVERED.dp
            else -> ELEVATION_DEFAULT.dp
        }

    val shadowElevation =
        animateDpAsState(
            targetValue = targetElevation,
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "shadowElevation",
        )

    val shadowYOffset =
        animateDpAsState(
            targetValue = (targetElevation.value / SHADOW_OFFSET_DIVISOR).dp,
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "shadowYOffset",
        )

    return shadowElevation to shadowYOffset
}

@Composable
@Suppress("ktlint:compose:state-param-check")
private fun CardContainer(
    modifier: Modifier = Modifier,
    visuals: CardContainerVisuals,
    shakeOffset: State<Float>,
    backColor: Color,
    contentDescription: String,
    interactions: CardInteractions,
    showEmptySlot: Boolean,
    isGone: Boolean,
    content: @Composable () -> Unit,
) {
    // The slot stays put on the felt while the card itself is transformed (flip, shake, vanish).
    Box(
        modifier =
            modifier
                .widthIn(min = 60.dp)
                .aspectRatio(CARD_ASPECT_RATIO),
    ) {
        if (showEmptySlot) {
            // Once the card has gone the slot speaks for it.
            val description =
                if (isGone) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
            EmptyCardSlot(description)
        }
        if (isGone) return@Box

        CardBody(
            visuals = visuals,
            shakeOffset = shakeOffset,
            backColor = backColor,
            contentDescription = contentDescription,
            interactions = interactions,
            content = content,
        )
    }
}

// Each printed surface is half the thickness away from the pivot. Their order swaps edge-on.
private fun Density.surfaceOffset(angle: Float): Float {
    if (angle !in 1f..179f) return 0f
    val halfDepth = 1.dp.toPx() * sin(angle * PI / FULL_ROTATION).toFloat()
    return if (angle <= HALF_ROTATION) halfDepth else -halfDepth
}

/** The stock behind the printed surface shares its pivot and perspective. */
@Composable
@Suppress("ktlint:compose:state-param-check")
private fun CardStockEdge(
    visuals: CardContainerVisuals,
    shakeOffset: State<Float>,
) {
    val colors = PokerTheme.colors
    val stock =
        remember(colors) {
            Brush.verticalGradient(listOf(colors.bronzeShadow, colors.champagneGold, colors.cardStock, colors.goldDeep))
        }
    Spacer(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val angle = visuals.rotation.value
                val scale = visuals.scale.value * (1f - VANISH_SHRINK * visuals.vanish.value)
                translationX = shakeOffset.value - surfaceOffset(angle) * scale
                scaleX = scale
                scaleY = scale
                alpha = 1f - visuals.vanish.value
            }.drawWithCache {
                val radius = CARD_CORNER_RADIUS_DP.dp.toPx()
                onDrawBehind {
                    // At 90 degrees both printed surfaces collapse to a line. Bridge the gap in screen space.
                    if (visuals.rotation.value in 85f..95f) {
                        drawRoundRect(
                            stock,
                            topLeft = Offset(center.x + surfaceOffset(visuals.rotation.value) - 1.dp.toPx(), radius),
                            size = Size(2.dp.toPx(), (size.height - 2 * radius).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius(1.dp.toPx()),
                        )
                    }
                }
            }.graphicsLayer {
                rotationY = visuals.rotation.value
                cameraDistance = CAMERA_DISTANCE_MULTIPLIER * density
            }.drawWithCache {
                val radius = CornerRadius(CARD_CORNER_RADIUS_DP.dp.toPx())
                onDrawBehind { drawRoundRect(stock, cornerRadius = radius) }
            },
    )
}

@Composable
@Suppress("ktlint:compose:state-param-check")
private fun CardBody(
    visuals: CardContainerVisuals,
    shakeOffset: State<Float>,
    backColor: Color,
    contentDescription: String,
    interactions: CardInteractions,
    content: @Composable () -> Unit,
) {
    val glowColor = PokerTheme.colors.goldenYellow
    val isFaceUpVisual by remember { derivedStateOf { visuals.rotation.value <= HALF_ROTATION } }

    val showingEdge by remember(visuals.rotation) {
        derivedStateOf { visuals.rotation.value in 1f..179f }
    }
    if (showingEdge) CardStockEdge(visuals, shakeOffset)

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rotation = visuals.rotation.value
                    // A card resting face down is turned exactly 180 degrees, which looks the same as
                    // a mirror. Mirror it instead: rotationY makes a perspective transform, and under
                    // one Skia rasterises every path on the back on the CPU, every frame, per card.
                    val restingFaceDown = rotation == FULL_ROTATION
                    rotationY = if (restingFaceDown) 0f else rotation
                    val scale = visuals.scale.value * (1f - VANISH_SHRINK * visuals.vanish.value)
                    translationX = shakeOffset.value + surfaceOffset(rotation) * scale
                    scaleX = if (restingFaceDown) -scale else scale
                    scaleY = scale
                    cameraDistance = CAMERA_DISTANCE_MULTIPLIER * density
                    alpha = 1f - visuals.vanish.value
                }.drawWithCache {
                    // Solid behind the card, fading to nothing around it.
                    val radius = size.maxDimension * GLOW_SIZE_MULTIPLIER
                    val glow =
                        Brush.radialGradient(
                            GLOW_SOLID_STOP to glowColor,
                            1f to glowColor.copy(alpha = 0f),
                            radius = radius,
                        )
                    onDrawBehind {
                        if (visuals.visualState.isRecentlyMatched) {
                            drawCircle(brush = glow, radius = radius, alpha = visuals.matchedGlowAlpha.value)
                        }
                    }
                },
    ) {
        CardShadowLayer(
            elevation = visuals.shadowElevation,
            yOffset = visuals.shadowYOffset,
            isRecentlyMatched = visuals.visualState.isRecentlyMatched,
        )

        Card(
            modifier =
                Modifier
                    .pokerClickable(
                        onClick = interactions.onClick,
                        interactionSource = interactions.interactionSource,
                        role = Role.Button,
                    ).fillMaxSize()
                    .cardBorder(visuals.rotation, visuals.visualState)
                    .semantics {
                        this.contentDescription = contentDescription
                    },
            shape = RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = if (isFaceUpVisual) PokerTheme.colors.cardStock else backColor,
                ),
            border = null,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }

        if (visuals.visualState.isRecentlyMatched && isFaceUpVisual) {
            MatchedBadge(
                modifier =
                    Modifier.align(Alignment.TopEnd).graphicsLayer {
                        val lift = visuals.matchedGlowAlpha.value - MATCH_REST_ALPHA
                        scaleX = 1f + lift * 0.4f
                        scaleY = scaleX
                    },
            )
        }
    }
}

private fun getRankResource(rank: Rank): StringResource =
    when (rank) {
        Rank.Ace -> Res.string.rank_ace
        Rank.Two -> Res.string.rank_two
        Rank.Three -> Res.string.rank_three
        Rank.Four -> Res.string.rank_four
        Rank.Five -> Res.string.rank_five
        Rank.Six -> Res.string.rank_six
        Rank.Seven -> Res.string.rank_seven
        Rank.Eight -> Res.string.rank_eight
        Rank.Nine -> Res.string.rank_nine
        Rank.Ten -> Res.string.rank_ten
        Rank.Jack -> Res.string.rank_jack
        Rank.Queen -> Res.string.rank_queen
        Rank.King -> Res.string.rank_king
    }

private fun getSuitResource(suit: Suit): StringResource =
    when (suit) {
        Suit.Hearts -> Res.string.suit_hearts
        Suit.Diamonds -> Res.string.suit_diamonds
        Suit.Clubs -> Res.string.suit_clubs
        Suit.Spades -> Res.string.suit_spades
    }
