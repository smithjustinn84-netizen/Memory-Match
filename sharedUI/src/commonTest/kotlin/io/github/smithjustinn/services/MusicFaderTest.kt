package io.github.smithjustinn.services

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MusicFaderTest {
    private class FakeTrack(
        val mood: AudioService.MusicMood,
    ) : MusicTrack {
        var playing = false
        var released = false
        var level = -1f
        var playbackRate = 1f

        override fun play() {
            playing = true
        }

        override fun setVolume(volume: Float) {
            level = volume
        }

        override fun setRate(rate: Float) {
            playbackRate = rate
        }

        override fun release() {
            released = true
            playing = false
        }
    }

    private class Harness(
        scope: TestScope,
    ) {
        val tracks = mutableListOf<FakeTrack>()
        val fader = MusicFader(scope) { mood -> FakeTrack(mood).also { tracks += it } }
    }

    @Test
    fun fadeInEndsAtTargetVolume() =
        runTest {
            val h = Harness(this)
            h.fader.targetVolume = 0.8f
            h.fader.setPlaying(true)
            advanceTimeBy(MusicFader.DEFAULT_FADE_IN_MS / 2)
            val track = h.tracks.single()
            assertTrue(track.playing)
            assertTrue(track.level in 0.1f..0.7f, "mid-fade volume was ${track.level}")

            advanceUntilIdle()
            assertEquals(0.8f, track.level)
        }

    @Test
    fun stopFadesOutThenReleases() =
        runTest {
            val h = Harness(this)
            h.fader.setPlaying(true)
            advanceUntilIdle()
            h.fader.setPlaying(false)
            advanceTimeBy(MusicFader.DEFAULT_FADE_OUT_MS / 2)
            val track = h.tracks.single()
            assertFalse(track.released, "released before the fade finished")

            advanceUntilIdle()
            assertTrue(track.released)
        }

    @Test
    fun startDuringFadeOutKeepsTheSameTrackPlaying() =
        runTest {
            val h = Harness(this)
            h.fader.setPlaying(true)
            advanceUntilIdle()
            h.fader.setPlaying(false)
            advanceTimeBy(MusicFader.DEFAULT_FADE_OUT_MS / 2)
            h.fader.setPlaying(true)
            advanceUntilIdle()

            val track = h.tracks.single()
            assertFalse(track.released)
            assertTrue(track.playing)
            assertEquals(1f, track.level)
        }

    @Test
    fun stopBeforeTheTrackIsBuiltStillReleasesIt() =
        runTest {
            val h = Harness(this)
            h.fader.setPlaying(true)
            h.fader.setPlaying(false)
            advanceUntilIdle()

            assertTrue(h.tracks.all { it.released })
        }

    @Test
    fun volumeChangeAppliesImmediatelyOnceFadedIn() =
        runTest {
            val h = Harness(this)
            h.fader.setPlaying(true)
            advanceUntilIdle()
            h.fader.targetVolume = 0.3f
            assertEquals(0.3f, h.tracks.single().level)
        }

    @Test
    fun moodChangeCrossfadesAndReleasesPreviousTrack() =
        runTest {
            val h = Harness(this)
            h.fader.targetVolume = 0.8f
            h.fader.setPlaying(true)
            advanceUntilIdle()

            h.fader.setMood(AudioService.MusicMood.HEAT)
            advanceTimeBy(MusicFader.DEFAULT_CROSSFADE_MS / 2)
            assertEquals(2, h.tracks.size)
            val calm = h.tracks[0]
            val heat = h.tracks[1]
            assertEquals(AudioService.MusicMood.CALM, calm.mood)
            assertEquals(AudioService.MusicMood.HEAT, heat.mood)
            assertFalse(calm.released, "calm track released before crossfade finished")
            assertTrue(heat.playing)
            assertTrue(heat.level in 0.2f..0.79f, "mid-crossfade heat level was ${heat.level}")

            advanceUntilIdle()
            assertTrue(calm.released)
            assertFalse(heat.released)
            assertEquals(0.8f, heat.level)
        }

    @Test
    fun stopDuringCrossfadeReleasesBothTracks() =
        runTest {
            val h = Harness(this)
            h.fader.setPlaying(true)
            advanceUntilIdle()
            h.fader.setMood(AudioService.MusicMood.HEAT)
            advanceTimeBy(MusicFader.DEFAULT_CROSSFADE_MS / 2)

            h.fader.setPlaying(false)
            advanceUntilIdle()
            assertEquals(2, h.tracks.size)
            assertTrue(h.tracks.all { it.released })
        }

    @Test
    fun urgentTempoRampsSmoothlyAndCarriesAcrossMoodCrossfade() =
        runTest {
            val h = Harness(this)
            h.fader.setPlaying(true)
            advanceUntilIdle()

            h.fader.setUrgent(true)
            advanceUntilIdle()
            assertEquals(MusicFader.URGENT_RATE, h.tracks.single().playbackRate)

            h.fader.setMood(AudioService.MusicMood.HEAT)
            advanceUntilIdle()
            assertEquals(MusicFader.URGENT_RATE, h.tracks.last().playbackRate)

            h.fader.setUrgent(false)
            advanceUntilIdle()
            assertEquals(MusicFader.NORMAL_RATE, h.tracks.last().playbackRate)
        }

    @Test
    fun duckTemporarilyLowersVolumeAndRecovers() =
        runTest {
            val h = Harness(this)
            h.fader.targetVolume = 1f
            h.fader.setPlaying(true)
            advanceUntilIdle()

            h.fader.duck()
            advanceTimeBy(MusicFader.DUCK_ATTACK_MS + MusicFader.DUCK_HOLD_MS / 2)
            assertEquals(MusicFader.DUCK_LEVEL, h.tracks.single().level)

            advanceUntilIdle()
            assertEquals(1f, h.tracks.single().level)
        }

    @Test
    fun loungeCrossfadesThroughGameMoodsAndBackToLounge() =
        runTest {
            val h = Harness(this)
            h.fader.setMood(AudioService.MusicMood.LOUNGE)
            h.fader.setPlaying(true)
            advanceUntilIdle()
            assertEquals(AudioService.MusicMood.LOUNGE, h.tracks.single().mood)

            h.fader.setMood(AudioService.MusicMood.CALM)
            advanceUntilIdle()
            h.fader.setMood(AudioService.MusicMood.HEAT)
            advanceUntilIdle()
            h.fader.setMood(AudioService.MusicMood.LOUNGE)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    AudioService.MusicMood.LOUNGE,
                    AudioService.MusicMood.CALM,
                    AudioService.MusicMood.HEAT,
                    AudioService.MusicMood.LOUNGE,
                ),
                h.tracks.map { it.mood },
            )
            assertTrue(h.tracks.dropLast(1).all { it.released })
            assertFalse(h.tracks.last().released)
            assertEquals(1f, h.tracks.last().level)
        }
}
