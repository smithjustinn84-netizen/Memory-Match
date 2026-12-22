package io.github.smithjustinn.ui.game.components.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.app_name
import io.github.smithjustinn.resources.walkthrough_desc_combos
import io.github.smithjustinn.resources.walkthrough_desc_find_pairs
import io.github.smithjustinn.resources.walkthrough_desc_welcome
import io.github.smithjustinn.resources.walkthrough_got_it
import io.github.smithjustinn.resources.walkthrough_next
import io.github.smithjustinn.resources.walkthrough_skip
import io.github.smithjustinn.resources.walkthrough_step_format
import io.github.smithjustinn.resources.walkthrough_title_combos
import io.github.smithjustinn.resources.walkthrough_title_find_pairs
import io.github.smithjustinn.resources.walkthrough_title_welcome
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.MahoganyPanel
import io.github.smithjustinn.ui.components.PokerButton
import io.github.smithjustinn.ui.splash.BrassDiamondOrnament
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SCRIM_ALPHA = 0.78f
private const val DIALOG_OUTER_PADDING_DP = 28
private const val DIALOG_INNER_PADDING_DP = 24
private const val DIALOG_MAX_WIDTH_DP = 400
private const val DIALOG_CORNER_RADIUS_DP = 24
private const val DIALOG_ELEVATION_DP = 24
private const val STEP_COUNT = 3
private const val LAST_STEP = STEP_COUNT - 1
private const val ACTIVE_DOT_WIDTH_DP = 20
private const val DOT_HEIGHT_DP = 6
private const val DOT_GAP_DP = 8
private const val INACTIVE_DOT_ALPHA = 0.24f

@Composable
fun WalkthroughOverlay(
    step: Int,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(PokerTheme.colors.oakWood.copy(alpha = SCRIM_ALPHA))
                // Consume clicks so the table underneath is inactive during onboarding.
                .pointerInput(Unit) { detectTapGestures { } },
    ) {
        WalkthroughDialog(
            step = step,
            onNext = onNext,
            onDismiss = onDismiss,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun WalkthroughDialog(
    step: Int,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MahoganyPanel(
        modifier =
            modifier
                .padding(DIALOG_OUTER_PADDING_DP.dp)
                .widthIn(max = DIALOG_MAX_WIDTH_DP.dp),
        shape = RoundedCornerShape(DIALOG_CORNER_RADIUS_DP.dp),
        cornerRadius = DIALOG_CORNER_RADIUS_DP.dp,
        elevation = DIALOG_ELEVATION_DP.dp,
        contentPadding = PaddingValues(DIALOG_INNER_PADDING_DP.dp),
    ) {
        WalkthroughContent(step, onNext, onDismiss)
    }
}

@Composable
private fun WalkthroughContent(
    step: Int,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = PokerTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WalkthroughTexts(step)

        Spacer(modifier = Modifier.height(spacing.large))

        WalkthroughStepDots(currentStep = step)

        Spacer(modifier = Modifier.height(spacing.large))

        WalkthroughActions(step, onNext, onDismiss)
    }
}

@Composable
private fun WalkthroughTexts(step: Int) {
    val colors = PokerTheme.colors
    val spacing = PokerTheme.spacing

    Text(
        text = stringResource(getTitleRes(step)),
        style = PokerTheme.typography.headlineSmall,
        color = colors.champagneGold,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )

    Spacer(modifier = Modifier.height(spacing.small))

    BrassDiamondOrnament(progressProvider = { 1f })

    Spacer(modifier = Modifier.height(spacing.medium))

    Text(
        text = stringResource(getDescriptionRes(step)),
        style = PokerTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = colors.ivory,
        // "Next" keeps the focus, so the new step has to speak up.
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun WalkthroughStepDots(currentStep: Int) {
    val colors = PokerTheme.colors
    val activeBrush =
        Brush.horizontalGradient(
            colors = listOf(colors.champagneGold, colors.goldenYellow),
        )
    val clampedStep = currentStep.coerceIn(0, LAST_STEP)
    val stepDescription = stringResource(Res.string.walkthrough_step_format, clampedStep + 1, STEP_COUNT)

    Row(
        modifier = Modifier.semantics { contentDescription = stepDescription },
        horizontalArrangement = Arrangement.spacedBy(DOT_GAP_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(STEP_COUNT) { index ->
            val isActive = index == clampedStep
            if (isActive) {
                Box(
                    modifier =
                        Modifier
                            .width(ACTIVE_DOT_WIDTH_DP.dp)
                            .height(DOT_HEIGHT_DP.dp)
                            .clip(CircleShape)
                            .background(activeBrush),
                )
            } else {
                Box(
                    modifier =
                        Modifier
                            .size(DOT_HEIGHT_DP.dp)
                            .clip(CircleShape)
                            .background(colors.goldenYellow.copy(alpha = INACTIVE_DOT_ALPHA)),
                )
            }
        }
    }
}

@Composable
private fun WalkthroughActions(
    step: Int,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isLastStep = step >= LAST_STEP
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
    ) {
        PokerButton(
            text = stringResource(Res.string.walkthrough_skip),
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            containerColor = Color.Transparent,
            contentColor = PokerTheme.colors.champagneGold,
        )
        PokerButton(
            text = stringResource(if (isLastStep) Res.string.walkthrough_got_it else Res.string.walkthrough_next),
            onClick = if (isLastStep) onDismiss else onNext,
            modifier = Modifier.weight(1f),
            isPrimary = true,
            showSheen = true,
        )
    }
}

private fun getTitleRes(step: Int): StringResource =
    when (step) {
        0 -> Res.string.walkthrough_title_welcome
        1 -> Res.string.walkthrough_title_find_pairs
        2 -> Res.string.walkthrough_title_combos
        else -> Res.string.app_name
    }

private fun getDescriptionRes(step: Int): StringResource =
    when (step) {
        0 -> Res.string.walkthrough_desc_welcome
        1 -> Res.string.walkthrough_desc_find_pairs
        2 -> Res.string.walkthrough_desc_combos
        else -> Res.string.app_name
    }
