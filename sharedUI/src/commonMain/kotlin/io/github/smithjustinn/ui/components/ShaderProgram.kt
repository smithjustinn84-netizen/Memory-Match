package io.github.smithjustinn.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * A fragment shader written in the language AGSL (Android) and SkSL (desktop, iOS) share. Set the
 * uniforms while drawing, then draw with [brush]. Keep one instance per effect: creating it
 * compiles the source.
 */
internal interface ShaderProgram {
    fun setFloat(
        name: String,
        value: Float,
    )

    fun setFloat2(
        name: String,
        x: Float,
        y: Float,
    )

    /** For uniforms declared `layout(color) uniform half4`. */
    fun setColor(
        name: String,
        color: Color,
    )

    /** A brush with the uniforms as they are now. Use it straight away; don't keep it across frames. */
    fun brush(): Brush
}

/** Compiles [source], or returns null where runtime shaders don't exist (Android before 13). */
internal expect fun createShaderProgram(source: String): ShaderProgram?
