---
trigger: always_on
globs: ["**/*"]
---

# General Project Protocol

## 0. Before writing code
1. **Scope**: the game is feature-complete. Cleanup, polish, artwork and balance only; no new modes or mechanics.
2. **Versions**: read `gradle/libs.versions.toml` (Kotlin K2, Compose Multiplatform, Metro, Decompose, Room). Don't assume older APIs.
3. **Commits**: Conventional Commits (`feat:`, `fix:`, `chore:`, `refactor:`, `docs:`), made with `jj`, not git.
4. **Builds**: never run `assemble` on a KMP module.

## Gradle build protocol
- **Prohibited**: `./gradlew :sharedUI:assemble` (it builds every iOS, Android and JVM target).
- **Preferred**:
    - Fast compile check: `./mm.py build metadata` (`:sharedUI:compileCommonMainKotlinMetadata`).
    - Platform compile, including the Metro graph: `./mm.py build desktop` or `./mm.py build android`.
    - Tests: `./mm.py test jvm`, or one module such as `./gradlew :shared:core:jvmTest`.

## 1. Tech stack
- **UI**: Compose Multiplatform
- **DI**: Metro (compile-time)
- **Navigation**: Decompose
- **DB**: Room KMP
- **Network**: none; the app is offline-only
- **Logging**: Kermit
- **Testing**: kotlin.test, Turbine, Mokkery

## 2. Compose
- **Strong skipping** is on; avoid `@Stable` boilerplate.
- **Collections**: `kotlinx.collections.immutable` (`persistentListOf()`, `persistentMapOf()`) in UI state.
- **Modifiers**: prefer `Modifier.Node` over `composed {}`.
- **State reads**: defer animated values to the layout or draw phase (`graphicsLayer`, `drawBehind`).

## Prohibited patterns
- `viewModelScope` -> use `componentScope` (Decompose lifecycle scope).
- `java.*` / `android.*` in shared code -> use `kotlinx.*` or `expect/actual`.
- `expect/actual` for complex logic -> use an `interface` + DI.
- Koin or any runtime service locator -> use Metro (`@Inject`, `@Provides`, `AppGraph`).
- Hardcoded user-facing strings -> `Res.string.my_key`.
- Hardcoded colours or fonts -> `PokerTheme` tokens.
- `!!` -> `requireNotNull` or `?.`.
- Game logic in UI -> `GameReducer`, a use case, or the component.
- `ConstraintLayout` -> `Column`, `Row`, `Box`.
- Swallowing `CancellationException` -> rethrow it when catching `Exception` or `Throwable` in coroutines.
  ```kotlin
  try { ... } catch (e: Exception) { if (e is CancellationException) throw e; ... }
  ```
