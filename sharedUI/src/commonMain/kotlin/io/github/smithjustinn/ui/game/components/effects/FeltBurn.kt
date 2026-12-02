package io.github.smithjustinn.ui.game.components.effects

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.AppColors
import io.github.smithjustinn.theme.HeatCoral
import io.github.smithjustinn.theme.HeatGold
import io.github.smithjustinn.ui.components.ShaderProgram

internal const val FELT_BURN_DURATION_MS = 1100

private val BURN_CELL = 44.dp

/**
 * The ember felt, seen only where the fire has passed. The front climbs from the bottom rail with a
 * ragged, glowing edge and scorches the felt just ahead of it. The gradient matches the felt drawn
 * at rest, so nothing jumps when the burn starts or ends.
 */
internal const val FELT_BURN_SHADER =
    SHADER_NOISE + """
uniform float2 uSize;
uniform float2 uFocus;
uniform float2 uRadius;
uniform float uMidStop;
uniform float uCell;
uniform float uProgress;
layout(color) uniform half4 uCenter;
layout(color) uniform half4 uMid;
layout(color) uniform half4 uRail;
layout(color) uniform half4 uGlow;
layout(color) uniform half4 uGlowCore;

half4 main(float2 xy) {
    float up = 1.0 - xy.y / uSize.y;
    float2 p = xy / uCell;
    // Each octave is turned, so the noise grid never lines up into visible squares.
    float2 q = float2(p.x * 0.8 - p.y * 0.6, p.x * 0.6 + p.y * 0.8);
    float2 r = float2(p.x * 0.28 - p.y * 0.96, p.x * 0.96 + p.y * 0.28);
    float rough = noise(p * 0.5) * 0.6 + noise(q * 1.3) * 0.31 + noise(r * 3.1) * 0.09;
    // How far the front has gone past this pixel; the ends leave the whole screen cold or burnt.
    float past = mix(-0.08, 1.12, uProgress) - (up * 0.72 + rough * 0.28);

    float t = length((xy - uFocus) / uRadius);
    half3 felt = mix(uCenter.rgb, uMid.rgb, half(clamp(t / uMidStop, 0.0, 1.0)));
    felt = mix(felt, uRail.rgb, half(clamp((t - uMidStop) / (1.0 - uMidStop), 0.0, 1.0)));

    half burnt = half(smoothstep(0.0, 0.006, past));
    half glow = burnt * half(1.0 - smoothstep(0.0, 0.045, past));
    half3 fire = mix(uGlow.rgb, uGlowCore.rgb, half(1.0 - smoothstep(0.0, 0.018, past)));
    half3 color = mix(felt, fire, glow * 0.9);
    half scorch = half(smoothstep(-0.07, 0.0, past)) * 0.65;
    half alpha = max(burnt, scorch);
    return half4(color * burnt, alpha);
}
"""

/** Where the felt's gradient is, as GameBackground draws it. */
internal class FeltGeometry(
    val focus: Offset,
    val radiusX: Float,
    val radiusY: Float,
    val midStop: Float,
)

/** Draws the burnt part of the felt over the cold one; [progress] runs from 0 (cold) to 1 (all burnt). */
internal fun DrawScope.drawFeltBurn(
    shader: ShaderProgram,
    felt: FeltGeometry,
    hotColors: AppColors,
    progress: Float,
) {
    shader.setFloat2("uSize", size.width, size.height)
    shader.setFloat2("uFocus", felt.focus.x, felt.focus.y)
    shader.setFloat2("uRadius", felt.radiusX, felt.radiusY)
    shader.setFloat("uMidStop", felt.midStop)
    shader.setFloat("uCell", BURN_CELL.toPx())
    shader.setFloat("uProgress", progress)
    shader.setColor("uCenter", hotColors.feltGreenCenter)
    shader.setColor("uMid", hotColors.feltGreen)
    shader.setColor("uRail", hotColors.feltGreenDark)
    shader.setColor("uGlow", HeatCoral)
    shader.setColor("uGlowCore", HeatGold)
    drawRect(shader.brush())
}
