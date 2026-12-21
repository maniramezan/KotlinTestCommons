package io.github.maniramezan.testcommons.compose

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GoldenToleranceTest {
    @Test
    fun defaultsToAnExactMatch() {
        val tolerance = GoldenTolerance()
        assertEquals(0, tolerance.maxChannelDifference)
        assertEquals(0.0, tolerance.maxDifferentPixelRatio)
    }

    @Test
    fun acceptsTheLimitsOfBothRanges() {
        val tolerance = GoldenTolerance(maxChannelDifference = 255, maxDifferentPixelRatio = 1.0)
        assertEquals(255, tolerance.maxChannelDifference)
        assertEquals(1.0, tolerance.maxDifferentPixelRatio)
    }

    @Test
    fun rejectsValuesOutOfRange() {
        assertFailsWith<IllegalArgumentException> { GoldenTolerance(maxChannelDifference = -1) }
        assertFailsWith<IllegalArgumentException> { GoldenTolerance(maxChannelDifference = 256) }
        assertFailsWith<IllegalArgumentException> { GoldenTolerance(maxDifferentPixelRatio = -0.1) }
        assertFailsWith<IllegalArgumentException> { GoldenTolerance(maxDifferentPixelRatio = 1.1) }
        assertFailsWith<IllegalArgumentException> { GoldenTolerance(maxDifferentPixelRatio = Double.NaN) }
    }
}
