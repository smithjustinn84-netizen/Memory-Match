package io.github.smithjustinn.domain

import io.github.smithjustinn.utils.TimeConstants
import io.github.smithjustinn.utils.delayInForeground
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Encapsulates game timer logic, extracted from [GameStateMachine]. Holds still while [isForeground] is false.
 */
class GameTimer(
    private val scope: CoroutineScope,
    private val isForeground: StateFlow<Boolean> = MutableStateFlow(true),
    private val onTick: () -> Unit,
) {
    private var timerJob: Job? = null

    fun start() {
        stop()
        if (!scope.isActive) return
        timerJob =
            scope.launch {
                while (scope.isActive) {
                    delayInForeground(TIMER_TICK_INTERVAL_MS, isForeground)
                    onTick()
                }
            }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
    }

    companion object {
        const val TIMER_TICK_INTERVAL_MS = TimeConstants.MILLIS_IN_SECOND
    }
}
