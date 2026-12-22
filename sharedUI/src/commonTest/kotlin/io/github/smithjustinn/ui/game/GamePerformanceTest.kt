package io.github.smithjustinn.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.smithjustinn.theme.AppTheme
import io.github.smithjustinn.theme.PokerTheme
import io.github.smithjustinn.ui.components.DUST_CYCLES
import io.github.smithjustinn.ui.components.dustPhase
import io.github.smithjustinn.ui.game.components.cards.MatchFoil
import io.github.smithjustinn.ui.game.components.cards.SealCache
import io.github.smithjustinn.ui.game.components.cards.ShimmerEffect
import io.github.smithjustinn.ui.game.components.effects.HeatFlames
import io.github.smithjustinn.ui.game.components.effects.SteamEffect
import io.github.smithjustinn.ui.game.components.grid.GridBackground
import io.github.smithjustinn.ui.game.components.hud.rememberAnimatedScore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val FRAMES = 30
private const val FRAME_MS = 16L
private const val SETTLE_FRAMES = 3

/**
 * Guards the frame-time fixes on the game table: effects that animate for the whole game must
 * not make their neighbours redraw, and stored positions must not change while the table shakes.
 */
@OptIn(ExperimentalTestApi::class)
class GamePerformanceTest {
    @Test
    fun timerTicksSkipTheTableButPeekingUpdatesIt() =
        runComposeUiTest {
            val source = mutableStateOf(GameUIState())
            val peeks = mutableListOf<Boolean>()
            setContent {
                val table by rememberTableState { source.value }
                val peeking = table.isPeeking
                SideEffect { peeks.add(peeking) }
            }
            waitForIdle()
            repeat(3) {
                source.value = source.value.copy(elapsedTimeSeconds = it + 1L)
                waitForIdle()
            }
            assertEquals(listOf(false), peeks)
            source.value = source.value.copy(isPeeking = true)
            waitForIdle()
            assertEquals(listOf(false, true), peeks)
        }

    @Test
    fun classicSealReusesBothGridColumnWidths() =
        runComposeUiTest {
            val cache = SealCache()
            setContent {
                AppTheme {
                    val gold = PokerTheme.colors.goldenYellow
                    val foil = Brush.linearGradient(listOf(gold, PokerTheme.colors.ivory))
                    val left = Size(160f, 216f)
                    val right = Size(161f, 216f)
                    val first = assertNotNull(cache.image(left, foil, gold))
                    val second = assertNotNull(cache.image(right, foil, gold))
                    assertNotSame(first, second)
                    assertSame(first, cache.image(left, foil, gold))
                    assertSame(second, cache.image(right, foil, gold))
                }
            }
        }

    @Test
    fun cardsWithTheSameBackShareOneDrawing() {
        val cache = SealCache()
        var draws = 0
        val first = assertNotNull(cache.image(Size(160f, 216f), key = "celestial") { draws++ })
        assertSame(first, cache.image(Size(160f, 216f), key = "celestial") { draws++ })
        assertEquals(1, draws)
        assertNotSame(first, cache.image(Size(160f, 216f), key = "botanical") { draws++ })
        assertEquals(2, draws)
    }

    @Test
    fun driftingDustLoopsWithoutResettingSlowerMotesEarly() {
        assertEquals(0.85f, dustPhase(1f, 0.85f))
        for (step in 16..30) {
            val speed = step / 20f
            assertEquals(dustPhase(0f, speed), dustPhase(DUST_CYCLES.toFloat(), speed))
        }
    }

    @Test
    fun payoutVibratesOnceWhenTheSameAmountSpansMultipleFrames() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var ticks = 0
            setContent { rememberAnimatedScore(score = 1) { ticks++ } }
            mainClock.advanceTimeBy(2_000L)
            waitForIdle()
            assertEquals(1, ticks)
        }

    @Test
    fun chipSoundsFollowTheThreeLandingsEvenWhenThePayoutIsOne() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val landings = mutableListOf<Int>()
            setContent { rememberAnimatedScore(score = 1, onChipLanded = { landings.add(it) }) {} }
            mainClock.advanceTimeBy(2_000L)
            waitForIdle()
            assertEquals(listOf(0, 1, 2), landings)
        }

    @Test
    fun spotlightDoesNotRedrawItsSiblings() =
        runComposeUiTest {
            assertEquals(0, siblingDrawsWhileAnimating { GridBackground(modifier = Modifier.fillMaxSize()) })
        }

    @Test
    fun shimmerDoesNotRedrawItsSiblings() =
        runComposeUiTest {
            assertEquals(0, siblingDrawsWhileAnimating { ShimmerEffect() })
        }

    @Test
    fun matchFoilDoesNotRedrawItsSiblings() =
        runComposeUiTest {
            assertEquals(0, siblingDrawsWhileAnimating { MatchFoil() })
        }

    @Test
    fun heatFlamesDoNotRedrawTheirSiblings() =
        runComposeUiTest {
            assertEquals(0, siblingDrawsWhileAnimating { HeatFlames(isVisible = true, height = 100.dp) })
        }

    @Test
    fun steamDoesNotRedrawItsSiblings() =
        runComposeUiTest {
            assertEquals(0, siblingDrawsWhileAnimating { SteamEffect(isVisible = true) })
        }

    @Test
    fun burningFeltDoesNotRedrawItsSiblings() =
        runComposeUiTest {
            assertEquals(
                0,
                siblingDrawsWhileAnimating {
                    var isHeatMode by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { isHeatMode = true }
                    GameBackground(isHeatMode, comboMultiplier = 1, coldColors = PokerTheme.colors)
                },
            )
        }

    @Test
    fun tablePositionsIgnoreTheScreenShake() =
        runComposeUiTest {
            val shake = mutableFloatStateOf(0f)
            val rootPositions = mutableSetOf<Offset>()
            val tablePositions = mutableSetOf<Offset>()
            mainClock.autoAdvance = false
            setContent {
                val origin = remember { TableOrigin() }
                Box(Modifier.size(200.dp).graphicsLayer { translationX = shake.floatValue }) {
                    Box(Modifier.fillMaxSize().onPlaced { origin.coordinates = it }) {
                        Box(
                            Modifier.size(50.dp).onGloballyPositioned {
                                rootPositions += it.positionInRoot()
                                tablePositions += it.positionInTable(origin)
                            },
                        )
                    }
                }
            }
            repeat(FRAMES) { frame ->
                shake.floatValue = frame.toFloat()
                mainClock.advanceTimeBy(FRAME_MS)
            }

            // The shake does move the node on screen, which is what used to be stored...
            assertTrue(rootPositions.size > 1, "expected the shake to change root positions")
            // ...but its position on the table stays put.
            assertEquals(setOf(Offset.Zero), tablePositions)
        }

    /** Draws [content] next to a counting sibling under one shared layer, as on the game table. */
    private fun ComposeUiTest.siblingDrawsWhileAnimating(content: @Composable () -> Unit): Int {
        var siblingDraws = 0
        mainClock.autoAdvance = false
        setContent {
            AppTheme {
                Box(Modifier.size(200.dp).graphicsLayer { translationX = 0f }) {
                    Box(Modifier.fillMaxSize().drawBehind { siblingDraws++ })
                    content()
                }
            }
        }
        repeat(SETTLE_FRAMES) { mainClock.advanceTimeBy(FRAME_MS) }
        val settled = siblingDraws
        assertTrue(settled > 0, "the sibling never drew, so the test would prove nothing")
        repeat(FRAMES) { mainClock.advanceTimeBy(FRAME_MS) }
        return siblingDraws - settled
    }
}
