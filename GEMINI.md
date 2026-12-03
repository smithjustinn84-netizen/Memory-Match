# 🧠 Memory-Match: Architecture & Intelligence (GEMINI.md)

This document is the **Pure Source of Truth** for the "Brain" of Memory-Match. 
For CLI usage and routing, see **[AGENTS.md](AGENTS.md)**.
For coding standards, see **[Rules Index (.agent/rules/INDEX.md)](.agent/rules/INDEX.md)**.

---

## 🚀 1. Architecture Overview (Local-First)

Memory-Match follows a **Modular-Core** strategy:

- **UI Layer (`sharedUI`)**: Compose Multiplatform + Decompose (lifecycle-aware).
- **Core Layer (`shared:core`)**: The "Brain". A pure `GameReducer` run by `GameStateMachine`.
- **Data Layer (`shared:data`)**: The "Memory". Room KMP (local persistence).
- **DI**: Metro 1.5+ (compile-time graph; `@Inject`, `@Provides`, `AppGraph`).

---

## 🧪 2. Game Engine (`:shared:core`)

- **Pure reducer**: `GameReducer.reduce(snapshot, action, random)` returns the next `GameSnapshot`, the `GameEffect`s and any `GameCommand`s. All rules live here; test them directly in `GameReducerTest`.
- **Thin host**: `GameStateMachine` reduces actions one at a time, publishes state, delivers effects, runs commands (timer, delayed actions) and saves.
- **Every UI event** maps to a `GameAction`.
- **Heat logic**: managed in the reducer for visuals and haptics.
- Details and flows: **[docs/GAME_ENGINE.md](docs/GAME_ENGINE.md)**.

---

## 🤖 3. Agent Intelligence Guide

*   **Logic Refactoring**: Analyze `:shared:core` and the `StateMachine` implementation.
*   **Feature Creation**: Follow the **[Feature Creation Checklist](.agent/rules/feature-creation.md)**.
*   **Verification**: Always use `./mm.py done` to verify formatting and linting.

---
*Last Updated: December 2026*
