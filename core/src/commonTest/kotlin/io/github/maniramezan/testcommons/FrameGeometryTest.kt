package io.github.maniramezan.testcommons

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FrameGeometryTest {
    private val first = Frame.fromSize(0f, 0f, 10f, 10f)
    private val touching = Frame.fromSize(10f, 0f, 10f, 10f)
    private val empty = Frame(0f, 0f, 0f, 0f)

    private fun Frame.offset(dx: Float, dy: Float) = Frame(left + dx, top + dy, right + dx, bottom + dy)

    @Test
    fun usableFramesNeedFiniteEdgesAndPositiveSize() {
        assertTrue(FrameGeometry.isUsable(first))
        assertFalse(FrameGeometry.isUsable(empty))
        assertFalse(FrameGeometry.isUsable(Frame(10f, 0f, 0f, 10f)))
        assertFalse(FrameGeometry.isUsable(Frame(0f, 0f, Float.POSITIVE_INFINITY, 10f)))
        assertFalse(FrameGeometry.isUsable(Frame(Float.NaN, 0f, 10f, 10f)))
        assertFalse(FrameGeometry.isUsable(Frame(-Float.MAX_VALUE, 0f, Float.MAX_VALUE, 10f)))
        assertFalse(FrameGeometry.isUsable(Frame(0f, -Float.MAX_VALUE, 10f, Float.MAX_VALUE)))
        assertTrue(FrameGeometry.isUsable(Frame(0f, 0f, Float.MAX_VALUE, 10f)))
    }

    @Test
    fun overlapRejectsTouchingEdgesAndEmptyFrames() {
        assertFalse(FrameGeometry.overlaps(first, touching))
        assertTrue(FrameGeometry.overlaps(first, first.offset(9f, 0f)))
        assertFalse(FrameGeometry.overlaps(first, first.offset(0f, 10f)))
        assertFalse(FrameGeometry.overlaps(empty, first))
    }

    @Test
    fun containmentHonoursTolerance() {
        assertTrue(FrameGeometry.contains(first, first))
        assertFalse(FrameGeometry.contains(empty, first))
        assertFalse(FrameGeometry.contains(first.offset(1f, 0f), first))
        assertTrue(FrameGeometry.contains(first.offset(1f, 0f), first, tolerance = 1f))
        assertFalse(FrameGeometry.contains(first, first, tolerance = Float.NaN))
        assertFalse(FrameGeometry.contains(first, first, tolerance = -1f))
        assertFalse(FrameGeometry.contains(first, first, tolerance = Float.POSITIVE_INFINITY))
        assertTrue(FrameGeometry.contains(first, first, tolerance = Float.MAX_VALUE))
    }

    @Test
    fun containmentToleranceIsInclusiveOnEverySide() {
        for ((dx, dy) in listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f)) {
            val child = first.offset(dx, dy)
            assertFalse(FrameGeometry.contains(child, first, tolerance = 0f))
            assertFalse(FrameGeometry.contains(child, first, tolerance = 0.5f))
            assertTrue(FrameGeometry.contains(child, first, tolerance = 1f))
        }
    }

    @Test
    fun containmentToleranceSurvivesLargeCoordinates() {
        val container = Frame(0f, 0f, 16_777_216f, 10f)
        val child = Frame(0f, 0f, 16_777_218f, 10f)
        assertFalse(FrameGeometry.contains(child, container, tolerance = 1.5f))
        assertTrue(FrameGeometry.contains(child, container, tolerance = 2f))
    }

    @Test
    fun horizontalAlignmentUsesAnExclusiveTolerance() {
        assertTrue(FrameGeometry.horizontallyAligned(first, first.offset(0f, 10f)))
        assertFalse(FrameGeometry.horizontallyAligned(first, touching))
        assertFalse(FrameGeometry.horizontallyAligned(first, first.offset(1f, 0f)))
        assertFalse(FrameGeometry.horizontallyAligned(empty, first))
        assertFalse(FrameGeometry.horizontallyAligned(first, first, tolerance = Float.NaN))
        assertFalse(FrameGeometry.horizontallyAligned(first, first, tolerance = Float.POSITIVE_INFINITY))
        assertFalse(FrameGeometry.horizontallyAligned(first, first, tolerance = -1f))
        assertTrue(FrameGeometry.horizontallyAligned(first, first.offset(0.5f, 0f)))
        assertTrue(FrameGeometry.horizontallyAligned(first, first.offset(-0.5f, 0f)))
        assertFalse(FrameGeometry.horizontallyAligned(first, first.offset(-1f, 0f)))
    }

    @Test
    fun zeroAlignmentToleranceRequiresEqualCenters() {
        assertTrue(FrameGeometry.horizontallyAligned(first, first, tolerance = 0f))
        assertTrue(FrameGeometry.horizontallyAligned(first, Frame(2f, 20f, 8f, 30f), tolerance = 0f))
        assertFalse(FrameGeometry.horizontallyAligned(first, first.offset(0.5f, 0f), tolerance = 0f))
    }

    @Test
    fun alignmentKeepsPrecisionAtLargeCoordinates() {
        val wide = Frame(16_777_216f, 0f, 16_777_218f, 10f)
        val wider = Frame(16_777_216f, 0f, 16_777_220f, 10f)
        assertFalse(FrameGeometry.horizontallyAligned(wide, wider))
        assertTrue(FrameGeometry.horizontallyAligned(wide, wider, tolerance = 1.5f))
    }

    @Test
    fun horizontalGapIsZeroForOverlapAndNullForUnusableFrames() {
        assertEquals(5f, FrameGeometry.horizontalGap(first, first.offset(15f, 0f)))
        assertEquals(5f, FrameGeometry.horizontalGap(first.offset(15f, 0f), first))
        assertEquals(0f, FrameGeometry.horizontalGap(touching, first))
        assertEquals(0f, FrameGeometry.horizontalGap(first, first.offset(9f, 0f)))
        assertNull(FrameGeometry.horizontalGap(empty, first))
    }

    @Test
    fun frameDerivesSizeAndCenter() {
        val frame = Frame.fromSize(2f, 4f, 6f, 8f)
        assertEquals(Frame(2f, 4f, 8f, 12f), frame)
        assertEquals(6f, frame.width)
        assertEquals(8f, frame.height)
        assertEquals(5f, frame.centerX)
        assertEquals(8f, frame.centerY)
    }
}
