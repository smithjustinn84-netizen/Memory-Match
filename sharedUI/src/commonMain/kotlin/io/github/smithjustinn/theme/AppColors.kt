package io.github.smithjustinn.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColors(
    val surface: Color,
    val onSurface: Color,
    // Custom Gameplay Colors
    val tacticalRed: Color,
    val goldenYellow: Color,
    val bonusGreen: Color,
    val softBlue: Color,
    // Refined Poker Theme Colors
    val feltGreen: Color,
    val feltGreenDark: Color,
    val feltGreenCenter: Color,
    val feltGreenTop: Color,
    val oakWood: Color,
    val pillSelected: Color,
    val pillUnselected: Color,
    val hudBackground: Color,
    val silver: Color,
    val bronze: Color,
    val tableShadow: Color,
    // Card Room tokens
    val ivory: Color,
    val sage: Color,
    val sageLight: Color,
    val ink: Color,
    val onGold: Color,
    val goldDeep: Color,
    val cardStock: Color,
    val raisedSurface: Color,
    // Speakeasy Card Parlor tokens
    val mahoganySurface: Color,
    val mahoganyDark: Color,
    val champagneGold: Color,
    val bronzeShadow: Color,
    val chipBlue: Color,
    val chipGreen: Color,
)

internal val LightAppColors =
    AppColors(
        surface = CasinoBlack,
        onSurface = ModernGold,
        tacticalRed = TacticalRed,
        goldenYellow = ModernGold,
        bonusGreen = BonusGreen,
        softBlue = SoftBlue,
        feltGreen = EmeraldGreen,
        feltGreenDark = EmeraldGreenDark,
        feltGreenCenter = EmeraldGreenCenter,
        feltGreenTop = EmeraldGreenTop,
        oakWood = CasinoBlack,
        pillSelected = Ivory,
        pillUnselected = GlassBlack,
        hudBackground = GlassBlack,
        silver = Silver,
        bronze = Bronze,
        tableShadow = TableShadow,
        ivory = Ivory,
        sage = Sage,
        sageLight = SageLight,
        ink = Ink,
        onGold = OnGold,
        goldDeep = Brass,
        cardStock = CardStock,
        raisedSurface = RaisedSurface,
        mahoganySurface = MahoganySurface,
        mahoganyDark = MahoganyDark,
        champagneGold = ChampagneGold,
        bronzeShadow = BronzeShadow,
        chipBlue = ChipBlue,
        chipGreen = ChipGreen,
    )

internal val DarkAppColors =
    LightAppColors.copy(
        feltGreen = DeepFeltGreen,
        feltGreenDark = DeepFeltGreenDark,
        feltGreenCenter = EmeraldGreenTop, // Still lit in the centre
        feltGreenTop = DeepFeltGreen,
        surface = DeepFeltGreenDark,
    )

internal val HeatAppColors =
    DarkAppColors.copy(
        goldenYellow = HeatGold,
        softBlue = HeatAmber,
        bonusGreen = HeatCoral,
        feltGreen = HeatFeltRed,
        feltGreenDark = HeatFeltRedDark,
        feltGreenCenter = HeatFeltRedCenter,
        feltGreenTop = HeatFeltRedTop,
        pillSelected = HeatAmber,
        hudBackground = HeatGlass,
        pillUnselected = HeatGlass,
        sage = HeatSage,
        onGold = HeatOnAmber,
        goldDeep = HeatAmberDeep,
        raisedSurface = HeatRaisedSurface,
        onSurface = HeatAmber,
        mahoganySurface = HeatMahoganySurface,
        mahoganyDark = HeatMahoganyDark,
        champagneGold = HeatChampagne,
        bronzeShadow = HeatBronzeShadow,
    )
