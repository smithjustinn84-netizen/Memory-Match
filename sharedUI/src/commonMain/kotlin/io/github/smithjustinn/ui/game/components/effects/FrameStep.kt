package io.github.smithjustinn.ui.game.components.effects

private const val NANOS_PER_STEP = 1_000_000_000f / 60f
private const val MAX_STEPS = 3f

/**
 * Turns frame times into steps of a 60th of a second, the unit the particle speeds are tuned in,
 * so particles move at the same speed on a 60 Hz and a 120 Hz screen.
 */
internal class FrameStep {
    private var lastNanos = 0L

    /** Steps since the previous call: 0 for the first frame or a repeated one, capped after a stall. */
    fun next(frameNanos: Long): Float {
        val elapsed = if (lastNanos == 0L) 0L else frameNanos - lastNanos
        if (frameNanos > lastNanos) lastNanos = frameNanos
        return (elapsed / NANOS_PER_STEP).coerceIn(0f, MAX_STEPS)
    }
}
