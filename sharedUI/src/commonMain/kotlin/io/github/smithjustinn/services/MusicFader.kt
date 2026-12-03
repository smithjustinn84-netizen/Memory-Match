package io.github.smithjustinn.services

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A platform music player, as [MusicFader] drives it. */
interface MusicTrack {
    /** Starts or resumes looping playback. Safe to call while already playing. */
    fun play()

    fun setVolume(volume: Float)

    /** Adjusts playback tempo (1f = normal). Platforms that do not support rate scaling may ignore this. */
    fun setRate(rate: Float) {}

    /** Stops playback and frees the player. The track is not used again afterwards. */
    fun release()
}

/**
 * Drives adaptive background music playback: fade-in/out, equal-power mood crossfades
 * ([AudioService.MusicMood.CALM] ↔ [AudioService.MusicMood.HEAT]), smooth low-time tempo ramps,
 * and brief stinger ducking.
 *
 * Not thread-safe: call it, and run [scope], on a single thread (the main thread on mobile).
 * A start during a fade-out cancels the fade and ramps back up on the same track; tracks are
 * released only once their fade finishes.
 */
class MusicFader(
    private val scope: CoroutineScope,
    private val fadeInMs: Long = DEFAULT_FADE_IN_MS,
    private val fadeOutMs: Long = DEFAULT_FADE_OUT_MS,
    private val crossfadeMs: Long = DEFAULT_CROSSFADE_MS,
    private val createTrack: suspend (AudioService.MusicMood) -> MusicTrack?,
) {
    private var track: MusicTrack? = null
    private var outgoingTrack: MusicTrack? = null
    private var trackMood: AudioService.MusicMood? = null
    private var activeWeight = 0f
    private var outgoingWeight = 0f
    private var duckFactor = 1f
    private var currentRate = NORMAL_RATE
    private var targetRate = NORMAL_RATE
    private var fadeJob: Job? = null
    private var duckJob: Job? = null
    private var rateJob: Job? = null
    private var isPlaying = false
    private var desiredMood = AudioService.MusicMood.CALM

    /** The user's music volume; the level fades settle on. */
    var targetVolume: Float = 1f
        set(value) {
            field = value
            if (isPlaying) applyLevels()
        }

    /** Whether music should be heard. Repeating the current value does nothing. */
    fun setPlaying(playing: Boolean) {
        if (playing == isPlaying) return
        isPlaying = playing
        fadeJob?.cancel()
        fadeJob = scope.launch { if (playing) fadeIn() else fadeOut() }
    }

    /** Crossfades to [mood] if playing, or remembers it for the next [setPlaying] call. */
    fun setMood(mood: AudioService.MusicMood) {
        if (mood == desiredMood) return
        desiredMood = mood
        if (!isPlaying) return
        fadeJob?.cancel()
        fadeJob = scope.launch { crossfadeTo(mood) }
    }

    /** Smoothly shifts playback rate between normal and urgent (low-time) tempo. */
    fun setUrgent(urgent: Boolean) {
        val nextRate = if (urgent) URGENT_RATE else NORMAL_RATE
        if (nextRate == targetRate) return
        targetRate = nextRate
        rateJob?.cancel()
        rateJob =
            scope.launch {
                val from = currentRate
                stepRamp(RATE_RAMP_MS) { progress ->
                    currentRate = from + (nextRate - from) * progress
                    track?.setRate(currentRate)
                    outgoingTrack?.setRate(currentRate)
                }
            }
    }

    /** Briefly dips music volume so big stingers punch cleanly through the mix, then recovers. */
    fun duck() {
        if (!isPlaying) return
        duckJob?.cancel()
        duckJob =
            scope.launch {
                val from = duckFactor
                stepRamp(DUCK_ATTACK_MS) { progress ->
                    duckFactor = from + (DUCK_LEVEL - from) * progress
                    applyLevels()
                }
                delay(DUCK_HOLD_MS)
                val held = duckFactor
                stepRamp(DUCK_RELEASE_MS) { progress ->
                    duckFactor = held + (1f - held) * progress
                    applyLevels()
                }
            }
    }

    private suspend fun fadeIn() {
        val mood = desiredMood
        if (track != null && trackMood != mood) {
            crossfadeTo(mood)
            return
        }
        val active =
            track ?: createPreparedTrack(mood)?.also { created ->
                track = created
                trackMood = mood
                activeWeight = 0f
            }
        if (active == null) {
            isPlaying = false
        } else if (isPlaying) {
            active.setRate(currentRate)
            active.play()
            val fromActive = activeWeight
            val fromOutgoing = outgoingWeight
            stepRamp(fadeInMs) { progress ->
                activeWeight = fromActive + (1f - fromActive) * progress
                outgoingWeight = fromOutgoing * (1f - progress)
                applyLevels()
            }
            activeWeight = 1f
            releaseOutgoing()
            applyLevels()
        }
    }

    private suspend fun crossfadeTo(mood: AudioService.MusicMood) {
        if (track != null && trackMood == mood && outgoingTrack == null) {
            if (activeWeight < 1f) {
                val fromActive = activeWeight
                stepRamp(fadeInMs) { progress ->
                    activeWeight = fromActive + (1f - fromActive) * progress
                    applyLevels()
                }
            }
            return
        }
        releaseOutgoing()
        val previous = track
        val previousWeight = activeWeight
        val next = createPreparedTrack(mood) ?: return
        outgoingTrack = previous
        outgoingWeight = previousWeight
        track = next
        trackMood = mood
        activeWeight = 0f
        next.setRate(currentRate)
        next.play()

        stepRamp(crossfadeMs) { progress ->
            val angle = progress * HALF_PI
            activeWeight = sin(angle).toFloat()
            outgoingWeight = previousWeight * cos(angle).toFloat()
            applyLevels()
        }
        activeWeight = 1f
        releaseOutgoing()
        applyLevels()
    }

    private suspend fun fadeOut() {
        val fromActive = activeWeight
        val fromOutgoing = outgoingWeight
        stepRamp(fadeOutMs) { progress ->
            val remaining = 1f - progress
            activeWeight = fromActive * remaining
            outgoingWeight = fromOutgoing * remaining
            applyLevels()
        }
        track?.release()
        track = null
        trackMood = null
        activeWeight = 0f
        releaseOutgoing()
        duckJob?.cancel()
        duckFactor = 1f
    }

    private suspend fun createPreparedTrack(mood: AudioService.MusicMood): MusicTrack? =
        // NonCancellable so a stop or mood switch arriving mid-load can't leak the player.
        withContext(NonCancellable) {
            val created = createTrack(mood) ?: return@withContext null
            created.setVolume(0f)
            created.setRate(currentRate)
            if (!isPlaying || desiredMood != mood) {
                created.release()
                return@withContext null
            }
            created
        }

    private fun applyLevels() {
        val master = targetVolume * duckFactor
        track?.setVolume(activeWeight * master)
        outgoingTrack?.setVolume(outgoingWeight * master)
    }

    private fun releaseOutgoing() {
        outgoingTrack?.release()
        outgoingTrack = null
        outgoingWeight = 0f
    }

    companion object {
        const val DEFAULT_FADE_IN_MS = 600L
        const val DEFAULT_FADE_OUT_MS = 400L
        const val DEFAULT_CROSSFADE_MS = 800L
        const val NORMAL_RATE = 1f
        const val URGENT_RATE = 1.08f
        const val DUCK_LEVEL = 0.60f
        const val DUCK_ATTACK_MS = 96L
        const val DUCK_HOLD_MS = 520L
        const val DUCK_RELEASE_MS = 352L
        const val RATE_RAMP_MS = 448L
        private const val STEP_MS = 16L
        private const val HALF_PI = PI / 2.0

        private suspend inline fun stepRamp(
            durationMs: Long,
            onStep: (progress: Float) -> Unit,
        ) {
            val steps = (durationMs / STEP_MS).coerceAtLeast(1)
            for (i in 1..steps) {
                delay(STEP_MS)
                onStep(i.toFloat() / steps)
            }
        }
    }
}
