package io.github.maniramezan.testcommons.compose

/**
 * How far an image may drift from its golden before `assertMatchesGolden` fails.
 *
 * The two limits work together: a pixel counts as different when any channel is off by more than
 * [maxChannelDifference], and the images match while the share of different pixels is at most
 * [maxDifferentPixelRatio]. The defaults require identical pixels.
 *
 * @property maxChannelDifference The largest allowed difference in a pixel's alpha, red, green, or blue
 *   value, from 0 to 255. A small value absorbs color rounding between renderers.
 * @property maxDifferentPixelRatio The largest allowed share of different pixels, from 0.0 to 1.0. A small
 *   value absorbs antialiasing along edges and text.
 * @throws IllegalArgumentException when either limit is out of range.
 */
public class GoldenTolerance(
    public val maxChannelDifference: Int = 0,
    public val maxDifferentPixelRatio: Double = 0.0,
) {
    init {
        require(maxChannelDifference in 0..255) {
            "maxChannelDifference must be between 0 and 255 but was $maxChannelDifference"
        }
        require(maxDifferentPixelRatio in 0.0..1.0) {
            "maxDifferentPixelRatio must be between 0.0 and 1.0 but was $maxDifferentPixelRatio"
        }
    }
}
