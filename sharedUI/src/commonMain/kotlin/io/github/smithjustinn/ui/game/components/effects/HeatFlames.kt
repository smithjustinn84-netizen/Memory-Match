package io.github.smithjustinn.ui.game.components.effects

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.HeatAmber
import io.github.smithjustinn.theme.HeatCoral
import io.github.smithjustinn.theme.HeatGold
import io.github.smithjustinn.ui.components.AuroraEffect
import io.github.smithjustinn.ui.components.ShaderProgram
import io.github.smithjustinn.ui.components.createShaderProgram

private val FLAME_CELL = 36.dp
private const val NANOS_PER_SECOND = 1_000_000_000f

/**
 * Rising noise, thinned out with height and coloured by how hot it is. uCell is the size of one
 * noise cell in pixels, so flames keep their shape when the combo makes them taller.
 */
private const val FLAME_SHADER = """
uniform float2 uSize;
uniform float uCell;
uniform float uTime;
layout(color) uniform half4 uEdge;
layout(color) uniform half4 uBody;
layout(color) uniform half4 uCore;

// Small multipliers on purpose: with large ones, rounding on phone GPUs gives neighbouring cells
// different values for the corner they share, and the flames show seams.
float hash(float2 p) {
    float3 q = fract(p.xyx * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + float2(1.0, 0.0)), f.x),
        mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x),
        f.y);
}

half4 main(float2 xy) {
    float up = uSize.y - xy.y;
    float h = up / uSize.y;
    float2 p = float2(xy.x / uCell, uTime * 1.3 - up / (uCell * 2.8));
    float sway = noise(p * 0.6 + float2(0.0, uTime * 0.5)) - 0.5;
    p.x += sway * 2.2 * (0.3 + h);
    float n = noise(p) * 0.55
        + noise(p * 2.1 + float2(7.0, uTime * 0.9)) * 0.3
        + noise(p * 4.3 + float2(1.0, uTime * 1.4)) * 0.15;
    float heat = clamp((n - 0.18 - h * 0.85) * 2.2, 0.0, 1.0);
    half3 color = mix(uEdge.rgb, uBody.rgb, half(smoothstep(0.1, 0.5, heat)));
    color = mix(color, uCore.rgb, half(smoothstep(0.5, 0.9, heat)));
    half alpha = half(smoothstep(0.0, 0.35, heat) * 0.42 + (1.0 - smoothstep(0.0, 0.7, h)) * 0.14);
    return half4(color * alpha, alpha);
}
"""

/** Heat mode's fire along the bottom of the table, fading in and out as heat comes and goes. */
@Composable
internal fun HeatFlames(
    isVisible: Boolean,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    // Compiled with the table, so the first streak doesn't pay for it.
    val shader = remember { createShaderProgram(FLAME_SHADER) }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter = fadeIn(tween(HEAT_FADE_DURATION_MS)),
        exit = fadeOut(tween(HEAT_FADE_DURATION_MS)),
    ) {
        if (shader != null) {
            ShaderFlames(shader, height)
        } else {
            AuroraEffect(
                baseColor = HeatAmber,
                accentColor = HeatCoral,
                highlightColor = HeatGold,
                height = height,
            )
        }
    }
}

@Composable
private fun ShaderFlames(
    shader: ShaderProgram,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { seconds.floatValue = (it - start) / NANOS_PER_SECOND }
        }
    }

    Spacer(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                // Own layer: this redraws every frame and must not make the felt redraw with it.
                .graphicsLayer()
                .drawWithCache {
                    shader.setFloat2("uSize", size.width, size.height)
                    shader.setFloat("uCell", FLAME_CELL.toPx())
                    shader.setColor("uEdge", HeatCoral)
                    shader.setColor("uBody", HeatAmber)
                    shader.setColor("uCore", HeatGold)
                    onDrawBehind {
                        shader.setFloat("uTime", seconds.floatValue)
                        drawRect(shader.brush())
                    }
                },
    )
}

private const val HEAT_FADE_DURATION_MS = 800
