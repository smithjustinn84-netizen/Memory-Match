package io.github.smithjustinn.ui.root

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.ExperimentalDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.plus
import com.arkivanov.decompose.extensions.compose.stack.animation.predictiveback.predictiveBackAnimation
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.ui.debug.DebugContent
import io.github.smithjustinn.ui.game.GameContent
import io.github.smithjustinn.ui.settings.SettingsContent
import io.github.smithjustinn.ui.shop.ShopContent
import io.github.smithjustinn.ui.start.StartContent
import io.github.smithjustinn.ui.stats.StatsContent

@OptIn(ExperimentalDecomposeApi::class)
@Composable
fun RootContent(
    component: RootComponent,
    modifier: Modifier = Modifier,
    playSplashIntro: Boolean = false,
    onSplashIntroFinished: () -> Unit = {},
) {
    val stack by component.childStack.subscribeAsState()
    val activeChild = stack.active.instance
    val currentOnSplashIntroFinished by rememberUpdatedState(onSplashIntroFinished)
    val audioService = LocalAppGraph.current.audioService
    val isInGame = activeChild is RootComponent.Child.Game

    // Play the plush Lounge loop across Start, Shop, Stats, Settings, and Debug;
    // GameEventHandler takes over with Calm/Heat crossfades while a match is active.
    LaunchedEffect(isInGame) {
        if (!isInGame) {
            audioService.setMusicMood(AudioService.MusicMood.LOUNGE)
            audioService.setMusicUrgent(false)
            audioService.startMusic()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioService.stopMusic()
        }
    }

    // Cold deep-link launches land directly on Game; mark splash done so Back never replays it.
    LaunchedEffect(playSplashIntro, activeChild) {
        if (playSplashIntro && activeChild !is RootComponent.Child.Start) {
            currentOnSplashIntroFinished()
        }
    }

    Children(
        stack = stack,
        modifier = modifier,
        animation =
            predictiveBackAnimation(
                backHandler = component.backHandler,
                fallbackAnimation = stackAnimation(slide() + fade()),
                onBack = component::pop,
            ),
    ) {
        when (val child = it.instance) {
            is RootComponent.Child.Start ->
                StartContent(
                    component = child.component,
                    playSplashIntro = playSplashIntro,
                    onSplashIntroFinished = onSplashIntroFinished,
                )
            is RootComponent.Child.Game -> GameContent(child.component)
            is RootComponent.Child.Settings -> SettingsContent(child.component)
            is RootComponent.Child.Stats -> StatsContent(child.component)
            is RootComponent.Child.Shop -> ShopContent(child.component)
            is RootComponent.Child.Debug -> DebugContent(child.component)
        }
    }
}
