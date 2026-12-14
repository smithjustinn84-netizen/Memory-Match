package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.HeatAmber
import io.github.smithjustinn.theme.HeatCoral
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.resources.Res
import io.github.smithjustinn.ui.resources.dealer_amazed
import io.github.smithjustinn.ui.resources.dealer_heat
import io.github.smithjustinn.ui.resources.dealer_laugh
import io.github.smithjustinn.ui.resources.dealer_smile
import io.github.smithjustinn.ui.resources.dealer_wink
import io.github.smithjustinn.ui.resources.dealer_worried
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal enum class DealerReaction(
    val art: DrawableResource,
    val tilt: Float,
    val lift: Float,
) {
    SMILE(Res.drawable.dealer_smile, 4f, -0.7f),
    AMAZED(Res.drawable.dealer_amazed, -5f, 2f),
    WINK(Res.drawable.dealer_wink, 8f, 0.5f),
    LAUGH(Res.drawable.dealer_laugh, -4f, 1.8f),
    HEAT(Res.drawable.dealer_heat, 5f, 1f),
    WORRIED(Res.drawable.dealer_worried, -7f, -0.6f),
}

@Composable
internal fun DealerPortrait(
    reaction: DealerReaction,
    combo: Int = 0,
) {
    val motion = remember { Animatable(0f) }
    // A new streak step can keep the same portrait. Replay the gesture on that step only.
    LaunchedEffect(reaction, combo) {
        motion.snapTo(0f)
        motion.animateTo(
            0f,
            keyframes {
                durationMillis = 480
                0f at 0 using FastOutSlowInEasing
                1f at 130 using FastOutSlowInEasing
                -0.32f at 260 using FastOutSlowInEasing
                (if (reaction == DealerReaction.LAUGH) 0.8f else 0.12f) at 355 using FastOutSlowInEasing
            },
        )
    }
    Crossfade(
        targetState = reaction,
        modifier =
            Modifier.size(36.dp).graphicsLayer {
                shape = CircleShape
                clip = true
                rotationZ = reaction.tilt * motion.value
                translationY = -reaction.lift.dp.toPx() * motion.value
            },
        label = "dealerReaction",
    ) { face ->
        DealerFace(face, combo)
    }
}

@Composable
private fun DealerFace(
    face: DealerReaction,
    combo: Int,
) {
    val eyes = remember(face) { face.eyes() }
    val ink = PokerTheme.colors.ink
    val skin = if (face == DealerReaction.HEAT) lerp(HeatAmber, HeatCoral, 0.72f) else HeatAmber
    val blink = remember(face, combo) { Animatable(0f) }
    if (eyes.isNotEmpty()) {
        LaunchedEffect(blink) {
            delay(if (face == DealerReaction.WORRIED) 540L else 880L)
            blink.animateTo(
                0f,
                keyframes {
                    durationMillis = 160
                    1f at 50
                    1f at 90
                },
            )
        }
    }
    Image(
        painterResource(face.art),
        contentDescription = null,
        modifier =
            Modifier.size(36.dp).drawWithCache {
                val lid = Path()
                onDrawWithContent {
                    drawContent()
                    val closed = blink.value
                    if (closed > 0f) {
                        scale(size.width / 476f, pivot = Offset.Zero) {
                            eyes.forEach { it.draw(this, lid, closed, skin, ink) }
                        }
                    }
                }
            },
    )
}

// Eye corners and quadratic control heights in the original 476-unit portrait crops.
private class Eye(
    val left: Offset,
    val right: Offset,
    val openY: Float,
    val shutY: Float,
) {
    fun draw(
        scope: DrawScope,
        path: Path,
        closed: Float,
        skin: Color,
        ink: Color,
    ) {
        val mid = (left.x + right.x) / 2
        val edge = openY + (shutY - openY) * closed
        path.reset()
        path.moveTo(left.x, left.y)
        path.quadraticTo(mid, openY, right.x, right.y)
        path.quadraticTo(mid, edge, left.x, left.y)
        scope.drawPath(path, skin)
        path.reset()
        path.moveTo(left.x, left.y)
        path.quadraticTo(mid, edge, right.x, right.y)
        scope.drawPath(path, ink, style = lash)
    }
}

private val lash = Stroke(width = 7f, cap = StrokeCap.Round)

private fun DealerReaction.eyes(): List<Eye> =
    when (this) {
        DealerReaction.SMILE ->
            listOf(
                Eye(Offset(205f, 199f), Offset(260f, 188f), 151f, 209f),
                Eye(Offset(297f, 180f), Offset(341f, 170f), 141f, 188f),
            )
        DealerReaction.AMAZED ->
            listOf(
                Eye(Offset(206f, 185f), Offset(258f, 177f), 123f, 199f),
                Eye(Offset(293f, 171f), Offset(334f, 166f), 116f, 183f),
            )
        DealerReaction.HEAT ->
            listOf(
                Eye(Offset(216f, 195f), Offset(271f, 187f), 129f, 211f),
                Eye(Offset(305f, 178f), Offset(345f, 175f), 121f, 194f),
            )
        DealerReaction.WORRIED ->
            listOf(
                Eye(Offset(208f, 195f), Offset(260f, 186f), 138f, 205f),
                Eye(Offset(297f, 175f), Offset(339f, 172f), 123f, 187f),
            )
        DealerReaction.WINK, DealerReaction.LAUGH -> emptyList()
    }
