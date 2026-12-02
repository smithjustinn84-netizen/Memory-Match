package io.github.smithjustinn.domain.balance

import io.github.smithjustinn.domain.GameAction
import io.github.smithjustinn.domain.GameEffect
import io.github.smithjustinn.domain.GameStateMachine
import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.services.GameFactory
import io.github.smithjustinn.test.BaseLogicTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BalanceSimulationTest : BaseLogicTest() {
    /** The same timed script through the real machine and the simulated host must come out identical. */
    private fun assertMatchesRealMachine(
        initial: MemoryGameState,
        time: Long,
        script: List<Pair<Long, GameAction>>,
        expectWin: Boolean = false,
    ) = runTest {
        val effects = mutableListOf<GameEffect>()
        var savedTime = -1L
        val machine =
            GameStateMachine(
                scope = backgroundScope,
                dispatchers = testDispatchers,
                initialState = initial,
                initialTimeSeconds = time,
                onSaveState = { _, t -> savedTime = t },
                random = Random(SEED),
            )
        backgroundScope.launch { machine.effects.collect { effects += it } }
        runCurrent()
        val simulated = SimulatedGame(initial, time, Random(SEED))

        for ((wait, action) in script) {
            advanceTimeBy(wait)
            runCurrent()
            machine.dispatch(action)
            runCurrent()
            simulated.advanceBy(wait)
            simulated.dispatch(action)
            assertEquals(machine.state.value, simulated.game, "after $action at ${simulated.now}ms")
        }
        machine.flush()
        machine.stopTimer()
        assertEquals(effects.toList(), simulated.effects.toList())
        assertEquals(savedTime, simulated.snapshot.timeSeconds)
        assertEquals(expectWin, simulated.game.isGameWon)
    }

    private fun game(
        pairs: Int,
        mode: GameMode = GameMode.TIME_ATTACK,
    ) = GameFactory.createInitialState(pairs, mode = mode, random = Random(SEED))

    /** Random flips at uneven times, with Double Down tried along the way; long enough to end most games. */
    private fun randomScript(
        state: MemoryGameState,
        seed: Int,
    ): List<Pair<Long, GameAction>> {
        val random = Random(seed)
        return listOf(0L to GameAction.StartGame) +
            List(SCRIPT_LENGTH) {
                val flip = GameAction.FlipCard(random.nextInt(state.cards.size))
                val action = if (it % 9 == 8) GameAction.DoubleDown else flip
                random.nextLong(100, 1300) to action
            }
    }

    @Test
    fun `host matches the real machine in time attack`() {
        val state = game(6).copy(comboMultiplier = 3, isHeatShieldAvailable = true)
        assertMatchesRealMachine(state, 60L, randomScript(state, 1))
    }

    @Test
    fun `host matches the real machine in a daily challenge with both mutators`() {
        val state = game(8, GameMode.DAILY_CHALLENGE).copy(activeMutators = DailyChallengeMutator.entries.toSet())
        assertMatchesRealMachine(state, 0L, randomScript(state, 2))
    }

    @Test
    fun `host matches the real machine when a game is won after a double down`() {
        val state = game(5).copy(comboMultiplier = 3)
        val flips =
            state.cards
                .groupBy { it.suit to it.rank }
                .values
                .flatten()
                .map { 450L to GameAction.FlipCard(it.id) }
        val script = listOf(0L to GameAction.StartGame, 300L to GameAction.DoubleDown, 2100L to GameAction.ClearComment)
        assertMatchesRealMachine(state, 30L, script + flips, expectWin = true)
    }

    @Test
    fun `a perfect player nearly always wins and a random one rarely does`() {
        fun winRate(skill: Skill): Double {
            val profile = PlayerProfile(skill, secondsPerFlip = 1.0)
            return (1..200).count { seed -> play(profile, seed).won } / 200.0
        }

        assertTrue(winRate(Skill.PERFECT) > 0.95)
        assertTrue(winRate(Skill.RANDOM) < 0.05)
    }

    @Test
    fun `the same seed gives the same result`() {
        val profile = PlayerProfile(Skill.AVERAGE, 1.0, doubleDown = DoubleDownPolicy.ALWAYS)
        assertEquals(play(profile, 5), play(profile, 5))
    }

    private fun play(
        profile: PlayerProfile,
        seed: Int,
    ): GameResult {
        val state = GameFactory.createInitialState(8, random = Random(seed))
        return SimulatedPlayer(profile, Random(seed + 1)).play(state, Random(seed + 2))
    }

    private companion object {
        const val SEED = 42L
        const val SCRIPT_LENGTH = 60
    }
}
