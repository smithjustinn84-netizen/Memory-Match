package io.github.smithjustinn.ui.stats

import io.github.smithjustinn.domain.models.GameMode
import kotlinx.coroutines.flow.StateFlow

interface StatsComponent {
    val state: StateFlow<StatsState>

    fun onGameModeSelected(mode: GameMode)

    fun onBack()
}
