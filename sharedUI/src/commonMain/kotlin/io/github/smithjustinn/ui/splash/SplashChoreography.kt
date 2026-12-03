package io.github.smithjustinn.ui.splash

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.Immutable
import androidx.compose.ui.util.lerp
import io.github.smithjustinn.domain.models.Suit
import io.github.smithjustinn.ui.game.components.cards.FULL_ROTATION
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure, deterministic choreography timeline shared by the Splash beats and Start screen morph.
 *
 * Every visual and audio cue is derived from a single millisecond clock (`0f..TOTAL_INTRO_MS`) so
 * the two Aces, warm gold halo, title lockup, and Start controls move as one continuous sequence.
 */
object SplashTimeline {
    const val CURTAIN_MS = 420
    const val LAMP_IGNITE_MS = 520

    const val DEAL_LEFT_AT_MS = 140
    const val DEAL_RIGHT_AT_MS = 270
    const val DEAL_MS = 380
    const val DEAL_FADE_MS = 110

    const val FLIP_LEFT_AT_MS = 580
    const val FLIP_RIGHT_AT_MS = 740
    const val FLIP_MS = 360

    const val MATCH_AT_MS = 1120
    const val MATCH_MS = 400
    const val BLOOM_RISE_MS = 240
    const val BLOOM_SETTLE_MS = 560
    const val FOIL_SWEEP_MS = 480

    const val TITLE_AT_MS = 1180
    const val TITLE_MS = 380
    const val ORNAMENT_AT_MS = 1300
    const val ORNAMENT_MS = 420

    const val MORPH_START_MS = 1550
    const val MORPH_DURATION_MS = 700
    const val SKIP_MORPH_DURATION_MS = 300

    const val TOP_BAR_AT_MS = 1680
    const val TOP_BAR_MS = 440
    const val SETUP_TRAY_AT_MS = 1760
    const val SETUP_TRAY_MS = 500
    const val STAGGER_STEP_MS = 70
    const val STAGGER_ROW_MS = 420

    const val IDLE_BLEND_START_MS = 2050
    const val IDLE_BLEND_MS = 330

    const val TOTAL_INTRO_MS = 2380
}

private const val DEAL_TRAVEL_FACTOR = 2.3f
private const val DEAL_START_SCALE = 1.18f
private const val DEAL_SPIN_DEG = 22f
private const val DEALT_TILT_DEG = 2f
private const val DEALT_OFFSET_FACTOR = 0.56f
private const val FANNED_TILT_DEG = 12f
private const val FANNED_OFFSET_FACTOR = 0.26f
private const val FANNED_RIGHT_DROP_FACTOR = 0.055f
private const val FLIP_POP_SCALE = 0.08f
private const val MATCH_POP_SCALE = 0.06f

private const val BLOOM_START_SCALE = 0.52f
private const val BLOOM_REST_ALPHA = 0.48f
private const val MOTES_FADE_IN_START_MS = 220
private const val MOTES_FADE_IN_MS = 700
private const val LAMP_SPLASH_FOCUS_Y = 0.48f
private const val LAMP_START_PORTRAIT_FOCUS_Y = 0.28f
private const val LAMP_START_LANDSCAPE_FOCUS_Y = 0.42f

private const val EMPHASIZED_X1 = 0.22f
private const val EMPHASIZED_Y1 = 1.0f
private const val EMPHASIZED_X2 = 0.36f
private const val EMPHASIZED_Y2 = 1.0f

val EmphasizedDecelerateEasing: Easing =
    CubicBezierEasing(EMPHASIZED_X1, EMPHASIZED_Y1, EMPHASIZED_X2, EMPHASIZED_Y2)

@Immutable
data class SplashCardSpec(
    val suit: Suit,
    val side: Float,
    val dealAtMs: Int,
    val flipAtMs: Int,
)

val HeroLeftCard =
    SplashCardSpec(
        suit = Suit.Hearts,
        side = -1f,
        dealAtMs = SplashTimeline.DEAL_LEFT_AT_MS,
        flipAtMs = SplashTimeline.FLIP_LEFT_AT_MS,
    )

val HeroRightCard =
    SplashCardSpec(
        suit = Suit.Spades,
        side = 1f,
        dealAtMs = SplashTimeline.DEAL_RIGHT_AT_MS,
        flipAtMs = SplashTimeline.FLIP_RIGHT_AT_MS,
    )

@Immutable
data class CardFrameTransform(
    val translationXFactor: Float,
    val translationYFactor: Float,
    val rotationZ: Float,
    val rotationY: Float,
    val scale: Float,
    val alpha: Float,
)

enum class SplashCue(
    val triggerAtMs: Int,
) {
    DEAL_LEFT(SplashTimeline.DEAL_LEFT_AT_MS),
    DEAL_RIGHT(SplashTimeline.DEAL_RIGHT_AT_MS),
    FLIP_LEFT(SplashTimeline.FLIP_LEFT_AT_MS),
    FLIP_RIGHT(SplashTimeline.FLIP_RIGHT_AT_MS),
    MATCH(SplashTimeline.MATCH_AT_MS),
}

/** Eased 0..1 progress of the window starting at [startMs] and lasting [durationMs]. */
fun timelineSegment(
    timeMs: Float,
    startMs: Int,
    durationMs: Int,
    easing: Easing = FastOutSlowInEasing,
): Float = easing.transform(((timeMs - startMs) / durationMs).coerceIn(0f, 1f))

/** Maps linear 0..1 progress to a smooth 0 -> 1 -> 0 bump. */
fun timelinePulse(progress: Float): Float = sin(PI.toFloat() * progress.coerceIn(0f, 1f))

fun splashCurtainAlpha(timeMs: Float): Float = 1f - timelineSegment(timeMs, 0, SplashTimeline.CURTAIN_MS, LinearEasing)

fun splashLampIntensity(timeMs: Float): Float =
    timelineSegment(timeMs, 0, SplashTimeline.LAMP_IGNITE_MS, LinearOutSlowInEasing)

fun splashLampFocusY(
    timeMs: Float,
    isLandscape: Boolean,
): Float {
    val targetY = if (isLandscape) LAMP_START_LANDSCAPE_FOCUS_Y else LAMP_START_PORTRAIT_FOCUS_Y
    return lerp(LAMP_SPLASH_FOCUS_Y, targetY, splashMorphProgress(timeMs))
}

fun splashMotesAlpha(timeMs: Float): Float =
    timelineSegment(timeMs, MOTES_FADE_IN_START_MS, MOTES_FADE_IN_MS, LinearOutSlowInEasing)

fun splashMorphProgress(timeMs: Float): Float =
    timelineSegment(
        timeMs = timeMs,
        startMs = SplashTimeline.MORPH_START_MS,
        durationMs = SplashTimeline.MORPH_DURATION_MS,
        easing = EmphasizedDecelerateEasing,
    )

fun splashIdleBlend(timeMs: Float): Float =
    timelineSegment(
        timeMs = timeMs,
        startMs = SplashTimeline.IDLE_BLEND_START_MS,
        durationMs = SplashTimeline.IDLE_BLEND_MS,
        easing = FastOutSlowInEasing,
    )

fun splashMatchBloomAlpha(timeMs: Float): Float {
    val rise = timelineSegment(timeMs, SplashTimeline.MATCH_AT_MS, SplashTimeline.BLOOM_RISE_MS, LinearOutSlowInEasing)
    val settle =
        timelineSegment(
            timeMs,
            SplashTimeline.MATCH_AT_MS + SplashTimeline.BLOOM_RISE_MS,
            SplashTimeline.BLOOM_SETTLE_MS,
        )
    return rise * lerp(1f, BLOOM_REST_ALPHA, settle)
}

fun splashMatchBloomScale(timeMs: Float): Float {
    val rise = timelineSegment(timeMs, SplashTimeline.MATCH_AT_MS, SplashTimeline.BLOOM_RISE_MS, LinearOutSlowInEasing)
    return lerp(BLOOM_START_SCALE, 1f, rise)
}

/** 0..1 diagonal specular sheen across card faces right at match, or 0 outside the window. */
fun splashMatchFoilSweep(timeMs: Float): Float {
    val raw = (timeMs - SplashTimeline.MATCH_AT_MS) / SplashTimeline.FOIL_SWEEP_MS
    return if (raw <= 0f || raw >= 1f) 0f else FastOutSlowInEasing.transform(raw)
}

fun splashTitleReveal(timeMs: Float): Float =
    timelineSegment(timeMs, SplashTimeline.TITLE_AT_MS, SplashTimeline.TITLE_MS, LinearOutSlowInEasing)

fun splashOrnamentReveal(timeMs: Float): Float =
    timelineSegment(timeMs, SplashTimeline.ORNAMENT_AT_MS, SplashTimeline.ORNAMENT_MS, LinearOutSlowInEasing)

fun splashTopBarReveal(timeMs: Float): Float =
    timelineSegment(timeMs, SplashTimeline.TOP_BAR_AT_MS, SplashTimeline.TOP_BAR_MS, EmphasizedDecelerateEasing)

fun splashSetupTrayReveal(timeMs: Float): Float =
    timelineSegment(timeMs, SplashTimeline.SETUP_TRAY_AT_MS, SplashTimeline.SETUP_TRAY_MS, EmphasizedDecelerateEasing)

fun splashStaggeredRowReveal(
    timeMs: Float,
    rowIndex: Int,
): Float =
    timelineSegment(
        timeMs = timeMs,
        startMs = SplashTimeline.SETUP_TRAY_AT_MS + rowIndex * SplashTimeline.STAGGER_STEP_MS,
        durationMs = SplashTimeline.STAGGER_ROW_MS,
        easing = EmphasizedDecelerateEasing,
    )

/**
 * Computes the complete normalized transform for a hero card at [timeMs], seamlessly blending
 * from the splash deal/flip/match pose into the living Start screen idle sway & optional flourish.
 */
fun computeHeroCardTransform(
    spec: SplashCardSpec,
    timeMs: Float,
    idleSwayDeg: Float = 0f,
    flourishRotationY: Float = 0f,
): CardFrameTransform {
    val deal = timelineSegment(timeMs, spec.dealAtMs, SplashTimeline.DEAL_MS, LinearOutSlowInEasing)
    val gather = timelineSegment(timeMs, SplashTimeline.MATCH_AT_MS, SplashTimeline.MATCH_MS)
    val flipProgress = timelineSegment(timeMs, spec.flipAtMs, SplashTimeline.FLIP_MS)
    val flipPop = timelinePulse(timelineSegment(timeMs, spec.flipAtMs, SplashTimeline.FLIP_MS, LinearEasing))
    val matchPop =
        timelinePulse(
            timelineSegment(timeMs, SplashTimeline.MATCH_AT_MS, SplashTimeline.MATCH_MS, LinearEasing),
        )
    val idle = splashIdleBlend(timeMs)

    val translationXFactor = spec.side * lerp(DEALT_OFFSET_FACTOR, FANNED_OFFSET_FACTOR, gather)
    val restingDrop = if (spec.side > 0f) FANNED_RIGHT_DROP_FACTOR * gather else 0f
    val translationYFactor = (1f - deal) * DEAL_TRAVEL_FACTOR + restingDrop

    val dealtRotation = lerp(DEAL_SPIN_DEG, DEALT_TILT_DEG, deal)
    val baseRotationZ = spec.side * lerp(dealtRotation, FANNED_TILT_DEG, gather)
    val rotationZ = baseRotationZ - spec.side * idleSwayDeg * idle

    val introFlipY = FULL_ROTATION * (1f - flipProgress)
    val rotationY = introFlipY + flourishRotationY

    val scale = lerp(DEAL_START_SCALE, 1f, deal) + FLIP_POP_SCALE * flipPop + MATCH_POP_SCALE * matchPop
    val alpha = timelineSegment(timeMs, spec.dealAtMs, SplashTimeline.DEAL_FADE_MS, LinearEasing)

    return CardFrameTransform(
        translationXFactor = translationXFactor,
        translationYFactor = translationYFactor,
        rotationZ = rotationZ,
        rotationY = rotationY,
        scale = scale,
        alpha = alpha,
    )
}
