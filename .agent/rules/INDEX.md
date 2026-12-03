# Rules Index

Pick the rules for the area you are changing. Each file's front matter says when tools such as Antigravity load it automatically (`always_on`, a file glob, or `model_decision`).

## 1. Always on
*   **[Core General](core-general.md)**: scope, build protocol, stack, prohibited patterns.

## 2. Kotlin & architecture
*   **[Core Kotlin](core-kotlin.md)**: imports, idioms, time APIs.
*   **[Core KMP](core-kmp.md)**: source sets, interfaces over `expect/actual`.
*   **[Core Logging](core-logging.md)**: Kermit, no `println`.
*   **[DI Metro](di-metro.md)**: Metro, `AppGraph`, providers and platform graphs.

## 3. UI (`:sharedUI`)
*   **[UI Compose](ui-compose.md)**: theme, layout, state, audio/haptics events, accessibility.
*   **[UI Resources](ui-resources.md)**: strings, drawables and fonts via `Res`.
*   **[UI Android](ui-android.md)**: activity, `Context`, platform services.
*   **[UI iOS](ui-ios.md)**: Xcode project, interop, platform services.

## 4. Data
*   **[Data Room](data-room.md)**: Room KMP, migrations, database and DAO wiring.

## 5. Testing & quality
*   **[Test General](test-general.md)**: where tests live and how to run them.
*   **[Test Turbine](test-turbine.md)**: flows and state.
*   **[Test Mokkery](test-mokkery.md)**: mocking.
*   **[Test Decompose](test-decompose.md)**: component tests.
*   **[Core Linting](core-linting.md)**: Spotless + ktlint, Detekt.

## 6. Build & workflows
*   **[Build Gradle](build-gradle.md)**: `gradle.properties` and dependency rules.
*   **[Feature Checklist](feature-creation.md)**: layers to touch when reworking a screen or adding a use case.
*   **[Shop Economy](shop-economy.md)**: pricing shop items, payouts.

Workflows in [`../workflows/`](../workflows) (`verify-all`, `new-component`) and skills in [`../skills/`](../skills) build on these rules.
