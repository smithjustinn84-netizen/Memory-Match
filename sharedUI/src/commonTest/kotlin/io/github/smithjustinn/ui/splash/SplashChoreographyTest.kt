package io.github.smithjustinn.ui.splash

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SplashChoreographyTest {
    @Test
    fun `curtain starts opaque and dissolves cleanly by CURTAIN_MS`() {
        assertEquals(1f, splashCurtainAlpha(0f))
        assertTrue(splashCurtainAlpha(SplashTimeline.CURTAIN_MS / 2f) in 0.4f..0.6f)
        assertEquals(0f, splashCurtainAlpha(SplashTimeline.CURTAIN_MS.toFloat()))
        assertEquals(0f, splashCurtainAlpha(SplashTimeline.TOTAL_INTRO_MS.toFloat()))
    }

    @Test
    fun `lamp ignites smoothly and shifts upward during morph`() {
        assertEquals(0f, splashLampIntensity(0f))
        assertEquals(1f, splashLampIntensity(SplashTimeline.LAMP_IGNITE_MS.toFloat()))

        val splashFocusY = splashLampFocusY(0f, isLandscape = false)
        val settledFocusY = splashLampFocusY(SplashTimeline.TOTAL_INTRO_MS.toFloat(), isLandscape = false)
        assertTrue(splashFocusY > settledFocusY, "Expected lamp focus to glide upward from splash to Start")
    }

    @Test
    fun `cards reach exact resting face-up fan pose before morph starts`() {
        val leftAtMorph = computeHeroCardTransform(HeroLeftCard, SplashTimeline.MORPH_START_MS.toFloat())
        val rightAtMorph = computeHeroCardTransform(HeroRightCard, SplashTimeline.MORPH_START_MS.toFloat())
        val leftAtEnd = computeHeroCardTransform(HeroLeftCard, SplashTimeline.TOTAL_INTRO_MS.toFloat())
        val rightAtEnd = computeHeroCardTransform(HeroRightCard, SplashTimeline.TOTAL_INTRO_MS.toFloat())

        assertEquals(0f, leftAtMorph.rotationY, absoluteTolerance = 0.001f)
        assertEquals(0f, rightAtMorph.rotationY, absoluteTolerance = 0.001f)
        assertEquals(1f, leftAtMorph.alpha, absoluteTolerance = 0.001f)
        assertEquals(1f, rightAtMorph.alpha, absoluteTolerance = 0.001f)
        assertEquals(1f, leftAtMorph.scale, absoluteTolerance = 0.001f)
        assertEquals(1f, rightAtMorph.scale, absoluteTolerance = 0.001f)

        // Zero discontinuity between splash end-of-match and settled Start pose (ignoring idle sway).
        assertEquals(leftAtMorph.translationXFactor, leftAtEnd.translationXFactor, absoluteTolerance = 0.001f)
        assertEquals(leftAtMorph.translationYFactor, leftAtEnd.translationYFactor, absoluteTolerance = 0.001f)
        assertEquals(leftAtMorph.rotationZ, leftAtEnd.rotationZ, absoluteTolerance = 0.001f)
        assertEquals(rightAtMorph.translationXFactor, rightAtEnd.translationXFactor, absoluteTolerance = 0.001f)
        assertEquals(rightAtMorph.translationYFactor, rightAtEnd.translationYFactor, absoluteTolerance = 0.001f)
        assertEquals(rightAtMorph.rotationZ, rightAtEnd.rotationZ, absoluteTolerance = 0.001f)
        assertEquals(-rightAtEnd.rotationZ, leftAtEnd.rotationZ, absoluteTolerance = 0.001f)
    }

    @Test
    fun `morph progress and UI reveals progress monotonically from zero to one`() {
        assertEquals(0f, splashMorphProgress(0f))
        assertEquals(0f, splashMorphProgress(SplashTimeline.MORPH_START_MS.toFloat()))
        assertEquals(1f, splashMorphProgress(SplashTimeline.TOTAL_INTRO_MS.toFloat()))

        var prevMorph = 0f
        for (ms in SplashTimeline.MORPH_START_MS..SplashTimeline.TOTAL_INTRO_MS step 50) {
            val current = splashMorphProgress(ms.toFloat())
            assertTrue(current >= prevMorph, "Morph progress regressed at ${ms}ms: $current < $prevMorph")
            prevMorph = current
        }

        assertEquals(0f, splashTopBarReveal(SplashTimeline.MORPH_START_MS.toFloat()))
        assertEquals(1f, splashTopBarReveal(SplashTimeline.TOTAL_INTRO_MS.toFloat()))
        assertEquals(0f, splashSetupTrayReveal(SplashTimeline.MORPH_START_MS.toFloat()))
        assertEquals(1f, splashSetupTrayReveal(SplashTimeline.TOTAL_INTRO_MS.toFloat()))
        assertEquals(0f, splashIdleBlend(SplashTimeline.MORPH_START_MS.toFloat()))
        assertEquals(1f, splashIdleBlend(SplashTimeline.TOTAL_INTRO_MS.toFloat()))

        // Staggered rows reveal in order.
        val midRevealMs = (SplashTimeline.SETUP_TRAY_AT_MS + 180).toFloat()
        assertTrue(splashStaggeredRowReveal(midRevealMs, 0) > splashStaggeredRowReveal(midRevealMs, 1))
        assertTrue(splashStaggeredRowReveal(midRevealMs, 1) > splashStaggeredRowReveal(midRevealMs, 2))
    }

    @Test
    fun `match bloom rises then settles to resting ambient halo`() {
        assertEquals(0f, splashMatchBloomAlpha(0f))
        val peak = splashMatchBloomAlpha((SplashTimeline.MATCH_AT_MS + SplashTimeline.BLOOM_RISE_MS).toFloat())
        val settled = splashMatchBloomAlpha(SplashTimeline.TOTAL_INTRO_MS.toFloat())
        assertTrue(peak > settled, "Expected bloom to peak higher than resting halo")
        assertTrue(settled > 0.3f, "Expected warm resting halo to stay visible on Start screen")
    }

    @Test
    fun `splash audio cues are strictly ordered before morph begins`() {
        val timestamps = SplashCue.entries.map { it.triggerAtMs }
        assertEquals(timestamps.sorted(), timestamps)
        assertTrue(timestamps.last() < SplashTimeline.MORPH_START_MS)
    }
}
