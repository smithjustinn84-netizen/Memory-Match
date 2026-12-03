package io.github.smithjustinn.ui.shop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.CardBackTheme
import io.github.smithjustinn.domain.models.CardSymbolTheme
import io.github.smithjustinn.domain.models.ShopItem
import io.github.smithjustinn.domain.models.ShopItemType
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.shop_ad_reward_button
import io.github.smithjustinn.resources.shop_ad_reward_cooldown
import io.github.smithjustinn.resources.shop_ad_reward_description
import io.github.smithjustinn.resources.shop_ad_reward_title
import io.github.smithjustinn.resources.shop_back_description
import io.github.smithjustinn.resources.shop_bankroll_description
import io.github.smithjustinn.resources.shop_item_active
import io.github.smithjustinn.resources.shop_item_equip
import io.github.smithjustinn.resources.shop_item_unlocked
import io.github.smithjustinn.resources.shop_section_card_backs
import io.github.smithjustinn.resources.shop_section_card_faces
import io.github.smithjustinn.resources.shop_section_upgrades
import io.github.smithjustinn.resources.shop_title
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.assets.AssetProvider
import io.github.smithjustinn.ui.components.AppCard
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.AuroraEffect
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.components.ShopIcons
import io.github.smithjustinn.ui.components.pokerBackground
import io.github.smithjustinn.utils.formatGrouped
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShopContent(
    component: ShopComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val hapticsService = LocalAppGraph.current.hapticsService
    val audioService = LocalAppGraph.current.audioService

    LaunchedEffect(state.error) {
        state.error?.let { error ->
            val message =
                when (error) {
                    is ShopErrorMessage.Resource -> getString(error.res)
                    is ShopErrorMessage.Message -> error.text
                }
            snackbarHostState.showSnackbar(message)
            component.onClearError()
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .pokerBackground(),
    ) {
        AuroraEffect(
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
        ) {
            ShopHeader(
                balance = state.balance,
                onBackClicked = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onBackClicked()
                },
            )

            ShopItemsGrid(
                state = state,
                onBuyItem = {
                    hapticsService.performHapticFeedback(HapticFeedbackType.HEAVY)
                    component.onBuyItemClicked(it)
                },
                onEquipItem = {
                    hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
                    component.onEquipItemClicked(it)
                },
                onWatchAd = {
                    hapticsService.performHapticFeedback(HapticFeedbackType.HEAVY)
                    component.onWatchAdForRewardClicked()
                },
                modifier = Modifier.weight(1f),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}

@Composable
private fun ShopHeader(
    balance: Long,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = HEADER_START_PADDING_DP.dp,
                    end = PokerTheme.spacing.medium,
                    top = PokerTheme.spacing.small,
                    bottom = PokerTheme.spacing.small,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val backDesc = stringResource(Res.string.shop_back_description)
        IconButton(
            onClick = onBackClicked,
            modifier = Modifier.size(BACK_BUTTON_SIZE_DP.dp).semantics { contentDescription = backDesc },
        ) {
            Icon(
                imageVector = AppIcons.ChevronLeft,
                contentDescription = null,
                tint = PokerTheme.colors.ivory,
            )
        }
        Spacer(modifier = Modifier.width(PokerTheme.spacing.small))
        Text(
            text = stringResource(Res.string.shop_title),
            style =
                PokerTheme.typography.headlineSmall.copy(
                    fontSize = HEADER_TITLE_SP.sp,
                    lineHeight = HEADER_TITLE_LINE_HEIGHT_SP.sp,
                ),
            color = PokerTheme.colors.ivory,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.weight(1f))

        // Bankroll Display
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ShopIcons.CasinoChip,
                contentDescription = stringResource(Res.string.shop_bankroll_description),
                tint = PokerTheme.colors.goldenYellow,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatGrouped(balance),
                style = PokerTheme.typography.labelLarge.copy(fontFamily = PokerTheme.fonts.mono),
                color = PokerTheme.colors.goldenYellow,
            )
        }
    }
}

@Composable
private fun ShopItemsGrid(
    state: ShopState,
    onBuyItem: (ShopItem) -> Unit,
    onEquipItem: (ShopItem) -> Unit,
    onWatchAd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardFaces = remember(state.items) { state.items.filter { it.type == ShopItemType.CARD_SKIN } }
    val cardBacks = remember(state.items) { state.items.filter { it.type == ShopItemType.THEME } }
    val upgrades = remember(state.items) { state.items.filter { it.type == ShopItemType.FEATURE } }

    val activeThemeId =
        remember(cardBacks, state.activeThemeId) {
            cardBacks.firstOrNull { it.id == state.activeThemeId }?.id ?: CardBackTheme.CLASSIC.id
        }
    val activeSkinId =
        remember(cardFaces, state.activeSkinId) {
            cardFaces.firstOrNull { it.id == state.activeSkinId }?.id ?: CardSymbolTheme.CLASSIC.id
        }
    val sections =
        listOf(
            Triple(SHOP_SECTION_FACES_KEY, stringResource(Res.string.shop_section_card_faces), cardFaces),
            Triple(SHOP_SECTION_BACKS_KEY, stringResource(Res.string.shop_section_card_backs), cardBacks),
            Triple(SHOP_SECTION_UPGRADES_KEY, stringResource(Res.string.shop_section_upgrades), upgrades),
        )

    BoxWithConstraints(modifier = modifier) {
        // The column count GridCells.Adaptive would pick, so items can share a row of equal height.
        val contentWidth = maxWidth - SHOP_PADDING_DP.dp * 2
        val columns =
            ((contentWidth + SHOP_GAP_DP.dp) / (SHOP_ITEM_MIN_WIDTH_DP + SHOP_GAP_DP).dp).toInt().coerceAtLeast(1)

        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = SHOP_PADDING_DP.dp,
                    top = SHOP_PADDING_DP.dp,
                    end = SHOP_PADDING_DP.dp,
                    bottom = SHOP_PADDING_DP.dp + PokerTheme.spacing.medium, // Base padding + safe area space
                ),
            verticalArrangement = Arrangement.spacedBy(SHOP_GAP_DP.dp),
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        ) {
            item(key = "ad_reward") {
                ShopAdRewardCard(
                    isAvailable = state.isRewardedAdAvailable,
                    onWatchAd = onWatchAd,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            sections.forEach { (sectionKey, title, sectionItems) ->
                if (sectionItems.isNotEmpty()) {
                    item(key = sectionKey) {
                        ShopSectionHeader(title = title)
                    }

                    items(
                        items = sectionItems.chunked(columns),
                        key = { row -> row.joinToString(separator = "|") { it.id } },
                    ) { row ->
                        ShopItemRow(
                            row = row,
                            columns = columns,
                            activeThemeId = activeThemeId,
                            activeSkinId = activeSkinId,
                            state = state,
                            onBuyItem = onBuyItem,
                            onEquipItem = onEquipItem,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One row of shop items, as tall as its tallest item, so descriptions wrap to as many lines as they
 * need and the buttons in a row still line up.
 */
@Composable
private fun ShopItemRow(
    row: List<ShopItem>,
    columns: Int,
    activeThemeId: String,
    activeSkinId: String,
    state: ShopState,
    onBuyItem: (ShopItem) -> Unit,
    onEquipItem: (ShopItem) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(SHOP_GAP_DP.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
    ) {
        row.forEach { item ->
            val shopItemState =
                resolveShopItemState(
                    item = item,
                    activeThemeId = activeThemeId,
                    activeSkinId = activeSkinId,
                    unlockedItemIds = state.unlockedItemIds,
                    balance = state.balance,
                )

            ShopItemCard(
                item = item,
                shopItemState = shopItemState,
                onBuy = { onBuyItem(item) },
                onEquip = { onEquipItem(item) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
    }
}

private fun resolveShopItemState(
    item: ShopItem,
    activeThemeId: String,
    activeSkinId: String,
    unlockedItemIds: Set<String>,
    balance: Long,
): ShopItemState {
    val isEquipped =
        when (item.type) {
            ShopItemType.THEME -> item.id == activeThemeId
            ShopItemType.CARD_SKIN -> item.id == activeSkinId
            ShopItemType.FEATURE -> false // Features are not equippable
        }
    val isDefaultStarter =
        (item.type == ShopItemType.THEME && item.id == CardBackTheme.CLASSIC.id) ||
            (item.type == ShopItemType.CARD_SKIN && item.id == CardSymbolTheme.CLASSIC.id)
    val isUnlocked = isDefaultStarter || unlockedItemIds.contains(item.id)

    return when {
        isEquipped -> ShopItemState.Equipped
        isUnlocked && item.type == ShopItemType.FEATURE -> ShopItemState.UnlockedFeature
        isUnlocked -> ShopItemState.Owned
        else -> ShopItemState.Locked(item.price, balance >= item.price)
    }
}

@Composable
private fun ShopSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title.uppercase(),
        style = PokerTheme.typography.labelMedium.copy(letterSpacing = SECTION_LABEL_LETTER_SPACING_EM.em),
        color = PokerTheme.colors.goldenYellow,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = SECTION_HEADER_TOP_PADDING_DP.dp)
                .semantics { heading() },
    )
}

@Composable
fun ShopItemCard(
    item: ShopItem,
    shopItemState: ShopItemState,
    onBuy: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEquipped = shopItemState is ShopItemState.Equipped
    val isUnlockedFeature = shopItemState is ShopItemState.UnlockedFeature
    val isOwned = shopItemState is ShopItemState.Owned || isEquipped || isUnlockedFeature
    val canClick = !isEquipped && !isUnlockedFeature

    AppCard(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = canClick) {
                    if (isOwned) onEquip() else onBuy()
                },
        backgroundColor = getCardBackgroundColor(shopItemState),
        border =
            if (isEquipped) {
                BorderStroke(2.dp, PokerTheme.colors.goldenYellow)
            } else {
                null
            },
    ) {
        val spacing = PokerTheme.spacing
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // AppCard already pads the sides; doubling it here left no room for prices on phones.
            modifier = Modifier.fillMaxHeight().padding(vertical = spacing.extraSmall),
        ) {
            ShopItemPreview(
                itemId = item.id,
                hexColor = item.hexColor,
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.medium),
            )

            Spacer(modifier = Modifier.height(spacing.medium))

            ShopItemInfo(
                name = item.name,
                description = item.description,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(spacing.medium).weight(1f))

            ShopActionButton(
                shopItemState = shopItemState,
                onBuy = onBuy,
                onEquip = onEquip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ShopItemPreview(
    itemId: String,
    hexColor: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        AssetProvider.CardPreview(
            shopItemId = itemId,
            hexColor = hexColor,
            modifier = Modifier.fillMaxWidth(0.85f),
        )
    }
}

@Composable
private fun ShopItemInfo(
    name: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            text = name,
            style = PokerTheme.typography.titleMedium,
            color = PokerTheme.colors.ivory,
            // One line, shrinking on narrow phones, so every card in a row keeps the same height.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(minFontSize = NAME_MIN_SP.sp, maxFontSize = NAME_MAX_SP.sp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (description.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.labelMedium,
                color = PokerTheme.colors.sage,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ShopActionButton(
    shopItemState: ShopItemState,
    onBuy: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (shopItemState) {
        is ShopItemState.Equipped -> {
            PokerButton(
                text = stringResource(Res.string.shop_item_active),
                onClick = {},
                enabled = false,
                containerColor = PokerTheme.colors.bonusGreen.copy(alpha = 0.4f),
                contentColor = Color.White,
                modifier = modifier,
            )
        }
        is ShopItemState.Owned -> {
            PokerButton(
                text = stringResource(Res.string.shop_item_equip),
                onClick = onEquip,
                modifier = modifier,
            )
        }
        is ShopItemState.UnlockedFeature -> {
            PokerButton(
                text = stringResource(Res.string.shop_item_unlocked),
                onClick = {},
                enabled = false,
                containerColor = PokerTheme.colors.bonusGreen.copy(alpha = 0.4f),
                contentColor = Color.White,
                modifier = modifier,
            )
        }
        is ShopItemState.Locked -> {
            PokerButton(
                text = formatGrouped(shopItemState.price),
                leadingIcon = ShopIcons.CasinoChip,
                onClick = onBuy,
                modifier = modifier,
                contentColor = if (shopItemState.canAfford) PokerTheme.colors.goldenYellow else PokerTheme.colors.sage,
            )
        }
    }
}

@Composable
private fun getCardBackgroundColor(shopItemState: ShopItemState): Color =
    when (shopItemState) {
        is ShopItemState.Equipped -> PokerTheme.colors.surface.copy(alpha = 0.95f)
        is ShopItemState.Owned -> PokerTheme.colors.surface.copy(alpha = 0.85f)
        is ShopItemState.UnlockedFeature -> PokerTheme.colors.surface.copy(alpha = 0.95f)
        is ShopItemState.Locked -> PokerTheme.colors.surface
    }

@Composable
private fun ShopAdRewardCard(
    isAvailable: Boolean,
    onWatchAd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = isAvailable) { onWatchAd() },
        backgroundColor = PokerTheme.colors.surface.copy(alpha = 0.9f),
        border = if (isAvailable) BorderStroke(1.dp, PokerTheme.colors.bonusGreen) else null,
    ) {
        val spacing = PokerTheme.spacing
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            Icon(
                imageVector = ShopIcons.CasinoChip,
                contentDescription = null,
                tint =
                    if (isAvailable) {
                        PokerTheme.colors.goldenYellow
                    } else {
                        PokerTheme.colors.onSurface.copy(alpha = AD_ICON_DISABLED_ALPHA)
                    },
                modifier = Modifier.size(AD_ICON_SIZE_DP.dp),
            )
            Column {
                Text(
                    text = stringResource(Res.string.shop_ad_reward_title),
                    style = PokerTheme.typography.titleMedium,
                    color = PokerTheme.colors.ivory,
                )
                Text(
                    text = stringResource(Res.string.shop_ad_reward_description),
                    style = MaterialTheme.typography.labelMedium,
                    color = PokerTheme.colors.sage,
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.medium))

        PokerButton(
            text =
                stringResource(
                    if (isAvailable) Res.string.shop_ad_reward_button else Res.string.shop_ad_reward_cooldown,
                ),
            onClick = onWatchAd,
            enabled = isAvailable,
            modifier = Modifier.fillMaxWidth(),
            isPrimary = isAvailable,
        )
    }
}

// Two columns fit a 360dp phone (328dp of content less the gap).
private const val SHOP_ITEM_MIN_WIDTH_DP = 148
private const val SHOP_PADDING_DP = 16
private const val SHOP_GAP_DP = 16
private const val HEADER_TITLE_SP = 26
private const val HEADER_TITLE_LINE_HEIGHT_SP = 32
private const val HEADER_START_PADDING_DP = 10
private const val BACK_BUTTON_SIZE_DP = 44
private const val NAME_MIN_SP = 12
private const val NAME_MAX_SP = 16
private const val AD_ICON_SIZE_DP = 48
private const val AD_ICON_DISABLED_ALPHA = 0.3f
private const val SECTION_HEADER_TOP_PADDING_DP = 8
private const val SECTION_LABEL_LETTER_SPACING_EM = 0.08f
private const val SHOP_SECTION_FACES_KEY = "section_card_faces"
private const val SHOP_SECTION_BACKS_KEY = "section_card_backs"
private const val SHOP_SECTION_UPGRADES_KEY = "section_upgrades"
