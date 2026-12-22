package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.ShaderProgram
import io.github.smithjustinn.ui.components.createShaderProgram
import io.github.smithjustinn.ui.game.components.effects.SHADER_NOISE

private const val NANOS_PER_SECOND = 1_000_000_000f

/** Gilded, with the light partway across: the frame a still foil rests on. */
private const val STILL_FOIL_SECONDS = 0.55f

/** Brushed gold leaf: light rolls across it corner to corner, and single flecks catch it. */
private const val FOIL_SHADER =
    SHADER_NOISE + """
uniform float2 uSize;
uniform float uDp;
uniform float uTime;
layout(color) uniform half4 uDeep;
layout(color) uniform half4 uGold;
layout(color) uniform half4 uLight;

half4 main(float2 xy) {
    float2 p = xy / uDp;
    float along = (p.x + p.y) * 0.7071;
    float across = (p.x - p.y) * 0.7071;
    float brush = noise(float2(along * 0.1, across * 0.8) + 40.0) - 0.5;
    float crinkle = noise(p * 0.07 + 7.0) - 0.5;
    float span = (uSize.x + uSize.y) * 0.7071 / uDp;
    float phase = along / span - uTime * 0.9 + 0.15 + crinkle * 0.16 + brush * 0.05;
    float sheen = 0.5 + 0.5 * cos(phase * 6.2832);
    float light = sheen * sheen * sheen * sheen;

    // Each fleck sits somewhere else in its cell, so they never line up in rows.
    float2 grid = p / 4.5;
    float2 cell = floor(grid);
    float2 spot = float2(hash(cell + 3.7), hash(cell.yx + 19.3)) * 0.6 + 0.2;
    float fleck = step(0.72, hash(cell * 1.7 + 11.0)) * (1.0 - smoothstep(0.05, 0.2, length(fract(grid) - spot)));
    fleck *= smoothstep(0.6, 1.0, sheen);

    // Multiplied onto the card: it gilds the stock and leaves the ink dark enough to read.
    half3 color = mix(uDeep.rgb, uGold.rgb, half(clamp(smoothstep(0.0, 0.5, sheen) + brush * 0.5, 0.0, 1.0)));
    color = mix(color, uLight.rgb, half(clamp(light * 0.8 + fleck, 0.0, 1.0)));
    // White changes nothing under Multiply, so the gold washes in.
    color = mix(half3(1.0), color, half(smoothstep(0.0, 0.15, uTime)));
    return half4(color, 1.0);
}
"""

/** One for every card: a match lights two at a time, and compiling is the slow part. */
private val foilShader: ShaderProgram? by lazy { createShaderProgram(FOIL_SHADER) }

/** Compiles the foil with the table, so the first match doesn't pay for it. */
@Composable
internal fun WarmMatchFoil() {
    remember { foilShader }
}

/** What a matched card's face is covered with until the next flip. Where shaders don't exist, the plain sheen. */
@Composable
internal fun MatchFoil() {
    val shader = foilShader
    if (shader != null) ShaderFoil(shader) else ShimmerEffect()
}

@Composable
private fun ShaderFoil(
    shader: ShaderProgram,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val isMotionReduced = PokerTheme.isMotionReduced
    val seconds = remember { mutableFloatStateOf(if (isMotionReduced) STILL_FOIL_SECONDS else 0f) }
    LaunchedEffect(isMotionReduced) {
        if (isMotionReduced) {
            seconds.floatValue = STILL_FOIL_SECONDS
            return@LaunchedEffect
        }
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) {
            withInfiniteAnimationFrameNanos { seconds.floatValue = (it - start) / NANOS_PER_SECOND }
        }
    }

    Spacer(
        modifier =
            modifier
                .fillMaxSize()
                // Own layer: this redraws every frame and must not make the card face redraw with it.
                .graphicsLayer { blendMode = BlendMode.Multiply }
                .drawBehind {
                    // Set every time: the shader is shared with the other matched card.
                    shader.setFloat2("uSize", size.width, size.height)
                    shader.setFloat("uDp", 1.dp.toPx())
                    shader.setFloat("uTime", seconds.floatValue)
                    shader.setColor("uDeep", colors.goldDeep)
                    shader.setColor("uGold", colors.goldenYellow)
                    shader.setColor("uLight", colors.ivory)
                    drawRect(shader.brush())
                },
    )
}
