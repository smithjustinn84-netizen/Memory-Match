package io.github.smithjustinn.ui.settings

import kotlinx.coroutines.flow.StateFlow

interface SettingsComponent {
    val state: StateFlow<SettingsUIState>

    fun toggleSoundEnabled(enabled: Boolean)

    fun setSoundVolume(volume: Float)

    fun toggleMusicEnabled(enabled: Boolean)

    fun setMusicVolume(volume: Float)

    fun togglePeekEnabled(enabled: Boolean)

    fun toggleSuitsMultiColored(enabled: Boolean)

    fun toggleThirdEyeEnabled(enabled: Boolean)

    fun toggleHeatShieldEnabled(enabled: Boolean)

    fun selectCardBack(id: String)

    fun selectSymbolStyle(id: String)

    fun resetWalkthrough()

    fun onBack()
}
