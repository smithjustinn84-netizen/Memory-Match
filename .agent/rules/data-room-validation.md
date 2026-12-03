---
trigger: glob
globs: ["**/*Database.kt", "**/*Dao.kt", "**/*Entity.kt", "**/*Schema*"]
description: Room Schema Sync
---

# Rule: Room Schema Sync
- **Grounding Source:** `shared/data/schemas/*/<version>.json` (Room exports one per version)
- **Validation:** When the user asks to "Add a column to X," the agent must:
  1. Check the latest JSON schema in the schemas folder.
  2. Bump `AppDatabase.DATABASE_VERSION`, add a `Migration` in `AppDatabase`'s companion, and register it in `addAppMigrations()`.
  3. Keep `exportSchema = true` and commit the new schema JSON.
  4. Extend `AppDatabaseMigrationTest` (`shared/data/src/jvmTest`) to cover the new step.
  5. Never reuse versions 5-7: databases from before the February 2026 reset used them.
- **Metro DI Integration:** After generating a new DAO, the agent MUST add a `@Provides` method to `DataProviders` (`shared/data/.../di/DataProviders.kt`).
