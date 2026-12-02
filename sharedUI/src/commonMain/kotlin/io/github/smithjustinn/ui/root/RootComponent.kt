package io.github.smithjustinn.ui.root

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DelicateDecomposeApi
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.push
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackHandler
import io.github.smithjustinn.di.AppGraph
import io.github.smithjustinn.domain.models.DifficultyType
import io.github.smithjustinn.domain.models.GameMode
import io.github.smithjustinn.ui.debug.DebugComponent
import io.github.smithjustinn.ui.debug.DefaultDebugComponent
import io.github.smithjustinn.ui.game.DefaultGameComponent
import io.github.smithjustinn.ui.game.GameArgs
import io.github.smithjustinn.ui.game.GameComponent
import io.github.smithjustinn.ui.settings.DefaultSettingsComponent
import io.github.smithjustinn.ui.settings.SettingsComponent
import io.github.smithjustinn.ui.shop.DefaultShopComponent
import io.github.smithjustinn.ui.shop.ShopComponent
import io.github.smithjustinn.ui.start.DefaultStartComponent
import io.github.smithjustinn.ui.start.StartComponent
import io.github.smithjustinn.ui.stats.DefaultStatsComponent
import io.github.smithjustinn.ui.stats.StatsComponent
import io.github.smithjustinn.utils.componentScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

interface RootComponent {
    val childStack: Value<ChildStack<*, Child>>
    val backHandler: BackHandler

    fun pop()

    sealed class Child {
        class Start(
            val component: StartComponent,
        ) : Child()

        class Game(
            val component: GameComponent,
        ) : Child()

        class Settings(
            val component: SettingsComponent,
        ) : Child()

        class Stats(
            val component: StatsComponent,
        ) : Child()

        class Shop(
            val component: ShopComponent,
        ) : Child()

        class Debug(
            val component: DebugComponent,
        ) : Child()
    }
}

class DefaultRootComponent(
    componentContext: ComponentContext,
    private val appGraph: AppGraph,
    /** Shows the debug menu button. Off unless the platform entry point says this is a debug build. */
    private val isDebugBuild: Boolean = false,
) : RootComponent,
    ComponentContext by componentContext {
    private val navigation = StackNavigation<Config>()
    private val logger = appGraph.logger

    override val childStack: Value<ChildStack<*, RootComponent.Child>> =
        childStack(
            source = navigation,
            serializer = Config.serializer(),
            initialConfiguration = Config.Start,
            handleBackButton = true,
            childFactory = ::createChild,
        )

    override fun pop() {
        navigation.pop()
    }

    init {
        val scope = componentContext.lifecycle.componentScope(appGraph.coroutineDispatchers.mainImmediate)
        scope.launch {
            DeepLinkHandler.deepLinks.collect { url ->
                handleDeepLink(url)
            }
        }
    }

    // Url format: memorymatch://game?mode=TIME_ATTACK&pairs=8&seed=12345
    private fun handleDeepLink(url: String) {
        try {
            val params = DeepLinkUtils.parseDeepLink(url) ?: return

            @OptIn(DelicateDecomposeApi::class)
            navigation.push(
                Config.Game(
                    params.pairs,
                    params.mode,
                    DifficultyType.CASUAL,
                    forceNewGame = true,
                    seed = params.seed,
                ),
            )
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.e(e) { "Error handling deep link: ${DeepLinkUtils.sanitizeForLogging(url)}" }
        }
    }

    private fun createChild(
        config: Config,
        componentContext: ComponentContext,
    ): RootComponent.Child =
        when (config) {
            is Config.Start -> RootComponent.Child.Start(createStartComponent(componentContext))
            is Config.Game -> RootComponent.Child.Game(createGameComponent(config, componentContext))
            is Config.Settings -> RootComponent.Child.Settings(createSettingsComponent(componentContext))
            is Config.Stats -> RootComponent.Child.Stats(createStatsComponent(componentContext))
            is Config.Shop -> RootComponent.Child.Shop(createShopComponent(componentContext))
            is Config.Debug -> RootComponent.Child.Debug(createDebugComponent(componentContext))
        }

    private fun createStartComponent(componentContext: ComponentContext): StartComponent =
        DefaultStartComponent(
            componentContext = componentContext,
            dependencies = appGraph.startDependencies,
            isDebugBuild = isDebugBuild,
            onNavigateToGame =
                @OptIn(DelicateDecomposeApi::class) { pairs, mode, difficulty, forceNewGame ->
                    navigation.push(
                        Config.Game(
                            pairs = pairs,
                            mode = mode,
                            difficulty = difficulty,
                            forceNewGame = forceNewGame,
                            seed = null,
                        ),
                    )
                },
            onNavigateToSettings =
                @OptIn(DelicateDecomposeApi::class) {
                    navigation.push(Config.Settings)
                },
            onNavigateToStats =
                @OptIn(DelicateDecomposeApi::class) {
                    navigation.push(Config.Stats)
                },
            onNavigateToShop =
                @OptIn(DelicateDecomposeApi::class) {
                    navigation.push(Config.Shop)
                },
            onNavigateToDebug =
                @OptIn(DelicateDecomposeApi::class) {
                    navigation.push(Config.Debug)
                },
        )

    private fun createGameComponent(
        config: Config.Game,
        componentContext: ComponentContext,
    ): GameComponent =
        DefaultGameComponent(
            componentContext = componentContext,
            dependencies = appGraph.gameDependencies,
            args =
                GameArgs(
                    pairCount = config.pairs,
                    mode = config.mode,
                    difficulty = config.difficulty,
                    forceNewGame = config.forceNewGame,
                    seed = config.seed,
                ),
            onBackClicked = navigation::pop,
        )

    private fun createSettingsComponent(componentContext: ComponentContext): SettingsComponent =
        DefaultSettingsComponent(
            componentContext = componentContext,
            settingsRepository = appGraph.settingsRepository,
            playerEconomyRepository = appGraph.playerEconomyRepository,
            shopItemRepository = appGraph.shopItemRepository,
            setActiveCosmeticUseCase = appGraph.setActiveCosmeticUseCase,
            onBackClicked = navigation::pop,
        )

    private fun createShopComponent(componentContext: ComponentContext): ShopComponent =
        DefaultShopComponent(
            componentContext = componentContext,
            dependencies = appGraph.shopDependencies,
            onBackClicked = navigation::pop,
        )

    private fun createStatsComponent(componentContext: ComponentContext): StatsComponent =
        DefaultStatsComponent(
            componentContext = componentContext,
            leaderboardRepository = appGraph.leaderboardRepository,
            logger = appGraph.logger,
            onBackClicked = navigation::pop,
        )

    private fun createDebugComponent(componentContext: ComponentContext): DebugComponent =
        DefaultDebugComponent(
            componentContext = componentContext,
            economyRepository = appGraph.playerEconomyRepository,
            adService = appGraph.adService,
            dispatchers = appGraph.coroutineDispatchers,
            onBackClicked = navigation::pop,
        )

    @Serializable
    private sealed interface Config {
        @Serializable data object Start : Config

        @Serializable
        data class Game(
            val pairs: Int,
            val mode: GameMode,
            val difficulty: DifficultyType,
            val forceNewGame: Boolean,
            val seed: Long?,
        ) : Config

        @Serializable data object Settings : Config

        @Serializable data object Stats : Config

        @Serializable data object Shop : Config

        @Serializable data object Debug : Config
    }
}
