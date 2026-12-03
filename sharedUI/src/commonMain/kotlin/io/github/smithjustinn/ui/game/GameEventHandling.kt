package io.github.smithjustinn.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.services.AudioPitch
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticsService

@Composable
fun GameEventHandler(
    component: GameComponent,
    onTheNuts: () -> Unit,
    isHeatMode: Boolean = false,
    isLowTime: Boolean = false,
    isGameOver: Boolean = false,
) {
    val currentOnTheNuts by rememberUpdatedState(onTheNuts)
    val graph = LocalAppGraph.current
    val audioService = graph.audioService
    val hapticsService = graph.hapticsService

    LaunchedEffect(Unit) {
        audioService.startMusic()
        component.events.collect { event ->
            handleGameEvent(event, audioService, hapticsService, currentOnTheNuts)
        }
    }

    var previousHeatMode by remember { mutableStateOf(isHeatMode) }
    LaunchedEffect(isHeatMode, isGameOver) {
        val mood = if (isHeatMode && !isGameOver) AudioService.MusicMood.HEAT else AudioService.MusicMood.CALM
        audioService.setMusicMood(mood)
        if (!isGameOver && isHeatMode != previousHeatMode) {
            val stinger = if (isHeatMode) AudioService.SoundEffect.HEAT_ON else AudioService.SoundEffect.HEAT_OFF
            audioService.playEffect(stinger)
        }
        previousHeatMode = isHeatMode
    }

    LaunchedEffect(isLowTime, isGameOver) {
        audioService.setMusicUrgent(isLowTime && !isGameOver)
    }

    DisposableEffect(Unit) {
        onDispose {
            // Leave music running so RootContent crossfades cleanly back into the Lounge loop.
            audioService.setMusicUrgent(false)
        }
    }
}

private fun handleGameEvent(
    event: GameUiEvent,
    audioService: AudioService,
    hapticsService: HapticsService,
    onTheNuts: () -> Unit,
) {
    when (event) {
        GameUiEvent.PlayFlip -> audioService.playEffect(AudioService.SoundEffect.FLIP, AudioPitch.jitter())
        is GameUiEvent.PlayMatch -> {
            audioService.playEffect(AudioService.SoundEffect.MATCH, AudioPitch.comboRate(event.combo))
            hapticsService.vibrateMatch()
        }
        GameUiEvent.PlayMismatch -> {
            audioService.playEffect(AudioService.SoundEffect.MISMATCH)
            hapticsService.vibrateMismatch()
        }
        GameUiEvent.PlayTheNuts -> {
            audioService.playEffect(AudioService.SoundEffect.THE_NUTS)
            onTheNuts()
        }
        GameUiEvent.PlayWin -> {
            audioService.stopMusic()
            audioService.playEffect(AudioService.SoundEffect.WIN)
        }
        GameUiEvent.PlayLose -> {
            audioService.stopMusic()
            audioService.playEffect(AudioService.SoundEffect.LOSE)
        }
        GameUiEvent.PlayHighScore -> audioService.playEffect(AudioService.SoundEffect.HIGH_SCORE)
        GameUiEvent.PlayDeal -> audioService.playEffect(AudioService.SoundEffect.DEAL, AudioPitch.jitter())
        GameUiEvent.VibrateMatch -> hapticsService.vibrateMatch()
        GameUiEvent.VibrateMismatch -> hapticsService.vibrateMismatch()
        GameUiEvent.VibrateTick -> hapticsService.vibrateTick()
        GameUiEvent.VibrateWarning -> hapticsService.vibrateWarning()
        GameUiEvent.VibrateHeat -> hapticsService.vibrateHeat()
    }
}
