package io.github.maniramezan.testcommons.compose

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClockTest {
    @Test
    fun stopsAutoAdvanceAndStepsFrameByFrame() =
        runComposeUiTest {
            var frames = 0
            assertTrue(mainClock.autoAdvance)
            mainClock.advanceFrames(0)
            assertFalse(mainClock.autoAdvance)
            setContent {
                LaunchedEffect(Unit) {
                    repeat(10) { withFrameNanos { frames++ } }
                }
            }
            val before = frames
            mainClock.advanceFrames(3)
            assertEquals(before + 3, frames)
            mainClock.advanceFrames(1)
            assertEquals(before + 4, frames)
        }

    @Test
    fun rejectsANegativeCount() =
        runComposeUiTest {
            assertFailsWith<IllegalArgumentException> { mainClock.advanceFrames(-1) }
            assertTrue(mainClock.autoAdvance)
        }
}
