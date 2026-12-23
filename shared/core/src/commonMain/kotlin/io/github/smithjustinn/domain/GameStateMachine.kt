package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.MemoryGameState
import io.github.smithjustinn.utils.CoroutineDispatchers
import io.github.smithjustinn.utils.delayInForeground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Runs [GameReducer] for one game session. All the rules live in the reducer; this class only
 * feeds it actions one at a time, publishes the state, delivers effects, carries out
 * [GameCommand]s (the clock and delayed actions) and saves the game.
 *
 * @param isForeground While false, the clock and delayed actions wait, so nothing happens unseen.
 */
class GameStateMachine(
    private val scope: CoroutineScope,
    dispatchers: CoroutineDispatchers,
    initialState: MemoryGameState,
    initialTimeSeconds: Long,
    onSaveState: (MemoryGameState, Long) -> Unit,
    isResumed: Boolean = false,
    private val random: Random = Random,
    private val isForeground: StateFlow<Boolean> = MutableStateFlow(true),
) {
    // Written only by the action loop, but flush() reads it from other threads; a StateFlow publishes it safely.
    private val snapshot = MutableStateFlow(GameSnapshot(initialState, initialTimeSeconds))

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<MemoryGameState> = _state.asStateFlow()

    // Buffered rather than shared: effects sent before the UI starts collecting are delivered, not dropped.
    private val _effects = Channel<GameEffect>(Channel.UNLIMITED)
    val effects: Flow<GameEffect> = _effects.receiveAsFlow()

    // One consumer handles actions strictly in the order they were dispatched.
    private val actions = Channel<GameAction>(Channel.UNLIMITED)

    private val gameTimer = GameTimer(scope, isForeground) { dispatch(GameAction.Tick) }
    private var mismatchReset: Job? = null
    private val syncManager = GameStateSyncManager(scope, dispatchers, onSaveState)

    init {
        // Resumed games are already saved; new ones are saved before anything else happens.
        if (!isResumed) syncManager.sync(initialState, initialTimeSeconds, GameStateSyncManager.Priority.HIGH)
        apply(GameReducer.initialize(snapshot.value))
        scope.launch {
            for (action in actions) apply(GameReducer.reduce(snapshot.value, action, random))
        }
    }

    fun dispatch(action: GameAction) {
        if (scope.isActive) actions.trySend(action)
    }

    private fun startTimer() = gameTimer.start()

    fun stopTimer() = gameTimer.stop()

    /**
     * Ensures all pending state changes are saved. Call this when the game goes to the background or ends.
     */
    suspend fun flush() {
        val current = snapshot.value
        syncManager.flush(current.game, current.timeSeconds)
    }

    private fun apply(transition: GameTransition) {
        val previous = snapshot.value
        val next = transition.snapshot
        snapshot.value = next

        val gameChanged = next.game != previous.game
        if (gameChanged) _state.value = next.game
        if (gameChanged || next.timeSeconds != previous.timeSeconds) {
            val priority =
                if (next.game.isGameOver || next.game.moves > previous.game.moves) {
                    GameStateSyncManager.Priority.HIGH
                } else {
                    GameStateSyncManager.Priority.NORMAL
                }
            syncManager.sync(next.game, next.timeSeconds, priority)
        }

        transition.effects.forEach { _effects.trySend(it) }
        transition.commands.forEach(::run)
    }

    private fun run(command: GameCommand) {
        when (command) {
            GameCommand.StartTimer -> startTimer()
            GameCommand.StopTimer -> stopTimer()
            is GameCommand.ScheduleMismatchReset -> {
                mismatchReset?.cancel()
                mismatchReset = later(command.delayMs, GameAction.ProcessMismatch)
            }
            GameCommand.CancelMismatchReset -> mismatchReset?.cancel()
        }
    }

    private fun later(
        delayMs: Long,
        action: GameAction,
    ): Job =
        scope.launch {
            delayInForeground(delayMs, isForeground)
            dispatch(action)
        }
}
