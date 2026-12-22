package io.github.smithjustinn.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.back_content_description
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.theme.PokerTheme
import org.jetbrains.compose.resources.stringResource

private const val TITLE_MIN_SP = 11
private const val BACK_MEDALLION_SIZE_DP = 42
private const val BACK_MEDALLION_ICON_SIZE_DP = 20
private const val TOP_BAR_CONTENT_GAP_DP = 12
private const val TOP_BAR_DIVIDER_ALPHA = 0.22f
private const val SECTION_LABEL_LETTER_SPACING_EM = 0.12f
private const val SECTION_DIVIDER_ALPHA = 0.26f

/**
 * Full-bleed Speakeasy Card Parlor table backdrop for secondary screens (Shop, Stats, Settings,
 * Debug). Renders [CardRoomTableBackground] with the Start-screen brass arch disabled
 * (`showTableInlay = false`) and layers [content] on top.
 */
@Composable
fun ParlorBackdrop(
    modifier: Modifier = Modifier,
    showDustMotes: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdropState =
        remember(showDustMotes) {
            CardRoomBackdropState(
                showTableInlay = false,
                showDustMotes = showDustMotes,
            )
        }

    Box(modifier = modifier.fillMaxSize()) {
        CardRoomTableBackground(
            state = backdropState,
            modifier = Modifier.matchParentSize(),
        )
        content()
    }
}

/**
 * Speakeasy Card Parlor top navigation bar shared by Shop, Stats, Settings, and Debug screens.
 *
 * Displays a beveled [BrassMedallionButton] back control ([AppIcons.ChevronLeft]) that plays
 * [AudioService.SoundEffect.CLICK] and performs light haptic feedback automatically, a Fraunces
 * display [title] that truncates cleanly before colliding with [trailingContent] on narrow phones,
 * optional [trailingContent] (such as a bankroll [BrassMedallionPill]), and an optional bottom
 * [BrassHairlineDivider].
 *
 * **Insets:** This composable does **not** apply `statusBarsPadding()` or `windowInsetsPadding()`
 * internally so screen shells can manage safe-area insets in one place without double-padding.
 * Apply `Modifier.statusBarsPadding()` or
 * `Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))`
 * via [modifier] when hosting in a `Scaffold(topBar = ...)` or full-bleed `Box`, or omit it when
 * the enclosing `Column` already applies `statusBarsPadding()`.
 */
@Composable
fun ParlorTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    backContentDescription: String? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    showBottomDivider: Boolean = true,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing
    val resolvedBackDescription = backContentDescription ?: stringResource(Res.string.back_content_description)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium, vertical = spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TOP_BAR_CONTENT_GAP_DP.dp),
        ) {
            BrassMedallionButton(
                icon = AppIcons.ChevronLeft,
                contentDescription = resolvedBackDescription,
                onClick = onBackClick,
                size = BACK_MEDALLION_SIZE_DP.dp,
                iconSize = BACK_MEDALLION_ICON_SIZE_DP.dp,
                tint = colors.champagneGold,
                soundEffect = AudioService.SoundEffect.CLICK,
            )

            Text(
                text = title,
                style = PokerTheme.typography.headlineSmall,
                color = colors.ivory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = TITLE_MIN_SP.sp,
                        maxFontSize = PokerTheme.typography.headlineSmall.fontSize,
                    ),
                modifier =
                    Modifier
                        .weight(1f)
                        .semantics { heading() },
            )

            if (trailingContent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    content = trailingContent,
                )
            }
        }

        if (showBottomDivider) {
            BrassHairlineDivider(alpha = TOP_BAR_DIVIDER_ALPHA)
        }
    }
}

/**
 * Speakeasy ledger section header: uppercase brass-gold label paired with a tapered
 * [BrassHairlineDivider] rule extending to the right (or bridging the title and optional
 * [trailingContent]).
 */
@Composable
fun ParlorSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        Text(
            text = title.uppercase(),
            style =
                PokerTheme.typography.labelMedium.copy(
                    letterSpacing = SECTION_LABEL_LETTER_SPACING_EM.em,
                ),
            color = colors.champagneGold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )

        BrassHairlineDivider(
            modifier = Modifier.weight(1f),
            alpha = SECTION_DIVIDER_ALPHA,
        )

        if (trailingContent != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                content = trailingContent,
            )
        }
    }
}
