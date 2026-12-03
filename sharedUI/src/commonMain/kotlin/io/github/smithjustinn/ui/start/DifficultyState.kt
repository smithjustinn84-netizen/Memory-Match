package io.github.smithjustinn.ui.start

import androidx.compose.runtime.Immutable
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Immutable
data class DifficultyState(
    val selectedDifficulty: DifficultyLevel = DifficultyLevel.defaultLevels[1],
    val difficulties: ImmutableList<DifficultyLevel> = DifficultyLevel.defaultLevels.toImmutableList(),
    val selectedMode: GameMode = GameMode.TIME_ATTACK,
    val cardBackTheme: CardBackTheme = CardBackTheme.CLASSIC,
    val cardSymbolTheme: CardSymbolTheme = CardSymbolTheme.CLASSIC,
    val areSuitsMultiColored: Boolean = false,
    val isMusicEnabled: Boolean = true,
    val hasSavedGame: Boolean = false,
    val savedGamePairCount: Int = 0,
    val savedGameMode: GameMode = GameMode.TIME_ATTACK,
    val savedGameDifficulty: DifficultyType = DifficultyType.CASUAL,
    val shouldAnimateEntrance: Boolean = true,
    val totalBalance: Long = 0,
    val isDebugMenuAvailable: Boolean = false,
)
