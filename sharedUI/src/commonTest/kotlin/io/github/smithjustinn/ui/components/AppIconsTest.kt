package io.github.smithjustinn.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AppIconsTest {
    @Test
    fun allAppIconsHaveExpectedViewportAndNodes() {
        val icons: List<Pair<String, ImageVector>> =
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
                "VisibilityOff" to AppIcons.VisibilityOff,
                "Visibility" to AppIcons.Visibility,
                "SwapHoriz" to AppIcons.SwapHoriz,
                "Shield" to AppIcons.Shield,
            )

        icons.forEach { (expectedName, vector) ->
            assertEquals(expectedName, vector.name)
            assertEquals(24.dp, vector.defaultWidth, "Width mismatch for $expectedName")
            assertEquals(24.dp, vector.defaultHeight, "Height mismatch for $expectedName")
            assertEquals(24f, vector.viewportWidth, "Viewport width mismatch for $expectedName")
            assertEquals(24f, vector.viewportHeight, "Viewport height mismatch for $expectedName")
            assertTrue(vector.root.size > 0, "$expectedName should contain vector nodes")
        }
    }

    @Test
    fun allShopIconsHaveExpectedViewportAndNodes() {
        val icons: List<Pair<String, ImageVector>> =
            listOf(
                "CasinoChip" to ShopIcons.CasinoChip,
                "ShoppingCart" to ShopIcons.ShoppingCart,
                "CheckCircle" to ShopIcons.CheckCircle,
            )

        icons.forEach { (expectedName, vector) ->
            assertEquals(expectedName, vector.name)
            assertEquals(24.dp, vector.defaultWidth, "Width mismatch for $expectedName")
            assertEquals(24.dp, vector.defaultHeight, "Height mismatch for $expectedName")
            assertEquals(24f, vector.viewportWidth, "Viewport width mismatch for $expectedName")
            assertEquals(24f, vector.viewportHeight, "Viewport height mismatch for $expectedName")
            assertTrue(vector.root.size > 0, "$expectedName should contain vector nodes")
        }
    }

    @Test
    fun iconGettersCacheImageVectorInstances() {
        assertSame(AppIcons.Trophy, AppIcons.Trophy)
        assertSame(AppIcons.Settings, AppIcons.Settings)
        assertSame(ShopIcons.CasinoChip, ShopIcons.CasinoChip)
        assertSame(ShopIcons.CheckCircle, ShopIcons.CheckCircle)
    }
}
