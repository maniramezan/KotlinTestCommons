package io.github.maniramezan.testcommons.compose

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import java.io.ByteArrayOutputStream

/**
 * Captures the node with Compose's `captureToImage` and encodes it with `Bitmap.compress`.
 *
 * @return The PNG-encoded image.
 * @throws IllegalStateException when the bitmap cannot be encoded.
 */
public actual fun SemanticsNodeInteraction.captureToPng(): ByteArray {
    val output = ByteArrayOutputStream()
    check(captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output)) {
        "The capture could not be encoded as PNG"
    }
    return output.toByteArray()
}
