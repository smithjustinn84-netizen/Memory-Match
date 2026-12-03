package io.github.smithjustinn.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.ui.components.pokerBackground
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AppTexturesRenderTest {
    @Test
    fun appThemeProvidesFeltAndCardPaperBrushes() =
        runComposeUiTest {
            var loadedTextures: AppTextures? = null
            setContent {
                AppTheme {
                    loadedTextures = PokerTheme.textures
                    Box(Modifier.size(TEST_CANVAS_DP.dp).pokerBackground())
                }
            }
            waitForIdle()
            val textures = assertNotNull(loadedTextures)
            assertNotNull(textures.feltBrush, "feltBrush should be loaded by AppTheme")
            assertNotNull(textures.cardPaperBrush, "cardPaperBrush should be loaded by AppTheme")

            val pixels = onRoot().captureToImage().toPixelMap()
            val distinctGreens =
                (0 until pixels.width)
                    .flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y].green } }
                    .distinct()
                    .size
            assertTrue(distinctGreens > MIN_DISTINCT_SHADES, "Felt background should show subtle grain variation")
        }

    private companion object {
        const val TEST_CANVAS_DP = 128
        const val MIN_DISTINCT_SHADES = 10
    }
}
