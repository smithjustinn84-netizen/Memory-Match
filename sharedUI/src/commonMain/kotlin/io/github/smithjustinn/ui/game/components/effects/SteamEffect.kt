package io.github.smithjustinn.ui.game.components.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.ShaderProgram
import io.github.smithjustinn.ui.components.createShaderProgram
import kotlin.random.Random

/** How long the steam takes to rise and clear. */
internal const val STEAM_DURATION_MS = 1200

private val STEAM_CELL = 64.dp

/** Billows rising from the bottom rail, thinning as they climb and clearing by the end of uProgress. */
private const val STEAM_SHADER =
    SHADER_NOISE + """
uniform float2 uSize;
uniform float uCell;
uniform float uProgress;

half4 main(float2 xy) {
    float h = 1.0 - xy.y / uSize.y;
    float2 p = float2(xy.x / uCell, uProgress * 5.0 - (uSize.y - xy.y) / (uCell * 1.4));
    float2 warp = float2(noise(p * 0.7 + 3.1), noise(p * 0.7 + float2(8.2, uProgress * 1.5))) - 0.5;
    p += warp * 2.0;
    float n = noise(p) * 0.55 + noise(p * 2.1 + 5.3) * 0.3 + noise(p * 4.2 + 1.7) * 0.15;
    float front = uProgress * 1.5;
    float body = (1.0 - smoothstep(front - 0.5, front, h)) * (1.0 - 0.6 * h);
    float clear = smoothstep(0.0, 0.1, uProgress) * (1.0 - smoothstep(0.45, 1.0, uProgress));
    half alpha = half(smoothstep(0.32, 0.8, n) * body * clear * 0.55);
    return half4(alpha);
}
"""

private const val INITIAL_Y_OFFSET = 100f
private const val MAX_LIFE_BASE = 30f
private const val MAX_LIFE_RANDOM = 60f
private const val INITIAL_ALPHA_BASE = 0.2f
private const val INITIAL_ALPHA_RANDOM = 0.4f
private const val FADE_SPEED = 0.015f
private const val SIZE_BASE = 10f
private const val SIZE_RANDOM = 20f
private const val SPEED_BASE = 4f
private const val SPEED_RANDOM = 8f

private class SteamParticle(
    val size: Float,
    val speed: Float,
) {
    var x = 0f
    var y = 0f
    var alpha = 0f
    var life = 0f
    var maxLife = 0f

    fun reset(
        width: Float,
        height: Float,
    ) {
        x = Random.nextFloat() * width
        y = height + Random.nextFloat() * INITIAL_Y_OFFSET
        life = 0f
        maxLife = Random.nextFloat() * MAX_LIFE_RANDOM + MAX_LIFE_BASE
        alpha = Random.nextFloat() * INITIAL_ALPHA_RANDOM + INITIAL_ALPHA_BASE
    }

    fun update(step: Float) {
        y -= speed * step
        life += step
        alpha -= FADE_SPEED * step
    }
}

/** A burst of steam over the table. Shows for [STEAM_DURATION_MS]; hide it after that. */
@Composable
fun SteamEffect(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    // Compiled with the table, so the first burst doesn't pay for it.
    val shader = remember { createShaderProgram(STEAM_SHADER) }
    if (!isVisible || PokerTheme.isMotionReduced) return

    if (shader != null) ShaderSteam(shader, modifier) else ParticleSteam(modifier)
}

@Composable
private fun ShaderSteam(
    shader: ShaderProgram,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(STEAM_DURATION_MS, easing = LinearEasing)) }

    Spacer(
        modifier =
            modifier
                .fillMaxSize()
                // Own layer: this redraws every frame and must not make the table underneath redraw with it.
                .graphicsLayer()
                .drawWithCache {
                    shader.setFloat2("uSize", size.width, size.height)
                    shader.setFloat("uCell", STEAM_CELL.toPx())
                    onDrawBehind {
                        shader.setFloat("uProgress", progress.value)
                        drawRect(shader.brush())
                    }
                },
    )
}

/** Where shaders don't exist: soft white puffs. */
@Composable
private fun ParticleSteam(
    modifier: Modifier = Modifier,
    particleCount: Int = 50,
) {
    val particles =
        remember {
            List(particleCount) {
                SteamParticle(
                    size = Random.nextFloat() * SIZE_RANDOM + SIZE_BASE,
                    speed = Random.nextFloat() * SPEED_RANDOM + SPEED_BASE,
                )
            }
        }

    val frameState = remember { mutableLongStateOf(0L) }
    val frameStep = remember { FrameStep() }

    LaunchedEffect(Unit) {
        // Initial burst setup
        // We rely on the Canvas draw loop to init positions based on size
        while (true) {
            withFrameNanos { time ->
                frameState.longValue = time
            }
        }
    }

    // Own layer: this redraws every frame and must not make the table underneath redraw with it.
    Canvas(modifier = modifier.fillMaxSize().graphicsLayer()) {
        val step = frameStep.next(frameState.longValue) // Reading the state triggers the redraw

        // Bolt: Use index-based loop instead of forEach to prevent Iterator allocation in hot Canvas draw loop
        for (i in 0 until particles.size) {
            val p = particles[i]
            if (p.life == 0f && p.y == 0f) {
                p.reset(size.width, size.height)
            }

            if (p.alpha > 0f) {
                p.update(step)

                drawCircle(
                    color = Color.White.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                    radius = p.size,
                    center = Offset(p.x, p.y),
                )
            }
        }
    }
}
