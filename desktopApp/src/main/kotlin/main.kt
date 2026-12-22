import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import io.github.smithjustinn.App
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.di.createJvmGraph
import io.github.smithjustinn.ui.root.DefaultRootComponent
import java.awt.Dimension
import javax.imageio.ImageIO
import javax.swing.SwingUtilities

fun main() {
    lateinit var lifecycle: LifecycleRegistry
    lateinit var root: DefaultRootComponent
    lateinit var appGraph: AppGraph

    SwingUtilities.invokeAndWait {
        lifecycle = LifecycleRegistry()
        appGraph = createJvmGraph()
        root =
            DefaultRootComponent(
                componentContext = DefaultComponentContext(lifecycle = lifecycle),
                appGraph = appGraph,
                // Desktop is a development-only harness; debug tools are always enabled.
                isDebugBuild = true,
            )
    }

    application {
        val windowState =
            rememberWindowState(
                position = WindowPosition(Alignment.Center),
                size = DpSize(WINDOW_WIDTH.dp, WINDOW_HEIGHT.dp),
                placement = WindowPlacement.Floating,
            )
        LifecycleController(lifecycle, windowState)

        val windowIcon = loadWindowIcon()

        Window(
            title = "Memory Match (Dev)",
            icon = windowIcon,
            state = windowState,
            onCloseRequest = ::exitApplication,
        ) {
            window.minimumSize = Dimension(MIN_WINDOW_WIDTH, MIN_WINDOW_HEIGHT)
            appGraph.logger.i { "Logging initialized via Metro" }
            App(
                root = root,
                appGraph = appGraph,
            )
        }
    }
}

private fun loadWindowIcon(): BitmapPainter? =
    Thread
        .currentThread()
        .contextClassLoader
        ?.getResourceAsStream("app_icon.png")
        ?.use { stream -> BitmapPainter(ImageIO.read(stream).toComposeImageBitmap()) }

private const val WINDOW_WIDTH = 1100
private const val WINDOW_HEIGHT = 850
private const val MIN_WINDOW_WIDTH = 360
private const val MIN_WINDOW_HEIGHT = 640
