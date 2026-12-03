package io.github.smithjustinn.services

import kotlin.test.Test

class JvmAudioServiceTest {
    @Test
    fun playEffectIsNoOpAndDoesNotThrow() {
        val service = JvmAudioServiceImpl()
        AudioService.SoundEffect.entries.forEach { effect ->
            service.playEffect(effect, rate = 1.25f)
        }
    }

    @Test
    fun musicControlsAreNoOpAndDoNotThrow() {
        val service = JvmAudioServiceImpl()
        service.startMusic()
        service.stopMusic()
    }
}
