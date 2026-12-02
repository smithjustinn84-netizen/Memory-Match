package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.services.GameFactory
import kotlinx.collections.immutable.persistentListOf
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GameReducerTest {
    private fun game(
        pairs: Int = 4,
        mode: GameMode = GameMode.TIME_ATTACK,
    ) = GameFactory.createInitialState(pairs, mode = mode, random = Random(SEED))

    private fun MemoryGameState.pairIds(): List<Pair<Int, Int>> =
        cards
            .groupBy { it.suit to it.rank }
            .values
            .map { it[0].id to it[1].id }

    /** Applies [actions] in order and returns the last transition. */
    private fun GameSnapshot.reduce(vararg actions: GameAction): GameTransition {
        var transition = GameTransition(this)
        for (action in actions) transition = GameReducer.reduce(transition.snapshot, action, Random(SEED))
        return transition
    }

    private fun MemoryGameState.faceUpUnmatched() = cards.count { it.isFaceUp && !it.isMatched }

    @Test
    fun `negative time is rejected`() {
        assertFailsWith<IllegalArgumentException> { GameSnapshot(game(), -1) }
    }

    @Test
    fun `time attack tick counts down`() {
        val t = GameSnapshot(game(), 10).reduce(GameAction.Tick)
        assertEquals(9, t.snapshot.timeSeconds)
        assertEquals(listOf<GameEffect>(GameEffect.TimerUpdate(9)), t.effects)
    }

    @Test
    fun `time attack tick warns when time is low`() {
        val t = GameSnapshot(game(), 6).reduce(GameAction.Tick)
        assertEquals(listOf(GameEffect.TimerUpdate(5), GameEffect.VibrateTick), t.effects)
    }

    @Test
    fun `last tick ends the game and stops the clock`() {
        val t = GameSnapshot(game().copy(score = 100), 1).reduce(GameAction.Tick)
        assertTrue(t.snapshot.game.isGameOver)
        assertEquals(0, t.snapshot.game.score)
        assertEquals(GameCommand.StopTimer, t.commands.single())
        assertEquals(
            listOf(GameEffect.TimerUpdate(0), GameEffect.VibrateWarning, GameEffect.PlayLoseSound, GameEffect.GameOver),
            t.effects,
        )
    }

    @Test
    fun `daily challenge tick counts up`() {
        val t = GameSnapshot(game(mode = GameMode.DAILY_CHALLENGE), 7).reduce(GameAction.Tick)
        assertEquals(8, t.snapshot.timeSeconds)
    }

    @Test
    fun `start game only starts the clock`() {
        val start = GameSnapshot(game(), 30)
        val t = start.reduce(GameAction.StartGame)
        assertEquals(start, t.snapshot)
        assertEquals(GameCommand.StartTimer, t.commands.single())
    }

    @Test
    fun `actions after game over are ignored`() {
        val over = GameSnapshot(game().copy(isGameOver = true), 5)
        val actions = listOf(GameAction.Tick, GameAction.AddTime(10), GameAction.FlipCard(0), GameAction.DoubleDown)
        for (action in actions) {
            val t = over.reduce(action)
            assertSame(over, t.snapshot, "$action changed a finished game")
            assertTrue(t.effects.isEmpty() && t.commands.isEmpty())
        }
    }

    @Test
    fun `mismatch schedules its reset, with the blackout mutator halving the delay`() {
        val state = game()
        val (a, b) = state.pairIds()
        val mismatch = arrayOf(GameAction.FlipCard(a.first), GameAction.FlipCard(b.first))

        val normal = GameSnapshot(state, 30).reduce(*mismatch)
        assertEquals(GameCommand.ScheduleMismatchReset(GameReducer.MISMATCH_DELAY_MS), normal.commands.single())

        val blackout = state.copy(activeMutators = setOf(DailyChallengeMutator.BLACKOUT))
        val fast = GameSnapshot(blackout, 30).reduce(*mismatch)
        assertEquals(GameCommand.ScheduleMismatchReset(GameReducer.MISMATCH_DELAY_MS / 2), fast.commands.single())
    }

    @Test
    fun `double down reveals the cards in the same transition and schedules the scan end`() {
        val base = game()
        val state = base.copy(comboMultiplier = base.config.heatModeThreshold)
        val t = GameSnapshot(state, 30).reduce(GameAction.DoubleDown)

        assertTrue(t.snapshot.game.isDoubleDownActive)
        assertEquals(state.cards.size, t.snapshot.game.faceUpUnmatched())
        assertEquals(listOf<GameEffect>(GameEffect.VibrateHeat), t.effects)
        val scanEnd = GameCommand.ScheduleScanEnd(t.snapshot.scanId, GameReducer.DOUBLE_DOWN_SCAN_DURATION_MS)
        assertEquals(scanEnd, t.commands.single())
    }

    @Test
    fun `an ineligible double down does nothing`() {
        val start = GameSnapshot(game(), 30)
        val t = start.reduce(GameAction.DoubleDown)
        assertSame(start, t.snapshot)
        assertTrue(t.effects.isEmpty() && t.commands.isEmpty())
    }

    @Test
    fun `a stale scan end is ignored and the latest one hides the cards`() {
        val first = GameSnapshot(game(), 30).reduce(GameAction.ScanCards(1000))
        val firstId = first.snapshot.scanId
        val second = first.snapshot.reduce(GameAction.ScanCards(1000))
        val secondId = second.snapshot.scanId

        val stale = second.snapshot.reduce(GameAction.EndScan(firstId))
        assertSame(second.snapshot, stale.snapshot)

        val ended = second.snapshot.reduce(GameAction.EndScan(secondId))
        assertEquals(0, ended.snapshot.game.faceUpUnmatched())
        assertFalse(ended.snapshot.isScanning)

        // A repeat of the same end does nothing.
        assertSame(ended.snapshot, ended.snapshot.reduce(GameAction.EndScan(secondId)).snapshot)
    }

    @Test
    fun `a scan still ends after the game is over`() {
        val scanning = GameSnapshot(game(), 30).reduce(GameAction.ScanCards(1000)).snapshot
        val over = scanning.copy(game = scanning.game.copy(isGameOver = true))
        val ended = over.reduce(GameAction.EndScan(over.scanId))
        assertEquals(0, ended.snapshot.game.faceUpUnmatched())
    }

    @Test
    fun `mismatch penalty clamps the clock at zero`() {
        val state = game()
        val (a, b) = state.pairIds()
        val t =
            GameSnapshot(state, 1)
                .reduce(GameAction.FlipCard(a.first), GameAction.FlipCard(b.first), GameAction.ProcessMismatch)
        assertEquals(0, t.snapshot.timeSeconds)
        assertTrue(t.effects.contains(GameEffect.TimerUpdate(0)))
        assertTrue(t.snapshot.game.isGameOver)
    }

    @Test
    fun `the same seed replays the same game`() {
        // Mirage swaps cards at random every fifth move, and match comments are picked at random.
        val state = game(pairs = 6).copy(activeMutators = setOf(DailyChallengeMutator.MIRAGE))
        val flips = state.pairIds().flatMap { listOf(it.first, it.second) }
        val actions = flips.map { GameAction.FlipCard(it) }.toTypedArray()

        val first = GameSnapshot(state, 0).reduce(*actions)
        val second = GameSnapshot(state, 0).reduce(*actions)
        assertEquals(first, second)
    }

    @Test
    fun `initialize clears stale match highlights`() {
        val state = game().copy(lastMatchedIds = persistentListOf(1, 2))
        val t = GameReducer.initialize(GameSnapshot(state, 30), isResumed = true)
        assertTrue(
            t.snapshot.game.lastMatchedIds
                .isEmpty(),
        )
    }

    @Test
    fun `clear comment removes the dealer comment`() {
        val state = game()
        val (a, _) = state.pairIds()
        val matched = GameSnapshot(state, 30).reduce(GameAction.FlipCard(a.first), GameAction.FlipCard(a.second))
        assertNotNull(matched.snapshot.game.matchComment)
        assertNull(
            matched.snapshot
                .reduce(GameAction.ClearComment)
                .snapshot.game.matchComment,
        )
    }

    private companion object {
        const val SEED = 7L
    }
}
