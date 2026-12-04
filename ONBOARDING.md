# Memory-Match Onboarding Guide

How to set up, build and contribute. For what the game does see the **[README](README.MD)**; for how it is built see **[GEMINI.md](GEMINI.md)**.

## Project status

Memory-Match is a Kotlin Multiplatform memory card game with a poker "Card Room" theme. It is feature-complete: current work is cleanup, polish, artwork and balance.

| Platform | Role | Implementation |
| :--- | :--- | :--- |
| **Android** | Shipped | Compose Multiplatform in a single activity |
| **iOS** | Shipped | Compose Multiplatform hosted by an Xcode project |
| **Desktop** | Development only | Compose for Desktop (JVM): hot reload, fast checks, JVM tests; no-op audio, haptics and ads |

---

## Prerequisites & Setup

### Required tools
*   **JDK 21** (the Gradle daemon is pinned to 21 in `gradle/gradle-daemon-jvm.properties`).
*   **Android Studio** or **IntelliJ IDEA**, recent enough for the AGP version in `gradle/libs.versions.toml`.
*   **Xcode** (latest stable) for iOS. No CocoaPods: `iosApp/iosApp.xcodeproj` is a plain Xcode project.
*   **Jujutsu (`jj`)** for version control (the repo is colocated with git).
*   **Python 3** for `mm.py`.

### First run
```bash
git clone https://github.com/smithjustinn/Memory-Match.git
cd Memory-Match
./mm.py doctor            # check the toolchain
./mm.py build desktop     # compile the shared code and the desktop graph
```

### Running the app
*   **Android**: `./gradlew :androidApp:installDebug`, or `./mm.py build android --run`.
*   **iOS**: `./mm.py open ios` opens the Xcode project; `./mm.py build ios` builds the simulator app.
*   **Desktop (dev harness)**: `./mm.py build desktop --hot` runs it with Compose Hot Reload.

---

## Architecture in brief

| Module | Purpose |
| :--- | :--- |
| `:shared:core` | Domain models, the pure `GameReducer` and its host `GameStateMachine`, use cases, repository interfaces, string and shop resources |
| `:shared:data` | Room entities and DAOs, repository implementations |
| `:sharedUI` | Compose screens, Decompose components, theme, platform services and DI graphs |
| `:androidApp`, `iosApp/`, `:desktopApp` | Platform entry points |

*   **Components** (Decompose) hold screen state as a `StateFlow`, take user intents, and run coroutines in `componentScope`. Composables render state and stay free of logic.
*   **Game rules** are one pure function, `GameReducer.reduce`; see **[docs/GAME_ENGINE.md](docs/GAME_ENGINE.md)**.
*   **DI** is Metro, checked at compile time; see **[.agent/rules/di-metro.md](.agent/rules/di-metro.md)**.

Library versions live in `gradle/libs.versions.toml`.

---

## Development Protocols

### 1. Version control and commits
*   Use `jj`, not state-changing git commands; see [AGENTS.md §6](AGENTS.md).
*   Start a task in its own workspace: `./mm.py task new <feat|fix|refactor|chore> <name>`.
*   [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `chore:`, `refactor:`, `docs:`.

### 2. Builds
*   Don't run `assemble` on the root or shared modules; it builds every target.
*   Fast compile check: `./mm.py build metadata`. Platform compile (also checks the DI graph): `./mm.py build desktop` / `android` / `ios`.

### 3. Formatting and static analysis
*   **Spotless** (ktlint + Compose rules) formats; **Detekt** analyses (`config/detekt/detekt.yml`, baseline in `config/detekt/baseline.xml`).
*   `./mm.py lint --fix` or `./gradlew spotlessApply detekt`. `./mm.py done` runs both before a commit.

### 4. Tests
```bash
./mm.py test jvm                                            # core, data and sharedUI on the JVM
./mm.py test                                                # the same, plus the iOS simulator
./gradlew :sharedUI:jvmTest --tests "*GameComponentTest*"   # one class
```
Testing conventions: **[.agent/rules/test-general.md](.agent/rules/test-general.md)**.

### 5. Coverage (Kover)
*   `./mm.py coverage --open` (or `./gradlew koverHtmlReport`) builds the report; `./gradlew koverVerify` checks the floor.
*   The floor is the `minBound` in `build.gradle.kts` (currently 60%, lowered from 85% while UI code was added).

---

## Further reading

*   **[docs/GAME_ENGINE.md](docs/GAME_ENGINE.md)**: reducer, host, flows and effects.
*   **[docs/balance/README.md](docs/balance/README.md)**: scoring and economy simulation.
*   **[docs/adr/README.md](docs/adr/README.md)**: architecture decisions.
*   **[tools/audio/README.md](tools/audio/README.md)**: where the sound effects and music come from.
*   **[tools/store_art/README.md](tools/store_art/README.md)**: refreshing README screenshots and store graphics.

## Working with AI agents

*   **[AGENTS.md](AGENTS.md)** is the entry point for every agent (Claude Code, Gemini, Antigravity, Jules).
*   **[.agent/rules/](.agent/rules/INDEX.md)** holds the coding standards by area; `.agent/workflows/` and `.agent/skills/` hold reusable procedures.

---

## Prohibited patterns

*   ❌ `viewModelScope` → ✅ `componentScope`
*   ❌ `java.*` / `android.*` in shared code → ✅ `kotlinx.*` or an interface with platform implementations
*   ❌ Hardcoded strings → ✅ `Res.string.my_key`
*   ❌ Hardcoded colours and fonts → ✅ `PokerTheme` tokens
*   ❌ `!!` → ✅ `requireNotNull()` or `?.`
*   ❌ Mutable collections in state → ✅ `kotlinx.collections.immutable`
*   ❌ `ConstraintLayout` in Compose → ✅ `Column`, `Row`, `Box`
*   ❌ Logic in UI → ✅ the component, a use case, or `GameReducer`
