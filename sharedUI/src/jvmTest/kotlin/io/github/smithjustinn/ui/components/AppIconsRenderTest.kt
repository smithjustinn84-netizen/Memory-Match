package io.github.smithjustinn.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.PokerTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AppIconsRenderTest {
    @Test
    fun allIconsRenderNonEmptyTintedPixels() =
        runComposeUiTest {
            val entries = allIconEntries()
            setContent {
                AppTheme {
                    IconSpecimenSheet(entries = entries)
                }
            }

            entries.forEach { (name, _) ->
                val pixels = onNodeWithTag("icon_$name").captureToImage().toPixelMap()
                var tintedPixels = 0
                for (x in 0 until pixels.width) {
                    for (y in 0 until pixels.height) {
                        val c = pixels[x, y]
                        if (c.red > TINT_THRESHOLD || c.green > TINT_THRESHOLD) {
                            tintedPixels++
                        }
                    }
                }
                assertTrue(tintedPixels > MIN_TINTED_PIXELS, "$name rendered only $tintedPixels visible pixels")
            }

            val previewPath =
                System.getProperty("memorymatch.iconPreviewPath")
                    ?: System.getenv("MM_ICON_PREVIEW_PATH")
            if (!previewPath.isNullOrBlank()) {
                val sheet = onNodeWithTag("icon_specimen_sheet").captureToImage().toAwtImage()
                val outFile = File(previewPath)
                outFile.parentFile?.mkdirs()
                ImageIO.write(sheet, "png", outFile)
            }
        }

    @Composable
    private fun IconSpecimenSheet(entries: List<Pair<String, ImageVector>>) {
        val colors = PokerTheme.colors
        Column(
            modifier =
                Modifier
                    .testTag("icon_specimen_sheet")
                    .background(colors.feltGreenDark)
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            entries.chunked(COLUMNS).forEach { rowEntries ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowEntries.forEach { (name, vector) ->
                        IconSpecimenTile(
                            name = name,
                            vector = vector,
                            tint = colors.goldenYellow,
                            surfaceColor = colors.raisedSurface,
                            labelColor = colors.ivory,
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun IconSpecimenTile(
        name: String,
        vector: ImageVector,
        tint: Color,
        surfaceColor: Color,
        labelColor: Color,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = surfaceColor,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
            modifier = Modifier.size(width = 128.dp, height = 104.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                modifier = Modifier.padding(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .testTag("icon_$name")
                                .size(48.dp)
                                .background(Color.Black.copy(alpha = 0.35f), CircleShape),
                    ) {
                        Icon(
                            imageVector = vector,
                            contentDescription = name,
                            tint = tint,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Icon(
                        imageVector = vector,
                        contentDescription = null,
                        tint = labelColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = name,
                    color = labelColor,
                    fontSize = 11.sp,
                )
            }
        }
    }

    private fun allIconEntries(): List<Pair<String, ImageVector>> =
        listOf(
            "ChevronLeft" to AppIcons.ChevronLeft,
            "Restart" to AppIcons.Restart,
            "Settings" to AppIcons.Settings,
            "Trophy" to AppIcons.Trophy,
            "VolumeUp" to AppIcons.VolumeUp,
            "VolumeDown" to AppIcons.VolumeDown,
            "VolumeOff" to AppIcons.VolumeOff,
            "DateRange" to AppIcons.DateRange,
            "Share" to AppIcons.Share,
            "Visibility" to AppIcons.Visibility,
            "VisibilityOff" to AppIcons.VisibilityOff,
            "SwapHoriz" to AppIcons.SwapHoriz,
            "Shield" to AppIcons.Shield,
            "CasinoChip" to ShopIcons.CasinoChip,
            "ShoppingCart" to ShopIcons.ShoppingCart,
            "CheckCircle" to ShopIcons.CheckCircle,
        )

    private companion object {
        const val COLUMNS = 4
        const val TINT_THRESHOLD = 0.4f
        const val MIN_TINTED_PIXELS = 25
    }
}
