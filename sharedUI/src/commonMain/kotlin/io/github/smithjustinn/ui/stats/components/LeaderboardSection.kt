package io.github.smithjustinn.ui.stats.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.domain.models.DifficultyLevel
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.domain.models.LeaderboardEntry
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.no_stats_yet
import io.github.smithjustinn.resources.pairs_format
import io.github.smithjustinn.resources.score_label
import io.github.smithjustinn.resources.stats_moves_header
import io.github.smithjustinn.resources.stats_time_header
import io.github.smithjustinn.resources.stats_time_left_header
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppCard
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.BrassHairlineDivider
import io.github.smithjustinn.ui.components.ParlorSectionHeader
import io.github.smithjustinn.ui.components.brassMedallionBorder
import io.github.smithjustinn.ui.start.displayNameRes
import io.github.smithjustinn.utils.formatGrouped
import io.github.smithjustinn.utils.formatTime
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

@Composable
fun LeaderboardSection(
    level: DifficultyLevel,
    entries: ImmutableList<LeaderboardEntry>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(HEADING_GAP_DP.dp),
    ) {
        ParlorSectionHeader(
            title = stringResource(level.type.displayNameRes),
            trailingContent = {
                Text(
                    text = stringResource(Res.string.pairs_format, level.pairs).uppercase(),
                    style =
                        PokerTheme.typography.labelSmall.copy(
                            fontFamily = PokerTheme.fonts.mono,
                            letterSpacing = LABEL_LETTER_SPACING_EM.em,
                        ),
                    color = PokerTheme.colors.sageLight,
                    maxLines = 1,
                )
            },
        )

        AppCard {
            if (entries.isEmpty()) {
                LeaderboardEmptyState()
            } else {
                entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        BrassHairlineDivider(
                            modifier = Modifier.padding(vertical = ROW_DIVIDER_VERTICAL_PADDING_DP.dp),
                            alpha = ROW_DIVIDER_ALPHA,
                        )
                    }
                    LeaderboardRow(index + 1, entry)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardEmptyState() {
    val colors = PokerTheme.colors

    Column(
        modifier = Modifier.padding(vertical = PokerTheme.spacing.large).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyTrophyMedallion()

        Spacer(modifier = Modifier.height(PokerTheme.spacing.medium))

        Text(
            text = stringResource(Res.string.no_stats_yet),
            style = PokerTheme.typography.titleMedium,
            color = colors.ivory,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(PokerTheme.spacing.small))

        BrassHairlineDivider(
            modifier = Modifier.width(EMPTY_DIVIDER_WIDTH_DP.dp),
            alpha = EMPTY_DIVIDER_ALPHA,
        )
    }
}

@Composable
private fun EmptyTrophyMedallion() {
    val colors = PokerTheme.colors
    val fillBrush = Brush.verticalGradient(colors = listOf(colors.feltGreenTop, colors.feltGreenDark))
    val border = brassMedallionBorder()
    val champagne = colors.champagneGold
    val gold = colors.goldenYellow

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(EMPTY_MEDALLION_SIZE_DP.dp)
                .drawBehind {
                    val glowRadius = size.maxDimension * EMPTY_GLOW_RADIUS_FACTOR
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors = listOf(gold.copy(alpha = EMPTY_GLOW_ALPHA), Color.Transparent),
                                center = center,
                                radius = glowRadius,
                            ),
                        radius = glowRadius,
                        center = center,
                    )
                }.shadow(elevation = MEDAL_SHADOW_DP.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(fillBrush)
                .drawBehind {
                    val strokePx = MEDAL_SPECULAR_STROKE_DP.dp.toPx()
                    val inset = MEDAL_BORDER_WIDTH_DP.dp.toPx() + strokePx / 2f
                    val radius = (size.minDimension / 2f - inset).coerceAtLeast(0f)
                    if (radius > 0f) {
                        drawCircle(
                            brush =
                                Brush.verticalGradient(
                                    0f to champagne.copy(alpha = EMPTY_SPECULAR_ALPHA),
                                    MEDAL_SPECULAR_FADE_STOP to Color.Transparent,
                                ),
                            radius = radius,
                            center = center,
                            style = Stroke(width = strokePx),
                        )
                    }
                }.border(border = border, shape = CircleShape),
    ) {
        Icon(
            imageVector = AppIcons.Trophy,
            contentDescription = null,
            modifier = Modifier.size(EMPTY_ICON_SIZE_DP.dp),
            tint = colors.champagneGold,
        )
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
) {
    val colors = PokerTheme.colors
    val scoreDescription = stringResource(Res.string.score_label, entry.score)
    val timeLabel =
        if (entry.gameMode == GameMode.TIME_ATTACK) Res.string.stats_time_left_header else Res.string.stats_time_header
    val scoreColor = if (rank == RANK_1) colors.champagneGold else colors.ivory

    Row(
        // One stop per entry for a screen reader, not one per number.
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RankMedal(rank)

        // The time and moves drop below the score when large text leaves no room beside it.
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.clearAndSetSemantics { contentDescription = scoreDescription }) {
                Text(
                    text = formatGrouped(entry.score.toLong()),
                    style =
                        PokerTheme.typography.titleLarge.copy(
                            fontFamily = PokerTheme.fonts.mono,
                            fontWeight = FontWeight.Bold,
                            fontSize = SCORE_SP.sp,
                            lineHeight = SCORE_LINE_HEIGHT_SP.sp,
                        ),
                    color = scoreColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(ROW_GAP_DP.dp)) {
                StatMiniItem(
                    label = stringResource(timeLabel),
                    value = formatTime(entry.timeSeconds),
                    modifier = Modifier.widthIn(min = TIME_MIN_WIDTH_DP.dp),
                )
                StatMiniItem(
                    label = stringResource(Res.string.stats_moves_header),
                    value = entry.moves.toString(),
                    modifier = Modifier.widthIn(min = MOVES_MIN_WIDTH_DP.dp),
                )
            }
        }
    }
}

private data class MedalPalette(
    val fillColors: List<Color>,
    val borderColors: List<Color>,
    val specularColor: Color,
    val textColor: Color,
)

@Composable
private fun rememberMedalPalette(rank: Int): MedalPalette? {
    val colors = PokerTheme.colors
    return when (rank) {
        RANK_1 ->
            MedalPalette(
                fillColors = listOf(colors.champagneGold, colors.goldenYellow, colors.goldDeep),
                borderColors = listOf(colors.champagneGold, colors.bronzeShadow),
                specularColor = colors.ivory.copy(alpha = MEDAL_GOLD_SPECULAR_ALPHA),
                textColor = colors.onGold,
            )
        RANK_2 ->
            MedalPalette(
                fillColors =
                    listOf(
                        lerp(colors.ivory, colors.silver, SILVER_HIGHLIGHT_FRACTION),
                        colors.silver,
                        lerp(colors.silver, colors.ink, SILVER_SHADOW_FRACTION),
                    ),
                borderColors =
                    listOf(
                        colors.ivory.copy(alpha = SILVER_BORDER_TOP_ALPHA),
                        lerp(colors.silver, colors.ink, SILVER_BORDER_SHADOW_FRACTION),
                    ),
                specularColor = colors.ivory.copy(alpha = MEDAL_SILVER_SPECULAR_ALPHA),
                textColor = colors.ink,
            )
        RANK_3 ->
            MedalPalette(
                fillColors =
                    listOf(
                        lerp(colors.champagneGold, colors.bronze, BRONZE_HIGHLIGHT_FRACTION),
                        colors.bronze,
                        colors.bronzeShadow,
                    ),
                borderColors =
                    listOf(
                        lerp(colors.champagneGold, colors.bronze, BRONZE_BORDER_FRACTION),
                        colors.bronzeShadow,
                    ),
                specularColor = colors.champagneGold.copy(alpha = MEDAL_BRONZE_SPECULAR_ALPHA),
                textColor = colors.onGold,
            )
        else -> null
    }
}

@Composable
private fun RankMedal(rank: Int) {
    val colors = PokerTheme.colors
    val palette = rememberMedalPalette(rank)

    if (palette != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(MEDAL_SIZE_DP.dp)
                    .shadow(elevation = MEDAL_SHADOW_DP.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(palette.fillColors))
                    .drawBehind {
                        val strokePx = MEDAL_SPECULAR_STROKE_DP.dp.toPx()
                        val inset = MEDAL_BORDER_WIDTH_DP.dp.toPx() + strokePx / 2f
                        val radius = (size.minDimension / 2f - inset).coerceAtLeast(0f)
                        if (radius > 0f) {
                            drawCircle(
                                brush =
                                    Brush.verticalGradient(
                                        0f to palette.specularColor,
                                        MEDAL_SPECULAR_FADE_STOP to Color.Transparent,
                                    ),
                                radius = radius,
                                center = center,
                                style = Stroke(width = strokePx),
                            )
                        }
                    }.border(
                        width = MEDAL_BORDER_WIDTH_DP.dp,
                        brush = Brush.verticalGradient(palette.borderColors),
                        shape = CircleShape,
                    ),
        ) {
            Text(
                text = rank.toString(),
                style =
                    PokerTheme.typography.labelLarge.copy(
                        fontFamily = PokerTheme.fonts.mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = MEDAL_RANK_SP.sp,
                    ),
                color = palette.textColor,
            )
        }
    } else {
        val recessedFill =
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.feltGreenDark.copy(alpha = UNRANKED_FILL_TOP_ALPHA),
                        colors.oakWood.copy(alpha = UNRANKED_FILL_BOTTOM_ALPHA),
                    ),
            )
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(MEDAL_SIZE_DP.dp)
                    .clip(CircleShape)
                    .background(recessedFill)
                    .border(
                        width = UNRANKED_BORDER_WIDTH_DP.dp,
                        color = colors.goldenYellow.copy(alpha = UNRANKED_BORDER_ALPHA),
                        shape = CircleShape,
                    ),
        ) {
            Text(
                text = rank.toString(),
                style =
                    PokerTheme.typography.labelLarge.copy(
                        fontFamily = PokerTheme.fonts.mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = MEDAL_RANK_SP.sp,
                    ),
                color = colors.sageLight,
            )
        }
    }
}

@Composable
private fun StatMiniItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label.uppercase(),
            style =
                PokerTheme.typography.labelSmall.copy(
                    fontSize = STAT_LABEL_SP.sp,
                    letterSpacing = LABEL_LETTER_SPACING_EM.em,
                ),
            color = PokerTheme.colors.sage,
            maxLines = 1,
        )
        Text(
            text = value,
            style =
                PokerTheme.typography.bodyMedium.copy(
                    fontFamily = PokerTheme.fonts.mono,
                    fontWeight = FontWeight.Medium,
                    fontSize = STAT_VALUE_SP.sp,
                ),
            color = PokerTheme.colors.ivory,
            maxLines = 1,
        )
    }
}

private const val HEADING_GAP_DP = 12
private const val ROW_DIVIDER_VERTICAL_PADDING_DP = 12
private const val ROW_DIVIDER_ALPHA = 0.20f
private const val ROW_GAP_DP = 12
private const val SCORE_SP = 20
private const val SCORE_LINE_HEIGHT_SP = 24
private const val TIME_MIN_WIDTH_DP = 52
private const val MOVES_MIN_WIDTH_DP = 46
private const val STAT_LABEL_SP = 10
private const val STAT_VALUE_SP = 14
private const val LABEL_LETTER_SPACING_EM = 0.08f

private const val RANK_1 = 1
private const val RANK_2 = 2
private const val RANK_3 = 3
private const val MEDAL_SIZE_DP = 36
private const val MEDAL_RANK_SP = 15
private const val MEDAL_SHADOW_DP = 4
private const val MEDAL_BORDER_WIDTH_DP = 1.5f
private const val MEDAL_SPECULAR_STROKE_DP = 1f
private const val MEDAL_SPECULAR_FADE_STOP = 0.50f
private const val MEDAL_GOLD_SPECULAR_ALPHA = 0.65f
private const val MEDAL_SILVER_SPECULAR_ALPHA = 0.70f
private const val MEDAL_BRONZE_SPECULAR_ALPHA = 0.55f
private const val SILVER_HIGHLIGHT_FRACTION = 0.35f
private const val SILVER_SHADOW_FRACTION = 0.28f
private const val SILVER_BORDER_TOP_ALPHA = 0.85f
private const val SILVER_BORDER_SHADOW_FRACTION = 0.45f
private const val BRONZE_HIGHLIGHT_FRACTION = 0.55f
private const val BRONZE_BORDER_FRACTION = 0.40f
private const val UNRANKED_FILL_TOP_ALPHA = 0.85f
private const val UNRANKED_FILL_BOTTOM_ALPHA = 0.75f
private const val UNRANKED_BORDER_WIDTH_DP = 1f
private const val UNRANKED_BORDER_ALPHA = 0.24f

private const val EMPTY_MEDALLION_SIZE_DP = 64
private const val EMPTY_ICON_SIZE_DP = 30
private const val EMPTY_GLOW_ALPHA = 0.18f
private const val EMPTY_GLOW_RADIUS_FACTOR = 0.90f
private const val EMPTY_SPECULAR_ALPHA = 0.52f
private const val EMPTY_DIVIDER_WIDTH_DP = 72
private const val EMPTY_DIVIDER_ALPHA = 0.32f
