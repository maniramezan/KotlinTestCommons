package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * Captures the node with Compose's `captureToImage` and encodes it with Skia's PNG encoder.
 *
 * @return The PNG-encoded image.
 * @throws IllegalStateException when Skia cannot encode the image.
 */
public actual fun SemanticsNodeInteraction.captureToPng(): ByteArray {
    val image = Image.makeFromBitmap(captureToImage().asSkiaBitmap())
    val png = checkNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "The capture could not be encoded as PNG" }
    return png.bytes
}
