package io.github.smithjustinn.ui.game.components.effects

import kotlin.test.Test
import kotlin.test.assertEquals

private const val SECOND = 1_000_000_000L

class FrameStepTest {
    @Test
    fun oneSecondIsTheSameDistanceAtAnyFrameRate() {
        for (fps in listOf(30, 60, 90, 120)) {
            val step = FrameStep()
            var total = 0f
            for (frame in 0..fps) total += step.next(SECOND + frame * SECOND / fps)
            assertEquals(60f, total, 0.01f, "at $fps fps")
        }
    }

    @Test
    fun firstAndRepeatedFramesDoNotMove() {
        val step = FrameStep()
        assertEquals(0f, step.next(SECOND))
        assertEquals(0f, step.next(SECOND))
    }

    @Test
    fun aStallIsCapped() {
        val step = FrameStep()
        step.next(SECOND)
        assertEquals(3f, step.next(SECOND * 10))
    }
}
