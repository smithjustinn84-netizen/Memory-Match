# Card Game Engine Documentation

This document maps out the architecture, flow, and states of the Memory Match game engine.

## 1. Overview

The game engine is built on a **unidirectional data flow** architecture, often referred to as MVI (Model-View-Intent) or Redux-like.

*   **State**: Single source of truth, immutable.
*   **Actions**: Inputs/Intents that trigger state changes.
*   **Effects**: One-off side effects (sounds, vibration, timer and score updates) emitted to the UI.
*   **Logic**: One pure function, `GameReducer.reduce(snapshot, action, random)`, returns the next snapshot, the effects and any commands (timers and delayed actions) for the host to run.

### Key Components

| Component              | Role                                                              | Location                                    |
| :--------------------- | :---------------------------------------------------------------- | :------------------------------------------ |
| **`GameReducer`**      | All game rules, as a pure function. No coroutines, clocks or I/O. | `shared/core/.../GameReducer.kt`            |
| **`GameSnapshot`**     | What the reducer reads and writes: game state and time. | `shared/core/.../GameReducer.kt`            |
| **`GameCommand`**      | Work the reducer asks the host to do later (timer, delays).       | `shared/core/.../GameReducer.kt`            |
| **`GameStateMachine`** | Thin host. Feeds actions to the reducer one at a time, publishes state, delivers effects, runs commands, saves. | `shared/core/.../GameStateMachine.kt`       |
| **`MemoryGameState`**  | Immutable data model representing the game state.                 | `shared/core/.../models/MemoryGameState.kt` |
| **`GameFactory`**      | Creates initial game state.                                       | `shared/core/.../services/GameFactory.kt`   |
| **`MatchEvaluator`**   | Evaluates card matches and flips.                                 | `shared/core/.../services/MatchEvaluator.kt`|
| **`ScoringCalculator`** | Calculates scores, final bonuses and chip payouts.               | `shared/core/.../ScoringCalculator.kt`      |
| **`MutatorEngine`**    | Applies game mutators (e.g., Daily Challenge).                    | `shared/core/.../services/MutatorEngine.kt` |
| **`GameAction`**       | Inputs: `StartGame`, `FlipCard`, `ProcessMismatch`, `Tick`, `ClearComment`. | `shared/core/.../GameEvents.kt`             |
| **`GameEffect`**       | Outputs, e.g. `PlayFlipSound`, `PlayMatchSound(combo)`, `TimeGain`, `GameWon`. | `shared/core/.../GameEvents.kt`             |
| **`GameDomainEvent`**  | What a flip resolved to; the reducer maps it to effects.          | `shared/core/.../models/GameDomainEvent.kt` |

---

## 2. Game State (`MemoryGameState`)

`MemoryGameState` (`shared/core/.../models/MemoryGameState.kt`) is an immutable, serializable data class. The fields that drive play:

*   **`cards`**: `PersistentList<CardState>`; each card carries `isFaceUp`, `isMatched` and `isError`.
*   **`mode`**: `TIME_ATTACK` or `DAILY_CHALLENGE`. **`difficulty`** and **`pairCount`** set the board.
*   **`moves`**, **`score`**, **`currentPot`**: progress. A mismatch takes a share of the pot (`potMismatchPenalty`).
*   **`comboMultiplier`**: consecutive matches. Heat Mode is on once a match brings it to `heatModeThreshold` (3). The Nuts fires when the combo before a match is above `theNutsThreshold` (5), so on the match that reaches 7x; the winning match counts as `GameWon` instead.
*   **`activeMutators`**: Daily Challenge mutators (`BLACKOUT`, `MIRAGE`).
*   **`isHeatShieldAvailable`**: the Heat Shield shop feature, used once per game.
*   **`seed`**: replays the same deal from a deep link.
*   **`isGameOver` / `isGameWon`**: end-game flags.
*   **`config`**: `ScoringConfig`, every tuning number. A saved game keeps the config it started with.

Time is not in `MemoryGameState`: `GameSnapshot` pairs the game with `time` (seconds left in Time Attack, seconds elapsed in Daily Challenge).

---

## 3. Game Flows

### 3.1 Card Flip Flow

`MatchEvaluator.flipCard` returns the new state and a `GameDomainEvent`; the reducer turns the event into effects and commands.

```mermaid
sequenceDiagram
    participant UI
    participant GSM as GameStateMachine
    participant Logic as GameReducer

    UI->>GSM: dispatch(FlipCard(id))
    GSM->>Logic: reduce(snapshot, FlipCard(id))
    Logic-->>GSM: (snapshot, effects, commands)

    alt First card (CardFlipped)
        GSM->>UI: PlayFlipSound
    else Pair matched (MatchSuccess / TheNutsAchieved)
        GSM->>UI: PlayFlipSound, VibrateMatch, PlayMatchSound(combo)
        opt The Nuts
            GSM->>UI: PlayTheNutsSound
        end
        opt Heat Mode (combo >= 3, not The Nuts)
            GSM->>UI: VibrateHeat
        end
        opt Time Attack
            GSM->>UI: TimerUpdate, TimeGain(3 + 2 per combo step, at most 4 s)
        end
    else Last pair matched (GameWon)
        GSM->>UI: PlayFlipSound, VibrateMatch, PlayMatchSound(combo)
        GSM->>GSM: StopTimer, apply final bonuses
        GSM->>UI: EarnCurrency, PlayWinSound, VibrateMatch, GameWon
    else Mismatch (MatchFailure)
        GSM->>UI: PlayFlipSound, PlayMismatch, VibrateMismatch
        GSM->>GSM: ScheduleMismatchReset
    else Mismatch absorbed (HeatShieldUsed)
        GSM->>UI: PlayFlipSound, HeatShieldUsed
        GSM->>GSM: ScheduleMismatchReset
    end

    note right of GSM: After the delay (1 s, 0.5 s under Blackout) the host dispatches ProcessMismatch
```

Mutators (`MutatorEngine.applyMutators`) run after every pair, matched or not; Mirage swaps two unmatched cards every five moves. The HUD counts down to the next swap (`MutatorEngine.movesToMirageSwap`) and marks the two cards that moved. The Heat Shield works only with a combo running: it keeps the combo and the pot, but the cards still turn back and Time Attack still takes its penalty.

The player need not wait out a miss. Flipping another face-down card runs the mismatch reset at once (penalty included), cancels the booked one with `CancelMismatchReset`, and then turns the new card. A `ProcessMismatch` that arrives with no missed pair on the table does nothing, so a miss is never charged twice.

### 3.2 Process Mismatch Flow

Handles the cleanup after a failed match attempt.

```mermaid
graph TD
    A[Action: ProcessMismatch] --> B{Game Mode?}

    B -- Time Attack --> C[Time -2 s: TimerUpdate, TimeLoss]
    C --> D{Time = 0?}
    D -- Yes --> E[StopTimer, VibrateWarning, PlayLoseSound]
    E --> F[State: Game Over, score 0, effect GameOver]
    D -- No --> G[Continue]

    B -- Daily Challenge --> G

    G --> H[MatchEvaluator.resetUnmatchedCards]
    H --> I[Cards face down, errors cleared]
```

### 3.3 Timer

`GameTimer` dispatches `Tick` every second. In Time Attack the clock counts down, vibrating (`VibrateTick`) from 5 seconds left and ending the game at 0 as above. In Daily Challenge it counts up.

---

## 4. Reducer and Host

`GameReducer` decides everything; `GameStateMachine` only runs it.

### Purity
*   The reducer takes a `GameSnapshot` and an action and returns a `GameTransition`. It never launches coroutines, waits or saves.
*   Randomness (Mirage swaps, dealer comments) comes in through a `Random` parameter, so a seeded game replays exactly.
*   Anything that has to happen later is returned as a `GameCommand`: `StartTimer`, `StopTimer`, `ScheduleMismatchReset` and `CancelMismatchReset`.
*   Once the game is over every action is ignored.
*   On load, `GameReducer.initialize` repairs a game saved mid-turn: a pending mismatch gets its reset (and Time Attack penalty) scheduled, and any other face-up pair (left by a card-scan feature that has since been removed) turns back over at once.

### Host
*   **Ordering**: actions go through one channel and are reduced one at a time, in the order they were dispatched.
*   **`GameTimer`**: runs on its own coroutine and dispatches `Tick`.
*   **Background**: while the app is off screen (lifecycle stopped) the clock, the mismatch reset and the peek countdown wait, and the game is saved. Losing focus alone does not pause.
*   **Saving**: after each transition that changes the game or the time, the host saves through `GameStateSyncManager` (immediately for moves and game over, debounced otherwise).

### Effects System
Effects go through a buffered channel, so effects sent before the UI starts collecting are delivered rather than dropped. There is one collector, the game component.
1.  **One-off**: Effects are not re-played on configuration changes.
2.  **Decoupling**: The reducer handles *logic*, the UI handles *presentation* (audio, haptics).

### Tests
*   `GameReducerTest` tests rules directly, with no coroutines.
*   `GameStateMachineCharacterizationTest` records the full effect sequence of scripted games through the host.

## 5. Event Dictionary

What each `GameDomainEvent` emits. Time Attack effects are marked TA.

| Domain Event      | Effects | Commands |
| :---------------- | :------ | :------- |
| `CardFlipped`     | `PlayFlipSound` | |
| `MatchSuccess`    | `PlayFlipSound`, `VibrateMatch`, `PlayMatchSound(combo)`, `VibrateHeat` (combo ≥ 3), `TimerUpdate` + `TimeGain` (TA) | |
| `TheNutsAchieved` | `PlayFlipSound`, `VibrateMatch`, `PlayMatchSound(combo)`, `PlayTheNutsSound`, `TimerUpdate` + `TimeGain` (TA) | |
| `MatchFailure`    | `PlayFlipSound`, `PlayMismatch`, `VibrateMismatch` | `ScheduleMismatchReset` |
| `HeatShieldUsed`  | `PlayFlipSound`, `HeatShieldUsed` | `ScheduleMismatchReset` |
| `GameWon`         | `PlayFlipSound`, `VibrateMatch`, `PlayMatchSound(combo)`, `EarnCurrency`, `PlayWinSound`, `VibrateMatch`, `GameWon` | `StopTimer` |

Effects from other actions:

| Action | Effects |
| :----- | :------ |
| `Tick` | `TimerUpdate`; TA only: `VibrateTick` at 5 s or less; at 0 s `VibrateWarning`, `PlayLoseSound`, `GameOver` (+ `StopTimer`) |
| `ProcessMismatch` | TA only: `TimerUpdate`, `TimeLoss`, and the time-out effects if the penalty empties the clock |
| `FlipCard` while a missed pair is up | those of `ProcessMismatch`, then those of the flip (+ `CancelMismatchReset`) |
| `StartGame` | none (`StartTimer` command) |

---

## 6. Around the Round

*   **Heat Mode** follows the combo alone (`heatModeThreshold`), in both modes. The game component works it out from the state, so a miss saved by the Heat Shield keeps it on.
*   **Dealer lines** (`GameCommentGenerator`) say what has just happened. First match in this order: one pair left, the streak that starts the heat, a banked pot, a longer streak, a first-move match, few moves, many moves, anything else.
*   **Daily Challenge bonus**: the flat bonus (`dailyChallengeChips`) is paid once per day. `PlayerEconomyRepository.addDailyChallengePayout` saves the chips and the day in one write. A replay on the same day is dealt with the bonus set to 0 and pays only for its score.
*   **Peek**: the countdown sits in the bottom panel, off the cards.
