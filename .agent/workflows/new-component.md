---
description: Create a new Decompose component and its UI
---

# Create a New Component

For reworking or splitting screens during cleanup; the game takes no new gameplay features. Full checklist: [feature-creation.md](../rules/feature-creation.md).

## 1. Domain (`:shared:core`, if needed)
1. Models in `domain/models/`.
2. A use case in `domain/usecases/<area>/` for any logic the screen needs. Game rules go in `GameReducer`.

## 2. UI (`sharedUI/src/commonMain/.../ui/x/`)
1. `XComponent.kt` (interface).
2. `DefaultXComponent.kt` (implementation; coroutines in `componentScope`).
3. `XContent.kt` (`@Composable`, `PokerTheme` tokens).
4. `XModels.kt` for state and events, if needed.

## 3. Integration
1. Make new dependencies injectable with Metro and pass the component only what it uses (see [di-metro.md](../rules/di-metro.md)).
2. Add a `Config` and `Child` to `RootComponent`.

## 4. Tests
1. `XComponentTest.kt` extending `BaseComponentTest`.
2. Tests for any new use case.

## 5. Cleanup
// turbo
1. Run `./mm.py done`.
