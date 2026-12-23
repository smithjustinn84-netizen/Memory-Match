---
trigger: glob
globs: "**/*Database.kt, **/*Dao.kt, **/*Entity.kt, **/*UiModule.kt, **/DataProviders.kt"
description: Room KMP persistence, migrations and DI wiring
---

# Room KMP

## Layout
- Entities, DAOs, `Converters` and the `@Database` class `AppDatabase` live in `shared/data/src/commonMain/.../data/local/`.
- `AppDatabase` uses `@ConstructedBy` with an `expect object` for its `RoomDatabaseConstructor`.
- Schema export is on (`exportSchema = true`); the JSON for each version is written to `shared/data/schemas/` and must be committed with the schema change.
- Versions 5 to 7 were used before a version reset and are skipped: `MIGRATION_4_8` jumps from 4 to 8, and databases at 5 to 7 start fresh.
- `MIGRATION_8_9` split `game_stats` by game mode, rebuilding the Daily Challenge records from `leaderboard`. That table keeps every finished game; only its queries are limited to the top 10.
- `MIGRATION_9_10` added `player_economy.last_daily_bonus_day`, the last day whose Daily Challenge bonus was paid (null: never).

## Building the database
Each platform builds `AppDatabase` in its UI module with an `@SingleIn(AppScope::class) @Provides fun provideAppDatabase()`, because the builder needs platform inputs:

| Platform | Module | File | Query context | Fallback |
| :--- | :--- | :--- | :--- | :--- |
| Android | `AndroidUiModule` | `context.getDatabasePath("memory_match.db")` | `Dispatchers.IO` | `addAppMigrations()` |
| iOS | `IosUiModule` | `NSHomeDirectory() + "/memory_match.db"` | `Dispatchers.Default` | `addAppMigrations()` |
| Desktop (dev) | `JvmUiModule` | `~/.memory_match.db` | `Dispatchers.IO` | fully destructive |

All use `BundledSQLiteDriver()`. `addAppMigrations()` (in `AppDatabase.kt`) holds the migrations and fallbacks Android and iOS share: real migrations for upgrades, destructive only for the skipped versions 5 to 7 and for downgrades. They ship to players, so never add a destructive fallback for an upgrade.

## Changing the schema
1. Read the current entities, `AppDatabase.DATABASE_VERSION` and the latest JSON in `shared/data/schemas/`.
2. Change the entity, bump `AppDatabase.DATABASE_VERSION` (never lower or reuse a number), and write a `Migration` in `commonMain`.
3. Add the migration to `addAppMigrations()`; `MIGRATION_8_9` shows the pattern.
4. For a new entity: add it to `entities` in `@Database` and add an `abstract fun xDao()`.
5. Test the migration in `AppDatabaseMigrationTest` (`shared/data/src/jvmTest`); the `room-database-updater` skill has the steps.

## DI
- **DAOs**: provide each from `DataProviders` (`shared/data/.../di/DataProviders.kt`) as `@SingleIn(AppScope::class) @Provides fun provideXDao(database: AppDatabase): XDao = database.xDao()`.
- **Repositories**: an `@Inject` class bound with `@ContributesBinding(AppScope::class)` that takes the DAO through its constructor. The interface lives in `shared/core/.../domain/repositories/`.
