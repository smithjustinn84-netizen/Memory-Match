package io.github.smithjustinn.ui.game.components.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.ScoreBreakdown
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.best_score_label
import io.github.smithjustinn.resources.buy_in_back_to_lobby
import io.github.smithjustinn.resources.casino_header_title
import io.github.smithjustinn.resources.double_rewards
import io.github.smithjustinn.resources.double_rewards_ad_note
import io.github.smithjustinn.resources.game_complete
import io.github.smithjustinn.resources.game_over
import io.github.smithjustinn.resources.hud_pairs_found_format
import io.github.smithjustinn.resources.moves_label
import io.github.smithjustinn.resources.play_again
import io.github.smithjustinn.resources.receipt_daily_bonus_collected
import io.github.smithjustinn.resources.receipt_final_score
import io.github.smithjustinn.resources.receipt_new_high_score
import io.github.smithjustinn.resources.receipt_one_pair_short
import io.github.smithjustinn.resources.score_combo_bonus_label
import io.github.smithjustinn.resources.score_daily_challenge_bonus
import io.github.smithjustinn.resources.score_match_points_label
import io.github.smithjustinn.resources.score_move_efficiency
import io.github.smithjustinn.resources.score_time_bonus
import io.github.smithjustinn.resources.share_receipt
import io.github.smithjustinn.resources.time_label
import io.github.smithjustinn.resources.time_left_label
import io.github.smithjustinn.resources.times_up
import io.github.smithjustinn.resources.total_payout
import io.github.smithjustinn.theme.CARD_PAPER_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.ChipFace
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.components.ShopIcons
import io.github.smithjustinn.ui.extensions.pokerClickable
import io.github.smithjustinn.ui.splash.BrassDiamondOrnament
import io.github.smithjustinn.utils.formatGrouped
import io.github.smithjustinn.utils.formatTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val INITIAL_SCALE = 0.8f
private const val COMPACT_HEIGHT_THRESHOLD_DP = 450

private const val RECEIPT_MAX_WIDTH_DP = 400
private const val RECEIPT_TILT_DEGREES = -1f
private const val RECEIPT_CORNER_DP = 6
private const val RECEIPT_ELEVATION_DP = 18
private const val RECEIPT_TOP_PADDING_DP = 28
private const val RECEIPT_SECTION_GAP_DP = 15
private const val RECEIPT_ROW_GAP_DP = 10
private const val HEADER_LINE_GAP_DP = 6
private const val HEADER_ORNAMENT_PADDING_DP = 2
private const val RECEIPT_PAPER_TEXTURE_FACTOR = 0.7f
private const val ACTION_GAP_DP = 12

private val TitleFontSize = 44.sp
private val TitleMinFontSize = 28.sp
private const val TOTAL_CHIP_ICON_DP = 36
private val StampFontSize = 13.sp
private const val STAMP_TILT_DEGREES = -3f
private const val STAMP_BORDER_DP = 1.5f
private val TitleLineHeight = 48.sp
private val TitleTracking = (-0.01).em
private val TotalLabelFontSize = 14.sp
private val TotalLabelMinFontSize = 11.sp
private val TotalLabelTracking = 0.1.em
private val TotalValueFontSize = 44.sp

@Composable
fun ResultsCard(
    isWon: Boolean,
    highScore: Int,
    moves: Int,
    elapsedTimeSeconds: Long,
    scoreBreakdown: ScoreBreakdown,
    onPlayAgain: () -> Unit,
    onShareReplay: () -> Unit = {},
    onDoubleRewards: () -> Unit = {},
    canDoubleRewards: Boolean = false,
    modifier: Modifier = Modifier,
    mode: GameMode = GameMode.TIME_ATTACK,
    onScoreTick: () -> Unit = {},
    onChipLanded: (Int) -> Unit = {},
    onBackToLobby: (() -> Unit)? = null,
    isNewHighScore: Boolean = false,
    pairsFound: Int = 0,
    totalPairs: Int = 0,
) {
    val isTimeAttack = mode == GameMode.TIME_ATTACK
    val titleRes =
        when {
            isWon -> Res.string.game_complete
            isTimeAttack -> Res.string.times_up
            else -> Res.string.game_over
        }

    val animatedScore = rememberAnimatedScore(scoreBreakdown.earnedCurrency, onChipLanded, onScoreTick)
    val scale = rememberResultsScale()
    val roundedScore = remember(animatedScore) { derivedStateOf { animatedScore.value.roundToInt() } }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Pin the actions to the bottom when there is room; otherwise scroll everything together.
        val viewport =
            if (constraints.hasBoundedHeight &&
                maxHeight >= COMPACT_HEIGHT_THRESHOLD_DP.dp
            ) {
                maxHeight
            } else {
                null
            }

        ResultsLayout(
            viewport = viewport,
            receipt = {
                Receipt(scale = { scale.value }) {
                    CasinoHeader(titleRes, resultLine(isWon, scoreBreakdown.totalScore, pairsFound, totalPairs))
                    ReceiptDivider()
                    // A lost round scores nothing, so it has no line items.
                    if (scoreBreakdown != ScoreBreakdown()) {
                        PayoutSection(scoreBreakdown, isDaily = mode == GameMode.DAILY_CHALLENGE)
                    }
                    GameStatsRow(
                        moves = moves,
                        // A lost Time Attack always ends on 00:00, which says nothing.
                        timeText =
                            when {
                                !isTimeAttack -> stringResource(Res.string.time_label, formatTime(elapsedTimeSeconds))
                                isWon -> stringResource(Res.string.time_left_label, formatTime(elapsedTimeSeconds))
                                else -> null
                            },
                    )
                    ReceiptDivider()
                    TotalPayout(
                        animatedScore = { roundedScore.value },
                        highScore = highScore,
                        payout = scoreBreakdown.earnedCurrency,
                        progress = { animatedScore.value / scoreBreakdown.earnedCurrency.coerceAtLeast(1) },
                        isNewHighScore = isNewHighScore,
                    )
                }
            },
            actions = {
                ResultsActions(onPlayAgain, onShareReplay, onDoubleRewards, canDoubleRewards, onBackToLobby)
            },
        )
    }
}

/**
 * Places the receipt above the actions. With a [viewport] the actions sit at its bottom and the
 * receipt shrinks uniformly (down to [MIN_FIT_SCALE]) to fit the space above them; when even that
 * is too tall, or there is no viewport, the two stack and scroll together instead of overlapping.
 */
@Composable
private fun ResultsLayout(
    viewport: Dp?,
    receipt: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    val spacing = PokerTheme.spacing

    Layout(
        contents = listOf(receipt, actions),
        modifier =
            Modifier
                .widthIn(max = RECEIPT_MAX_WIDTH_DP.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.large),
    ) { (receiptMeasurables, actionMeasurables), constraints ->
        val width = constraints.maxWidth
        val childConstraints = Constraints(minWidth = width, maxWidth = width)
        val actionsPlaceable = actionMeasurables.first().measure(childConstraints)
        val receiptPlaceable = receiptMeasurables.first().measure(childConstraints)

        // Vertical padding leaves room for the tilt, the torn edge and the drop shadow.
        val top = spacing.large.roundToPx()
        val bottom = spacing.extraLarge.roundToPx()
        val viewportHeight = viewport?.roundToPx()
        val room = viewportHeight?.let { it - top - bottom - actionsPlaceable.height } ?: Int.MAX_VALUE
        val fitScale =
            if (receiptPlaceable.height > room) {
                (room.toFloat() / receiptPlaceable.height).coerceAtLeast(MIN_FIT_SCALE)
            } else {
                1f
            }
        val stackedHeight = top + (receiptPlaceable.height * fitScale).roundToInt() + bottom + actionsPlaceable.height
        val height = maxOf(stackedHeight, viewportHeight ?: 0)

        layout(width, height) {
            receiptPlaceable.placeWithLayer(0, top) {
                scaleX = fitScale
                scaleY = fitScale
                transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 0f)
            }
            actionsPlaceable.place(0, height - actionsPlaceable.height)
        }
    }
}

private const val MIN_FIT_SCALE = 0.6f

/** Tilted slip of warm linen card-stock paper with rounded top corners and a torn bottom edge. */
@Composable
private fun Receipt(
    scale: () -> Float,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PokerTheme.colors
    val cardPaperBrush = PokerTheme.textures.cardPaperBrush
    val paperBrush =
        remember(colors.cardStock, colors.ivory) {
            Brush.verticalGradient(colors = listOf(colors.cardStock, colors.ivory))
        }
    val paperShape = RoundedCornerShape(topStart = RECEIPT_CORNER_DP.dp, topEnd = RECEIPT_CORNER_DP.dp)

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val entranceScale = scale()
                    scaleX = entranceScale
                    scaleY = entranceScale
                    rotationZ = RECEIPT_TILT_DEGREES
                },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .shadow(elevation = RECEIPT_ELEVATION_DP.dp, shape = paperShape)
                    .background(paperBrush)
                    .drawBehind {
                        if (cardPaperBrush != null) {
                            drawRect(
                                brush = cardPaperBrush,
                                alpha = CARD_PAPER_TEXTURE_ALPHA * RECEIPT_PAPER_TEXTURE_FACTOR,
                            )
                        }
                    }.padding(horizontal = PokerTheme.spacing.large)
                    .padding(top = RECEIPT_TOP_PADDING_DP.dp, bottom = PokerTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(RECEIPT_SECTION_GAP_DP.dp),
            content = content,
        )
        ReceiptEdge(color = colors.ivory)
    }
}

/** What the round came to: the score of a win, or how close a loss got. */
@Composable
private fun resultLine(
    isWon: Boolean,
    finalScore: Int,
    pairsFound: Int,
    totalPairs: Int,
): String =
    when {
        isWon -> stringResource(Res.string.receipt_final_score, formatGrouped(finalScore.toLong()))
        pairsFound == totalPairs - 1 -> stringResource(Res.string.receipt_one_pair_short)
        else -> stringResource(Res.string.hud_pairs_found_format, pairsFound, totalPairs)
    }

@Composable
private fun CasinoHeader(
    titleRes: StringResource,
    result: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HEADER_LINE_GAP_DP.dp),
    ) {
        ReceiptCaption(
            text = stringResource(Res.string.casino_header_title),
            tracking = ReceiptHeaderTracking,
        )
        Text(
            text = stringResource(titleRes),
            style =
                TextStyle(
                    fontFamily = PokerTheme.fonts.display,
                    fontWeight = FontWeight.Bold,
                    fontSize = TitleFontSize,
                    lineHeight = TitleLineHeight,
                    letterSpacing = TitleTracking,
                ),
            color = PokerTheme.colors.ink,
            textAlign = TextAlign.Center,
            // Long titles shrink to stay on one line, so the receipt keeps its height on phones.
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = TitleMinFontSize, maxFontSize = TitleFontSize),
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        BrassDiamondOrnament(
            progressProvider = { 1f },
            modifier = Modifier.padding(vertical = HEADER_ORNAMENT_PADDING_DP.dp),
        )
        Text(
            text = result,
            style =
                PokerTheme.typography.titleMedium.copy(
                    fontFamily = PokerTheme.fonts.mono,
                    fontWeight = FontWeight.Bold,
                ),
            color = PokerTheme.colors.ink,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 18.sp),
        )
    }
}

@Composable
private fun PayoutSection(
    scoreBreakdown: ScoreBreakdown,
    isDaily: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(RECEIPT_ROW_GAP_DP.dp),
    ) {
        PayoutRow(stringResource(Res.string.score_match_points_label), scoreBreakdown.basePoints)
        if (scoreBreakdown.comboBonus > 0) {
            PayoutRow(stringResource(Res.string.score_combo_bonus_label), scoreBreakdown.comboBonus)
        }
        PayoutRow(stringResource(Res.string.score_time_bonus), scoreBreakdown.timeBonus)
        PayoutRow(stringResource(Res.string.score_move_efficiency), scoreBreakdown.moveBonus)
        if (scoreBreakdown.dailyChallengeBonus > 0) {
            PayoutRow(stringResource(Res.string.score_daily_challenge_bonus), scoreBreakdown.dailyChallengeBonus)
        } else if (isDaily) {
            // A replay pays less than the day's first win; say why.
            ReceiptCaption(text = stringResource(Res.string.receipt_daily_bonus_collected))
        }
    }
}

@Composable
private fun GameStatsRow(
    moves: Int,
    timeText: String?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ReceiptCaption(text = stringResource(Res.string.moves_label, moves))
        if (timeText != null) ReceiptCaption(text = timeText)
    }
}

@Composable
private fun TotalPayout(
    animatedScore: () -> Int,
    highScore: Int,
    payout: Int,
    progress: () -> Float,
    isNewHighScore: Boolean,
) {
    val monoBold = TextStyle(fontFamily = PokerTheme.fonts.mono, fontWeight = FontWeight.Bold)

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.extraSmall),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RECEIPT_ROW_GAP_DP.dp),
        ) {
            Text(
                text = stringResource(Res.string.total_payout).uppercase(),
                style = monoBold.copy(fontSize = TotalLabelFontSize, letterSpacing = TotalLabelTracking),
                color = PokerTheme.colors.ink,
                // The chip icon names the currency, so one word is enough; a big total on a narrow phone
                // shrinks it, never below 11sp.
                maxLines = 1,
                softWrap = false,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = TotalLabelMinFontSize,
                        maxFontSize = TotalLabelFontSize,
                    ),
                modifier = Modifier.weight(1f).alignByBaseline(),
            )
            val chipModifier = Modifier.size(TOTAL_CHIP_ICON_DP.dp).align(Alignment.CenterVertically)
            val totalColor = if (payout <= 0) PokerTheme.colors.tacticalRed else PokerTheme.colors.ink
            if (payout > 0) {
                PayoutChips(progress, chipModifier)
            } else {
                Icon(ShopIcons.CasinoChip, contentDescription = null, modifier = chipModifier, tint = totalColor)
            }
            // Reserve the final width so the stack stays still as digits are added.
            val amountStyle = monoBold.copy(fontSize = TotalValueFontSize, lineHeight = TotalValueFontSize)
            // Screen readers get the final amount at once, not wherever the count has got to.
            val payoutText = formatGrouped(payout.toLong())
            Box(
                modifier = Modifier.alignByBaseline().clearAndSetSemantics { text = AnnotatedString(payoutText) },
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = payoutText,
                    style = amountStyle,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alpha(0f),
                )
                Text(
                    text = formatGrouped(animatedScore().toLong()),
                    style = amountStyle,
                    color = totalColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (isNewHighScore) {
            NewHighScoreStamp()
        } else if (highScore > 0) {
            ReceiptCaption(text = stringResource(Res.string.best_score_label, formatGrouped(highScore.toLong())))
        }
    }
}

/** The stack follows the existing count-up, including reduced motion and any reward update. */
@Composable
private fun PayoutChips(
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Box(modifier = modifier) {
        repeat(PAYOUT_CHIP_COUNT) { index ->
            ChipFace(
                contentColor = if (index == 1) colors.tacticalRed else colors.ink,
                accentColor = colors.goldenYellow,
                modifier =
                    Modifier.matchParentSize().graphicsLayer {
                        val landing = (progress() * PAYOUT_CHIP_COUNT - index).coerceIn(0f, 1f)
                        val remaining = 1f - landing
                        alpha = landing
                        translationY = (1 - index) * 7.dp.toPx() - remaining * remaining * 14.dp.toPx()
                        rotationX = 55f
                        cameraDistance = 16f * density
                        shadowElevation = 2.dp.toPx()
                        shape = CircleShape
                    },
            )
        }
    }
}

/** A rubber-stamp mark on the receipt, in place of the "Best" line, when this round set the record. */
@Composable
private fun NewHighScoreStamp() {
    val stampColor = PokerTheme.colors.tacticalRed
    val shape = PokerTheme.shapes.small

    Text(
        text = stringResource(Res.string.receipt_new_high_score).uppercase(),
        style =
            TextStyle(
                fontFamily = PokerTheme.fonts.mono,
                fontWeight = FontWeight.Bold,
                fontSize = StampFontSize,
                letterSpacing = TotalLabelTracking,
            ),
        color = stampColor,
        maxLines = 1,
        modifier =
            Modifier
                .graphicsLayer { rotationZ = STAMP_TILT_DEGREES }
                .border(STAMP_BORDER_DP.dp, stampColor, shape)
                .padding(horizontal = PokerTheme.spacing.small, vertical = PokerTheme.spacing.extraSmall),
    )
}

@Composable
private fun ResultsActions(
    onPlayAgain: () -> Unit,
    onShareReplay: () -> Unit,
    onDoubleRewards: () -> Unit,
    canDoubleRewards: Boolean,
    onBackToLobby: (() -> Unit)?,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ACTION_GAP_DP.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // PokerButton performs the haptic itself: heavy for primary, light otherwise.
        PokerButton(
            text = stringResource(Res.string.play_again),
            onClick = onPlayAgain,
            modifier = Modifier.fillMaxWidth(),
            isPrimary = true,
            showSheen = true,
        )

        if (canDoubleRewards) {
            DoubleRewardsAction(onDoubleRewards)
        }

        PokerButton(
            text = stringResource(Res.string.share_receipt),
            onClick = onShareReplay,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = AppIcons.Share,
        )

        if (onBackToLobby != null) {
            Box(
                modifier =
                    Modifier
                        .height(LOBBY_LINK_HEIGHT_DP.dp)
                        .clip(PokerTheme.shapes.medium)
                        .pokerClickable(onClick = onBackToLobby, role = Role.Button)
                        .padding(horizontal = PokerTheme.spacing.medium),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.buy_in_back_to_lobby),
                    style = PokerTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = PokerTheme.colors.champagneGold,
                )
            }
        }
    }
}

private const val LOBBY_LINK_HEIGHT_DP = 44

@Composable
private fun DoubleRewardsAction(onDoubleRewards: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PokerButton(
            text = stringResource(Res.string.double_rewards),
            onClick = onDoubleRewards,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(Res.string.double_rewards_ad_note),
            style = PokerTheme.typography.bodySmall,
            color = PokerTheme.colors.sageLight,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun rememberResultsScale(): State<Float> {
    val scale = remember { Animatable(INITIAL_SCALE) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
        )
    }
    // Returned as a State so the spring is read in the receipt's layer block, not in composition.
    return remember(scale) { scale.asState() }
}
