package io.github.smithjustinn.ui.start

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.debug
import io.github.smithjustinn.resources.settings
import io.github.smithjustinn.resources.shop_title
import io.github.smithjustinn.resources.stats
import io.github.smithjustinn.resources.wallet_label
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.services.HapticsService
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.CardRoomBackdropState
import io.github.smithjustinn.ui.components.CardRoomTableBackground
import io.github.smithjustinn.ui.components.ShopIcons
import io.github.smithjustinn.ui.splash.SplashCue
import io.github.smithjustinn.ui.splash.SplashCurtainOverlay
import io.github.smithjustinn.ui.splash.SplashTimeline
import io.github.smithjustinn.ui.splash.splashLampFocusY
import io.github.smithjustinn.ui.splash.splashLampIntensity
import io.github.smithjustinn.ui.splash.splashMorphProgress
import io.github.smithjustinn.ui.splash.splashMotesAlpha
import io.github.smithjustinn.ui.splash.splashSetupTrayReveal
import io.github.smithjustinn.ui.splash.splashStaggeredRowReveal
import io.github.smithjustinn.ui.splash.splashTopBarReveal
import io.github.smithjustinn.ui.start.components.DifficultySelectionSection
import io.github.smithjustinn.ui.start.components.HeroCardStyle
import io.github.smithjustinn.ui.start.components.StartHeader
import io.github.smithjustinn.ui.start.components.StartSetupCallbacks
import io.github.smithjustinn.utils.formatGrouped
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val MEDALLION_SIZE_DP = 44
private const val MEDALLION_ICON_SIZE_DP = 22
private const val MEDALLION_BORDER_WIDTH_DP = 1
private const val MEDALLION_TOP_BORDER_ALPHA = 0.42f
private const val MEDALLION_BOTTOM_BORDER_ALPHA = 0.16f
private const val MEDALLION_BG_ALPHA = 0.62f
private const val PILL_START_PADDING_DP = 12
private const val PILL_ICON_SIZE_DP = 20
private const val CONTENT_MAX_WIDTH_DP = 500
private const val LANDSCAPE_MAX_HEIGHT_DP = 560
private const val COMPACT_PORTRAIT_HEIGHT_DP = 720
private const val CARD_WIDTH_HEIGHT_FACTOR = 0.145f
private const val CARD_WIDTH_WIDTH_FACTOR = 0.27f
private const val CARD_LANDSCAPE_HEIGHT_FACTOR = 0.25f
private const val CARD_MIN_WIDTH_DP = 78
private const val CARD_WIDTH_HEIGHT_FACTOR_RESUME = 0.11f
private const val CARD_MIN_WIDTH_RESUME_DP = 64
private const val CARD_MAX_WIDTH_DP = 114
private const val SPLASH_SCALE_PORTRAIT = 1.16f
private const val SPLASH_SCALE_LANDSCAPE = 1.10f
private const val TOP_BAR_REVEAL_OFFSET_DP = 14
private const val TRAY_REVEAL_OFFSET_DP = 28
private const val TRAY_START_SCALE = 0.96f
private const val HERO_Z_INDEX = 1f
private const val CURTAIN_Z_INDEX = 2f
private const val LANDSCAPE_HERO_WEIGHT = 0.95f
private const val LANDSCAPE_TRAY_WEIGHT = 1.15f

private const val DEAL_LEFT_PITCH = 0.96f
private const val DEAL_RIGHT_PITCH = 1.04f
private const val FLIP_LEFT_PITCH = 1.0f
private const val FLIP_RIGHT_PITCH = 1.08f

@Immutable
private data class TopBarActions(
    val onStatsClick: () -> Unit,
    val onSettingsClick: () -> Unit,
    val onShopClick: () -> Unit,
    val onDebugClick: () -> Unit,
)

private class MorphAnchorState {
    var rootCenterX by mutableFloatStateOf(0f)
    var rootCenterY by mutableFloatStateOf(0f)
    var heroRestCenterX by mutableFloatStateOf(0f)
    var heroRestCenterY by mutableFloatStateOf(0f)
    var hasMeasuredHero by mutableStateOf(false)
}

@Composable
fun StartContent(
    component: StartComponent,
    modifier: Modifier = Modifier,
    playSplashIntro: Boolean = false,
    onSplashIntroFinished: () -> Unit = {},
) {
    val state by component.state.collectAsState()
    val graph = LocalAppGraph.current
    val audioService = graph.audioService
    val hapticsService = graph.hapticsService
    val currentOnSplashFinished by rememberUpdatedState(onSplashIntroFinished)

    val clock = remember { Animatable(if (playSplashIntro) 0f else SplashTimeline.TOTAL_INTRO_MS.toFloat()) }
    var skipRequested by remember { mutableStateOf(false) }
    var introActive by remember { mutableStateOf(playSplashIntro) }

    SplashAudioHapticsEffect(
        enabled = playSplashIntro && !skipRequested,
        audioService = audioService,
        hapticsService = hapticsService,
    )

    SplashClockEffect(
        playSplashIntro = playSplashIntro,
        skipRequested = skipRequested,
        clock = clock,
        onSettled = {
            introActive = false
            if (playSplashIntro) {
                currentOnSplashFinished()
            }
            if (state.shouldAnimateEntrance) {
                component.onEntranceAnimationCompleted()
            }
        },
    )

    val timeProvider = remember(clock) { { clock.value } }
    val setupCallbacks =
        remember(component, audioService) {
            StartSetupCallbacks(
                onDifficultySelected = { level ->
                    audioService.playEffect(AudioService.SoundEffect.PLINK)
                    component.onDifficultySelected(level)
                },
                onModeSelected = { mode ->
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onModeSelected(mode)
                },
                onStartGame = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onStartGame()
                },
                onResumeGame = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onResumeGame()
                },
            )
        }
    val topBarActions =
        remember(component, audioService) {
            TopBarActions(
                onStatsClick = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onStatsClick()
                },
                onSettingsClick = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onSettingsClick()
                },
                onShopClick = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onShopClick()
                },
                onDebugClick = {
                    audioService.playEffect(AudioService.SoundEffect.CLICK)
                    component.onDebugClick()
                },
            )
        }

    StartStage(
        state = state,
        setupCallbacks = setupCallbacks,
        topBarActions = topBarActions,
        timeProvider = timeProvider,
        introActive = introActive,
        onSkipSplash = { skipRequested = true },
        onHeroFlourish = {
            audioService.playEffect(AudioService.SoundEffect.FLIP)
            hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
        },
        modifier = modifier,
    )
}

@Composable
private fun SplashAudioHapticsEffect(
    enabled: Boolean,
    audioService: AudioService,
    hapticsService: HapticsService,
) {
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        var elapsedMs = 0
        for (cue in SplashCue.entries) {
            val waitMs = (cue.triggerAtMs - elapsedMs).coerceAtLeast(0)
            if (waitMs > 0) delay(waitMs.toLong())
            elapsedMs = cue.triggerAtMs
            triggerSplashCue(cue, audioService, hapticsService)
        }
    }
}

private fun triggerSplashCue(
    cue: SplashCue,
    audioService: AudioService,
    hapticsService: HapticsService,
) {
    when (cue) {
        SplashCue.DEAL_LEFT -> {
            audioService.playEffect(AudioService.SoundEffect.DEAL, rate = DEAL_LEFT_PITCH)
            hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
        }
        SplashCue.DEAL_RIGHT -> {
            audioService.playEffect(AudioService.SoundEffect.DEAL, rate = DEAL_RIGHT_PITCH)
            hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
        }
        SplashCue.FLIP_LEFT -> {
            audioService.playEffect(AudioService.SoundEffect.FLIP, rate = FLIP_LEFT_PITCH)
            hapticsService.vibrateTick()
        }
        SplashCue.FLIP_RIGHT -> {
            audioService.playEffect(AudioService.SoundEffect.FLIP, rate = FLIP_RIGHT_PITCH)
            hapticsService.vibrateTick()
        }
        SplashCue.MATCH -> {
            audioService.playEffect(AudioService.SoundEffect.MATCH)
            hapticsService.vibrateMatch()
        }
    }
}

@Composable
private fun SplashClockEffect(
    playSplashIntro: Boolean,
    skipRequested: Boolean,
    clock: Animatable<Float, *>,
    onSettled: () -> Unit,
) {
    val currentOnSettled by rememberUpdatedState(onSettled)

    LaunchedEffect(playSplashIntro, skipRequested) {
        if (!playSplashIntro) {
            clock.snapTo(SplashTimeline.TOTAL_INTRO_MS.toFloat())
            currentOnSettled()
            return@LaunchedEffect
        }
        if (skipRequested) {
            if (clock.value < SplashTimeline.MORPH_START_MS) {
                clock.snapTo(SplashTimeline.MORPH_START_MS.toFloat())
            }
            clock.animateTo(
                targetValue = SplashTimeline.TOTAL_INTRO_MS.toFloat(),
                animationSpec = tween(SplashTimeline.SKIP_MORPH_DURATION_MS, easing = LinearEasing),
            )
            currentOnSettled()
        } else {
            clock.animateTo(
                targetValue = SplashTimeline.TOTAL_INTRO_MS.toFloat(),
                animationSpec = tween(SplashTimeline.TOTAL_INTRO_MS, easing = LinearEasing),
            )
            currentOnSettled()
        }
    }
}

@Composable
@Suppress("LongParameterList")
private fun StartStage(
    state: DifficultyState,
    setupCallbacks: StartSetupCallbacks,
    topBarActions: TopBarActions,
    timeProvider: () -> Float,
    introActive: Boolean,
    onSkipSplash: () -> Unit,
    onHeroFlourish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anchor = remember { MorphAnchorState() }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .onPlaced { coords ->
                    val pos = coords.positionInRoot()
                    anchor.rootCenterX = pos.x + coords.size.width / 2f
                    anchor.rootCenterY = pos.y + coords.size.height / 2f
                },
    ) {
        val isLandscape = maxWidth > maxHeight && maxHeight < LANDSCAPE_MAX_HEIGHT_DP.dp
        val isCompact = isLandscape || maxHeight < COMPACT_PORTRAIT_HEIGHT_DP.dp || state.hasSavedGame
        val cardWidth = computeHeroCardWidth(maxWidth, maxHeight, isLandscape, state.hasSavedGame)
        val splashScale = if (isLandscape) SPLASH_SCALE_LANDSCAPE else SPLASH_SCALE_PORTRAIT

        val backdropState =
            remember(timeProvider, isLandscape) {
                CardRoomBackdropState(
                    lampIntensity = { splashLampIntensity(timeProvider()) },
                    lampFocusYFraction = { splashLampFocusY(timeProvider(), isLandscape) },
                    inlayAlpha = { splashMorphProgress(timeProvider()) },
                    motesAlpha = { splashMotesAlpha(timeProvider()) },
                )
            }

        CardRoomTableBackground(state = backdropState)

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            StartTopActions(
                actions = topBarActions,
                totalBalance = state.totalBalance,
                isDebugMenuAvailable = state.isDebugMenuAvailable,
                modifier =
                    Modifier.graphicsLayer {
                        val reveal = splashTopBarReveal(timeProvider())
                        alpha = reveal
                        translationY = (1f - reveal) * -TOP_BAR_REVEAL_OFFSET_DP.dp.toPx()
                    },
            )

            StartBodyContent(
                state = state,
                setupCallbacks = setupCallbacks,
                isLandscape = isLandscape,
                isCompact = isCompact,
                cardWidth = cardWidth,
                splashScale = splashScale,
                anchor = anchor,
                timeProvider = timeProvider,
                introActive = introActive,
                onHeroFlourish = onHeroFlourish,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        if (introActive) {
            SplashCurtainOverlay(
                timeProvider = timeProvider,
                onSkip = onSkipSplash,
                modifier = Modifier.zIndex(CURTAIN_Z_INDEX),
            )
        }
    }
}

private fun computeHeroCardWidth(
    maxWidth: Dp,
    maxHeight: Dp,
    isLandscape: Boolean,
    hasSavedGame: Boolean,
): Dp {
    // On a short phone the resume button needs the room, so the hero gives some back.
    val shortWithResume = !isLandscape && hasSavedGame && maxHeight < COMPACT_PORTRAIT_HEIGHT_DP.dp
    val heightFactor = if (shortWithResume) CARD_WIDTH_HEIGHT_FACTOR_RESUME else CARD_WIDTH_HEIGHT_FACTOR
    val minWidth = if (shortWithResume) CARD_MIN_WIDTH_RESUME_DP else CARD_MIN_WIDTH_DP
    val raw =
        if (isLandscape) {
            minOf(maxHeight * CARD_LANDSCAPE_HEIGHT_FACTOR, maxWidth * CARD_WIDTH_HEIGHT_FACTOR)
        } else {
            minOf(maxHeight * heightFactor, maxWidth * CARD_WIDTH_WIDTH_FACTOR)
        }
    return raw.coerceIn(minWidth.dp, CARD_MAX_WIDTH_DP.dp)
}

@Composable
@Suppress("LongParameterList")
private fun StartBodyContent(
    state: DifficultyState,
    setupCallbacks: StartSetupCallbacks,
    isLandscape: Boolean,
    isCompact: Boolean,
    cardWidth: Dp,
    splashScale: Float,
    anchor: MorphAnchorState,
    timeProvider: () -> Float,
    introActive: Boolean,
    onHeroFlourish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroStyle =
        remember(state.cardBackTheme, state.cardSymbolTheme, state.areSuitsMultiColored) {
            HeroCardStyle(
                backTheme = state.cardBackTheme,
                symbolTheme = state.cardSymbolTheme,
                areSuitsMultiColored = state.areSuitsMultiColored,
            )
        }

    val heroModifier =
        Modifier
            .zIndex(HERO_Z_INDEX)
            .onPlaced { coords ->
                val pos = coords.positionInRoot()
                anchor.heroRestCenterX = pos.x + coords.size.width / 2f
                anchor.heroRestCenterY = pos.y + coords.size.height / 2f
                anchor.hasMeasuredHero = true
            }.graphicsLayer {
                val morph = splashMorphProgress(timeProvider())
                if (anchor.hasMeasuredHero && morph < 1f) {
                    translationX = lerp(anchor.rootCenterX - anchor.heroRestCenterX, 0f, morph)
                    translationY = lerp(anchor.rootCenterY - anchor.heroRestCenterY, 0f, morph)
                    val scale = lerp(splashScale, 1f, morph)
                    scaleX = scale
                    scaleY = scale
                }
            }

    val trayModifier =
        Modifier
            .widthIn(max = CONTENT_MAX_WIDTH_DP.dp)
            .graphicsLayer {
                val reveal = splashSetupTrayReveal(timeProvider())
                alpha = reveal
                translationY = (1f - reveal) * TRAY_REVEAL_OFFSET_DP.dp.toPx()
                val scale = lerp(TRAY_START_SCALE, 1f, reveal)
                scaleX = scale
                scaleY = scale
            }

    val spacing = PokerTheme.spacing

    if (isLandscape) {
        Row(
            modifier = modifier.padding(horizontal = spacing.large, vertical = spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.large),
        ) {
            Box(
                modifier = Modifier.weight(LANDSCAPE_HERO_WEIGHT).fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                StartHeader(
                    style = heroStyle,
                    cardWidth = cardWidth,
                    compactTitle = true,
                    introTimeProvider = timeProvider,
                    isInteractive = !introActive,
                    onHeroCardClick = onHeroFlourish,
                    modifier = heroModifier,
                )
            }
            Box(
                modifier =
                    Modifier
                        .weight(LANDSCAPE_TRAY_WEIGHT)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState(), enabled = !introActive),
                contentAlignment = Alignment.Center,
            ) {
                DifficultySelectionSection(
                    state = state,
                    callbacks = setupCallbacks,
                    compact = true,
                    rowRevealProvider = { row -> splashStaggeredRowReveal(timeProvider(), row) },
                    modifier = trayModifier,
                )
            }
        }
    } else {
        BoxWithConstraints(modifier = modifier) {
            val bodyMinHeight = maxHeight
            val sectionGap = if (isCompact) spacing.medium else spacing.extraLarge

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState(), enabled = !introActive)
                        .heightIn(min = bodyMinHeight)
                        .padding(horizontal = spacing.medium, vertical = spacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sectionGap, Alignment.CenterVertically),
            ) {
                StartHeader(
                    style = heroStyle,
                    cardWidth = cardWidth,
                    compactTitle = isCompact,
                    introTimeProvider = timeProvider,
                    isInteractive = !introActive,
                    onHeroCardClick = onHeroFlourish,
                    modifier = heroModifier,
                )

                DifficultySelectionSection(
                    state = state,
                    callbacks = setupCallbacks,
                    compact = isCompact,
                    rowRevealProvider = { row -> splashStaggeredRowReveal(timeProvider(), row) },
                    modifier = trayModifier,
                )
            }
        }
    }
}

@Composable
private fun StartTopActions(
    actions: TopBarActions,
    totalBalance: Long,
    isDebugMenuAvailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val spacing = PokerTheme.spacing

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium, vertical = spacing.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Weighted, so the wallet is measured first and the shop label gives way to long balances.
            ShopPill(
                onClick = actions.onShopClick,
                modifier = Modifier.weight(1f, fill = false),
            )

            WalletBadge(
                amount = totalBalance,
                modifier = Modifier.padding(start = spacing.small),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            MedallionIcon(
                icon = AppIcons.Trophy,
                onClick = actions.onStatsClick,
                contentDescription = stringResource(Res.string.stats),
            )
            MedallionIcon(
                icon = AppIcons.Settings,
                onClick = actions.onSettingsClick,
                contentDescription = stringResource(Res.string.settings),
            )
            if (isDebugMenuAvailable) {
                MedallionIcon(
                    icon = AppIcons.VisibilityOff,
                    onClick = actions.onDebugClick,
                    tint = Color.Red,
                    contentDescription = stringResource(Res.string.debug),
                )
            }
        }
    }
}

@Composable
private fun MedallionIcon(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PokerTheme.colors.goldenYellow,
    contentDescription: String? = null,
) {
    val hapticsService = LocalAppGraph.current.hapticsService

    Surface(
        onClick = {
            hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
            onClick()
        },
        shape = CircleShape,
        color = PokerTheme.colors.oakWood.copy(alpha = MEDALLION_BG_ALPHA),
        border = medallionBorder(),
        modifier =
            modifier
                .size(MEDALLION_SIZE_DP.dp)
                .semantics(mergeDescendants = true) {
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                    role = Role.Button
                },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(MEDALLION_ICON_SIZE_DP.dp),
            )
        }
    }
}

@Composable
private fun medallionBorder(): BorderStroke {
    val gold = PokerTheme.colors.goldenYellow
    return BorderStroke(
        width = MEDALLION_BORDER_WIDTH_DP.dp,
        brush =
            Brush.verticalGradient(
                listOf(
                    gold.copy(alpha = MEDALLION_TOP_BORDER_ALPHA),
                    gold.copy(alpha = MEDALLION_BOTTOM_BORDER_ALPHA),
                ),
            ),
    )
}

@Composable
private fun ShopPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(Res.string.shop_title)
    val hapticsService = LocalAppGraph.current.hapticsService

    Surface(
        onClick = {
            hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
            onClick()
        },
        shape = CircleShape,
        color = PokerTheme.colors.oakWood.copy(alpha = MEDALLION_BG_ALPHA),
        border = medallionBorder(),
        modifier =
            modifier
                .height(MEDALLION_SIZE_DP.dp)
                .semantics {
                    contentDescription = label
                    role = Role.Button
                },
    ) {
        // A label that does not fit wraps to a second line, which is dropped: the pill becomes a round icon.
        FlowRow(
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
            verticalArrangement = Arrangement.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = PILL_START_PADDING_DP.dp),
        ) {
            Icon(
                imageVector = ShopIcons.ShoppingCart,
                contentDescription = null,
                tint = PokerTheme.colors.goldenYellow,
                modifier = Modifier.size(PILL_ICON_SIZE_DP.dp),
            )
            Text(
                text = label,
                style = PokerTheme.typography.labelLarge,
                color = PokerTheme.colors.goldenYellow,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun WalletBadge(
    amount: Long,
    modifier: Modifier = Modifier,
) {
    val walletLabel = stringResource(Res.string.wallet_label)
    val formattedAmount = formatGrouped(amount)

    Surface(
        shape = CircleShape,
        color = PokerTheme.colors.oakWood.copy(alpha = MEDALLION_BG_ALPHA),
        border = medallionBorder(),
        modifier =
            modifier
                .height(MEDALLION_SIZE_DP.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "$walletLabel: $formattedAmount"
                },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small),
            modifier = Modifier.padding(start = PILL_START_PADDING_DP.dp, end = PokerTheme.spacing.medium),
        ) {
            Icon(
                imageVector = ShopIcons.CasinoChip,
                contentDescription = null,
                tint = PokerTheme.colors.goldenYellow,
                modifier = Modifier.size(PILL_ICON_SIZE_DP.dp),
            )

            Text(
                text = formattedAmount,
                style = PokerTheme.typography.labelLarge.copy(fontFamily = PokerTheme.fonts.mono),
                color = PokerTheme.colors.goldenYellow,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
