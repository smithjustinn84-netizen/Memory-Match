package io.github.smithjustinn.ui.game

import androidx.compose.ui.platform.ClipEntry

/** A clipboard entry holding [text]; each platform builds its own native clip type. */
internal expect fun plainTextClipEntry(text: String): ClipEntry
