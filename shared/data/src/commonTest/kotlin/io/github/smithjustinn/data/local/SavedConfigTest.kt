package io.github.smithjustinn.data.local

import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.models.ScoringConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedConfigTest {
    private val converters = Converters()

    @Test
    fun `a save from before the tunable payouts loads with their defaults`() {
        val old = """{"pairCount":8,"score":120,"config":{"baseMatchPoints":100,"moveBonusMultiplier":10000}}"""
        val loaded = converters.toGameState(old)
        assertEquals(MemoryGameState(pairCount = 8, score = 120), loaded)
    }

    @Test
    fun `tuned payouts survive a save`() {
        val tuned = ScoringConfig(pointsPerChip = 50, payoutMultipliers = mapOf(DifficultyType.SHARK to 2.0))
        val state = MemoryGameState(config = tuned)
        assertEquals(state, converters.toGameState(converters.fromGameState(state)))
    }
}
