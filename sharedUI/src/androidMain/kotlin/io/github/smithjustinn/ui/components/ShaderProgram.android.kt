package io.github.smithjustinn.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb

internal actual fun createShaderProgram(source: String): ShaderProgram? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AndroidShaderProgram(source) else null

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AndroidShaderProgram(
    source: String,
) : ShaderProgram {
    // RuntimeShader is mutable, so one shader and one brush serve every frame.
    private val shader = RuntimeShader(source)
    private val brush = ShaderBrush(shader)

    override fun setFloat(
        name: String,
        value: Float,
    ) = shader.setFloatUniform(name, value)

    override fun setFloat2(
        name: String,
        x: Float,
        y: Float,
    ) = shader.setFloatUniform(name, x, y)

    override fun setColor(
        name: String,
        color: Color,
    ) = shader.setColorUniform(name, color.toArgb())

    override fun brush(): Brush = brush
}
