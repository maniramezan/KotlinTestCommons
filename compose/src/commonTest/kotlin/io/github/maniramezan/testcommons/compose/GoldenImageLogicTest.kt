package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.graphics.PixelMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GoldenImageLogicTest {
    @Test
    fun sizesMustBeEqual() {
        assertNull(goldenSizeFailure(width = 4, height = 3, goldenWidth = 4, goldenHeight = 3))
        assertEquals(
            "Image size does not match the golden: expected 4 x 3 px but was 5 x 3 px",
            goldenSizeFailure(width = 5, height = 3, goldenWidth = 4, goldenHeight = 3),
        )
        assertNotNull(goldenSizeFailure(width = 4, height = 2, goldenWidth = 4, goldenHeight = 3))
    }

    @Test
    fun identicalPixelsMatch() {
        assertNull(goldenPixelFailure(solid(Gray), solid(Gray), GoldenTolerance()))
    }

    @Test
    fun everyChannelIsComparedAgainstTheChannelLimit() {
        val changes = listOf(0xFD808080, 0xFF828080, 0xFF808280, 0xFF80807E).map { it.toInt() }
        for (changed in changes) {
            val actual = solid(changed)
            assertNotNull(goldenPixelFailure(actual, solid(Gray), GoldenTolerance(maxChannelDifference = 1)))
            assertNull(goldenPixelFailure(actual, solid(Gray), GoldenTolerance(maxChannelDifference = 2)))
        }
    }

    @Test
    fun theRatioLimitIsInclusive() {
        val actual = solid(Gray, 0 to White, 1 to White, 2 to White)
        assertNull(goldenPixelFailure(actual, solid(Gray), GoldenTolerance(maxDifferentPixelRatio = 0.3)))
        assertNotNull(goldenPixelFailure(actual, solid(Gray), GoldenTolerance(maxDifferentPixelRatio = 0.29)))
    }

    @Test
    fun fullyTransparentPixelsMatchWhateverTheirColor() {
        assertNull(goldenPixelFailure(solid(0x00FF0000), solid(0x000000FF), GoldenTolerance()))
        assertNotNull(goldenPixelFailure(solid(0x01FF0000), solid(0x000000FF), GoldenTolerance()))
    }

    @Test
    fun bufferOffsetAndStrideAreHonored() {
        val padded = PixelMap(intArrayOf(9, 1, 2, 9, 3, 4), width = 2, height = 2, bufferOffset = 1, stride = 3)
        val packed = PixelMap(intArrayOf(1, 2, 3, 4), width = 2, height = 2, bufferOffset = 0, stride = 2)
        // Alpha is zero in these small values, so make them opaque to compare their colors.
        for (map in listOf(padded, packed)) {
            map.buffer.indices.forEach { map.buffer[it] = map.buffer[it] or OpaqueBlack }
        }
        assertNull(goldenPixelFailure(padded, packed, GoldenTolerance()))
    }

    @Test
    fun theFailureDescribesTheDifference() {
        val actual = solid(Gray, 1 to White, 8 to 0x00000000)
        assertEquals(
            """
            Image does not match the golden: 2 of 10 pixels differ
            Allowed: maxChannelDifference=3, maxDifferentPixelRatio=0.1
            Largest channel difference: 255 of 255
            Different area: x 1..3, y 0..1
            First different pixels (#AARRGGBB):
            - (1, 0): expected #FF808080 but was #FFFFFFFF
            - (3, 1): expected #FF808080 but was #00000000
            """.trimIndent(),
            goldenPixelFailure(
                actual,
                solid(Gray),
                GoldenTolerance(maxChannelDifference = 3, maxDifferentPixelRatio = 0.1),
            ),
        )
    }

    @Test
    fun theFailureListsOnlyTheFirstFewPixels() {
        val failure = assertNotNull(goldenPixelFailure(solid(White), solid(Gray), GoldenTolerance()))
        assertEquals(5, failure.lines().count { it.startsWith("- (") })
    }

    /** A 5 x 2 image filled with [argb], except for [changes] from pixel index to color. */
    private fun solid(
        argb: Int,
        vararg changes: Pair<Int, Int>,
    ): PixelMap {
        val pixels = IntArray(10) { argb }
        changes.forEach { (index, color) -> pixels[index] = color }
        return PixelMap(pixels, width = 5, height = 2, bufferOffset = 0, stride = 5)
    }

    private companion object {
        val Gray = 0xFF808080.toInt()
        val White = 0xFFFFFFFF.toInt()
        val OpaqueBlack = 0xFF000000.toInt()
    }
}
