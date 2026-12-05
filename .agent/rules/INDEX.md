# Rules Index

Pick the rules for the area you are changing. Each file's front matter says when tools such as Antigravity load it automatically (`always_on`, a file glob, or `model_decision`).

## 1. Always on
*   **[Core General](core-general.md)**: KMP, Kotlin idioms, Kermit logging, Compose basics, prohibited patterns.

## 2. Architecture & data
*   **[DI Metro](di-metro.md)**: Metro, `AppGraph`, providers and platform graphs.
*   **[Data Room](data-room.md)**: Room KMP, migrations, database and DAO wiring.

## 3. UI (`:sharedUI`)
*   **[UI Compose](ui-compose.md)**: theme, layout, state, audio/haptics events, accessibility and resources.
*   **[UI Android](ui-android.md)**: activity, `Context`, platform services.
*   **[UI iOS](ui-ios.md)**: Xcode project, interop, platform services.

## 4. Testing & quality
*   **[Test General](test-general.md)**: where tests live, stack, and how to run them.
*   **[Test Decompose](test-decompose.md)**: component tests (`BaseComponentTest`, `MokkeryTestContext`).
*   **[Core Linting](core-linting.md)**: Spotless + ktlint, Detekt.

## 5. Build & workflows
*   **[Build Gradle](build-gradle.md)**: `gradle.properties` and dependency rules.
*   **[Feature Checklist](feature-creation.md)**: layers to touch when reworking a screen or adding a use case.
*   **[Shop Economy](shop-economy.md)**: pricing shop items, payouts.

Workflows in [`../workflows/`](../workflows) (`verify-all`, `new-component`) and skills in [`../skills/`](../skills) build on these rules.
