package io.github.smithjustinn.ui.game.components.overlays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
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
import io.github.smithjustinn.resources.walkthrough_title_combos
import io.github.smithjustinn.resources.walkthrough_title_find_pairs
import io.github.smithjustinn.resources.walkthrough_title_welcome
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.PokerButton
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
                .background(Color.Black.copy(alpha = 0.7f))
                // Consume clicks
                .clickable(enabled = false) {},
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
    Surface(
        modifier =
            modifier
                .padding(32.dp)
                .widthIn(max = 400.dp),
        shape = PokerTheme.shapes.large,
        color = PokerTheme.colors.raisedSurface,
        border = BorderStroke(1.dp, PokerTheme.colors.goldenYellow.copy(alpha = 0.22f)),
        shadowElevation = 24.dp,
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
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WalkthroughTexts(step)

        Spacer(modifier = Modifier.height(32.dp))

        WalkthroughActions(step, onNext, onDismiss)
    }
}

@Composable
private fun WalkthroughTexts(step: Int) {
    Text(
        text = stringResource(getTitleRes(step)),
        style = PokerTheme.typography.headlineSmall,
        color = PokerTheme.colors.goldenYellow,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )

    Spacer(modifier = Modifier.height(PokerTheme.spacing.medium))

    Text(
        text = stringResource(getDescriptionRes(step)),
        style = PokerTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = PokerTheme.colors.ivory,
    )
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
        )
        PokerButton(
            text = stringResource(if (isLastStep) Res.string.walkthrough_got_it else Res.string.walkthrough_next),
            onClick = if (isLastStep) onDismiss else onNext,
            modifier = Modifier.weight(1f),
            isPrimary = true,
        )
    }
}

private const val LAST_STEP = 2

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
