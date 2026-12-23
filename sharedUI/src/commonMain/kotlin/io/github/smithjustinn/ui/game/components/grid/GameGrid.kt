package io.github.smithjustinn.ui.game.components.grid

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import io.github.smithjustinn.domain.models.CardState
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.splash_dealing_cards
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.assets.getPreferredColor
import io.github.smithjustinn.ui.assets.toColor
import io.github.smithjustinn.ui.game.LocalTableOrigin
import io.github.smithjustinn.ui.game.components.cards.CARD_CORNER_RADIUS_DP
import io.github.smithjustinn.ui.game.components.cards.CardContent
import io.github.smithjustinn.ui.game.components.cards.CardVisualState
import io.github.smithjustinn.ui.game.components.cards.LocalSealCache
import io.github.smithjustinn.ui.game.components.cards.PlayingCard
import io.github.smithjustinn.ui.game.components.cards.SealCache
import io.github.smithjustinn.ui.game.components.cards.WarmMatchFoil
import io.github.smithjustinn.ui.game.components.effects.ExplosionEffect
import io.github.smithjustinn.ui.game.components.effects.ScoreFlyingEffect
import io.github.smithjustinn.ui.game.positionInTable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private data class CardLayoutInfo(
    val position: Offset,
    val size: Size,
)

@Composable
internal fun GameGrid(
    gridCardState: GridCardState,
    settings: GridSettings,
    onCardClick: (Int) -> Unit,
    scorePositionInTable: Offset = Offset.Zero,
    bottomInset: Dp = 0.dp,
) {
    val cardLayouts = remember { mutableStateMapOf<Int, CardLayoutInfo>() }
    var gridPosition by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        val tableOrigin = LocalTableOrigin.current
        val effectsOriginModifier =
            remember(insets, tableOrigin) {
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(insets)
                    .onGloballyPositioned { layoutCoordinates ->
                        gridPosition = layoutCoordinates.positionInTable(tableOrigin)
                    }
            }
        // Measure the inset origin used by the flying score and match effects.
        Spacer(modifier = effectsOriginModifier)
        WarmMatchFoil()

        if (gridCardState.cards.isNotEmpty()) {
            // The table area is what remains above the bottom HUD panel (bottomInset).
            val tableHeight = (maxHeight - bottomInset).coerceAtLeast(0.dp)
            val layoutConfig =
                rememberGridLayoutConfig(
                    screenWidth = maxWidth,
                    screenHeight = tableHeight,
                    cardCount = gridCardState.cards.size,
                )

            val seals = remember(constraints, bottomInset, PokerTheme.colors, settings.isHeatMode) { SealCache() }
            CompositionLocalProvider(LocalSealCache provides seals) {
                GridContent(
                    gridCardState = gridCardState,
                    layoutConfig = layoutConfig,
                    availableWidth = maxWidth,
                    bottomInset = bottomInset,
                    settings = settings,
                    onCardClick = onCardClick,
                    cardLayouts = cardLayouts,
                )
            }

            // Chips and sparks in flight; the HUD's numbers say the same without them.
            if (!PokerTheme.isMotionReduced) {
                GridEffects(
                    gridCardState = gridCardState,
                    settings = settings,
                    cardLayouts = cardLayouts,
                    gridPosition = gridPosition,
                    scorePositionInTable = scorePositionInTable,
                )
            }
        } else {
            val loadingDescription = stringResource(Res.string.splash_dealing_cards)
            CircularProgressIndicator(
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .semantics { contentDescription = loadingDescription },
                color = PokerTheme.colors.goldenYellow,
            )
        }
    }
}

@Composable
private fun rememberGridLayoutConfig(
    screenWidth: Dp,
    screenHeight: Dp,
    cardCount: Int,
): GridLayoutConfig {
    val isLandscape = screenWidth > screenHeight
    val isCompactHeight = screenHeight < COMPACT_HEIGHT_THRESHOLD_DP.dp
    val isWide = screenWidth > WIDE_WIDTH_THRESHOLD_DP.dp

    val screenConfig =
        GridScreenConfig(
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            isWide = isWide,
            isLandscape = isLandscape,
            isCompactHeight = isCompactHeight,
        )

    val metrics = remember(cardCount, screenConfig) { calculateGridMetrics(cardCount, screenConfig) }
    val spacing = remember(screenConfig) { calculateGridSpacing(screenConfig) }

    return remember(metrics, spacing) { GridLayoutConfig(metrics, spacing) }
}

@Composable
private fun GridEffects(
    gridCardState: GridCardState,
    settings: GridSettings,
    cardLayouts: Map<Int, CardLayoutInfo>,
    gridPosition: Offset,
    scorePositionInTable: Offset,
) {
    GridExplosionEffect(
        show = settings.showComboExplosion,
        lastMatchedIds = gridCardState.lastMatchedIds,
        cardLayouts = cardLayouts,
        gridPosition = gridPosition,
    )

    ScoreFlyingGridEffect(
        lastMatchedIds = gridCardState.lastMatchedIds,
        cardLayouts = cardLayouts,
        gridPosition = gridPosition,
        scorePositionInTable = scorePositionInTable,
    )
}

private const val COMPACT_HEIGHT_THRESHOLD_DP = 500
private const val WIDE_WIDTH_THRESHOLD_DP = 800

@Composable
private fun ScoreFlyingGridEffect(
    lastMatchedIds: ImmutableList<Int>,
    cardLayouts: Map<Int, CardLayoutInfo>,
    gridPosition: Offset,
    scorePositionInTable: Offset,
) {
    if (lastMatchedIds.isNotEmpty() && scorePositionInTable != Offset.Zero) {
        // Hands the effect the same list until a position really changes, so it can skip.
        val matchPositions by
            remember(lastMatchedIds, gridPosition, cardLayouts) {
                derivedStateOf(structuralEqualityPolicy()) {
                    lastMatchedIds.mapNotNull { id ->
                        cardLayouts[id]?.let { info ->
                            info.position - gridPosition + Offset(info.size.width / 2, info.size.height / 2)
                        }
                    }
                }
            }

        if (matchPositions.isNotEmpty()) {
            val relativeTarget = scorePositionInTable - gridPosition
            ScoreFlyingEffect(
                matchPositions = matchPositions,
                targetPosition = relativeTarget,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun GridContent(
    gridCardState: GridCardState,
    layoutConfig: GridLayoutConfig,
    availableWidth: Dp,
    bottomInset: Dp,
    settings: GridSettings,
    onCardClick: (Int) -> Unit,
    cardLayouts: SnapshotStateMap<Int, CardLayoutInfo>,
) {
    val lastMatchedIdsSet =
        remember(gridCardState.lastMatchedIds) {
            gridCardState.lastMatchedIds.toSet()
        }

    val swappedIds = rememberSwappedIds(gridCardState.cards)
    // The two cards of a Mirage swap slide over the rest. A new deal must not: it would show where cards went.
    val swapSlide =
        if (swappedIds.isEmpty() || PokerTheme.isMotionReduced) {
            null
        } else {
            tween<IntOffset>(SWAP_SLIDE_MS, easing = FastOutSlowInEasing)
        }

    // Each cell's width, worked out the way the fixed-column grid splits it, so card faces can size
    // their type without measuring themselves (a BoxWithConstraints per face built mid-flip).
    val cardWidth =
        remember(layoutConfig, availableWidth) {
            val spacing = layoutConfig.spacing
            val columns = layoutConfig.metrics.columns
            val gridWidth = minOf(availableWidth, layoutConfig.metrics.maxWidth)
            val content = gridWidth - spacing.horizontalPadding * 2 - spacing.horizontalSpacing * (columns - 1)
            (content / columns).coerceAtLeast(0.dp)
        }

    LazyVerticalGrid(
        columns = layoutConfig.metrics.cells,
        contentPadding =
            PaddingValues(
                start = layoutConfig.spacing.horizontalPadding,
                top = layoutConfig.spacing.topPadding,
                end = layoutConfig.spacing.horizontalPadding,
                bottom = layoutConfig.spacing.bottomPadding,
            ),
        // Centred on the table when the cards do not need the full height
        verticalArrangement = Arrangement.spacedBy(layoutConfig.spacing.verticalSpacing, Alignment.CenterVertically),
        horizontalArrangement = Arrangement.spacedBy(layoutConfig.spacing.horizontalSpacing),
        modifier =
            Modifier
                .padding(bottom = bottomInset)
                .fillMaxHeight()
                .widthIn(max = layoutConfig.metrics.maxWidth),
    ) {
        itemsIndexed(gridCardState.cards, key = { _, card -> card.id }) { index, card ->
            // Bolt: Pass boolean to prevent unnecessary recompositions of GridItem when matched list changes
            GridItem(
                card = card,
                position = index + 1,
                isPeeking = gridCardState.isPeeking,
                isRecentlyMatched = lastMatchedIdsSet.contains(card.id),
                cardTheme = settings.cardTheme,
                areSuitsMultiColored = settings.areSuitsMultiColored,
                isThirdEyeEnabled = settings.isThirdEyeEnabled,
                isHeatMode = settings.isHeatMode,
                cardLayouts = cardLayouts,
                cardWidth = cardWidth,
                onCardClick = onCardClick,
                modifier =
                    Modifier
                        .zIndex(if (card.id in swappedIds) 1f else 0f)
                        .animateItem(fadeInSpec = null, placementSpec = swapSlide, fadeOutSpec = null)
                        .swapHighlight(card.id in swappedIds),
            )
        }
    }
}

/**
 * The cards that have just changed places, for as long as they should be marked. The outline is there for
 * everyone: with reduced motion the cards jump, and it is all that shows which two did.
 */
@Composable
private fun rememberSwappedIds(cards: ImmutableList<CardState>): Set<Int> {
    val order = remember(cards) { cards.map { it.id } }
    val lastOrder = remember { mutableListOf<Int>() }
    // Worked out while composing, so the slide is already on when the grid places the cards.
    val moved =
        remember(order) {
            val changed = order.filterIndexed { place, id -> id != lastOrder.getOrNull(place) }.toSet()
            lastOrder.clear()
            lastOrder.addAll(order)
            // A swap comes with a pair turned up. A new deal can differ in two places too, but is all face down.
            changed.takeIf { it.size == SWAPPED_CARD_COUNT && cards.any { card -> card.isFaceUp } }.orEmpty()
        }
    var isMarked by remember(moved) { mutableStateOf(moved.isNotEmpty()) }
    LaunchedEffect(moved) {
        delay(SWAP_HIGHLIGHT_MS)
        isMarked = false
    }
    return if (isMarked) moved else emptySet()
}

@Composable
private fun Modifier.swapHighlight(isSwapped: Boolean): Modifier {
    if (!isSwapped) return this
    return border(SWAP_OUTLINE_DP.dp, PokerTheme.colors.softBlue, RoundedCornerShape(CARD_CORNER_RADIUS_DP.dp))
}

private const val SWAPPED_CARD_COUNT = 2
private const val SWAP_SLIDE_MS = 650
private const val SWAP_HIGHLIGHT_MS = 1_800L
private const val SWAP_OUTLINE_DP = 3

@Composable
private fun GridItem(
    card: CardState,
    position: Int,
    isPeeking: Boolean,
    isRecentlyMatched: Boolean,
    cardTheme: CardTheme,
    areSuitsMultiColored: Boolean,
    isThirdEyeEnabled: Boolean,
    isHeatMode: Boolean,
    cardLayouts: SnapshotStateMap<Int, CardLayoutInfo>,
    cardWidth: Dp,
    onCardClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onClick = remember(card.id, onCardClick) { { onCardClick(card.id) } }
    val tableOrigin = LocalTableOrigin.current
    val positionModifier =
        remember(card.id, tableOrigin) {
            Modifier.onGloballyPositioned { layoutCoordinates ->
                val info =
                    CardLayoutInfo(
                        position = layoutCoordinates.positionInTable(tableOrigin),
                        size = layoutCoordinates.size.toSize(),
                    )
                // Write only real changes: an equal value would still invalidate every reader.
                if (cardLayouts[card.id] != info) cardLayouts[card.id] = info
            }
        }
    val customBackColor = remember(cardTheme.backColorHex) { cardTheme.backColorHex?.toColor() }

    PlayingCard(
        content =
            CardContent(
                suit = card.suit,
                rank = card.rank,
                visualState =
                    CardVisualState(
                        isFaceUp = card.isFaceUp,
                        isMatched = card.isMatched,
                        isRecentlyMatched = isRecentlyMatched,
                        isError = card.isError,
                        isPeeking = isPeeking,
                    ),
            ),
        theme = cardTheme,
        backColor = customBackColor ?: cardTheme.back.getPreferredColor(),
        areSuitsMultiColored = areSuitsMultiColored,
        wasSeen = card.wasSeen,
        isThirdEyeEnabled = isThirdEyeEnabled,
        isHeatMode = isHeatMode,
        cardWidth = cardWidth,
        position = position,
        onClick = onClick,
        modifier = modifier.then(positionModifier),
    )
}

@Composable
private fun GridExplosionEffect(
    show: Boolean,
    lastMatchedIds: ImmutableList<Int>,
    cardLayouts: Map<Int, CardLayoutInfo>,
    gridPosition: Offset,
) {
    if (show && lastMatchedIds.isNotEmpty()) {
        val matchInfos = lastMatchedIds.mapNotNull { cardLayouts[it] }
        if (matchInfos.isNotEmpty()) {
            val averageRootPosition =
                matchInfos
                    .fold(Offset.Zero) { acc, info ->
                        acc + info.position + Offset(info.size.width / 2, info.size.height / 2)
                    }.let { it / matchInfos.size.toFloat() }

            val relativeCenter = averageRootPosition - gridPosition

            key(lastMatchedIds) {
                ExplosionEffect(
                    modifier = Modifier.fillMaxSize(),
                    particleCount = 60,
                    centerOverride = relativeCenter,
                )
            }
        }
    }
}
