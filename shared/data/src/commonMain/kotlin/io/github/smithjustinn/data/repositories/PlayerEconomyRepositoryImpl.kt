package io.github.smithjustinn.data.repositories

import co.touchlab.kermit.Logger
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.smithjustinn.data.extensions.mapToStateFlow
import io.github.smithjustinn.data.local.PlayerEconomyDao
import io.github.smithjustinn.data.local.PlayerEconomyEntity
import io.github.smithjustinn.di.AppScope
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.repositories.PlayerEconomyRepository
import io.github.smithjustinn.utils.CoroutineDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
@Suppress("TooManyFunctions") // One per repository operation.
class PlayerEconomyRepositoryImpl(
    private val dao: PlayerEconomyDao,
    private val logger: Logger,
    dispatchers: CoroutineDispatchers,
    private val scope: CoroutineScope = CoroutineScope(dispatchers.io + SupervisorJob()),
) : PlayerEconomyRepository {
    private val writeMutex = Mutex()

    private val economyFlow =
        dao
            .getPlayerEconomy()
            .shareIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                replay = 1,
            )

    init {
        scope.launch {
            seedIfNeeded()
        }
    }

    private suspend fun seedIfNeeded() {
        if (dao.getPlayerEconomy().firstOrNull() == null) {
            writeMutex.withLock {
                // Double check after lock
                if (dao.getPlayerEconomy().firstOrNull() == null) {
                    val defaultEntity = PlayerEconomyEntity()
                    dao.savePlayerEconomy(defaultEntity)
                    logger.d { "Seeded default player economy" }
                }
            }
        }
    }

    override val balance: StateFlow<Long> =
        economyFlow.mapToStateFlow(
            scope = scope,
            initialValue = 0L,
        ) { it?.balance ?: 0L }

    override val unlockedItemIds: StateFlow<Set<String>> =
        economyFlow.mapToStateFlow(
            scope = scope,
            initialValue = PlayerEconomyEntity().unlockedItemIds.split(",").toSet(),
        ) { entity ->
            val idsString = entity?.unlockedItemIds ?: PlayerEconomyEntity().unlockedItemIds
            idsString
                .split(",")
                .filter { it.isNotBlank() }
                .toSet()
        }

    override val selectedTheme: StateFlow<CardBackTheme> =
        economyFlow.mapToStateFlow(
            scope = scope,
            initialValue = CardBackTheme.CLASSIC,
        ) { entity ->
            val themeId = entity?.selectedThemeId ?: PlayerEconomyEntity().selectedThemeId
            CardBackTheme.fromIdOrName(themeId)
        }

    override val selectedThemeId: StateFlow<String> =
        economyFlow.mapToStateFlow(
            scope = scope,
            initialValue = PlayerEconomyEntity().selectedThemeId,
        ) { entity ->
            entity?.selectedThemeId ?: PlayerEconomyEntity().selectedThemeId
        }

    override val selectedSkin: StateFlow<CardSymbolTheme> =
        economyFlow.mapToStateFlow(
            scope = scope,
            initialValue = CardSymbolTheme.CLASSIC,
        ) { entity ->
            val skinId = entity?.selectedSkinId ?: PlayerEconomyEntity().selectedSkinId
            CardSymbolTheme.fromIdOrName(skinId)
        }

    override val selectedSkinId: StateFlow<String> =
        economyFlow.mapToStateFlow(
            scope = scope,
            initialValue = PlayerEconomyEntity().selectedSkinId,
        ) { entity ->
            entity?.selectedSkinId ?: PlayerEconomyEntity().selectedSkinId
        }

    override suspend fun addCurrency(amount: Long) = pay(amount) { it }

    override suspend fun addDailyChallengePayout(
        amount: Long,
        day: Long,
    ) = pay(amount) { it.copy(lastDailyBonusDay = day) }

    override suspend fun isDailyBonusPaid(day: Long): Boolean =
        writeMutex.withLock { getOrCreateEntity().lastDailyBonusDay == day }

    /** Adds [amount] and makes [change] in the same write, so neither can be saved without the other. */
    private suspend fun pay(
        amount: Long,
        change: (PlayerEconomyEntity) -> PlayerEconomyEntity,
    ) = writeMutex.withLock {
        require(amount >= 0) { "Amount must be non-negative" }
        val current = getOrCreateEntity()
        val newBalance =
            if (Long.MAX_VALUE - amount < current.balance) {
                Long.MAX_VALUE
            } else {
                current.balance + amount
            }
        dao.savePlayerEconomy(change(current.copy(balance = newBalance)))
        logger.d { "Added $amount currency. New balance: $newBalance" }
    }

    override suspend fun deductCurrency(amount: Long): Boolean =
        writeMutex.withLock {
            require(amount >= 0) { "Amount must be non-negative" }
            val current = getOrCreateEntity()
            if (current.balance >= amount) {
                val newBalance = current.balance - amount
                dao.savePlayerEconomy(current.copy(balance = newBalance))
                logger.d { "Deducted $amount currency. New balance: $newBalance" }
                true
            } else {
                logger.w { "Insufficient funds. Balance: ${current.balance}, Required: $amount" }
                false
            }
        }

    override suspend fun unlockItem(itemId: String) =
        writeMutex.withLock {
            val current = getOrCreateEntity()
            val currentItems =
                current.unlockedItemIds
                    .split(",")
                    .filter { it.isNotBlank() }
                    .toMutableSet()

            if (!currentItems.contains(itemId)) {
                currentItems.add(itemId)
                val newItemsString = currentItems.joinToString(",")
                dao.savePlayerEconomy(current.copy(unlockedItemIds = newItemsString))
                logger.d { "Unlocked item: $itemId" }
            }
        }

    override suspend fun isItemUnlocked(itemId: String): Boolean = unlockedItemIds.value.contains(itemId)

    override suspend fun selectTheme(themeId: String) =
        writeMutex.withLock {
            val current = getOrCreateEntity()
            dao.savePlayerEconomy(current.copy(selectedThemeId = themeId))
            logger.d { "Selected theme: $themeId" }
        }

    override suspend fun selectSkin(skinId: String) =
        writeMutex.withLock {
            val current = getOrCreateEntity()
            dao.savePlayerEconomy(current.copy(selectedSkinId = skinId))
            logger.d { "Selected skin: $skinId" }
        }

    // Read straight from the DAO, not the shared cache: callers hold [writeMutex] and the cache can lag
    // behind the previous write, which would make back-to-back writes overwrite each other.
    private suspend fun getOrCreateEntity(): PlayerEconomyEntity =
        dao.getPlayerEconomy().firstOrNull() ?: PlayerEconomyEntity()
}
