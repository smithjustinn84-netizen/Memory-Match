package io.github.smithjustinn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.domain.models.CardTheme
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.LocalCardTheme
import io.github.smithjustinn.ui.root.RootComponent
import io.github.smithjustinn.ui.root.RootContent
import kotlinx.coroutines.flow.combine

@Composable
fun App(
    root: RootComponent,
    appGraph: AppGraph,
    onThemeChanged: @Composable (isDark: Boolean) -> Unit = {},
) = AppTheme(onThemeChanged) {
    val cardTheme by remember(appGraph) {
        combine(
            appGraph.playerEconomyRepository.selectedTheme,
            appGraph.playerEconomyRepository.selectedSkin,
        ) { theme, skin -> CardTheme(back = theme, skin = skin) }
    }.collectAsState(CardTheme())

    CompositionLocalProvider(
        LocalAppGraph provides appGraph,
        LocalCardTheme provides cardTheme,
    ) {
        var hasPlayedSplash by rememberSaveable { mutableStateOf(false) }

        RootContent(
            component = root,
            playSplashIntro = !hasPlayedSplash,
            onSplashIntroFinished = { hasPlayedSplash = true },
        )
    }
}
