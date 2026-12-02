package io.github.smithjustinn.domain

import io.github.smithjustinn.domain.models.MemoryGameState

sealed class GameAction {
    /** Starts the clock. */
    data object StartGame : GameAction()

    data class FlipCard(
        val cardId: Int,
    ) : GameAction()

    data object DoubleDown : GameAction()

    /** Shows every face-down card for [durationMs]. */
    data class ScanCards(
        val durationMs: Long,
    ) : GameAction()

    /** Turns the cards of scan [scanId] back over; sent by the host when the scan's time is up. */
    data class EndScan(
        val scanId: Int,
    ) : GameAction()

    data object ProcessMismatch : GameAction()

    data class AddTime(
        val seconds: Int,
    ) : GameAction()

    data object Tick : GameAction()

    data object ClearComment : GameAction()
}

sealed class GameEffect {
    data object PlayFlipSound : GameEffect()

    data object PlayWinSound : GameEffect()

    data object PlayLoseSound : GameEffect()

    data object PlayTheNutsSound : GameEffect()

    data object VibrateMatch : GameEffect()

    data object VibrateHeat : GameEffect()

    data object HeatShieldUsed : GameEffect()

    data class TimerUpdate(
        val seconds: Long,
    ) : GameEffect()

    data class TimeGain(
        val amount: Int,
    ) : GameEffect()

    data class TimeLoss(
        val amount: Int,
    ) : GameEffect()

    data class PlayMatchSound(
        val combo: Int,
    ) : GameEffect()

    data object VibrateMismatch : GameEffect()

    data object PlayMismatch : GameEffect()

    data object VibrateWarning : GameEffect()

    data object VibrateTick : GameEffect()

    data object GameOver : GameEffect()

    data class GameWon(
        val finalState: MemoryGameState,
    ) : GameEffect()

    data class EarnCurrency(
        val amount: Long,
    ) : GameEffect()
}
