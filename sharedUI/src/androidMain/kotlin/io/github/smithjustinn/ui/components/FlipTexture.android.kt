package io.github.smithjustinn.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

internal actual fun Modifier.flipTexture(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
