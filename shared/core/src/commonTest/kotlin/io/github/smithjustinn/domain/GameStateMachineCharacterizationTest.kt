@file:Suppress("MaxLineLength") // Expected traces are one line per step, kept whole so diffs read clearly.

package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.domain.services.GameFactory
import io.github.smithjustinn.test.BaseLogicTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Records what the running machine does for whole scripted sequences: every effect in order,
 * the key state fields and the last saved time. These pin behaviour across the move to a pure reducer.
 * Mirage and match comments are random, so they are left out.
 *
 * Recorded on the machine before the pure-reducer refactor, with deliberate changes since:
 * saves record the time after the change instead of before it (`lastSave`), and a mismatch
 * penalty that runs out the clock reports 0 seconds instead of a negative number. Winning scores and
 * chips use the balance numbers adopted in December 2026.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameStateMachineCharacterizationTest : BaseLogicTest() {
    private class Harness(
        val machine: GameStateMachine,
        val effects: MutableList<GameEffect>,
        val saves: MutableList<Long>,
    ) {
        fun trace(label: String): String {
            val s = machine.state.value
            val line =
                "$label: moves=${s.moves} score=${s.score} pot=${s.currentPot} combo=${s.comboMultiplier} " +
                    "over=${s.isGameOver} won=${s.isGameWon} busted=${s.isBusted} dd=${s.isDoubleDownActive} " +
                    "shield=${s.isHeatShieldAvailable} up=${s.cards.count { it.isFaceUp && !it.isMatched }} " +
                    "err=${s.cards.count { it.isError }} matched=${s.cards.count { it.isMatched }} " +
                    "lastSave=${saves.lastOrNull()} effects=${effects.map(::describe)}"
            effects.clear()
            return line
        }
    }

    private fun TestScope.harness(
        state: MemoryGameState,
        time: Long,
        scope: CoroutineScope = backgroundScope,
    ): Harness {
        val effects = mutableListOf<GameEffect>()
        val saves = mutableListOf<Long>()
        val machine =
            GameStateMachine(
                scope = scope,
                dispatchers = testDispatchers,
                initialState = state,
                initialTimeSeconds = time,
                onSaveState = { _, t -> saves += t },
                isResumed = false,
            )
        backgroundScope.launch { machine.effects.collect { effects += it } }
        runCurrent()
        return Harness(machine, effects, saves)
    }

    private fun game(
        pairs: Int,
        mode: GameMode = GameMode.TIME_ATTACK,
    ) = GameFactory.createInitialState(pairs, mode = mode, random = Random(SEED))

    /** Ids of the two cards of each pair, in deck order. */
    private fun MemoryGameState.pairIds(): List<Pair<Int, Int>> =
        cards
            .groupBy { it.suit to it.rank }
            .values
            .map { it[0].id to it[1].id }

    @Test
    fun `match then mismatch in time attack`() =
        runTest {
            val state = game(3)
            val (a, b) = state.pairIds()
            val h = harness(state, 30L)
            val out = mutableListOf(h.trace("init"))

            h.machine.dispatch(GameAction.FlipCard(a.first))
            runCurrent()
            out += h.trace("flip1")
            h.machine.dispatch(GameAction.FlipCard(a.second))
            runCurrent()
            out += h.trace("match")
            h.machine.dispatch(GameAction.FlipCard(b.first))
            h.machine.dispatch(GameAction.FlipCard(state.pairIds()[2].first))
            runCurrent()
            out += h.trace("mismatch")
            advanceTimeBy(GameStateMachine.MISMATCH_DELAY_MS + 10)
            runCurrent()
            out += h.trace("reset")

            assertEquals(EXPECTED_MATCH_MISMATCH, out.joinToString("\n"))
        }

    @Test
    fun `mismatch in daily challenge has no time penalty and ticks count up`() =
        runTest {
            val state = game(3, GameMode.DAILY_CHALLENGE)
            val (a, b) = state.pairIds()
            val h = harness(state, 0L)
            val out = mutableListOf(h.trace("init"))

            h.machine.dispatch(GameAction.StartGame)
            advanceTimeBy(2_010)
            runCurrent()
            out += h.trace("ticks")
            h.machine.dispatch(GameAction.FlipCard(a.first))
            h.machine.dispatch(GameAction.FlipCard(b.first))
            runCurrent()
            out += h.trace("mismatch")
            advanceTimeBy(GameStateMachine.MISMATCH_DELAY_MS + 10)
            runCurrent()
            out += h.trace("reset")
            h.machine.stopTimer()

            assertEquals(EXPECTED_DAILY, out.joinToString("\n"))
        }

    @Test
    fun `winning the game`() =
        runTest {
            val state = game(2)
            val (a, b) = state.pairIds()
            val h = harness(state, 20L)
            val out = mutableListOf(h.trace("init"))

            for (id in listOf(a.first, a.second, b.first, b.second)) h.machine.dispatch(GameAction.FlipCard(id))
            runCurrent()
            out += h.trace("won")
            val won = h.machine.state.value
            out += "breakdown=${won.scoreBreakdown}"

            assertEquals(EXPECTED_WIN, out.joinToString("\n"))
        }

    @Test
    fun `running out of time`() =
        runTest {
            val h = harness(game(3), 2L)
            h.machine.dispatch(GameAction.StartGame)
            advanceTimeBy(3_010)
            runCurrent()
            val out = h.trace("timeout")

            assertEquals(EXPECTED_TIMEOUT, out)
        }

    @Test
    fun `mismatch penalty that runs out the clock`() =
        runTest {
            val state = game(3)
            val (a, b) = state.pairIds()
            val h = harness(state, 1L)
            h.machine.dispatch(GameAction.FlipCard(a.first))
            h.machine.dispatch(GameAction.FlipCard(b.first))
            runCurrent()
            h.trace("mismatch")
            advanceTimeBy(GameStateMachine.MISMATCH_DELAY_MS + 10)
            runCurrent()
            val out = h.trace("penalty")

            assertEquals(EXPECTED_PENALTY_TIMEOUT, out)
        }

    @Test
    fun `double down scans then busts on mismatch`() =
        runTest {
            val base = game(4)
            val state = base.copy(comboMultiplier = base.config.heatModeThreshold)
            val (a, b) = state.pairIds()
            val h = harness(state, 30L)
            val out = mutableListOf(h.trace("init"))

            h.machine.dispatch(GameAction.DoubleDown)
            runCurrent()
            out += h.trace("scan")
            advanceTimeBy(2_010)
            runCurrent()
            out += h.trace("scanEnd")
            h.machine.dispatch(GameAction.FlipCard(a.first))
            h.machine.dispatch(GameAction.FlipCard(b.first))
            runCurrent()
            out += h.trace("bust")
            advanceTimeBy(GameStateMachine.MISMATCH_DELAY_MS + 10)
            runCurrent()
            out += h.trace("after")

            assertEquals(EXPECTED_DOUBLE_DOWN, out.joinToString("\n"))
        }

    @Test
    fun `double down win doubles the score`() =
        runTest {
            val base = game(3)
            val state = base.copy(comboMultiplier = base.config.heatModeThreshold)
            val h = harness(state, 30L)
            h.machine.dispatch(GameAction.DoubleDown)
            advanceTimeBy(2_010)
            runCurrent()
            h.trace("ready")
            for ((x, y) in state.pairIds()) {
                h.machine.dispatch(GameAction.FlipCard(x))
                h.machine.dispatch(GameAction.FlipCard(y))
            }
            runCurrent()
            val out = h.trace("won") + "\nbreakdown=${h.machine.state.value.scoreBreakdown}"

            assertEquals(EXPECTED_DOUBLE_DOWN_WIN, out)
        }

    @Test
    fun `heat shield absorbs a mismatch`() =
        runTest {
            val state = game(3).copy(isHeatShieldAvailable = true, comboMultiplier = 2)
            val (a, b) = state.pairIds()
            val h = harness(state, 30L)
            h.machine.dispatch(GameAction.FlipCard(a.first))
            h.machine.dispatch(GameAction.FlipCard(b.first))
            runCurrent()
            val out = mutableListOf(h.trace("shield"))
            advanceTimeBy(GameStateMachine.MISMATCH_DELAY_MS + 10)
            runCurrent()
            out += h.trace("reset")

            assertEquals(EXPECTED_SHIELD, out.joinToString("\n"))
        }

    @Test
    fun `add time and actions after game over`() =
        runTest {
            val state = game(3)
            val (a, _) = state.pairIds()
            val h = harness(state, 10L)
            h.machine.dispatch(GameAction.AddTime(15))
            runCurrent()
            val out = mutableListOf(h.trace("addTime"))
            h.machine.dispatch(GameAction.AddTime(-100))
            runCurrent()
            out += h.trace("addNegative")
            h.machine.dispatch(GameAction.StartGame)
            advanceTimeBy(1_010)
            runCurrent()
            out += h.trace("over")
            h.machine.dispatch(GameAction.FlipCard(a.first))
            h.machine.dispatch(GameAction.AddTime(5))
            runCurrent()
            out += h.trace("ignored")

            assertEquals(EXPECTED_AFTER_OVER, out.joinToString("\n"))
        }

    private companion object {
        const val SEED = 42L
        const val EXPECTED_MATCH_MISMATCH =
            "init: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=30 effects=[]\n" +
                "flip1: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=1 err=0 matched=0 lastSave=30 effects=[PlayFlipSound]\n" +
                "match: moves=1 score=0 pot=100 combo=1 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=2 lastSave=33 effects=[PlayFlipSound, VibrateMatch, PlayMatchSound(combo=1), TimerUpdate(seconds=33), TimeGain(amount=3)]\n" +
                "mismatch: moves=2 score=0 pot=75 combo=0 over=false won=false busted=false dd=false shield=false up=2 err=2 matched=2 lastSave=33 effects=[PlayFlipSound, PlayFlipSound, PlayMismatch, VibrateMismatch]\n" +
                "reset: moves=2 score=0 pot=75 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=2 lastSave=33 effects=[TimerUpdate(seconds=31), TimeLoss(amount=2)]"
        const val EXPECTED_DAILY =
            "init: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=0 effects=[]\n" +
                "ticks: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=1 effects=[TimerUpdate(seconds=1), TimerUpdate(seconds=2)]\n" +
                "mismatch: moves=1 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=2 err=2 matched=0 lastSave=2 effects=[PlayFlipSound, PlayFlipSound, PlayMismatch, VibrateMismatch]\n" +
                "reset: moves=1 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=2 effects=[TimerUpdate(seconds=3)]"
        const val EXPECTED_WIN =
            "init: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=20 effects=[]\n" +
                "won: moves=2 score=5890 pot=0 combo=2 over=true won=true busted=false dd=false shield=false up=0 err=0 matched=4 lastSave=23 effects=[PlayFlipSound, PlayFlipSound, VibrateMatch, PlayMatchSound(combo=1), TimerUpdate(seconds=23), TimeGain(amount=3), PlayFlipSound, PlayFlipSound, VibrateMatch, PlayMatchSound(combo=2), EarnCurrency(amount=73), PlayWinSound, VibrateMatch, GameWon(score=5890)]\n" +
                "breakdown=ScoreBreakdown(basePoints=200, comboBonus=50, doubleDownBonus=0, timeBonus=1840, moveBonus=3800, dailyChallengeBonus=0, totalScore=5890, earnedCurrency=73)"
        const val EXPECTED_TIMEOUT = "timeout: moves=0 score=0 pot=0 combo=0 over=true won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=0 effects=[TimerUpdate(seconds=1), VibrateTick, TimerUpdate(seconds=0), VibrateWarning, PlayLoseSound, GameOver]"
        const val EXPECTED_PENALTY_TIMEOUT = "penalty: moves=1 score=0 pot=0 combo=0 over=true won=false busted=false dd=false shield=false up=2 err=2 matched=0 lastSave=0 effects=[TimerUpdate(seconds=0), TimeLoss(amount=2), VibrateWarning, PlayLoseSound, GameOver]"
        const val EXPECTED_DOUBLE_DOWN =
            "init: moves=0 score=0 pot=0 combo=3 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=30 effects=[]\n" +
                "scan: moves=0 score=0 pot=0 combo=3 over=false won=false busted=false dd=true shield=false up=8 err=0 matched=0 lastSave=30 effects=[VibrateHeat]\n" +
                "scanEnd: moves=0 score=0 pot=0 combo=3 over=false won=false busted=false dd=true shield=false up=0 err=0 matched=0 lastSave=30 effects=[]\n" +
                "bust: moves=0 score=0 pot=0 combo=3 over=true won=false busted=true dd=false shield=false up=2 err=2 matched=0 lastSave=30 effects=[PlayFlipSound, PlayFlipSound, PlayLoseSound, GameOver]\n" +
                "after: moves=0 score=0 pot=0 combo=3 over=true won=false busted=true dd=false shield=false up=2 err=2 matched=0 lastSave=30 effects=[]"
        const val EXPECTED_DOUBLE_DOWN_WIN =
            "won: moves=3 score=13400 pot=0 combo=6 over=true won=true busted=false dd=false shield=false up=0 err=0 matched=6 lastSave=50 effects=[PlayFlipSound, PlayFlipSound, VibrateMatch, PlayMatchSound(combo=4), VibrateHeat, TimerUpdate(seconds=39), TimeGain(amount=9), PlayFlipSound, PlayFlipSound, VibrateMatch, PlayMatchSound(combo=5), VibrateHeat, TimerUpdate(seconds=50), TimeGain(amount=11), PlayFlipSound, PlayFlipSound, VibrateMatch, PlayMatchSound(combo=6), EarnCurrency(amount=167), PlayWinSound, VibrateMatch, GameWon(score=13400)]\n" +
                "breakdown=ScoreBreakdown(basePoints=300, comboBonus=2500, doubleDownBonus=2800, timeBonus=4000, moveBonus=3800, dailyChallengeBonus=0, totalScore=13400, earnedCurrency=167)"
        const val EXPECTED_SHIELD =
            "shield: moves=1 score=0 pot=0 combo=2 over=false won=false busted=false dd=false shield=false up=2 err=2 matched=0 lastSave=30 effects=[PlayFlipSound, PlayFlipSound, HeatShieldUsed]\n" +
                "reset: moves=1 score=0 pot=0 combo=2 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=30 effects=[TimerUpdate(seconds=28), TimeLoss(amount=2)]"
        const val EXPECTED_AFTER_OVER =
            "addTime: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=10 effects=[TimerUpdate(seconds=25)]\n" +
                "addNegative: moves=0 score=0 pot=0 combo=0 over=false won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=10 effects=[TimerUpdate(seconds=0)]\n" +
                "over: moves=0 score=0 pot=0 combo=0 over=true won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=0 effects=[TimerUpdate(seconds=0), VibrateWarning, PlayLoseSound, GameOver]\n" +
                "ignored: moves=0 score=0 pot=0 combo=0 over=true won=false busted=false dd=false shield=false up=0 err=0 matched=0 lastSave=0 effects=[]"
    }
}

/** GameWon carries a random dealer comment, so only its score is recorded. */
private fun describe(effect: GameEffect): String = if (effect is GameEffect.GameWon) "GameWon(score=${effect.finalState.score})" else effect.toString()
