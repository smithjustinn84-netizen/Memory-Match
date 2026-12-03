package io.github.smithjustinn.data.local

import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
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
    fun `version 4 keeps its data when migrated to version 8`() =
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
                assertEquals("theme_classic,skin_classic,theme_poker", economy?.unlockedItemIds)

                assertEquals(
                    3,
                    database
                        .gameStatsDao()
                        .getStatsForDifficulty(8)
                        .first()
                        ?.gamesPlayed,
                )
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
    }
}
