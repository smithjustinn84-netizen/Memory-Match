---
trigger: model_decision
description: Checklist for adding or reworking a screen, component, use case or repository
---

# Feature Checklist

The game is feature-complete: new gameplay is out of scope. Use this checklist when reworking a screen, splitting a component, or adding a use case or repository during cleanup.

## 1. Domain (`:shared:core`)
- [ ] **Models** in `domain/models/`.
- [ ] **Game rules** go in `GameReducer` (and its helpers in `domain/services/`), never in a component. Other screens use use cases in `domain/usecases/<area>/`.
- [ ] **Repository interface** in `domain/repositories/`.

## 2. Data (`:shared:data`)
- [ ] **Repository implementation** in `data/repositories/`, `@Inject` with `@ContributesBinding(AppScope::class)`.
- [ ] **Persistence** if needed: entity, DAO and migration (see [data-room.md](data-room.md)).
- [ ] **Networking**: there is none. Adding it is an architecture decision; write an ADR in `docs/adr/` first.

## 3. UI (`:sharedUI`, `ui/<feature>/`)
- [ ] `XComponent` interface and `DefaultXComponent` implementation.
- [ ] `XContent` composable, using `PokerTheme` tokens and shared components (`PokerButton`, `AppCard`).
- [ ] `XModels.kt` for UI state (immutable collections) and events, if the screen needs them.
- [ ] Strings in `composeResources/values/strings.xml`.

## 4. Integration
- [ ] **DI**: pass the component only what it uses (see [di-metro.md](di-metro.md)); add new dependencies to `MokkeryTestContext`.
- [ ] **Navigation**: add a `Config` and `Child` in `RootComponent`.

## 5. Verification
- [ ] Rule changes: `GameReducerTest` (and `GameStateMachineCharacterizationTest` if effects change).
- [ ] Component tests: `XComponentTest` extending `BaseComponentTest`.
- [ ] Use case and repository tests.
- [ ] `./mm.py done`, then `./mm.py build desktop` to check the Metro graph.
