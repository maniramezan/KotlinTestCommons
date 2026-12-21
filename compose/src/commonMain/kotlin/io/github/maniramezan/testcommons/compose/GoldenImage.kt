package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.abs

private const val MAX_REPORTED_PIXELS = 5

/**
 * Asserts this image has the same size and, within [tolerance], the same pixels as [golden].
 *
 * It compares decoded pixels, not encoded files, so PNG compression and metadata do not matter. Fully
 * transparent pixels are equal whatever color they carry. The caller loads the golden, for example by
 * decoding a file saved earlier from `captureToPng`:
 *
 * ```kotlin
 * onNodeWithTag("badge").captureToImage()
 *     .assertMatchesGolden(loadGolden("badge.png"), GoldenTolerance(maxChannelDifference = 2))
 * ```
 *
 * Fonts, antialiasing, and density differ between platforms, so record one golden per rendering
 * environment.
 *
 * @param golden The expected image.
 * @param tolerance How much difference to allow. Sizes must always be equal.
 * @throws AssertionError when the sizes differ or too many pixels do. The message gives the number of
 *   different pixels, the largest channel difference, the area they cover, and the first few of them.
 */
public fun ImageBitmap.assertMatchesGolden(
    golden: ImageBitmap,
    tolerance: GoldenTolerance = GoldenTolerance(),
) {
    val failure =
        goldenSizeFailure(width, height, golden.width, golden.height)
            ?: goldenPixelFailure(toPixelMap(), golden.toPixelMap(), tolerance)
    if (failure != null) throw AssertionError(failure)
}

/** Returns the failure message for images of different sizes, or `null` when the sizes are equal. */
internal fun goldenSizeFailure(
    width: Int,
    height: Int,
    goldenWidth: Int,
    goldenHeight: Int,
): String? {
    if (width == goldenWidth && height == goldenHeight) return null
    return "Image size does not match the golden: expected $goldenWidth x $goldenHeight px but was $width x $height px"
}

/** Returns the failure message for two pixel maps of equal size, or `null` when they match within [tolerance]. */
internal fun goldenPixelFailure(
    actual: PixelMap,
    golden: PixelMap,
    tolerance: GoldenTolerance,
): String? {
    var different = 0
    var largest = 0
    var left = Int.MAX_VALUE
    var top = Int.MAX_VALUE
    var right = 0
    var bottom = 0
    val samples = mutableListOf<String>()
    for (y in 0 until golden.height) {
        for (x in 0 until golden.width) {
            val actualArgb = actual.argbAt(x, y)
            val goldenArgb = golden.argbAt(x, y)
            val difference = channelDifference(actualArgb, goldenArgb)
            if (difference > tolerance.maxChannelDifference) {
                different++
                largest = maxOf(largest, difference)
                left = minOf(left, x)
                top = minOf(top, y)
                right = maxOf(right, x)
                bottom = maxOf(bottom, y)
                if (samples.size < MAX_REPORTED_PIXELS) {
                    samples += "- ($x, $y): expected ${goldenArgb.toHexColor()} but was ${actualArgb.toHexColor()}"
                }
            }
        }
    }
    val total = golden.width * golden.height
    if (different == 0 || different.toDouble() / total <= tolerance.maxDifferentPixelRatio) return null
    return buildString {
        appendLine("Image does not match the golden: $different of $total pixels differ")
        append("Allowed: maxChannelDifference=${tolerance.maxChannelDifference}, ")
        appendLine("maxDifferentPixelRatio=${tolerance.maxDifferentPixelRatio}")
        appendLine("Largest channel difference: $largest of 255")
        appendLine("Different area: x $left..$right, y $top..$bottom")
        append("First different pixels (#AARRGGBB):")
        samples.forEach { append("\n$it") }
    }
}

private fun PixelMap.argbAt(
    x: Int,
    y: Int,
): Int = buffer[bufferOffset + y * stride + x]

private fun channelDifference(
    first: Int,
    second: Int,
): Int {
    if (first ushr 24 == 0 && second ushr 24 == 0) return 0
    return maxOf(
        abs((first ushr 24) - (second ushr 24)),
        abs((first shr 16 and 0xFF) - (second shr 16 and 0xFF)),
        maxOf(
            abs((first shr 8 and 0xFF) - (second shr 8 and 0xFF)),
            abs((first and 0xFF) - (second and 0xFF)),
        ),
    )
}

private fun Int.toHexColor(): String = "#" + toUInt().toString(radix = 16).uppercase().padStart(8, '0')
