package io.github.smithjustinn.ui.game.components.effects

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.ui.game.components.cards.CardContent
import io.github.smithjustinn.ui.game.components.cards.CardVisualState
import io.github.smithjustinn.ui.game.components.cards.PlayingCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private val BOUNCING_CARD_WIDTH = 64.dp
private val BASE_CARD_HEIGHT = 88.dp

private const val POP_IN_DURATION = 0.4f
private const val MAX_CELEBRATION_DURATION = 5.0f
private const val OFF_SCREEN_THRESHOLD = 200f
private const val FADE_OUT_STEP = 0.02f
private const val MAX_CELEBRATION_CARDS = 24
private const val ANGLE_SPREAD = 80f
private const val ANGLE_OFFSET = 130f
private const val MIN_SPEED = 20f
private const val SPEED_VARIATION = 20f
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val GRAVITY = 0.7f
private const val FRICTION = 0.992f
private const val DEGREES_TO_RADIANS = PI.toFloat() / 180f

/**
 * Internal state for a celebration card animation.
 * Features physics-based movement with gravity and rotation.
 *
 * Marked as @Stable because:
 * 1. All its mutable properties ([x], [y], [rotation], [scale], [alpha]) are backed
 *    by Compose [MutableState] objects.
 * 2. When these properties change, Compose is notified via the Snapshot system.
 * 3. The class instance itself remains stable while its internal state evolves.
 */
@Stable
private data class CelebrationPhysics(
    val initialX: Float,
    val initialY: Float,
    val vx0: Float,
    val vy0: Float,
    val vRot: Float,
    val targetScale: Float,
    val delaySeconds: Float,
)

@Stable
private class CelebrationCard(
    val card: CardState,
    val physics: CelebrationPhysics,
) {
    var x by mutableStateOf(physics.initialX)
    var y by mutableStateOf(physics.initialY)
    var vx = physics.vx0
    var vy = physics.vy0
    var rotation by mutableStateOf(0f)
    var scale by mutableStateOf(0f)
    var alpha by mutableStateOf(1f)

    fun update(
        step: Float,
        elapsedSeconds: Float,
        screenHeight: Float,
    ) {
        val activeTime = elapsedSeconds - physics.delaySeconds
        if (activeTime < 0) return

        // Update physics
        x += vx * step
        y += vy * step
        val friction = FRICTION.pow(step)
        vy = (vy + GRAVITY * step) * friction
        vx *= friction
        rotation += physics.vRot * step

        // Appearance animation (Pop in)
        scale =
            if (activeTime < POP_IN_DURATION) {
                activeTime / POP_IN_DURATION * physics.targetScale
            } else {
                physics.targetScale
            }

        // Exit animation (Fade out when falling off screen or after duration)
        if (y > screenHeight + OFF_SCREEN_THRESHOLD || activeTime > MAX_CELEBRATION_DURATION) {
            alpha = (alpha - FADE_OUT_STEP * step).coerceAtLeast(0f)
        }
    }
}

/**
 * A dynamic "Card Fountain" explosion overlay for game celebration.
 * Cards shoot up from the bottom center in a staggered sequence,
 * creating a jackpot-like effect.
 */
@Composable
fun CardFountainOverlay(
    cards: List<CardState>,
    modifier: Modifier = Modifier,
    theme: CardTheme = CardTheme(),
    areSuitsMultiColored: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val cardWidthPx = with(density) { BOUNCING_CARD_WIDTH.toPx() }

        // We use a list to track cards that are currently "in flight"
        val celebrationCards = remember { mutableStateListOf<CelebrationCard>() }

        // Initialize the celebration when cards are provided
        LaunchedEffect(cards) {
            if (celebrationCards.isEmpty() && cards.isNotEmpty()) {
                // Shuffle and take a subset to keep performance smooth but visual impact high
                cards.shuffled().take(MAX_CELEBRATION_CARDS).forEachIndexed { index, card ->
                    // Aim upwards with a slight spread
                    val angleDeg = Random.nextFloat() * ANGLE_SPREAD - ANGLE_OFFSET // Range approx -130 to -50 degrees
                    val radians = angleDeg * DEGREES_TO_RADIANS
                    val speed = MIN_SPEED + Random.nextFloat() * SPEED_VARIATION

                    celebrationCards.add(
                        CelebrationCard(
                            card = card,
                            physics =
                                CelebrationPhysics(
                                    initialX = widthPx / 2f - cardWidthPx / 2f,
                                    initialY = heightPx,
                                    vx0 = cos(radians) * speed,
                                    vy0 = sin(radians) * speed,
                                    vRot = (Random.nextFloat() - 0.5f) * 12f,
                                    targetScale = 0.7f + Random.nextFloat() * 0.5f,
                                    delaySeconds = index * 0.08f,
                                ),
                        ),
                    )
                }
            }
        }

        PhysicsEngine(celebrationCards, heightPx)

        CelebrationCardsLayer(celebrationCards, theme, areSuitsMultiColored)
    }
}

@Composable
private fun PhysicsEngine(
    celebrationCards: List<CelebrationCard>,
    heightPx: Float,
) {
    var startTimeNanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(celebrationCards.size) {
        val frameStep = FrameStep()
        if (celebrationCards.isNotEmpty()) {
            // Stops once every card has faded out, instead of ticking for as long as the
            // results screen stays open.
            var anyVisible = true
            while (anyVisible) {
                withFrameNanos { frameTime ->
                    if (startTimeNanos == 0L) startTimeNanos = frameTime
                    val elapsedSeconds = (frameTime - startTimeNanos) / NANOS_PER_SECOND
                    val step = frameStep.next(frameTime)
                    anyVisible = false
                    // Bolt: Use index-based loop instead of forEach to avoid
                    // Iterator allocation inside withFrameNanos loop
                    for (i in 0 until celebrationCards.size) {
                        val card = celebrationCards[i]
                        card.update(step, elapsedSeconds, heightPx)
                        if (card.alpha > 0f) anyVisible = true
                    }
                }
            }
        }
    }
}

@Composable
private fun CelebrationCardsLayer(
    celebrationCards: List<CelebrationCard>,
    theme: CardTheme,
    areSuitsMultiColored: Boolean,
) {
    // Bolt: Use index-based loop to prevent Iterator allocation in Compose loop
    for (i in 0 until celebrationCards.size) {
        val cCard = celebrationCards[i]
        key(cCard.card.id) {
            PlayingCard(
                content =
                    CardContent(
                        suit = cCard.card.suit,
                        rank = cCard.card.rank,
                        visualState =
                            CardVisualState(
                                isFaceUp = true,
                                isMatched = true,
                            ),
                    ),
                theme = theme,
                areSuitsMultiColored = areSuitsMultiColored,
                vanishesWhenMatched = false,
                modifier =
                    Modifier
                        .size(BOUNCING_CARD_WIDTH, BASE_CARD_HEIGHT)
                        .graphicsLayer {
                            translationX = cCard.x
                            translationY = cCard.y
                            rotationZ = cCard.rotation
                            scaleX = cCard.scale
                            scaleY = cCard.scale
                            alpha = cCard.alpha
                            shadowElevation = 8.dp.toPx()
                        },
            )
        }
    }
}
