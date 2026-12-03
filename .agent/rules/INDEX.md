# 📚 Rules Index: Project Standards

To maintain the high quality of the Memory-Match project, follow these specialized rules based on the area you are working on.

---

## 🏛️ 1. Core Architecture
*   **[Core General](core-general.md)**: High-level protocol, Kotlin/Compose versions, and prohibited patterns.
*   **[Core KMP](core-kmp.md)**: Shared code standards, `expect/actual` usage, and commonMain restrictions.
*   **[Core Kotlin](core-kotlin.md)**: Idiomatic Kotlin patterns (2026), DSL markers, and error handling.
*   **[Core Logging](core-logging.md)**: Standardizing Kermit 2.x for unified cross-platform logs.
*   **[DI Metro](di-metro.md)**: Compile-time dependency injection with Metro and the `AppGraph` interface.
*   **[DI Room Integration](di-room-integration.md)**: Specific patterns for injecting Room databases into shared logic.

---

## 🎨 2. UI Layer (sharedUI)
*   **[UI Compose](ui-compose.md)**: Compose Multiplatform best practices, state management, and modifiers.
*   **[UI Resources](ui-resources.md)**: Handing strings, images, and fonts via `Res`.
*   **[UI Android](ui-android.md)**: Platform-specific hooks for the Android application.
*   **[UI iOS](ui-ios.md)**: Platform-specific UI considerations for Swift/Compose interop.

---

## 💾 3. Data
*   **[Data Room](data-room.md)**: Persistence rules, migrations, and Room KMP usage.
*   **[Room Schema Sync](data-room-validation.md)**: Steps for every schema change (version bump, migration, migration test).

---

## 🧪 4. Testing & Quality
*   **[Test General](test-general.md)**: Overall testing strategy and suite organization.
*   **[Test Turbine](test-turbine.md)**: Validating Flows and state transitions.
*   **[Test Mokkery](test-mokkery.md)**: Compiler-plugin mocking standards.
*   **[Test Decompose](test-decompose.md)**: Specialized patterns for lifecycle-aware component testing.
*   **[Core Linting](core-linting.md)**: Detekt and Spotless configuration.
*   **[Quality](quality.md)**: Zero-tolerance lint policy and complexity limits.

---

## 🛠️ 5. Specialized Workflows
*   **[Feature Creation](feature-creation.md)**: Mandatory checklist for adding new components.
*   **[Gradle](build-gradle.md)**: `gradle.properties` and build script conventions.
*   **[Shop Economy](shop-economy.md)**: Adding items to the in-game shop.

---
*Always start with the Index before researching specific implementations.*
