package io.github.smithjustinn.ui.shop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import io.github.smithjustinn.resources.shop_bankroll_description_format
import io.github.smithjustinn.resources.shop_item_active
import io.github.smithjustinn.resources.shop_item_buy
import io.github.smithjustinn.resources.shop_item_equip
import io.github.smithjustinn.resources.shop_item_owned
import io.github.smithjustinn.resources.shop_item_unlocked
import io.github.smithjustinn.resources.shop_price_description_format
import io.github.smithjustinn.resources.shop_section_card_backs
import io.github.smithjustinn.resources.shop_section_card_faces
import io.github.smithjustinn.resources.shop_section_upgrades
import io.github.smithjustinn.resources.shop_title
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.FELT_TEXTURE_ALPHA
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.assets.AssetProvider
import io.github.smithjustinn.ui.components.AppCard
import io.github.smithjustinn.ui.components.BrassMedallionPill
import io.github.smithjustinn.ui.components.ParlorBackdrop
import io.github.smithjustinn.ui.components.ParlorSectionHeader
import io.github.smithjustinn.ui.components.ParlorTopBar
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.components.ShopIcons
import io.github.smithjustinn.ui.components.brassMedallionBorder
import io.github.smithjustinn.ui.components.mahoganyPanelChrome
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

    ParlorBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            ParlorTopBar(
                title = stringResource(Res.string.shop_title),
                onBackClick = component::onBackClicked,
                backContentDescription = stringResource(Res.string.shop_back_description),
                trailingContent = {
                    ShopBankrollPill(balance = state.balance)
                },
                modifier =
                    Modifier.windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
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

        ShopSnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    ).padding(horizontal = PokerTheme.spacing.medium, vertical = PokerTheme.spacing.small),
        )
    }
}

@Composable
private fun ShopBankrollPill(
    balance: Long,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val bankrollDescription = stringResource(Res.string.shop_bankroll_description_format, formatGrouped(balance))

    BrassMedallionPill(
        onClick = {},
        contentDescription = bankrollDescription,
        height = BANKROLL_PILL_HEIGHT_DP.dp,
        // A readout, not a button: only the balance is worth hearing.
        modifier = modifier.clearAndSetSemantics { contentDescription = bankrollDescription },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BANKROLL_PILL_GAP_DP.dp),
            modifier = Modifier.padding(horizontal = BANKROLL_PILL_HORIZONTAL_PADDING_DP.dp),
        ) {
            Icon(
                imageVector = ShopIcons.CasinoChip,
                contentDescription = null,
                tint = colors.goldenYellow,
                modifier = Modifier.size(BANKROLL_ICON_SIZE_DP.dp),
            )
            Text(
                text = formatGrouped(balance),
                style = PokerTheme.typography.labelLarge.copy(fontFamily = PokerTheme.fonts.mono),
                color = colors.champagneGold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ShopSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { data ->
        val colors = PokerTheme.colors
        val spacing = PokerTheme.spacing
        val shape = RoundedCornerShape(SNACKBAR_CORNER_RADIUS_DP.dp)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .mahoganyPanelChrome(
                        shape = shape,
                        cornerRadius = SNACKBAR_CORNER_RADIUS_DP.dp,
                        innerInset = SNACKBAR_INNER_INSET_DP.dp,
                        elevation = SNACKBAR_ELEVATION_DP.dp,
                    ).padding(horizontal = spacing.medium, vertical = SNACKBAR_VERTICAL_PADDING_DP.dp),
        ) {
            Icon(
                imageVector = ShopIcons.CasinoChip,
                contentDescription = null,
                tint = colors.champagneGold,
                modifier = Modifier.size(SNACKBAR_ICON_SIZE_DP.dp),
            )
            Text(
                text = data.visuals.message,
                style = PokerTheme.typography.bodyMedium,
                color = colors.ivory,
                modifier = Modifier.weight(1f),
            )
            val actionLabel = data.visuals.actionLabel
            if (actionLabel != null) {
                Text(
                    text = actionLabel,
                    style = PokerTheme.typography.labelLarge,
                    color = colors.champagneGold,
                    modifier =
                        Modifier
                            .clip(PokerTheme.shapes.small)
                            .clickable(onClick = data::performAction)
                            .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                )
            }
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
                    bottom = SHOP_PADDING_DP.dp + PokerTheme.spacing.medium,
                ),
            verticalArrangement = Arrangement.spacedBy(SHOP_GAP_DP.dp),
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    ),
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
                        ParlorSectionHeader(
                            title = title,
                            modifier = Modifier.padding(top = SECTION_HEADER_TOP_PADDING_DP.dp),
                        )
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
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(SHOP_GAP_DP.dp),
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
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
fun ShopItemCard(
    item: ShopItem,
    shopItemState: ShopItemState,
    onBuy: () -> Unit,
    onEquip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val isEquipped = shopItemState is ShopItemState.Equipped
    val isUnlockedFeature = shopItemState is ShopItemState.UnlockedFeature
    val isOwned = shopItemState is ShopItemState.Owned || isEquipped || isUnlockedFeature
    val canClick = !isEquipped && !isUnlockedFeature
    val stateLabel = shopItemState.accessibleLabel()
    val cardBorder =
        when {
            isEquipped ->
                BorderStroke(
                    width = EQUIPPED_BORDER_WIDTH_DP.dp,
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    colors.champagneGold,
                                    colors.goldenYellow,
                                    colors.goldDeep,
                                ),
                        ),
                )
            isUnlockedFeature ->
                BorderStroke(
                    width = UNLOCKED_BORDER_WIDTH_DP.dp,
                    brush =
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    colors.bonusGreen.copy(alpha = UNLOCKED_BORDER_TOP_ALPHA),
                                    colors.goldenYellow.copy(alpha = UNLOCKED_BORDER_BOTTOM_ALPHA),
                                ),
                        ),
                )
            else -> null
        }

    AppCard(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(
                    enabled = canClick,
                    onClickLabel =
                        stringResource(if (isOwned) Res.string.shop_item_equip else Res.string.shop_item_buy),
                    role = Role.Button,
                ) {
                    if (isOwned) onEquip() else onBuy()
                }.semantics { stateDescription = stateLabel },
        border = cardBorder,
        contentPadding = PaddingValues(SHOP_CARD_PADDING_DP.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight().padding(vertical = spacing.extraSmall),
        ) {
            ShopItemPreview(
                itemId = item.id,
                hexColor = item.hexColor,
                isEquipped = isEquipped,
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
            )

            Spacer(modifier = Modifier.height(SHOP_CARD_SECTION_GAP_DP.dp))

            ShopItemInfo(
                name = item.name,
                description = item.description,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(SHOP_CARD_SECTION_GAP_DP.dp).weight(1f))

            ShopActionButton(
                shopItemState = shopItemState,
                onBuy = onBuy,
                onEquip = onEquip,
                // The card above is the one element read out, with the same action and state.
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
            )
        }
    }
}

@Composable
private fun ShopItemState.accessibleLabel(): String =
    when (this) {
        is ShopItemState.Equipped -> stringResource(Res.string.shop_item_active)
        is ShopItemState.Owned -> stringResource(Res.string.shop_item_owned)
        is ShopItemState.UnlockedFeature -> stringResource(Res.string.shop_item_unlocked)
        is ShopItemState.Locked -> stringResource(Res.string.shop_price_description_format, formatGrouped(price))
    }

@Composable
private fun ShopItemPreview(
    itemId: String,
    hexColor: String?,
    isEquipped: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val grain = PokerTheme.textures.feltBrush
    val bayShape = PokerTheme.shapes.medium
    val feltBrush =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.feltGreenDark,
                    colors.feltGreen,
                    colors.feltGreenTop,
                ),
        )
    val rimAlpha = if (isEquipped) PREVIEW_BAY_EQUIPPED_BORDER_ALPHA else PREVIEW_BAY_BORDER_ALPHA
    val bayBorder =
        BorderStroke(
            width = PREVIEW_BAY_BORDER_WIDTH_DP.dp,
            brush =
                Brush.verticalGradient(
                    colors =
                        listOf(
                            colors.goldDeep.copy(alpha = rimAlpha),
                            colors.goldenYellow.copy(alpha = rimAlpha),
                        ),
                ),
        )
    val shadowColor = colors.tableShadow
    val spotlightColor = colors.champagneGold

    Box(
        modifier =
            modifier
                .clip(bayShape)
                .background(feltBrush)
                .drawBehind {
                    if (grain != null) drawRect(grain, alpha = FELT_TEXTURE_ALPHA)
                    val insetShadowHeight = PREVIEW_BAY_TOP_SHADOW_DP.dp.toPx().coerceAtMost(size.height)
                    if (insetShadowHeight > 0f && size.width > 0f) {
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    colors = listOf(shadowColor, Color.Transparent),
                                    startY = 0f,
                                    endY = insetShadowHeight,
                                ),
                            size = Size(size.width, insetShadowHeight),
                        )
                    }
                    if (isEquipped) {
                        val radius = size.minDimension * PREVIEW_EQUIPPED_GLOW_RADIUS_FACTOR
                        if (radius > 0f) {
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                spotlightColor.copy(alpha = PREVIEW_EQUIPPED_GLOW_ALPHA),
                                                Color.Transparent,
                                            ),
                                        center = center,
                                        radius = radius,
                                    ),
                                radius = radius,
                                center = center,
                            )
                        }
                    }
                }.border(border = bayBorder, shape = bayShape)
                .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
        contentAlignment = Alignment.Center,
    ) {
        AssetProvider.ShopPreview(
            shopItemId = itemId,
            hexColor = hexColor,
            modifier = Modifier.fillMaxWidth(PREVIEW_CARD_WIDTH_FRACTION),
        )
    }
}

@Composable
private fun ShopItemInfo(
    name: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            text = name,
            style = PokerTheme.typography.titleMedium,
            color = colors.ivory,
            // One line, shrinking on narrow phones, so every card in a row keeps the same height.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(minFontSize = NAME_MIN_SP.sp, maxFontSize = NAME_MAX_SP.sp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (description.isNotEmpty()) {
            Spacer(modifier = Modifier.height(PokerTheme.spacing.extraSmall))
            Text(
                text = description,
                style = PokerTheme.typography.labelMedium,
                color = colors.sage,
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
    val colors = PokerTheme.colors
    when (shopItemState) {
        is ShopItemState.Equipped -> {
            ShopStatusBadge(
                text = stringResource(Res.string.shop_item_active),
                isEquipped = true,
                modifier = modifier,
            )
        }
        is ShopItemState.Owned -> {
            PokerButton(
                text = stringResource(Res.string.shop_item_equip),
                onClick = onEquip,
                containerColor = colors.feltGreen,
                contentColor = colors.champagneGold,
                modifier = modifier,
            )
        }
        is ShopItemState.UnlockedFeature -> {
            ShopStatusBadge(
                text = stringResource(Res.string.shop_item_unlocked),
                isEquipped = false,
                modifier = modifier,
            )
        }
        is ShopItemState.Locked -> {
            PokerButton(
                text = formatGrouped(shopItemState.price),
                leadingIcon = ShopIcons.CasinoChip,
                onClick = onBuy,
                isPrimary = shopItemState.canAfford,
                showSheen = shopItemState.canAfford,
                containerColor = colors.mahoganyDark,
                contentColor = if (shopItemState.canAfford) colors.onGold else colors.sage,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun ShopStatusBadge(
    text: String,
    isEquipped: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val shape = PokerTheme.shapes.medium
    val fillBrush =
        Brush.verticalGradient(
            colors =
                if (isEquipped) {
                    listOf(colors.feltGreenTop, colors.feltGreenDark)
                } else {
                    listOf(colors.feltGreen, colors.feltGreenDark)
                },
        )
    val borderBrush =
        Brush.verticalGradient(
            colors =
                if (isEquipped) {
                    listOf(
                        colors.champagneGold.copy(alpha = BADGE_BORDER_TOP_ALPHA),
                        colors.goldenYellow.copy(alpha = BADGE_BORDER_BOTTOM_ALPHA),
                    )
                } else {
                    listOf(
                        colors.bonusGreen.copy(alpha = BADGE_BORDER_TOP_ALPHA),
                        colors.goldenYellow.copy(alpha = BADGE_BORDER_BOTTOM_ALPHA),
                    )
                },
        )
    val iconTint = if (isEquipped) colors.goldenYellow else colors.bonusGreen
    val textColor = if (isEquipped) colors.champagneGold else colors.ivory

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier =
            modifier
                .height(ACTION_BUTTON_HEIGHT_DP.dp)
                .clip(shape)
                .background(fillBrush)
                .border(
                    width = STATUS_BADGE_BORDER_WIDTH_DP.dp,
                    brush = borderBrush,
                    shape = shape,
                ).padding(horizontal = STATUS_BADGE_HORIZONTAL_PADDING_DP.dp),
    ) {
        Icon(
            imageVector = ShopIcons.CheckCircle,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(STATUS_BADGE_ICON_SIZE_DP.dp),
        )
        Spacer(modifier = Modifier.width(STATUS_BADGE_ICON_GAP_DP.dp))
        Text(
            text = text,
            style = PokerTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

@Composable
private fun ShopAdRewardCard(
    isAvailable: Boolean,
    onWatchAd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val actionLabel =
        stringResource(if (isAvailable) Res.string.shop_ad_reward_button else Res.string.shop_ad_reward_cooldown)
    val adBorder =
        if (isAvailable) {
            BorderStroke(
                width = AD_AVAILABLE_BORDER_WIDTH_DP.dp,
                brush =
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                colors.bonusGreen.copy(alpha = AD_BORDER_TOP_ALPHA),
                                colors.goldenYellow.copy(alpha = AD_BORDER_BOTTOM_ALPHA),
                            ),
                    ),
            )
        } else {
            null
        }

    AppCard(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(enabled = isAvailable, onClickLabel = actionLabel, role = Role.Button) { onWatchAd() }
                .semantics { if (!isAvailable) stateDescription = actionLabel },
        border = adBorder,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AdRewardMedallion(isAvailable = isAvailable)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.shop_ad_reward_title),
                    style = PokerTheme.typography.titleMedium,
                    color = colors.ivory,
                )
                Spacer(modifier = Modifier.height(AD_TEXT_GAP_DP.dp))
                Text(
                    text = stringResource(Res.string.shop_ad_reward_description),
                    style = PokerTheme.typography.labelMedium,
                    color = colors.sage,
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.medium))

        PokerButton(
            text = actionLabel,
            onClick = onWatchAd,
            enabled = isAvailable,
            isPrimary = isAvailable,
            showSheen = isAvailable,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
    }
}

@Composable
private fun AdRewardMedallion(
    isAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val medallionFill =
        Brush.verticalGradient(
            colors =
                if (isAvailable) {
                    listOf(colors.feltGreenTop, colors.feltGreenDark)
                } else {
                    listOf(colors.mahoganySurface, colors.mahoganyDark)
                },
        )
    val medallionBorder =
        if (isAvailable) {
            brassMedallionBorder(AD_MEDALLION_BORDER_WIDTH_DP.dp)
        } else {
            BorderStroke(
                width = AD_MEDALLION_BORDER_WIDTH_DP.dp,
                color = colors.sage.copy(alpha = AD_ICON_DISABLED_ALPHA),
            )
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(AD_MEDALLION_SIZE_DP.dp)
                .clip(CircleShape)
                .background(medallionFill)
                .border(border = medallionBorder, shape = CircleShape),
    ) {
        Icon(
            imageVector = ShopIcons.CasinoChip,
            contentDescription = null,
            tint =
                if (isAvailable) {
                    colors.goldenYellow
                } else {
                    colors.sage.copy(alpha = AD_ICON_DISABLED_ALPHA)
                },
            modifier = Modifier.size(AD_ICON_SIZE_DP.dp),
        )
    }
}

// Two columns fit a 360dp phone (328dp of content less the gap).
private const val SHOP_ITEM_MIN_WIDTH_DP = 148
private const val SHOP_PADDING_DP = 16
private const val SHOP_GAP_DP = 16
private const val SHOP_CARD_PADDING_DP = 12
private const val SHOP_CARD_SECTION_GAP_DP = 12
private const val BANKROLL_PILL_HEIGHT_DP = 42
private const val BANKROLL_PILL_HORIZONTAL_PADDING_DP = 12
private const val BANKROLL_PILL_GAP_DP = 6
private const val BANKROLL_ICON_SIZE_DP = 19
private const val SNACKBAR_CORNER_RADIUS_DP = 16
private const val SNACKBAR_INNER_INSET_DP = 3
private const val SNACKBAR_ELEVATION_DP = 10
private const val SNACKBAR_VERTICAL_PADDING_DP = 14
private const val SNACKBAR_ICON_SIZE_DP = 20
private const val EQUIPPED_BORDER_WIDTH_DP = 2f
private const val UNLOCKED_BORDER_WIDTH_DP = 1.5f
private const val UNLOCKED_BORDER_TOP_ALPHA = 0.65f
private const val UNLOCKED_BORDER_BOTTOM_ALPHA = 0.35f
private const val PREVIEW_BAY_BORDER_WIDTH_DP = 1f
private const val PREVIEW_BAY_BORDER_ALPHA = 0.24f
private const val PREVIEW_BAY_EQUIPPED_BORDER_ALPHA = 0.48f
private const val PREVIEW_BAY_TOP_SHADOW_DP = 10
private const val PREVIEW_EQUIPPED_GLOW_RADIUS_FACTOR = 0.65f
private const val PREVIEW_EQUIPPED_GLOW_ALPHA = 0.16f
private const val PREVIEW_CARD_WIDTH_FRACTION = 0.82f
private const val ACTION_BUTTON_HEIGHT_DP = 56
private const val STATUS_BADGE_BORDER_WIDTH_DP = 1.25f
private const val STATUS_BADGE_HORIZONTAL_PADDING_DP = 10
private const val STATUS_BADGE_ICON_SIZE_DP = 18
private const val STATUS_BADGE_ICON_GAP_DP = 6
private const val BADGE_BORDER_TOP_ALPHA = 0.7f
private const val BADGE_BORDER_BOTTOM_ALPHA = 0.4f
private const val NAME_MIN_SP = 12
private const val NAME_MAX_SP = 16
private const val AD_AVAILABLE_BORDER_WIDTH_DP = 1.5f
private const val AD_BORDER_TOP_ALPHA = 0.75f
private const val AD_BORDER_BOTTOM_ALPHA = 0.45f
private const val AD_MEDALLION_SIZE_DP = 48
private const val AD_MEDALLION_BORDER_WIDTH_DP = 1f
private const val AD_ICON_SIZE_DP = 26
private const val AD_ICON_DISABLED_ALPHA = 0.35f
private const val AD_TEXT_GAP_DP = 2
private const val SECTION_HEADER_TOP_PADDING_DP = 8
private const val SHOP_SECTION_FACES_KEY = "section_card_faces"
private const val SHOP_SECTION_BACKS_KEY = "section_card_backs"
private const val SHOP_SECTION_UPGRADES_KEY = "section_upgrades"
