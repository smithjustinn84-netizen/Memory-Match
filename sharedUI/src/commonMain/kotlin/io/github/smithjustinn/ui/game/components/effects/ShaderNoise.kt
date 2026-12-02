package io.github.smithjustinn.ui.game.components.effects

/** Value noise for the table's shaders: put it in front of a shader that calls `noise`. */
internal const val SHADER_NOISE = """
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
"""
