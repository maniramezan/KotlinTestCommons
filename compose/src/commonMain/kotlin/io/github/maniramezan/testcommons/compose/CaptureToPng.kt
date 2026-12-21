package io.github.maniramezan.testcommons.compose

import androidx.compose.ui.test.SemanticsNodeInteraction

/**
 * Captures the node's pixels as PNG bytes, for attaching to a failure or comparing with a reference
 * outside a snapshot library.
 *
 * Available from shared test code on every target: Android, desktop, iOS, macOS, JS, and Wasm. Under
 * Robolectric, set `robolectric.pixelCopyRenderMode=hardware` and use native graphics.
 *
 * @return The PNG-encoded image.
 * @throws AssertionError when the node cannot be found or captured.
 * @throws IllegalStateException when the platform cannot encode the image as PNG.
 */
public expect fun SemanticsNodeInteraction.captureToPng(): ByteArray
