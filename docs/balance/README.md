# Balance simulation

Simulated players play seeded games through the real `GameReducer`; `BalanceSimulationTest` checks the simulated host against `GameStateMachine`. Numbers are in [baseline.md](baseline.md). To regenerate:

`./gradlew :shared:core:jvmTest --tests '*BalanceReportTest*' -PbalanceReport=docs/balance/baseline.md`

## What the model assumes

- Skill levels and flip speeds are guesses, not measurements. Trust results that hold across levels more than any single row.
- Viewing time does not affect memory, so Blackout's shorter look costs the simulated player nothing.
- Mirage swaps are not noticed. Third Eye, ads and time spent in menus are left out.

## Baseline findings (1 December 2026)

Ranges cover WEAK to STRONG, at 1.0 s per flip with the peek on, unless stated.

1. **Harder pays better.** Shark pays most per minute at every level. AVERAGE wins 98.5% on Shark and earns 445 chips a game, against 24 on Tourist. Exception: WEAK at 1.5 s per flip earns most on Casual and Master.
2. **The move bonus swamps the score.** It is 60 to 84% of a winning score. Time is 2 to 6%, so speed barely matters in Time Attack. For WEAK and AVERAGE, bigger boards score lower.
3. **Little time pressure from AVERAGE up.** AVERAGE wins 98.5% or more on every difficulty; at 1.5 s per flip, 78% on Shark. Combo time gains are uncapped, so STRONG finishes with more time than it started with everywhere.
4. **Double Down works when timed.** Waiting for the last three pairs raises chips per game at every level and difficulty (only slightly for WEAK, up to 38% for STRONG). Pressing it at once loses chips for WEAK above Tourist, and for AVERAGE on Master and Shark. On Tourist it only becomes available by matching the first three pairs without a miss.
5. **The Nuts cannot happen on Tourist or Casual**, and is about 1% for AVERAGE on Master and Shark. The winning match never counts.
6. **Daily Challenge pay barely depends on play.** 500 of the 522 to 681 chips are flat.
7. **The peek is free and strong.** Without it AVERAGE drops from 98.5-100% to 84-87% wins.
8. **Unused settings:** `doubleDownPenalty`, `highRollerThreshold` and `commentMovesPerMatchThreshold` are never read.
