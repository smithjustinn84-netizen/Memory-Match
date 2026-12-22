package io.github.smithjustinn.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.smithjustinn.di.LocalAppGraph
import io.github.smithjustinn.resources.Res
import io.github.smithjustinn.resources.settings
import io.github.smithjustinn.resources.settings_appearance
import io.github.smithjustinn.resources.settings_card_back_style
import io.github.smithjustinn.resources.settings_enable_heat_shield
import io.github.smithjustinn.resources.settings_enable_heat_shield_desc
import io.github.smithjustinn.resources.settings_enable_peek
import io.github.smithjustinn.resources.settings_enable_peek_desc
import io.github.smithjustinn.resources.settings_enable_third_eye
import io.github.smithjustinn.resources.settings_enable_third_eye_desc
import io.github.smithjustinn.resources.settings_four_color_deck
import io.github.smithjustinn.resources.settings_four_color_deck_desc
import io.github.smithjustinn.resources.settings_game_music
import io.github.smithjustinn.resources.settings_game_music_desc
import io.github.smithjustinn.resources.settings_gameplay_audio
import io.github.smithjustinn.resources.settings_percentage_format
import io.github.smithjustinn.resources.settings_reset
import io.github.smithjustinn.resources.settings_reset_walkthrough
import io.github.smithjustinn.resources.settings_reset_walkthrough_desc
import io.github.smithjustinn.resources.settings_sound_effects
import io.github.smithjustinn.resources.settings_sound_effects_desc
import io.github.smithjustinn.resources.settings_symbol_style
import io.github.smithjustinn.resources.settings_volume_description_format
import io.github.smithjustinn.services.AudioService
import io.github.smithjustinn.services.HapticFeedbackType
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.AppCard
import io.github.smithjustinn.ui.components.AppIcons
import io.github.smithjustinn.ui.components.BrassHairlineDivider
import io.github.smithjustinn.ui.components.ParlorBackdrop
import io.github.smithjustinn.ui.components.ParlorSectionHeader
import io.github.smithjustinn.ui.components.ParlorTopBar
import io.github.smithjustinn.ui.components.PokerButton
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun SettingsContent(
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val graph = LocalAppGraph.current
    val state by component.state.collectAsState()
    val audioService = graph.audioService

    ParlorBackdrop(modifier = modifier) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                ParlorTopBar(
                    title = stringResource(Res.string.settings),
                    onBackClick = component::onBack,
                    modifier =
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                            ),
                        ),
                )
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = PokerTheme.spacing.medium,
                                end = PokerTheme.spacing.medium,
                                top = PokerTheme.spacing.small,
                                bottom = PokerTheme.spacing.large,
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.medium),
                ) {
                    val sectionModifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH_DP.dp)
                    SettingsAppearanceSection(
                        state = state,
                        audioService = audioService,
                        component = component,
                        modifier = sectionModifier,
                    )
                    SettingsGameplaySection(
                        state = state,
                        audioService = audioService,
                        component = component,
                        modifier = sectionModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsAppearanceSection(
    state: SettingsUIState,
    audioService: AudioService,
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val hapticsService = LocalAppGraph.current.hapticsService
    val playFeedback = {
        hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
        audioService.playEffect(AudioService.SoundEffect.CLICK)
    }
    SettingsSection(
        title = stringResource(Res.string.settings_appearance),
        modifier = modifier,
    ) {
        CosmeticPicker(
            title = stringResource(Res.string.settings_card_back_style),
            options = state.cardBacks,
            onSelect = {
                playFeedback()
                component.selectCardBack(it)
            },
        )

        BrassHairlineDivider()

        CosmeticPicker(
            title = stringResource(Res.string.settings_symbol_style),
            options = state.symbolStyles,
            onSelect = {
                playFeedback()
                component.selectSymbolStyle(it)
            },
        )

        if (state.isFourColorUnlocked) {
            BrassHairlineDivider()
            SettingsToggle(
                title = stringResource(Res.string.settings_four_color_deck),
                description = stringResource(Res.string.settings_four_color_deck_desc),
                checked = state.areSuitsMultiColored,
                onCheckedChange = {
                    playFeedback()
                    component.toggleSuitsMultiColored(it)
                },
            )
        }

        if (state.isThirdEyeUnlocked) {
            BrassHairlineDivider()
            SettingsToggle(
                title = stringResource(Res.string.settings_enable_third_eye),
                description = stringResource(Res.string.settings_enable_third_eye_desc),
                checked = state.isThirdEyeEnabled,
                onCheckedChange = {
                    playFeedback()
                    component.toggleThirdEyeEnabled(it)
                },
            )
        }

        if (state.isHeatShieldUnlocked) {
            BrassHairlineDivider()
            SettingsToggle(
                title = stringResource(Res.string.settings_enable_heat_shield),
                description = stringResource(Res.string.settings_enable_heat_shield_desc),
                checked = state.isHeatShieldEnabled,
                onCheckedChange = {
                    playFeedback()
                    component.toggleHeatShieldEnabled(it)
                },
            )
        }
    }
}

@Composable
private fun SettingsGameplaySection(
    state: SettingsUIState,
    audioService: AudioService,
    component: SettingsComponent,
    modifier: Modifier = Modifier,
) {
    val hapticsService = LocalAppGraph.current.hapticsService
    val playFeedback = {
        hapticsService.performHapticFeedback(HapticFeedbackType.LIGHT)
        audioService.playEffect(AudioService.SoundEffect.CLICK)
    }
    SettingsSection(
        title = stringResource(Res.string.settings_gameplay_audio),
        modifier = modifier,
    ) {
        AudioSetting(
            title = stringResource(Res.string.settings_sound_effects),
            description = stringResource(Res.string.settings_sound_effects_desc),
            enabled = state.isSoundEnabled,
            volume = state.soundVolume,
            onEnabledChange = {
                playFeedback()
                component.toggleSoundEnabled(it)
            },
            onVolumeChange = { component.setSoundVolume(it) },
        )

        BrassHairlineDivider()

        AudioSetting(
            title = stringResource(Res.string.settings_game_music),
            description = stringResource(Res.string.settings_game_music_desc),
            enabled = state.isMusicEnabled,
            volume = state.musicVolume,
            onEnabledChange = {
                playFeedback()
                component.toggleMusicEnabled(it)
            },
            onVolumeChange = { component.setMusicVolume(it) },
        )

        BrassHairlineDivider()

        SettingsToggle(
            title = stringResource(Res.string.settings_enable_peek),
            description = stringResource(Res.string.settings_enable_peek_desc),
            checked = state.isPeekEnabled,
            onCheckedChange = {
                playFeedback()
                component.togglePeekEnabled(it)
            },
        )

        BrassHairlineDivider()

        ResetWalkthroughRow(
            enabled = state.isWalkthroughCompleted,
            onReset = {
                // PokerButton already performs the light haptic.
                audioService.playEffect(AudioService.SoundEffect.CLICK)
                component.resetWalkthrough()
            },
        )
    }
}

/** A Speakeasy parlor section header above a mahogany panel whose rows are evenly spaced. */
@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SECTION_LABEL_GAP_DP.dp),
    ) {
        ParlorSectionHeader(title = title)
        AppCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(PANEL_ROW_GAP_DP.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun AudioSetting(
    title: String,
    description: String,
    enabled: Boolean,
    volume: Float,
    onEnabledChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PokerTheme.spacing.small)) {
        SettingsToggle(
            title = title,
            description = description,
            checked = enabled,
            onCheckedChange = onEnabledChange,
        )

        if (enabled) {
            VolumeSlider(
                value = volume,
                onValueChange = onVolumeChange,
                label = stringResource(Res.string.settings_volume_description_format, title),
            )
        }
    }
}

@Composable
private fun ResetWalkthroughRow(
    enabled: Boolean,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP_DP.dp),
    ) {
        SettingsRowText(
            title = stringResource(Res.string.settings_reset_walkthrough),
            description = stringResource(Res.string.settings_reset_walkthrough_desc),
            modifier = Modifier.weight(1f),
        )
        PokerButton(
            text = stringResource(Res.string.settings_reset),
            onClick = onReset,
            modifier = Modifier.height(RESET_BUTTON_HEIGHT_DP.dp),
            enabled = enabled,
            isPrimary = false,
        )
    }
}

@Composable
private fun SettingsRowText(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style =
                PokerTheme.typography.bodyLarge.copy(
                    fontSize = ROW_TITLE_SP.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            color = PokerTheme.colors.ivory,
        )
        Text(
            text = description,
            style =
                PokerTheme.typography.bodySmall.copy(
                    fontSize = ROW_DESCRIPTION_SP.sp,
                    lineHeight = ROW_DESCRIPTION_LINE_HEIGHT_SP.sp,
                ),
            color = PokerTheme.colors.sage,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = PokerTheme.colors
    val readout = stringResource(Res.string.settings_percentage_format, (value * PERCENT).roundToInt())
    val volumeIcon =
        when {
            value == 0f -> AppIcons.VolumeOff
            value <= HALF_VOLUME -> AppIcons.VolumeDown
            else -> AppIcons.VolumeUp
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP_DP.dp),
    ) {
        Icon(
            imageVector = volumeIcon,
            contentDescription = null,
            tint = if (value > 0f) colors.champagneGold else colors.sage,
            modifier = Modifier.size(VOLUME_ICON_SIZE_DP.dp),
        )
        // material3 1.5 only accepts a custom thumb and track through the SliderState overload;
        // keep it controlled by the caller's value, as the plain value overload does internally.
        val sliderState = remember { SliderState(value = value) }
        sliderState.value = value
        Slider(
            state = sliderState,
            onValueChange = onValueChange,
            modifier =
                Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = label
                        stateDescription = readout
                    },
            thumb = { VolumeThumb() },
            track = { currentState -> VolumeTrack(fraction = currentState.value.coerceIn(0f, 1f)) },
        )
        Text(
            text = readout,
            style =
                PokerTheme.typography.labelMedium.copy(
                    fontFamily = PokerTheme.fonts.mono,
                    fontWeight = FontWeight.Medium,
                    fontSize = VOLUME_READOUT_SP.sp,
                ),
            color = colors.champagneGold,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(VOLUME_READOUT_WIDTH_DP.dp).clearAndSetSemantics { },
        )
    }
}

@Composable
private fun VolumeThumb() {
    val colors = PokerTheme.colors
    val thumbFill =
        Brush.verticalGradient(
            colors = listOf(colors.ivory, colors.champagneGold),
        )
    val thumbRim =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.champagneGold,
                    colors.bronzeShadow.copy(alpha = THUMB_RIM_BOTTOM_ALPHA),
                ),
        )

    Box(
        modifier =
            Modifier
                .size(SLIDER_THUMB_SIZE_DP.dp)
                .shadow(SLIDER_THUMB_ELEVATION_DP.dp, CircleShape)
                .clip(CircleShape)
                .background(thumbFill)
                .drawBehind {
                    val glintCenter = Offset(size.width / 2f, size.height * THUMB_GLINT_Y_FACTOR)
                    val glintRadius = size.minDimension * THUMB_GLINT_RADIUS_FACTOR
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors = listOf(colors.ivory.copy(alpha = THUMB_GLINT_ALPHA), Color.Transparent),
                                center = glintCenter,
                                radius = glintRadius,
                            ),
                        radius = glintRadius,
                        center = glintCenter,
                    )
                    drawCircle(
                        color = colors.goldDeep.copy(alpha = THUMB_PIP_ALPHA),
                        radius = THUMB_PIP_RADIUS_DP.dp.toPx(),
                        center = center,
                    )
                }.border(width = THUMB_RIM_WIDTH_DP.dp, brush = thumbRim, shape = CircleShape),
    )
}

@Composable
private fun VolumeTrack(fraction: Float) {
    val colors = PokerTheme.colors
    val recessedTrackFill =
        Brush.verticalGradient(
            colors = listOf(colors.mahoganyDark, colors.feltGreenDark),
        )
    val activeBrassFill =
        Brush.verticalGradient(
            colors = listOf(colors.champagneGold, colors.goldenYellow, colors.goldDeep),
        )
    val trackBorder =
        Brush.verticalGradient(
            colors =
                listOf(
                    colors.goldenYellow.copy(alpha = TRACK_BORDER_TOP_ALPHA),
                    colors.goldDeep.copy(alpha = TRACK_BORDER_BOTTOM_ALPHA),
                ),
        )

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(SLIDER_TRACK_HEIGHT_DP.dp)
                .clip(CircleShape)
                .background(recessedTrackFill)
                .drawBehind {
                    val shadowHeight = size.height * TRACK_SHADOW_HEIGHT_FACTOR
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                colors = listOf(colors.tableShadow, Color.Transparent),
                                startY = 0f,
                                endY = shadowHeight,
                            ),
                        size = Size(size.width, shadowHeight),
                    )
                    if (fraction > 0f) {
                        drawRect(
                            brush = activeBrassFill,
                            size = Size(size.width * fraction, size.height),
                        )
                    }
                }.border(width = 1.dp, brush = trackBorder, shape = CircleShape),
    )
}

@Composable
private fun SettingsToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    role = Role.Switch,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ROW_GAP_DP.dp),
    ) {
        SettingsRowText(
            title = title,
            description = description,
            modifier = Modifier.weight(1f),
        )
        SettingsSwitch(checked = checked)
    }
}

/** Purely visual: the enclosing row owns the toggle semantics. */
@Composable
private fun SettingsSwitch(checked: Boolean) {
    val colors = PokerTheme.colors
    // Kept as a State and read during placement/draw, so the slide never recomposes the switch.
    val checkedProgress =
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            label = "switchProgress",
        )
    val recessedTrackFill =
        Brush.verticalGradient(
            colors = listOf(colors.mahoganyDark, colors.feltGreenDark),
        )
    val activeBrassFill =
        Brush.verticalGradient(
            colors = listOf(colors.champagneGold, colors.goldenYellow, colors.goldDeep),
        )
    val trackBorder =
        if (checked) {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.champagneGold.copy(alpha = SWITCH_ON_BORDER_TOP_ALPHA),
                        colors.bronzeShadow.copy(alpha = SWITCH_ON_BORDER_BOTTOM_ALPHA),
                    ),
            )
        } else {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.goldenYellow.copy(alpha = SWITCH_OFF_BORDER_TOP_ALPHA),
                        colors.goldDeep.copy(alpha = SWITCH_OFF_BORDER_BOTTOM_ALPHA),
                    ),
            )
        }
    val thumbFill =
        if (checked) {
            Brush.verticalGradient(colors = listOf(colors.ivory, colors.champagneGold))
        } else {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.ivory.copy(alpha = SWITCH_OFF_THUMB_TOP_ALPHA),
                        colors.sageLight,
                    ),
            )
        }
    val thumbRim =
        if (checked) {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.champagneGold,
                        colors.bronzeShadow.copy(alpha = SWITCH_ON_THUMB_RIM_ALPHA),
                    ),
            )
        } else {
            Brush.verticalGradient(
                colors =
                    listOf(
                        colors.ivory.copy(alpha = SWITCH_OFF_THUMB_RIM_TOP_ALPHA),
                        colors.goldDeep.copy(alpha = SWITCH_OFF_THUMB_RIM_BOTTOM_ALPHA),
                    ),
            )
        }

    Box(
        modifier =
            Modifier
                .size(width = SWITCH_WIDTH_DP.dp, height = SWITCH_HEIGHT_DP.dp)
                .clip(CircleShape)
                .background(recessedTrackFill)
                .drawBehind {
                    val shadowHeight = size.height * TRACK_SHADOW_HEIGHT_FACTOR
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                colors = listOf(colors.tableShadow, Color.Transparent),
                                startY = 0f,
                                endY = shadowHeight,
                            ),
                        size = Size(size.width, shadowHeight),
                    )
                    val progress = checkedProgress.value
                    if (progress > 0f) {
                        drawRect(brush = activeBrassFill, alpha = progress)
                    }
                }.border(width = 1.dp, brush = trackBorder, shape = CircleShape)
                .padding(SWITCH_PADDING_DP.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier =
                Modifier
                    .offset { IntOffset((checkedProgress.value * SWITCH_THUMB_TRAVEL_DP.dp.toPx()).roundToInt(), 0) }
                    .size(SWITCH_THUMB_SIZE_DP.dp)
                    .shadow(SWITCH_THUMB_ELEVATION_DP.dp, CircleShape)
                    .clip(CircleShape)
                    .background(thumbFill)
                    .drawBehind {
                        val glintCenter = Offset(size.width / 2f, size.height * THUMB_GLINT_Y_FACTOR)
                        val glintRadius = size.minDimension * THUMB_GLINT_RADIUS_FACTOR
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    colors = listOf(colors.ivory.copy(alpha = THUMB_GLINT_ALPHA), Color.Transparent),
                                    center = glintCenter,
                                    radius = glintRadius,
                                ),
                            radius = glintRadius,
                            center = glintCenter,
                        )
                    }.border(width = SWITCH_THUMB_RIM_WIDTH_DP.dp, brush = thumbRim, shape = CircleShape),
        )
    }
}

private const val MAX_CONTENT_WIDTH_DP = 600

private const val SECTION_LABEL_GAP_DP = 10
private const val PANEL_ROW_GAP_DP = 14
private const val ROW_GAP_DP = 12
private const val ROW_TITLE_SP = 15
private const val ROW_DESCRIPTION_SP = 13
private const val ROW_DESCRIPTION_LINE_HEIGHT_SP = 18
private const val RESET_BUTTON_HEIGHT_DP = 44

private const val HALF_VOLUME = 0.5f
private const val PERCENT = 100
private const val VOLUME_ICON_SIZE_DP = 18
private const val VOLUME_READOUT_SP = 13
private const val VOLUME_READOUT_WIDTH_DP = 44
private const val SLIDER_TRACK_HEIGHT_DP = 8
private const val SLIDER_THUMB_SIZE_DP = 22
private const val SLIDER_THUMB_ELEVATION_DP = 4

private const val TRACK_BORDER_TOP_ALPHA = 0.36f
private const val TRACK_BORDER_BOTTOM_ALPHA = 0.20f
private const val TRACK_SHADOW_HEIGHT_FACTOR = 0.5f

private const val THUMB_RIM_WIDTH_DP = 1.5f
private const val THUMB_RIM_BOTTOM_ALPHA = 0.72f
private const val THUMB_GLINT_Y_FACTOR = 0.30f
private const val THUMB_GLINT_RADIUS_FACTOR = 0.48f
private const val THUMB_GLINT_ALPHA = 0.65f
private const val THUMB_PIP_RADIUS_DP = 2.5f
private const val THUMB_PIP_ALPHA = 0.42f

private const val SWITCH_WIDTH_DP = 52
private const val SWITCH_HEIGHT_DP = 32
private const val SWITCH_PADDING_DP = 4
private const val SWITCH_THUMB_SIZE_DP = 24
private const val SWITCH_THUMB_TRAVEL_DP = 20
private const val SWITCH_THUMB_ELEVATION_DP = 3
private const val SWITCH_THUMB_RIM_WIDTH_DP = 1.25f
private const val SWITCH_ON_BORDER_TOP_ALPHA = 0.85f
private const val SWITCH_ON_BORDER_BOTTOM_ALPHA = 0.65f
private const val SWITCH_OFF_BORDER_TOP_ALPHA = 0.34f
private const val SWITCH_OFF_BORDER_BOTTOM_ALPHA = 0.18f
private const val SWITCH_OFF_THUMB_TOP_ALPHA = 0.92f
private const val SWITCH_ON_THUMB_RIM_ALPHA = 0.75f
private const val SWITCH_OFF_THUMB_RIM_TOP_ALPHA = 0.45f
private const val SWITCH_OFF_THUMB_RIM_BOTTOM_ALPHA = 0.30f
