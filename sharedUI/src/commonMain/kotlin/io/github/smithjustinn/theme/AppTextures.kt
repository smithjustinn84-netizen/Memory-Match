package io.github.smithjustinn.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import io.github.smithjustinn.ui.resources.Res
import io.github.smithjustinn.ui.resources.texture_card_paper
import io.github.smithjustinn.ui.resources.texture_felt
import org.jetbrains.compose.resources.imageResource

internal const val FELT_TEXTURE_ALPHA = 0.11f
internal const val CARD_PAPER_TEXTURE_ALPHA = 0.13f

/**
 * Tileable neutral-alpha surface grain brushes for the Card Room: woven wool baize [feltBrush]
 * (inherits emerald and Heat Mode ember palettes cleanly) and pressed cotton rag [cardPaperBrush].
 *
 * Defaults are null so composables rendered outside [AppTheme] degrade gracefully.
 */
@Immutable
data class AppTextures(
    val feltBrush: Brush? = null,
    val cardPaperBrush: Brush? = null,
)

/**
 * Decodes the bundled seamless surface tiles once and wraps each in a repeating [ShaderBrush], so
 * every screen and card shares the same GPU texture with zero per-card allocation.
 */
@Composable
internal fun rememberAppTextures(): AppTextures {
    val feltBitmap = imageResource(Res.drawable.texture_felt)
    val cardPaperBitmap = imageResource(Res.drawable.texture_card_paper)
    return remember(feltBitmap, cardPaperBitmap) {
        AppTextures(
            feltBrush = ShaderBrush(ImageShader(feltBitmap, TileMode.Repeated, TileMode.Repeated)),
            cardPaperBrush = ShaderBrush(ImageShader(cardPaperBitmap, TileMode.Repeated, TileMode.Repeated)),
        )
    }
}

val LocalAppTextures = staticCompositionLocalOf { AppTextures() }
