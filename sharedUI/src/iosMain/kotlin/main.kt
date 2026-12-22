import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.ApplicationLifecycle
import io.github.smithjustinn.App
import io.github.smithjustinn.di.createIosGraph
import io.github.smithjustinn.ui.root.DefaultRootComponent
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.UIViewController
import platform.UIKit.setStatusBarStyle
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
fun MainViewController(): UIViewController =
    ComposeUIViewController {
        val appGraph = remember { createIosGraph() }
        // Follows the app itself; this is its only view controller, so both live equally long.
        val lifecycle = remember { ApplicationLifecycle() }
        val root =
            remember {
                DefaultRootComponent(
                    componentContext = DefaultComponentContext(lifecycle = lifecycle),
                    appGraph = appGraph,
                    isDebugBuild = Platform.isDebugBinary,
                )
            }

        appGraph.logger.i { "Logging initialized via Metro" }

        App(
            root = root,
            appGraph = appGraph,
            onThemeChanged = { ApplySystemBarTheme(it) },
        )
    }

@Composable
private fun ApplySystemBarTheme(isDark: Boolean) {
    LaunchedEffect(isDark) {
        UIApplication.sharedApplication.setStatusBarStyle(
            if (isDark) UIStatusBarStyleDarkContent else UIStatusBarStyleLightContent,
        )
    }
}
