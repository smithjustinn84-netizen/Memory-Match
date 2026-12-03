package io.github.smithjustinn.services

/**
 * Development-only desktop (JVM) no-op implementation of [AudioService].
 * Audio playback is only supported on Android and iOS.
 */
class JvmAudioServiceImpl : AudioService {
    override fun playEffect(
        effect: AudioService.SoundEffect,
        rate: Float,
    ) {
        // No-op: Desktop is a development-only harness
    }

    override fun startMusic() {
        // No-op: Desktop is a development-only harness
    }

    override fun stopMusic() {
        // No-op: Desktop is a development-only harness
    }

    override fun setMusicMood(mood: AudioService.MusicMood) {
        // No-op: Desktop is a development-only harness
    }

    override fun setMusicUrgent(urgent: Boolean) {
        // No-op: Desktop is a development-only harness
    }
}
