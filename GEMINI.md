# Memory-Match: Architecture

How the app is built. Commands, scope and version control are in **[AGENTS.md](AGENTS.md)**; coding standards in **[.agent/rules/INDEX.md](.agent/rules/INDEX.md)**. Gemini CLI also loads `.gemini/GEMINI.md`, which imports the always-on rules.

---

## 1. Modules

Local-first and offline: there is no network layer.

| Module | Holds | Package roots |
| :--- | :--- | :--- |
| `:shared:core` | Domain models, `GameReducer`, `GameStateMachine`, services, use cases, repository interfaces, `CoreProviders` | `domain/`, `di/`, `utils/` |
| `:shared:data` | Room database, DAOs, repository implementations, `shop_items.json` loader, `DataProviders` | `data/local/`, `data/repositories/`, `di/` |
| `:sharedUI` | Compose screens, Decompose components, theme, platform services (audio, haptics, ads), platform graphs | `ui/`, `theme/`, `services/`, `di/` |
| `:androidApp` | Android entry point; builds `AndroidAppGraph` | |
| `iosApp` | Xcode project hosting the Compose UI; `IosAppGraph` lives in `sharedUI/src/iosMain` | |
| `:desktopApp` | Development-only JVM harness with no-op audio, haptics and ads | |

All Kotlin lives under `io.github.smithjustinn`.

---

## 2. Game Engine (`:shared:core`)

- **Pure reducer**: `GameReducer.reduce(snapshot, action, random)` returns the next `GameSnapshot`, the `GameEffect`s and any `GameCommand`s. All rules live here; test them directly in `GameReducerTest`.
- **Thin host**: `GameStateMachine` reduces actions one at a time, publishes state, delivers effects, runs commands (timer, delayed actions) and saves through `GameStateSyncManager`.
- **Helpers**: `GameFactory` (deal), `MatchEvaluator` (flips and matches), `ScoringCalculator` (points, final bonuses, payouts), `MutatorEngine` (Daily Challenge mutators), `TimeAttackLogic`, `GameCommentGenerator` (dealer lines).
- **Every UI event** maps to a `GameAction`. Heat mode, combos and time gains are decided in the reducer.
- **Balance**: `ScoringConfig` holds the tuning numbers; `shared/core/src/jvmTest/.../balance/` simulates players through the real reducer. See [docs/balance/README.md](docs/balance/README.md).
- Details and flows: **[docs/GAME_ENGINE.md](docs/GAME_ENGINE.md)**.

---

## 3. UI (`:sharedUI`)

- **Components**: each screen has an `XComponent` interface and a `DefaultXComponent` that implements `ComponentContext`, exposes `StateFlow` state, and launches coroutines in `componentScope`. `DefaultRootComponent` owns the `ChildStack` (start, game, settings, stats, shop, debug).
- **Content**: `XContent` composables render state and call the component. They hold no game logic.
- **Effects**: game effects (sound, haptics) reach the UI through the game component; immediate feedback such as a click sound is played from the composable.
- **Theme**: `PokerTheme` tokens (see [ui-compose.md](.agent/rules/ui-compose.md#design-system-card-room)). Heat mode swaps the palette.

---

## 4. Dependency Injection (Metro)

- One scope, `AppScope`. Classes you own are `@Inject`, bound to interfaces with `@ContributesBinding(AppScope::class)`.
- Things you cannot annotate are `@Provides` functions in `CoreProviders`, `DataProviders`, or the per-platform `AndroidUiModule` / `IosUiModule` / `JvmUiModule`.
- Each platform has one `@DependencyGraph` (`AndroidAppGraph`, `IosAppGraph`, `JvmAppGraph`) that extends `AppGraph`, the UI layer's view of the graph.
- A missing binding is a compile error in the platform graph. Details: [di-metro.md](.agent/rules/di-metro.md).

---

## 5. Data (`:shared:data`)

- Room KMP with the bundled SQLite driver. Entities, DAOs and `AppDatabase` are in `commonMain`; exported schemas in `shared/data/schemas/`. Migrations shared by every platform are in `addAppMigrations()`.
- Each platform builds the database in its UI module (file path and query dispatcher differ by platform).
- Tables: game state (resume), stats (best score and games played, one row per pair count and game mode), leaderboard (every finished game), player economy, settings.
- `timeSeconds` in the leaderboard is seconds left in Time Attack and seconds taken in Daily Challenge, so compare times only within a mode.
- Shop items come from `shared/core/src/commonMain/composeResources/files/shop_items.json`, not the database.
