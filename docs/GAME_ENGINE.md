# Card Game Engine Documentation

This document maps out the architecture, flow, and states of the Memory Match game engine.

## 1. Overview

The game engine is built on a **unidirectional data flow** architecture, often referred to as MVI (Model-View-Intent) or Redux-like.

*   **State**: Single source of truth, immutable.
*   **Actions**: Inputs/Intents that trigger state changes.
*   **Effects**: One-off side effects (sounds, vibration, navigation) emitted to the UI.
*   **Logic**: One pure function, `GameReducer.reduce(snapshot, action, random)`, returns the next snapshot, the effects and any commands (timers and delayed actions) for the host to run.

### Key Components

| Component              | Role                                                              | Location                                    |
| :--------------------- | :---------------------------------------------------------------- | :------------------------------------------ |
| **`GameReducer`**      | All game rules, as a pure function. No coroutines, clocks or I/O. | `shared/core/.../GameReducer.kt`            |
| **`GameSnapshot`**     | What the reducer reads and writes: game state, time, current scan. | `shared/core/.../GameReducer.kt`            |
| **`GameCommand`**      | Work the reducer asks the host to do later (timer, delays).       | `shared/core/.../GameReducer.kt`            |
| **`GameStateMachine`** | Thin host. Feeds actions to the reducer one at a time, publishes state, delivers effects, runs commands, saves. | `shared/core/.../GameStateMachine.kt`       |
| **`MemoryGameState`**  | Immutable data model representing the game state.                 | `shared/core/.../models/MemoryGameState.kt` |
| **`GameFactory`**      | Creates initial game state.                                       | `shared/core/.../services/GameFactory.kt`   |
| **`MatchEvaluator`**   | Evaluates card matches and flips.                                 | `shared/core/.../services/MatchEvaluator.kt`|
| **`ScoreKeeper`**      | Calculates scores and bonuses.                                    | `shared/core/.../services/ScoreKeeper.kt`   |
| **`MutatorEngine`**    | Applies game mutators (e.g., Daily Challenge).                    | `shared/core/.../services/MutatorEngine.kt` |
| **`GameAction`**       | Sealed class representing inputs (e.g., `FlipCard`, `Tick`).      | `shared/core/.../GameEvents.kt`             |
| **`GameEffect`**       | Sealed class representing outputs (e.g., `PlaySound`).            | `shared/core/.../GameEvents.kt`             |

---

## 2. Game State (`MemoryGameState`)

The `MemoryGameState` is an immutable data class. Key properties include:

*   **`cards`**: List of `CardState` (Face Up, Matched, Error, etc.).
*   **`mode`**: `TIME_ATTACK` or `DAILY_CHALLENGE`.
*   **`score`**: Current score.
*   **`comboMultiplier`**: Multiplier for consecutive matches (Heat Mode).
*   **`isDoubleDownActive`**: Flag for the high-risk/high-reward mode.
*   **`isGameOver` / `isGameWon`**: End-game flags.
*   **`config`**: `ScoringConfig` (points per match, penalties, etc.).

---

## 3. Game Flows

### 3.1 Card Flip Flow

This is the core interaction loop.

```mermaid
sequenceDiagram
    participant UI
    participant GSM as GameStateMachine
    participant Logic as GameReducer

    UI->>GSM: dispatch(FlipCard(id))
    GSM->>Logic: reduce(snapshot, FlipCard(id))
    Logic-->>GSM: (snapshot, effects, commands)

    alt 1st Card Flipped
        GSM->>GSM: Update State
        GSM->>UI: Effect(PlayFlipSound)
    else 2nd Card Flipped (Match Analysis)
        GSM->>GSM: Update State
        
        alt Match Success
            GSM->>UI: Effect(PlayMatchSound)
            GSM->>UI: Effect(VibrateMatch)
            opt The Nuts / Heat Mode
                GSM->>UI: Effect(PlayTheNutsSound / VibrateHeat)
            end
            opt Time Attack
                GSM->>GSM: Add Time Bonus
                GSM->>UI: Effect(TimeGain)
            end
            opt Game Won
                GSM->>GSM: Stop Timer, Apply Bonuses
                GSM->>UI: Effect(GameWon)
            end
        else Mismatch
            GSM->>UI: Effect(PlayMismatch)
            GSM->>UI: Effect(VibrateMismatch)
            GSM->>GSM: Command ScheduleMismatchReset(1s)

            note right of GSM: The host waits, then dispatches

            GSM->>GSM: dispatch(ProcessMismatch)
        end
    end
```

### 3.2 Process Mismatch Flow

Handles the cleanup after a failed match attempt.

```mermaid
graph TD
    A[Action: ProcessMismatch] --> B{Game Mode?}
    
    B -- Time Attack --> C[Apply Time Penalty]
    C --> D{Time <= 0?}
    D -- Yes --> E[State: Game Over]
    E --> F[Effect: PlayLoseSound]
    D -- No --> G[Continue]
    
    B -- Daily Challenge --> G
    
    G --> H[Logic: resetUnmatchedCards]
    H --> I[Cards: Face Down & Clear Error]
    I --> J[Update State]
```

### 3.3 Double Down Flow

A risk/reward mechanic where the player can double their points but risks instant loss on mismatch.

```mermaid
graph TD
    UI[UI: Double Down Button] -->|Action: DoubleDown| GSM[GameStateMachine]
    GSM -->|Logic: activateDoubleDown| Check{Eligible?}
    
    Check -- Yes --> Active[State: isDoubleDownActive = true]
    Active --> Effect[Effect: VibrateHeat]
    Effect --> Reveal[Reveal All Cards, same transition]
    Reveal --> Cmd[Command: ScheduleScanEnd]
    Cmd --> Hide[Action: EndScan hides them]
    
    Check -- No --> Ignore[No Change]

    subgraph "During Double Down"
        Match[Match] -->|Success| Keep[Keep Active / Score++]
        Mismatch[Mismatch] -->|Failure| GameOver[BUSTED: Game Over (Score 0)]
    end
```

---

## 4. Reducer and Host

`GameReducer` decides everything; `GameStateMachine` only runs it.

### Purity
*   The reducer takes a `GameSnapshot` and an action and returns a `GameTransition`. It never launches coroutines, waits or saves.
*   Randomness (Mirage swaps, dealer comments) comes in through a `Random` parameter, so a seeded game replays exactly.
*   Anything that has to happen later is returned as a `GameCommand`: `StartTimer`, `StopTimer`, `ScheduleMismatchReset` and `ScheduleScanEnd`.
*   Once the game is over every action is ignored except `EndScan`, so revealed cards still turn back over.
*   On load, `GameReducer.initialize` repairs a game saved mid-turn: a pending mismatch gets its reset (and Time Attack penalty) scheduled, and cards left up by an interrupted scan turn back over at once.

### Host
*   **Ordering**: actions go through one channel and are reduced one at a time, in the order they were dispatched.
*   **`GameTimer`**: runs on its own coroutine and dispatches `Tick`.
*   **Scans**: each scan gets an id in the snapshot. `EndScan` for an older scan is ignored, so a new scan simply supersedes the old one.
*   **Saving**: after each transition that changes the game or the time, the host saves through `GameStateSyncManager` (immediately for moves and game over, debounced otherwise).

### Effects System
Effects go through a buffered channel, so effects sent before the UI starts collecting are delivered rather than dropped. There is one collector, the game component.
1.  **One-off**: Effects are not re-played on configuration changes.
2.  **Decoupling**: The reducer handles *logic*, the UI handles *presentation* (audio, haptics).

### Tests
*   `GameReducerTest` tests rules directly, with no coroutines.
*   `GameStateMachineCharacterizationTest` records the full effect sequence of scripted games through the host.

## 5. Event Dictionary

Mapping of internal Domain Events to resulting Side Effects.

| Domain Event      | Resulting Effects                                             |
| :---------------- | :------------------------------------------------------------ |
| `CardFlipped`     | `PlayFlipSound`                                               |
| `MatchSuccess`    | `PlayMatchSound`, `VibrateMatch`, `TimerUpdate` (Time Attack) |
| `TheNutsAchieved` | `PlayTheNutsSound`, `VibrateMatch`, `TimerUpdate`             |
| `MatchFailure`    | `PlayMismatch`, `VibrateMismatch`                             |
| `GameWon`         | `PlayWinSound`, `VibrateMatch`, `GameWon`                     |
| `GameOver`        | `PlayLoseSound`, `GameOver`                                   |
