package io.github.smithjustinn.utils

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Like [delay], but only counts time while [isForeground] is true. Going to the background part-way
 * starts the wait over on return, so nothing happens the instant the player comes back.
 */
suspend fun delayInForeground(
    millis: Long,
    isForeground: StateFlow<Boolean>,
) {
    do {
        isForeground.first { it }
        val interrupted = withTimeoutOrNull(millis) { isForeground.first { !it } } != null
    } while (interrupted)
}
