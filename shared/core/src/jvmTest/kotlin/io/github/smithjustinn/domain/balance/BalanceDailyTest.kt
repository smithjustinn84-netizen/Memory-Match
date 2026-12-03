@file:Suppress("MaxLineLength") // Table headers are kept whole.

package io.github.smithjustinn.domain.balance

import io.github.smithjustinn.domain.models.DailyChallengeMutator
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.ScoringConfig
import io.github.smithjustinn.domain.services.GameFactory
import java.io.File
import java.util.Locale
import java.util.stream.IntStream
import kotlin.random.Random
import kotlin.test.Test

/**
 * Compares Daily Challenge time bonuses. Skipped unless asked for:
 * `./gradlew :shared:core:jvmTest --tests '*BalanceDailyTest*' -PbalanceReport=docs/balance/daily.md`
 */
class BalanceDailyTest {
    /** Every mutator set, in proportion to how often StartNewGameUseCase rolls it. */
    private fun run(
        config: ScoringConfig,
        profile: PlayerProfile,
    ): List<GameResult> =
        MUTATORS.flatMap { (mutators, games) ->
            IntStream
                .range(0, games)
                .parallel()
                .mapToObj { i ->
                    val state =
                        GameFactory
                            .createInitialState(PAIRS, config, GameMode.DAILY_CHALLENGE, random = Random(i * 3L))
                            .copy(activeMutators = mutators)
                    SimulatedPlayer(profile, Random(i * 3L + 1)).play(state, Random(i * 3L + 2))
                }.toList()
        }

    @Test
    fun compare() {
        val target = System.getProperty("balanceReport") ?: return
        val out = StringBuilder(INTRO)

        out.section("By skill (1.0 s per flip, peek on)", "Candidate|Skill|Seconds|Score|Move %|Time %|No time bonus %|Chips")
        for ((name, config) in CANDIDATES) {
            for (skill in Skill.entries) {
                val results = run(config, PlayerProfile(skill, 1.0))
                val score = results.map { it.score }.average()
                out.line(
                    listOf(name, "$skill") +
                        listOf(
                            results.map { it.clockSeconds }.average(),
                            score,
                            results.map { it.breakdown.moveBonus }.average() / score * 100,
                            results.map { it.breakdown.timeBonus }.average() / score * 100,
                            results.count { it.breakdown.timeBonus == 0 } * 100.0 / results.size,
                            results.map { it.chips }.average(),
                        ).map(::n),
                )
            }
        }

        out.section("Score by flip speed, AVERAGE", "Candidate|0.6 s|1.0 s|1.5 s")
        for ((name, config) in CANDIDATES) {
            val scores =
                SPEEDS.map { speed ->
                    n(run(config, PlayerProfile(Skill.AVERAGE, speed)).map { it.score }.average())
                }
            out.line(listOf(name) + scores)
        }
        File(target).apply { parentFile.mkdirs() }.writeText(out.toString())
    }

    private fun StringBuilder.section(
        title: String,
        columns: String,
    ) {
        appendLine("\n## $title\n")
        line(columns.split("|"))
        line(columns.split("|").map { "---" })
    }

    private fun StringBuilder.line(values: List<String>) = appendLine(values.joinToString(" | ", "| ", " |"))

    private fun n(value: Double) = String.format(Locale.ROOT, if (value < 100) "%.1f" else "%.0f", value)

    private companion object {
        const val PAIRS = 8
        val SPEEDS = listOf(0.6, 1.0, 1.5)

        val MUTATORS =
            listOf(
                setOf(DailyChallengeMutator.BLACKOUT) to 1200,
                setOf(DailyChallengeMutator.MIRAGE) to 400,
                DailyChallengeMutator.entries.toSet() to 400,
            )

        /** Candidate A's numbers, pinned so this stays reproducible. */
        val A =
            ScoringConfig(
                moveBonusMultiplier = 3800,
                comboBonusPoints = 50,
                comboBonusMaxStreak = Int.MAX_VALUE,
                pointsPerChip = 80,
                timeBonusPerPair = 50,
                timePenaltyPerSecond = 1,
            )

        fun daily(
            perPair: Int,
            penalty: Int,
        ) = "$perPair per pair, $penalty/s" to A.copy(timeBonusPerPair = perPair, timePenaltyPerSecond = penalty)

        val CANDIDATES =
            listOf(
                "Before A" to A.copy(moveBonusMultiplier = 10_000, pointsPerChip = 100),
                "With A (50 per pair, 1/s)" to A,
                daily(600, 1),
                daily(400, 20),
                daily(500, 30),
                daily(600, 40),
                daily(700, 50),
                "With D (700 per pair, 50/s)" to
                    A.copy(timeBonusPerPair = 700, timePenaltyPerSecond = 50, moveBonusMultiplier = 3400, comboBonusPoints = 100),
                "With D + streak cap 5" to
                    A.copy(
                        timeBonusPerPair = 700,
                        timePenaltyPerSecond = 50,
                        moveBonusMultiplier = 3400,
                        comboBonusPoints = 100,
                        comboBonusMaxStreak = 5,
                    ),
                "With D + streak cap 4" to
                    A.copy(
                        timeBonusPerPair = 700,
                        timePenaltyPerSecond = 50,
                        moveBonusMultiplier = 3400,
                        comboBonusPoints = 100,
                        comboBonusMaxStreak = 4,
                    ),
            )

        val INTRO =
            """
            # Daily Challenge time bonus

            Generated by `BalanceDailyTest`; 2000 seeded games per row, 60% Blackout, 20% Mirage, 20% both.
            700 per pair and 50/s shipped on 2 December 2026; Time Attack candidate D then changed the move and combo points on 3 December, and E5 capped the combo streak at 5 the same day. Player levels are assumptions; see [README.md](README.md).

            ## Targets

            Set before any candidate was run, and open to change. At 1.0 s per flip:

            1. AVERAGE score within 10% of what it was before A.
            2. Move bonus at most 50% of the score for WEAK to STRONG.
            3. Time bonus at least 10% of it for WEAK to STRONG.
            4. Speed counts: AVERAGE at 0.6 s per flip scores at least 10% more than at 1.5 s.
            5. At most 10% of WEAK games get no time bonus at all.
            6. AVERAGE chips within 10% of before A.

            """.trimIndent()
    }
}
