package io.github.smithjustinn.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.debug_ad_status_error
import io.github.smithjustinn.resources.debug_ad_status_idle
import io.github.smithjustinn.resources.debug_ad_status_loading
import io.github.smithjustinn.resources.debug_ad_status_reward_earned
import io.github.smithjustinn.resources.debug_ad_status_showing
import io.github.smithjustinn.resources.debug_add_1000
import io.github.smithjustinn.resources.debug_add_10000
import io.github.smithjustinn.resources.debug_ads_title
import io.github.smithjustinn.resources.debug_balance_format
import io.github.smithjustinn.resources.debug_economy_title
import io.github.smithjustinn.resources.debug_menu_title
import io.github.smithjustinn.resources.debug_reset_balance
import io.github.smithjustinn.resources.debug_show_rewarded_ad
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppCard
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.BrassHairlineDivider
import io.github.smithjustinn.ui.components.BrassMedallionPill
import io.github.smithjustinn.ui.components.ParlorBackdrop
import io.github.smithjustinn.ui.components.ParlorSectionHeader
import io.github.smithjustinn.ui.components.ParlorTopBar
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.components.ShopIcons
import io.github.smithjustinn.utils.formatGrouped
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_MAX_WIDTH_DP = 540
private const val BALANCE_PILL_HEIGHT_DP = 40
private const val PILL_HORIZONTAL_PADDING_DP = 12
private const val PILL_ICON_SIZE_DP = 18
private const val PILL_CONTENT_GAP_DP = 6
private const val READOUT_WELL_ALPHA = 0.72f
private const val READOUT_BORDER_DP = 1
private const val READOUT_BORDER_ALPHA = 0.24f
private const val READOUT_HIGHLIGHT_BORDER_ALPHA = 0.55f
private const val READOUT_VERTICAL_PADDING_DP = 12
private const val READOUT_ICON_SIZE_DP = 20
private const val STATUS_DOT_SIZE_DP = 8
private const val ADD_SMALL_AMOUNT = 1000L
private const val ADD_LARGE_AMOUNT = 10000L

private data class AdStatusStyle(
    val dotColor: Color,
    val textColor: Color,
    val borderColor: Color,
)

@Composable
fun DebugContent(
    component: DebugComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.state.collectAsState()
    val audioService = LocalAppGraph.current.audioService
    val spacing = PokerTheme.spacing

    ParlorBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            ParlorTopBar(
                title = stringResource(Res.string.debug_menu_title),
                onBackClick = component::onBackClicked,
                modifier = Modifier.statusBarsPadding(),
                trailingContent = {
                    DebugBalancePill(balance = state.balance)
                },
            )

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(spacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = CONTENT_MAX_WIDTH_DP.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.large),
                ) {
                    EconomyDebugPanel(
                        balance = state.balance,
                        onAddCurrencyClicked = { amount ->
                            audioService.playEffect(AudioService.SoundEffect.CLICK)
                            component.onAddCurrencyClicked(amount)
                        },
                        onResetCurrencyClicked = {
                            audioService.playEffect(AudioService.SoundEffect.CLICK)
                            component.onResetCurrencyClicked()
                        },
                    )

                    AdsDebugPanel(
                        adStatus = state.adStatus,
                        onShowRewardedAdClicked = {
                            audioService.playEffect(AudioService.SoundEffect.CLICK)
                            component.onShowRewardedAdClicked()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugBalancePill(
    balance: Long,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val formattedBalance = formatGrouped(balance)

    BrassMedallionPill(
        onClick = {},
        contentDescription = stringResource(Res.string.debug_balance_format, balance),
        modifier = modifier,
        height = BALANCE_PILL_HEIGHT_DP.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PILL_CONTENT_GAP_DP.dp),
            modifier = Modifier.padding(horizontal = PILL_HORIZONTAL_PADDING_DP.dp),
        ) {
            Icon(
                imageVector = ShopIcons.CasinoChip,
                contentDescription = null,
                tint = colors.champagneGold,
                modifier = Modifier.size(PILL_ICON_SIZE_DP.dp),
            )
            Text(
                text = formattedBalance,
                style = PokerTheme.typography.labelLarge.copy(fontFamily = PokerTheme.fonts.mono),
                color = colors.champagneGold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun EconomyDebugPanel(
    balance: Long,
    onAddCurrencyClicked: (Long) -> Unit,
    onResetCurrencyClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = PokerTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        ParlorSectionHeader(title = stringResource(Res.string.debug_economy_title))

        AppCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
                BalanceReadoutRow(balance = balance)

                BrassHairlineDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                ) {
                    PokerButton(
                        text = stringResource(Res.string.debug_add_1000),
                        onClick = { onAddCurrencyClicked(ADD_SMALL_AMOUNT) },
                        modifier = Modifier.weight(1f),
                        isPrimary = true,
                    )
                    PokerButton(
                        text = stringResource(Res.string.debug_add_10000),
                        onClick = { onAddCurrencyClicked(ADD_LARGE_AMOUNT) },
                        modifier = Modifier.weight(1f),
                        isPrimary = true,
                    )
                }

                BrassHairlineDivider()

                PokerButton(
                    text = stringResource(Res.string.debug_reset_balance),
                    onClick = onResetCurrencyClicked,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = AppIcons.Restart,
                    isPrimary = false,
                )
            }
        }
    }
}

@Composable
private fun BalanceReadoutRow(
    balance: Long,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val shape = PokerTheme.shapes.medium

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.feltGreenDark.copy(alpha = READOUT_WELL_ALPHA))
                .border(
                    width = READOUT_BORDER_DP.dp,
                    color = colors.goldenYellow.copy(alpha = READOUT_BORDER_ALPHA),
                    shape = shape,
                ).padding(horizontal = spacing.medium, vertical = READOUT_VERTICAL_PADDING_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        Icon(
            imageVector = ShopIcons.CasinoChip,
            contentDescription = null,
            tint = colors.goldenYellow,
            modifier = Modifier.size(READOUT_ICON_SIZE_DP.dp),
        )
        Text(
            text = stringResource(Res.string.debug_balance_format, balance),
            style = PokerTheme.typography.titleMedium.copy(fontFamily = PokerTheme.fonts.mono),
            color = colors.champagneGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AdsDebugPanel(
    adStatus: AdStatus,
    onShowRewardedAdClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = PokerTheme.spacing

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        ParlorSectionHeader(title = stringResource(Res.string.debug_ads_title))

        AppCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
                AdStatusReadoutRow(adStatus = adStatus)

                BrassHairlineDivider()

                PokerButton(
                    text = stringResource(Res.string.debug_show_rewarded_ad),
                    onClick = onShowRewardedAdClicked,
                    modifier = Modifier.fillMaxWidth(),
                    isPrimary = true,
                )
            }
        }
    }
}

@Composable
private fun AdStatusReadoutRow(
    adStatus: AdStatus,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val shape = PokerTheme.shapes.medium
    val style = adStatusStyle(adStatus)
    val statusText =
        when (adStatus) {
            is AdStatus.Idle -> stringResource(Res.string.debug_ad_status_idle)
            is AdStatus.Loading -> stringResource(Res.string.debug_ad_status_loading)
            is AdStatus.Showing -> stringResource(Res.string.debug_ad_status_showing)
            is AdStatus.RewardEarned -> stringResource(Res.string.debug_ad_status_reward_earned, adStatus.amount)
            is AdStatus.Error -> stringResource(Res.string.debug_ad_status_error, adStatus.message)
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.feltGreenDark.copy(alpha = READOUT_WELL_ALPHA))
                .border(
                    width = READOUT_BORDER_DP.dp,
                    color = style.borderColor,
                    shape = shape,
                ).padding(horizontal = spacing.medium, vertical = READOUT_VERTICAL_PADDING_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        Box(
            modifier =
                Modifier
                    .size(STATUS_DOT_SIZE_DP.dp)
                    .clip(CircleShape)
                    .background(style.dotColor),
        )
        Text(
            text = statusText,
            style = PokerTheme.typography.bodyMedium.copy(fontFamily = PokerTheme.fonts.mono),
            color = style.textColor,
        )
    }
}

@Composable
private fun adStatusStyle(adStatus: AdStatus): AdStatusStyle {
    val colors = PokerTheme.colors
    val defaultBorder = colors.goldenYellow.copy(alpha = READOUT_BORDER_ALPHA)
    return when (adStatus) {
        is AdStatus.Idle ->
            AdStatusStyle(
                dotColor = colors.sage,
                textColor = colors.sageLight,
                borderColor = defaultBorder,
            )
        is AdStatus.Loading ->
            AdStatusStyle(
                dotColor = colors.champagneGold,
                textColor = colors.champagneGold,
                borderColor = defaultBorder,
            )
        is AdStatus.Showing ->
            AdStatusStyle(
                dotColor = colors.softBlue,
                textColor = colors.softBlue,
                borderColor = defaultBorder,
            )
        is AdStatus.RewardEarned ->
            AdStatusStyle(
                dotColor = colors.bonusGreen,
                textColor = colors.bonusGreen,
                borderColor = colors.bonusGreen.copy(alpha = READOUT_HIGHLIGHT_BORDER_ALPHA),
            )
        is AdStatus.Error ->
            AdStatusStyle(
                dotColor = colors.tacticalRed,
                textColor = colors.ivory,
                borderColor = colors.tacticalRed.copy(alpha = READOUT_HIGHLIGHT_BORDER_ALPHA),
            )
    }
}
