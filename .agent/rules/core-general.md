---
trigger: always_on
---

# General Project Protocol

Architecture, commands, scope, and VCS rules live in `AGENTS.md` and `GEMINI.md`. This file holds the code-level guardrails that apply everywhere.

## Kotlin & KMP
- **Default to `commonMain`.** Drop to `androidMain`, `iosMain`, or `jvmMain` only for platform APIs. Prefer `interface` + Metro DI over `expect/actual` (reserve `expect/actual` for thin bridges like the Room constructor).
- **Imports**: no wildcard imports (Detekt fails on them) and no fully qualified names in code (use import aliases on clashes).
- **Time**: inject `kotlin.time.Clock` / `TimeSource.Monotonic` and use `kotlin.time.Duration` (no `System.currentTimeMillis()` or raw `Long` ms). Use `kotlinx-datetime` only for calendar dates (Daily Challenge).
- **Logging**: use `co.touchlab.kermit.Logger` via constructor injection or `LocalAppGraph.current.logger`. No `println`, `System.out.println`, or `printStackTrace()`.
- **Compose**: strong skipping is on (avoid `@Stable` boilerplate); use `kotlinx.collections.immutable` (`PersistentList`/`PersistentMap`/`PersistentSet`) in UI state; prefer `Modifier.Node` over `composed {}`; defer animated reads to `graphicsLayer`/`drawBehind`.

## Prohibited patterns
- `viewModelScope` -> use `componentScope` (Decompose lifecycle scope).
- `java.*` / `android.*` in shared code -> use `kotlinx.*` or an `interface` + DI.
- Koin or any runtime service locator -> use Metro (`@Inject`, `@Provides`, `AppGraph`).
- Hardcoded user-facing strings -> `Res.string.my_key` (`shared/core/src/commonMain/composeResources/values/strings.xml`).
- Hardcoded colours or fonts -> `PokerTheme` tokens.
- `!!` -> `requireNotNull` or `?.`.
- Game logic in UI -> `GameReducer`, a use case, or the component.
- `ConstraintLayout` -> `Column`, `Row`, `Box`.
- Swallowing `CancellationException` -> rethrow it when catching `Exception`/`Throwable` in coroutines:
  ```kotlin
  try { ... } catch (e: Exception) { if (e is CancellationException) throw e; ... }
  ```
