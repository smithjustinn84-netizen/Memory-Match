package io.github.smithjustinn.ui.components

import androidx.compose.ui.Modifier

/**
 * Keeps detailed, unchanging content as a texture, so a card flip turns a picture. Drawn as paths, it is
 * rasterised on the CPU on every frame of the flip. Only Android's layers keep a texture between frames;
 * elsewhere this does nothing.
 */
internal expect fun Modifier.flipTexture(): Modifier
