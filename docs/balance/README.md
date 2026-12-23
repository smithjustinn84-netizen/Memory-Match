# Balance simulation

Simulated players play seeded games through the real `GameReducer`; `BalanceSimulationTest` checks the simulated host against `GameStateMachine`. [baseline.md](baseline.md) holds the numbers before December 2026's tuning and is kept as history. [current.md](current.md) holds what ships now: candidate E5 (3 December 2026: D with the combo streak capped at 5, replacing D, which replaced A) and the Daily Challenge time bonus. Double Down was removed on 3 December 2026; the baseline findings below still mention it. To regenerate it:

`./gradlew :shared:core:jvmTest --tests '*BalanceReportTest*' -PbalanceReport=docs/balance/current.md`

## What the model assumes

- Skill levels and flip speeds are guesses, not measurements. Trust results that hold across levels more than any single row.
- Viewing time does not affect memory, so Blackout's shorter look costs the simulated player nothing.
- The simulated player waits out every miss. A real player can flip the next card at once and save up to a second per miss, so Time Attack win rates are slightly low for quick players.
- Mirage swaps are not noticed. Third Eye, ads and time spent in menus are left out.

## Baseline findings (1 December 2026)

Ranges cover WEAK to STRONG, at 1.0 s per flip with the peek on, unless stated.

1. **Harder pays better.** Shark pays most per minute at every level. AVERAGE wins 98.5% on Shark and earns 445 chips a game, against 24 on Tourist. Exception: WEAK at 1.5 s per flip earns most on Casual and Master.
2. **The move bonus swamps the score.** It is 60 to 84% of a winning score. Time is 2 to 6%, so speed barely matters in Time Attack. For WEAK and AVERAGE, bigger boards score lower.
3. **Little time pressure from AVERAGE up.** AVERAGE wins 98.5% or more on every difficulty; at 1.5 s per flip, 78% on Shark. Combo time gains are uncapped, so STRONG finishes with more time than it started with everywhere.
4. **Double Down works when timed.** Waiting for the last three pairs raises chips per game at every level and difficulty (only slightly for WEAK, up to 38% for STRONG). Pressing it at once loses chips for WEAK above Tourist, and for AVERAGE on Master and Shark. On Tourist it only becomes available by matching the first three pairs without a miss.
5. **The Nuts cannot happen on Tourist or Casual**, and is about 1% for AVERAGE on Master and Shark. The winning match never counts. *3 December 2026: the threshold was lowered from 6 to 5, the same as E5's streak cap.* It now fires on the match that reaches 7x. AVERAGE gets it in 1.4% of Casual games and about 3% on Master and Shark; STRONG in 9 to 16%. Tourist stays out of reach as the intro tier. The Nuts is only a sound and an effect, so scores, win rates and chips are unchanged. With Heat Shield, which keeps a streak alive through one miss, STRONG reaches it in 56.5% of Casual games.
6. **Daily Challenge pay barely depends on play.** 500 of the 522 to 681 chips are flat.
7. **The peek is free and strong.** Without it AVERAGE drops from 98.5-100% to 84-87% wins. The Time Attack clock starts only after the 3 s peek. *3 December 2026: kept as an intended assist.* It is on by default, and players can turn it off in Settings. E5's targets are measured with it on; with it off, AVERAGE wins 73.3% on Casual.
8. **Unused settings** (`doubleDownPenalty`, `highRollerThreshold`, `commentMovesPerMatchThreshold`) have since been removed.

## Tuning candidates

Full tables and the targets are in [candidates.md](candidates.md). **A was adopted on 1 December 2026, replaced by D on 3 December 2026 and D by E5 the same day.** A met five targets; it left AVERAGE winning 98.5% on Shark and let STRONG finish Shark with more time than it started with. D is C with the combo bonus raised from 50 to 100 points: the bonus grows with the square of the streak, so it favours bigger boards and better play without touching the clock or win rates.

| | 1 Move share | 2 Time share | 3 Win rates | 4 Clock | 5 Pay ratio | 6 Scores | 7 Casual pay |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Baseline | no | no | no | no | no | no | yes |
| A: scores and pay | yes | yes | no | no | yes | yes | yes |
| B: A + cap 4 + shorter start | no | yes | yes | yes | yes | no | yes |
| C: B with more points for time | yes | yes | yes | yes | yes | no (Shark ties Master) | yes |
| D: C + combo 100 | yes | yes | yes | yes | yes | yes | yes |
| D with combo 150 | yes | yes | yes | yes | yes | yes | no (+26%) |
| E4: D + streak cap 4 | yes | yes | yes | yes | yes | yes | yes |
| **E5: D + streak cap 5** | yes | yes | yes | yes | yes | yes | yes |
| E6: D + streak cap 6 | yes | yes | yes | yes | yes | yes | yes |

- Under D, AVERAGE scores 7,718 / 8,278 / 8,746 / 8,872 from Tourist to Shark. Shark leads Master by only 126 points (1.4%); on C, raising the base match points to 120 only opened a 29-point gap, and starting Shark at 45 s gained 70 points while pushing AVERAGE to 88.6% wins (neither is kept in the tables). Casual sits 11% below the baseline score and pays 10% more chips per minute.
- A leaves win rates as they are. B and C make the bigger boards much harder for slow or weak players: with C, AVERAGE at 1.5 s per flip wins Shark 37% of the time (78% now), and WEAK at 1.0 s wins it 11% (33% now).
- Capping combo time alone barely changes win rates. Cutting the base gain mostly costs WEAK.
- The Nuts at a threshold of 5 becomes possible on Casual and stays rare for AVERAGE (1 to 4%). It stays impossible on Tourist.
- D's square-of-the-streak bonus made a perfect Shark run score 4.2 times a STRONG one and earn 6.2 times the chips per minute. E5 stops the bonus growing past a streak of 5: on Shark it costs AVERAGE 3% and STRONG 7% of their score, cuts a perfect run by 48% (to 2.4 times STRONG's score and 3.5 times its chips per minute) and leaves Tourist unchanged, where no streak passes 5. No cap stops perfect play paying several times strong play, since the move and time bonuses also reward it. Shark still leads Master for AVERAGE, by 99 points. The combo count on the HUD keeps rising past 5, and The Nuts earns no extra points.
- New numbers would not be comparable with stored high scores, and a game resumed from a save keeps the scoring it was saved with.

## Daily Challenge time bonus

Full tables and targets are in [daily.md](daily.md). **700 per pair and 50/s was adopted on 2 December 2026.** Only Daily Challenge reads `timeBonusPerPair` and `timePenaltyPerSecond`, so Time Attack is unaffected. D's move and combo changes also reach Daily Challenge; the "With D" row checks them and meets every target, with AVERAGE at 9,410 (4% above before A, against 8,646 under A alone).

| Per pair, penalty | 1 Score | 2 Move share | 3 Time share | 4 Speed counts | 5 Bonus reached | 6 Chips |
| --- | --- | --- | --- | --- | --- | --- |
| With A: 50, 1/s | no | no | no | no | yes | yes |
| 600, 1/s | yes | yes | yes | no | yes | yes |
| 400, 20/s | no | yes | yes | no | yes | yes |
| 500, 30/s | no | yes | yes | no | yes | yes |
| 600, 40/s | no (10.04% below) | yes | yes | yes | yes | yes |
| 700, 50/s | yes | yes | yes | yes | yes | yes |
| With D + streak cap 5 | yes | yes | yes | yes | yes | yes |

With 600 and a 1/s penalty the bonus is nearly flat: even RANDOM gets 5,809 points. With 700 and 50/s the bonus runs out after 112 seconds.
