package io.github.smithjustinn.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeShader
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun createShaderProgram(source: String): ShaderProgram? = SkikoShaderProgram(source)

private class SkikoShaderProgram(
    source: String,
) : ShaderProgram {
    private val builder = RuntimeShaderBuilder(RuntimeEffect.makeForShader(source))

    override fun setFloat(
        name: String,
        value: Float,
    ) = builder.uniform(name, value)

    override fun setFloat2(
        name: String,
        x: Float,
        y: Float,
    ) = builder.uniform(name, x, y)

    override fun setColor(
        name: String,
        color: Color,
    ) = builder.uniform(name, color.red, color.green, color.blue, color.alpha)

    // A Skia shader can't change once built, so each frame gets its own.
    override fun brush(): Brush = ShaderBrush(builder.makeShader().asComposeShader())
}
