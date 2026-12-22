package io.github.smithjustinn.ui.game.components.cards

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.Rank
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.card_face_down
import io.github.smithjustinn.resources.card_face_down_seen
import io.github.smithjustinn.resources.card_flip_action
import io.github.smithjustinn.resources.card_matched_format
import io.github.smithjustinn.resources.card_name_format
import io.github.smithjustinn.resources.card_position_format
import io.github.smithjustinn.resources.rank_ace
import io.github.smithjustinn.resources.rank_eight
import io.github.smithjustinn.resources.rank_five
import io.github.smithjustinn.resources.rank_four
import io.github.smithjustinn.resources.rank_jack
import io.github.smithjustinn.resources.rank_king
import io.github.smithjustinn.resources.rank_nine
import io.github.smithjustinn.resources.rank_queen
import io.github.smithjustinn.resources.rank_seven
import io.github.smithjustinn.resources.rank_six
import io.github.smithjustinn.resources.rank_ten
import io.github.smithjustinn.resources.rank_three
import io.github.smithjustinn.resources.rank_two
import io.github.smithjustinn.resources.suit_clubs
import io.github.smithjustinn.resources.suit_diamonds
import io.github.smithjustinn.resources.suit_hearts
import io.github.smithjustinn.resources.suit_spades
import io.github.smithjustinn.services.HapticFeedbackType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * What a screen reader gets for a card: one element on the slot, which stays put while the card
 * inside it flips, shakes and vanishes. "Card 7, face down", "Card 7, Ace of Hearts" or
 * "Card 7, Ace of Hearts, matched".
 *
 * Everything drawn inside is cleared, because it shows a face the game counts as hidden: during the
 * opening peek, and for half of every turn back down. The label follows the game state alone.
 *
 * A matched card leaves the tree at the next flip. Until then it stays, so that the reader's focus,
 * which is still on the card that made the match, is not thrown elsewhere on the screen.
 */
@Composable
internal fun cardSemantics(
    content: CardContent,
    position: Int?,
    isMarkedSeen: Boolean,
    onClick: () -> Unit,
): Modifier {
    val state = content.visualState
    if (position == null || (state.isMatched && !state.isRecentlyMatched)) return Modifier.clearAndSetSemantics { }

    val haptics = LocalAppGraph.current.hapticsService
    val face =
        when {
            state.isMatched -> stringResource(Res.string.card_matched_format, cardName(content.rank, content.suit))
            state.isFaceUp -> cardName(content.rank, content.suit)
            isMarkedSeen -> stringResource(Res.string.card_face_down_seen)
            else -> stringResource(Res.string.card_face_down)
        }
    val label = stringResource(Res.string.card_position_format, position, face)
    val flipLabel = stringResource(Res.string.card_flip_action)
    val canFlip = !state.isFaceUp && !state.isMatched && !state.isPeeking

    return Modifier.clearAndSetSemantics {
        contentDescription = label
        role = Role.Button
        if (canFlip) {
            onClick(label = flipLabel) {
                haptics.performHapticFeedback(HapticFeedbackType.LIGHT)
                onClick()
                true
            }
        } else {
            disabled()
        }
    }
}

@Composable
internal fun cardName(
    rank: Rank,
    suit: Suit,
): String =
    stringResource(
        Res.string.card_name_format,
        stringResource(getRankResource(rank)),
        stringResource(getSuitResource(suit)),
    )

private fun getRankResource(rank: Rank): StringResource =
    when (rank) {
        Rank.Ace -> Res.string.rank_ace
        Rank.Two -> Res.string.rank_two
        Rank.Three -> Res.string.rank_three
        Rank.Four -> Res.string.rank_four
        Rank.Five -> Res.string.rank_five
        Rank.Six -> Res.string.rank_six
        Rank.Seven -> Res.string.rank_seven
        Rank.Eight -> Res.string.rank_eight
        Rank.Nine -> Res.string.rank_nine
        Rank.Ten -> Res.string.rank_ten
        Rank.Jack -> Res.string.rank_jack
        Rank.Queen -> Res.string.rank_queen
        Rank.King -> Res.string.rank_king
    }

private fun getSuitResource(suit: Suit): StringResource =
    when (suit) {
        Suit.Hearts -> Res.string.suit_hearts
        Suit.Diamonds -> Res.string.suit_diamonds
        Suit.Clubs -> Res.string.suit_clubs
        Suit.Spades -> Res.string.suit_spades
    }
