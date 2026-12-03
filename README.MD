<p align="center">
  <img src="screenshots/hero.jpg" width="100%" alt="Memory Match Hero Banner">
</p>

# 🧩 Memory-Match: Blackjack Edition

[![Kotlin 2.5.0](https://img.shields.io/badge/Kotlin-2.5.0-purple?logo=kotlin)](https://kotlinlang.org/)
[![Compose Multiplatform 1.13.0](https://img.shields.io/badge/Compose_Multiplatform-1.13.0-blue?logo=jetpackcompose)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](https://opensource.org/licenses/MIT)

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
  <img src="screenshots/start.png" width="180" alt="Start lobby screen with textured green felt, difficulty poker chips, Time Attack and Daily Challenge selector, and Start new game button">
  <img src="screenshots/game.png" width="180" alt="4x4 game board with Filigree card backs, top HUD showing time, pot, and score, and bottom pairs progress bar">
  <img src="screenshots/match.png" width="180" alt="Active gameplay showing matched pairs with gold shimmer, flipped Jack of Diamonds, dealer commentary bubble, and 2x combo pill">
  <img src="screenshots/results.png" width="180" alt="Game Complete casino receipt overlay in Heat mode showing score breakdown, chip payout, and new high score stamp">
</p>
<p align="center">
  <img src="screenshots/settings.png" width="180" alt="Settings screen with card back style and symbol style pickers, audio sliders, and memory peek toggle">
  <img src="screenshots/high-scores.png" width="180" alt="High Scores screen filtered by Time Attack and difficulty showing top score, time, and moves">
  <img src="screenshots/shop.png" width="180" alt="The Shop screen showing chip balance, rewarded ad card, and unlockable card faces">
</p>

---

## 🎮 Gameplay & Features

Memory-Match goes beyond a simple card game by introducing high-stakes mechanics and a dynamic "Heat" system that rewards precision and speed.

### 🕹️ Game Modes
*   **Time Attack**: Race against the clock! Every match rewards you with extra seconds, while mismatches penalize your remaining time. How long can you survive?
*   **Daily Challenge**: A unique, fixed puzzle generated every 24 hours. Everyone gets the same board each day; your best scores are kept on the device. Includes **Daily Mutators** such as **Blackout** (halves mismatch face-up time) and **Mirage** (swaps 2 unmatched cards every 5 moves).

### 🔥 Combo-Driven "Heat" System
Success breeds intensity. By matching multiple pairs in quick succession, you build a **Combo Multiplier**.
*   **Activation**: Reach a `Combo x4` or higher to trigger **Heat Mode**.
*   **Visual Transformation**: The felt cross-fades from green to ember red, with amber accents and coal-black card backs.
*   **Tactile Feedback**: Haptics become significantly more pronounced, making every match feel explosive.
*   **Rewards**: High combos in Time Attack grant massive "Mega Bonus" time gains, essential for high-score runs.

### ✨ Key Features
*   **The Shop**: Spend your hard-earned chips on exclusive **Card Backs** (11 themes), **Card Faces** (6 skins), and **Power-up Features** (**Four Color Deck**, **Heat Shield**, **Third Eye**) to customize your deck and gameplay, then switch between unlocked cosmetics in Settings.
*   **Peek Mode**: Get a quick glimpse of the cards before the game starts (if enabled).
*   **Poker-Style Commentary**: A dynamic Dealer personality providing context-aware commentary ("River Magic!", "Pot Odds!", "All In!") based on your gameplay.
*   **High-Fidelity Audio**: Custom **Polyphonic Sound Engine** supporting simultaneous SFX playback (iOS/Android) and rich environmental audio.
*   **Aurora Ambient Effects**: Beautiful, procedural "Northern Lights" background effects that react to game state and "Heat" levels.
*   **Tactile Haptics**: Professional grade, platform-optimized haptic feedback (CoreHaptics on iOS, VibratorManager on Android) for every interaction.
*   **State Persistence**: Your progress is automatically saved locally using **Room KMP**, allowing you to resume any game exactly where you left off.
*   **Deep-Linked Replays**: Share specific game configurations via deep links (`memorymatch://game?seed=...`). Every game generates a unique seed for sharing exact card layouts.
*   **Rewarded Ads**: Integrated "Panic Button" in Time Attack mode to gain bonus time by watching a rewarded ad (Android/iOS). See **[REWARDED_ADS_GUIDE.md](docs/REWARDED_ADS_GUIDE.md)**.
*   **Comprehensive Stats**: Track your best scores, fastest times, and total moves across all difficulty levels and game modes.
*   **Debug Menu**: Built-in debug screen (`DebugContent`) available in debug builds (`desktopApp` / Android debug) for testing rewarded ads and player economy.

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
| `:shared:data`   | The "Memory". Manages the `Room` database and repositories.                                |
| `:sharedUI`      | The "Body". All `Compose` UI, `Decompose` components, and platform abstractions.           |
| `:androidApp`    | Android entry point, `AndroidManifest`, and specific platform initialization.              |
| `:iosApp`        | iOS Swift entry point (UIKit wrapper) and Xcode project configuration.                     |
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
- **Platform Unit Tests**: Specific implementations (e.g., Room migrations, Android-specific logic) have dedicated tests in their respective modules.

### 🚀 Running Tests
You can run all tests across the entire project with a single command:
```bash
./mm.py test
```

Alternatively, run specific module tests:
- **Shared Module**: `./gradlew :sharedUI:allTests`
- **Android App**: `./gradlew :androidApp:testDebugUnitTest`
- **Desktop App**: `./gradlew :desktopApp:test`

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
| `./mm.py coverage`          | Generates and opens the Kover coverage report.               |
| `./gradlew koverHtmlReport` | Generates a comprehensive HTML coverage report.              |
| `./gradlew koverVerify`     | Verifies that the code coverage meets the defined threshold. |
| `./gradlew koverXmlReport`  | Generates an XML report (useful for CI/CD integration).      |

### 📚 Detailed Documentation
For more information on our coverage strategy, metrics, and best practices, please refer to:
- **[KOVER_COVERAGE_SUMMARY.md](docs/KOVER_COVERAGE_SUMMARY.md)**: A high-level overview of our coverage improvements.
- **[KOVER_COVERAGE_RESEARCH.md](docs/KOVER_COVERAGE_RESEARCH.md)**: In-depth research on KMP coverage, Kover limitations, and our coverage strategy.

---

## 🤖 AI-Agentic Development

This repository is **Agent-Ready**, designed to be seamlessly navigated and extended by AI coding assistants.

- **[AGENTS.md](AGENTS.md)**: Serves as the **Immutable Source of Truth** for the project. It outlines the architectural foundation, Metro DI & GameReducer patterns, and platform-specific constraints that agents must follow.
- **[.agent/rules](.agent/rules)**: Contains granular, context-specific instructions and linting rules (see **[INDEX.md](.agent/rules/INDEX.md)**). These rules ensure that AI-generated code adheres to the project's strict standards for Compose Multiplatform, Decompose, and Clean Architecture.

If you are using an AI coding assistant (like Cursor, Windsurf, or Antigravity), ensure it indexes these files to maintain high-quality, idiomatic contributions.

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