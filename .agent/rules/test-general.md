---
trigger: glob
globs: "**/*Test.kt"
---

# Testing Standards

## Where tests live
| Code | Source set | Run with |
| :--- | :--- | :--- |
| Game rules, use cases | `shared/core/src/commonTest` | `./gradlew :shared:core:jvmTest` |
| Balance simulation | `shared/core/src/jvmTest/.../balance` | `./gradlew :shared:core:jvmTest --tests '*Balance*'` |
| Repositories, DAOs | `shared/data/src/commonTest` | `./gradlew :shared:data:jvmTest` |
| Components | `sharedUI/src/commonTest` | `./gradlew :sharedUI:jvmTest` |
| Compose rendering, frame cost | `sharedUI/src/jvmTest` | `./gradlew :sharedUI:jvmTest` |

`./mm.py test jvm` runs all three on the JVM; `./mm.py test` (or `all`) adds the iOS simulator run (macOS only, slower).

## Stack
- **kotlin.test** assertions, `runTest` for coroutines.
- **Turbine** for `Flow`, `StateFlow`, and `Channel` assertions.
- **Mokkery** for mocks (`mock<T>()`, `every`/`everySuspend`, `verify`/`verifySuspend`).
- **Decompose** `LifecycleRegistry` for components ([test-decompose.md](test-decompose.md)).
- **Kermit**: `Logger(StaticConfig())`.

## Style
- Test names in backticks describe the behaviour: `` `mismatch in Time Attack costs two seconds` ``.
- Test rules through `GameReducer` directly; it is pure and needs no coroutines.
- One behaviour per test; arrange, act, assert.
