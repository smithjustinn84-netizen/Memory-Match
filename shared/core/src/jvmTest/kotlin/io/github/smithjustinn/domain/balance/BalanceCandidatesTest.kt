@file:Suppress("MaxLineLength") // Table headers are kept whole.

package io.github.smithjustinn.domain.balance

import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.ScoringConfig
import io.github.smithjustinn.domain.services.GameFactory
import java.io.File
import java.util.Locale
import java.util.stream.IntStream
import kotlin.random.Random
import kotlin.test.Test

/**
 * Compares tuning candidates on the same deals as the baseline. Skipped unless asked for:
 * `./gradlew :shared:core:jvmTest --tests '*BalanceCandidatesTest*' -PbalanceReport=docs/balance/candidates.md`
 */
class BalanceCandidatesTest {
    private fun run(
        config: ScoringConfig,
        level: DifficultyLevel,
        profile: PlayerProfile,
    ): List<GameResult> =
        IntStream
            .range(0, GAMES)
            .parallel()
            .mapToObj { i ->
                val deal = Random(i * 3L)
                val state = GameFactory.createInitialState(level.pairs, config, difficulty = level.type, random = deal)
                SimulatedPlayer(profile, Random(i * 3L + 1)).play(state, Random(i * 3L + 2))
            }.toList()

    @Suppress("LongMethod") // One table after another, in report order.
    @Test
    fun compare() {
        val target = System.getProperty("balanceReport") ?: return
        val out = StringBuilder(INTRO)
        CANDIDATES.forEach { (name, config) -> out.appendLine("- **$name**: ${describe(config)}") }

        out.section("Scores, time and chips (1.0 s per flip, peek on)", MAIN_COLUMNS)
        for ((name, config) in CANDIDATES) {
            for (level in LEVELS) {
                for (skill in SKILLS) {
                    val results = run(config, level, PlayerProfile(skill, 1.0))
                    val wins = results.filter { it.won }
                    val score = wins.map { it.score }.average()
                    val perMinute = chipsPerMinute(results)
                    out.line(
                        listOf(name, "${level.type}", "$skill") +
                            listOf(
                                winRate(results),
                                wins.map { it.clockSeconds }.average(),
                                score,
                                wins.map { it.breakdown.moveBonus }.average() / score * 100,
                                wins.map { it.breakdown.timeBonus }.average() / score * 100,
                                wins.map { it.breakdown.comboBonus }.average() / score * 100,
                                results.map { it.chips }.average(),
                                perMinute,
                                CATALOG / perMinute / 60,
                            ).map(::n),
                    )
                }
            }
        }

        out.section("Near-perfect play (1.0 s per flip, peek on)", "Candidate|Difficulty|Skill|Score (wins)|Combo %|Chips/min|Hours to catalog")
        for ((name, config) in STREAK_CAPS) {
            for (level in LEVELS.drop(2)) {
                for (skill in listOf(Skill.STRONG, Skill.PERFECT)) {
                    val results = run(config, level, PlayerProfile(skill, 1.0))
                    val wins = results.filter { it.won }
                    val score = wins.map { it.score }.average()
                    val perMinute = chipsPerMinute(results)
                    out.line(
                        listOf(name, "${level.type}", "$skill") +
                            listOf(
                                score,
                                wins.map { it.breakdown.comboBonus }.average() / score * 100,
                                perMinute,
                                CATALOG / perMinute / 60,
                            ).map(::n),
                    )
                }
            }
        }

        out.section("Win % by flip speed, AVERAGE", "Candidate|Difficulty|0.6 s|1.0 s|1.5 s")
        for ((name, config) in CANDIDATES) {
            for (level in LEVELS) {
                val rates = SPEEDS.map { n(winRate(run(config, level, PlayerProfile(Skill.AVERAGE, it)))) }
                out.line(listOf(name, "${level.type}") + rates)
            }
        }

        out.section("The Nuts, % of games (1.0 s per flip)", "Threshold|Difficulty|AVERAGE|STRONG|PERFECT")
        for (threshold in listOf(6, 5, 4)) {
            for (level in LEVELS) {
                val config = BASE.copy(theNutsThreshold = threshold)
                val rates =
                    listOf(Skill.AVERAGE, Skill.STRONG, Skill.PERFECT).map { skill ->
                        val results = run(config, level, PlayerProfile(skill, 1.0))
                        n(results.count { it.reachedTheNuts } * 100.0 / results.size)
                    }
                out.line(listOf("$threshold", "${level.type}") + rates)
            }
        }
        File(target).apply { parentFile.mkdirs() }.writeText(out.toString())
    }

    private fun winRate(results: List<GameResult>) = results.count { it.won } * 100.0 / results.size

    private fun chipsPerMinute(results: List<GameResult>) = results.sumOf { it.chips } / (results.sumOf { it.playSeconds } / 60)

    private fun describe(c: ScoringConfig) =
        "move ${c.moveBonusMultiplier}, ${c.timeAttackPointsPerSecond} points/s, ${c.pointsPerChip} points/chip, " +
            "payouts ${c.payoutMultipliers.values}, base ${c.baseMatchPoints}, combo ${c.comboBonusPoints}, gain ${c.timeAttackBaseGain}" +
            "+${c.timeAttackComboBonusMultiplier}/combo, cap ${c.timeAttackMaxGain.takeIf { it < Int.MAX_VALUE } ?: "none"}, " +
            "start ${c.timeAttackInitialTimeMap.values}" +
            (c.comboBonusMaxStreak.takeIf { it < Int.MAX_VALUE }?.let { ", streak cap $it" } ?: "")

    private fun StringBuilder.section(
        title: String,
        columns: String,
    ) {
        appendLine("\n## $title\n")
        line(columns.split("|"))
        line(columns.split("|").map { "---" })
    }

    private fun StringBuilder.line(values: List<String>) = appendLine(values.joinToString(" | ", "| ", " |"))

    private fun n(value: Double) = if (value.isNaN()) "-" else String.format(Locale.ROOT, if (value < 100) "%.1f" else "%.0f", value)

    private companion object {
        const val GAMES = 2000
        const val CATALOG = 30_700
        const val MAIN_COLUMNS =
            "Candidate|Difficulty|Skill|Win %|Clock at win|Score (wins)|Move %|Time %|Combo %|Chips/game|Chips/min|Hours to catalog"
        val LEVELS = DifficultyLevel.defaultLevels
        val SKILLS = listOf(Skill.WEAK, Skill.AVERAGE, Skill.STRONG)
        val SPEEDS = listOf(0.6, 1.0, 1.5)

        fun payouts(vararg values: Double) = DifficultyType.entries.zip(values.toList()).toMap()

        /** The numbers before candidate A shipped, so the comparison stays reproducible. */
        val BASE =
            ScoringConfig(
                moveBonusMultiplier = 10_000,
                timeAttackPointsPerSecond = 10,
                pointsPerChip = 100,
                payoutMultipliers = payouts(0.25, 1.0, 2.5, 5.0),
                comboBonusPoints = 50,
                comboBonusMaxStreak = Int.MAX_VALUE,
                timeAttackMaxGain = Int.MAX_VALUE,
                timeAttackInitialTimeMap = mapOf(6 to 25L, 8 to 35L, 10 to 45L, 12 to 55L),
            )
        val SCORE =
            BASE.copy(
                moveBonusMultiplier = 3800,
                timeAttackPointsPerSecond = 80,
                pointsPerChip = 80,
                payoutMultipliers = payouts(0.4, 1.0, 1.75, 2.75),
            )

        fun ScoringConfig.startingAt(vararg seconds: Long) = copy(timeAttackInitialTimeMap = LEVELS.map { it.pairs }.zip(seconds.toList()).toMap())

        val C =
            SCORE
                .copy(
                    moveBonusMultiplier = 3400,
                    timeAttackPointsPerSecond = 120,
                    timeAttackMaxGain = 4,
                ).startingAt(25, 32, 38, 44)

        val D = C.copy(comboBonusPoints = 100)

        /** D and the streak caps on it, compared again for the players the caps are aimed at. */
        val STREAK_CAPS get() = CANDIDATES.filter { (name, _) -> name.startsWith("D:") || name.startsWith("E") }

        val CANDIDATES =
            listOf(
                "Baseline" to BASE,
                "Cap 4 alone" to BASE.copy(timeAttackMaxGain = 4),
                "Shorter start alone" to BASE.startingAt(25, 32, 38, 42),
                "A: scores and pay" to SCORE,
                "B: A + cap 4 + shorter start" to
                    SCORE.copy(pointsPerChip = 70, timeAttackMaxGain = 4).startingAt(25, 32, 38, 42),
                "C: B with more points for time" to C,
                "D: C + combo 100" to D,
                "D with combo 150" to C.copy(comboBonusPoints = 150),
                "E4: D + streak cap 4" to D.copy(comboBonusMaxStreak = 4),
                "E5: D + streak cap 5" to D.copy(comboBonusMaxStreak = 5),
                "E6: D + streak cap 6" to D.copy(comboBonusMaxStreak = 6),
            )

        val INTRO =
            """
            # Tuning candidates

            Generated by `BalanceCandidatesTest`; $GAMES seeded games per row, the same deals for every candidate.
            A shipped on 1 December 2026. D replaced it on 3 December, and E5 (D with the combo streak capped at 5) replaced D the same day. Player levels are assumptions; see [README.md](README.md).

            ## Targets

            Set before any candidate was run, and open to change. At 1.0 s per flip unless stated:

            1. Move bonus at most 50% of a winning score for WEAK to STRONG.
            2. Time bonus at least 10% of it.
            3. AVERAGE wins 70 to 90% on Shark; WEAK still wins at least 75% on Tourist.
            4. STRONG finishes Shark with less time than it started with.
            5. For AVERAGE, Shark pays 2 to 4 times Tourist per minute.
            6. For AVERAGE, bigger boards score higher, and Casual scores stay within 25% of the baseline.
            7. For AVERAGE, Casual chips per minute stay within 25% of the baseline.

            ## Candidates


            """.trimIndent()
    }
}
