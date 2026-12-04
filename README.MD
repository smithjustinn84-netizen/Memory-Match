<p align="center">
  <img src="screenshots/hero.jpg" width="100%" alt="Memory Match title on green felt beside three phone screens: the lobby, a board mid-game, and Heat Mode">
</p>

# 🧩 Memory-Match: Blackjack Edition

[![Kotlin 2.5.0](https://img.shields.io/badge/Kotlin-2.5.0-purple?logo=kotlin)](https://kotlinlang.org/)
[![Compose Multiplatform 1.13.0](https://img.shields.io/badge/Compose_Multiplatform-1.13.0-blue?logo=jetpackcompose)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

**A high-performance, cross-platform memory game built with Kotlin Multiplatform, showcasing modern 2026 development standards.**

Memory-Match is not just a game; it's a reference implementation for **Clean Architecture**, **Modular Design**, and **AI-Agentic Development** in the Kotlin ecosystem. It features a unique **Casino/Poker theme**, combining classic memory mechanics with high-stakes "Heat" systems and dynamic dealer commentary.

---

## 🚀 Platform Matrix

| Platform    | Tier     | Implementation                          | Stability              |
| :---------- | :------- | :-------------------------------------- | :--------------------- |
| **Android** | Tier 1   | Native via Jetpack Compose & Material 3 | Stable                 |
| **iOS**     | Tier 1   | Compose Multiplatform (UIKit Interop)   | Beta                   |
| **Desktop** | Dev Only | Compose for Desktop (JVM)               | Internal (Dev Harness) |

---

## 📸 Experience the UI

The "Card Room" look: deep felt, brass gold and ivory card stock, set in Fraunces, Inter and JetBrains Mono.

<p align="center">
  <img src="screenshots/start.png" width="180" alt="Start lobby on green felt with the Memory Match title cards, a mahogany tray of difficulty poker chips, the Time Attack and Daily Challenge selector, and the gold Start new game button">
  <img src="screenshots/game.png" width="180" alt="4x4 board of Classic Oxblood card backs under the mahogany HUD showing time, pot and score, with the pairs progress bar below">
  <img src="screenshots/match.png" width="180" alt="Gameplay with two pairs cleared, a face-up Queen of Clubs, the dealer saying Eagle eyes!, a +4s time gain and a 2x combo">
  <img src="screenshots/results.png" width="180" alt="Game Complete casino receipt after a Heat Mode run, with the score breakdown, a 207-chip payout and a New high score stamp">
</p>
<p align="center">
  <img src="screenshots/settings.png" width="180" alt="Settings screen with card back and symbol style pickers, the sound effects slider, game music and memory peek toggles">
  <img src="screenshots/high-scores.png" width="180" alt="High Scores screen filtered to Time Attack and Casual Player, listing the top three scores with time and moves">
  <img src="screenshots/shop.png" width="180" alt="The Shop with the chip balance, a free chips rewarded ad card, and card faces to equip or buy">
</p>

---

## 🎮 Gameplay & Features

Memory-Match goes beyond a simple card game by introducing high-stakes mechanics and a dynamic "Heat" system that rewards precision and speed.

### 🕹️ Game Modes
*   **Time Attack**: Race against the clock! Every match rewards you with extra seconds, while mismatches penalize your remaining time. How long can you survive?
*   **Daily Challenge**: A unique, fixed puzzle generated every 24 hours. Everyone gets the same board each day; your best scores are kept on the device. Includes **Daily Mutators** such as **Blackout** (halves mismatch face-up time) and **Mirage** (swaps 2 unmatched cards every 5 moves).

### 🔥 Combo-Driven "Heat" System
Success breeds intensity. By matching multiple pairs in quick succession, you build a **Combo Multiplier**.
*   **Activation**: Reach a `3x` combo to trigger **Heat Mode**. Keep it going to a `7x` combo and you hit **The Nuts**, with its own sound and effect but no extra points (the winning match never counts, so it needs a board of at least eight pairs).
*   **Visual Transformation**: The felt cross-fades from green to ember red, with amber accents and coal-black card backs.
*   **Tactile Feedback**: Haptics become significantly more pronounced, making every match feel explosive.
*   **Rewards**: In Time Attack every match adds time: 3 seconds, or 4 once a combo is running. A mismatch costs 2 seconds, so a run lives on accuracy.

### ✨ Key Features
*   **The Shop**: Spend your hard-earned chips on exclusive **Card Backs** (11 themes), **Card Faces** (6 skins), and **Power-up Features** (**Four Color Deck**, **Heat Shield**, **Third Eye**) to customize your deck and gameplay, then switch between unlocked cosmetics in Settings.
*   **Peek Mode**: Get a 3-second look at the cards before the game starts (toggle in Settings).
*   **Poker-Style Commentary**: A dealer who comments on your play ("River magic!", "Good Pot Odds!", "Flopped a set!").
*   **Card Room Audio**: Sound effects and adaptive music (lounge, calm and Heat tracks that crossfade) generated with [fal.ai](https://fal.ai), played with overlapping voices on Android (SoundPool) and iOS (AVAudioPlayer pools). The match sound climbs in pitch with the combo.
*   **Heat Effects**: A flame shader rises behind the board in Heat Mode; the menu screens (Settings, Shop, Stats) use a slow aurora background.
*   **Tactile Haptics**: Haptic feedback for every interaction (UIKit feedback generators on iOS, VibratorManager on Android), stronger in Heat Mode.
*   **State Persistence**: Your progress is automatically saved locally using **Room KMP**, allowing you to resume any game exactly where you left off.
*   **Deep-Linked Replays**: Copy a link to the current deal (`memorymatch://game?mode=...&pairs=...&seed=...`); opening it replays the same card layout. Daily Challenge links ignore the seed, since everyone already shares that board.
*   **Rewarded Ads** (Android): watch an ad to double a finished game's chips, or to earn chips in the Shop. iOS has no ads SDK linked yet, and both platforms still use Google's test IDs.
*   **Stats & High Scores**: Best score, fastest time and games played for each difficulty, plus a leaderboard per mode and difficulty with score, time and moves.
*   **Debug Menu**: A debug screen (`DebugContent`) in debug builds on every platform, for testing rewarded ads and the player economy.

---

## 🏗 Modular Architecture

The project follows a **Local-First, Modular-Core** strategy, ensuring that 95% of business logic remains shared while maintaining platform-specific performance.

```mermaid
graph TD
    subgraph UI_Layer [sharedUI]
        direction TB
        UI[Compose Multiplatform UI]
        C[Decompose Components]
    end

    subgraph Core_Layer [shared:core]
        GSM[GameStateMachine]
        GR[GameReducer]
        Domain[Domain Models & UseCases]
    end

    subgraph Data_Layer [shared:data]
        DB[Room KMP Database]
        Repo[Repositories]
    end

    subgraph Platforms [App Modules]
        Android[androidApp]
        iOS[iosApp]
        Desktop["desktopApp (Dev Only)"]
    end

    UI --> C
    C --> GSM
    GSM --> GR
    GR --> Domain
    C --> Repo
    Repo --> DB

    Android --> UI_Layer
    iOS --> UI_Layer
    Desktop --> UI_Layer
```

### 🧠 Modern 2026 Idioms
- **Metro DI**: Compile-time dependency injection (`@Inject`, `@Provides`, `@SingleIn(AppScope::class)`, `AppGraph`) with zero runtime reflection.
- **Strong Skipping**: Optimized for Compose Multiplatform performance using `kotlinx.collections.immutable`.
- **K2 Compiler Flow**: Fully optimized for the K2 compiler, ensuring sub-second incremental build times.
- **Local-First Data**: Powered by **Room KMP**, providing a seamless offline-first experience.
- **AI-Native**: Designed to be navigated and extended by both humans and AI agents (see `AGENTS.md`).

---

## 🏛 Architecture (MVI + Component-Based)

We use a **Component-Based MVI** pattern powered by **Decompose**, ensuring strict state management and lifecycle awareness.

| Layer          | Responsibility             | Implementation                                               |
| :------------- | :------------------------- | :----------------------------------------------------------- |
| **Presentation**| UI & Platform Interop      | Compose Multiplatform (`@Composable`)                        |
| **Navigation**  | Lifecycle & Backstack      | Decompose Components (e.g., `GameComponent`)                 |
| **Logic**       | State Machine & Pure Rules | `GameStateMachine`, pure `GameReducer`, Domain Services (`MutatorEngine`, etc.) |
| **Data**        | Persistence                | Room KMP, Repositories                                       |

### 🔄 Unidirectional Data Flow (UDF)

1.  **State Exposure**: Components expose a single, immutable `StateFlow<UIState>` that the UI observes.
2.  **User Intent**: The UI communicates user actions (e.g., `onFlipCard`) by calling methods on the Component, which are dispatched to the `GameStateMachine`.
3.  **Pure Reduction**: `GameStateMachine` delegates state transitions to `GameReducer.reduce(snapshot, action, random)`, producing the next `GameSnapshot`, `GameEffect`s, and `GameCommand`s.
4.  **Side Effects**: One-time ephemeral events (sounds, haptics) are broadcast via a `SharedFlow` to be collected by the UI.
5.  **Game Engine**: Deep dive into the mechanics in **[GAME_ENGINE.md](docs/GAME_ENGINE.md)**.

---

## 📦 Module Responsibilities

| Module           | Responsibility                                                                             |
| :--------------- | :----------------------------------------------------------------------------------------- |
| `:shared:core`   | The "Brain". Contains domain models, pure `GameReducer`, `GameStateMachine`, and use cases.|
| `:shared:data`   | The "Memory". Room entities, DAOs and repository implementations (each platform builds the database in `sharedUI`). |
| `:sharedUI`      | The "Body". All `Compose` UI, `Decompose` components, and platform abstractions.           |
| `:androidApp`    | Android entry point, `AndroidManifest`, and specific platform initialization.              |
| `iosApp/`        | Xcode project (not a Gradle module) hosting the shared UI on iOS.                          |
| `:desktopApp`    | Development-only JVM harness (UI inspection & JVM testing; no-op audio/haptics/ads).       |

---

## 🛠 Tech Stack (2026 Standard)

| Layer           | Technology                | Version     | Key Benefit                                         |
| :-------------- | :------------------------ | :---------- | :-------------------------------------------------- |
| **Language**    | **Kotlin**                | 2.5.0       | K2 Mode, Multi-dollar strings, KMP-first            |
| **UI**          | **Compose Multiplatform** | 1.13.0      | Adaptive layouts, Shared Resources, Skiko Rendering |
| **Collections** | **Immutable Collections** | 0.5.2       | Optimized Strong Skipping support for Compose       |
| **DI**          | **Metro**                 | 1.6.1       | Compile-time dependency graph, KMP-native           |
| **Navigation**  | **Decompose**             | 3.6.2       | Lifecycle-aware, platform-agnostic navigation       |
| **Persistence** | **Room (KMP)**            | 2.8.5       | Type-safe SQLite, Bundled Drivers                   |
| **Testing**     | **Turbine + Mokkery**     | 1.2.1 / 3.7.0 | Flow-first testing, KSP-based mocking             |

---

## 🛠 Built With

Memory-Match is developed using modern AI-first tooling and professional IDEs:
- **Google Antigravity**: For advanced agentic coding and architectural orchestration.
- **Android Studio**: The primary development environment for Kotlin Multiplatform.
- **Gemini**: Powering AI-assisted development, brainstorming, and code generation.
- **Google AI Studio**: For rapid prototyping and testing of generative AI models.
- **Warp Terminal**: The intelligent terminal for modern development workflows.


---

## 🧪 Testing Strategy

Quality is baked into the foundation. We use a multi-layered testing approach to ensure stability across platforms.

### 🛠 Test Suite
- **Shared Domain & Data**: Logic is tested in `commonTest` using **Mokkery** for mocking and **Turbine** for asynchronous Flow validation.
- **Component Tests**: Decompose components are tested in isolation, validating state transitions and side effects.
- **Game Rules**: `GameReducerTest` tests the pure reducer directly; `GameStateMachineCharacterizationTest` records full effect sequences through the host.
- **Balance**: `shared/core/src/jvmTest/.../balance/` simulates players of different skill through the real reducer (see [docs/balance](docs/balance/README.md)).
- **Rendering**: `sharedUI/src/jvmTest` renders card art, icons, textures and the splash transition headlessly; `GamePerformanceTest` counts redraws per frame.

### 🚀 Running Tests
```bash
# Game logic, data, components and rendering on the JVM (the quick check)
./mm.py test jvm

# The same suites on the JVM and the iOS simulator
./mm.py test

# One class
./gradlew :sharedUI:jvmTest --tests "*StatsComponentTest*"
```

The app modules have no tests of their own.

---

## 🔍 Static Analysis & Formatting (Spotless + Detekt)

We use **Spotless** (with `ktlint` and Compose rules) for consistent formatting and **Detekt** for static analysis across all KMP modules.

### 🚀 Usage Commands

| Command                           | Description                                                       |
| :-------------------------------- | :---------------------------------------------------------------- |
| `./mm.py lint`                    | Runs Spotless check and Detekt analysis across the codebase.      |
| `./mm.py lint --fix`              | Auto-formats with Spotless and runs Detekt.                       |
| `./gradlew spotlessApply`         | Automatically formats Kotlin and Gradle files via ktlint.         |
| `./gradlew detekt`                | Runs Detekt analysis on all source sets and generates reports.    |
| `./gradlew detektBaseline`        | Generates or updates the baseline file to ignore existing issues. |

### 📊 Configuration & Reports
- **Config File**: Located at `config/detekt/detekt.yml`. This file defines the rules and severity levels.
- **Reports**: Generated in `build/reports/detekt/` in HTML, XML, SARIF, and Markdown formats.
- **Baselines**: Issues recorded in `config/detekt/baseline.xml` are suppressed, allowing you to focus on new technical debt.

---

## 📊 Code Coverage (Kover)

We use **Kotlinx Kover** to measure and enforce test coverage across our KMP modules (`minBound(60)` currently configured in `build.gradle.kts`, with a long-term goal of 80%+ for business logic).

### 🚀 Usage Commands

| Command                     | Description                                                  |
| :-------------------------- | :----------------------------------------------------------- |
| `./mm.py coverage [--open]` | Generates the Kover report; `--open` opens it in a browser.  |
| `./gradlew koverHtmlReport` | Generates a comprehensive HTML coverage report.              |
| `./gradlew koverVerify`     | Verifies that the code coverage meets the defined threshold. |
| `./gradlew koverXmlReport`  | Generates an XML report (useful for CI/CD integration).      |

---

## 🤖 AI-Agentic Development

This repository is **Agent-Ready**, designed to be seamlessly navigated and extended by AI coding assistants.

- **[AGENTS.md](AGENTS.md)**: the entry point for every agent: scope, the `mm.py` CLI, the Card Room design system, how to verify changes, and Jujutsu version control. Claude Code, Jules and others read it directly.
- **[GEMINI.md](GEMINI.md)**: the architecture brief (modules, engine, DI, data). Gemini CLI loads it with `.gemini/GEMINI.md`.
- **[.agent/rules](.agent/rules/INDEX.md)**: coding standards by area, with front matter that tells Antigravity when to load each one. `.agent/workflows/` and `.agent/skills/` hold reusable procedures.

---

## ⚙️ Setup & Developer Experience (DX)

### Prerequisites
- **Android Studio** or **IntelliJ IDEA** (with AGP 9.5+ and KMP support)
- **JDK 21** (Azul Zulu recommended)
- **Xcode** (latest stable, for iOS builds)

### Quick Start & `mm.py` CLI
```bash
# Clone the repository
git clone https://github.com/smithjustinn/Memory-Match.git

# Check development environment health
./mm.py doctor

# Validate environment & run tests
./gradlew check
./mm.py test

# Run the Android app
./gradlew :androidApp:installDebug

# Run the Desktop dev harness (no-op sound/haptics/ads)
./gradlew :desktopApp:run

# Build for Android, iOS simulator, or Desktop
./mm.py build android
./mm.py build ios
./mm.py build desktop

# Format, lint, and prepare commit
./mm.py done
```

### Licence
The code is released under the [MIT License](LICENSE). The fonts below keep their own licence.

### Fonts
The app bundles [Fraunces](https://fonts.google.com/specimen/Fraunces), [Inter](https://fonts.google.com/specimen/Inter) and [JetBrains Mono](https://fonts.google.com/specimen/JetBrains+Mono), each under the SIL Open Font License 1.1. The licence texts ship with the app in [`sharedUI/src/commonMain/composeResources/files/licenses/`](sharedUI/src/commonMain/composeResources/files/licenses).

---

## 🤝 Contribution Guidelines

We adhere to the **Kotlin 2.5+ Clean Architecture** guidelines.
1. **Consistency**: Check `AGENTS.md` for the latest coding standards.
2. **UI First**: All UI components must reside in `sharedUI/commonMain` unless platform-specific interop (e.g., Apple HealthKit) is required.
3. **State Management**: Maintain Unidirectional Data Flow using Decompose Components.
4. **Commits**: Follow [Conventional Commits](https://www.conventionalcommits.org/).

---
*Developed with ❤️ and Kotlin Multiplatform.*