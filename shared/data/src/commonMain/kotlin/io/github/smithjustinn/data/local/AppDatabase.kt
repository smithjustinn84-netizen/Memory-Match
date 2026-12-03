package io.github.smithjustinn.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters

@Database(
    entities = [
        GameStatsEntity::class,
        LeaderboardEntity::class,
        GameStateEntity::class,
        SettingsEntity::class,
        PlayerEconomyEntity::class,
    ],
    version = AppDatabase.DATABASE_VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameStatsDao(): GameStatsDao

    abstract fun leaderboardDao(): LeaderboardDao

    abstract fun gameStateDao(): GameStateDao

    abstract fun settingsDao(): SettingsDao

    abstract fun playerEconomyDao(): PlayerEconomyDao

    @Suppress("MagicNumber")
    companion object {
        const val DATABASE_VERSION = 8

        val MIGRATION_3_4 =
            object : androidx.room.migration.Migration(3, 4) {
                override fun migrate(connection: androidx.sqlite.SQLiteConnection) {
                    connection
                        .prepare("ALTER TABLE settings ADD COLUMN isHeatShieldEnabled INTEGER NOT NULL DEFAULT 0")
                        .use { it.step() }
                }
            }

        /** Drops columns and the daily challenge table that nothing read. */
        val MIGRATION_4_8 =
            object : androidx.room.migration.Migration(4, 8) {
                override fun migrate(connection: androidx.sqlite.SQLiteConnection) {
                    listOf(
                        "DROP TABLE IF EXISTS `daily_challenges`",
                        "CREATE TABLE `leaderboard_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`pairCount` INTEGER NOT NULL, `score` INTEGER NOT NULL, `timeSeconds` INTEGER NOT NULL, " +
                            "`moves` INTEGER NOT NULL, `gameMode` TEXT NOT NULL)",
                        "INSERT INTO `leaderboard_new` " +
                            "(`id`, `pairCount`, `score`, `timeSeconds`, `moves`, `gameMode`) " +
                            "SELECT `id`, `pairCount`, `score`, `timeSeconds`, `moves`, `gameMode` FROM `leaderboard`",
                        "DROP TABLE `leaderboard`",
                        "ALTER TABLE `leaderboard_new` RENAME TO `leaderboard`",
                        "CREATE TABLE `player_economy_new` (`id` INTEGER NOT NULL, `balance` INTEGER NOT NULL, " +
                            "`owned_items` TEXT NOT NULL, `active_theme` TEXT NOT NULL, `active_skin` TEXT NOT NULL, " +
                            "PRIMARY KEY(`id`))",
                        "INSERT INTO `player_economy_new` " +
                            "(`id`, `balance`, `owned_items`, `active_theme`, `active_skin`) " +
                            "SELECT `id`, `balance`, `owned_items`, `active_theme`, `active_skin` " +
                            "FROM `player_economy`",
                        "DROP TABLE `player_economy`",
                        "ALTER TABLE `player_economy_new` RENAME TO `player_economy`",
                    ).forEach { sql -> connection.prepare(sql).use { it.step() } }
                }
            }
    }
}

/**
 * Migrations and fallbacks shared by every platform's builder.
 *
 * Versions 5 to 7 were used before the February 2026 version reset and cannot be migrated, so those
 * databases start fresh; the schema jumps from 4 straight to 8 to step over them.
 */
@Suppress("MagicNumber")
fun RoomDatabase.Builder<AppDatabase>.addAppMigrations(): RoomDatabase.Builder<AppDatabase> =
    addMigrations(AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_8)
        .fallbackToDestructiveMigrationFrom(true, 5, 6, 7)
        .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)

// The Room compiler generates the actual implementation.
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
