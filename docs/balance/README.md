# Balance simulation

Simulated players play seeded games through the real `GameReducer`; `BalanceSimulationTest` checks the simulated host against `GameStateMachine`. [baseline.md](baseline.md) holds the numbers before December 2026's tuning and is kept as history. [current.md](current.md) holds what ships now: candidate A and the Daily Challenge time bonus. Double Down was removed on 3 December 2026; the baseline findings below still mention it. To regenerate it:

`./gradlew :shared:core:jvmTest --tests '*BalanceReportTest*' -PbalanceReport=docs/balance/current.md`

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
8. **Unused settings** (`doubleDownPenalty`, `highRollerThreshold`, `commentMovesPerMatchThreshold`) have since been removed.

## Tuning candidates

Full tables and the targets are in [candidates.md](candidates.md). **A was adopted on 1 December 2026.** Daily Challenge was not part of the comparison. Under A its scores drop by about 47% for AVERAGE (Blackout: 9,325 to 4,935), because the smaller move bonus applies there and the Time Attack clock bonus does not; its chips drop about 5% (593 to 561).

| | 1 Move share | 2 Time share | 3 Win rates | 4 Clock | 5 Pay ratio | 6 Scores | 7 Casual pay |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Baseline | no | no | no | no | no | no | yes |
| A: scores and pay | yes | yes | no | no | yes | yes | yes |
| B: A + cap 4 + shorter start | no | yes | yes | yes | yes | no | yes |
| C: B with more points for time | yes | yes | yes | yes | yes | no (Shark ties Master) | yes |

- A leaves win rates as they are. B and C make the bigger boards much harder for slow or weak players: with C, AVERAGE at 1.5 s per flip wins Shark 37% of the time (78% now), and WEAK at 1.0 s wins it 11% (33% now).
- Capping combo time alone barely changes win rates. Cutting the base gain mostly costs WEAK.
- The Nuts at a threshold of 5 becomes possible on Casual and stays rare for AVERAGE (1 to 4%). It stays impossible on Tourist.
- New numbers would not be comparable with stored high scores, and a game resumed from a save keeps the scoring it was saved with.

## Daily Challenge time bonus

Full tables and targets are in [daily.md](daily.md). **700 per pair and 50/s was adopted on 2 December 2026.** Only Daily Challenge reads `timeBonusPerPair` and `timePenaltyPerSecond`, so Time Attack is unaffected.

| Per pair, penalty | 1 Score | 2 Move share | 3 Time share | 4 Speed counts | 5 Bonus reached | 6 Chips |
| --- | --- | --- | --- | --- | --- | --- |
| With A: 50, 1/s | no | no | no | no | yes | yes |
| 600, 1/s | yes | yes | yes | no | yes | yes |
| 400, 20/s | no | yes | yes | no | yes | yes |
| 500, 30/s | no | yes | yes | no | yes | yes |
| 600, 40/s | no (10.04% below) | yes | yes | yes | yes | yes |
| 700, 50/s | yes | yes | yes | yes | yes | yes |

With 600 and a 1/s penalty the bonus is nearly flat: even RANDOM gets 5,809 points. With 700 and 50/s the bonus runs out after 112 seconds.
