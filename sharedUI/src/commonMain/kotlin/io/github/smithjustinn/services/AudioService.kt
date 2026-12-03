package io.github.smithjustinn.services

import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.audio_click
import io.github.smithjustinn.resources.audio_deal
import io.github.smithjustinn.resources.audio_flip
import io.github.smithjustinn.resources.audio_heat_off
import io.github.smithjustinn.resources.audio_heat_on
import io.github.smithjustinn.resources.audio_highscore
import io.github.smithjustinn.resources.audio_lose
import io.github.smithjustinn.resources.audio_match
import io.github.smithjustinn.resources.audio_mismatch
import io.github.smithjustinn.resources.audio_music
import io.github.smithjustinn.resources.audio_music_heat
import io.github.smithjustinn.resources.audio_music_lounge
import io.github.smithjustinn.resources.audio_nuts
import io.github.smithjustinn.resources.audio_plink
import io.github.smithjustinn.resources.audio_win
import org.jetbrains.compose.resources.StringResource

interface AudioService {
    /**
     * Plays [effect]. [rate] scales playback speed and pitch together (1 = as recorded);
     * platforms clamp it to what they support (0.5 to 2).
     */
    fun playEffect(
        effect: SoundEffect,
        rate: Float = 1f,
    )

    fun startMusic()

    fun stopMusic()

    /** Crossfades the background soundtrack to match the current game mood. */
    fun setMusicMood(mood: MusicMood) {}

    /** Smoothly shifts background music tempo when time is running low. */
    fun setMusicUrgent(urgent: Boolean) {}

    /** Temporarily suspends music while the app is backgrounded without dropping the active music request. */
    var isMusicSuspended: Boolean
        get() = false
        set(_) {}

    enum class MusicMood {
        LOUNGE,
        CALM,
        HEAT,
    }

    enum class SoundEffect {
        FLIP,
        MATCH,
        MISMATCH,
        THE_NUTS,
        WIN,
        LOSE,
        HIGH_SCORE,
        CLICK,
        DEAL,
        PLINK,
        HEAT_ON,
        HEAT_OFF,
    }

    companion object {
        fun SoundEffect.toResource(): StringResource =
            when (this) {
                SoundEffect.FLIP -> Res.string.audio_flip
                SoundEffect.MATCH -> Res.string.audio_match
                SoundEffect.MISMATCH -> Res.string.audio_mismatch
                SoundEffect.THE_NUTS -> Res.string.audio_nuts
                SoundEffect.WIN -> Res.string.audio_win
                SoundEffect.LOSE -> Res.string.audio_lose
                SoundEffect.HIGH_SCORE -> Res.string.audio_highscore
                SoundEffect.CLICK -> Res.string.audio_click
                SoundEffect.DEAL -> Res.string.audio_deal
                SoundEffect.PLINK -> Res.string.audio_plink
                SoundEffect.HEAT_ON -> Res.string.audio_heat_on
                SoundEffect.HEAT_OFF -> Res.string.audio_heat_off
            }

        /** Stingers that briefly duck background music so big moments punch cleanly through the mix. */
        val SoundEffect.ducksMusic: Boolean
            get() =
                when (this) {
                    SoundEffect.THE_NUTS,
                    SoundEffect.HIGH_SCORE,
                    SoundEffect.HEAT_ON,
                    -> true

                    else -> false
                }

        fun MusicMood.toResource(): StringResource =
            when (this) {
                MusicMood.LOUNGE -> Res.string.audio_music_lounge
                MusicMood.CALM -> Res.string.audio_music
                MusicMood.HEAT -> Res.string.audio_music_heat
            }

        val MUSIC: StringResource = Res.string.audio_music
    }
}
