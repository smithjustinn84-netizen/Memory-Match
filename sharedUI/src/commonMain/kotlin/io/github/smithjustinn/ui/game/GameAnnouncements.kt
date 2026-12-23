package io.github.smithjustinn.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.announce_cards_turned_down
import io.github.smithjustinn.resources.announce_low_time
import io.github.smithjustinn.resources.announce_match_format
import io.github.smithjustinn.resources.announce_no_match
import io.github.smithjustinn.resources.announce_no_match_format
import io.github.smithjustinn.resources.announce_swap_format
import io.github.smithjustinn.resources.announce_times_up
import io.github.smithjustinn.resources.announce_won_format
import io.github.smithjustinn.resources.hud_pairs_found_format
import io.github.smithjustinn.ui.game.components.cards.cardName
import io.github.smithjustinn.ui.game.components.hud.GameTopBarState
import io.github.smithjustinn.utils.formatGrouped
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What a sighted player has just seen happen, for a screen reader to say in one go. */
internal data class GameAnnouncement(
    val card: CardState? = null,
    val outcome: Outcome = Outcome.NONE,
    val pairsFound: Int = 0,
    val totalPairs: Int = 0,
    val score: Int = 0,
    val secondsLeft: Int? = null,
    /** Places, counted from 1, of two cards that have just changed places. */
    val swapped: Pair<Int, Int>? = null,
) {
    enum class Outcome { NONE, MATCH, MISS, WON, TIME_UP, PEEK_OVER }
}

/** The part of the game state that announcements are worked out from. */
internal data class TableMoment(
    val cards: List<CardState>,
    val isPeeking: Boolean = false,
    val isGameOver: Boolean = false,
    val isGameWon: Boolean = false,
    val score: Int = 0,
    /** Null when the clock counts up. */
    val secondsLeft: Long? = null,
) {
    val isLowTime: Boolean get() = secondsLeft != null && secondsLeft <= GameTopBarState.LOW_TIME_THRESHOLD_SEC
}

private fun GameUIState.tableMoment() =
    TableMoment(
        cards = game.cards,
        isPeeking = isPeeking,
        isGameOver = game.isGameOver,
        isGameWon = game.isGameWon,
        score = game.score,
        secondsLeft = elapsedTimeSeconds.takeIf { game.mode == GameMode.TIME_ATTACK },
    )

/**
 * The announcement to show once the table has gone from [before] to [now]. It stays as it is when
 * nothing worth saying happened, such as a tick of the clock, and is withdrawn when cards turn back
 * down, because a reader can move to it and would hear a card that is hidden again.
 */
internal fun GameAnnouncement?.next(
    before: TableMoment,
    now: TableMoment,
): GameAnnouncement? {
    val change = TableChange(before, now)
    if (!change.isSameDeck) return null

    val turnedUp = change.firstWhere { was, card -> card.isFaceUp && !was.isFaceUp }
    val isSomethingHidden = change.firstWhere { was, card -> was.isFaceUp && !card.isFaceUp } != null
    val outcome = change.outcome()
    val isTimeNowLow = now.isLowTime && !before.isLowTime && !now.isGameOver

    return when {
        turnedUp != null || outcome != GameAnnouncement.Outcome.NONE || isTimeNowLow ->
            GameAnnouncement(
                card = turnedUp,
                outcome = outcome,
                pairsFound = now.cards.count { it.isMatched } / 2,
                totalPairs = now.cards.size / 2,
                score = now.score,
                secondsLeft = now.secondsLeft?.toInt()?.takeIf { isTimeNowLow },
                swapped = change.swapped(),
            )
        isSomethingHidden -> null
        else -> this
    }
}

private class TableChange(
    private val before: TableMoment,
    private val now: TableMoment,
) {
    private val old = before.cards.associateBy { it.id }

    val isSameDeck =
        before.cards.size == now.cards.size &&
            now.cards.all { card -> old[card.id]?.let { it.rank == card.rank && it.suit == card.suit } == true }

    /** The first card for which [predicate], given it before and after, holds. */
    fun firstWhere(predicate: (was: CardState, card: CardState) -> Boolean): CardState? =
        now.cards.firstOrNull { card -> old[card.id]?.let { predicate(it, card) } == true }

    /** A Mirage swap comes with the pair that set it off. */
    fun swapped(): Pair<Int, Int>? {
        val places = now.cards.indices.filter { now.cards[it].id != before.cards[it].id }
        return if (places.size == 2) places[0] + 1 to places[1] + 1 else null
    }

    fun outcome(): GameAnnouncement.Outcome {
        val isGameNowOver = now.isGameOver && !before.isGameOver
        return when {
            isGameNowOver && now.isGameWon -> GameAnnouncement.Outcome.WON
            isGameNowOver -> GameAnnouncement.Outcome.TIME_UP
            firstWhere { was, card -> card.isMatched && !was.isMatched } != null -> GameAnnouncement.Outcome.MATCH
            firstWhere { was, card -> card.isError && !was.isError } != null -> GameAnnouncement.Outcome.MISS
            before.isPeeking && !now.isPeeking -> GameAnnouncement.Outcome.PEEK_OVER
            else -> GameAnnouncement.Outcome.NONE
        }
    }
}

/**
 * The game's only live region: one invisible element that speaks each move's result as one sentence.
 * More than one would talk over each other, and iOS only reads out the last one that changed.
 */
@Composable
internal fun GameAnnouncer(
    source: () -> GameUIState,
    modifier: Modifier = Modifier,
) {
    var announcement by remember(source) { mutableStateOf<GameAnnouncement?>(null) }
    LaunchedEffect(source) {
        var before = source().tableMoment()
        snapshotFlow { source().tableMoment() }.collect { now ->
            announcement = announcement.next(before, now)
            before = now
        }
    }

    val text = announcement?.let { announcementText(it) }.orEmpty()
    // It needs a size: readers skip an element that takes up no room.
    Box(
        modifier =
            modifier.size(1.dp).testTag(GAME_ANNOUNCER_TAG).semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = text
            },
    )
}

@Composable
private fun announcementText(announcement: GameAnnouncement): String {
    val card = announcement.card?.let { cardName(it.rank, it.suit) }
    val move =
        when (announcement.outcome) {
            GameAnnouncement.Outcome.NONE -> card?.let { "$it." }
            GameAnnouncement.Outcome.MATCH ->
                matchText(
                    card,
                    stringResource(
                        Res.string.hud_pairs_found_format,
                        announcement.pairsFound,
                        announcement.totalPairs,
                    ),
                )
            GameAnnouncement.Outcome.MISS ->
                if (card != null) {
                    stringResource(Res.string.announce_no_match_format, card)
                } else {
                    stringResource(Res.string.announce_no_match)
                }
            GameAnnouncement.Outcome.WON ->
                matchText(
                    card,
                    stringResource(Res.string.announce_won_format, formatGrouped(announcement.score.toLong())),
                )
            GameAnnouncement.Outcome.TIME_UP -> stringResource(Res.string.announce_times_up)
            GameAnnouncement.Outcome.PEEK_OVER -> stringResource(Res.string.announce_cards_turned_down)
        }
    val time = announcement.secondsLeft?.let { pluralStringResource(Res.plurals.announce_low_time, it, it) }
    val swap = announcement.swapped?.let { (a, b) -> stringResource(Res.string.announce_swap_format, a, b) }
    return listOfNotNull(move, swap, time).joinToString(separator = " ")
}

@Composable
private fun matchText(
    card: String?,
    rest: String,
): String = if (card != null) stringResource(Res.string.announce_match_format, card, rest) else rest

internal const val GAME_ANNOUNCER_TAG = "gameAnnouncer"
