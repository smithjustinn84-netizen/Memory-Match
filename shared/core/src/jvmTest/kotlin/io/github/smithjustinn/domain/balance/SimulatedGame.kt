package io.github.smithjustinn.domain.balance

import io.github.smithjustinn.domain.GameAction
import io.github.smithjustinn.domain.GameCommand
import io.github.smithjustinn.domain.GameEffect
import io.github.smithjustinn.domain.GameReducer
import io.github.smithjustinn.domain.GameSnapshot
import io.github.smithjustinn.domain.GameTimer
import io.github.smithjustinn.domain.GameTransition
import io.github.smithjustinn.domain.models.MemoryGameState
import kotlin.random.Random

/**
 * Runs [GameReducer] on a virtual clock, as [io.github.smithjustinn.domain.GameStateMachine] runs it on a real one.
 * It holds no rules of its own: BalanceSimulationTest checks it against the real machine.
 */
class SimulatedGame(
    initialState: MemoryGameState,
    initialTimeSeconds: Long,
    private val random: Random,
) {
    private class Event(
        val at: Long,
        val order: Long,
        val action: GameAction,
    )

    private val pending = mutableListOf<Event>()
    private var nextOrder = 0L

    /** Milliseconds since the game was created. */
    var now = 0L
        private set

    var snapshot = GameSnapshot(initialState, initialTimeSeconds)
        private set

    val effects = mutableListOf<GameEffect>()
    val game: MemoryGameState get() = snapshot.game

    init {
        apply(GameReducer.initialize(snapshot))
    }

    fun dispatch(action: GameAction) = apply(GameReducer.reduce(snapshot, action, random))

    /** Moves the clock on by [millis], running everything that falls due, in order. */
    fun advanceBy(millis: Long) = advanceTo(now + millis)

    /** Moves the clock to the next scheduled event; returns false if nothing is scheduled. */
    fun advanceToNextEvent(): Boolean {
        advanceTo(pending.minOfOrNull { it.at } ?: return false)
        return true
    }

    private fun advanceTo(target: Long) {
        while (true) {
            val next = nextEvent()?.takeIf { it.at <= target } ?: break
            pending.remove(next)
            now = next.at
            // The timer books its next tick as soon as one fires, unless that tick stops it.
            if (next.action == GameAction.Tick) schedule(GameTimer.TIMER_TICK_INTERVAL_MS, GameAction.Tick)
            dispatch(next.action)
        }
        now = target
    }

    private fun nextEvent() = pending.minWithOrNull(compareBy({ it.at }, { it.order }))

    private fun schedule(
        delayMs: Long,
        action: GameAction,
    ) {
        pending += Event(now + delayMs, nextOrder++, action)
    }

    private fun apply(transition: GameTransition) {
        snapshot = transition.snapshot
        effects += transition.effects
        for (command in transition.commands) {
            when (command) {
                GameCommand.StartTimer -> {
                    stopTimer()
                    schedule(GameTimer.TIMER_TICK_INTERVAL_MS, GameAction.Tick)
                }
                GameCommand.StopTimer -> stopTimer()
                is GameCommand.ScheduleMismatchReset -> schedule(command.delayMs, GameAction.ProcessMismatch)
                GameCommand.CancelMismatchReset ->
                    pending.removeAll { it.action == GameAction.ProcessMismatch }
            }
        }
    }

    private fun stopTimer() {
        pending.removeAll { it.action == GameAction.Tick }
    }
}
