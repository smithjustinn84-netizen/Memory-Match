package io.github.smithjustinn.ui.start

import co.touchlab.kermit.Logger
import dev.zacsweers.metro.Inject
import io.github.smithjustinn.domain.repositories.DailyChallengeRepository
import io.github.smithjustinn.domain.repositories.GameStateRepository
import io.github.smithjustinn.domain.repositories.PlayerEconomyRepository
import io.github.smithjustinn.domain.repositories.SettingsRepository
import io.github.smithjustinn.utils.CoroutineDispatchers

/** Everything [DefaultStartComponent] uses, and nothing else. */
@Inject
class StartDependencies(
    val dispatchers: CoroutineDispatchers,
    val logger: Logger,
    val gameStateRepository: GameStateRepository,
    val settingsRepository: SettingsRepository,
    val dailyChallengeRepository: DailyChallengeRepository,
    val playerEconomyRepository: PlayerEconomyRepository,
)
