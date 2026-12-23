package io.github.smithjustinn.data.local

import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import co.touchlab.kermit.Logger
import io.github.smithjustinn.data.repositories.GameStatsRepositoryImpl
import io.github.smithjustinn.domain.models.GameMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppDatabaseMigrationTest {
    private val dbFile = File.createTempFile("migration", ".db").also { it.delete() }

    @AfterTest
    fun cleanup() {
        dbFile.delete()
        File(dbFile.path + "-wal").delete()
        File(dbFile.path + "-shm").delete()
    }

    @Test
    fun `version 4 keeps its data when migrated to the current version`() =
        runTest {
            writeRawDatabase(version = 4) { connection ->
                V4_SCHEMA.forEach { connection.execSQL(it) }
                connection.execSQL(
                    "INSERT INTO leaderboard (id, pairCount, score, timeSeconds, moves, timestamp, gameMode) " +
                        "VALUES (1, 8, 4200, 75, 22, 1700000000000, 'TIME_ATTACK')",
                )
                connection.execSQL(
                    "INSERT INTO player_economy VALUES " +
                        "(0, 1234, 'theme_classic,skin_classic,theme_poker', 'theme_poker', 'skin_classic', " +
                        "'music_default', 'powerup_none')",
                )
                connection.execSQL("INSERT INTO game_stats VALUES (8, 4200, 75, 3)")
                connection.execSQL("INSERT INTO daily_challenges VALUES (20000, 1, 900, 60, 18)")
            }

            val database = openDatabase()
            try {
                val entries = database.leaderboardDao().getAllTopEntries(GameMode.TIME_ATTACK).first()
                assertEquals(1, entries.size)
                assertEquals(4200, entries.single().score)
                assertEquals(22, entries.single().moves)

                val economy = database.playerEconomyDao().getPlayerEconomy().first()
                assertEquals(1234L, economy?.balance)
                assertEquals("theme_poker", economy?.selectedThemeId)
                assertNull(economy?.lastDailyBonusDay)
                assertEquals("theme_classic,skin_classic,theme_poker", economy?.unlockedItemIds)

                val stats = database.statsRepository().getStats(8, GameMode.TIME_ATTACK).first()
                assertEquals(4200, stats?.bestScore)
                assertEquals(3, stats?.gamesPlayed)
            } finally {
                database.close()
            }
        }

    @Test
    fun `a pre-reset version 6 database starts fresh instead of crashing`() =
        runTest {
            writeRawDatabase(version = 6) { connection ->
                connection.execSQL("CREATE TABLE player_economy (id INTEGER NOT NULL PRIMARY KEY, balance INTEGER)")
                connection.execSQL("INSERT INTO player_economy VALUES (0, 999)")
            }

            val database = openDatabase()
            try {
                assertNull(database.playerEconomyDao().getPlayerEconomy().first())
                assertTrue(
                    database
                        .leaderboardDao()
                        .getAllTopEntries(GameMode.TIME_ATTACK)
                        .first()
                        .isEmpty(),
                )
            } finally {
                database.close()
            }
        }

    @Test
    fun `version 8 records are split by mode from the leaderboard`() =
        runTest {
            migrateVersion8(
                stats = listOf("(8, 9000, 12, 5)", "(12, 7000, 20, 2)"),
                leaderboard =
                    listOf(
                        "(1, 8, 4000, 25, 14, 'TIME_ATTACK')",
                        "(2, 8, 9000, 40, 9, 'DAILY_CHALLENGE')",
                        "(3, 8, 3000, 12, 18, 'TIME_ATTACK')",
                        "(4, 8, 6000, 55, 12, 'DAILY_CHALLENGE')",
                        "(5, 8, 3500, 15, 16, 'TIME_ATTACK')",
                        "(6, 12, 7000, 20, 25, 'TIME_ATTACK')",
                        "(7, 12, 6500, 22, 27, 'TIME_ATTACK')",
                    ),
            ) { database ->
                assertStats(database, 8, GameMode.DAILY_CHALLENGE, bestScore = 9000, gamesPlayed = 2)
                assertStats(database, 8, GameMode.TIME_ATTACK, bestScore = 4000, gamesPlayed = 3)
                assertStats(database, 12, GameMode.TIME_ATTACK, bestScore = 7000, gamesPlayed = 2)
                assertNull(database.statsRepository().getStats(12, GameMode.DAILY_CHALLENGE).first())
                assertEquals(7, totalGamesPlayed(database))

                val leaderboard = database.leaderboardDao()
                assertEquals(
                    listOf(1L, 5L, 3L, 6L, 7L),
                    leaderboard.getAllTopEntries(GameMode.TIME_ATTACK).first().map { it.id },
                )
                assertEquals(
                    listOf(2L, 4L),
                    leaderboard.getAllTopEntries(GameMode.DAILY_CHALLENGE).first().map { it.id },
                )
            }
        }

    @Test
    fun `a mixed version 8 record won in Time Attack stays with Time Attack`() =
        runTest {
            migrateVersion8(
                stats = listOf("(8, 9000, 12, 2)"),
                leaderboard =
                    listOf(
                        "(1, 8, 9000, 25, 9, 'TIME_ATTACK')",
                        "(2, 8, 5000, 40, 14, 'DAILY_CHALLENGE')",
                    ),
            ) { database ->
                assertStats(database, 8, GameMode.TIME_ATTACK, bestScore = 9000, gamesPlayed = 1)
                assertStats(database, 8, GameMode.DAILY_CHALLENGE, bestScore = 5000, gamesPlayed = 1)
            }
        }

    @Test
    fun `a version 8 player who only played Daily Challenges gets no Time Attack record`() =
        runTest {
            migrateVersion8(
                stats = listOf("(8, 5000, 40, 1)"),
                leaderboard = listOf("(1, 8, 5000, 40, 14, 'DAILY_CHALLENGE')"),
            ) { database ->
                assertNull(database.statsRepository().getStats(8, GameMode.TIME_ATTACK).first())
                assertStats(database, 8, GameMode.DAILY_CHALLENGE, bestScore = 5000, gamesPlayed = 1)
            }
        }

    @Test
    fun `a version 8 best score with no leaderboard entry is kept`() =
        runTest {
            migrateVersion8(
                stats = listOf("(8, 9500, 12, 4)", "(6, 2000, 30, 1)"),
                leaderboard = listOf("(1, 8, 5000, 40, 14, 'DAILY_CHALLENGE')"),
            ) { database ->
                assertStats(database, 8, GameMode.TIME_ATTACK, bestScore = 9500, gamesPlayed = 3)
                assertStats(database, 8, GameMode.DAILY_CHALLENGE, bestScore = 5000, gamesPlayed = 1)
                assertStats(database, 6, GameMode.TIME_ATTACK, bestScore = 2000, gamesPlayed = 1)
                assertEquals(5, totalGamesPlayed(database))
            }
        }

    @Test
    fun `a Time Attack best survives when version 8 counted too few games`() =
        runTest {
            migrateVersion8(
                stats = listOf("(8, 9000, 12, 1)"),
                leaderboard =
                    listOf(
                        "(1, 8, 4000, 25, 14, 'TIME_ATTACK')",
                        "(2, 8, 9000, 40, 9, 'DAILY_CHALLENGE')",
                    ),
            ) { database ->
                assertStats(database, 8, GameMode.TIME_ATTACK, bestScore = 4000, gamesPlayed = 0)
                assertStats(database, 8, GameMode.DAILY_CHALLENGE, bestScore = 9000, gamesPlayed = 1)
                assertEquals(1, totalGamesPlayed(database))
            }
        }

    @Test
    fun `version 8 entries from removed game modes do not break the stats`() =
        runTest {
            migrateVersion8(
                stats = listOf("(8, 4000, 40, 2)"),
                leaderboard =
                    listOf(
                        "(1, 8, 4000, 40, 14, 'STANDARD')",
                        "(2, 8, 3000, 20, 16, 'TIME_ATTACK')",
                    ),
            ) { database ->
                assertStats(database, 8, GameMode.TIME_ATTACK, bestScore = 4000, gamesPlayed = 2)
                assertEquals(2, totalGamesPlayed(database))
            }
        }

    private suspend fun migrateVersion8(
        stats: List<String>,
        leaderboard: List<String>,
        check: suspend (AppDatabase) -> Unit,
    ) {
        writeRawDatabase(version = 8) { connection ->
            V8_SCHEMA.forEach { connection.execSQL(it) }
            stats.forEach { connection.execSQL("INSERT INTO game_stats VALUES $it") }
            leaderboard.forEach { connection.execSQL("INSERT INTO leaderboard VALUES $it") }
        }
        val database = openDatabase()
        try {
            check(database)
        } finally {
            database.close()
        }
    }

    private suspend fun assertStats(
        database: AppDatabase,
        pairCount: Int,
        gameMode: GameMode,
        bestScore: Int,
        gamesPlayed: Int,
    ) {
        val stats = database.statsRepository().getStats(pairCount, gameMode).first()
        assertEquals(bestScore, stats?.bestScore, "best score for $pairCount pairs in $gameMode")
        assertEquals(gamesPlayed, stats?.gamesPlayed, "games played for $pairCount pairs in $gameMode")
    }

    /** The total that decides when ads may show. */
    private suspend fun totalGamesPlayed(database: AppDatabase): Int =
        database
            .statsRepository()
            .getAllStats()
            .first()
            .sumOf { it.gamesPlayed }

    private fun AppDatabase.statsRepository() = GameStatsRepositoryImpl(gameStatsDao(), Logger.withTag("Test"))

    private fun writeRawDatabase(
        version: Int,
        block: (SQLiteConnection) -> Unit,
    ) {
        val connection = BundledSQLiteDriver().open(dbFile.path)
        try {
            block(connection)
            connection.execSQL("PRAGMA user_version = $version")
        } finally {
            connection.close()
        }
    }

    // Same migrations as the production builders in AndroidUiModule and IosUiModule.
    private fun openDatabase(): AppDatabase =
        Room
            .databaseBuilder<AppDatabase>(
                name = dbFile.path,
                factory = { AppDatabaseConstructor.initialize() },
            ).setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addAppMigrations()
            .build()

    private companion object {
        /** The version 4 schema, as Room generated it before the version 8 change. */
        val V4_SCHEMA =
            listOf(
                "CREATE TABLE IF NOT EXISTS `game_stats` (`pairCount` INTEGER NOT NULL, " +
                    "`bestScore` INTEGER NOT NULL, " +
                    "`bestTimeSeconds` INTEGER NOT NULL, `gamesPlayed` INTEGER NOT NULL, PRIMARY KEY(`pairCount`))",
                "CREATE TABLE IF NOT EXISTS `leaderboard` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`pairCount` INTEGER NOT NULL, `score` INTEGER NOT NULL, `timeSeconds` INTEGER NOT NULL, " +
                    "`moves` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, " +
                    "`gameMode` TEXT NOT NULL)",
                "CREATE TABLE IF NOT EXISTS `saved_game_state` (`id` INTEGER NOT NULL, `gameState` TEXT NOT NULL, " +
                    "`elapsedTimeSeconds` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE IF NOT EXISTS `settings` (`id` INTEGER NOT NULL, `isPeekEnabled` INTEGER NOT NULL, " +
                    "`isSoundEnabled` INTEGER NOT NULL, `isMusicEnabled` INTEGER NOT NULL, " +
                    "`isWalkthroughCompleted` INTEGER NOT NULL, `soundVolume` REAL NOT NULL, " +
                    "`musicVolume` REAL NOT NULL, `areSuitsMultiColored` INTEGER NOT NULL, " +
                    "`isThirdEyeEnabled` INTEGER NOT NULL, `isHeatShieldEnabled` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE IF NOT EXISTS `daily_challenges` (`date` INTEGER NOT NULL, " +
                    "`isCompleted` INTEGER NOT NULL, " +
                    "`score` INTEGER NOT NULL, `timeSeconds` INTEGER NOT NULL, `moves` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`date`))",
                "CREATE TABLE IF NOT EXISTS `player_economy` (`id` INTEGER NOT NULL, `balance` INTEGER NOT NULL, " +
                    "`owned_items` TEXT NOT NULL, `active_theme` TEXT NOT NULL, `active_skin` TEXT NOT NULL, " +
                    "`active_music` TEXT NOT NULL, `active_powerup` TEXT NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '07048980cd85be66be1a56365ae98d2b')",
            )

        /** The version 8 schema, from its exported JSON. */
        val V8_SCHEMA =
            listOf(
                "CREATE TABLE IF NOT EXISTS `game_stats` (`pairCount` INTEGER NOT NULL, `bestScore` " +
                    "INTEGER NOT NULL, `bestTimeSeconds` INTEGER NOT NULL, `gamesPlayed` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`pairCount`))",
                "CREATE TABLE IF NOT EXISTS `leaderboard` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT " +
                    "NULL, `pairCount` INTEGER NOT NULL, `score` INTEGER NOT NULL, `timeSeconds` INTEGER NOT " +
                    "NULL, `moves` INTEGER NOT NULL, `gameMode` TEXT NOT NULL)",
                "CREATE TABLE IF NOT EXISTS `saved_game_state` (`id` INTEGER NOT NULL, `gameState` TEXT " +
                    "NOT NULL, `elapsedTimeSeconds` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE IF NOT EXISTS `settings` (`id` INTEGER NOT NULL, `isPeekEnabled` INTEGER " +
                    "NOT NULL, `isSoundEnabled` INTEGER NOT NULL, `isMusicEnabled` INTEGER NOT NULL, " +
                    "`isWalkthroughCompleted` INTEGER NOT NULL, `soundVolume` REAL NOT NULL, `musicVolume` " +
                    "REAL NOT NULL, `areSuitsMultiColored` INTEGER NOT NULL, `isThirdEyeEnabled` INTEGER NOT " +
                    "NULL, `isHeatShieldEnabled` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE IF NOT EXISTS `player_economy` (`id` INTEGER NOT NULL, `balance` INTEGER " +
                    "NOT NULL, `owned_items` TEXT NOT NULL, `active_theme` TEXT NOT NULL, `active_skin` TEXT " +
                    "NOT NULL, PRIMARY KEY(`id`))",
                "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, " +
                    "'16f4b3ae514c169c28b812c37313163d')",
            )
    }
}
